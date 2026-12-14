"""Deterministic synthetic process data for model development and evaluation.

The generator is a transparent engineering approximation.  It is intentionally
labelled synthetic everywhere in the application and must never be presented as
measured plant performance or as a regulatory determination.
"""
from __future__ import annotations

import numpy as np
import pandas as pd

from .features import FEATURE_NAMES

VERSION = "1.0.0"


def generate_frame(rows: int = 9000, seed: int = 42) -> pd.DataFrame:
    rng = np.random.default_rng(seed)
    hour = rng.integers(0, 24, rows).astype(float)
    day = rng.integers(1, 8, rows).astype(float)
    diurnal = np.sin((hour - 6.0) / 24.0 * 2.0 * np.pi)

    flow = 920.0 + 260.0 * np.clip(diurnal, -0.4, 1.0) + rng.normal(0, 55, rows)
    flow = np.clip(flow, 480, 1750)
    inflow = flow * (1.0 + rng.normal(0, 0.015, rows))

    cod_in = rng.lognormal(mean=np.log(405.0), sigma=0.30, size=rows)
    bod_in = cod_in * rng.normal(0.43, 0.035, rows)
    tss_in = cod_in * rng.normal(0.56, 0.055, rows)
    ammonia = rng.normal(27.0, 6.0, rows) + 4.0 * np.maximum(diurnal, 0)
    ph = rng.normal(7.15, 0.28, rows)
    temperature = 19.0 + 4.0 * np.sin((hour - 8.0) / 24.0 * 2.0 * np.pi) + rng.normal(0, 0.8, rows)
    do = 2.4 + 0.55 * np.sin((hour - 2.0) / 24.0 * 2.0 * np.pi) + rng.normal(0, 0.45, rows)
    turbidity = 11.0 + 0.032 * tss_in + rng.normal(0, 5.0, rows)
    conductivity = rng.normal(1150, 160, rows)
    energy = 0.25 * flow + 42.0 + rng.normal(0, 14, rows)
    chemical = 0.012 * flow + 1.5 + rng.normal(0, 1.7, rows)

    anomaly_mask = rng.random(rows) < 0.045
    if anomaly_mask.any():
        n = int(anomaly_mask.sum())
        do[anomaly_mask] -= rng.uniform(0.9, 2.0, n)
        ph[anomaly_mask] += rng.choice([-1.0, 1.0], n) * rng.uniform(0.7, 1.6, n)
        turbidity[anomaly_mask] += rng.uniform(20.0, 85.0, n)
        cod_in[anomaly_mask] *= rng.uniform(1.35, 2.4, n)

    do = np.clip(do, 0.0, 8.0)
    ph = np.clip(ph, 5.0, 10.5)
    turbidity = np.clip(turbidity, 0.5, 250.0)
    cod_in = np.clip(cod_in, 120.0, 1800.0)
    bod_in = np.clip(bod_in, 40.0, 900.0)
    tss_in = np.clip(tss_in, 50.0, 1500.0)
    ammonia = np.clip(ammonia, 5.0, 90.0)

    low_do = np.maximum(0.0, 1.8 - do)
    ph_stress = np.maximum(0.0, np.abs(ph - 7.2) - 0.45)
    shock = anomaly_mask.astype(float) * rng.uniform(5.0, 16.0, rows)

    cod_out = (
        12.0
        + 0.048 * cod_in
        + 1.3 * turbulence_term(turbidity)
        + 8.0 * low_do
        + 12.0 * ph_stress
        + shock
        + rng.normal(0, 5.0, rows)
    )
    bod_out = (
        2.2
        + 0.060 * bod_in
        + 4.5 * low_do
        + 0.08 * turbidity
        + 0.45 * shock
        + rng.normal(0, 2.4, rows)
    )
    tss_out = (
        3.0
        + 0.055 * tss_in
        + 0.35 * turbidity
        + 4.0 * low_do
        + 0.35 * shock
        + rng.normal(0, 3.0, rows)
    )
    ammonia_out = (
        0.55
        + 0.045 * ammonia
        + 2.4 * low_do
        + 0.8 * ph_stress
        + 0.20 * shock
        + rng.normal(0, 0.8, rows)
    )
    ph_out = np.clip(ph + rng.normal(-0.03, 0.12, rows), 4.5, 10.0)

    cod_out = np.clip(cod_out, 6.0, 420.0)
    bod_out = np.clip(bod_out, 1.0, 220.0)
    tss_out = np.clip(tss_out, 1.0, 260.0)
    ammonia_out = np.clip(ammonia_out, 0.05, 55.0)

    cod_removal = np.clip((cod_in - cod_out) / cod_in * 100.0, 0.0, 99.0)
    bod_removal = np.clip((bod_in - bod_out) / bod_in * 100.0, 0.0, 99.0)
    tss_removal = np.clip((tss_in - tss_out) / tss_in * 100.0, 0.0, 99.0)
    performance = 0.45 * cod_removal + 0.35 * bod_removal + 0.20 * tss_removal

    discharge_label = (
        (cod_out > 80.0)
        | (bod_out > 25.0)
        | (tss_out > 35.0)
        | (ammonia_out > 8.0)
        | (ph_out < 6.0)
        | (ph_out > 9.0)
    ).astype(int)

    drift = rng.normal(-0.015, 0.035, rows)
    future_cod_60 = np.clip(cod_out * (1.0 + drift) + rng.normal(0, 1.8, rows), 4.0, 450.0)

    frame = pd.DataFrame(
        {
            "ph": ph,
            "temperature_c": temperature,
            "turbidity_ntu": turbidity,
            "dissolved_oxygen_mg_l": do,
            "conductivity_us_cm": conductivity,
            "flow_rate_m3h": flow,
            "cod_in_mg_l": cod_in,
            "bod_in_mg_l": bod_in,
            "tss_in_mg_l": tss_in,
            "ammonia_n_mg_l": ammonia,
            "energy_kwh": energy,
            "chemical_dose_kg": chemical,
            "inflow_m3h": inflow,
            "hour_of_day": hour,
            "day_of_week": day,
            "cod_out_mg_l": cod_out,
            "bod_out_mg_l": bod_out,
            "tss_out_mg_l": tss_out,
            "ammonia_n_out_mg_l": ammonia_out,
            "ph_out": ph_out,
            "cod_removal_pct": cod_removal,
            "bod_removal_pct": bod_removal,
            "tss_removal_pct": tss_removal,
            "performance_index": performance,
            "discharge_risk_label": discharge_label,
            "future_cod_60_mg_l": future_cod_60,
            "synthetic": True,
        }
    )
    return frame[FEATURE_NAMES + [c for c in frame.columns if c not in FEATURE_NAMES]]


def turbulence_term(turbidity: np.ndarray) -> np.ndarray:
    return np.clip(np.log1p(turbidity) / 3.0, 0.0, 2.5)
