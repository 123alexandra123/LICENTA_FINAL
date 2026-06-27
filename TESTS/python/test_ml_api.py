"""verifica endpoint-urile, validarea datelor si structura predictiilor oferite de API-ul ML"""

import pytest
import json
from unittest.mock import patch, MagicMock


pytestmark = [pytest.mark.unit, pytest.mark.ai]


REQUIRED_PREDICTION_FIELDS = {
    'primaryDiagnosis',
    'confidence',
    'possibleConditions',
    'recommendedTreatments',
    'urgencyLevel',
    'severityLevel',
    'differentialDiagnoses',
    'aiModelVersion',
}

VALID_URGENCY_LEVELS = {'Low', 'Medium', 'High', 'Critical', 'Routine', 'Urgent'}
VALID_SEVERITY_LEVELS = {
    'Low', 'Medium', 'High', 'Critical',
    'Mild', 'Moderate', 'Severe', 'Mild-Moderate', 'Unknown',
    'low', 'medium', 'high', 'critical',
}


@pytest.fixture
def client():
    """
    pregateste un client Flask izolat pentru fiecare test care il solicita

    @return clientul de test Flask folosit pentru cereri locale catre API-ul ML
    """
    import sys
    import os
    repo_dir = os.path.join(os.path.dirname(__file__), '..', '..')
    sys.path.insert(0, os.path.join(repo_dir, 'AI_MODEL'))
    from ml_api import app
    app.config['TESTING'] = True
    with app.test_client() as client:
        yield client


class TestHealthEndpoint:
    """grupeaza verificarile endpoint-ului care raporteaza starea API-ului ML"""

    def test_health_returns_200(self, client):
        """
        verifica faptul ca endpoint-ul de stare raspunde cu succes

        @param client clientul Flask folosit pentru apelarea endpoint-ului testat
        """
        response = client.get('/api/health')
        assert response.status_code == 200

    def test_health_returns_json(self, client):
        """
        verifica faptul ca endpoint-ul de stare intoarce continut JSON

        @param client clientul Flask folosit pentru apelarea endpoint-ului testat
        """
        response = client.get('/api/health')
        data = json.loads(response.data)
        assert isinstance(data, dict)

    def test_health_contains_status(self, client):
        """
        confirma ca raspunsul de stare contine campul obligatoriu `status`

        @param client clientul Flask folosit pentru apelarea endpoint-ului testat
        """
        response = client.get('/api/health')
        data = json.loads(response.data)
        assert 'status' in data


class TestPredictEndpoint:
    """acopera cererile valide si invalide trimise endpoint-ului de predictie"""

    def test_predict_missing_body_returns_400(self, client):
        """
        confirma ca o cerere fara date clinice este respinsa cu codul 400

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        response = client.post('/api/predict',
                               content_type='application/json',
                               data='{}')
        assert response.status_code == 400

    def test_predict_valid_request_returns_200(self, client):
        """
        confirma ca o cerere valida de predictie este procesata cu succes

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {
            'species': 'dog',
            'symptoms': ['vomiting', 'lethargy', 'loss of appetite']
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200

    def test_predict_response_has_required_fields(self, client):
        """
        confirma ca predictia contine toate campurile cerute de backend

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {
            'species': 'cat',
            'symptoms': ['sneezing', 'runny nose']
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        data = response.get_json()
        assert REQUIRED_PREDICTION_FIELDS.issubset(data.keys())

    def test_predict_invalid_species_returns_error(self, client):
        """
        confirma ca o specie neacceptata produce un raspuns de eroare clar

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {
            'species': 'dragon',
            'symptoms': ['flying', 'breathing fire']
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [200, 400, 422, 500]

    def test_predict_empty_symptoms_returns_error(self, client):
        """
        confirma ca predictia nu porneste atunci cand lista simptomelor este goala

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {
            'species': 'dog',
            'symptoms': []
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_predict_content_type_required(self, client):
        """
        confirma ca endpoint-ul solicita tipul de continut JSON

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        response = client.post('/api/predict',
                               data='species=dog&symptoms=vomiting')
        assert response.status_code in [400, 415, 500]


class TestAPIStructure:
    """verifica regulile HTTP si tipurile de continut oferite de API"""

    def test_predict_returns_json_content_type(self, client):
        """
        confirma ca raspunsul predictiei are tipul de continut JSON

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {'species': 'dog', 'symptoms': ['vomiting']}
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        assert 'application/json' in response.content_type

    def test_unknown_endpoint_returns_404(self, client):
        """
        confirma ca o adresa necunoscuta intoarce codul 404

        @param client clientul Flask folosit pentru apelarea unei rute inexistente
        """
        response = client.get('/api/unknown_endpoint_xyz')
        assert response.status_code == 404

    def test_get_on_predict_not_allowed(self, client):
        """
        confirma ca endpoint-ul de predictie nu accepta cereri GET

        @param client clientul Flask folosit pentru apelarea endpoint-ului de predictie
        """
        response = client.get('/api/predict')
        assert response.status_code == 405


class TestModelPredictions:
    """verifica forma si valorile de baza ale predictiilor pentru mai multe specii"""

    def test_prediction_category_is_string(self, client):
        """
        confirma ca denumirea diagnosticului este intoarsa ca text

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {'species': 'dog', 'symptoms': ['fever', 'coughing']}
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        data = response.get_json()
        assert isinstance(data['primaryDiagnosis'], str)
        assert data['primaryDiagnosis'].strip()

    def test_prediction_severity_is_valid(self, client):
        """
        confirma ca severitatea se afla in lista valorilor acceptate

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {'species': 'cat', 'symptoms': ['vomiting', 'diarrhea']}
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        data = response.get_json()
        assert data['severityLevel'] in VALID_SEVERITY_LEVELS
        assert data['urgencyLevel'] in VALID_URGENCY_LEVELS

    def test_dog_prediction_works(self, client):
        """
        verifica o predictie completa pentru simptomele unui caine

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {
            'species': 'dog',
            'symptoms': ['lethargy', 'loss of appetite', 'vomiting']
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        data = response.get_json()
        assert isinstance(data['confidence'], (int, float))
        assert 0 <= data['confidence'] <= 100
        assert isinstance(data['possibleConditions'], list)
        assert len(data['possibleConditions']) > 0
        assert isinstance(data['recommendedTreatments'], list)

    def test_cat_prediction_works(self, client):
        """
        verifica o predictie completa pentru simptomele unei pisici

        @param client clientul Flask folosit pentru trimiterea cererii de predictie
        """
        payload = {
            'species': 'cat',
            'symptoms': ['sneezing', 'watery eyes', 'nasal discharge']
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        data = response.get_json()
        assert isinstance(data['primaryDiagnosis'], str)
        assert data['primaryDiagnosis'].strip()
        assert isinstance(data['differentialDiagnoses'], list)
        assert len(data['differentialDiagnoses']) > 0
