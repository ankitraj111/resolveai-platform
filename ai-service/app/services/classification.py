"""Ticket category classification service backed by the saved scikit-learn artifact."""

from dataclasses import dataclass
from functools import lru_cache
from pathlib import Path

import joblib
import numpy as np

from app.core.config import get_settings
from app.services.text_utils import clean_text


@dataclass(frozen=True)
class ClassificationResult:
    category: str
    confidence: float
    model_name: str
    model_version: str


class TicketClassifierService:
    """Loads the versioned TF-IDF + LogisticRegression artifact once and serves predictions."""

    def __init__(self, artifact_path: Path) -> None:
        if not artifact_path.exists():
            raise FileNotFoundError(f"Classifier artifact not found at {artifact_path}")
        bundle = joblib.load(artifact_path)
        self.pipeline = bundle["pipeline"]
        self.model_name: str = bundle["model_name"]
        self.model_version: str = bundle["model_version"]

    def predict(self, text: str) -> ClassificationResult:
        cleaned = clean_text(text)
        probs = self.pipeline.predict_proba([cleaned])[0]
        classes = self.pipeline.classes_
        best_idx = int(np.argmax(probs))
        return ClassificationResult(
            category=str(classes[best_idx]),
            confidence=round(float(probs[best_idx]), 4),
            model_name=self.model_name,
            model_version=self.model_version,
        )


@lru_cache
def get_classifier_service() -> TicketClassifierService:
    settings = get_settings()
    base_dir = Path(__file__).resolve().parents[2]
    model_dir = Path(settings.model_dir)
    if not model_dir.is_absolute():
        model_dir = base_dir / model_dir
    artifact_path = model_dir / "ticket_classifier_v1.joblib"
    return TicketClassifierService(artifact_path)
