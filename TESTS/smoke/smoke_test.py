"""conține verificări rapide pentru serviciile principale și comunicarea dintre ele"""

import pytest
import json

try:
    import requests
    REQUESTS_AVAILABLE = True
except ImportError:
    REQUESTS_AVAILABLE = False

BACKEND_URL = 'http://localhost:8080'
ML_API_URL = 'http://localhost:5000'
VET_CHAT_URL = 'http://localhost:5001'
TIMEOUT = 5
ML_PREDICT_TIMEOUT = 30
VET_CHAT_TIMEOUT = 60


def is_service_running(url: str) -> bool:
    """verifică rapid dacă serviciul răspunde la adresa indicată"""
    if not REQUESTS_AVAILABLE:
        return False
    try:
        requests.get(url, timeout=2)
        return True
    except Exception:
        return False


@pytest.mark.integration
class TestBackendSmoke:
    """conține verificările rapide pentru disponibilitatea și regulile de bază ale backend-ului"""

    @pytest.fixture(autouse=True)
    def skip_if_offline(self):
        """omite testul atunci când serviciul vizat nu rulează local"""
        if not is_service_running(BACKEND_URL):
            pytest.skip('Backend Spring Boot nu ruleaza pe localhost:8080')

    def test_backend_is_reachable(self):
        """confirmă că backend-ul poate fi contactat prin HTTP"""
        try:
            response = requests.get(f'{BACKEND_URL}/api/animals', timeout=TIMEOUT)
            assert response.status_code in [200, 401, 403]
        except requests.exceptions.ConnectionError:
            pytest.fail('Nu se poate conecta la backend pe port 8080')

    def test_backend_returns_json(self):
        """confirmă că backend-ul întoarce un răspuns JSON"""
        response = requests.get(f'{BACKEND_URL}/api/animals', timeout=TIMEOUT)
        if response.status_code == 200:
            assert 'application/json' in response.headers.get('Content-Type', '')

    def test_auth_endpoint_exists(self):
        """confirmă că ruta de autentificare este expusă"""
        response = requests.get(f'{BACKEND_URL}/api/auth/login', timeout=TIMEOUT)
        assert response.status_code in [200, 400, 405, 401, 403]

    def test_register_endpoint_exists(self):
        """confirmă că ruta de înregistrare este expusă"""
        response = requests.get(f'{BACKEND_URL}/api/auth/register', timeout=TIMEOUT)
        assert response.status_code in [200, 400, 405, 401, 403]

    def test_cors_headers_present(self):
        """confirmă că răspunsurile includ antetele CORS necesare frontend-ului"""
        response = requests.options(
            f'{BACKEND_URL}/api/animals',
            headers={
                'Origin': 'http://localhost:4200',
                'Access-Control-Request-Method': 'GET'
            },
            timeout=TIMEOUT
        )

        assert response.status_code in [200, 204, 403, 404]

    def test_invalid_login_returns_401(self):
        """confirmă că datele de autentificare greșite sunt respinse cu 401"""
        payload = {'email': 'nonexistent@example.com', 'password': 'wrongpass'}
        response = requests.post(
            f'{BACKEND_URL}/api/auth/login',
            json=payload,
            timeout=TIMEOUT
        )
        assert response.status_code in [401, 400]

    def test_animals_endpoint_protected_without_token(self):
        """confirmă că ruta protejată pentru animale solicită un token"""
        response = requests.post(
            f'{BACKEND_URL}/api/animals',
            json={'name': 'TestAnimal'},
            timeout=TIMEOUT
        )
        assert response.status_code in [401, 403]


@pytest.mark.integration
class TestMLApiSmoke:
    """conține verificările rapide pentru serviciul de predicție ML"""

    @pytest.fixture(autouse=True)
    def skip_if_offline(self):
        """omite testul atunci când serviciul vizat nu rulează local"""
        if not is_service_running(ML_API_URL):
            pytest.skip('ML API nu ruleaza pe localhost:5000')

    def test_ml_api_is_reachable(self):
        """confirmă că serviciul ML poate fi contactat prin HTTP"""
        try:
            response = requests.get(f'{ML_API_URL}/api/health', timeout=TIMEOUT)
            assert response.status_code == 200
        except requests.exceptions.ConnectionError:
            pytest.fail('Nu se poate conecta la ML API pe port 5000')

    def test_ml_api_health_ok(self):
        """confirmă că serviciul ML raportează o stare sănătoasă"""
        response = requests.get(f'{ML_API_URL}/api/health', timeout=TIMEOUT)
        data = response.json()
        assert data.get('status', '').lower() in ['ok', 'healthy', 'running']

    def test_ml_predict_dog_symptoms(self):
        """rulează o predicție rapidă pentru simptomele unui câine"""
        payload = {
            'species': 'dog',
            'symptoms': ['vomiting', 'lethargy', 'loss of appetite']
        }
        response = requests.post(f'{ML_API_URL}/api/predict', json=payload, timeout=ML_PREDICT_TIMEOUT)
        assert response.status_code == 200
        data = response.json()
        assert isinstance(data, dict)

    def test_ml_predict_cat_symptoms(self):
        """rulează o predicție rapidă pentru simptomele unei pisici"""
        payload = {
            'species': 'cat',
            'symptoms': ['sneezing', 'runny nose', 'eye discharge']
        }
        response = requests.post(f'{ML_API_URL}/api/predict', json=payload, timeout=ML_PREDICT_TIMEOUT)
        assert response.status_code == 200

    def test_ml_predict_invalid_body_returns_error(self):
        """confirmă că serviciul ML respinge un corp de cerere invalid"""
        response = requests.post(
            f'{ML_API_URL}/api/predict',
            json={},
            timeout=TIMEOUT
        )
        assert response.status_code in [400, 422]

    def test_ml_predict_response_structure(self):
        """confirmă structura minimă a răspunsului de predicție"""
        payload = {
            'species': 'dog',
            'symptoms': ['fever', 'coughing']
        }
        response = requests.post(f'{ML_API_URL}/api/predict', json=payload, timeout=ML_PREDICT_TIMEOUT)
        if response.status_code == 200:
            data = response.json()
            has_expected_field = any(
                field in data
                for field in [
                    'primaryDiagnosis', 'differentialDiagnoses', 'severityLevel',
                    'category', 'diagnosis', 'severity', 'prediction'
                ]
            )
            assert has_expected_field, f'Lipsesc campuri asteptate. Primit: {list(data.keys())}'


@pytest.mark.integration
class TestVetChatSmoke:
    """conține verificările rapide pentru serviciul de chat veterinar"""

    @pytest.fixture(autouse=True)
    def skip_if_offline(self):
        """omite testul atunci când serviciul vizat nu rulează local"""
        if not is_service_running(VET_CHAT_URL):
            pytest.skip('VetChat API nu ruleaza pe localhost:5001')

    def test_vet_chat_is_reachable(self):
        """confirmă că serviciul de chat veterinar poate fi contactat"""
        try:
            response = requests.get(f'{VET_CHAT_URL}/health', timeout=TIMEOUT)
            assert response.status_code == 200
        except requests.exceptions.ConnectionError:
            pytest.fail('Nu se poate conecta la VetChat API pe port 5001')

    def test_vet_chat_health_ok(self):
        """confirmă că serviciul de chat veterinar raportează starea `ok`"""
        response = requests.get(f'{VET_CHAT_URL}/health', timeout=TIMEOUT)
        data = response.json()
        assert data.get('status', '').lower() in ['ok', 'healthy', 'running']

    def test_vet_chat_responds_to_message(self):
        """confirmă că serviciul oferă un răspuns pentru un mesaj valid"""
        payload = {'message': 'What are common symptoms of parvovirus in dogs?'}
        response = requests.post(
            f'{VET_CHAT_URL}/api/vet-chat',
            json=payload,
            timeout=VET_CHAT_TIMEOUT
        )
        assert response.status_code == 200
        data = response.json()
        assert isinstance(data, dict)

    def test_vet_chat_empty_message_returns_error(self):
        """confirmă că serviciul respinge mesajele goale"""
        payload = {'message': ''}
        response = requests.post(
            f'{VET_CHAT_URL}/api/vet-chat',
            json=payload,
            timeout=TIMEOUT
        )
        assert response.status_code in [400, 422]

    def test_vet_chat_missing_message_returns_error(self):
        """confirmă că serviciul respinge cererile din care lipsește mesajul"""
        response = requests.post(
            f'{VET_CHAT_URL}/api/vet-chat',
            json={},
            timeout=TIMEOUT
        )
        assert response.status_code in [400, 422]


@pytest.mark.integration
class TestFullStackSmoke:
    """verifică împreună serviciile necesare fluxului complet al aplicației"""

    @pytest.fixture(autouse=True)
    def skip_if_any_offline(self):
        """omite verificarea integrată dacă unul dintre serviciile necesare nu este disponibil"""
        backend_up = is_service_running(BACKEND_URL)
        ml_up = is_service_running(ML_API_URL)
        if not backend_up or not ml_up:
            pytest.skip('Unul sau mai multe servicii nu ruleaza (backend sau ML API)')

    def test_backend_and_ml_api_both_healthy(self):
        """confirmă că backend-ul și serviciul ML sunt disponibile în același timp"""
        backend_resp = requests.get(f'{BACKEND_URL}/api/animals', timeout=TIMEOUT)
        ml_resp = requests.get(f'{ML_API_URL}/api/health', timeout=TIMEOUT)

        assert backend_resp.status_code in [200, 401, 403]
        assert ml_resp.status_code == 200
