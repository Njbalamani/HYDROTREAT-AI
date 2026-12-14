export type Role = 'ADMIN' | 'ENGINEER' | 'OPERATOR' | 'VIEWER'

export interface UserInfo {
  id: number
  username: string
  displayName: string
  role: Role
}

export interface LoginResponse {
  token: string
  tokenType: string
  expiresInSeconds: number
  user: UserInfo
}

export interface PlantRef {
  id: number
  code: string
  name: string
  location: string | null
  jurisdiction: string | null
  designCapacityM3d: number | null
  timezone: string
  description: string | null
}

export interface SensorCard {
  id: number
  tag: string
  name: string
  measurementType: string
  unit: string
  minValid: number | null
  maxValid: number | null
  status: string
  calibrationDueAt: string | null
  lastValue: number | null
  lastRecordedAt: string | null
  qualityFlag: string | null
  synthetic: boolean | null
}

export interface EquipmentCard {
  id: number
  tag: string
  name: string
  equipmentType: string
  status: string
  conditionScore: number | null
  runtimeHours: number | null
  lastMaintenanceAt: string | null
  failureRisk: number | null
}

export interface UnitCard {
  id: number
  code: string
  name: string
  unitType: string
  modelRef: string | null
  glbModelKey: string | null
  capacityM3: number | null
  status: string
  position: number[]
  equipment: EquipmentCard[]
  sensorTags: string[]
}

export interface StageCard {
  id: number
  code: string
  name: string
  stageType: string
  sequenceNo: number
  description: string | null
  targetEfficiency: number | null
  units: UnitCard[]
  sensors: SensorCard[]
}

export interface FlowLink {
  fromStageCode: string
  toStageCode: string
  kind: string
  label: string
}

export interface CameraAnchor {
  stageCode: string
  position: number[]
  target: number[]
}

export interface TwinResponse {
  plant: PlantRef
  stages: StageCard[]
  sensors: SensorCard[]
  flowLinks: FlowLink[]
  cameraAnchors: CameraAnchor[]
  latestReadingAt: string | null
  disclaimer: string
}

export interface SensorReading {
  id: number
  sensorId: number
  sensorTag: string
  measurementType: string
  unit: string
  value: number
  recordedAt: string
  qualityFlag: string
  synthetic: boolean
  source: string
}

export interface SensorStats {
  sensorId: number
  sensorTag: string
  unit: string
  from: string
  to: string
  count: number
  avg: number | null
  min: number | null
  max: number | null
  lastValue: number | null
  lastRecordedAt: string | null
}

export interface ProcessRecord {
  id: number
  stageId: number | null
  stageCode: string | null
  recordedAt: string
  influentFlowM3h: number | null
  effluentFlowM3h: number | null
  ph: number | null
  codIn: number | null
  codOut: number | null
  bodIn: number | null
  bodOut: number | null
  tssIn: number | null
  tssOut: number | null
  dissolvedOxygen: number | null
  energyKwh: number | null
  chemicalDoseKg: number | null
  synthetic: boolean
}

export interface Efficiency {
  stageId: number
  stageCode: string
  stageName: string
  codRemovalPct: number | null
  bodRemovalPct: number | null
  tssRemovalPct: number | null
  records: number
  estimated: boolean
  periodStart: string
  periodEnd: string
}

export interface Prediction {
  id: number
  plantId: number
  stageId: number | null
  predictionType: string
  modelName: string
  modelVersion: string
  targetParameter: string
  predictedValue: number | null
  unit: string | null
  confidence: number | null
  horizonMinutes: number | null
  features: Record<string, unknown> | null
  explanation: {
    explanations?: { feature: string; value: number; contribution: number; direction: string }[]
    summary?: string
    disclaimer?: string
    anomaly?: Record<string, unknown>
    discharge?: Record<string, unknown>
    trend?: Record<string, unknown>
  } | null
  synthetic: boolean
  reviewed: boolean
  reviewNote: string | null
  createdAt: string
}

export interface Alert {
  id: number
  plantId: number | null
  alertType: string
  severity: string
  message: string
  sourceType: string | null
  sourceId: string | null
  acknowledged: boolean
  acknowledgedBy: string | null
  acknowledgedAt: string | null
  createdAt: string
}

export interface Dashboard {
  plantId: number
  plantName: string
  generatedAt: string
  kpis: Record<string, number | string | null>
  stagePerformance: Efficiency[]
  energy: Record<string, number | string | null>
  compliance: Record<string, number | string | null>
  devices: Record<string, number | string | null>
  alerts: Alert[]
  recentPredictions: Prediction[]
  disclaimer: string
}

export interface Equipment {
  id: number
  tag: string
  name: string
  equipmentType: string
  manufacturer: string | null
  model: string | null
  status: string
  conditionScore: number | null
  runtimeHours: number | null
  lastMaintenanceAt: string | null
  failureRisk: number | null
  processUnitId: number | null
  processUnitCode: string | null
  stageCode: string | null
  openWorkOrders: number
}

export interface Maintenance {
  id: number
  equipmentId: number
  equipmentTag: string
  code: string
  title: string
  description: string | null
  priority: string
  status: string
  reportedAt: string
  scheduledAt: string | null
  completedAt: string | null
  assignedTo: string | null
  downtimeMinutes: number | null
  failureRiskAtCreation: number | null
  createdBy: string | null
  notes: string | null
}

export interface SludgeRecord {
  id: number
  stageId: number | null
  recordType: string
  quantityKg: number
  drySolidsPct: number | null
  qualityParam: string | null
  destination: string | null
  contractor: string | null
  transportRef: string | null
  recordedAt: string
  notes: string | null
}

export interface SludgeSummary {
  plantId: number
  periodStart: string
  periodEnd: string
  totalQuantityKg: number
  byType: Record<string, { quantityKg: number; avgDrySolidsPct: number | null; records: number }>
  note: string
}

export interface ComplianceRule {
  id: number
  plantId: number | null
  parameter: string
  minValue: number | null
  maxValue: number | null
  unit: string
  jurisdiction: string | null
  legalSource: string | null
  effectiveFrom: string | null
  effectiveTo: string | null
  ruleVersion: string | null
  notes: string | null
  active: boolean
}

export interface WaterSample {
  id: number
  sampleCode: string
  stageId: number | null
  sensorId: number | null
  sampledAt: string
  sampledBy: string | null
  samplingPoint: string
  sampleType: string
  notes: string | null
}

export interface WaterResult {
  id: number
  sampleId: number
  sampleCode: string
  parameter: string
  value: number
  unit: string
  method: string | null
  laboratory: string | null
  analyzedAt: string
  resultStatus: string
  limitStatus: string
  notes: string | null
}

export interface ComplianceReport {
  id: number
  plantId: number
  reportCode: string
  periodStart: string
  periodEnd: string
  generatedAt: string
  generatedBy: string
  status: string
  summary: Record<string, unknown> | null
  findings: unknown[] | null
  reviewedBy: string | null
  reviewedAt: string | null
  approvalNotes: string | null
}

export interface Incident {
  id: number
  code: string
  incidentType: string
  severity: string
  occurredAt: string
  reportedAt: string
  description: string
  status: string
  correctiveAction: string | null
  reportedBy: string | null
  closedAt: string | null
}

export interface AuditEntry {
  id: number
  actor: string
  actorType: string
  action: string
  entityType: string
  entityId: string
  detail: unknown
  ipAddress: string | null
  createdAt: string
}

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
  size: number
}

export interface AiHealth {
  status: string
  service: string
  version: string
  modelsLoaded: string[]
  dataSource: string
  disclaimer: string
  proxiedBy: string
}

export interface TelemetryEvent {
  type: 'telemetry' | 'alert'
  reading?: SensorReading
  alertType?: string
  severity?: string
  message?: string
  sensorTag?: string
  createdAt?: string
}
