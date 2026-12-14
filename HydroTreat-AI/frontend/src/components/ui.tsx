import { AnimatePresence, motion } from 'framer-motion'
import { AlertTriangle, Inbox, Loader2, X } from 'lucide-react'
import {
  useId,
  type CSSProperties,
  type ReactNode,
} from 'react'
import { severityTone, titleCase } from '../format'

export function Panel({
  children,
  className = '',
  title,
  eyebrow,
  action,
  accent,
}: {
  children: ReactNode
  className?: string
  title?: ReactNode
  eyebrow?: ReactNode
  action?: ReactNode
  accent?: boolean
}) {
  return (
    <section className={`panel ${accent ? 'panel-accent' : ''} ${className}`}>
      {(title || action) && (
        <header className="panel-head">
          <div>
            {eyebrow && <div className="eyebrow">{eyebrow}</div>}
            {title && <h2>{title}</h2>}
          </div>
          {action}
        </header>
      )}
      {children}
    </section>
  )
}

export function PageHeader({
  eyebrow,
  title,
  description,
  action,
}: {
  eyebrow?: string
  title: string
  description?: string
  action?: ReactNode
}) {
  return (
    <header className="page-header">
      <div>
        {eyebrow && <div className="eyebrow">{eyebrow}</div>}
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {action && <div className="page-action">{action}</div>}
    </header>
  )
}

export function Stat({
  label,
  value,
  hint,
  icon,
  tone = 'default',
}: {
  label: string
  value: ReactNode
  hint?: ReactNode
  icon?: ReactNode
  tone?: 'default' | 'good' | 'warn' | 'danger'
}) {
  return (
    <div className={`stat stat-${tone}`}>
      <div className="stat-top">
        <span>{label}</span>
        {icon && <span className="stat-icon">{icon}</span>}
      </div>
      <strong>{value}</strong>
      {hint && <div className="stat-hint">{hint}</div>}
    </div>
  )
}

export function Badge({
  children,
  tone,
  pulse,
}: {
  children: ReactNode
  tone?: string
  pulse?: boolean
}) {
  return (
    <span className={`badge tone-${tone ?? severityTone(String(children))} ${pulse ? 'pulse' : ''}`}>
      {children}
    </span>
  )
}

export function StatusBadge({ value }: { value: string | null | undefined }) {
  return <Badge tone={severityTone(value)}>{titleCase(value)}</Badge>
}

export function Loading({ label = 'Loading telemetry' }: { label?: string }) {
  return (
    <div className="state-box">
      <Loader2 className="spin" size={22} />
      <span>{label}</span>
    </div>
  )
}

export function ErrorPanel({ message, retry }: { message: string; retry?: () => void }) {
  return (
    <div className="state-box state-error">
      <AlertTriangle size={22} />
      <div>
        <strong>Signal unavailable</strong>
        <p>{message}</p>
      </div>
      {retry && (
        <button className="btn btn-ghost" onClick={retry} type="button">
          Retry
        </button>
      )}
    </div>
  )
}

export function Empty({ label = 'No records yet' }: { label?: string }) {
  return (
    <div className="state-box state-empty">
      <Inbox size={22} />
      <span>{label}</span>
    </div>
  )
}

export function ProgressBar({
  value,
  max = 100,
  tone = 'aqua',
}: {
  value: number | null | undefined
  max?: number
  tone?: 'aqua' | 'amber' | 'red'
}) {
  const clamped = Math.max(0, Math.min(max, value ?? 0))
  const width = `${(clamped / max) * 100}%`
  return (
    <div className="progress">
      <div className={`progress-fill fill-${tone}`} style={{ width }} />
    </div>
  )
}

export function Gauge({
  value,
  label,
  sublabel,
  tone = 'aqua',
  size = 112,
}: {
  value: number | null | undefined
  label?: string
  sublabel?: string
  tone?: 'aqua' | 'amber' | 'red'
  size?: number
}) {
  const numeric = Math.max(0, Math.min(100, value ?? 0))
  const radius = 42
  const circumference = 2 * Math.PI * radius
  const dash = (numeric / 100) * circumference
  const colours = { aqua: '#46f0c4', amber: '#f5b84b', red: '#ff6b6b' }
  return (
    <div className="gauge" style={{ width: size }}>
      <svg viewBox="0 0 110 110" width={size} height={size}>
        <circle cx="55" cy="55" r={radius} className="gauge-track" />
        <circle
          cx="55"
          cy="55"
          r={radius}
          className="gauge-value"
          stroke={colours[tone]}
          strokeDasharray={`${dash} ${circumference}`}
          transform="rotate(-90 55 55)"
        />
      </svg>
      <div className="gauge-label">
        <strong>{Math.round(numeric)}</strong>
        {label && <span>{label}</span>}
        {sublabel && <small>{sublabel}</small>}
      </div>
    </div>
  )
}

export interface ChartPoint {
  t: string | number
  v: number
}

export function LineChart({
  data,
  height = 220,
  unit,
  colour = '#46f0c4',
  showAxis = true,
}: {
  data: ChartPoint[]
  height?: number
  unit?: string
  colour?: string
  showAxis?: boolean
}) {
  const gradientId = useId().replaceAll(':', '')
  const width = 760
  const pad = { left: 44, right: 16, top: 18, bottom: 26 }
  const usableW = width - pad.left - pad.right
  const usableH = height - pad.top - pad.bottom
  const values = data.map((point) => point.v).filter(Number.isFinite)
  if (values.length < 2) {
    return <Empty label="Not enough readings for a chart" />
  }
  const min = Math.min(...values)
  const max = Math.max(...values)
  const span = max - min || Math.abs(max) * 0.2 || 1
  const low = min - span * 0.12
  const high = max + span * 0.12
  const points = data.map((point, index) => {
    const x = pad.left + (index / Math.max(1, data.length - 1)) * usableW
    const y = pad.top + (1 - (point.v - low) / (high - low)) * usableH
    return { x, y, ...point }
  })
  const line = points.map((point, index) => `${index === 0 ? 'M' : 'L'}${point.x},${point.y}`).join(' ')
  const area = `${line} L${points[points.length - 1].x},${pad.top + usableH} L${pad.left},${pad.top + usableH} Z`
  const labels = [high, (high + low) / 2, low]
  return (
    <svg className="line-chart" viewBox={`0 0 ${width} ${height}`} role="img">
      <defs>
        <linearGradient id={gradientId} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor={colour} stopOpacity="0.32" />
          <stop offset="100%" stopColor={colour} stopOpacity="0" />
        </linearGradient>
      </defs>
      {showAxis &&
        labels.map((label) => {
          const y = pad.top + (1 - (label - low) / (high - low)) * usableH
          return (
            <g key={label}>
              <line x1={pad.left} x2={width - pad.right} y1={y} y2={y} className="chart-grid" />
              <text x={pad.left - 8} y={y + 4} textAnchor="end" className="chart-label">
                {label.toFixed(span < 4 ? 1 : 0)}
              </text>
            </g>
          )
        })}
      <path d={area} fill={`url(#${gradientId})`} />
      <path d={line} fill="none" stroke={colour} strokeWidth="2.3" strokeLinejoin="round" />
      {points.length < 90 &&
        points.map((point, index) => (
          <circle key={index} cx={point.x} cy={point.y} r="2.2" fill={colour} opacity="0.8" />
        ))}
      {unit && (
        <text x={width - pad.right} y={height - 6} textAnchor="end" className="chart-label">
          {unit}
        </text>
      )}
    </svg>
  )
}

export function MiniSparkline({
  values,
  colour = '#46f0c4',
}: {
  values: number[]
  colour?: string
}) {
  const width = 160
  const height = 42
  if (values.length < 2) return <div className="spark-empty" />
  const min = Math.min(...values)
  const max = Math.max(...values)
  const span = max - min || 1
  const points = values
    .map((value, index) => {
      const x = (index / (values.length - 1)) * width
      const y = height - ((value - min) / span) * (height - 6) - 3
      return `${x},${y}`
    })
    .join(' ')
  return (
    <svg viewBox={`0 0 ${width} ${height}`} className="sparkline" aria-hidden="true">
      <polyline points={points} fill="none" stroke={colour} strokeWidth="2" />
    </svg>
  )
}

export function Modal({
  open,
  title,
  children,
  onClose,
}: {
  open: boolean
  title: string
  children: ReactNode
  onClose: () => void
}) {
  return (
    <AnimatePresence>
      {open && (
        <motion.div
          className="modal-backdrop"
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) onClose()
          }}
        >
          <motion.div
            className="modal"
            initial={{ opacity: 0, y: 18, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 10, scale: 0.99 }}
            transition={{ type: 'spring', stiffness: 320, damping: 28 }}
          >
            <header>
              <h3>{title}</h3>
              <button className="icon-btn" onClick={onClose} aria-label="Close" type="button">
                <X size={18} />
              </button>
            </header>
            <div className="modal-body">{children}</div>
          </motion.div>
        </motion.div>
      )}
    </AnimatePresence>
  )
}

export function Field({
  label,
  children,
  hint,
}: {
  label: string
  children: ReactNode
  hint?: string
}) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
      {hint && <small>{hint}</small>}
    </label>
  )
}

export function Divider({ style }: { style?: CSSProperties }) {
  return <div className="divider" style={style} />
}
