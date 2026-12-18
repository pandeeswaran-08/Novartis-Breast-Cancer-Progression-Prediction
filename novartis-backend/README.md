# Novartis – Breast Cancer Prediction Backend

A lightweight, modular, CPU-only **FastAPI + Scikit-learn** backend designed for an Android-based breast cancer dataset validation and machine learning prediction application.

> **IMPORTANT CLINICAL & SCIENTIFIC SCOPE**
>
> This system is a **research and decision-support prototype**, **not** a clinically validated diagnostic or progression-prediction device.
>
> The included machine learning model is trained on the **Wisconsin Diagnostic Breast Cancer (WDBC)** dataset (`sklearn.datasets.load_breast_cancer`, UCI Machine Learning Repository), which contains **diagnostic** fine-needle aspirate (FNA) cell-nuclei measurements labeled `malignant` vs. `benign`. Because WDBC does not contain longitudinal recurrence or progression outcomes, this model is explicitly labeled as `diagnostic_classification_demo` and **must not** be presented as a clinical cancer progression predictor. Model probability scores represent classifier confidence only, not a patient's actual medical risk. All outputs must be reviewed by qualified healthcare professionals.

---

## Architecture Overview

The backend processes an **existing structured patient dataset** uploaded by the user (CSV, XLSX, or XLS):

1. **Ingestion & Validation (`POST /api/upload`)**: Validates file extension, binary file signature (magic bytes), size limits, row limits, schema/column names, numerical data types, missing values, and duplicate rows entirely in memory without permanently storing raw patient files or silently mutating patient values. Returns a short-lived `upload_reference_id`.
2. **Preprocessing & Inference (`POST /api/predict`)**: Retrieves the validated in-memory dataset by `upload_reference_id`, aligns exact model feature columns without refitting any scaler or imputer, and runs CPU inference through the training-fitted `Pipeline` (`SimpleImputer(strategy="median")` + `StandardScaler` + selected Scikit-learn classifier) loaded once at startup.
3. **Optional Summary History (`GET/DELETE /api/predictions/{prediction_id}`)**: Optionally stores non-PII prediction metadata (prediction ID, timestamp, model version, predicted class, probability, row count, status) in SQLite with configurable retention and deletion. Raw patient datasets are **never** stored in SQLite or logged.

### Folder Structure

```text
novartis-backend/
├── app/
│   ├── main.py                        # FastAPI entrypoint, lifespan, CORS, security headers
│   ├── api/routes/
│   │   ├── health.py                  # GET /health
│   │   ├── upload.py                  # POST /api/upload
│   │   ├── prediction.py              # POST /api/predict, GET/DELETE /api/predictions/{id}
│   │   └── model_info.py              # GET /api/model/info
│   ├── core/
│   │   ├── config.py                  # Environment-based settings (Pydantic Settings)
│   │   └── exceptions.py              # Structured error codes and exception handlers
│   ├── schemas/
│   │   ├── upload_schema.py           # Upload validation and error response schemas
│   │   └── prediction_schema.py       # Prediction and history response schemas
│   ├── services/
│   │   ├── file_service.py            # Safe in-memory reader, CSV/Excel parser, TTL cache
│   │   ├── validation_service.py      # Schema, type, missing-value, duplicate checks
│   │   ├── preprocessing_service.py   # Training-consistent inference alignment
│   │   └── prediction_service.py      # Prediction workflow & disclaimer assembly
│   ├── ml/
│   │   ├── model_loader.py            # Startup Joblib bundle loader
│   │   ├── preprocessing.py           # Canonical 30-feature schema & ColumnTransformer
│   │   ├── predict.py                 # CPU inference runner
│   │   └── evaluation.py              # Classification metric helpers
│   ├── models/
│   │   └── breast_cancer_model.joblib # Fitted preprocessing + classifier pipeline
│   ├── database/
│   │   ├── database.py                # SQLite connection & schema setup
│   │   └── prediction_repository.py   # Non-PII prediction summary repository
│   └── utils/
│       ├── validators.py              # Filename sanitization, magic-byte & UUID checks
│       └── response_handler.py        # Standard JSON success/error envelopes
├── training/
│   ├── dataset_loader.py              # Genuine WDBC loader & stratified split
│   ├── train.py                       # 5-fold CV across 3 algorithms & Joblib export
│   └── evaluate.py                    # Held-out test-set evaluation script
├── dataset/
│   └── sample_dataset.csv             # 5 held-out WDBC test feature rows (no labels)
├── tests/
│   ├── test_health.py
│   ├── test_upload.py
│   └── test_prediction.py
├── requirements.txt
├── .env.example
├── .gitignore
└── README.md
```

---

## Technology Stack

- **Backend**: Python 3.11, FastAPI, Uvicorn
- **Machine Learning (CPU-only)**: Scikit-learn, NumPy, Pandas, SciPy, Joblib
- **Data Validation & Parsing**: Pydantic, Pydantic-Settings, Python-Multipart, OpenPyXL, xlrd
- **Persistence**: SQLite (`sqlite3`)
- **Testing & Docs**: Pytest, HTTPX, Swagger UI / OpenAPI

---

## Installation & Setup (Windows PowerShell)

1. Navigate to the backend directory:
   ```powershell
   cd novartis-backend
   ```

2. Create and activate a Python 3.11 virtual environment:
   ```powershell
   python -m venv venv
   .\venv\Scripts\Activate.ps1
   ```

3. Install dependencies:
   ```powershell
   python -m pip install -r requirements.txt
   ```

4. (Optional) Copy environment configuration:
   ```powershell
   Copy-Item .env.example .env
   ```

---

## Model Training & Evaluation

Candidate models evaluated with 5-fold Stratified Cross-Validation on the 80% training split (455 samples) with preprocessing (`SimpleImputer` + `StandardScaler`) nested inside each pipeline to prevent data leakage:
- `LogisticRegression(max_iter=1000, random_state=42)`
- `RandomForestClassifier(n_estimators=200, random_state=42)`
- `DecisionTreeClassifier(max_depth=5, random_state=42)`

Train and select the best model:
```powershell
python -m training.train
```

Evaluate the persisted model on the 20% held-out test split (114 samples):
```powershell
python -m training.evaluate
```

Observed results on the WDBC dataset (`training/train.py` & `training/evaluate.py`):
- **Selected model**: `LogisticRegression` (5-fold CV ROC-AUC: `0.995872`, CV F1: `0.982544`)
- **Held-out test metrics (114 samples)**:
  - Accuracy: `0.982456`
  - Precision: `0.986111`
  - Recall: `0.986111`
  - F1-score: `0.986111`
  - ROC-AUC: `0.99537`
  - Confusion matrix: `[[41, 1], [1, 71]]`

---

## Running the Backend

Start the FastAPI server:
```powershell
python -m uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

> **Windows Application Control note**: If standalone script wrappers like `uvicorn.exe` or `pip.exe` are blocked by Windows Application Control, invoke them as Python modules via `python -m uvicorn ...`, `python -m pip ...`, and `python -m pytest ...`.

Interactive API documentation (Swagger UI):
- `http://127.0.0.1:8000/docs`

---

## API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/health` | Check service health and model readiness |
| `POST` | `/api/upload` | Upload and validate CSV, XLSX, or XLS dataset |
| `POST` | `/api/predict` | Generate ML prediction from `upload_reference_id` |
| `GET` | `/api/predictions/{prediction_id}` | Retrieve stored prediction metadata (if enabled) |
| `DELETE` | `/api/predictions/{prediction_id}` | Delete stored prediction metadata |
| `GET` | `/api/model/info` | View model metadata, 30 expected features, and metrics |
| `GET` | `/docs` | Swagger UI |

### Example Upload Request (PowerShell / curl)

```powershell
curl.exe -X POST "http://127.0.0.1:8000/api/upload" `
  -F "file=@dataset/sample_dataset.csv"
```

### Example Prediction Request & Response

```powershell
curl.exe -X POST "http://127.0.0.1:8000/api/predict" `
  -H "Content-Type: application/json" `
  -d '{"upload_reference_id": "<UPLOAD_REFERENCE_ID>"}'
```

Example JSON response structure:
```json
{
  "success": true,
  "message": "Prediction completed",
  "data": {
    "prediction_id": "2c8d3f2e-6d84-4e64-9a4e-5a84d3b0f4a1",
    "prediction_category": "diagnostic_classification_demo",
    "predicted_class": "benign",
    "probability": 0.9912,
    "class_probabilities": {
      "malignant": 0.0088,
      "benign": 0.9912
    },
    "probability_note": "Model classifier confidence score only; does not represent actual medical risk or prognosis.",
    "row_count": 1,
    "class_distribution": {
      "benign": 1
    },
    "predictions": [
      {
        "row_index": 0,
        "predicted_class": "benign",
        "probability": 0.9912,
        "class_probabilities": {
          "malignant": 0.0088,
          "benign": 0.9912
        }
      }
    ],
    "model_name": "LogisticRegression",
    "model_version": "1.0.0",
    "processing_status": "completed",
    "timestamp": "2026-12-18T09:00:00+00:00",
    "disclaimer": "Research and decision-support prototype only..."
  }
}
```

Error response structure:
```json
{
  "success": false,
  "message": "Dataset is missing required feature columns",
  "error_code": "MISSING_FEATURE_COLUMNS",
  "details": [
    {
      "missing_columns": ["mean_radius"],
      "missing_count": 1
    }
  ]
}
```

---

## Running Automated Tests

```powershell
python -m pytest -v
```

All tests use isolated temporary SQLite databases and synthetic test fixtures (clearly separated from clinical datasets).

---

## Android Integration Guide (Retrofit + OkHttp + Kotlin Coroutines)

- **Base URL**:
  - Android Emulator connecting to host machine: `http://10.0.2.2:8000/`
  - Physical device on same LAN / production: `https://<your-domain>/` (use HTTPS in deployment).
- **OkHttp Timeouts**: Configure `connectTimeout`, `readTimeout`, and `writeTimeout` (e.g., `30` seconds) for multipart uploads.
- **Retrofit Interface Example**:

```kotlin
interface PredictionApiService {
    @GET("health")
    suspend fun getHealth(): Response<ApiEnvelope<HealthData>>

    @Multipart
    @POST("api/upload")
    suspend fun uploadDataset(
        @Part file: MultipartBody.Part
    ): Response<ApiEnvelope<UploadValidationData>>

    @POST("api/predict")
    suspend fun runPrediction(
        @Body request: PredictRequest
    ): Response<ApiEnvelope<PredictionResultData>>

    @GET("api/predictions/{predictionId}")
    suspend fun getPrediction(
        @Path("predictionId") predictionId: String
    ): Response<ApiEnvelope<PredictionHistoryData>>

    @GET("api/model/info")
    suspend fun getModelInfo(): Response<ApiEnvelope<ModelInfoData>>
}
```

- **Upload Progress Compatibility**: Wrap the file `RequestBody` in a counting `RequestBody` subclass in OkHttp to emit upload byte progress to the Android UI while streaming multipart form-data under field name `file`.
- **Error Handling**: When `!response.isSuccessful`, parse `response.errorBody()` into `ErrorResponse(success, message, error_code, details)` for user-friendly validation feedback.

---

## Render Cloud Deployment

This repository includes [render.yaml](../render.yaml), `.python-version` (`3.11.11`), and `runtime.txt` (`python-3.11.11`) to ensure Render uses Python 3.11 and prebuilt Linux `manylinux` wheels for `scipy`, `numpy`, and `scikit-learn` (preventing `meson` / `gfortran` source compilation errors).

### Option A: Deploy with Render Blueprint (`render.yaml`)
1. Push this repository to GitHub.
2. In Render, click **New → Blueprint** and connect the repository.
3. Render automatically reads `render.yaml` (`rootDir: novartis-backend`, `PYTHON_VERSION: 3.11.11`, health check `/health`).

### Option B: Manual Render Web Service
- **Root Directory**: `novartis-backend`
- **Environment Variable**: `PYTHON_VERSION` = `3.11.11`
- **Build Command**:
  ```bash
  pip install --upgrade pip setuptools wheel && pip install --prefer-binary -r requirements.txt
  ```
- **Start Command**:
  ```bash
  uvicorn app.main:app --host 0.0.0.0 --port $PORT
  ```
- **Health Check Path**: `/health`

---

## Troubleshooting

- **`MODEL_NOT_LOADED` (HTTP 503)**: Ensure `app/models/breast_cancer_model.joblib` exists by running `python -m training.train`.
- **PowerShell activation blocked**: Run `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` or invoke `.\venv\Scripts\python.exe` directly.
- **Emulator cannot reach `127.0.0.1:8000`**: Inside Android Emulator, `127.0.0.1` refers to the emulator itself; use `http://10.0.2.2:8000/` and ensure `10.0.2.2` is listed in `ALLOWED_ORIGINS`.
- **Legacy `.xls` upload fails**: Ensure `xlrd==2.0.1` is installed (`pip install -r requirements.txt`).

---

## Medical Disclaimer

This software is provided solely as a research and decision-support engineering prototype. It is **not** approved or cleared as a medical device, does not establish a clinical diagnosis or cancer progression prognosis, and must not be used to make treatment decisions. Always consult qualified oncology and healthcare professionals.
