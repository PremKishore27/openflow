import AVFoundation
import Combine
import Foundation
import Speech

/// Records speech, transcribes it on the device when iOS allows, and hands the cleaned text to the keyboard.
/// Uses only Apple frameworks: no third-party code.
@MainActor
final class DictationSession: ObservableObject {
    enum Phase { case idle, listening, writing }

    @Published private(set) var phase = Phase.idle
    @Published private(set) var transcript = ""
    @Published private(set) var finished: String?
    /// Recent loudness, oldest first, for the voice bars.
    @Published private(set) var levels = [CGFloat](repeating: 0, count: 21)
    @Published private(set) var startedAt: Date?
    @Published var message: String?
    /// The microphone could not be opened here. The keyboard then opens the app instead.
    @Published private(set) var micFailed = false

    private let audio = AVAudioEngine()
    private var request: SFSpeechAudioBufferRecognitionRequest?
    private var task: SFSpeechRecognitionTask?
    private let recognizer = SFSpeechRecognizer(locale: Locale.current)
    private var utterances = Utterances()
    /// +1 on every new dictation and cancel, so nothing late from an older one is delivered.
    private var generation = 0
    private var seconds = 0.0
    private var lastLevel = Date.distantPast

    /// Another microphone, used instead of the app's own. The keyboard sets these, because iOS refuses it the normal one.
    var startMic: (() -> Void)?
    var stopMic: (() -> Void)?
    private var opening = false

    func micStarted() {
        guard opening else { stopMic?(); return }
        opening = false
        listen(generation)
    }

    func heard(_ buffer: AVAudioPCMBuffer) {
        request?.append(buffer)
        push(Self.rmsLevel(buffer))
    }

    func micEnded() {
        if opening { opening = false; stopMic?(); micFailed = true } else { stop() }
    }

    /// Called when the keyboard opens OpenFlow with openflow://record.
    func requestStart() {
        if phase == .idle { start() }
    }

    func start() {
        micFailed = false
        generation += 1
        let asked = generation
        AVAudioApplication.requestRecordPermission { [weak self] granted in
            Task { @MainActor in
                guard let self, asked == self.generation else { return }
                guard granted else { self.message = "Microphone is off. Turn it on in Settings."; return }
                SFSpeechRecognizer.requestAuthorization { status in
                    Task { @MainActor in
                        guard asked == self.generation else { return }
                        guard status == .authorized else { self.message = "Speech recognition is off. Turn it on in Settings."; return }
                        self.beginRecording(asked)
                    }
                }
            }
        }
    }

    private func beginRecording(_ id: Int) {
        guard phase == .idle else { return }
        guard let recognizer, recognizer.isAvailable else { message = "Speech recognition isn't available right now."; return }
        if let startMic {
            guard !opening else { return }
            opening = true
            message = "Starting…"
            startMic()
            Task { @MainActor in
                try? await Task.sleep(for: .seconds(5))
                if self.opening, id == self.generation { self.micEnded() }
            }
            return
        }
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.record, mode: .measurement, options: .duckOthers)
            try session.setActive(true, options: .notifyOthersOnDeactivation)

            let req = makeRequest()
            let input = audio.inputNode
            let format = input.outputFormat(forBus: 0)
            input.removeTap(onBus: 0)
            input.installTap(onBus: 0, bufferSize: 1024, format: format) { [weak self] buffer, _ in
                req.append(buffer)
                let level = DictationSession.rmsLevel(buffer)
                Task { @MainActor in self?.push(level) }
            }
            audio.prepare()
            try audio.start()
            listen(id, req)
        } catch {
            message = "Couldn't start recording. Try again."
            cleanupAudio()
            micFailed = true
        }
    }

    private func makeRequest() -> SFSpeechAudioBufferRecognitionRequest {
        let req = SFSpeechAudioBufferRecognitionRequest()
        req.shouldReportPartialResults = true
        req.addsPunctuation = true
        req.contextualStrings = SharedStore.vocabulary
        if recognizer?.supportsOnDeviceRecognition == true { req.requiresOnDeviceRecognition = true }
        return req
    }

    /// The microphone is open: start recognizing.
    private func listen(_ id: Int, _ ready: SFSpeechAudioBufferRecognitionRequest? = nil) {
        let req = ready ?? makeRequest()
        transcript = ""
        utterances = Utterances()
        finished = nil
        message = nil
        levels = [CGFloat](repeating: 0, count: levels.count)
        request = req
        startedAt = Date()
        phase = .listening
        task = recognizer?.recognitionTask(with: req) { [weak self] result, error in
            Task { @MainActor in
                guard let self, id == self.generation else { return }
                if let result {
                    // Speech metadata marks the end of a stretch (seen at each pause).
                    self.utterances.add(result.bestTranscription.formattedString,
                                        closed: result.speechRecognitionMetadata != nil)
                    self.transcript = self.utterances.text
                    if result.isFinal { self.deliver(id) }
                }
                if error != nil { self.deliver(id) }
            }
        }
    }

    private func push(_ level: CGFloat) {
        // About twenty new bars a second.
        guard phase == .listening, Date().timeIntervalSince(lastLevel) >= 0.05 else { return }
        lastLevel = Date()
        levels.removeFirst()
        levels.append(level)
    }

    func stop() {
        guard phase == .listening else { return }
        seconds = Date().timeIntervalSince(startedAt ?? Date())
        phase = .writing
        cleanupAudio()
        request?.endAudio()
        // Safety net: if no final result arrives, deliver what we have.
        let id = generation
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(2.5))
            self.deliver(id)
        }
    }

    /// Nothing from this dictation is kept or typed.
    func cancel() {
        generation += 1
        opening = false
        cleanupAudio()
        task?.cancel()
        task = nil
        request = nil
        transcript = ""
        phase = .idle
    }

    private func cleanupAudio() {
        if let stopMic { stopMic(); return }
        guard audio.isRunning else { return }
        audio.stop()
        audio.inputNode.removeTap(onBus: 0)
        try? AVAudioSession.sharedInstance().setActive(false, options: .notifyOthersOnDeactivation)
    }

    private func deliver(_ id: Int) {
        guard id == generation, phase != .idle else { return }
        if phase == .listening { seconds = Date().timeIntervalSince(startedAt ?? Date()) }
        generation += 1
        cleanupAudio()
        task?.cancel()
        task = nil
        request = nil
        phase = .idle
        let raw = transcript.trimmed
        transcript = ""
        let cleaned = raw.isEmpty ? "" : SharedStore.cleaned(raw)
        guard !cleaned.isEmpty else { message = "Didn't catch that. Try again."; return }
        SharedStore.saveResult(cleaned, heard: raw)
        SharedStore.record(text: cleaned, heard: raw, seconds: seconds)
        finished = cleaned
    }

    private nonisolated static func rmsLevel(_ buffer: AVAudioPCMBuffer) -> CGFloat {
        guard let data = buffer.floatChannelData?[0], buffer.frameLength > 0 else { return 0 }
        var sum: Float = 0
        for i in 0..<Int(buffer.frameLength) { sum += data[i] * data[i] }
        let rms = (sum / Float(buffer.frameLength)).squareRoot()
        return CGFloat(min(1, max(0, (20 * log10(max(rms, 1e-6)) + 50) / 50)))
    }
}
