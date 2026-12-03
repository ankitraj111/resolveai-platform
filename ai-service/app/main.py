from fastapi import FastAPI

from app.api.health import router as health_router
from app.api.predict import router as predict_router
from app.core.config import get_settings


def create_app() -> FastAPI:
    """Create and configure the ResolveAI FastAPI inference application."""
    settings = get_settings()
    application = FastAPI(
        title=settings.app_name,
        version=settings.app_version,
        description="Stateless ML inference service for ResolveAI (classification, sentiment, priority baseline).",
    )
    application.include_router(health_router)
    application.include_router(predict_router)
    return application


app = create_app()
