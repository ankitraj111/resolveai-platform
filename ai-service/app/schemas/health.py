from typing import Optional
from pydantic import BaseModel


class HealthResponse(BaseModel):
    """Health check payload returned by GET /health."""

    status: str
    service: str
    version: str
    model_loaded: bool
    model_version: Optional[str] = None
