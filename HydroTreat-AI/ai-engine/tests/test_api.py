from fastapi.testclient import TestClient

from app.main import app

FEATURES = {
    "ph": 7.1,
    "temperature_c": 21.2,
    "turbidity_ntu": 14.0,
    "dissolved_oxygen_mg_l": 2.6,
    "conductivity_us_cm": 1120.0,
    "flow_rate_m3h": 980.0,
    "cod_in_mg_l": 430.0,
    "bod_in_mg_l": 185.0,
    "tss_in_mg_l": 240.0,
    "ammonia_n_mg_l": 27.0,
    "energy_kwh": 290.0,
    "chemical_dose_kg": 12.5,
    "hour_of_day": 11,
    "day_of_week": 3,
}


def client() -> TestClient:
    return TestClient(app)


def test_health_reports_loaded_models() -> None:
    with client() as test_client:
        response = test_client.get("/health")
    assert response.status_code == 200
    payload = response.json()
    assert payload["status"] == "ok"
    assert "water_quality" in payload["modelsLoaded"]
    assert payload["dataSource"] == "synthetic"


def test_water_quality_prediction_has_uncertainty_and_explanations() -> None:
    with client() as test_client:
        response = test_client.post(
            "/v1/predict/water-quality",
            json={
                "plantId": 1,
                "horizonMinutes": 60,
                "features": FEATURES,
                "requestedBy": "pytest",
            },
        )
    assert response.status_code == 200
    payload = response.json()
    assert payload["model"]["name"] == "hydrotreat-water-quality-mlp"
    assert len(payload["predictions"]) == 5
    assert payload["primary"]["parameter"] == "cod_out_mg_l"
    assert 0.0 <= payload["primary"]["confidence"] <= 1.0
    assert payload["explanations"]
    assert "not a certified" in payload["disclaimer"].lower()


def test_anomaly_and_discharge_endpoints() -> None:
    with client() as test_client:
        anomaly = test_client.post(
            "/v1/predict/anomaly",
            json={"plantId": 1, "features": {**FEATURES, "dissolved_oxygen_mg_l": 0.2, "ph": 9.9}},
        )
        risk = test_client.post(
            "/v1/predict/discharge-risk",
            json={"plantId": 1, "features": {**FEATURES, "cod_in_mg_l": 1500.0}},
        )
    assert anomaly.status_code == 200
    assert anomaly.json()["anomaly"]["score"] >= 0
    assert risk.status_code == 200
    assert 0.0 <= risk.json()["discharge"]["risk"] <= 1.0


def test_unknown_prediction_type_returns_404() -> None:
    with client() as test_client:
        response = test_client.post("/v1/predict/not-a-model", json={"plantId": 1, "features": {}})
    assert response.status_code == 404
