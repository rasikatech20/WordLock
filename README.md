# 🛡️ WordLock – AI-Powered Text Modification Keyboard

**WordLock** is an AI-powered Android keyboard designed to encourage safer digital communication by identifying abusive language and automatically modifying flagged text before it is submitted.

It integrates an on-device machine learning model to analyze composed text and detect potentially harmful language. When abusive language is identified, WordLock replaces the original text with a predefined alternative, helping promote more respectful digital communication.

## 🚀 Key Features

- **AI-Powered Abusive Language Detection:** Identifies potentially abusive or harmful language using a machine learning model.
- **Automatic Text Modification:** Replaces flagged text with a predefined message:

  > This kind of language is not allowed.

- **Action-Based Text Analysis:** Analyzes composed text when the user presses a supported keyboard action key.
- **Multi-Category Classification:** Evaluates text across seven categories:
  - Toxicity
  - Severe Toxicity
  - Obscene Language
  - Threat
  - Insult
  - Identity Attack
  - Sexual Explicit Content
- **On-Device AI Processing:** Uses ONNX Runtime to perform text classification locally on the Android device.
- **Custom Android Keyboard:** Provides a dedicated keyboard interface with a dark theme and blue accents.

## 🧠 Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Android application development |
| Android Studio | Development environment |
| ONNX Runtime | On-device machine learning inference |
| DistilBERT | Text classification architecture |
| WordPiece Tokenizer | Text preprocessing |
| Git & GitHub | Version control and project hosting |

## ⚙️ How It Works

1. The user types a message using the WordLock keyboard.
2. When a supported keyboard action is pressed, WordLock retrieves the composed text.
3. The text is tokenized using the WordPiece tokenizer.
4. The processed input is passed to the ONNX machine learning model.
5. The model evaluates the text across seven abusive-language categories.
6. If any configured moderation threshold is exceeded, WordLock replaces the original text with a predefined message.
7. If the text is not flagged, the intended keyboard action proceeds normally.

## 🏗️ Project Structure

```text
WordLock/
├── app/
│   └── src/
│       └── main/
│           ├── assets/
│           │   ├── model_int8.onnx
│           │   ├── vocab.txt
│           │   └── label_order.json
│           ├── java/
│           │   └── com/example/safekeyboard/
│           │       ├── MainActivity.kt
│           │       ├── KeyboardService.kt
│           │       ├── ToxicityClassifier.kt
│           │       └── WordPieceTokenizer.kt
│           └── AndroidManifest.xml
└── README.md
```

## 🛠️ Getting Started

### Prerequisites

- Android Studio
- Android SDK
- Android emulator or compatible Android device
- Git

### Installation

1. Clone the repository:

   ```bash
   git clone https://github.com/YOUR_USERNAME/WordLock.git
   ```

2. Open the cloned project in Android Studio.
3. Allow Gradle to sync and download the required dependencies.
4. Build and run the application on an Android emulator or compatible Android device.
5. Enable WordLock through Android's keyboard settings.
6. Select WordLock as the active keyboard and test its text modification functionality.

## 🔒 Privacy

WordLock performs text classification locally using an on-device ONNX model. The current implementation does not require a remote server for inference.

As a keyboard application, WordLock processes text entered through its input method. Users should be aware of the permissions and behavior of any keyboard they enable.

## ⚠️ Current Limitations

- Text analysis occurs when a supported keyboard action is pressed, rather than continuously after every keystroke.
- WordLock processes text entered through its own keyboard.
- Some applications may restrict text extraction or modification.
- The classification model may produce false positives or false negatives.
- The current implementation uses predefined thresholds for classification.
- WordLock does not guarantee text modification across every application or input method.

## 🔮 Future Improvements

- Improve abusive-language detection accuracy.
- Calibrate classification thresholds using a broader evaluation dataset.
- Expand support for multiple languages.
- Improve compatibility across Android applications.
- Introduce configurable text modification options.
- Enhance keyboard customization and accessibility.

## 🤝 Contributions

Suggestions, feedback, and contributions are welcome!

## 📜 Model & Licensing

WordLock uses **Toxic Talking Detector**, a DistilBERT-based text classification model developed by `bsgcasa`.

- **Original Model:** https://huggingface.co/bsgcasa/toxic-talking-detector
- **Model Architecture:** DistilBERT
- **Model Format:** ONNX INT8
- **Model License:** Apache License 2.0 (as listed in the original model repository)

Please refer to the original model repository for its licensing, attribution, and distribution requirements.

## 👩‍💻 Developer

Developed as an Android and machine learning project exploring AI-powered text modification for safer digital communication.

---

**WordLock – Detecting abusive language. Modifying text. Encouraging safer communication.** 🛡️
