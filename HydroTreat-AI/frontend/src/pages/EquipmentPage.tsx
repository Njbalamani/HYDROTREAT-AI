import {
  AlertTriangle,
  CheckCircle2,
  ClipboardList,
  Gauge,
  Plus,
  Wrench,
} from 'lucide-react'
import { useMemo, useState, type FormEvent } from 'react'
import { api } from '../api'
import { dateTime, number, pct, relative, titleCase } from '../format'
import { useAsync } from '../hooks'
import { useAuth, usePlant } from '../state'
import type { Equipment, Maintenance } from '../types'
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
  StatusBadge,
} from '../components/ui'

function riskTone(risk: number | null): 'aqua' | 'amber' | 'red' {
  if ((risk ?? 0) >= 0.7) return 'red'
  if ((risk ?? 0) >= 0.4) return 'amber'
  return 'aqua'
}

export default function EquipmentPage() {
  const { plant } = usePlant()
  const { user } = useAuth()
  const equipment = useAsync(() => (plant ? api.equipment(plant.id) : Promise.resolve([])), [plant?.id])
  const orders = useAsync(() => (plant ? api.maintenance(plant.id) : Promise.resolve([])), [plant?.id])
  const [selected, setSelected] = useState<Equipment | null>(null)
  const [createFor, setCreateFor] = useState<Equipment | null>(null)
  const [updateOrder, setUpdateOrder] = useState<Maintenance | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const canOperate = user?.role === 'ADMIN' || user?.role === 'ENGINEER' || user?.role === 'OPERATOR'
  const items = equipment.data ?? []
  const openOrders = (orders.data ?? []).filter((order) => order.status !== 'COMPLETED' && order.status !== 'CANCELLED')
  const highRisk = items.filter((item) => (item.failureRisk ?? 0) >= 0.7)
  const offline = items.filter((item) => ['OFFLINE', 'FAILED', 'FAULT'].includes(item.status))
  const avgCondition = useMemo(() => {
    const scored = items.filter((item) => item.conditionScore !== null)
    if (scored.length === 0) return null
    return scored.reduce((sum, item) => sum + (item.conditionScore ?? 0), 0) / scored.length
  }, [items])
  const selectedOrders = selected
    ? (orders.data ?? []).filter((order) => order.equipmentId === selected.id)
    : []

  if (!plant) return <Empty label="No plant selected" />
  if (equipment.loading && !equipment.data) return <Loading label="Inspecting equipment registry" />
  if (equipment.error) return <ErrorPanel message={equipment.error} retry={equipment.reload} />

  return (
    <>
      <PageHeader
        eyebrow="Asset integrity"
        title="Equipment & maintenance"
        description="Condition scores and failure risk are transparent heuristics, not validated predictive-maintenance models. Review all maintenance decisions."
        action={
          <div className="header-chip">
            <Wrench size={16} />
            <span>{items.length} assets mapped</span>
          </div>
        }
      />

      <div className="stat-grid compact-grid">
        <Stat label="High failure risk" value={`${highRisk.length}`} hint="Risk ≥ 70% heuristic" icon={<AlertTriangle size={18} />} tone={highRisk.length ? 'danger' : 'good'} />
        <Stat label="Open work orders" value={`${openOrders.length}`} hint={`${(orders.data ?? []).length} total orders`} icon={<ClipboardList size={18} />} tone={openOrders.length ? 'warn' : 'good'} />
        <Stat label="Average condition" value={avgCondition === null ? '—' : `${number(avgCondition, 0)} / 100`} hint="Latest condition score" icon={<Gauge size={18} />} />
        <Stat label="Offline assets" value={`${offline.length}`} hint="Offline, faulted, or failed" icon={<AlertTriangle size={18} />} tone={offline.length ? 'danger' : 'good'} />
      </div>

      <div className="equipment-layout">
        <Panel title="Asset register" eyebrow="Click an asset to inspect" className="asset-panel">
          <div className="asset-grid">
            {items.map((item) => (
              <button
                type="button"
                key={item.id}
                className={`asset-card ${selected?.id === item.id ? 'selected' : ''}`}
                onClick={() => setSelected(item)}
              >
                <div className="asset-head">
                  <div>
                    <b>{item.tag}</b>
                    <span>{item.name}</span>
                  </div>
                  <StatusBadge value={item.status} />
                </div>
                <div className="asset-meta">
                  <span>{titleCase(item.equipmentType)}</span>
                  <span>{item.stageCode ?? 'Unmapped stage'}</span>
                </div>
                <div className="risk-row">
                  <span>Failure risk</span>
                  <b>{pct((item.failureRisk ?? 0) * 100, 0)}</b>
                </div>
                <ProgressBar value={(item.failureRisk ?? 0) * 100} tone={riskTone(item.failureRisk)} />
                <div className="asset-foot">
                  <span>Condition {number(item.conditionScore, 0)}</span>
                  <span>{item.openWorkOrders} open WO</span>
                  <span>{number(item.runtimeHours, 0)} h</span>
                </div>
              </button>
            ))}
          </div>
          {items.length === 0 && <Empty label="No equipment is registered for this plant" />}
        </Panel>

        <div className="equipment-detail">
          <Panel
            title={selected ? `${selected.tag} · ${selected.name}` : 'Asset detail'}
            eyebrow={selected ? `${titleCase(selected.equipmentType)} · ${selected.stageCode ?? 'Unassigned'}` : 'Select an asset'}
            accent
            action={
              selected && canOperate ? (
                <button className="btn btn-ghost btn-sm" type="button" onClick={() => setCreateFor(selected)}>
                  <Plus size={15} /> Work order
                </button>
              ) : undefined
            }
          >
            {!selected ? (
              <Empty label="Select an asset from the register" />
            ) : (
              <>
                <div className="asset-hero">
                  <div>
                    <span>Failure risk</span>
                    <strong>{pct((selected.failureRisk ?? 0) * 100, 0)}</strong>
                    <ProgressBar value={(selected.failureRisk ?? 0) * 100} tone={riskTone(selected.failureRisk)} />
                  </div>
                  <div>
                    <span>Condition</span>
                    <strong>{number(selected.conditionScore, 0)}<small>/100</small></strong>
                    <ProgressBar value={selected.conditionScore} tone={(selected.conditionScore ?? 0) < 40 ? 'red' : 'aqua'} />
                  </div>
                </div>
                <div className="detail-grid">
                  <div><span>Manufacturer</span><b>{selected.manufacturer ?? '—'}</b></div>
                  <div><span>Model</span><b>{selected.model ?? '—'}</b></div>
                  <div><span>Runtime</span><b>{number(selected.runtimeHours, 0)} h</b></div>
                  <div><span>Last maintenance</span><b>{dateTime(selected.lastMaintenanceAt)}</b></div>
                  <div><span>Process unit</span><b>{selected.processUnitCode ?? '—'}</b></div>
                  <div><span>Open work orders</span><b>{selected.openWorkOrders}</b></div>
                </div>
                <div className="mini-section">
                  <div className="eyebrow">Asset work orders</div>
                  {selectedOrders.length === 0 ? (
                    <Empty label="No work orders for this asset" />
                  ) : (
                    <div className="order-list">
                      {selectedOrders.map((order) => (
                        <div className="order-row" key={order.id}>
                          <div>
                            <b>{order.code} · {order.title}</b>
                            <span>{titleCase(order.priority)} priority · {relative(order.reportedAt)}</span>
                          </div>
                          <StatusBadge value={order.status} />
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </>
            )}
          </Panel>

          <Panel
            title="Work order queue"
            eyebrow={`${openOrders.length} active`}
            action={<Badge tone={openOrders.length ? 'warn' : 'good'}>{openOrders.length ? 'ACTION REQUIRED' : 'CLEAR'}</Badge>}
          >
            {orders.loading && !orders.data ? (
              <Loading label="Loading maintenance queue" />
            ) : (orders.data ?? []).length === 0 ? (
              <Empty label="No maintenance orders recorded" />
            ) : (
              <div className="orders-table">
                <table className="data-table small-table">
                  <thead>
                    <tr>
                      <th>Order</th>
                      <th>Asset</th>
                      <th>Priority</th>
                      <th>Status</th>
                      <th>Reported</th>
                      <th />
                    </tr>
                  </thead>
                  <tbody>
                    {(orders.data ?? []).map((order) => (
                      <tr key={order.id}>
                        <td><b>{order.code}</b><small>{order.title}</small></td>
                        <td>{order.equipmentTag}</td>
                        <td><Badge tone={order.priority === 'CRITICAL' || order.priority === 'HIGH' ? 'danger' : 'warn'}>{titleCase(order.priority)}</Badge></td>
                        <td><StatusBadge value={order.status} /></td>
                        <td>{relative(order.reportedAt)}</td>
                        <td>
                          {canOperate && order.status !== 'COMPLETED' && order.status !== 'CANCELLED' && (
                            <button className="btn btn-ghost btn-xs" type="button" onClick={() => setUpdateOrder(order)}>
                              Update
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Panel>
        </div>
      </div>

      <MaintenanceCreateModal
        equipment={createFor}
        onClose={() => setCreateFor(null)}
        onCreated={() => {
          setCreateFor(null)
          orders.reload()
          equipment.reload()
        }}
        setError={setError}
        busy={busy}
        setBusy={setBusy}
      />

      <MaintenanceUpdateModal
        order={updateOrder}
        onClose={() => setUpdateOrder(null)}
        onUpdated={() => {
          setUpdateOrder(null)
          orders.reload()
          equipment.reload()
        }}
        busy={busy}
        setBusy={setBusy}
      />

      {error && (
        <div className="inline-notice notice-error">
          <AlertTriangle size={17} />
          <span>{error}</span>
          <button className="btn btn-ghost btn-xs" type="button" onClick={() => setError(null)}>Dismiss</button>
        </div>
      )}

      <p className="page-disclaimer">
        Failure risk combines runtime, condition, and maintenance age. It is a screening heuristic and must be verified by a competent person.
      </p>
    </>
  )
}

function MaintenanceCreateModal({
  equipment,
  onClose,
  onCreated,
  setError,
  busy,
  setBusy,
}: {
  equipment: Equipment | null
  onClose: () => void
  onCreated: () => void
  setError: (message: string | null) => void
  busy: boolean
  setBusy: (value: boolean) => void
}) {
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [priority, setPriority] = useState('MEDIUM')
  const [assignedTo, setAssignedTo] = useState('')
  const [scheduledAt, setScheduledAt] = useState('')

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!equipment) return
    setBusy(true)
    setError(null)
    try {
      await api.createMaintenance(equipment.id, {
        title,
        description: description || null,
        priority,
        assignedTo: assignedTo || null,
        scheduledAt: scheduledAt ? new Date(scheduledAt).toISOString() : null,
      })
      setTitle('')
      setDescription('')
      setAssignedTo('')
      setScheduledAt('')
      onCreated()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not create work order')
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={Boolean(equipment)} title={`Create work order · ${equipment?.tag ?? ''}`} onClose={onClose}>
      <form onSubmit={submit}>
        <Field label="Title">
          <input value={title} onChange={(event) => setTitle(event.target.value)} required />
        </Field>
        <Field label="Description">
          <textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={3} />
        </Field>
        <div className="form-grid">
          <Field label="Priority">
            <select value={priority} onChange={(event) => setPriority(event.target.value)}>
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
              <option value="CRITICAL">Critical</option>
            </select>
          </Field>
          <Field label="Assign to">
            <input value={assignedTo} onChange={(event) => setAssignedTo(event.target.value)} placeholder="Optional" />
          </Field>
        </div>
        <Field label="Scheduled at">
          <input type="datetime-local" value={scheduledAt} onChange={(event) => setScheduledAt(event.target.value)} />
        </Field>
        <div className="modal-actions">
          <button className="btn btn-ghost" type="button" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" type="submit" disabled={busy}>
            <CheckCircle2 size={16} /> Create order
          </button>
        </div>
      </form>
    </Modal>
  )
}

function MaintenanceUpdateModal({
  order,
  onClose,
  onUpdated,
  busy,
  setBusy,
}: {
  order: Maintenance | null
  onClose: () => void
  onUpdated: () => void
  busy: boolean
  setBusy: (value: boolean) => void
}) {
  const [status, setStatus] = useState('IN_PROGRESS')
  const [notes, setNotes] = useState('')
  const [downtime, setDowntime] = useState('')

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!order) return
    setBusy(true)
    try {
      await api.updateMaintenance(order.id, {
        status,
        notes: notes || null,
        downtimeMinutes: downtime ? Number(downtime) : null,
      })
      onUpdated()
    } finally {
      setBusy(false)
    }
  }

  return (
    <Modal open={Boolean(order)} title={`Update ${order?.code ?? 'work order'}`} onClose={onClose}>
      <form onSubmit={submit}>
        <div className="review-summary">
          <span>{order?.equipmentTag}</span>
          <strong>{order?.title}</strong>
          <small>{order ? titleCase(order.status) : ''}</small>
        </div>
        <Field label="New status">
          <select value={status} onChange={(event) => setStatus(event.target.value)}>
            <option value="OPEN">Open</option>
            <option value="SCHEDULED">Scheduled</option>
            <option value="IN_PROGRESS">In progress</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        </Field>
        <Field label="Downtime (minutes)">
          <input type="number" min="0" value={downtime} onChange={(event) => setDowntime(event.target.value)} />
        </Field>
        <Field label="Notes">
          <textarea value={notes} onChange={(event) => setNotes(event.target.value)} rows={3} />
        </Field>
        <div className="modal-actions">
          <button className="btn btn-ghost" type="button" onClick={onClose}>Cancel</button>
          <button className="btn btn-primary" type="submit" disabled={busy}>Save update</button>
        </div>
      </form>
    </Modal>
  )
}
