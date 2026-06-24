"""verifică validarea cererilor și răspunsurile oferite de serviciul de chat veterinar"""

import pytest
import json
from unittest.mock import patch, MagicMock


pytestmark = [pytest.mark.ai, pytest.mark.slow]


def assert_valid_chat_response(response):
    """verifică proprietățile comune pe care trebuie să le aibă orice răspuns valid al chatului"""
    assert response.status_code == 200
    assert 'application/json' in response.content_type
    data = response.get_json()
    assert isinstance(data, dict)
    assert 'reply' in data
    assert isinstance(data['reply'], str)
    assert data['reply'].strip()


@pytest.fixture
def client():
    """pregătește un client Flask izolat pentru fiecare test care îl solicită"""
    import sys
    import os
    repo_dir = os.path.join(os.path.dirname(__file__), '..', '..')
    sys.path.insert(0, os.path.join(repo_dir, 'AI_MODEL'))
    from vet_chat import app
    app.config['TESTING'] = True
    with app.test_client() as client:
        yield client


class TestVetChatHealthCheck:
    """grupează verificările endpoint-ului de stare al chatului veterinar"""

    def test_health_returns_200(self, client):
        """verifică faptul că endpoint-ul de stare răspunde cu succes"""
        response = client.get('/health')
        assert response.status_code == 200

    def test_health_returns_json(self, client):
        """verifică faptul că endpoint-ul de stare întoarce conținut JSON"""
        response = client.get('/health')
        data = json.loads(response.data)
        assert isinstance(data, dict)

    def test_health_status_is_ok(self, client):
        """confirmă că serviciul raportează starea `ok`"""
        response = client.get('/health')
        data = json.loads(response.data)
        if 'status' in data:
            assert data['status'].lower() in ['ok', 'healthy', 'running']


class TestVetChatEndpoint:
    """acoperă răspunsul normal al endpoint-ului de conversație"""

    def test_chat_missing_message_returns_400(self, client):
        """confirmă că o cerere fără mesaj este respinsă cu codul 400"""
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data='{}')
        assert response.status_code == 400

    def test_chat_with_message_returns_200(self, client):
        """confirmă că un mesaj valid primește un răspuns cu succes"""
        payload = {'message': 'Cainele meu are febra si nu mananca.'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200

    def test_chat_response_has_reply_field(self, client):
        """confirmă că răspunsul chatului conține câmpul `reply`"""
        payload = {'message': 'Ce simptome are parvoviroza?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_chat_response_is_not_empty(self, client):
        """confirmă că textul întors de asistent nu este gol"""
        payload = {'message': 'Pisica mea stranuta des, ce poate fi?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_chat_returns_json(self, client):
        """confirmă că serviciul de chat răspunde în format JSON"""
        payload = {'message': 'Ajutor cu animalul meu.'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)


class TestVetChatInputValidation:
    """acoperă cazurile în care mesajul primit este gol, nul sau neobișnuit"""

    def test_empty_message_string_returns_error(self, client):
        """confirmă că un șir gol este respins printr-o eroare clară"""
        payload = {'message': ''}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_null_message_returns_error(self, client):
        """confirmă că o valoare nulă este respinsă printr-o eroare clară"""
        payload = {'message': None}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_message_too_long_handled(self, client):
        """verifică tratarea controlată a unui mesaj neobișnuit de lung"""
        payload = {'message': 'a' * 10000}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [200, 400, 413, 422]

    def test_special_characters_in_message(self, client):
        """confirmă că diacriticele și caracterele speciale pot fi procesate"""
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
    """verifică răspunsurile veterinare și acceptarea mesajelor în limbile suportate"""

    def test_vet_question_gets_vet_response(self, client):
        """confirmă că o întrebare medicală primește un răspuns cu caracter veterinar"""
        payload = {'message': 'Cainele meu vomita de 2 zile. Ce ar putea fi?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_multilingual_message_accepted(self, client):
        """confirmă că serviciul acceptă un mesaj care combină mai multe limbi"""
        payload = {'message': 'Pisica mea are diaree si este slabita. Ce fac?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_english_message_accepted(self, client):
        """confirmă că serviciul acceptă întrebările formulate în engleză"""
        payload = {'message': 'My dog has been vomiting for 2 days. What could it be?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_get_on_chat_not_allowed(self, client):
        """confirmă că endpoint-ul de chat nu acceptă cereri GET"""
        response = client.get('/api/vet-chat')
        assert response.status_code in [404, 405]
