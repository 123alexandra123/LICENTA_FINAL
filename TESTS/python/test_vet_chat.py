import pytest
import json
from unittest.mock import patch, MagicMock


pytestmark = [pytest.mark.ai, pytest.mark.slow]


def assert_valid_chat_response(response):
    assert response.status_code == 200
    assert 'application/json' in response.content_type
    data = response.get_json()
    assert isinstance(data, dict)
    assert 'reply' in data
    assert isinstance(data['reply'], str)
    assert data['reply'].strip()


@pytest.fixture
def client():
    import sys
    import os
    repo_dir = os.path.join(os.path.dirname(__file__), '..', '..')
    sys.path.insert(0, os.path.join(repo_dir, 'AI_MODEL'))
    from vet_chat import app
    app.config['TESTING'] = True
    with app.test_client() as client:
        yield client


class TestVetChatHealthCheck:

    def test_health_returns_200(self, client):
        response = client.get('/health')
        assert response.status_code == 200

    def test_health_returns_json(self, client):
        response = client.get('/health')
        data = json.loads(response.data)
        assert isinstance(data, dict)

    def test_health_status_is_ok(self, client):
        response = client.get('/health')
        data = json.loads(response.data)
        if 'status' in data:
            assert data['status'].lower() in ['ok', 'healthy', 'running']


class TestVetChatEndpoint:

    def test_chat_missing_message_returns_400(self, client):
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data='{}')
        assert response.status_code == 400

    def test_chat_with_message_returns_200(self, client):
        payload = {'message': 'Cainele meu are febra si nu mananca.'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code == 200

    def test_chat_response_has_reply_field(self, client):
        payload = {'message': 'Ce simptome are parvoviroza?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_chat_response_is_not_empty(self, client):
        payload = {'message': 'Pisica mea stranuta des, ce poate fi?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_chat_returns_json(self, client):
        payload = {'message': 'Ajutor cu animalul meu.'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)


class TestVetChatInputValidation:

    def test_empty_message_string_returns_error(self, client):
        payload = {'message': ''}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_null_message_returns_error(self, client):
        payload = {'message': None}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [400, 422]

    def test_message_too_long_handled(self, client):
        payload = {'message': 'a' * 10000}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert response.status_code in [200, 400, 413, 422]

    def test_special_characters_in_message(self, client):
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

    def test_vet_question_gets_vet_response(self, client):
        payload = {'message': 'Cainele meu vomita de 2 zile. Ce ar putea fi?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_multilingual_message_accepted(self, client):
        payload = {'message': 'Pisica mea are diaree si este slabita. Ce fac?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_english_message_accepted(self, client):
        payload = {'message': 'My dog has been vomiting for 2 days. What could it be?'}
        response = client.post('/api/vet-chat',
                               content_type='application/json',
                               data=json.dumps(payload))
        assert_valid_chat_response(response)

    def test_get_on_chat_not_allowed(self, client):
        response = client.get('/api/vet-chat')
        assert response.status_code in [404, 405]
