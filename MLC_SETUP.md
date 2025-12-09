## MLC-LLM setup for this app

The UI is wired and the model bundle is installed on first run. To make it respond with real tokens you need to drop a compiled MLC-LLM package into the assets folder and hook the runtime inside `MlcChatClient.streamReply`.

### 1) Build a model package

1. Install the CLI (nightly recommended so you get Android fixes):
   ```bash
   pip install --pre --upgrade mlc-llm-nightly
   ```
2. Convert a model (example: TinyLlama 1.1B Chat, q4f16_1):
   ```bash
   mlc_llm convert \
     --model TinyLlama/TinyLlama-1.1B-Chat-v1.0 \
     --quantization q4f16_1 \
     --target android
   ```
   The command produces a `dist/` directory with a subfolder for Android that contains `params`, `tokenizer`, JSON config, and the compiled `.so`. This is a very small footprint model suitable for quick installs.
3. Copy the Android artifact into the app. Create a folder that matches the `ModelConfig.assetSubDir` (default is `tinyllama-1.1b-chat-v1.0-q4f16_1`):
   ```
   app/src/main/assets/models/tinyllama-1.1b-chat-v1.0-q4f16_1/   # copy the contents of dist/android/* here
   ```
4. If your package outputs `libmlc_llm.so` or `libc++_shared.so`, also place them under:
   ```
   app/src/main/jniLibs/arm64-v8a/
   ```
   (Create the directories if they are missing.)

### 2) Wire the runtime call

`MlcChatClient.streamReply` currently emits a placeholder string so the app builds without the native runtime. Once the AAR/JNI is present, replace that block with the real API. The exact code depends on the runtime you package, but the shape typically looks like:

```kotlin
val engine = MlcEngine.create(modelDir) // provided by your MLC AAR
engine.generate(prompt) { token ->
    emit(token)
}
```

Keeping the call in one place makes it simple to swap models or backends later.

### 3) Switching models

Add more entries to `ModelLibrary.all` (in `app/src/main/java/com/kruel/localai/chat/ModelConfig.kt`) for each packaged artifact:

```kotlin
ModelConfig(
    id = "phi3-mini-q4",
    displayName = "Phi-3 Mini (q4)",
    assetSubDir = "phi3-mini-q4",
    description = "Small footprint model for lower-memory devices",
    defaultSystemPrompt = "You are a concise helper."
)
```

Point `ModelLibrary.default` to the model you want to load on launch.
