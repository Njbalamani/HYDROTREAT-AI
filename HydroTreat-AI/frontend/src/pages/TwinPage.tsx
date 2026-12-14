import { Canvas, useFrame, useThree } from '@react-three/fiber'
import { Html, Line, OrbitControls, useGLTF } from '@react-three/drei'
import { Boxes, MousePointer2, Radio, Rotate3D, Waves } from 'lucide-react'
import { Suspense, useEffect, useMemo, useRef, useState } from 'react'
import * as THREE from 'three'
import { api } from '../api'
import { dateTime, number, relative, titleCase } from '../format'
import { useAsync } from '../hooks'
import { usePlant } from '../state'
import type { CameraAnchor, SensorCard, StageCard, UnitCard } from '../types'
import { Badge, Empty, ErrorPanel, Loading, PageHeader, Panel, StatusBadge } from '../components/ui'

const palette = {
  cyan: '#46f0c4',
  blue: '#64b7ff',
  amber: '#ffb84b',
  red: '#ff6b6b',
  slate: '#8aa3b5',
}

function statusColour(status: string | null | undefined): string {
  const value = (status ?? '').toUpperCase()
  if (['ONLINE', 'RUNNING', 'OPERATIONAL', 'ACTIVE', 'GOOD'].includes(value)) return palette.cyan
  if (['MAINTENANCE', 'DEGRADED', 'STANDBY', 'WARNING', 'CALIBRATION_DUE'].includes(value)) return palette.amber
  if (['OFFLINE', 'INACTIVE', 'FAILED', 'FAULT', 'CRITICAL'].includes(value)) return palette.red
  return palette.slate
}

function unitPosition(unit: UnitCard, index: number): THREE.Vector3 {
  const raw = Array.isArray(unit.position) && unit.position.length >= 3 ? unit.position : null
  if (raw) return new THREE.Vector3(Number(raw[0]) || 0, Number(raw[1]) || 0, Number(raw[2]) || 0)
  return new THREE.Vector3(-12 + index * 6, 0, 0)
}

function stageCentre(stage: StageCard, index: number): THREE.Vector3 {
  if (stage.units.length === 0) return new THREE.Vector3(-12 + index * 6, 0, 0)
  return stage.units
    .map((unit, unitIndex) => unitPosition(unit, unitIndex))
    .reduce((sum, point) => sum.add(point), new THREE.Vector3())
    .divideScalar(stage.units.length)
}

function CameraRig({ anchor }: { anchor: CameraAnchor | null }) {
  const { camera } = useThree()
  const controls = useRef<any>(null)
  const progress = useRef(0)
  const position = useMemo(
    () => new THREE.Vector3(...(anchor?.position ?? [0, 10, 20])),
    [anchor],
  )
  const target = useMemo(() => new THREE.Vector3(...(anchor?.target ?? [0, 1, 0])), [anchor])

  useEffect(() => {
    progress.current = 0
  }, [anchor])

  useFrame((_, delta) => {
    if (progress.current > 2.4) return
    progress.current += delta
    const ease = Math.min(1, progress.current / 1.3)
    camera.position.lerp(position, 0.055 * ease)
    if (controls.current) {
      controls.current.target.lerp(target, 0.075 * ease)
      controls.current.update()
    }
  })

  return (
    <OrbitControls
      ref={controls}
      makeDefault
      enableDamping
      dampingFactor={0.08}
      minDistance={5}
      maxDistance={42}
      maxPolarAngle={Math.PI / 2.12}
      target={target}
    />
  )
}

function TankUnit({
  unit,
  index,
  template,
  selected,
  onSelect,
}: {
  unit: UnitCard
  index: number
  template: THREE.Group
  selected: boolean
  onSelect: () => void
}) {
  const position = useMemo(() => unitPosition(unit, index), [unit, index])
  const clone = useMemo(() => {
    const next = template.clone(true)
    next.traverse((child) => {
      if (!(child instanceof THREE.Mesh)) return
      const source = child.material
      const materials = Array.isArray(source) ? source : [source]
      child.material = materials.map((material) => {
        const copy = (material as THREE.MeshStandardMaterial).clone()
        copy.color = new THREE.Color(statusColour(unit.status))
        copy.emissive = new THREE.Color(selected ? '#216b60' : '#071419')
        copy.emissiveIntensity = selected ? 0.55 : 0.12
        copy.roughness = 0.55
        copy.metalness = 0.68
        return copy
      }) as unknown as THREE.Material
      child.castShadow = true
      child.receiveShadow = true
    })
    return next
  }, [template, unit.status, selected])

  return (
    <group position={[position.x, position.y, position.z]}>
      <primitive
        object={clone}
        onClick={(event: { stopPropagation: () => void }) => {
          event.stopPropagation()
          onSelect()
        }}
      />
      <mesh position={[0, 0.06, 0]} rotation={[-Math.PI / 2, 0, 0]} receiveShadow>
        <circleGeometry args={[2.35, 48]} />
        <meshStandardMaterial color={selected ? '#1c665c' : '#0c2028'} transparent opacity={0.34} />
      </mesh>
      {selected && (
        <Html position={[0, 3.35, 0]} center distanceFactor={15} zIndexRange={[20, 0]}>
          <div className="twin-label selected">
            <b>{unit.code}</b>
            <span>{unit.name}</span>
          </div>
        </Html>
      )}
      {!selected && (
        <Html position={[0, 3.15, 0]} center distanceFactor={19} zIndexRange={[10, 0]}>
          <div className="twin-label">
            <b>{unit.code}</b>
            <span>{unit.status}</span>
          </div>
        </Html>
      )}
    </group>
  )
}

function SensorBeacon({ sensor, index, total }: { sensor: SensorCard; index: number; total: number }) {
  const ref = useRef<THREE.Mesh>(null)
  const angle = (index / Math.max(1, total)) * Math.PI * 2
  const colour = statusColour(sensor.status)
  useFrame((state) => {
    if (!ref.current) return
    const pulse = 1 + Math.sin(state.clock.elapsedTime * 2.4 + index) * 0.24
    ref.current.scale.setScalar(pulse)
  })
  return (
    <mesh ref={ref} position={[Math.cos(angle) * 2.15, 1.4 + (index % 2) * 0.45, Math.sin(angle) * 2.15]}>
      <sphereGeometry args={[0.11, 16, 16]} />
      <meshStandardMaterial color={colour} emissive={colour} emissiveIntensity={2.6} toneMapped={false} />
    </mesh>
  )
}

function FlowPipe({
  start,
  end,
  index,
  active,
}: {
  start: THREE.Vector3
  end: THREE.Vector3
  index: number
  active: boolean
}) {
  const particle = useRef<THREE.Mesh>(null)
  const points = useMemo(() => {
    const a = start.clone().setY(1.2)
    const b = end.clone().setY(1.2)
    return [a, b]
  }, [start, end])

  useFrame((state) => {
    if (!particle.current) return
    const speed = active ? 0.16 : 0.065
    const t = (state.clock.elapsedTime * speed + index * 0.13) % 1
    particle.current.position.copy(points[0]).lerp(points[1], t)
  })

  return (
    <group>
      <Line points={points} color={active ? '#2c8073' : '#28434c'} lineWidth={1.2} transparent opacity={0.8} />
      <mesh ref={particle}>
        <sphereGeometry args={[active ? 0.12 : 0.07, 10, 10]} />
        <meshStandardMaterial
          color={active ? palette.cyan : palette.slate}
          emissive={active ? palette.cyan : palette.slate}
          emissiveIntensity={active ? 2.8 : 0.8}
          toneMapped={false}
        />
      </mesh>
    </group>
  )
}

function TwinScene({
  stages,
  selectedCode,
  onSelect,
}: {
  stages: StageCard[]
  selectedCode: string | null
  onSelect: (code: string) => void
}) {
  const { scene } = useGLTF('/models/tank.glb')
  const centres = useMemo(
    () => new Map(stages.map((stage, index) => [stage.code, stageCentre(stage, index)])),
    [stages],
  )
  const links = useMemo(
    () =>
      stages.slice(0, -1).map((stage, index) => {
        const next = stages[index + 1]
        return {
          start: centres.get(stage.code) ?? new THREE.Vector3(),
          end: centres.get(next.code) ?? new THREE.Vector3(),
          active: stage.units.some((unit) => ['ONLINE', 'RUNNING', 'OPERATIONAL'].includes(unit.status)),
          index,
        }
      }),
    [stages, centres],
  )

  return (
    <>
      <color attach="background" args={['#061217']} />
      <fog attach="fog" args={['#061217', 30, 74]} />
      <ambientLight intensity={0.55} />
      <directionalLight position={[8, 18, 10]} intensity={1.55} color="#d6fbff" castShadow />
      <pointLight position={[-14, 7, -5]} intensity={35} distance={28} color="#1f7169" />
      <pointLight position={[14, 4, 8]} intensity={22} distance={24} color="#38639a" />

      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, -0.08, 0]} receiveShadow>
        <planeGeometry args={[54, 38]} />
        <meshStandardMaterial color="#081920" roughness={0.82} metalness={0.18} />
      </mesh>
      <gridHelper args={[54, 27, '#17353d', '#10262d']} position={[0, -0.02, 0]} />

      {links.map((link) => (
        <FlowPipe key={link.index} start={link.start} end={link.end} index={link.index} active={link.active} />
      ))}

      {stages.flatMap((stage, stageIndex) =>
        stage.units.length === 0 ? (
          <Html key={`empty-${stage.code}`} position={stageCentre(stage, stageIndex).toArray()} center distanceFactor={18}>
            <div className="twin-label muted">{stage.code} · no units</div>
          </Html>
        ) : (
          stage.units.map((unit, unitIndex) => (
            <group key={unit.id}>
              <TankUnit
                unit={unit}
                index={unitIndex}
                template={scene}
                selected={selectedCode === stage.code}
                onSelect={() => onSelect(stage.code)}
              />
              {unit.sensorTags.slice(0, 3).map((tag, index) => {
                const sensor = stage.sensors.find((item) => item.tag === tag)
                if (!sensor) return null
                return (
                  <group key={tag} position={unitPosition(unit, unitIndex).toArray()}>
                    <SensorBeacon sensor={sensor} index={index} total={Math.min(3, unit.sensorTags.length)} />
                  </group>
                )
              })}
            </group>
          ))
        ),
      )}
    </>
  )
}

export default function TwinPage() {
  const { plant } = usePlant()
  const twin = useAsync(() => (plant ? api.twin(plant.id) : Promise.resolve(null)), [plant?.id])
  const [selectedCode, setSelectedCode] = useState<string | null>(null)

  useEffect(() => {
    if (!twin.data) return
    setSelectedCode((current) => current ?? twin.data?.stages[0]?.code ?? null)
  }, [twin.data])

  if (!plant) return <Empty label="No plant selected" />
  if (twin.loading && !twin.data) return <Loading label="Assembling digital twin" />
  if (twin.error) return <ErrorPanel message={twin.error} retry={twin.reload} />
  const data = twin.data
  if (!data) return <Empty label="No twin geometry available" />

  const selected = data.stages.find((stage) => stage.code === selectedCode) ?? data.stages[0] ?? null
  const anchor = data.cameraAnchors.find((item) => item.stageCode === selectedCode) ?? null

  return (
    <>
      <PageHeader
        eyebrow="Schematic digital twin"
        title="Treatment train"
        description={`${data.stages.length} stages · ${data.sensors.length} instruments · last reading ${relative(
          data.latestReadingAt,
        )}. Geometry is schematic and is not a CFD or survey model.`}
        action={
          <div className="header-chip">
            <Rotate3D size={16} />
            <span>Drag to orbit · scroll to zoom</span>
          </div>
        }
      />

      <div className="twin-layout">
        <Panel className="twin-canvas-panel" accent>
          <div className="canvas-badge">
            <span className="live-dot on" /> LIVE SCHEMATIC
          </div>
          <div className="canvas-legend">
            <span><i className="dot-good" /> operational</span>
            <span><i className="dot-warn" /> degraded</span>
            <span><i className="dot-bad" /> offline</span>
          </div>
          <div className="twin-canvas">
            <Canvas
              shadows
              dpr={[1, 1.8]}
              camera={{ position: [0, 13, 26], fov: 40 }}
              onPointerMissed={() => undefined}
            >
              <Suspense fallback={null}>
                <TwinScene stages={data.stages} selectedCode={selectedCode} onSelect={setSelectedCode} />
              </Suspense>
              <CameraRig anchor={anchor} />
            </Canvas>
          </div>
          <div className="canvas-foot">
            <MousePointer2 size={14} />
            <span>Select a vessel to inspect stage telemetry.</span>
            <span className="canvas-foot-right">{data.disclaimer}</span>
          </div>
        </Panel>

        <div className="twin-side">
          <Panel title={selected?.name ?? 'Select a stage'} eyebrow={selected?.code ?? 'Process stage'}>
            {!selected ? (
              <Empty label="Select a stage in the scene" />
            ) : (
              <>
                <div className="stage-detail-head">
                  <div>
                    <span>{selected.stageType.replaceAll('_', ' ')}</span>
                    <small>Sequence {selected.sequenceNo}</small>
                  </div>
                  <StatusBadge value={selected.units[0]?.status ?? 'UNKNOWN'} />
                </div>
                <p className="stage-description">
                  {selected.description ?? 'No stage description has been recorded.'}
                </p>
                <div className="stage-detail-stats">
                  <div>
                    <span>Target</span>
                    <strong>{number(selected.targetEfficiency, 0)}%</strong>
                  </div>
                  <div>
                    <span>Units</span>
                    <strong>{selected.units.length}</strong>
                  </div>
                  <div>
                    <span>Sensors</span>
                    <strong>{selected.sensors.length}</strong>
                  </div>
                </div>
                <div className="mini-section">
                  <div className="eyebrow">Equipment</div>
                  {selected.units.flatMap((unit) =>
                    unit.equipment.map((equipment) => (
                      <div className="equipment-mini" key={equipment.id}>
                        <Waves size={14} />
                        <span>{equipment.tag} · {equipment.name}</span>
                        <StatusBadge value={equipment.status} />
                      </div>
                    )),
                  )}
                  {selected.units.every((unit) => unit.equipment.length === 0) && (
                    <Empty label="No equipment mapped to this stage" />
                  )}
                </div>
              </>
            )}
          </Panel>

          <Panel title="Stage navigator" eyebrow="Camera anchors">
            <div className="stage-navigator">
              {data.stages.map((stage) => (
                <button
                  type="button"
                  key={stage.code}
                  className={`stage-nav ${selectedCode === stage.code ? 'active' : ''}`}
                  onClick={() => setSelectedCode(stage.code)}
                >
                  <span>{stage.sequenceNo}</span>
                  <div>
                    <b>{stage.code}</b>
                    <small>{stage.name}</small>
                  </div>
                  <StatusBadge value={stage.units[0]?.status ?? 'UNKNOWN'} />
                </button>
              ))}
            </div>
          </Panel>
        </div>
      </div>

      <div className="twin-lower">
        <Panel title="Instrument health" eyebrow="Sensor beacons in the scene">
          <div className="sensor-beacon-list">
            {data.sensors.slice(0, 12).map((sensor) => (
              <div className="beacon-row" key={sensor.id}>
                <span className={`beacon-dot ${sensor.status.toLowerCase()}`} />
                <div>
                  <b>{sensor.tag}</b>
                  <span>{sensor.measurementType} · {sensor.unit}</span>
                </div>
                <strong>{number(sensor.lastValue, 2)}</strong>
                <small>{sensor.qualityFlag ?? 'UNKNOWN'}</small>
              </div>
            ))}
          </div>
        </Panel>
        <Panel title="Flow map" eyebrow="Stage-to-stage transfers">
          <div className="flow-map">
            {data.flowLinks.map((link) => (
              <div className="flow-link" key={`${link.fromStageCode}-${link.toStageCode}`}>
                <Badge tone="neutral">{link.fromStageCode}</Badge>
                <span className="flow-arrow">→</span>
                <Badge tone="neutral">{link.toStageCode}</Badge>
                <span>{titleCase(link.kind)} · {link.label}</span>
              </div>
            ))}
            {data.flowLinks.length === 0 && <Empty label="No flow links configured" />}
          </div>
          <div className="flow-status">
            <Boxes size={16} />
            <span>{data.stages.reduce((sum, stage) => sum + stage.units.length, 0)} modelled vessels</span>
            <Radio size={16} />
            <span>{data.sensors.filter((sensor) => sensor.status === 'ACTIVE').length} active instruments</span>
          </div>
        </Panel>
      </div>

      <p className="page-disclaimer">
        Last geometry/telemetry refresh: {dateTime(data.latestReadingAt)}. {data.disclaimer}
      </p>
    </>
  )
}
