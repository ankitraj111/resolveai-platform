from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_endpoint_reports_loaded_model() -> None:
    response = client.get("/health")
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "ok"
    assert payload["service"] == "ResolveAI ML Service"
    assert payload["model_loaded"] is True
    assert payload["model_version"] == "v1.0.0"
