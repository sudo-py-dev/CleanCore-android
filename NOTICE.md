# What CleanCore is made with

CleanCore itself is under the [MIT license](LICENSE). Some of its code comes from [WAKit](https://github.com/sudo-py-dev/WAKit), by the same author.

| Part | What it does | License | From |
|---|---|---|---|
| Heebo | The letters | [OFL 1.1](licenses/OFL-Heebo.txt) | [OdedEzer/heebo](https://github.com/OdedEzer/heebo) |
| AndroidX, Jetpack Compose | The screens | [Apache 2.0](licenses/Apache-2.0.txt) | [androidx/androidx](https://github.com/androidx/androidx) |
| LiteRT | Runs the AI models on the phone | [Apache 2.0](licenses/Apache-2.0.txt) | [google-ai-edge/LiteRT](https://github.com/google-ai-edge/LiteRT) |
| MobileNetV3 small, from Keras | The start of the AI models | [Apache 2.0](licenses/Apache-2.0.txt) | [keras-team/keras](https://github.com/keras-team/keras) |
| Media3 | Makes videos smaller | [Apache 2.0](licenses/Apache-2.0.txt) | [androidx/media](https://github.com/androidx/media) |
| Shizuku API | Clears the cache of apps, for people who have Shizuku | [MIT](licenses/MIT-Shizuku.txt) | [RikkaApps/Shizuku-API](https://github.com/RikkaApps/Shizuku-API) |
| Kotlin and its coroutines | The language | [Apache 2.0](licenses/Apache-2.0.txt) | [JetBrains/kotlin](https://github.com/JetBrains/kotlin) |
| Material Symbols | The icons | [Apache 2.0](licenses/Apache-2.0.txt) | [google/material-design-icons](https://github.com/google/material-design-icons) |

## The AI models

`junk.tflite` comes from WAKit. It is `weights_mobilenet_v3_small_224_1.0_float_no_top_v2.h5` of Keras, taught to say "card", "screenshot" or "a photo to keep". How it was taught, with which photos, and how often it is wrong is in [WAKit's training folder](https://github.com/sudo-py-dev/WAKit/tree/main/training). Its SHA-256:

`2e12d16b5875280ac5e50f1277008dc2fe409caed61dab3e222fa56b08bfb2a5`

`papers.tflite` was taught for CleanCore, from the same start, to know photos of papers. How, with which photos, and how often it is wrong is in [training/papers](training/papers). The photos are from [Open Images](https://storage.googleapis.com/openimages/web/index.html), and none of them is in the app or in this repository. Its SHA-256:

`3fc0a6e2e3cb9ce851e3d003e5dc2244ae214de4b19509a1d2a2f9ad04030393`
