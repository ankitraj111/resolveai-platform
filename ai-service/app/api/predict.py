from fastapi import APIRouter

from app.schemas.predict import PredictRequest, PredictResponse
from app.services.classification import get_classifier_service
from app.services.priority import estimate_priority
from app.services.sentiment import analyze_sentiment

router = APIRouter(prefix="/api/v1", tags=["inference"])


@router.post("/predict", response_model=PredictResponse)
def predict_ticket(payload: PredictRequest) -> PredictResponse:
    """Predict category + confidence (ML), sentiment (lexicon), and priority (rule-based)."""
    combined_text = f"{payload.title}. {payload.description}"

    classifier = get_classifier_service()
    cls_result = classifier.predict(combined_text)
    sentiment = analyze_sentiment(combined_text)
    priority_result = estimate_priority(combined_text, cls_result.category, sentiment)

    return PredictResponse(
        category=cls_result.category,
        category_confidence=cls_result.confidence,
        sentiment=sentiment,
        predicted_priority=priority_result.priority,
        priority_source=priority_result.source,
        priority_reasons=priority_result.reasons,
        model_name=cls_result.model_name,
        model_version=cls_result.model_version,
    )
