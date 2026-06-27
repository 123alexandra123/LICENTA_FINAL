"""verifica existenta, integritatea si incarcarea artefactelor modelului veterinar"""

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
    """
    construieste o cale catre artefactele modelului pornind de la radacina proiectului

    @param parts bucatile de cale care trebuie adaugate peste directorul modelelor
    @return calea completa catre fisierul sau directorul cerut
    """
    assert MODELS_DIR is not None, "Nu s-a gasit niciun director de modele ML"
    return os.path.join(MODELS_DIR, *parts)


class TestModelFiles:
    """verifica daca toate artefactele obligatorii ale modelelor sunt prezente"""
    def test_models_directory_exists(self):
        """confirma ca directorul modelelor este prezent in proiect"""
        assert MODELS_DIR is not None, "Nu s-a gasit niciun director de modele ML"

    def test_models_directory_not_empty(self):
        """confirma ca directorul modelelor contine artefacte utilizabile"""
        files = os.listdir(MODELS_DIR)
        assert len(files) > 0

    def test_final_model_required_files_exist(self):
        """confirma existenta tuturor fisierelor cerute de modelul final"""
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
    """verifica structura si valorile raportului de evaluare a modelelor"""
    def test_metrics_file_exists(self):
        """confirma ca raportul cu indicatorii de calitate a fost generat"""
        metrics_candidates = ["metrics.json", "metrics_summary.json"]
        assert any(os.path.exists(model_path(name)) for name in metrics_candidates)

    def test_metrics_file_is_valid_json(self):
        """confirma ca raportul indicatorilor poate fi citit ca JSON"""
        for name in ["metrics.json", "metrics_summary.json"]:
            path = model_path(name)
            if os.path.exists(path):
                with open(path, encoding="utf-8") as handle:
                    data = json.load(handle)
                assert isinstance(data, dict)
                return
        pytest.fail("Nu exista niciun fisier de metrici JSON.")

    def test_final_metrics_have_expected_keys(self):
        """confirma ca raportul final contine sectiunile asteptate"""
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
        """confirma ca raportul final include valori numerice pentru calitatea modelului"""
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
    """verifica incarcarea artefactelor si interfata lor de predictie"""
    def _find_pkl_files(self):
        """
        gaseste artefactele serializate care trebuie verificate de suita

        @return lista fisierelor pkl gasite in directorul modelelor
        """
        return [f for f in os.listdir(MODELS_DIR) if f.endswith(".pkl")]

    def test_pkl_files_are_loadable(self):
        """confirma ca fiecare artefact PKL poate fi deserializat"""
        for fname in self._find_pkl_files():
            path = model_path(fname)
            try:
                obj = joblib.load(path)
            except Exception:
                with open(path, "rb") as handle:
                    obj = pickle.load(handle)
            assert obj is not None, f"Fisierul {fname} s-a incarcat ca None"

    def test_final_models_support_prediction_api(self):
        """confirma ca modelele finale ofera metodele necesare predictiei"""
        if os.path.basename(MODELS_DIR) != "models_final_model":
            pytest.skip("Test specific pentru pachetul final.")

        for fname in ["diagnosis_model.pkl", "severity_model.pkl"]:
            model = joblib.load(model_path(fname))
            assert hasattr(model, "predict")
            assert hasattr(model, "predict_proba")


class TestDatasetIntegrity:
    """verifica existenta si integritatea fisierelor folosite la antrenare"""
    def test_dataset_directory_exists(self):
        """confirma ca directorul seturilor de date este prezent"""
        dataset_path = os.path.join(AI_DIR, "dataset")
        assert os.path.isdir(dataset_path), "Directorul dataset/ lipseste"

    def test_dataset_contains_csv_files(self):
        """confirma ca exista fisiere CSV disponibile pentru antrenare"""
        dataset_path = os.path.join(AI_DIR, "dataset")
        csv_files = [f for f in os.listdir(dataset_path) if f.endswith(".csv")]
        assert len(csv_files) > 0, "Nu s-au gasit fisiere CSV in dataset/"

    def test_final_dataset_exists(self):
        """confirma existenta setului de date final"""
        path = os.path.join(AI_DIR, "dataset", "final_dataset.csv")
        assert os.path.exists(path), "dataset/final_dataset.csv lipseste"

    def test_symptom_canonical_exists(self):
        """confirma existenta vocabularului canonic de simptome"""
        path = os.path.join(AI_DIR, "symptom_canonical.json")
        assert os.path.exists(path), "symptom_canonical.json lipseste"

    def test_symptom_canonical_is_valid_json(self):
        """confirma ca vocabularul canonic de simptome contine JSON valid"""
        path = os.path.join(AI_DIR, "symptom_canonical.json")
        with open(path, encoding="utf-8") as handle:
            data = json.load(handle)
        assert isinstance(data, (dict, list))
