# Digital Twin

## Purpose

The digital twin is a schematic operations view. It maps database records for treatment stages, process units, sensors, and flow links into an interactive 3D scene. It is not a physics simulation, CFD model, structural model, or validated plant replica.

## Scene Composition

- React Three Fiber renders tanks, sensor beacons, flow pipes, labels, and camera transitions.
- Stage coordinates come from `process_unit.layout_x`, `layout_y`, and `layout_z`.
- The backend supplies camera anchors for each stage.
- Sensor beacons reflect live stage telemetry and status.
- Camera selection smooths toward the selected stage anchor.
- The twin response includes an explicit schematic-geometry disclaimer.

## Model Asset

`frontend/scripts/generate_tank_glb.py` generates `frontend/public/models/tank.glb` using only the Python standard library.

```powershell
python frontend\scripts\generate_tank_glb.py
```

The generated asset is glTF 2.0 with approximately 1,545 vertices and 1,968 triangles. The frontend clones the loaded model per process unit.

## Coordinate Conventions

- `x` is plant width.
- `y` is vertical elevation.
- `z` is plant depth.
- One scene unit represents a schematic meter-scale spacing, not a surveyed coordinate.
- Units are arranged by stage and per-unit layout metadata.
- Camera anchors are generated from the first unit in each stage.

## Interaction

- Select a stage from the navigator to move the camera.
- Select a tank to focus its stage.
- Live WebSocket readings update sensor beacons.
- The scene is loaded on the Twin route and uses Suspense while the GLB asset loads.

## Limits

- No pipe hydraulics, head loss, mixing, aeration, or reaction kinetics are simulated.
- Equipment geometry is representative rather than vendor-accurate.
- Layout values are demo engineering metadata.
- Sensor colors indicate status and recent readings, not certified instrument health.
- The scene is unsuitable for construction, safety, or regulatory use.

## Extension Path

1. Replace schematic positions with surveyed plant coordinates.
2. Add equipment-level assets with stable asset identifiers.
3. Attach maintenance state and live sensor tags to individual meshes.
4. Add time-series playback using daily rollups.
5. Add alarm overlays and incident annotations.
6. If physical simulation is required, integrate an independently validated process model and label it separately from the schematic twin.



