"""Feature contract shared by training and inference.

The backend sends raw, human-readable sensor/process features.  This module
normalises missing values and keeps the exact feature order used by the models.
"""
from __future__ import annotations

from typing import Any

import numpy as np

FEATURE_NAMES = [
    "ph",
    "temperature_c",
    "turbidity_ntu",
    "dissolved_oxygen_mg_l",
    "conductivity_us_cm",
    "flow_rate_m3h",
    "cod_in_mg_l",
    "bod_in_mg_l",
    "tss_in_mg_l",
    "ammonia_n_mg_l",
    "energy_kwh",
    "chemical_dose_kg",
    "inflow_m3h",
    "hour_of_day",
    "day_of_week",
]

DEFAULTS = {
    "ph": 7.2,
    "temperature_c": 20.0,
    "turbidity_ntu": 18.0,
    "dissolved_oxygen_mg_l": 2.4,
    "conductivity_us_cm": 1100.0,
    "flow_rate_m3h": 950.0,
    "cod_in_mg_l": 420.0,
    "bod_in_mg_l": 180.0,
    "tss_in_mg_l": 230.0,
    "ammonia_n_mg_l": 28.0,
    "energy_kwh": 280.0,
    "chemical_dose_kg": 12.0,
    "inflow_m3h": 950.0,
    "hour_of_day": 12.0,
    "day_of_week": 3.0,
}

LIMITS = {
    "ph": (4.0, 12.0),
    "temperature_c": (0.0, 60.0),
    "turbidity_ntu": (0.0, 2000.0),
    "dissolved_oxygen_mg_l": (0.0, 20.0),
    "conductivity_us_cm": (0.0, 20000.0),
    "flow_rate_m3h": (0.0, 20000.0),
    "cod_in_mg_l": (0.0, 5000.0),
    "bod_in_mg_l": (0.0, 3000.0),
    "tss_in_mg_l": (0.0, 5000.0),
    "ammonia_n_mg_l": (0.0, 500.0),
    "energy_kwh": (0.0, 20000.0),
    "chemical_dose_kg": (0.0, 2000.0),
    "inflow_m3h": (0.0, 20000.0),
    "hour_of_day": (0.0, 23.0),
    "day_of_week": (1.0, 7.0),
}


def _as_number(value: Any, default: float) -> float:
    if value is None or isinstance(value, bool):
        return default
    try:
        number = float(value)
    except (TypeError, ValueError):
        return default
    if not np.isfinite(number):
        return default
    return number


def normalise_features(features: dict[str, Any] | None) -> dict[str, float]:
    source = dict(features or {})
    if "flow_rate_m3h" not in source and "inflow_m3h" in source:
        source["flow_rate_m3h"] = source["inflow_m3h"]
    if "inflow_m3h" not in source and "flow_rate_m3h" in source:
        source["inflow_m3h"] = source["flow_rate_m3h"]
    destination: dict[str, float] = {}
    for name in FEATURE_NAMES:
        value = _as_number(source.get(name), DEFAULTS[name])
        low, high = LIMITS[name]
        destination[name] = float(min(high, max(low, value)))
    return destination


def vectorise(features: dict[str, Any] | None) -> np.ndarray:
    normalised = normalise_features(features)
    return np.asarray([[normalised[name] for name in FEATURE_NAMES]], dtype=np.float32)


def completeness(features: dict[str, Any] | None) -> float:
    source = features or {}
    present = sum(1 for name in FEATURE_NAMES if source.get(name) is not None)
    return present / len(FEATURE_NAMES)
