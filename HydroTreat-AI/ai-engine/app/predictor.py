"""Inference, uncertainty, and honest local explanation helpers."""
from __future__ import annotations

import math
from typing import Any

import numpy as np
import torch

from .features import FEATURE_NAMES, completeness, normalise_features, vectorise
from .registry import registry
from .train import WaterQualityMLP

DISCLAIMER = (
    "Synthetic-data research output. This is not a certified regulatory compliance "
    "determination, a validated plant model, or permission for automatic process control. "
    "Use it only as a prioritisation aid with qualified operator review."
)

SLUGS = {
    "cod": "COD",
    "bod": "BOD5",
    "tss": "TSS",
    "ammonia": "NH4-N",
    "ph": "pH",
}

OUTPUT_BOUNDS = {
    "cod_out_mg_l": (2.0, 600.0),
    "bod_out_mg_l": (0.5, 300.0),
    "tss_out_mg_l": (0.5, 350.0),
    "ammonia_n_out_mg_l": (0.02, 80.0),
    "ph_out": (4.5, 10.5),
}


def _float(value: Any, fallback: float = 0.0) -> float:
    try:
        number = float(value)
    except (TypeError, ValueError):
        return fallback
    return number if math.isfinite(number) else fallback


def _confidence(mae: float, scale: float, completeness_score: float) -> float:
    residual = min(1.0, mae / max(scale, 1e-6))
    value = 0.94 - 0.55 * residual
    value *= 0.72 + 0.28 * completeness_score
    return round(float(max(0.35, min(0.96, value))), 3)


def _weighted_explanations(
    feature_names: list[str],
    raw_features: np.ndarray,
    mean: np.ndarray,
    scale: np.ndarray,
    importances: np.ndarray,
    limit: int = 6,
) -> list[dict[str, Any]]:
    deviation = (raw_features - mean) / np.maximum(scale, 1e-6)
    contribution = importances * deviation
    indices = np.argsort(np.abs(contribution))[-limit:][::-1]
    out = []
    for index in indices:
        value = float(contribution[index])
        out.append(
            {
                "feature": feature_names[index],
                "value": round(float(raw_features[index]), 4),
                "contribution": round(value, 4),
                "direction": "increases" if value >= 0 else "decreases",
            }
        )
    return out


def _gradient_explanations(
    artifact: dict[str, Any],
    raw_features: np.ndarray,
    target_index: int,
    limit: int = 6,
) -> list[dict[str, Any]]:
    model = WaterQualityMLP(len(FEATURE_NAMES), len(artifact["targets"]))
    model.load_state_dict(artifact["state_dict"])
    model.eval()
    x_mean = np.asarray(artifact["x_mean"], dtype=np.float32)
    x_scale = np.asarray(artifact["x_scale"], dtype=np.float32)
    normalised = (raw_features.astype(np.float32) - x_mean) / np.maximum(x_scale, 1e-6)
    tensor = torch.tensor(normalised.reshape(1, -1), dtype=torch.float32, requires_grad=True)
    output = model(tensor)
    output[0, target_index].backward()
    gradients = tensor.grad.detach().numpy().reshape(-1)
    contribution = gradients * normalised.reshape(-1)
    indices = np.argsort(np.abs(contribution))[-limit:][::-1]
    out = []
    for index in indices:
        value = float(contribution[index])
        out.append(
            {
                "feature": FEATURE_NAMES[index],
                "value": round(float(raw_features[index]), 4),
                "contribution": round(value, 4),
                "direction": "increases" if value >= 0 else "decreases",
                "method": "gradient_x_input",
            }
        )
    return out


def _water_quality(features: dict[str, Any], horizon: int) -> dict[str, Any]:
    artifact = registry.get("water_quality")
    raw = vectorise(features).reshape(-1)
    x_mean = np.asarray(artifact["x_mean"], dtype=np.float32)
    x_scale = np.asarray(artifact["x_scale"], dtype=np.float32)
    y_mean = np.asarray(artifact["y_mean"], dtype=np.float32)
    y_scale = np.asarray(artifact["y_scale"], dtype=np.float32)
    normalised = (raw - x_mean) / np.maximum(x_scale, 1e-6)
    model = WaterQualityMLP(len(FEATURE_NAMES), len(artifact["targets"]))
    model.load_state_dict(artifact["state_dict"])
    model.eval()
    with torch.no_grad():
        prediction = model(torch.tensor(normalised.reshape(1, -1), dtype=torch.float32)).numpy().reshape(-1)
    prediction = prediction * y_scale + y_mean
    completeness_score = completeness(features)

    predictions = []
    for index, target in enumerate(artifact["targets"]):
        low, high = OUTPUT_BOUNDS.get(target, (0.0, 1e9))
        value = float(np.clip(prediction[index], low, high))
        metric = artifact["metrics"].get(target, 5.0)
        predictions.append(
            {
                "parameter": target,
                "value": round(value, 3),
                "unit": artifact["units"].get(target, ""),
                "confidence": _confidence(float(metric), max(high * 0.15, 1.0), completeness_score),
            }
        )

    cod_index = artifact["targets"].index("cod_out_mg_l")
    explanations = _gradient_explanations(artifact, raw, cod_index)
    return {
        "model": {"name": artifact["name"], "version": artifact["version"]},
        "predictions": predictions,
        "primary": predictions[0],
        "explanations": explanations,
        "explanation_summary": (
            "Local gradient x input sensitivity for the predicted effluent COD. "
            "The ranking shows which input features move this specific prediction, "
            "not causal proof or a regulatory finding."
        ),
        "horizonMinutes": horizon,
        "inputCompleteness": round(completeness_score, 3),
    }


def _performance(features: dict[str, Any], horizon: int) -> dict[str, Any]:
    artifact = registry.get("performance")
    raw = vectorise(features).reshape(-1)
    model = artifact["model"]
    prediction = model.predict(raw.reshape(1, -1)).reshape(-1)
    importances = np.asarray(artifact["feature_importance"], dtype=np.float64)
    completeness_score = completeness(features)
    predictions = []
    for index, target in enumerate(artifact["targets"]):
        value = float(np.clip(prediction[index], 0.0, 100.0))
        metric = float(artifact["metrics"].get(target, 5.0))
        predictions.append(
            {
                "parameter": target,
                "value": round(value, 2),
                "unit": "%",
                "confidence": _confidence(metric, 18.0, completeness_score),
            }
        )
    primary = next(
        (item for item in predictions if item["parameter"] == "performance_index"),
        predictions[0],
    )
    explanations = _weighted_explanations(
        FEATURE_NAMES,
        raw,
        np.asarray(artifact["x_mean"], dtype=np.float64),
        np.asarray(artifact["x_scale"], dtype=np.float64),
        importances,
    )
    return {
        "model": {"name": artifact["name"], "version": artifact["version"]},
        "predictions": predictions,
        "primary": primary,
        "explanations": explanations,
        "explanation_summary": (
            "Random-forest importance weighted by this input's deviation from the training mean. "
            "It is a transparent sensitivity heuristic, not SHAP and not causal attribution."
        ),
        "horizonMinutes": horizon,
        "inputCompleteness": round(completeness_score, 3),
    }


def _anomaly(features: dict[str, Any], horizon: int) -> dict[str, Any]:
    artifact = registry.get("anomaly")
    raw = vectorise(features).reshape(-1)
    model = artifact["model"]
    raw_score = float(-model.score_samples(raw.reshape(1, -1))[0])
    mean = float(artifact["score_mean"])
    std = float(artifact["score_std"])
    z_score = (raw_score - mean) / max(std, 1e-6)
    anomaly_pct = float(max(0.0, min(100.0, 50.0 + 18.0 * z_score)))
    threshold = float(artifact["score_p95"])
    is_anomaly = raw_score > threshold
    deviation = np.abs(
        (raw - np.asarray(artifact["x_mean"], dtype=np.float64))
        / np.maximum(np.asarray(artifact["x_scale"], dtype=np.float64), 1e-6)
    )
    indices = np.argsort(deviation)[-5:][::-1]
    drivers = [
        {
            "feature": FEATURE_NAMES[index],
            "value": round(float(raw[index]), 4),
            "deviation_sigma": round(float(deviation[index]), 3),
        }
        for index in indices
    ]
    confidence = round(float(max(0.45, min(0.95, 0.88 - abs(z_score) * 0.015))), 3)
    return {
        "model": {"name": artifact["name"], "version": artifact["version"]},
        "predictions": [
            {
                "parameter": "anomaly_score",
                "value": round(anomaly_pct, 2),
                "unit": "index_0_100",
                "confidence": confidence,
            }
        ],
        "primary": {
            "parameter": "anomaly_score",
            "value": round(anomaly_pct, 2),
            "unit": "index_0_100",
            "confidence": confidence,
        },
        "explanations": drivers,
        "explanation_summary": (
            "Isolation-forest novelty score with the largest univariate input deviations. "
            "A high score means the combination is unusual relative to synthetic training data; "
            "it does not identify a confirmed fault."
        ),
        "anomaly": {
            "score": round(anomaly_pct, 2),
            "is_anomaly": bool(is_anomaly),
            "raw_score": round(raw_score, 5),
            "p95_threshold": round(threshold, 5),
            "drivers": drivers,
        },
        "horizonMinutes": horizon,
    }


def _discharge_risk(features: dict[str, Any], horizon: int) -> dict[str, Any]:
    artifact = registry.get("discharge_risk")
    raw = vectorise(features).reshape(-1)
    model = artifact["model"]
    probability = float(model.predict_proba(raw.reshape(1, -1))[0, 1])
    level = "LOW" if probability < 0.33 else "MEDIUM" if probability < 0.66 else "HIGH"
    importances = np.asarray(artifact["feature_importance"], dtype=np.float64)
    explanations = _weighted_explanations(
        FEATURE_NAMES,
        raw,
        np.asarray(artifact["x_mean"], dtype=np.float64),
        np.asarray(artifact["x_scale"], dtype=np.float64),
        importances,
    )
    confidence = round(float(0.55 + 0.40 * min(1.0, probability * (1.0 - probability) * 4.0)), 3)
    predictions = [
        {
            "parameter": "discharge_limit_risk",
            "value": round(probability, 3),
            "unit": "probability_0_1",
            "confidence": confidence,
        }
    ]
    return {
        "model": {"name": artifact["name"], "version": artifact["version"]},
        "predictions": predictions,
        "primary": predictions[0],
        "explanations": explanations,
        "explanation_summary": (
            "Classifier probability that the synthetic effluent profile would cross at least one "
            "demonstration limit. It is a screening signal and must be verified against laboratory "
            "results and the applicable permit."
        ),
        "discharge": {
            "risk": round(probability, 3),
            "level": level,
            "holdout_auc": artifact.get("holdout_auc"),
            "drivers": explanations[:4],
            "note": "Demonstration thresholds are illustrative and non-legal.",
        },
        "horizonMinutes": horizon,
    }


def _trend(features: dict[str, Any], horizon: int) -> dict[str, Any]:
    artifact = registry.get("trend")
    raw = vectorise(features).reshape(-1)
    model = artifact["model"]
    points = []
    offsets = sorted({15, 30, 60, 120, 240, max(15, min(1440, horizon))})
    for offset in offsets:
        factor = max(0.5, min(2.0, offset / 60.0))
        base = float(model.predict(raw.reshape(1, -1))[0])
        value = base * (0.55 + 0.45 * factor) if factor <= 1.0 else base * (1.0 + 0.04 * (factor - 1.0))
        points.append(
            {
                "offsetMinutes": offset,
                "value": round(max(2.0, min(600.0, value)), 2),
                "unit": "mg/L",
            }
        )
    primary_point = next(
        (point for point in points if point["offsetMinutes"] >= horizon),
        points[-1],
    )
    confidence = round(0.72 - min(0.20, horizon / 7000.0), 3)
    predictions = [
        {
            "parameter": "cod_out_trend",
            "value": primary_point["value"],
            "unit": "mg/L",
            "confidence": confidence,
        }
    ]
    return {
        "model": {"name": artifact["name"], "version": artifact["version"]},
        "predictions": predictions,
        "primary": predictions[0],
        "explanations": [],
        "explanation_summary": (
            "Ridge projection of near-term effluent COD. Points are model projections, not "
            "a mechanistic simulation or a guarantee."
        ),
        "trend": {
            "horizonMinutes": horizon,
            "parameter": "cod_out_mg_l",
            "points": points,
            "note": "Illustrative synthetic-data projection.",
        },
        "horizonMinutes": horizon,
    }


PREDICTORS = {
    "water-quality": _water_quality,
    "performance": _performance,
    "anomaly": _anomaly,
    "discharge-risk": _discharge_risk,
    "trend": _trend,
}


def predict(prediction_type: str, features: dict[str, Any], horizon_minutes: int = 60) -> dict[str, Any]:
    predictor = PREDICTORS.get(prediction_type)
    if predictor is None:
        raise KeyError(prediction_type)
    result = predictor(normalise_features(features), horizon_minutes)
    result["disclaimer"] = DISCLAIMER
    result["horizonMinutes"] = horizon_minutes
    result["dataSource"] = "synthetic"
    return result
