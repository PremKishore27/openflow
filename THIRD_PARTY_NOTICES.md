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
