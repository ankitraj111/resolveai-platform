from typing import List
from pydantic import BaseModel, Field, field_validator


class PredictRequest(BaseModel):
    """Input ticket text payload for ML inference."""

    title: str = Field(..., min_length=1, max_length=300)
    description: str = Field(..., min_length=1, max_length=5000)

    @field_validator("title", "description")
    @classmethod
    def must_not_be_blank(cls, value: str) -> str:
        stripped = value.strip()
        if not stripped:
            raise ValueError("must not be blank")
        return stripped


class PredictResponse(BaseModel):
    """Combined classification, sentiment, and rule-based priority prediction."""

    category: str
    category_confidence: float
    sentiment: str
    predicted_priority: str
    priority_source: str
    priority_reasons: List[str]
    model_name: str
    model_version: str
