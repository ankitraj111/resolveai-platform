"""Lightweight English customer-support sentiment baseline.

Note: English lexicon/negation rules are intentionally lightweight for low-RAM
deployments and perform weaker on Hinglish or code-mixed customer messages.
"""

import re

_TOKEN_RE = re.compile(r"[a-z0-9']+")

_NEGATIVE_WORDS = {
    "angry", "bad", "blocked", "broken", "charged", "complaint", "crash", "crashed",
    "damaged", "deducted", "delay", "delayed", "error", "failed", "failing", "fraud",
    "frustrated", "horrible", "impossible", "issue", "late", "lost", "missing", "never",
    "overcharged", "poor", "problem", "refused", "rejected", "stuck", "terrible",
    "unable", "unauthorized", "unacceptable", "unhappy", "upset", "urgent", "worst", "wrong",
}

_POSITIVE_WORDS = {
    "amazing", "appreciate", "appreciated", "awesome", "best", "excellent", "fast",
    "good", "grateful", "great", "happy", "helpful", "love", "loved", "nice",
    "perfect", "pleased", "resolved", "smooth", "thank", "thanks", "wonderful",
}

_NEGATIONS = {"not", "no", "never", "neither", "cant", "can't", "didnt", "didn't", "wasnt", "wasn't", "isnt", "isn't"}

_NEGATIVE_PHRASES = (
    "not delivered",
    "not received",
    "not working",
    "never arrived",
    "charged twice",
    "double charged",
    "payment deducted",
    "money deducted",
    "no response",
)


def analyze_sentiment(text: str) -> str:
    """Return POSITIVE, NEUTRAL, or NEGATIVE using lightweight lexicon + negation scoring."""
    lower = (text or "").lower()
    score = 0

    for phrase in _NEGATIVE_PHRASES:
        if phrase in lower:
            score -= 2

    tokens = _TOKEN_RE.findall(lower)
    for idx, token in enumerate(tokens):
        negated = any(tokens[j] in _NEGATIONS for j in range(max(0, idx - 2), idx))
        if token in _NEGATIVE_WORDS:
            score += 1 if negated else -1
        elif token in _POSITIVE_WORDS:
            score += -1 if negated else 1

    if score <= -1:
        return "NEGATIVE"
    if score >= 1:
        return "POSITIVE"
    return "NEUTRAL"
