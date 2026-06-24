"""pregătește modelele veterinare finale și informațiile de care au nevoie la rulare"""

import json
from pathlib import Path

import joblib

import __main__
import train_final_model as final_training


BASE_DIR = Path(__file__).resolve().parent
SOURCE_DIR = BASE_DIR / "models_final_training"
OUTPUT_DIR = BASE_DIR / "models_final_model"
FINAL_DATASET_PATH = BASE_DIR / "dataset" / "final_dataset.csv"
SOURCE_DIR_LABEL = "AI_MODEL/models_final_training"
DATASET_LABEL = "AI_MODEL/dataset/final_dataset.csv"


def main() -> None:
    """pornește construirea modelului când fișierul este rulat direct"""
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    __main__.SpeciesConstrainedDiagnosisModel = final_training.SpeciesConstrainedDiagnosisModel

    diagnosis_wrapper = joblib.load(SOURCE_DIR / "diagnosis_model.pkl")
    severity_model = joblib.load(SOURCE_DIR / "severity_model.pkl")
    diagnosis_model = getattr(diagnosis_wrapper, "base_model", diagnosis_wrapper)

    joblib.dump(diagnosis_model, OUTPUT_DIR / "diagnosis_model.pkl", compress=3)
    joblib.dump(severity_model, OUTPUT_DIR / "severity_model.pkl", compress=3)

    summary = json.loads((SOURCE_DIR / "metrics_summary.json").read_text(encoding="utf-8"))
    metadata = {
        "version": "final-model-v1",
        "source_model_dir": SOURCE_DIR_LABEL,
        "dataset": DATASET_LABEL if FINAL_DATASET_PATH.exists() else summary.get("dataset"),
        "dataset_size": summary.get("dataset_size"),
        "train_size": summary.get("train_size"),
        "test_size": summary.get("test_size"),
        "diagnosis": summary.get("diagnosis", {}),
        "severity": summary.get("severity", {}),
        "probability_policy": {
            "HIGH": "confidence >= 85",
            "MEDIUM": "60 <= confidence < 85",
            "LOW": "35 <= confidence < 60",
            "VERY LOW": "confidence < 35",
        },
        "urgency_policy": {
            "Mild": "Low",
            "Moderate": "Medium",
            "Severe": "High",
            "Critical": "Critical",
        },
    }
    (OUTPUT_DIR / "metrics.json").write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    print(json.dumps(metadata, indent=2))


if __name__ == "__main__":
    main()
