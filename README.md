# BreastCare AI — Breast Cancer Prediction App

A full-stack healthcare research and decision-support prototype combining a **native Android application (Kotlin + Jetpack Compose)** with a lightweight **FastAPI + Scikit-learn backend**.

---

## 📥 Download Android APK

[![Download APK](https://img.shields.io/badge/Download-BreastCare--AI.apk-008CC7?style=for-the-badge&logo=android&logoColor=white)](https://github.com/pandeeswaran-08/Novartis-Breast-Cancer-Progression-Prediction/raw/main/apk/BreastCare-AI.apk)

- **Direct Download**: [BreastCare-AI.apk (21.34 MB)](https://github.com/pandeeswaran-08/Novartis-Breast-Cancer-Progression-Prediction/raw/main/apk/BreastCare-AI.apk)
- **GitHub File Page**: [apk/BreastCare-AI.apk](https://github.com/pandeeswaran-08/Novartis-Breast-Cancer-Progression-Prediction/blob/main/apk/BreastCare-AI.apk)

### How to Install on Android
1. Tap the **Download** button or direct link above on your Android device.
2. Open the downloaded `BreastCare-AI.apk` file.
3. If prompted, allow **Install unknown apps** for your browser.
4. *(If upgrading from an older version, uninstall the previous copy first so the latest session and configuration start cleanly.)*

---

## ✨ Key Features

- **Authentication Flow**: Explicit Login, Registration, and Password Recovery flow with local salted-hash validation, session persistence, and clean logout.
- **Structured Dataset Upload**: Upload and validate existing patient datasets in **CSV**, **XLSX**, **XLS**, or **JSON** format with progress tracking, schema checks, missing-value summaries, 5-row previews, and remove/replace controls.
- **Clinical Assessment Visualization**:
  - Prediction Result Card (classification, status badge, date, reference ID)
  - Animated Confidence Visualization Card (circular progress arc)
  - Prediction Summary Card (total, benign, and malignant counts with proportion bar)
  - Feature Indicator Bar Chart & Status Indicator (`Processing` / `Completed` / `Failed`)
- **In-App PDF Document Reader**: Independent multi-page PDF viewer powered by Android `PdfRenderer` with zoom controls, page navigation, full-screen reading mode, text extraction, scanned-PDF OCR notice, and recent documents list.
- **Modern Android UI**: Native **Roboto** typography, light & dark themes, responsive layouts, floating pill bottom navigation (`Home`, `Upload`, `Predictions`, `History`, `Profile`), and clean user-only Profile screen.
- **Centralized Service Layer**: Backend configuration is managed in code via `ApiConfig.kt` with no server URLs, IPs, or technical settings exposed in the UI.

---

## 🏗️ Project Structure

```text
Novartis-Breast-Cancer-Progression-Prediction/
├── apk/
│   └── BreastCare-AI.apk        # Compiled Android APK ready to install
├── app/                         # Native Android app (Kotlin + Jetpack Compose)
│   └── src/main/java/com/example/
│       ├── config/              # Centralized ApiConfig
│       ├── data/                # Room database, entities, preferences, repository
│       ├── ml/                  # Local validation & formatting helpers
│       ├── network/             # Retrofit/OkHttp/Moshi service layer
│       ├── pdf/                 # PDF report generator & text extractor
│       └── ui/                  # Theme, components, ViewModel, screens
├── novartis-backend/            # FastAPI + Scikit-learn ML backend
│   ├── app/                     # API routes, validation, ML loader, SQLite history
│   ├── training/                # WDBC dataset loader, training & evaluation scripts
│   ├── dataset/                 # Sample unlabeled inference CSV
│   ├── tests/                   # Pytest suite
│   └── README.md                # Detailed backend setup & API documentation
├── render.yaml                  # Render Cloud Blueprint configuration
└── README.md                    # Project overview & APK download
```

---

## 🌐 Live Backend Service

- **Health Check**: `https://novartis-breast-cancer-progression-0qcu.onrender.com/health`
- **API Documentation**: `https://novartis-breast-cancer-progression-0qcu.onrender.com/docs`

*(The Android app is pre-configured to connect to the live service automatically.)*

---

## 🛠️ Local Development

### Run the Backend Locally
See [novartis-backend/README.md](novartis-backend/README.md) for complete setup, training, and API details:

```powershell
cd novartis-backend
python -m venv venv
.\venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

### Run Backend Tests
```powershell
cd novartis-backend
python -m pytest -v
```

### Build Android APK
Open the repository root in **Android Studio** and run **Build → Build Bundle(s) / APK(s) → Build APK(s)**, or run Gradle (`assembleDebug`). The generated APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

---

## ⚕️ Medical Disclaimer

This application is a **research and decision-support prototype**, **not** a clinically validated diagnostic or cancer progression-prediction device. Model probabilities and confidence scores represent statistical classifier outputs only and **do not** represent a patient's actual clinical risk. All outputs must be reviewed by qualified healthcare professionals.
