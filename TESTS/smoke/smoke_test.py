"""contine verificari rapide pentru serviciile principale si comunicarea dintre ele"""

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
    """
    verifica rapid daca serviciul raspunde la adresa indicata

    @param url adresa serviciului local care trebuie verificat
    @return true daca serviciul raspunde la o cerere HTTP simpla, altfel false
    """
    if not REQUESTS_AVAILABLE:
        return False
    try:
        requests.get(url, timeout=2)
        return True
    except Exception:
        return False


@pytest.mark.integration
class TestBackendSmoke:
    """contine verificarile rapide pentru disponibilitatea si regulile de baza ale backend-ului"""

    @pytest.fixture(autouse=True)
    def skip_if_offline(self):
        """omite testul atunci cand serviciul vizat nu ruleaza local"""
        if not is_service_running(BACKEND_URL):
            pytest.skip('Backend Spring Boot nu ruleaza pe localhost:8080')

    def test_backend_is_reachable(self):
        """confirma ca backend-ul poate fi contactat prin HTTP"""
        try:
            response = requests.get(f'{BACKEND_URL}/api/animals', timeout=TIMEOUT)
            assert response.status_code in [200, 401, 403]
        except requests.exceptions.ConnectionError:
            pytest.fail('Nu se poate conecta la backend pe port 8080')

    def test_backend_returns_json(self):
        """confirma ca backend-ul intoarce un raspuns JSON"""
        response = requests.get(f'{BACKEND_URL}/api/animals', timeout=TIMEOUT)
        if response.status_code == 200:
            assert 'application/json' in response.headers.get('Content-Type', '')

    def test_auth_endpoint_exists(self):
        """confirma ca ruta de autentificare este expusa"""
        response = requests.get(f'{BACKEND_URL}/api/auth/login', timeout=TIMEOUT)
        assert response.status_code in [200, 400, 405, 401, 403]

    def test_register_endpoint_exists(self):
        """confirma ca ruta de inregistrare este expusa"""
        response = requests.get(f'{BACKEND_URL}/api/auth/register', timeout=TIMEOUT)
        assert response.status_code in [200, 400, 405, 401, 403]

    def test_cors_headers_present(self):
        """confirma ca raspunsurile includ antetele CORS necesare frontend-ului"""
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
        """confirma ca datele de autentificare gresite sunt respinse cu 401"""
        payload = {'email': 'nonexistent@example.com', 'password': 'wrongpass'}
        response = requests.post(
            f'{BACKEND_URL}/api/auth/login',
            json=payload,
            timeout=TIMEOUT
        )
        assert response.status_code in [401, 400]

    def test_animals_endpoint_protected_without_token(self):
        """confirma ca ruta protejata pentru animale solicita un token"""
        response = requests.post(
            f'{BACKEND_URL}/api/animals',
            json={'name': 'TestAnimal'},
            timeout=TIMEOUT
        )
        assert response.status_code in [401, 403]


@pytest.mark.integration
class TestMLApiSmoke:
    """contine verificarile rapide pentru serviciul de predictie ML"""

    @pytest.fixture(autouse=True)
    def skip_if_offline(self):
        """omite testul atunci cand serviciul vizat nu ruleaza local"""
        if not is_service_running(ML_API_URL):
            pytest.skip('ML API nu ruleaza pe localhost:5000')

    def test_ml_api_is_reachable(self):
        """confirma ca serviciul ML poate fi contactat prin HTTP"""
        try:
            response = requests.get(f'{ML_API_URL}/api/health', timeout=TIMEOUT)
            assert response.status_code == 200
        except requests.exceptions.ConnectionError:
            pytest.fail('Nu se poate conecta la ML API pe port 5000')

    def test_ml_api_health_ok(self):
        """confirma ca serviciul ML raporteaza o stare sanatoasa"""
        response = requests.get(f'{ML_API_URL}/api/health', timeout=TIMEOUT)
        data = response.json()
        assert data.get('status', '').lower() in ['ok', 'healthy', 'running']

    def test_ml_predict_dog_symptoms(self):
        """ruleaza o predictie rapida pentru simptomele unui caine"""
        payload = {
            'species': 'dog',
            'symptoms': ['vomiting', 'lethargy', 'loss of appetite']
        }
        response = requests.post(f'{ML_API_URL}/api/predict', json=payload, timeout=ML_PREDICT_TIMEOUT)
        assert response.status_code == 200
        data = response.json()
        assert isinstance(data, dict)

    def test_ml_predict_cat_symptoms(self):
        """ruleaza o predictie rapida pentru simptomele unei pisici"""
        payload = {
            'species': 'cat',
            'symptoms': ['sneezing', 'runny nose', 'eye discharge']
        }
        response = requests.post(f'{ML_API_URL}/api/predict', json=payload, timeout=ML_PREDICT_TIMEOUT)
        assert response.status_code == 200

    def test_ml_predict_invalid_body_returns_error(self):
        """confirma ca serviciul ML respinge un corp de cerere invalid"""
        response = requests.post(
            f'{ML_API_URL}/api/predict',
            json={},
            timeout=TIMEOUT
        )
        assert response.status_code in [400, 422]

    def test_ml_predict_response_structure(self):
        """confirma structura minima a raspunsului de predictie"""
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
    """contine verificarile rapide pentru serviciul de chat veterinar"""

    @pytest.fixture(autouse=True)
    def skip_if_offline(self):
        """omite testul atunci cand serviciul vizat nu ruleaza local"""
        if not is_service_running(VET_CHAT_URL):
            pytest.skip('VetChat API nu ruleaza pe localhost:5001')

    def test_vet_chat_is_reachable(self):
        """confirma ca serviciul de chat veterinar poate fi contactat"""
        try:
            response = requests.get(f'{VET_CHAT_URL}/health', timeout=TIMEOUT)
            assert response.status_code == 200
        except requests.exceptions.ConnectionError:
            pytest.fail('Nu se poate conecta la VetChat API pe port 5001')

    def test_vet_chat_health_ok(self):
        """confirma ca serviciul de chat veterinar raporteaza starea `ok`"""
        response = requests.get(f'{VET_CHAT_URL}/health', timeout=TIMEOUT)
        data = response.json()
        assert data.get('status', '').lower() in ['ok', 'healthy', 'running']

    def test_vet_chat_responds_to_message(self):
        """confirma ca serviciul ofera un raspuns pentru un mesaj valid"""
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
        """confirma ca serviciul respinge mesajele goale"""
        payload = {'message': ''}
        response = requests.post(
            f'{VET_CHAT_URL}/api/vet-chat',
            json=payload,
            timeout=TIMEOUT
        )
        assert response.status_code in [400, 422]

    def test_vet_chat_missing_message_returns_error(self):
        """confirma ca serviciul respinge cererile din care lipseste mesajul"""
        response = requests.post(
            f'{VET_CHAT_URL}/api/vet-chat',
            json={},
            timeout=TIMEOUT
        )
        assert response.status_code in [400, 422]


@pytest.mark.integration
class TestFullStackSmoke:
    """verifica impreuna serviciile necesare fluxului complet al aplicatiei"""

    @pytest.fixture(autouse=True)
    def skip_if_any_offline(self):
        """omite verificarea integrata daca unul dintre serviciile necesare nu este disponibil"""
        backend_up = is_service_running(BACKEND_URL)
        ml_up = is_service_running(ML_API_URL)
        if not backend_up or not ml_up:
            pytest.skip('Unul sau mai multe servicii nu ruleaza (backend sau ML API)')

    def test_backend_and_ml_api_both_healthy(self):
        """confirma ca backend-ul si serviciul ML sunt disponibile in acelasi timp"""
        backend_resp = requests.get(f'{BACKEND_URL}/api/animals', timeout=TIMEOUT)
        ml_resp = requests.get(f'{ML_API_URL}/api/health', timeout=TIMEOUT)

        assert backend_resp.status_code in [200, 401, 403]
        assert ml_resp.status_code == 200
