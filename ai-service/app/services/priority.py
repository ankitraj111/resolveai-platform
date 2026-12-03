"""Transparent rule-based priority baseline (explicitly NOT an ML model)."""

import re
from dataclasses import dataclass
from typing import List


@dataclass(frozen=True)
class PriorityResult:
    priority: str
    source: str
    reasons: List[str]


_URGENCY_RE = re.compile(
    r"\b(urgent(?:ly)?|immediately|asap|right now|emergency|today|critical|blocked|locked out)\b"
)

_CRITICAL_FINANCIAL_RE = re.compile(
    r"\b("
    r"double\s+charged|"
    r"(?:charged|deducted|debited)\s+twice|"
    r"fraud(?:ulent)?|"
    r"unauthorized|"
    r"(?:payment|money|amount)\s+(?:was\s+)?(?:deducted|debited)"
    r")\b"
)


def estimate_priority(text: str, category: str, sentiment: str) -> PriorityResult:
    """Estimate LOW / MEDIUM / HIGH / URGENT using explicit, auditable rules."""
    lower = (text or "").lower()
    score = 0
    reasons: List[str] = []

    if sentiment == "NEGATIVE":
        score += 1
        reasons.append("negative_sentiment")

    if category in {"Payment", "Refund"}:
        score += 1
        reasons.append("financial_category_impact")
    elif category == "Delivery":
        score += 1
        reasons.append("delivery_impact")

    if _URGENCY_RE.search(lower):
        score += 2
        reasons.append("urgency_language")

    if _CRITICAL_FINANCIAL_RE.search(lower):
        score += 2
        reasons.append("critical_financial_indicator")

    if score >= 4:
        priority = "URGENT"
    elif score >= 2:
        priority = "HIGH"
    elif score == 1:
        priority = "MEDIUM"
    else:
        priority = "LOW"

    return PriorityResult(priority=priority, source="RULE_BASED", reasons=reasons)
