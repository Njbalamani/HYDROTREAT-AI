"""Generate the schematic tank asset used by the digital-twin scene.

This intentionally uses only the Python standard library so the asset can be
rebuilt on a clean workstation without Blender or a glTF toolchain.
"""
from __future__ import annotations

import json
import math
import struct
from pathlib import Path

SEGMENTS = 48


class MeshBuilder:
    def __init__(self) -> None:
        self.positions: list[tuple[float, float, float]] = []
        self.normals: list[tuple[float, float, float]] = []
        self.indices: list[int] = []

    def vertex(self, position, normal) -> int:
        index = len(self.positions)
        self.positions.append(tuple(float(v) for v in position))
        self.normals.append(tuple(float(v) for v in normal))
        return index

    def triangle(self, a: int, b: int, c: int) -> None:
        self.indices.extend((a, b, c))


def cylinder(mesh: MeshBuilder, radius: float, y0: float, y1: float, *,
             caps: bool = True, offset_x: float = 0.0, offset_z: float = 0.0) -> None:
    lower: list[int] = []
    upper: list[int] = []
    for i in range(SEGMENTS):
        angle = (i / SEGMENTS) * math.tau
        x = math.cos(angle) * radius
        z = math.sin(angle) * radius
        lower.append(mesh.vertex((x + offset_x, y0, z + offset_z), (math.cos(angle), 0.0, math.sin(angle))))
        upper.append(mesh.vertex((x + offset_x, y1, z + offset_z), (math.cos(angle), 0.0, math.sin(angle))))
    for i in range(SEGMENTS):
        j = (i + 1) % SEGMENTS
        mesh.triangle(lower[i], upper[i], upper[j])
        mesh.triangle(lower[i], upper[j], lower[j])

    if caps:
        top_centre = mesh.vertex((offset_x, y1, offset_z), (0.0, 1.0, 0.0))
        bottom_centre = mesh.vertex((offset_x, y0, offset_z), (0.0, -1.0, 0.0))
        top_ring = []
        bottom_ring = []
        for i in range(SEGMENTS):
            angle = (i / SEGMENTS) * math.tau
            x = math.cos(angle) * radius
            z = math.sin(angle) * radius
            top_ring.append(mesh.vertex((x + offset_x, y1, z + offset_z), (0.0, 1.0, 0.0)))
            bottom_ring.append(mesh.vertex((x + offset_x, y0, z + offset_z), (0.0, -1.0, 0.0)))
        for i in range(SEGMENTS):
            j = (i + 1) % SEGMENTS
            mesh.triangle(top_centre, top_ring[j], top_ring[i])
            mesh.triangle(bottom_centre, bottom_ring[i], bottom_ring[j])


def dome(mesh: MeshBuilder, radius: float, base_y: float, height: float) -> None:
    rings: list[list[int]] = []
    ring_count = 10
    for r in range(ring_count + 1):
        phi = (r / ring_count) * (math.pi / 2)
        ring_radius = radius * math.cos(phi)
        y = base_y + math.sin(phi) * height
        ring: list[int] = []
        for i in range(SEGMENTS):
            angle = (i / SEGMENTS) * math.tau
            x = math.cos(angle) * ring_radius
            z = math.sin(angle) * ring_radius
            nx = math.cos(phi) * math.cos(angle)
            ny = math.sin(phi)
            nz = math.cos(phi) * math.sin(angle)
            ring.append(mesh.vertex((x, y, z), (nx, ny, nz)))
        rings.append(ring)

    for r in range(ring_count):
        for i in range(SEGMENTS):
            j = (i + 1) % SEGMENTS
            a = rings[r][i]
            b = rings[r][j]
            c = rings[r + 1][j]
            d = rings[r + 1][i]
            mesh.triangle(a, d, c)
            mesh.triangle(a, c, b)


def outlet(mesh: MeshBuilder) -> None:
    radius = 0.18
    x0, x1 = 1.34, 2.25
    y, z = 1.35, 0.1
    near: list[int] = []
    far: list[int] = []
    for i in range(SEGMENTS):
        angle = (i / SEGMENTS) * math.tau
        cy = math.cos(angle) * radius
        cz = math.sin(angle) * radius
        normal = (0.0, math.cos(angle), math.sin(angle))
        near.append(mesh.vertex((x0, y + cy, z + cz), normal))
        far.append(mesh.vertex((x1, y + cy, z + cz), normal))
    for i in range(SEGMENTS):
        j = (i + 1) % SEGMENTS
        mesh.triangle(near[i], far[i], far[j])
        mesh.triangle(near[i], far[j], near[j])

    cap = mesh.vertex((x1, y, z), (1.0, 0.0, 0.0))
    far_cap_ring: list[int] = []
    for i in range(SEGMENTS):
        angle = (i / SEGMENTS) * math.tau
        cy = math.cos(angle) * radius
        cz = math.sin(angle) * radius
        far_cap_ring.append(mesh.vertex((x1, y + cy, z + cz), (1.0, 0.0, 0.0)))
    for i in range(SEGMENTS):
        j = (i + 1) % SEGMENTS
        mesh.triangle(cap, far_cap_ring[i], far_cap_ring[j])


def platform(mesh: MeshBuilder) -> None:
    cylinder(mesh, 1.58, -0.02, 0.14, caps=True)
    for angle in (0.4, 2.5, 4.6):
        x = math.cos(angle) * 1.26
        z = math.sin(angle) * 1.26
        cylinder(mesh, 0.11, 0.14, 0.42, caps=True, offset_x=x, offset_z=z)


def build() -> MeshBuilder:
    mesh = MeshBuilder()
    platform(mesh)
    cylinder(mesh, 1.4, 0.32, 2.46, caps=False)
    dome(mesh, 1.4, 2.46, 0.7)
    outlet(mesh)
    return mesh


def align(data: bytes, fill: bytes = b"\x00") -> bytes:
    remainder = len(data) % 4
    return data if remainder == 0 else data + fill * (4 - remainder)


def main() -> None:
    mesh = build()
    positions = b"".join(struct.pack("<3f", *p) for p in mesh.positions)
    normals = b"".join(struct.pack("<3f", *n) for n in mesh.normals)
    indices = b"".join(struct.pack("<H", i) for i in mesh.indices)
    positions = align(positions)
    normals = align(normals)
    indices = align(indices)

    xs = [p[0] for p in mesh.positions]
    ys = [p[1] for p in mesh.positions]
    zs = [p[2] for p in mesh.positions]
    binary = positions + normals + indices
    offset_pos = 0
    offset_normals = len(positions)
    offset_indices = len(positions) + len(normals)

    document = {
        "asset": {"version": "2.0", "generator": "HYDROTREAT schematic tank generator"},
        "scene": 0,
        "scenes": [{"nodes": [0]}],
        "nodes": [{"mesh": 0, "name": "SchematicTreatmentTank"}],
        "meshes": [{
            "name": "TankGeometry",
            "primitives": [{
                "attributes": {"POSITION": 0, "NORMAL": 1},
                "indices": 2,
                "material": 0,
            }],
        }],
        "materials": [{
            "name": "TankShell",
            "pbrMetallicRoughness": {
                "baseColorFactor": [0.24, 0.78, 0.70, 1.0],
                "metallicFactor": 0.72,
                "roughnessFactor": 0.32,
            },
            "emissiveFactor": [0.012, 0.065, 0.055],
            "doubleSided": True,
        }],
        "buffers": [{"byteLength": len(binary)}],
        "bufferViews": [
            {"buffer": 0, "byteOffset": offset_pos, "byteLength": len(positions), "target": 34962},
            {"buffer": 0, "byteOffset": offset_normals, "byteLength": len(normals), "target": 34962},
            {"buffer": 0, "byteOffset": offset_indices, "byteLength": len(indices), "target": 34963},
        ],
        "accessors": [
            {
                "bufferView": 0, "componentType": 5126, "count": len(mesh.positions), "type": "VEC3",
                "min": [min(xs), min(ys), min(zs)], "max": [max(xs), max(ys), max(zs)],
            },
            {
                "bufferView": 1, "componentType": 5126, "count": len(mesh.normals), "type": "VEC3",
            },
            {
                "bufferView": 2, "componentType": 5123, "count": len(mesh.indices), "type": "SCALAR",
                "min": [0], "max": [len(mesh.positions) - 1],
            },
        ],
    }

    json_bytes = align(json.dumps(document, separators=(",", ":")).encode("utf-8"), b" ")
    binary = align(binary)
    total = 12 + 8 + len(json_bytes) + 8 + len(binary)
    header = struct.pack("<4sII", b"glTF", 2, total)
    json_chunk = struct.pack("<I4s", len(json_bytes), b"JSON") + json_bytes
    bin_chunk = struct.pack("<I4s", len(binary), b"BIN\x00") + binary
    output = header + json_chunk + bin_chunk

    destination = Path(__file__).resolve().parents[1] / "public" / "models" / "tank.glb"
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_bytes(output)
    print(f"Wrote {destination} ({len(output)} bytes, {len(mesh.positions)} vertices, {len(mesh.indices) // 3} triangles)")


if __name__ == "__main__":
    main()
