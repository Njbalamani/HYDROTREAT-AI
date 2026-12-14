export function number(value: number | null | undefined, digits = 1): string {
  if (value === null || value === undefined || Number.isNaN(value)) return '—'
  return new Intl.NumberFormat(undefined, {
    maximumFractionDigits: digits,
    minimumFractionDigits: 0,
  }).format(value)
}

export function pct(value: number | null | undefined, digits = 0): string {
  if (value === null || value === undefined || Number.isNaN(value)) return '—'
  return `${number(value, digits)}%`
}

export function compact(value: number | null | undefined, digits = 1): string {
  if (value === null || value === undefined || Number.isNaN(value)) return '—'
  return new Intl.NumberFormat(undefined, {
    notation: 'compact',
    maximumFractionDigits: digits,
  }).format(value)
}

export function dateTime(value: string | null | undefined): string {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleString(undefined, {
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  })
}

export function shortTime(value: string | null | undefined): string {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' })
}

export function relative(value: string | null | undefined): string {
  if (!value) return '—'
  const date = new Date(value).getTime()
  if (Number.isNaN(date)) return '—'
  const seconds = Math.round((Date.now() - date) / 1000)
  if (Math.abs(seconds) < 60) return `${Math.max(1, Math.abs(seconds))}s ago`
  const minutes = Math.round(seconds / 60)
  if (Math.abs(minutes) < 60) return `${Math.abs(minutes)}m ago`
  const hours = Math.round(minutes / 60)
  if (Math.abs(hours) < 48) return `${Math.abs(hours)}h ago`
  return `${Math.abs(Math.round(hours / 24))}d ago`
}

export function titleCase(value: string | null | undefined): string {
  if (!value) return '—'
  return value
    .toLowerCase()
    .replaceAll('_', ' ')
    .replace(/\b\w/g, (letter) => letter.toUpperCase())
}

export function severityTone(value: string | null | undefined): string {
  switch ((value ?? '').toUpperCase()) {
    case 'CRITICAL':
    case 'HIGH':
    case 'EXCEEDED':
    case 'FAILED':
    case 'OFFLINE':
      return 'danger'
    case 'MEDIUM':
    case 'WARNING':
    case 'SUSPECT':
    case 'MAINTENANCE':
    case 'DEGRADED':
    case 'CALIBRATION_DUE':
      return 'warn'
    case 'LOW':
    case 'GOOD':
    case 'WITHIN_LIMIT':
    case 'ONLINE':
    case 'RUNNING':
    case 'OPERATIONAL':
    case 'ACTIVE':
    case 'APPROVED':
      return 'good'
    default:
      return 'neutral'
  }
}

export function asNumber(value: unknown): number | null {
  return typeof value === 'number' && Number.isFinite(value) ? value : null
}
