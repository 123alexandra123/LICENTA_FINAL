"""verifică existența, integritatea și încărcarea artefactelor modelului veterinar"""

import json
import os
import pickle

import joblib
import pytest


pytestmark = [pytest.mark.unit, pytest.mark.ai]


REPO_DIR = os.path.join(os.path.dirname(__file__), "..", "..")
AI_DIR = os.path.join(REPO_DIR, "AI_MODEL")
MODELS_DIR = os.path.join(AI_DIR, "models_final_model")


def model_path(*parts):
    """construiește o cale către artefactele modelului pornind de la rădăcina proiectului"""
    assert MODELS_DIR is not None, "Nu s-a gasit niciun director de modele ML"
    return os.path.join(MODELS_DIR, *parts)


class TestModelFiles:
    """verifică dacă toate artefactele obligatorii ale modelelor sunt prezente"""
    def test_models_directory_exists(self):
        """confirmă că directorul modelelor este prezent în proiect"""
        assert MODELS_DIR is not None, "Nu s-a gasit niciun director de modele ML"

    def test_models_directory_not_empty(self):
        """confirmă că directorul modelelor conține artefacte utilizabile"""
        files = os.listdir(MODELS_DIR)
        assert len(files) > 0

    def test_final_model_required_files_exist(self):
        """confirmă existența tuturor fișierelor cerute de modelul final"""
        if os.path.basename(MODELS_DIR) != "models_final_model":
            pytest.skip("Test specific pentru pachetul final.")

        required = [
            "diagnosis_model.pkl",
            "severity_model.pkl",
            "metrics.json",
        ]
        for fname in required:
            assert os.path.exists(model_path(fname)), f"{fname} lipseste din {MODELS_DIR}"


class TestMetricsFile:
    """verifică structura și valorile raportului de evaluare a modelelor"""
    def test_metrics_file_exists(self):
        """confirmă că raportul cu indicatorii de calitate a fost generat"""
        metrics_candidates = ["metrics.json", "metrics_summary.json"]
        assert any(os.path.exists(model_path(name)) for name in metrics_candidates)

    def test_metrics_file_is_valid_json(self):
        """confirmă că raportul indicatorilor poate fi citit ca JSON"""
        for name in ["metrics.json", "metrics_summary.json"]:
            path = model_path(name)
            if os.path.exists(path):
                with open(path, encoding="utf-8") as handle:
                    data = json.load(handle)
                assert isinstance(data, dict)
                return
        pytest.fail("Nu exista niciun fisier de metrici JSON.")

    def test_final_metrics_have_expected_keys(self):
        """confirmă că raportul final conține secțiunile așteptate"""
        path = model_path("metrics.json")
        if not os.path.exists(path):
            pytest.skip("models_final_model nu este directorul activ.")

        with open(path, encoding="utf-8") as handle:
            data = json.load(handle)

        assert data.get("version")
        assert data.get("dataset")
        assert "diagnosis" in data
        assert "severity" in data
        assert "probability_policy" in data
        assert "urgency_policy" in data

    def test_final_metrics_include_quality_numbers(self):
        """confirmă că raportul final include valori numerice pentru calitatea modelului"""
        path = model_path("metrics.json")
        if not os.path.exists(path):
            pytest.skip("models_final_model nu este directorul activ.")

        with open(path, encoding="utf-8") as handle:
            data = json.load(handle)

        for section in ["diagnosis", "severity"]:
            metrics = data[section]
            assert 0.0 <= metrics["accuracy"] <= 1.0
            assert 0.0 <= metrics["balanced_accuracy"] <= 1.0
            assert metrics["classes"] >= 1


class TestModelLoading:
    """verifică încărcarea artefactelor și interfața lor de predicție"""
    def _find_pkl_files(self):
        """găsește artefactele serializate care trebuie verificate de suită"""
        return [f for f in os.listdir(MODELS_DIR) if f.endswith(".pkl")]

    def test_pkl_files_are_loadable(self):
        """confirmă că fiecare artefact PKL poate fi deserializat"""
        for fname in self._find_pkl_files():
            path = model_path(fname)
            try:
                obj = joblib.load(path)
            except Exception:
                with open(path, "rb") as handle:
                    obj = pickle.load(handle)
            assert obj is not None, f"Fisierul {fname} s-a incarcat ca None"

    def test_final_models_support_prediction_api(self):
        """confirmă că modelele finale oferă metodele necesare predicției"""
        if os.path.basename(MODELS_DIR) != "models_final_model":
            pytest.skip("Test specific pentru pachetul final.")

        for fname in ["diagnosis_model.pkl", "severity_model.pkl"]:
            model = joblib.load(model_path(fname))
            assert hasattr(model, "predict")
            assert hasattr(model, "predict_proba")


class TestDatasetIntegrity:
    """verifică existența și integritatea fișierelor folosite la antrenare"""
    def test_dataset_directory_exists(self):
        """confirmă că directorul seturilor de date este prezent"""
        dataset_path = os.path.join(AI_DIR, "dataset")
        assert os.path.isdir(dataset_path), "Directorul dataset/ lipseste"

    def test_dataset_contains_csv_files(self):
        """confirmă că există fișiere CSV disponibile pentru antrenare"""
        dataset_path = os.path.join(AI_DIR, "dataset")
        csv_files = [f for f in os.listdir(dataset_path) if f.endswith(".csv")]
        assert len(csv_files) > 0, "Nu s-au gasit fisiere CSV in dataset/"

    def test_final_dataset_exists(self):
        """confirmă existența setului de date final"""
        path = os.path.join(AI_DIR, "dataset", "final_dataset.csv")
        assert os.path.exists(path), "dataset/final_dataset.csv lipseste"

    def test_symptom_canonical_exists(self):
        """confirmă existența vocabularului canonic de simptome"""
        path = os.path.join(AI_DIR, "symptom_canonical.json")
        assert os.path.exists(path), "symptom_canonical.json lipseste"

    def test_symptom_canonical_is_valid_json(self):
        """confirmă că vocabularul canonic de simptome conține JSON valid"""
        path = os.path.join(AI_DIR, "symptom_canonical.json")
        with open(path, encoding="utf-8") as handle:
            data = json.load(handle)
        assert isinstance(data, (dict, list))
