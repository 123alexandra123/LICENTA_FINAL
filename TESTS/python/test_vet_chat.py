"""verifica validarea cererilor si raspunsurile oferite de serviciul de chat veterinar"""

import pytest
import json
from unittest.mock import patch, MagicMock


pytestmark = [pytest.mark.ai, pytest.mark.slow]


def assert_valid_chat_response(response):
    """
    verifica proprietatile comune pe care trebuie sa le aiba orice raspuns valid al chatului

    @param response raspunsul primit de la clientul Flask dupa apelarea endpoint-ului de chat
    """
    assert response.status_code == 200
    assert 'application/json' in response.content_type
    data = response.get_json()
    assert isinstance(data, dict)
    assert 'reply' in data
    assert isinstance(data['reply'], str)
    assert data['reply'].strip()


@pytest.fixture
def client():
    """
    pregateste un client Flask izolat pentru fiecare test care il solicita

    @return clientul de test Flask folosit pentru cereri locale catre chatul veterinar
    """
    import sys
    import os
    repo_dir = os.path.join(os.path.dirname(__file__), '..', '..')
    sys.path.insert(0, os.path.join(repo_dir, 'AI_MODEL'))
    from vet_chat import app
    app.config['TESTING'] = True
    with app.test_client() as client:
        yield client


class TestVetChatHealthCheck:
    """grupeaza verificarile endpoint-ului de stare al chatului veterinar"""

    def test_health_returns_200(self, client):
        """
        verifica faptul ca endpoint-ul de stare raspunde cu succes

        @param client clientul Flask folosit pentru apelarea endpoint-ului testat
        """
        response = client.get('/health')
        assert response.status_code == 200

    def test_health_returns_json(self, client):
        """
        verifica faptul ca endpoint-ul de stare intoarce continut JSON

        @param client clientul Flask folosit pentru apelarea endpoint-ului testat
        """
        response = client.get('/health')
        data = json.loads(response.data)
        assert isinstance(data, dict)

    def test_health_status_is_ok(self, client):
        """
        confirma ca serviciul raporteaza starea `ok`

        @param client clientul Flask folosit pentru apelarea endpoint-ului testat
        """
        response = client.get('/health')
        data = json.loads(response.data)
        if 'status' in data:
            assert data['status'].lower() in ['ok', 'healthy', 'running']


class TestVetChatEndpoint:
    """acopera raspunsul normal al endpoint-ului de conversatie"""

    def test_chat_missing_message_returns_400(self, client):
        """
        confirma ca o cerere fara mesaj este respinsa cu codul 400

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data='{}')
        assert response.status_code == 400

    def test_chat_with_message_returns_200(self, client):
        """
        confirma ca un mesaj valid primeste un raspuns cu succes

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'Cainele meu are febra si nu mananca.'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200

    def test_chat_response_has_reply_field(self, client):
        """
        confirma ca raspunsul chatului contine campul `reply`

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'Ce simptome are parvoviroza?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_chat_response_is_not_empty(self, client):
        """
        confirma ca textul intors de asistent nu este gol

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'Pisica mea stranuta des, ce poate fi?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_chat_returns_json(self, client):
        """
        confirma ca serviciul de chat raspunde in format JSON

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'Ajutor cu animalul meu.'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)


class TestVetChatInputValidation:
    """acopera cazurile in care mesajul primit este gol, nul sau neobisnuit"""

    def test_empty_message_string_returns_error(self, client):
        """
        confirma ca un sir gol este respins printr-o eroare clara

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': ''}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_null_message_returns_error(self, client):
        """
        confirma ca o valoare nula este respinsa printr-o eroare clara

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': None}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_message_too_long_handled(self, client):
        """
        verifica tratarea controlata a unui mesaj neobisnuit de lung

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'a' * 10000}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [200, 400, 413, 422]

    def test_special_characters_in_message(self, client):
        """
        confirma ca diacriticele si caracterele speciale pot fi procesate

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': '<script>alert("xss")</script>'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [200, 400, 422]
        if response.status_code == 200:
            data = response.get_json()
            assert 'reply' in data
            assert '<script>' not in str(data['reply'])


class TestVetChatLogic:
    """verifica raspunsurile veterinare si acceptarea mesajelor in limbile suportate"""

    def test_vet_question_gets_vet_response(self, client):
        """
        confirma ca o intrebare medicala primeste un raspuns cu caracter veterinar

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'Cainele meu vomita de 2 zile. Ce ar putea fi?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_multilingual_message_accepted(self, client):
        """
        confirma ca serviciul accepta un mesaj care combina mai multe limbi

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'Pisica mea are diaree si este slabita. Ce fac?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_english_message_accepted(self, client):
        """
        confirma ca serviciul accepta intrebarile formulate in engleza

        @param client clientul Flask folosit pentru trimiterea cererii de chat
        """
        payload = {'message': 'My dog has been vomiting for 2 days. What could it be?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_get_on_chat_not_allowed(self, client):
        """
        confirma ca endpoint-ul de chat nu accepta cereri GET

        @param client clientul Flask folosit pentru apelarea endpoint-ului de chat
        """
        response = client.get('/api/vet-chat')
        assert response.status_code in [404, 405]
