# Third-party notices

OpenFlow itself is MIT licensed (see [LICENSE](LICENSE)). On Android it uses:

- **sherpa-onnx** (Apache License 2.0), https://github.com/k2-fsa/sherpa-onnx. Runs speech models on the phone.
  Downloaded by `scripts/fetch-sherpa-onnx.sh` at build time. It is not stored in this repository. It bundles
  **ONNX Runtime** (MIT).
- **Whisper** speech models (MIT), by OpenAI, converted for sherpa-onnx by its maintainers. The app downloads the
  English "small" or "base" model from Hugging Face the first time you choose it. The models are not stored in
  this repository.
- **Parakeet TDT 0.6B v2** speech model by NVIDIA, licensed under the Creative Commons Attribution 4.0
  International licence (CC-BY-4.0), https://huggingface.co/nvidia/parakeet-tdt-0.6b-v2. The app uses the int8
  ONNX conversion for sherpa-onnx published at
  https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8 and downloads it from Hugging Face
  only if you choose it. The model is not stored in this repository and OpenFlow does not modify it.

On iPhone and iPad it uses:

- **ios-keyboard-dictation** (MIT), https://github.com/stephancill/ios-keyboard-dictation. The microphone code of the
  OpenFlow keyboard (`ios/OpenFlowKeyboard/WebAudioCapture.swift`) is adapted from it. Its licence:

  > MIT License
  >
  > Copyright (c) 2026 Stephan Cilliers
  >
  > Permission is hereby granted, free of charge, to any person obtaining a copy
  > of this software and associated documentation files (the "Software"), to deal
  > in the Software without restriction, including without limitation the rights
  > to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
  > copies of the Software, and to permit persons to whom the Software is
  > furnished to do so, subject to the following conditions:
  >
  > The above copyright notice and this permission notice shall be included in all
  > copies or substantial portions of the Software.
  >
  > THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
  > IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
  > FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
  > AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
  > LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
  > OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
  > SOFTWARE.
