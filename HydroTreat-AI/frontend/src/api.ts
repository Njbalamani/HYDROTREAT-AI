import type {
  AiHealth,
  Alert,
  AuditEntry,
  ComplianceReport,
  ComplianceRule,
  Dashboard,
  Equipment,
  Incident,
  LoginResponse,
  Maintenance,
  Page,
  PlantRef,
  Prediction,
  ProcessRecord,
  SensorCard,
  SensorReading,
  SensorStats,
  SludgeRecord,
  SludgeSummary,
  TwinResponse,
  UserInfo,
  WaterResult,
  WaterSample,
} from './types'

const TOKEN_KEY = 'hydrotreat_access_token'
const USER_KEY = 'hydrotreat_user'

export class ApiError extends Error {
  status: number
  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

export const session = {
  token(): string | null {
    return localStorage.getItem(TOKEN_KEY)
  },
  user(): UserInfo | null {
    const raw = localStorage.getItem(USER_KEY)
    if (!raw) return null
    try {
      return JSON.parse(raw) as UserInfo
    } catch {
      return null
    }
  },
  save(token: string, user: UserInfo) {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(USER_KEY, JSON.stringify(user))
  },
  clear() {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  },
}

async function request<T>(path: string, init: RequestInit = {}, auth = true): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  const token = session.token()
  if (auth && token) {
    headers.set('Authorization', `Bearer ${token}`)
  }
  const response = await fetch(`/api${path}`, { ...init, headers })
  const text = await response.text()
  if (!response.ok) {
    let message = response.statusText
    if (text) {
      try {
        const parsed = JSON.parse(text)
        message = parsed.message ?? parsed.detail ?? parsed.error ?? message
      } catch {
        message = text
      }
    }
    if (response.status === 401 && auth) {
      session.clear()
    }
    throw new ApiError(response.status, message)
  }
  if (response.status === 204 || !text) {
    return undefined as T
  }
  return JSON.parse(text) as T
}

function query(values: Record<string, string | number | boolean | null | undefined>): string {
  const params = new URLSearchParams()
  Object.entries(values).forEach(([key, value]) => {
    if (value !== null && value !== undefined && value !== '') {
      params.set(key, String(value))
    }
  })
  const text = params.toString()
  return text ? `?${text}` : ''
}

export const api = {
  login(username: string, password: string) {
    return request<LoginResponse>(
      '/auth/login',
      { method: 'POST', body: JSON.stringify({ username, password }) },
      false,
    )
  },
  me() {
    return request<UserInfo>('/auth/me')
  },
  logout() {
    return request<void>('/auth/logout', { method: 'POST' })
  },
  plants() {
    return request<PlantRef[]>('/plants')
  },
  plant(id: number) {
    return request<PlantRef>(`/plants/${id}`)
  },
  dashboard(plantId: number) {
    return request<Dashboard>(`/plants/${plantId}/dashboard`)
  },
  twin(plantId: number) {
    return request<TwinResponse>(`/plants/${plantId}/twin`)
  },
  sensors(plantId: number) {
    return request<SensorCard[]>(`/plants/${plantId}/sensors`)
  },
  sensorReadings(sensorId: number, hours = 24) {
    const to = new Date()
    const from = new Date(to.getTime() - hours * 3600_000)
    return request<SensorReading[]>(
      `/sensors/${sensorId}/readings${query({
        from: from.toISOString(),
        to: to.toISOString(),
        limit: 3000,
      })}`,
    )
  },
  sensorHourly(sensorId: number, days = 7) {
    const to = new Date()
    const from = new Date(to.getTime() - days * 86400_000)
    return request<SensorReading[]>(
      `/sensors/${sensorId}/hourly${query({ from: from.toISOString(), to: to.toISOString() })}`,
    )
  },
  sensorStats(sensorId: number, hours = 24) {
    const to = new Date()
    const from = new Date(to.getTime() - hours * 3600_000)
    return request<SensorStats>(
      `/sensors/${sensorId}/stats${query({ from: from.toISOString(), to: to.toISOString() })}`,
    )
  },
  processRecords(plantId: number, days = 2, stageId?: number) {
    const to = new Date()
    const from = new Date(to.getTime() - days * 86400_000)
    return request<ProcessRecord[]>(
      `/plants/${plantId}/process/records${query({
        from: from.toISOString(),
        to: to.toISOString(),
        stageId,
      })}`,
    )
  },
  predictions(plantId: number, type?: string) {
    return request<Prediction[]>(`/plants/${plantId}/predictions${query({ type })}`)
  },
  predict(plantId: number, type: string, body: Record<string, unknown>) {
    return request<Prediction[]>(
      `/plants/${plantId}/predictions/${type}`,
      { method: 'POST', body: JSON.stringify(body) },
    )
  },
  reviewPrediction(id: number, approved: boolean, note: string) {
    return request<Prediction>(`/predictions/${id}/review`, {
      method: 'PATCH',
      body: JSON.stringify({ approved, note }),
    })
  },
  aiHealth() {
    return request<AiHealth>('/ai/health')
  },
  aiModels() {
    return request<Record<string, unknown>>('/ai/models')
  },
  alerts(plantId?: number, open = false) {
    return request<Alert[]>(`/alerts${query({ plantId, open })}`)
  },
  acknowledgeAlert(id: number) {
    return request<Alert>(`/alerts/${id}/acknowledge`, { method: 'PATCH' })
  },
  equipment(plantId: number) {
    return request<Equipment[]>(`/plants/${plantId}/equipment`)
  },
  maintenance(plantId: number) {
    return request<Maintenance[]>(`/plants/${plantId}/maintenance-orders`)
  },
  createMaintenance(equipmentId: number, body: Record<string, unknown>) {
    return request<Maintenance>(`/equipment/${equipmentId}/maintenance-orders`, {
      method: 'POST',
      body: JSON.stringify(body),
    })
  },
  updateMaintenance(id: number, body: Record<string, unknown>) {
    return request<Maintenance>(`/maintenance-orders/${id}/status`, {
      method: 'PATCH',
      body: JSON.stringify(body),
    })
  },
  sludge(plantId: number) {
    return request<SludgeRecord[]>(`/plants/${plantId}/sludge`)
  },
  sludgeSummary(plantId: number) {
    return request<SludgeSummary>(`/plants/${plantId}/sludge/summary`)
  },
  createSludge(plantId: number, body: Record<string, unknown>) {
    return request<SludgeRecord>(`/plants/${plantId}/sludge`, {
      method: 'POST',
      body: JSON.stringify(body),
    })
  },
  rules(plantId: number) {
    return request<ComplianceRule[]>(`/plants/${plantId}/compliance/rules`)
  },
  createRule(body: Record<string, unknown>) {
    return request<ComplianceRule>('/compliance/rules', {
      method: 'POST',
      body: JSON.stringify(body),
    })
  },
  deactivateRule(id: number) {
    return request<ComplianceRule>(`/compliance/rules/${id}/deactivate`, { method: 'PATCH' })
  },
  samples(plantId: number) {
    return request<WaterSample[]>(`/plants/${plantId}/compliance/samples`)
  },
  results(plantId: number, days = 30) {
    const to = new Date()
    const from = new Date(to.getTime() - days * 86400_000)
    return request<WaterResult[]>(
      `/plants/${plantId}/compliance/results${query({
        from: from.toISOString(),
        to: to.toISOString(),
      })}`,
    )
  },
  reports(plantId: number) {
    return request<ComplianceReport[]>(`/plants/${plantId}/compliance/reports`)
  },
  generateReport(plantId: number, days = 30) {
    const to = new Date()
    const from = new Date(to.getTime() - days * 86400_000)
    return request<ComplianceReport>(`/plants/${plantId}/compliance/reports`, {
      method: 'POST',
      body: JSON.stringify({ periodStart: from.toISOString(), periodEnd: to.toISOString() }),
    })
  },
  submitReport(id: number) {
    return request<ComplianceReport>(`/compliance/reports/${id}/submit`, { method: 'PATCH' })
  },
  reviewReport(id: number, decision: 'APPROVED' | 'REJECTED', notes: string) {
    return request<ComplianceReport>(`/compliance/reports/${id}/review`, {
      method: 'PATCH',
      body: JSON.stringify({ decision, notes }),
    })
  },
  incidents(plantId: number) {
    return request<Incident[]>(`/plants/${plantId}/incidents`)
  },
  createIncident(plantId: number, body: Record<string, unknown>) {
    return request<Incident>(`/plants/${plantId}/incidents`, {
      method: 'POST',
      body: JSON.stringify(body),
    })
  },
  updateIncident(id: number, body: Record<string, unknown>) {
    return request<Incident>(`/incidents/${id}`, {
      method: 'PATCH',
      body: JSON.stringify(body),
    })
  },
  audit(page = 0, size = 50, actor?: string) {
    return request<Page<AuditEntry>>(`/audit${query({ page, size, actor })}`)
  },
}

export function websocketUrl(): string | null {
  const token = session.token()
  if (!token) return null
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}/ws/telemetry?token=${encodeURIComponent(token)}`
}
