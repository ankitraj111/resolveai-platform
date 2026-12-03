from fastapi import APIRouter

from app.core.config import get_settings
from app.schemas.health import HealthResponse
from app.services.classification import get_classifier_service

router = APIRouter(tags=["health"])


@router.get("/health", response_model=HealthResponse)
def health_check() -> HealthResponse:
    """Verify service readiness and report whether the trained classifier artifact is loaded."""
    settings = get_settings()
    try:
        classifier = get_classifier_service()
        model_loaded = True
        model_version = classifier.model_version
    except FileNotFoundError:
        model_loaded = False
        model_version = None

    return HealthResponse(
        status="ok",
        service=settings.app_name,
        version=settings.app_version,
        model_loaded=model_loaded,
        model_version=model_version,
    )
