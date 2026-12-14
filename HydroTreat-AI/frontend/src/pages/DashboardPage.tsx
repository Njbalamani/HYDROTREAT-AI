import {
  Activity,
  AlertTriangle,
  ArrowUpRight,
  BrainCircuit,
  CircleDollarSign,
  Droplets,
  Radio,
  ShieldCheck,
  Wrench,
} from 'lucide-react'
import { api } from '../api'
import { asNumber, compact, dateTime, number, pct, relative, titleCase } from '../format'
import { useAsync } from '../hooks'
import { usePlant } from '../state'
import {
  Badge,
  Empty,
  ErrorPanel,
  LineChart,
  Loading,
  PageHeader,
  Panel,
  ProgressBar,
  Stat,
  StatusBadge,
} from '../components/ui'
import type { ChartPoint } from '../components/ui'

export default function DashboardPage() {
  const { plant } = usePlant()
  const dashboard = useAsync(() => (plant ? api.dashboard(plant.id) : Promise.resolve(null)), [plant?.id])
  const ai = useAsync(() => api.aiHealth().catch(() => null), [])

  if (!plant) return <Empty label="No plant selected" />
  if (dashboard.loading && !dashboard.data) return <Loading label="Reading plant state" />
  if (dashboard.error) return <ErrorPanel message={dashboard.error} retry={dashboard.reload} />
  const data = dashboard.data
  if (!data) return <Empty label="No dashboard data" />

  const kpis = data.kpis
  const compliance = data.compliance
  const devices = data.devices
  const energy = data.energy
  const totalResults = asNumber(compliance.resultsLast30d) ?? 0
  const within = asNumber(compliance.withinLimit) ?? 0
  const exceeded = asNumber(compliance.exceeded) ?? 0
  const unknown = asNumber(compliance.unknown) ?? 0
  const compliancePct = totalResults ? (within / totalResults) * 100 : 0
  const online = asNumber(devices.online) ?? 0
  const deviceTotal = asNumber(devices.total) ?? 0
  const efficiency = data.stagePerformance.filter((stage) => stage.codRemovalPct !== null)

  const stageSeries: ChartPoint[] = efficiency.map((stage, index) => ({
    t: index,
    v: stage.codRemovalPct ?? 0,
  }))

  return (
    <>
      <PageHeader
        eyebrow="Plant overview"
        title={data.plantName}
        description={`Operational snapshot generated ${dateTime(data.generatedAt)}. Synthetic demonstration data, review-first AI, no automatic control.`}
        action={
          <div className="header-chip">
            <Activity size={16} />
            <span>{efficiency.length} process stages live</span>
          </div>
        }
      />

      <div className="stat-grid">
        <Stat
          label="Effluent COD"
          value={`${number(asNumber(kpis.latestCodOut), 1)} mg/L`}
          hint={`Influent ${number(asNumber(kpis.latestCodIn), 1)} mg/L · ${relative(
            String(kpis.latestRecordedAt ?? ''),
          )}`}
          icon={<Droplets size={18} />}
          tone={(asNumber(kpis.latestCodOut) ?? 0) > 80 ? 'danger' : 'good'}
        />
        <Stat
          label="COD removal"
          value={pct(asNumber(kpis.codRemovalPct), 1)}
          hint={`BOD ${pct(asNumber(kpis.bodRemovalPct), 1)} · TSS ${pct(
            asNumber(kpis.tssRemovalPct),
            1,
          )}`}
          icon={<ArrowUpRight size={18} />}
          tone="good"
        />
        <Stat
          label="Energy / 24 h"
          value={`${compact(asNumber(energy.energyKwh24h))} kWh`}
          hint={`${number(asNumber(energy.energyPerM3), 3)} kWh per m³ treated`}
          icon={<CircleDollarSign size={18} />}
        />
        <Stat
          label="Open alerts"
          value={String(asNumber(kpis.openAlerts) ?? 0)}
          hint={`${asNumber(kpis.openWorkOrders) ?? 0} maintenance actions open`}
          icon={<AlertTriangle size={18} />}
          tone={(asNumber(kpis.openAlerts) ?? 0) > 0 ? 'warn' : 'good'}
        />
      </div>

      <div className="dashboard-grid">
        <Panel
          title="Stage performance"
          eyebrow="COD removal · supplied records"
          accent
          action={<Badge tone="good">{efficiency.length} stages</Badge>}
        >
          {efficiency.length === 0 ? (
            <Empty label="No process records for this period" />
          ) : (
            <div className="stage-bars">
              {efficiency.map((stage) => (
                <div className="stage-bar" key={stage.stageId}>
                  <div className="stage-bar-label">
                    <span>
                      <b>{stage.stageCode}</b> {stage.stageName}
                    </span>
                    <small>{pct(stage.codRemovalPct, 1)} COD</small>
                  </div>
                  <ProgressBar
                    value={stage.codRemovalPct}
                    tone={(stage.codRemovalPct ?? 0) < 40 ? 'amber' : 'aqua'}
                  />
                  <div className="stage-bar-foot">
                    <span>BOD {pct(stage.bodRemovalPct, 0)}</span>
                    <span>TSS {pct(stage.tssRemovalPct, 0)}</span>
                    <span>{stage.records} records</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </Panel>

        <Panel title="Compliance signal" eyebrow="Laboratory results · 30 days">
          <div className="compliance-wrap">
            <div
              className="compliance-ring"
              style={{
                background: `conic-gradient(#46f0c4 0 ${compliancePct}%, #ffb84b ${compliancePct}% ${
                  compliancePct + (totalResults ? (unknown / totalResults) * 100 : 0)
                }%, #ff6b6b ${
                  compliancePct + (totalResults ? (unknown / totalResults) * 100 : 0)
                }% 100%)`,
              }}
            >
              <div>
                <strong>{number(compliancePct, 0)}%</strong>
                <span>within limit</span>
              </div>
            </div>
            <div className="compliance-legend">
              <div>
                <i className="dot-good" />
                <span>Within</span>
                <b>{number(within)}</b>
              </div>
              <div>
                <i className="dot-warn" />
                <span>Unknown</span>
                <b>{number(unknown)}</b>
              </div>
              <div>
                <i className="dot-bad" />
                <span>Exceeded</span>
                <b>{number(exceeded)}</b>
              </div>
              <div className="legend-total">
                <span>Total results</span>
                <b>{number(totalResults)}</b>
              </div>
            </div>
          </div>
          <p className="fine-print">
            {String(compliance.note ?? 'Thresholds are demonstration values and are not a legal determination.')}
          </p>
        </Panel>

        <Panel title="Process trend" eyebrow="Latest COD removal by stage">
          <LineChart data={stageSeries} height={190} unit="% COD removal" showAxis />
        </Panel>

        <Panel title="Field network" eyebrow="Devices & sensor quality">
          <div className="device-summary">
            <div className="device-ring" style={{ ['--value' as string]: deviceTotal ? online / deviceTotal : 0 }}>
              <div>
                <strong>
                  {online}/{deviceTotal}
                </strong>
                <span>online</span>
              </div>
            </div>
            <div className="device-lines">
              <div>
                <Radio size={15} />
                <span>Active sensors</span>
                <b>{data.stagePerformance.reduce((sum, stage) => sum + (stage.records > 0 ? 1 : 0), 0)}</b>
              </div>
              <div>
                <Wrench size={15} />
                <span>Open work orders</span>
                <b>{number(asNumber(kpis.openWorkOrders))}</b>
              </div>
              <div>
                <ShieldCheck size={15} />
                <span>Active rules</span>
                <b>{number(asNumber(compliance.activeRules))}</b>
              </div>
            </div>
          </div>
        </Panel>

        <Panel
          title="Recent alerts"
          eyebrow="Live operational exceptions"
          action={<Badge tone="warn">{data.alerts.length} shown</Badge>}
        >
          {data.alerts.length === 0 ? (
            <Empty label="No alerts in the current queue" />
          ) : (
            <div className="alert-list">
              {data.alerts.slice(0, 6).map((alert) => (
                <div className="alert-row" key={alert.id}>
                  <StatusBadge value={alert.severity} />
                  <div>
                    <strong>{titleCase(alert.alertType)}</strong>
                    <span>{alert.message}</span>
                  </div>
                  <small>{relative(alert.createdAt)}</small>
                </div>
              ))}
            </div>
          )}
        </Panel>

        <Panel title="AI service" eyebrow="Review-first forecasts">
          <div className={`ai-status ${ai.data ? 'online' : ''}`}>
            <div className="ai-orb">
              <BrainCircuit size={24} />
            </div>
            <div>
              <strong>{ai.data ? 'Forecast service online' : ai.loading ? 'Checking service…' : 'Forecast offline'}</strong>
              <span>
                {ai.data
                  ? `${ai.data.modelsLoaded.length} models loaded · synthetic training data`
                  : 'Backend proxy is unavailable. Start the AI service to enable forecasts.'}
              </span>
            </div>
          </div>
          <div className="prediction-mini">
            {data.recentPredictions.length === 0 ? (
              <Empty label="No stored AI predictions" />
            ) : (
              data.recentPredictions.slice(0, 4).map((prediction) => (
                <div className="prediction-mini-row" key={prediction.id}>
                  <span>{titleCase(prediction.predictionType)}</span>
                  <b>
                    {number(prediction.predictedValue, 2)} {prediction.unit}
                  </b>
                  <Badge tone={(prediction.confidence ?? 0) > 0.7 ? 'good' : 'warn'}>
                    {pct((prediction.confidence ?? 0) * 100, 0)} conf.
                  </Badge>
                  <small>{relative(prediction.createdAt)}</small>
                </div>
              ))
            )}
          </div>
        </Panel>
      </div>

      <p className="page-disclaimer">{data.disclaimer}</p>
    </>
  )
}
