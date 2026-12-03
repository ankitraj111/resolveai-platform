"""Shared text normalization used identically by ML training and inference."""

import re

_WHITESPACE_RE = re.compile(r"\s+")


def clean_text(text: str) -> str:
    """Normalize whitespace and lowercase text while preserving meaningful punctuation."""
    if not text:
        return ""
    return _WHITESPACE_RE.sub(" ", text).strip().lower()
