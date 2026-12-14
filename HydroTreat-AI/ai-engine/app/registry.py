"""Thread-safe lazy model registry."""
from __future__ import annotations

import json
import os
import threading
from pathlib import Path
from typing import Any

import joblib
import torch

from .train import train_all


class ModelRegistry:
    def __init__(self, model_dir: str | Path = "models", auto_train: bool = True) -> None:
        self.model_dir = Path(model_dir)
        self.auto_train = auto_train
        self._lock = threading.Lock()
        self._loaded = False
        self._artifacts: dict[str, Any] = {}
        self._card: dict[str, Any] = {}

    def ensure_loaded(self) -> None:
        if self._loaded:
            return
        with self._lock:
            if self._loaded:
                return
            self.model_dir.mkdir(parents=True, exist_ok=True)
            if self.auto_train and not self._artifacts_present():
                train_all(self.model_dir)
            self._artifacts["water_quality"] = torch.load(
                self.model_dir / "water_quality.pt", map_location="cpu", weights_only=False
            )
            self._artifacts["performance"] = joblib.load(self.model_dir / "performance.joblib")
            self._artifacts["anomaly"] = joblib.load(self.model_dir / "anomaly.joblib")
            self._artifacts["discharge_risk"] = joblib.load(self.model_dir / "discharge_risk.joblib")
            self._artifacts["trend"] = joblib.load(self.model_dir / "trend.joblib")
            card_path = self.model_dir / "model_card.json"
            self._card = json.loads(card_path.read_text(encoding="utf-8")) if card_path.exists() else {}
            self._loaded = True

    def _artifacts_present(self) -> bool:
        required = [
            "water_quality.pt",
            "performance.joblib",
            "anomaly.joblib",
            "discharge_risk.joblib",
            "trend.joblib",
        ]
        return all((self.model_dir / name).exists() for name in required)

    def get(self, key: str) -> Any:
        self.ensure_loaded()
        return self._artifacts[key]

    def card(self) -> dict[str, Any]:
        self.ensure_loaded()
        return self._card

    @property
    def ready(self) -> bool:
        return self._loaded


registry = ModelRegistry(
    model_dir=os.getenv("HYDROTREAT_MODEL_DIR", Path(__file__).resolve().parent.parent / "models"),
    auto_train=os.getenv("HYDROTREAT_AUTO_TRAIN", "true").lower() not in {"0", "false", "no"},
)
