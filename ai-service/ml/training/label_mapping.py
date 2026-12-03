"""Shared Bitext -> ResolveAI category mapping (reuses inference text normalization)."""

from app.services.text_utils import clean_text

VALID_CATEGORIES = (
    "Payment",
    "Order",
    "Delivery",
    "Refund",
    "Account",
    "Technical Support",
    "Other",
)


def map_bitext_row(category: str, intent: str) -> str:
    """Map Bitext (category, intent) pairs to ResolveAI's 7 target categories."""
    cat = (category or "").strip().upper()
    it = (intent or "").strip().lower()

    if cat in {"PAYMENT", "INVOICE"}:
        return "Payment"
    if cat in {"ORDER", "CANCEL"}:
        return "Order"
    if cat in {"DELIVERY", "SHIPPING"}:
        return "Delivery"
    if cat == "REFUND":
        return "Refund"
    if cat == "ACCOUNT":
        if it == "registration_problems":
            return "Technical Support"
        return "Account"
    return "Other"


__all__ = ["VALID_CATEGORIES", "clean_text", "map_bitext_row"]
