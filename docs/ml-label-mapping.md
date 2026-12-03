# ML Dataset & Label Mapping Documentation

## 1. Dataset Metadata & License
- **Dataset:** `bitext/Bitext-customer-support-llm-chatbot-training-dataset` (Hugging Face)
- **License:** `cdla-sharing-1.0` (Community Data License Agreement — Sharing, Version 1.0)
- **Raw Rows:** 26,872 rows, 5 columns (`flags`, `instruction`, `category`, `intent`, `response`), 0 missing values.
- **Deduplication:** Duplicate normalized `instruction` strings were removed before splitting to prevent train/validation/test data leakage (`24,274` unique cleaned rows remaining; split 70/15/15 with `random_state=42`: `16,991` train / `3,641` validation / `3,642` test).

## 2. Explicit Mapping to ResolveAI Categories (7 Classes)

| Bitext `category` / `intent` | ResolveAI Category | Rationale |
|---|---|---|
| `PAYMENT` (`payment_issue`, `check_payment_methods`), `INVOICE` (`check_invoice`, `get_invoice`) | **Payment** | Direct billing, payment failures, payment methods, and invoices |
| `ORDER` (`cancel_order`, `change_order`, `place_order`, `track_order`), `CANCEL` (`check_cancellation_fee`) | **Order** | Order lifecycle, modifications, tracking, and cancellation fees |
| `DELIVERY` (`delivery_options`, `delivery_period`), `SHIPPING` (`change_shipping_address`, `set_up_shipping_address`) | **Delivery** | Shipping addresses, delivery speed, and delivery options |
| `REFUND` (`check_refund_policy`, `get_refund`, `track_refund`) | **Refund** | Refund eligibility, requests, and tracking |
| `ACCOUNT` (`create_account`, `delete_account`, `edit_account`, `recover_password`, `switch_account`) | **Account** | Account lifecycle, credentials, and profile management |
| `ACCOUNT` / `registration_problems` | **Technical Support** | Closest technical/sign-up error proxy in Bitext |
| `CONTACT` (`contact_customer_service`, `contact_human_agent`), `FEEDBACK` (`complaint`, `review`), `SUBSCRIPTION` (`newsletter_subscription`) | **Other** | General inquiries, feedback, and newsletter requests |

## 3. Known Dataset & Model Limitations
1. **Synthetic / Template Bias:** Bitext is a hybrid synthetic dataset generated for LLM chatbot fine-tuning. Real production support tickets often include multi-paragraph context, order IDs, screenshots, and noisy phrasing, so real-world accuracy may be lower than test-split accuracy.
2. **Narrow `Technical Support` Coverage:** Bitext is retail-focused and lacks general software crash/bug tickets (e.g., 500 errors, mobile crashes). Only `registration_problems` maps to `Technical Support`; real technical tickets should be added before relying on that class in production.
3. **Probability Calibration:** `LogisticRegression.predict_proba` outputs uncalibrated confidence scores on TF-IDF vectors; treat `category_confidence < 0.60` as a heuristic triage trigger (`NEEDS_REVIEW`), not a calibrated probability.
4. **Sentiment Scope:** Lightweight English sentiment lexicon/negation rules are tuned for English support text and are weaker on Hinglish / code-mixed customer messages.
