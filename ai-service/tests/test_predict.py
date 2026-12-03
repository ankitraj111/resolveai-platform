from fastapi.testclient import TestClient

from app.main import app
from app.services.priority import estimate_priority
from app.services.sentiment import analyze_sentiment

client = TestClient(app)


def test_predict_payment_urgent_ticket() -> None:
    response = client.post(
        "/api/v1/predict",
        json={
            "title": "Payment issue on checkout",
            "description": "My payment was deducted twice and my order was not delivered. Fix this urgently!",
        },
    )
    assert response.status_code == 200
    data = response.json()
    assert data["category"] == "Payment"
    assert 0.0 <= data["category_confidence"] <= 1.0
    assert data["sentiment"] == "NEGATIVE"
    assert data["predicted_priority"] == "URGENT"
    assert data["priority_source"] == "RULE_BASED"
    assert "critical_financial_indicator" in data["priority_reasons"]
    assert data["model_name"] == "tfidf-logreg-ticket-classifier"
    assert data["model_version"] == "v1.0.0"


def test_predict_refund_and_account_categories() -> None:
    refund_res = client.post(
        "/api/v1/predict",
        json={
            "title": "Refund status inquiry",
            "description": "How can I track my refund and check your refund policy?",
        },
    )
    assert refund_res.status_code == 200
    assert refund_res.json()["category"] == "Refund"

    account_res = client.post(
        "/api/v1/predict",
        json={
            "title": "Password reset help",
            "description": "I need to recover my account password and edit my profile.",
        },
    )
    assert account_res.status_code == 200
    assert account_res.json()["category"] == "Account"


def test_predict_rejects_blank_input_with_422() -> None:
    response = client.post(
        "/api/v1/predict",
        json={"title": "   ", "description": "Valid description"},
    )
    assert response.status_code == 422


def test_sentiment_and_priority_rules() -> None:
    assert analyze_sentiment("Thank you for the fast and helpful support!") == "POSITIVE"
    assert analyze_sentiment("I want to check available delivery options.") == "NEUTRAL"
    assert analyze_sentiment("My package was not delivered and payment failed.") == "NEGATIVE"
    assert analyze_sentiment("Service was not very good.") == "NEGATIVE"

    low_priority = estimate_priority("Check delivery options please", "Other", "NEUTRAL")
    assert low_priority.priority == "LOW"
    assert low_priority.source == "RULE_BASED"
