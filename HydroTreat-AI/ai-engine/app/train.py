"""Train and persist the HYDROTREAT AI model bundle.

Run:
    python -m app.train --output models

The water-quality model is a small PyTorch MLP.  The remaining models are
scikit-learn estimators chosen for fast CPU inference, explainability, and a
small deployment footprint.  All training data is synthetic.
"""
from __future__ import annotations

import argparse
import json
from datetime import datetime, timezone
from pathlib import Path

import joblib
import numpy as np
import torch
from sklearn.ensemble import IsolationForest, RandomForestClassifier, RandomForestRegressor
from sklearn.linear_model import Ridge
from sklearn.metrics import mean_absolute_error, roc_auc_score
from sklearn.model_selection import train_test_split
from sklearn.preprocessing import StandardScaler
from torch import nn

from .data import VERSION, generate_frame
from .features import FEATURE_NAMES

WATER_TARGETS = [
    "cod_out_mg_l",
    "bod_out_mg_l",
    "tss_out_mg_l",
    "ammonia_n_out_mg_l",
    "ph_out",
]
WATER_UNITS = {
    "cod_out_mg_l": "mg/L",
    "bod_out_mg_l": "mg/L",
    "tss_out_mg_l": "mg/L",
    "ammonia_n_out_mg_l": "mg/L",
    "ph_out": "pH",
}
PERFORMANCE_TARGETS = [
    "cod_removal_pct",
    "bod_removal_pct",
    "tss_removal_pct",
    "performance_index",
]


class WaterQualityMLP(nn.Module):
    def __init__(self, input_dim: int, output_dim: int) -> None:
        super().__init__()
        self.net = nn.Sequential(
            nn.Linear(input_dim, 64),
            nn.GELU(),
            nn.Dropout(0.08),
            nn.Linear(64, 32),
            nn.GELU(),
            nn.Linear(32, output_dim),
        )

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        return self.net(x)


def _train_water_quality(frame, output_dir: Path) -> dict:
    x = frame[FEATURE_NAMES].to_numpy(dtype=np.float32)
    y = frame[WATER_TARGETS].to_numpy(dtype=np.float32)
    x_train, x_test, y_train, y_test = train_test_split(x, y, test_size=0.2, random_state=42)

    x_scaler = StandardScaler().fit(x_train)
    y_scaler = StandardScaler().fit(y_train)
    x_train_s = x_scaler.transform(x_train).astype(np.float32)
    y_train_s = y_scaler.transform(y_train).astype(np.float32)
    x_test_s = x_scaler.transform(x_test).astype(np.float32)

    torch.manual_seed(42)
    model = WaterQualityMLP(len(FEATURE_NAMES), len(WATER_TARGETS))
    optimiser = torch.optim.AdamW(model.parameters(), lr=0.0025, weight_decay=1e-4)
    loss_fn = nn.MSELoss()
    x_tensor = torch.from_numpy(x_train_s)
    y_tensor = torch.from_numpy(y_train_s)
    batch_size = 128
    for epoch in range(180):
        model.train()
        permutation = torch.randperm(len(x_tensor))
        for start in range(0, len(x_tensor), batch_size):
            indices = permutation[start : start + batch_size]
            optimiser.zero_grad()
            loss = loss_fn(model(x_tensor[indices]), y_tensor[indices])
            loss.backward()
            optimiser.step()

    model.eval()
    with torch.no_grad():
        predictions = model(torch.from_numpy(x_test_s)).numpy()
    predictions = y_scaler.inverse_transform(predictions)

    metrics = {}
    for index, target in enumerate(WATER_TARGETS):
        metrics[target] = round(float(mean_absolute_error(y_test[:, index], predictions[:, index])), 4)

    artifact = {
        "kind": "pytorch-mlp",
        "name": "hydrotreat-water-quality-mlp",
        "version": VERSION,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "feature_names": FEATURE_NAMES,
        "targets": WATER_TARGETS,
        "units": WATER_UNITS,
        "state_dict": model.state_dict(),
        "x_mean": x_scaler.mean_.astype(np.float32),
        "x_scale": x_scaler.scale_.astype(np.float32),
        "y_mean": y_scaler.mean_.astype(np.float32),
        "y_scale": y_scaler.scale_.astype(np.float32),
        "metrics": metrics,
        "training_rows": int(len(x_train)),
        "validation_rows": int(len(x_test)),
        "synthetic": True,
        "disclaimer": "Synthetic-data research model. Not a certified compliance or control model.",
    }
    torch.save(artifact, output_dir / "water_quality.pt")

    evaluation = {
        "model": artifact["name"],
        "version": VERSION,
        "tasks": WATER_TARGETS,
        "holdout_mae": metrics,
    }
    (output_dir / "water_quality_metrics.json").write_text(json.dumps(evaluation, indent=2), encoding="utf-8")
    return evaluation


def _train_performance(frame, output_dir: Path) -> dict:
    x = frame[FEATURE_NAMES].to_numpy(dtype=np.float32)
    y = frame[PERFORMANCE_TARGETS].to_numpy(dtype=np.float32)
    x_train, x_test, y_train, y_test = train_test_split(x, y, test_size=0.2, random_state=43)
    model = RandomForestRegressor(
        n_estimators=110,
        max_depth=14,
        min_samples_leaf=5,
        n_jobs=-1,
        random_state=43,
    ).fit(x_train, y_train)
    predictions = model.predict(x_test)
    metrics = {
        target: round(float(mean_absolute_error(y_test[:, i], predictions[:, i])), 3)
        for i, target in enumerate(PERFORMANCE_TARGETS)
    }
    artifact = {
        "kind": "sklearn-multioutput-regressor",
        "name": "hydrotreat-performance-rf",
        "version": VERSION,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "feature_names": FEATURE_NAMES,
        "targets": PERFORMANCE_TARGETS,
        "units": {target: "%" for target in PERFORMANCE_TARGETS},
        "model": model,
        "x_mean": x_train.mean(axis=0),
        "x_scale": np.maximum(x_train.std(axis=0), 1e-6),
        "feature_importance": model.feature_importances_.tolist(),
        "metrics": metrics,
        "synthetic": True,
    }
    joblib.dump(artifact, output_dir / "performance.joblib")
    return {"model": artifact["name"], "version": VERSION, "holdout_mae": metrics}


def _train_anomaly(frame, output_dir: Path) -> dict:
    x = frame[FEATURE_NAMES].to_numpy(dtype=np.float32)
    model = IsolationForest(
        n_estimators=180,
        contamination=0.045,
        max_samples="auto",
        random_state=44,
        n_jobs=-1,
    ).fit(x)
    raw_scores = -model.score_samples(x)
    artifact = {
        "kind": "sklearn-isolation-forest",
        "name": "hydrotreat-anomaly-iforest",
        "version": VERSION,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "feature_names": FEATURE_NAMES,
        "model": model,
        "score_mean": float(raw_scores.mean()),
        "score_std": float(raw_scores.std() + 1e-6),
        "score_p95": float(np.quantile(raw_scores, 0.95)),
        "score_p99": float(np.quantile(raw_scores, 0.99)),
        "x_mean": x.mean(axis=0),
        "x_scale": np.maximum(x.std(axis=0), 1e-6),
        "synthetic": True,
    }
    joblib.dump(artifact, output_dir / "anomaly.joblib")
    return {
        "model": artifact["name"],
        "version": VERSION,
        "training_rows": int(len(x)),
        "score_p95": round(artifact["score_p95"], 5),
        "score_p99": round(artifact["score_p99"], 5),
    }


def _train_discharge(frame, output_dir: Path) -> dict:
    x = frame[FEATURE_NAMES].to_numpy(dtype=np.float32)
    y = frame["discharge_risk_label"].to_numpy(dtype=np.int32)
    x_train, x_test, y_train, y_test = train_test_split(
        x, y, test_size=0.2, random_state=45, stratify=y
    )
    model = RandomForestClassifier(
        n_estimators=140,
        max_depth=12,
        min_samples_leaf=5,
        n_jobs=-1,
        random_state=45,
        class_weight="balanced",
    ).fit(x_train, y_train)
    probabilities = model.predict_proba(x_test)[:, 1]
    auc = float(roc_auc_score(y_test, probabilities))
    artifact = {
        "kind": "sklearn-binary-classifier",
        "name": "hydrotreat-discharge-risk-rf",
        "version": VERSION,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "feature_names": FEATURE_NAMES,
        "model": model,
        "x_mean": x_train.mean(axis=0),
        "x_scale": np.maximum(x_train.std(axis=0), 1e-6),
        "feature_importance": model.feature_importances_.tolist(),
        "holdout_auc": round(auc, 4),
        "synthetic": True,
    }
    joblib.dump(artifact, output_dir / "discharge_risk.joblib")
    return {"model": artifact["name"], "version": VERSION, "holdout_auc": round(auc, 4)}


def _train_trend(frame, output_dir: Path) -> dict:
    x = frame[FEATURE_NAMES].to_numpy(dtype=np.float32)
    y = frame["future_cod_60_mg_l"].to_numpy(dtype=np.float32)
    x_train, x_test, y_train, y_test = train_test_split(x, y, test_size=0.2, random_state=46)
    model = Ridge(alpha=1.5).fit(x_train, y_train)
    predictions = model.predict(x_test)
    metrics = {"future_cod_60_mg_l_mae": round(float(mean_absolute_error(y_test, predictions)), 4)}
    artifact = {
        "kind": "sklearn-ridge",
        "name": "hydrotreat-trend-ridge",
        "version": VERSION,
        "trained_at": datetime.now(timezone.utc).isoformat(),
        "feature_names": FEATURE_NAMES,
        "model": model,
        "x_mean": x_train.mean(axis=0),
        "x_scale": np.maximum(x_train.std(axis=0), 1e-6),
        "coefficients": model.coef_.tolist(),
        "metrics": metrics,
        "synthetic": True,
    }
    joblib.dump(artifact, output_dir / "trend.joblib")
    return {"model": artifact["name"], "version": VERSION, "holdout_mae": metrics}


def train_all(output_dir: str | Path = "models") -> dict:
    output = Path(output_dir)
    output.mkdir(parents=True, exist_ok=True)
    frame = generate_frame()
    summary = {
        "generated_at": datetime.now(timezone.utc).isoformat(),
        "version": VERSION,
        "rows": int(len(frame)),
        "data_source": "deterministic synthetic generator",
        "water_quality": _train_water_quality(frame, output),
        "performance": _train_performance(frame, output),
        "anomaly": _train_anomaly(frame, output),
        "discharge_risk": _train_discharge(frame, output),
        "trend": _train_trend(frame, output),
    }
    (output / "model_card.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="Train HYDROTREAT AI models")
    parser.add_argument("--output", default="models")
    args = parser.parse_args()
    summary = train_all(args.output)
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
