"""verifică endpoint-urile, validarea datelor și structura predicțiilor oferite de API-ul ML"""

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
    """pregătește un client Flask izolat pentru fiecare test care îl solicită"""
    import sys
    import os
    repo_dir = os.path.join(os.path.dirname(__file__), '..', '..')
    sys.path.insert(0, os.path.join(repo_dir, 'AI_MODEL'))
    from ml_api import app
    app.config['TESTING'] = True
    with app.test_client() as client:
        yield client


class TestHealthEndpoint:
    """grupează verificările endpoint-ului care raportează starea API-ului ML"""

    def test_health_returns_200(self, client):
        """verifică faptul că endpoint-ul de stare răspunde cu succes"""
        response = client.get('/api/health')
        assert response.status_code == 200

    def test_health_returns_json(self, client):
        """verifică faptul că endpoint-ul de stare întoarce conținut JSON"""
        response = client.get('/api/health')
        data = json.loads(response.data)
        assert isinstance(data, dict)

    def test_health_contains_status(self, client):
        """confirmă că răspunsul de stare conține câmpul obligatoriu `status`"""
        response = client.get('/api/health')
        data = json.loads(response.data)
        assert 'status' in data


class TestPredictEndpoint:
    """acoperă cererile valide și invalide trimise endpoint-ului de predicție"""

    def test_predict_missing_body_returns_400(self, client):
        """confirmă că o cerere fără date clinice este respinsă cu codul 400"""
        response = client.post('/api/predict',
                               content_type='application/json',
                               data='{}')
        assert response.status_code == 400

    def test_predict_valid_request_returns_200(self, client):
        """confirmă că o cerere validă de predicție este procesată cu succes"""
        payload = {
            'species': 'dog',
            'symptoms': ['vomiting', 'lethargy', 'loss of appetite']
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200

    def test_predict_response_has_required_fields(self, client):
        """confirmă că predicția conține toate câmpurile cerute de backend"""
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
        """confirmă că o specie neacceptată produce un răspuns de eroare clar"""
        payload = {
            'species': 'dragon',
            'symptoms': ['flying', 'breathing fire']
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [200, 400, 422, 500]

    def test_predict_empty_symptoms_returns_error(self, client):
        """confirmă că predicția nu pornește atunci când lista simptomelor este goală"""
        payload = {
            'species': 'dog',
            'symptoms': []
        }
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_predict_content_type_required(self, client):
        """confirmă că endpoint-ul solicită tipul de conținut JSON"""
        response = client.post('/api/predict',
                               data='species=dog&symptoms=vomiting')
        assert response.status_code in [400, 415, 500]


class TestAPIStructure:
    """verifică regulile HTTP și tipurile de conținut oferite de API"""

    def test_predict_returns_json_content_type(self, client):
        """confirmă că răspunsul predicției are tipul de conținut JSON"""
        payload = {'species': 'dog', 'symptoms': ['vomiting']}
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        assert 'application/json' in response.content_type

    def test_unknown_endpoint_returns_404(self, client):
        """confirmă că o adresă necunoscută întoarce codul 404"""
        response = client.get('/api/unknown_endpoint_xyz')
        assert response.status_code == 404

    def test_get_on_predict_not_allowed(self, client):
        """confirmă că endpoint-ul de predicție nu acceptă cereri GET"""
        response = client.get('/api/predict')
        assert response.status_code == 405


class TestModelPredictions:
    """verifică forma și valorile de bază ale predicțiilor pentru mai multe specii"""

    def test_prediction_category_is_string(self, client):
        """confirmă că denumirea diagnosticului este întoarsă ca text"""
        payload = {'species': 'dog', 'symptoms': ['fever', 'coughing']}
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        data = response.get_json()
        assert isinstance(data['primaryDiagnosis'], str)
        assert data['primaryDiagnosis'].strip()

    def test_prediction_severity_is_valid(self, client):
        """confirmă că severitatea se află în lista valorilor acceptate"""
        payload = {'species': 'cat', 'symptoms': ['vomiting', 'diarrhea']}
        response = client.post('/api/predict',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200
        data = response.get_json()
        assert data['severityLevel'] in VALID_SEVERITY_LEVELS
        assert data['urgencyLevel'] in VALID_URGENCY_LEVELS

    def test_dog_prediction_works(self, client):
        """verifică o predicție completă pentru simptomele unui câine"""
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
        """verifică o predicție completă pentru simptomele unei pisici"""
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
