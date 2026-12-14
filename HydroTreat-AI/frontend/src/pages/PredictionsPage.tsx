import {
  AlertTriangle,
  BrainCircuit,
  Check,
  ChevronRight,
  FlaskConical,
  Gauge,
  Sparkles,
  TrendingUp,
} from 'lucide-react'
import { useMemo, useState, type FormEvent } from 'react'
import { api } from '../api'
import { dateTime, number, pct, relative, titleCase } from '../format'
import { useAsync } from '../hooks'
import { useAuth, usePlant } from '../state'
import type { Prediction } from '../types'
import {
  Badge,
  Empty,
  Field,
  Loading,
  Modal,
  PageHeader,
  Panel,
  ProgressBar,
  StatusBadge,
} from '../components/ui'

const predictionTypes = [
  {
    key: 'water-quality',
    label: 'Water quality',
    description: 'Forecast COD, BOD, TSS, ammonia, and pH at the selected horizon.',
    icon: FlaskConical,
  },
  {
    key: 'performance',
    label: 'Stage performance',
    description: 'Estimate removal percentages and the composite performance index.',
    icon: Gauge,
  },
  {
    key: 'anomaly',
    label: 'Anomaly scan',
    description: 'Score the current feature snapshot against the synthetic baseline.',
    icon: AlertTriangle,
  },
  {
    key: 'discharge-risk',
    label: 'Discharge risk',
    description: 'Estimate the probability that the snapshot trends toward an exceedance.',
    icon: ShieldRiskIcon,
  },
  {
    key: 'trend',
    label: 'COD trend',
    description: 'Project the near-term trend direction and change rate.',
    icon: TrendingUp,
  },
]

const featureFields = [
  { key: 'ph', label: 'pH', unit: 'pH', step: '0.1' },
  { key: 'temperature_c', label: 'Temperature', unit: '°C', step: '0.5' },
  { key: 'turbidity_ntu', label: 'Turbidity', unit: 'NTU', step: '1' },
  { key: 'dissolved_oxygen_mg_l', label: 'Dissolved oxygen', unit: 'mg/L', step: '0.1' },
  { key: 'conductivity_us_cm', label: 'Conductivity', unit: 'µS/cm', step: '10' },
  { key: 'flow_rate_m3h', label: 'Flow rate', unit: 'm³/h', step: '10' },
  { key: 'cod_in_mg_l', label: 'Influent COD', unit: 'mg/L', step: '5' },
  { key: 'bod_in_mg_l', label: 'Influent BOD', unit: 'mg/L', step: '5' },
  { key: 'tss_in_mg_l', label: 'Influent TSS', unit: 'mg/L', step: '5' },
  { key: 'ammonia_n_mg_l', label: 'Ammonia-N', unit: 'mg/L', step: '1' },
  { key: 'energy_kwh', label: 'Energy', unit: 'kWh', step: '5' },
  { key: 'chemical_dose_kg', label: 'Chemical dose', unit: 'kg', step: '1' },
]

const defaults: Record<string, string> = {
  ph: '7.2',
  temperature_c: '20',
  turbidity_ntu: '18',
  dissolved_oxygen_mg_l: '2.4',
  conductivity_us_cm: '1100',
  flow_rate_m3h: '950',
  cod_in_mg_l: '420',
  bod_in_mg_l: '180',
  tss_in_mg_l: '230',
  ammonia_n_mg_l: '28',
  energy_kwh: '280',
  chemical_dose_kg: '12',
}

function ShieldRiskIcon({ size }: { size?: number }) {
  return <AlertTriangle size={size} />
}

function confidenceTone(confidence: number | null | undefined): 'good' | 'warn' | 'danger' {
  if (confidence === null || confidence === undefined) return 'warn'
  if (confidence >= 0.72) return 'good'
  if (confidence >= 0.5) return 'warn'
  return 'danger'
}

export default function PredictionsPage() {
  const { plant } = usePlant()
  const { user } = useAuth()
  const twin = useAsync(() => (plant ? api.twin(plant.id) : Promise.resolve(null)), [plant?.id])
  const history = useAsync(() => (plant ? api.predictions(plant.id) : Promise.resolve([])), [plant?.id])
  const health = useAsync(() => api.aiHealth().catch(() => null), [])
  const [type, setType] = useState('water-quality')
  const [stageId, setStageId] = useState<string>('')
  const [horizon, setHorizon] = useState('60')
  const [features, setFeatures] = useState<Record<string, string>>(defaults)
  const [running, setRunning] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [latest, setLatest] = useState<Prediction[]>([])
  const [reviewTarget, setReviewTarget] = useState<Prediction | null>(null)
  const [reviewNote, setReviewNote] = useState('')
  const [reviewBusy, setReviewBusy] = useState(false)

  const canRun = user?.role === 'ADMIN' || user?.role === 'ENGINEER'
  const selectedType = predictionTypes.find((item) => item.key === type) ?? predictionTypes[0]
  const primary = latest[0] ?? null
  const explanations = useMemo(() => primary?.explanation?.explanations ?? [], [primary])
  const stages = twin.data?.stages ?? []

  async function run(event: FormEvent) {
    event.preventDefault()
    if (!plant || !canRun) return
    setRunning(true)
    setError(null)
    try {
      const overrides: Record<string, number> = {}
      Object.entries(features).forEach(([key, raw]) => {
        if (raw.trim() !== '' && Number.isFinite(Number(raw))) overrides[key] = Number(raw)
      })
      const result = await api.predict(plant.id, type, {
        stageId: stageId ? Number(stageId) : null,
        horizonMinutes: Number(horizon),
        overrides,
      })
      setLatest(result)
      history.reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Prediction request failed')
    } finally {
      setRunning(false)
    }
  }

  async function review(approved: boolean) {
    if (!reviewTarget) return
    setReviewBusy(true)
    try {
      await api.reviewPrediction(reviewTarget.id, approved, reviewNote)
      setReviewTarget(null)
      setReviewNote('')
      history.reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Review failed')
    } finally {
      setReviewBusy(false)
    }
  }

  if (!plant) return <Empty label="No plant selected" />

  return (
    <>
      <PageHeader
        eyebrow="AI decision support"
        title="Process forecast"
        description="Review-first model output from the HYDROTREAT AI service. Forecasts are decision support, not certified compliance or automatic control actions."
        action={
          <div className={`header-chip ${health.data ? 'chip-good' : 'chip-warn'}`}>
            <BrainCircuit size={16} />
            <span>{health.data ? `${health.data.modelsLoaded.length} models loaded` : 'AI proxy unavailable'}</span>
          </div>
        }
      />

      {!canRun && (
        <div className="inline-notice">
          <AlertTriangle size={17} />
          <span>Your role can view forecasts but cannot request or review predictions. Use an engineer or administrator account.</span>
        </div>
      )}

      <div className="prediction-layout">
        <div className="prediction-controls">
          <Panel title="Choose a forecast" eyebrow="Model endpoint">
            <div className="prediction-types">
              {predictionTypes.map((item) => {
                const Icon = item.icon
                return (
                  <button
                    type="button"
                    key={item.key}
                    className={`prediction-type ${type === item.key ? 'active' : ''}`}
                    onClick={() => setType(item.key)}
                  >
                    <Icon size={18} />
                    <div>
                      <b>{item.label}</b>
                      <span>{item.description}</span>
                    </div>
                    <ChevronRight size={15} />
                  </button>
                )
              })}
            </div>
            <div className="ai-footnote">
              <Sparkles size={15} />
              <span>Models were trained on deterministic synthetic plant data. Confidence reflects model evidence, not regulatory certainty.</span>
            </div>
          </Panel>

          <Panel title="Feature snapshot" eyebrow="Overrides on current live values" accent>
            <form onSubmit={run}>
              <div className="form-grid">
                <Field label="Stage">
                  <select value={stageId} onChange={(event) => setStageId(event.target.value)}>
                    <option value="">Whole-plant latest record</option>
                    {stages.map((stage) => (
                      <option key={stage.id} value={stage.id}>
                        {stage.code} · {stage.name}
                      </option>
                    ))}
                  </select>
                </Field>
                <Field label="Horizon">
                  <select value={horizon} onChange={(event) => setHorizon(event.target.value)}>
                    <option value="15">15 minutes</option>
                    <option value="60">1 hour</option>
                    <option value="240">4 hours</option>
                    <option value="720">12 hours</option>
                    <option value="1440">24 hours</option>
                  </select>
                </Field>
              </div>
              <div className="feature-grid">
                {featureFields.map((field) => (
                  <Field key={field.key} label={`${field.label} (${field.unit})`}>
                    <input
                      type="number"
                      step={field.step}
                      value={features[field.key]}
                      onChange={(event) =>
                        setFeatures((current) => ({ ...current, [field.key]: event.target.value }))
                      }
                    />
                  </Field>
                ))}
              </div>
              {error && <div className="form-error">{error}</div>}
              <button className="btn btn-primary btn-wide" type="submit" disabled={running || !canRun}>
                {running ? 'Scoring snapshot…' : `Run ${selectedType.label.toLowerCase()}`}
                {!running && <BrainCircuit size={17} />}
              </button>
            </form>
          </Panel>
        </div>

        <div className="prediction-results">
          <Panel title="Current result" eyebrow={primary ? `${primary.modelName} · ${primary.modelVersion}` : 'Awaiting a request'} accent>
            {!primary ? (
              <div className="empty-forecast">
                <BrainCircuit size={42} />
                <strong>No forecast in this session</strong>
                <span>Run a model to see predicted parameters, confidence, and contributing features.</span>
              </div>
            ) : (
              <>
                <div className="forecast-head">
                  <div>
                    <span>{titleCase(primary.predictionType)}</span>
                    <strong>
                      {number(primary.predictedValue, 2)} <small>{primary.unit}</small>
                    </strong>
                    <p>{primary.targetParameter.replaceAll('_', ' ')} · {primary.horizonMinutes} min horizon</p>
                  </div>
                  <div className="confidence-block">
                    <Badge tone={confidenceTone(primary.confidence)}>
                      {pct((primary.confidence ?? 0) * 100, 0)} confidence
                    </Badge>
                    <ProgressBar value={(primary.confidence ?? 0) * 100} />
                  </div>
                </div>

                <div className="prediction-cards">
                  {latest.map((prediction) => (
                    <div className="prediction-card" key={prediction.id}>
                      <span>{prediction.targetParameter.replaceAll('_', ' ')}</span>
                      <b>{number(prediction.predictedValue, 2)} <small>{prediction.unit}</small></b>
                      <Badge tone={confidenceTone(prediction.confidence)}>{pct((prediction.confidence ?? 0) * 100, 0)}</Badge>
                    </div>
                  ))}
                </div>

                <div className="explanation-list">
                  <div className="eyebrow">Contributing features</div>
                  {explanations.length === 0 && <Empty label="No explanation returned" />}
                  {explanations.slice(0, 6).map((explanation) => (
                    <div className="explanation-row" key={explanation.feature}>
                      <span>{titleCase(explanation.feature)}</span>
                      <div className="explanation-bar">
                        <div
                          className={explanation.contribution >= 0 ? 'positive' : 'negative'}
                          style={{ width: `${Math.min(100, Math.abs(explanation.contribution) * 100)}%` }}
                        />
                      </div>
                      <b>{number(explanation.value, 2)}</b>
                      <Badge tone={explanation.contribution >= 0 ? 'good' : 'danger'}>
                        {explanation.contribution >= 0 ? '+' : ''}
                        {pct(explanation.contribution * 100, 0)}
                      </Badge>
                    </div>
                  ))}
                </div>

                <div className="explanation-summary">
                  <Sparkles size={16} />
                  <p>{String(primary.explanation?.summary ?? 'The model returned no narrative summary.')}</p>
                </div>
                <p className="fine-print">{String(primary.explanation?.disclaimer ?? health.data?.disclaimer ?? '')}</p>
              </>
            )}
          </Panel>

          <Panel
            title="Prediction history"
            eyebrow="Stored requests"
            action={<Badge tone="neutral">{history.data?.length ?? 0} records</Badge>}
          >
            {history.loading && !history.data ? (
              <Loading label="Loading prediction history" />
            ) : (history.data ?? []).length === 0 ? (
              <Empty label="No predictions have been stored" />
            ) : (
              <div className="history-list">
                {(history.data ?? []).map((prediction) => (
                  <div className="history-row" key={prediction.id}>
                    <div>
                      <b>{titleCase(prediction.predictionType)}</b>
                      <span>{prediction.targetParameter.replaceAll('_', ' ')} · {relative(prediction.createdAt)}</span>
                    </div>
                    <strong>{number(prediction.predictedValue, 2)} {prediction.unit}</strong>
                    <Badge tone={confidenceTone(prediction.confidence)}>{pct((prediction.confidence ?? 0) * 100, 0)}</Badge>
                    <StatusBadge value={prediction.reviewed ? 'APPROVED' : 'ACTIVE'} />
                    {canRun && !prediction.reviewed && (
                      <button className="btn btn-ghost btn-xs" type="button" onClick={() => setReviewTarget(prediction)}>
                        Review
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </Panel>
        </div>
      </div>

      <Modal open={Boolean(reviewTarget)} title="Review prediction" onClose={() => setReviewTarget(null)}>
        {reviewTarget && (
          <>
            <div className="review-summary">
              <span>{titleCase(reviewTarget.predictionType)}</span>
              <strong>{number(reviewTarget.predictedValue, 2)} {reviewTarget.unit}</strong>
              <small>{dateTime(reviewTarget.createdAt)} · {reviewTarget.modelName}</small>
            </div>
            <Field label="Review note" hint="The note is stored with the review and audit event.">
              <textarea value={reviewNote} onChange={(event) => setReviewNote(event.target.value)} rows={3} />
            </Field>
            <div className="modal-actions">
              <button className="btn btn-ghost" type="button" onClick={() => void review(false)} disabled={reviewBusy}>
                <AlertTriangle size={16} /> Flag
              </button>
              <button className="btn btn-primary" type="button" onClick={() => void review(true)} disabled={reviewBusy}>
                <Check size={16} /> Accept
              </button>
            </div>
          </>
        )}
      </Modal>

      <p className="page-disclaimer">
        {health.data?.disclaimer ?? 'AI output is synthetic-model decision support. It is not a regulatory determination and does not control equipment.'}
      </p>
    </>
  )
}
