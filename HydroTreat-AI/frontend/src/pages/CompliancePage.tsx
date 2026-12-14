import {
  AlertTriangle,
  Check,
  ClipboardCheck,
  FileCheck2,
  FilePlus2,
  FlaskConical,
  Plus,
  ShieldCheck,
  X,
} from 'lucide-react'
import { useMemo, useState, type FormEvent } from 'react'
import { api } from '../api'
import { dateTime, number, relative, titleCase } from '../format'
import { useAsync } from '../hooks'
import { useAuth, usePlant } from '../state'
import type { ComplianceReport, ComplianceRule } from '../types'
import {
  Badge,
  Empty,
  ErrorPanel,
  Field,
  Loading,
  Modal,
  PageHeader,
  Panel,
  Stat,
  StatusBadge,
} from '../components/ui'

type Tab = 'rules' | 'laboratory' | 'reports'

function summaryValue(report: ComplianceReport, key: string): unknown {
  return report.summary && typeof report.summary === 'object' ? report.summary[key] : undefined
}

function findingsOf(report: ComplianceReport): Record<string, unknown>[] {
  return Array.isArray(report.findings)
    ? report.findings.filter(
        (item): item is Record<string, unknown> => Boolean(item) && typeof item === 'object',
      )
    : []
}

export default function CompliancePage() {
  const { plant } = usePlant()
  const { user } = useAuth()
  const rules = useAsync(() => (plant ? api.rules(plant.id) : Promise.resolve([])), [plant?.id])
  const results = useAsync(() => (plant ? api.results(plant.id, 30) : Promise.resolve([])), [plant?.id])
  const samples = useAsync(() => (plant ? api.samples(plant.id) : Promise.resolve([])), [plant?.id])
  const reports = useAsync(() => (plant ? api.reports(plant.id) : Promise.resolve([])), [plant?.id])
  const [tab, setTab] = useState<Tab>('rules')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [viewReport, setViewReport] = useState<ComplianceReport | null>(null)
  const [reviewReport, setReviewReport] = useState<ComplianceReport | null>(null)
  const [reviewNotes, setReviewNotes] = useState('')
  const [createRuleOpen, setCreateRuleOpen] = useState(false)

  const canWrite = user?.role === 'ADMIN' || user?.role === 'ENGINEER' || user?.role === 'OPERATOR'
  const canRule = user?.role === 'ADMIN' || user?.role === 'ENGINEER'
  const canReview = user?.role === 'ADMIN' || user?.role === 'ENGINEER'
  const exceeded = (results.data ?? []).filter((result) => result.limitStatus === 'EXCEEDED')
  const within = (results.data ?? []).filter((result) => result.limitStatus === 'WITHIN_LIMIT')
  const unknown = (results.data ?? []).filter((result) => result.limitStatus === 'UNKNOWN')
  const pending = (reports.data ?? []).filter((report) => report.status === 'PENDING_REVIEW')

  async function generate() {
    if (!plant) return
    setBusy(true)
    setError(null)
    try {
      await api.generateReport(plant.id, 30)
      reports.reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not generate report')
    } finally {
      setBusy(false)
    }
  }

  async function submit(report: ComplianceReport) {
    setBusy(true)
    setError(null)
    try {
      await api.submitReport(report.id)
      reports.reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not submit report')
    } finally {
      setBusy(false)
    }
  }

  async function review(decision: 'APPROVED' | 'REJECTED') {
    if (!reviewReport) return
    setBusy(true)
    setError(null)
    try {
      await api.reviewReport(reviewReport.id, decision, reviewNotes)
      setReviewReport(null)
      setReviewNotes('')
      reports.reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not review report')
    } finally {
      setBusy(false)
    }
  }

  async function deactivate(rule: ComplianceRule) {
    setBusy(true)
    setError(null)
    try {
      await api.deactivateRule(rule.id)
      rules.reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not deactivate rule')
    } finally {
      setBusy(false)
    }
  }

  const activeRules = useMemo(() => (rules.data ?? []).filter((rule) => rule.active), [rules.data])

  if (!plant) return <Empty label="No plant selected" />
  if (rules.loading && !rules.data) return <Loading label="Loading compliance register" />
  if (rules.error) return <ErrorPanel message={rules.error} retry={rules.reload} />

  return (
    <>
      <PageHeader
        eyebrow="Environmental assurance"
        title="Compliance workspace"
        description="Laboratory results are evaluated against operator-configured demonstration thresholds. HYDROTREAT AI does not determine legal compliance."
        action={
          canWrite ? (
            <button className="btn btn-primary" type="button" onClick={() => void generate()} disabled={busy}>
              <FilePlus2 size={16} /> Generate 30-day report
            </button>
          ) : undefined
        }
      />

      <div className="stat-grid compact-grid">
        <Stat label="Within limit" value={`${within.length}`} hint={`${results.data?.length ?? 0} laboratory results`} icon={<ShieldCheck size={18} />} tone="good" />
        <Stat label="Exceeded" value={`${exceeded.length}`} hint="Against configured demo limits" icon={<AlertTriangle size={18} />} tone={exceeded.length ? 'danger' : 'good'} />
        <Stat label="Unmapped results" value={`${unknown.length}`} hint="No matching active rule" icon={<FlaskConical size={18} />} tone={unknown.length ? 'warn' : 'good'} />
        <Stat label="Pending review" value={`${pending.length}`} hint={`${reports.data?.length ?? 0} reports total`} icon={<ClipboardCheck size={18} />} tone={pending.length ? 'warn' : 'good'} />
      </div>

      {error && (
        <div className="inline-notice notice-error">
          <AlertTriangle size={17} />
          <span>{error}</span>
          <button className="btn btn-ghost btn-xs" type="button" onClick={() => setError(null)}>Dismiss</button>
        </div>
      )}

      <div className="tab-bar">
        <button type="button" className={tab === 'rules' ? 'active' : ''} onClick={() => setTab('rules')}>
          Rules <Badge tone="neutral">{activeRules.length}</Badge>
        </button>
        <button type="button" className={tab === 'laboratory' ? 'active' : ''} onClick={() => setTab('laboratory')}>
          Laboratory <Badge tone="neutral">{results.data?.length ?? 0}</Badge>
        </button>
        <button type="button" className={tab === 'reports' ? 'active' : ''} onClick={() => setTab('reports')}>
          Reports <Badge tone={pending.length ? 'warn' : 'neutral'}>{reports.data?.length ?? 0}</Badge>
        </button>
      </div>

      {tab === 'rules' && (
        <Panel
          title="Threshold register"
          eyebrow={`${plant.jurisdiction ?? 'No jurisdiction'} · demonstration values`}
          action={
            canRule ? (
              <button className="btn btn-ghost btn-sm" type="button" onClick={() => setCreateRuleOpen(true)}>
                <Plus size={15} /> Add rule
              </button>
            ) : undefined
          }
        >
          <div className="inline-notice notice-neutral">
            <ShieldCheck size={16} />
            <span>
              These are illustrative demo thresholds. Replace with verified permit conditions, legal source,
              and effective dates before real operation.
            </span>
          </div>
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Parameter</th>
                  <th>Limits</th>
                  <th>Jurisdiction</th>
                  <th>Legal source</th>
                  <th>Effective</th>
                  <th>Version</th>
                  <th>Status</th>
                  <th />
                </tr>
              </thead>
              <tbody>
                {(rules.data ?? []).map((rule) => (
                  <tr key={rule.id} className={rule.active ? '' : 'row-muted'}>
                    <td><b>{rule.parameter}</b><small>{rule.unit}</small></td>
                    <td>
                      {rule.minValue !== null && <span>min {number(rule.minValue, 2)}</span>}
                      {rule.minValue !== null && rule.maxValue !== null && ' · '}
                      {rule.maxValue !== null && <span>max {number(rule.maxValue, 2)}</span>}
                    </td>
                    <td>{rule.jurisdiction ?? '—'}</td>
                    <td className="cell-wrap">{rule.legalSource ?? '—'}</td>
                    <td>{rule.effectiveFrom ?? '—'}{rule.effectiveTo ? ` → ${rule.effectiveTo}` : ''}</td>
                    <td>{rule.ruleVersion ?? '—'}</td>
                    <td><Badge tone={rule.active ? 'good' : 'neutral'}>{rule.active ? 'ACTIVE' : 'INACTIVE'}</Badge></td>
                    <td>
                      {canRule && rule.active && (
                        <button className="btn btn-ghost btn-xs" type="button" onClick={() => void deactivate(rule)} disabled={busy}>
                          Deactivate
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {(rules.data ?? []).length === 0 && <Empty label="No compliance rules configured" />}
        </Panel>
      )}

      {tab === 'laboratory' && (
        <div className="lab-layout">
          <Panel title="Laboratory results" eyebrow="Last 30 days · newest first">
            {results.loading && !results.data ? (
              <Loading label="Loading laboratory results" />
            ) : (results.data ?? []).length === 0 ? (
              <Empty label="No laboratory results in this window" />
            ) : (
              <div className="table-scroll">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Sample</th>
                      <th>Parameter</th>
                      <th>Result</th>
                      <th>Limit status</th>
                      <th>Result status</th>
                      <th>Lab</th>
                      <th>Analyzed</th>
                    </tr>
                  </thead>
                  <tbody>
                    {[...(results.data ?? [])].reverse().map((result) => (
                      <tr key={result.id}>
                        <td><b>{result.sampleCode}</b></td>
                        <td>{result.parameter}</td>
                        <td className="mono">{number(result.value, 3)} {result.unit}</td>
                        <td><StatusBadge value={result.limitStatus} /></td>
                        <td>{titleCase(result.resultStatus)}</td>
                        <td>{result.laboratory ?? '—'}</td>
                        <td>{dateTime(result.analyzedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Panel>

          <Panel title="Recent samples" eyebrow="Chain of custody">
            {(samples.data ?? []).slice(0, 8).map((sample) => (
              <div className="sample-row" key={sample.id}>
                <FlaskConical size={15} />
                <div>
                  <b>{sample.sampleCode}</b>
                  <span>{sample.samplingPoint} · {titleCase(sample.sampleType)}</span>
                </div>
                <small>{relative(sample.sampledAt)}</small>
              </div>
            ))}
            {(samples.data ?? []).length === 0 && <Empty label="No samples recorded" />}
          </Panel>
        </div>
      )}

      {tab === 'reports' && (
        <Panel
          title="Compliance reports"
          eyebrow="Generation → review → decision"
          action={<Badge tone={pending.length ? 'warn' : 'good'}>{pending.length} pending review</Badge>}
        >
          {reports.loading && !reports.data ? (
            <Loading label="Loading compliance reports" />
          ) : (reports.data ?? []).length === 0 ? (
            <Empty label="No compliance reports generated" />
          ) : (
            <div className="report-list">
              {(reports.data ?? []).map((report) => {
                const ownReport = report.generatedBy === user?.username
                const canReviewThis = canReview && report.status === 'PENDING_REVIEW' && !ownReport
                return (
                  <div className="report-card" key={report.id}>
                    <div className="report-head">
                      <div className="report-icon"><FileCheck2 size={18} /></div>
                      <div>
                        <b>{report.reportCode}</b>
                        <span>{report.periodStart.slice(0, 10)} → {report.periodEnd.slice(0, 10)}</span>
                      </div>
                      <StatusBadge value={report.status} />
                    </div>
                    <div className="report-summary">
                      <div><span>Lab results</span><b>{String(summaryValue(report, 'totalLabResults') ?? '—')}</b></div>
                      <div><span>Within limit</span><b>{String(summaryValue(report, 'resultsWithinLimit') ?? '—')}</b></div>
                      <div><span>Exceedances</span><b className={Number(summaryValue(report, 'resultsExceedingLimit') ?? 0) > 0 ? 'text-danger' : ''}>{String(summaryValue(report, 'resultsExceedingLimit') ?? '—')}</b></div>
                      <div><span>Rules evaluated</span><b>{String(summaryValue(report, 'rulesEvaluated') ?? '—')}</b></div>
                    </div>
                    <div className="report-meta">
                      <span>Generated by {report.generatedBy} · {dateTime(report.generatedAt)}</span>
                      {report.reviewedBy && <span>Reviewed by {report.reviewedBy} · {dateTime(report.reviewedAt)}</span>}
                    </div>
                    <div className="report-actions">
                      <button className="btn btn-ghost btn-sm" type="button" onClick={() => setViewReport(report)}>
                        View
                      </button>
                      {canWrite && report.status === 'DRAFT' && (
                        <button className="btn btn-ghost btn-sm" type="button" onClick={() => void submit(report)} disabled={busy}>
                          Submit for review
                        </button>
                      )}
                      {report.status === 'PENDING_REVIEW' && (
                        <button
                          className="btn btn-primary btn-sm"
                          type="button"
                          onClick={() => setReviewReport(report)}
                          disabled={!canReviewThis}
                          title={ownReport ? 'Separation of duties: generators cannot review their own report' : undefined}
                        >
                          Review decision
                        </button>
                      )}
                    </div>
                    {ownReport && report.status === 'PENDING_REVIEW' && (
                      <p className="fine-print">Separation of duties: this report must be reviewed by another engineer or administrator.</p>
                    )}
                  </div>
                )
              })}
            </div>
          )}
        </Panel>
      )}

      <ReportModal report={viewReport} onClose={() => setViewReport(null)} />

      <Modal open={Boolean(reviewReport)} title={`Review ${reviewReport?.reportCode ?? 'report'}`} onClose={() => setReviewReport(null)}>
        {reviewReport && (
          <>
            <div className="review-summary">
              <span>{reviewReport.reportCode}</span>
              <strong>{String(summaryValue(reviewReport, 'resultsExceedingLimit') ?? 0)} configured exceedances</strong>
              <small>{reviewReport.periodStart.slice(0, 10)} → {reviewReport.periodEnd.slice(0, 10)}</small>
            </div>
            <Field label="Decision notes" hint="Record the basis for approval or rejection.">
              <textarea value={reviewNotes} onChange={(event) => setReviewNotes(event.target.value)} rows={4} />
            </Field>
            <div className="modal-actions">
              <button className="btn btn-ghost" type="button" onClick={() => void review('REJECTED')} disabled={busy}>
                <X size={16} /> Reject
              </button>
              <button className="btn btn-primary" type="button" onClick={() => void review('APPROVED')} disabled={busy}>
                <Check size={16} /> Approve
              </button>
            </div>
          </>
        )}
      </Modal>

      <CreateRuleModal
        open={createRuleOpen}
        plantId={plant.id}
        jurisdiction={plant.jurisdiction ?? 'DEMO-JURISDICTION (illustrative, non-legal)'}
        onClose={() => setCreateRuleOpen(false)}
        onCreated={() => {
          setCreateRuleOpen(false)
          rules.reload()
        }}
        setError={setError}
      />

      <p className="page-disclaimer">
        Compliance outputs are decision support. Verify permit limits, sampling methods, laboratory accreditation,
        and legal applicability with the responsible authority.
      </p>
    </>
  )
}

function ReportModal({ report, onClose }: { report: ComplianceReport | null; onClose: () => void }) {
  const findings = report ? findingsOf(report) : []
  return (
    <Modal open={Boolean(report)} title={report?.reportCode ?? 'Report'} onClose={onClose}>
      {report && (
        <>
          <div className="report-modal-meta">
            <StatusBadge value={report.status} />
            <span>{report.periodStart.slice(0, 10)} → {report.periodEnd.slice(0, 10)}</span>
            <span>Generated by {report.generatedBy}</span>
          </div>
          <div className="report-findings">
            <table className="data-table small-table">
              <thead>
                <tr>
                  <th>Parameter</th>
                  <th>Configured</th>
                  <th>Observed range</th>
                  <th>Results</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {findings.map((finding, index) => (
                  <tr key={index}>
                    <td>{String(finding.parameter ?? '—')} <small>{String(finding.unit ?? '')}</small></td>
                    <td>
                      {finding.configuredMin !== null && finding.configuredMin !== undefined ? `min ${String(finding.configuredMin)}` : ''}
                      {finding.configuredMin !== null && finding.configuredMax !== null ? ' · ' : ''}
                      {finding.configuredMax !== null && finding.configuredMax !== undefined ? `max ${String(finding.configuredMax)}` : ''}
                    </td>
                    <td>{String(finding.observedMin ?? '—')} – {String(finding.observedMax ?? '—')}</td>
                    <td>{String(finding.resultCount ?? 0)}</td>
                    <td><StatusBadge value={String(finding.status ?? 'UNKNOWN')} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
            {findings.length === 0 && <Empty label="No rule findings in this report" />}
          </div>
          {report.summary && (
            <div className="report-disclaimer">
              <AlertTriangle size={16} />
              <p>{String(report.summary.disclaimer ?? 'No disclaimer stored.')}</p>
            </div>
          )}
          <p className="fine-print">{report.approvalNotes ?? 'No review notes recorded.'}</p>
        </>
      )}
    </Modal>
  )
}

function CreateRuleModal({
  open,
  plantId,
  jurisdiction,
  onClose,
  onCreated,
  setError,
}: {
  open: boolean
  plantId: number
  jurisdiction: string
  onClose: () => void
  onCreated: () => void
  setError: (value: string | null) => void
}) {
  const [parameter, setParameter] = useState('COD')
  const [unit, setUnit] = useState('mg/L')
  const [minValue, setMinValue] = useState('')
  const [maxValue, setMaxValue] = useState('')
  const [legalSource, setLegalSource] = useState('Illustrative demo threshold — not a legal standard')
  const [effectiveFrom, setEffectiveFrom] = useState(new Date().toISOString().slice(0, 10))
  const [notes, setNotes] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await api.createRule({
        plantId,
        parameter,
        unit,
        minValue: minValue ? Number(minValue) : null,
        maxValue: maxValue ? Number(maxValue) : null,
        jurisdiction,
        legalSource,
        effectiveFrom,
        effectiveTo: null,
        ruleVersion: 'v1-demo',
        notes: notes || null,
      })
      onCreated()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create rule')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={open} title="Add demonstration threshold" onClose={onClose}>
      <form onSubmit={submit}>
        <div className="form-grid">
          <Field label="Parameter">
            <input value={parameter} onChange={(event) => setParameter(event.target.value)} required />
          </Field>
          <Field label="Unit">
            <input value={unit} onChange={(event) => setUnit(event.target.value)} required />
          </Field>
        </div>
        <div className="form-grid">
          <Field label="Minimum">
            <input type="number" step="0.001" value={minValue} onChange={(event) => setMinValue(event.target.value)} />
          </Field>
          <Field label="Maximum">
            <input type="number" step="0.001" value={maxValue} onChange={(event) => setMaxValue(event.target.value)} />
          </Field>
        </div>
        <Field label="Jurisdiction">
          <input value={jurisdiction} readOnly />
        </Field>
        <Field label="Legal source" hint="Do not invent standards. Record the actual permit or authority.">
          <textarea value={legalSource} onChange={(event) => setLegalSource(event.target.value)} rows={2} required />
        </Field>
        <Field label="Effective from">
          <input type="date" value={effectiveFrom} onChange={(event) => setEffectiveFrom(event.target.value)} required />
        </Field>
        <Field label="Notes">
          <textarea value={notes} onChange={(event) => setNotes(event.target.value)} rows={2} />
        </Field>
        <div className="modal-actions">
          <button className="btn btn-ghost" type="button" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" type="submit" disabled={busy}>Add rule</button>
        </div>
      </form>
    </Modal>
  )
}
