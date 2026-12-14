import { Droplets, PackageOpen, Plus, Recycle, Truck } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { api } from '../api'
import { dateTime, number, pct, titleCase } from '../format'
import { useAsync } from '../hooks'
import { useAuth, usePlant } from '../state'
import {
  Badge,
  Empty,
  ErrorPanel,
  Field,
  Loading,
  Modal,
  PageHeader,
  Panel,
  ProgressBar,
  Stat,
} from '../components/ui'

const recordTypes = ['PRODUCTION', 'PROCESSING', 'STORAGE', 'TRANSPORT', 'DISPOSAL']

const lifecycleTone: Record<string, string> = {
  PRODUCTION: 'good',
  PROCESSING: 'warn',
  STORAGE: 'neutral',
  TRANSPORT: 'warn',
  DISPOSAL: 'danger',
}

export default function SludgePage() {
  const { plant } = usePlant()
  const { user } = useAuth()
  const records = useAsync(() => (plant ? api.sludge(plant.id) : Promise.resolve([])), [plant?.id])
  const summary = useAsync(() => (plant ? api.sludgeSummary(plant.id) : Promise.resolve(null)), [plant?.id])
  const twin = useAsync(() => (plant ? api.twin(plant.id) : Promise.resolve(null)), [plant?.id])
  const [open, setOpen] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [recordType, setRecordType] = useState('PRODUCTION')
  const [quantity, setQuantity] = useState('')
  const [drySolids, setDrySolids] = useState('')
  const [stageId, setStageId] = useState('')
  const [destination, setDestination] = useState('')
  const [contractor, setContractor] = useState('')
  const [transportRef, setTransportRef] = useState('')
  const [notes, setNotes] = useState('')

  const canOperate = user?.role === 'ADMIN' || user?.role === 'ENGINEER' || user?.role === 'OPERATOR'
  const byType = Object.entries(summary.data?.byType ?? {})
  const total = summary.data?.totalQuantityKg ?? 0
  const dryRecords = (records.data ?? []).filter((record) => record.drySolidsPct !== null)
  const avgDry =
    dryRecords.length > 0
      ? dryRecords.reduce((sum, record) => sum + (record.drySolidsPct ?? 0), 0) / dryRecords.length
      : null
  const transported = byType.find(([type]) => type === 'TRANSPORT')?.[1]
  const disposed = byType.find(([type]) => type === 'DISPOSAL')?.[1]

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!plant) return
    setBusy(true)
    setError(null)
    try {
      await api.createSludge(plant.id, {
        stageId: stageId ? Number(stageId) : null,
        recordType,
        quantityKg: Number(quantity),
        drySolidsPct: drySolids ? Number(drySolids) : null,
        destination: destination || null,
        contractor: contractor || null,
        transportRef: transportRef || null,
        recordedAt: new Date().toISOString(),
        notes: notes || null,
      })
      setOpen(false)
      setQuantity('')
      setDrySolids('')
      setDestination('')
      setContractor('')
      setTransportRef('')
      setNotes('')
      records.reload()
      summary.reload()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save sludge record')
    } finally {
      setBusy(false)
    }
  }

  if (!plant) return <Empty label="No plant selected" />
  if (summary.loading && !summary.data) return <Loading label="Loading sludge ledger" />
  if (records.error) return <ErrorPanel message={records.error} retry={records.reload} />

  return (
    <>
      <PageHeader
        eyebrow="Residuals management"
        title="Sludge ledger"
        description="Production, processing, transport, and disposal records for the selected facility. Seed quantities are synthetic demonstration values."
        action={
          canOperate ? (
            <button className="btn btn-primary" type="button" onClick={() => setOpen(true)}>
              <Plus size={16} /> Record sludge
            </button>
          ) : undefined
        }
      />

      <div className="stat-grid compact-grid">
        <Stat label="Total recorded" value={`${number(total / 1000, 2)} t`} hint={`${number(records.data?.length ?? 0)} ledger entries`} icon={<PackageOpen size={18} />} />
        <Stat label="Average dry solids" value={avgDry === null ? '—' : pct(avgDry, 1)} hint="Across records with a laboratory value" icon={<Droplets size={18} />} />
        <Stat label="Transported" value={`${number((transported?.quantityKg ?? 0) / 1000, 2)} t`} hint={transported?.records ? `${transported.records} transport records` : 'No transport records'} icon={<Truck size={18} />} />
        <Stat label="Disposed" value={`${number((disposed?.quantityKg ?? 0) / 1000, 2)} t`} hint={disposed?.records ? `${disposed.records} disposal records` : 'No disposal records'} icon={<Recycle size={18} />} tone="warn" />
      </div>

      <div className="sludge-layout">
        <Panel title="Mass balance by stage" eyebrow="Selected 30-day window" accent>
          {byType.length === 0 ? (
            <Empty label="No sludge summaries available" />
          ) : (
            <div className="sludge-bars">
              {byType.map(([type, value]) => (
                <div className="sludge-bar" key={type}>
                  <div className="sludge-bar-label">
                    <span>{titleCase(type)}</span>
                    <b>{number(value.quantityKg, 0)} kg</b>
                  </div>
                  <ProgressBar
                    value={total ? (value.quantityKg / total) * 100 : 0}
                    tone={type === 'DISPOSAL' ? 'red' : type === 'PROCESSING' ? 'amber' : 'aqua'}
                  />
                  <div className="sludge-bar-meta">
                    <span>{pct(total ? (value.quantityKg / total) * 100 : 0, 1)} of total</span>
                    <span>Dry solids {value.avgDrySolidsPct === null ? '—' : pct(value.avgDrySolidsPct, 1)}</span>
                    <span>{value.records} records</span>
                  </div>
                </div>
              ))}
            </div>
          )}
          <p className="fine-print">{summary.data?.note}</p>
        </Panel>

        <Panel title="Lifecycle" eyebrow="Custody chain">
          <div className="lifecycle">
            {recordTypes.map((type, index) => {
              const entry = byType.find(([key]) => key === type)?.[1]
              return (
                <div className="lifecycle-step" key={type}>
                  <div className={`lifecycle-dot ${entry ? 'filled' : ''}`}>{index + 1}</div>
                  <div>
                    <Badge tone={lifecycleTone[type]}>{titleCase(type)}</Badge>
                    <strong>{entry ? `${number(entry.quantityKg, 0)} kg` : 'No record'}</strong>
                    <span>{entry ? `${entry.records} entries this period` : 'Awaiting first record'}</span>
                  </div>
                </div>
              )
            })}
          </div>
          <div className="inline-notice notice-neutral">
            <Recycle size={16} />
            <span>Transport and disposal entries should be reconciled against contractor manifests before external reporting.</span>
          </div>
        </Panel>
      </div>

      <Panel
        title="Sludge records"
        eyebrow="Newest first"
        action={<Badge tone="neutral">{records.data?.length ?? 0} entries</Badge>}
      >
        {records.loading && !records.data ? (
          <Loading label="Loading sludge records" />
        ) : (records.data ?? []).length === 0 ? (
          <Empty label="No sludge records in the current window" />
        ) : (
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Recorded</th>
                  <th>Type</th>
                  <th>Quantity</th>
                  <th>Dry solids</th>
                  <th>Quality</th>
                  <th>Destination</th>
                  <th>Contractor</th>
                  <th>Manifest</th>
                  <th>Notes</th>
                </tr>
              </thead>
              <tbody>
                {[...(records.data ?? [])].reverse().map((record) => (
                  <tr key={record.id}>
                    <td>{dateTime(record.recordedAt)}</td>
                    <td><Badge tone={lifecycleTone[record.recordType] ?? 'neutral'}>{titleCase(record.recordType)}</Badge></td>
                    <td className="mono">{number(record.quantityKg, 0)} kg</td>
                    <td>{record.drySolidsPct === null ? '—' : pct(record.drySolidsPct, 1)}</td>
                    <td>{record.qualityParam ?? '—'}</td>
                    <td>{record.destination ?? '—'}</td>
                    <td>{record.contractor ?? '—'}</td>
                    <td>{record.transportRef ?? '—'}</td>
                    <td className="cell-wrap">{record.notes ?? '—'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Panel>

      <Modal open={open} title="Record sludge movement" onClose={() => setOpen(false)}>
        <form onSubmit={submit}>
          <div className="form-grid">
            <Field label="Record type">
              <select value={recordType} onChange={(event) => setRecordType(event.target.value)}>
                {recordTypes.map((type) => (
                  <option key={type} value={type}>{titleCase(type)}</option>
                ))}
              </select>
            </Field>
            <Field label="Stage">
              <select value={stageId} onChange={(event) => setStageId(event.target.value)}>
                <option value="">Plant-wide</option>
                {(twin.data?.stages ?? []).map((stage) => (
                  <option key={stage.id} value={stage.id}>{stage.code} · {stage.name}</option>
                ))}
              </select>
            </Field>
          </div>
          <div className="form-grid">
            <Field label="Quantity (kg)">
              <input type="number" min="0" step="0.1" value={quantity} onChange={(event) => setQuantity(event.target.value)} required />
            </Field>
            <Field label="Dry solids (%)">
              <input type="number" min="0" max="100" step="0.1" value={drySolids} onChange={(event) => setDrySolids(event.target.value)} />
            </Field>
          </div>
          <div className="form-grid">
            <Field label="Destination">
              <input value={destination} onChange={(event) => setDestination(event.target.value)} placeholder="e.g. digestion, landfill" />
            </Field>
            <Field label="Contractor">
              <input value={contractor} onChange={(event) => setContractor(event.target.value)} />
            </Field>
          </div>
          <Field label="Transport / manifest reference">
            <input value={transportRef} onChange={(event) => setTransportRef(event.target.value)} />
          </Field>
          <Field label="Notes">
            <textarea value={notes} onChange={(event) => setNotes(event.target.value)} rows={3} />
          </Field>
          {error && <div className="form-error">{error}</div>}
          <div className="modal-actions">
            <button className="btn btn-ghost" type="button" onClick={() => setOpen(false)}>Cancel</button>
            <button className="btn btn-primary" type="submit" disabled={busy}>Save record</button>
          </div>
        </form>
      </Modal>

      <p className="page-disclaimer">
        Sludge tonnage is a demo ledger. Verify manifests, permits, and receiving-facility acceptance before any external claim or submission.
      </p>
    </>
  )
}
