"""Reproducible baseline training and evaluation for ResolveAI ticket classification."""

import json
from pathlib import Path

import joblib
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
)
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline

from ml.training.label_mapping import VALID_CATEGORIES, clean_text, map_bitext_row

RANDOM_SEED = 42
MODEL_NAME = "tfidf-logreg-ticket-classifier"
MODEL_VERSION = "v1.0.0"

BASE_DIR = Path(__file__).resolve().parents[2]
RAW_DATA_PATH = BASE_DIR / "ml" / "datasets" / "raw" / "bitext_support.parquet"
ARTIFACT_PATH = BASE_DIR / "ml" / "artifacts" / "ticket_classifier_v1.joblib"
METRICS_PATH = BASE_DIR / "ml" / "evaluation" / "metrics_v1.json"


def train_and_evaluate() -> dict:
    if not RAW_DATA_PATH.exists():
        raise FileNotFoundError(f"Dataset not found at {RAW_DATA_PATH}")

    df = pd.read_parquet(RAW_DATA_PATH)
    df["clean_text"] = df["instruction"].astype(str).map(clean_text)
    df["target"] = [
        map_bitext_row(cat, intent)
        for cat, intent in zip(df["category"], df["intent"])
    ]

    # Drop empty and exact duplicate texts to prevent train/val/test leakage
    df = df[df["clean_text"].str.len() > 0].drop_duplicates(subset=["clean_text"]).reset_index(drop=True)

    X = df["clean_text"]
    y = df["target"]

    # 70% train, 15% val, 15% test (stratified, fixed seed)
    X_train, X_temp, y_train, y_temp = train_test_split(
        X, y, test_size=0.30, stratify=y, random_state=RANDOM_SEED
    )
    X_val, X_test, y_val, y_test = train_test_split(
        X_temp, y_temp, test_size=0.50, stratify=y_temp, random_state=RANDOM_SEED
    )

    pipeline = Pipeline(
        steps=[
            (
                "tfidf",
                TfidfVectorizer(
                    ngram_range=(1, 2),
                    max_features=15000,
                    sublinear_tf=True,
                    min_df=2,
                ),
            ),
            (
                "clf",
                LogisticRegression(
                    max_iter=1000,
                    class_weight="balanced",
                    random_state=RANDOM_SEED,
                ),
            ),
        ]
    )

    pipeline.fit(X_train, y_train)

    val_preds = pipeline.predict(X_val)
    test_preds = pipeline.predict(X_test)

    labels = list(VALID_CATEGORIES)
    cm = confusion_matrix(y_test, test_preds, labels=labels)
    report = classification_report(y_test, test_preds, labels=labels, output_dict=True, zero_division=0)

    metrics = {
        "model_name": MODEL_NAME,
        "model_version": MODEL_VERSION,
        "random_seed": RANDOM_SEED,
        "dataset_rows_raw": 26872,
        "dataset_rows_deduplicated": int(len(df)),
        "split_sizes": {
            "train": int(len(X_train)),
            "validation": int(len(X_val)),
            "test": int(len(X_test)),
        },
        "class_distribution_deduplicated": df["target"].value_counts().to_dict(),
        "validation_metrics": {
            "accuracy": round(float(accuracy_score(y_val, val_preds)), 4),
            "macro_f1": round(float(f1_score(y_val, val_preds, average="macro")), 4),
            "weighted_f1": round(float(f1_score(y_val, val_preds, average="weighted")), 4),
        },
        "test_metrics": {
            "accuracy": round(float(accuracy_score(y_test, test_preds)), 4),
            "macro_precision": round(float(precision_score(y_test, test_preds, average="macro")), 4),
            "macro_recall": round(float(recall_score(y_test, test_preds, average="macro")), 4),
            "macro_f1": round(float(f1_score(y_test, test_preds, average="macro")), 4),
            "weighted_f1": round(float(f1_score(y_test, test_preds, average="weighted")), 4),
        },
        "per_class_test_report": {
            label: {
                "precision": round(float(report[label]["precision"]), 4),
                "recall": round(float(report[label]["recall"]), 4),
                "f1_score": round(float(report[label]["f1-score"]), 4),
                "support": int(report[label]["support"]),
            }
            for label in labels
        },
        "confusion_matrix_labels": labels,
        "confusion_matrix": cm.tolist(),
    }

    ARTIFACT_PATH.parent.mkdir(parents=True, exist_ok=True)
    METRICS_PATH.parent.mkdir(parents=True, exist_ok=True)

    joblib.dump(
        {
            "pipeline": pipeline,
            "model_name": MODEL_NAME,
            "model_version": MODEL_VERSION,
            "labels": labels,
        },
        ARTIFACT_PATH,
        compress=3,
    )
    METRICS_PATH.write_text(json.dumps(metrics, indent=2), encoding="utf-8")
    return metrics


if __name__ == "__main__":
    results = train_and_evaluate()
    print(json.dumps(results, indent=2))
