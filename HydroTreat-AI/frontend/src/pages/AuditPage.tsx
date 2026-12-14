import { ChevronLeft, ChevronRight, ScrollText, Search, ShieldAlert } from 'lucide-react'
import { useState } from 'react'
import { api } from '../api'
import { dateTime, titleCase } from '../format'
import { useAsync } from '../hooks'
import { useAuth } from '../state'
import type { AuditEntry } from '../types'
import {
  Badge,
  Empty,
  ErrorPanel,
  Loading,
  Modal,
  PageHeader,
  Panel,
  Stat,
} from '../components/ui'

const pageSize = 25

export default function AuditPage() {
  const { user } = useAuth()
  const [page, setPage] = useState(0)
  const [actorInput, setActorInput] = useState('')
  const [actor, setActor] = useState('')
  const [selected, setSelected] = useState<AuditEntry | null>(null)
  const audit = useAsync(
    () => (user?.role === 'ADMIN' ? api.audit(page, pageSize, actor || undefined) : Promise.resolve(null)),
    [page, actor, user?.role],
  )

  if (user?.role !== 'ADMIN') {
    return (
      <>
        <PageHeader eyebrow="Administration" title="Audit trail" description="Restricted to administrators." />
        <Empty label="Administrator role required" />
      </>
    )
  }

  if (audit.loading && !audit.data) return <Loading label="Reading immutable audit trail" />
  if (audit.error) return <ErrorPanel message={audit.error} retry={audit.reload} />
  const data = audit.data

  return (
    <>
      <PageHeader
        eyebrow="Governance"
        title="Audit trail"
        description="Security and operational actions are recorded by the backend. Entries include authentication, predictions, maintenance, compliance, alerts, and data ingestion."
        action={
          <div className="header-chip">
            <ShieldAlert size={16} />
            <span>Administrator only</span>
          </div>
        }
      />

      <div className="stat-grid compact-grid">
        <Stat label="Recorded events" value={`${data?.totalElements ?? 0}`} hint="All audit entries" icon={<ScrollText size={18} />} />
        <Stat label="Current page" value={`${(data?.number ?? 0) + 1} / ${Math.max(1, data?.totalPages ?? 1)}`} hint={`${pageSize} rows per page`} />
        <Stat label="Actor filter" value={actor || 'All actors'} hint="Exact or partial backend filter" icon={<Search size={18} />} />
        <Stat label="Retention" value="Site policy" hint="Configured by the deployment team" icon={<ShieldAlert size={18} />} />
      </div>

      <Panel
        title="Event stream"
        eyebrow="Immutable application audit"
        action={
          <form
            className="filter-row"
            onSubmit={(event) => {
              event.preventDefault()
              setPage(0)
              setActor(actorInput.trim())
            }}
          >
            <div className="search-box">
              <Search size={14} />
              <input
                value={actorInput}
                onChange={(event) => setActorInput(event.target.value)}
                placeholder="Filter by actor"
                aria-label="Filter by actor"
              />
            </div>
            <button className="btn btn-ghost btn-sm" type="submit">Apply</button>
            {actor && (
              <button
                className="btn btn-ghost btn-sm"
                type="button"
                onClick={() => {
                  setActor('')
                  setActorInput('')
                  setPage(0)
                }}
              >
                Clear
              </button>
            )}
          </form>
        }
      >
        <div className="table-scroll">
          <table className="data-table audit-table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Actor</th>
                <th>Action</th>
                <th>Entity</th>
                <th>IP address</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {(data?.content ?? []).map((entry) => (
                <tr key={entry.id}>
                  <td>{dateTime(entry.createdAt)}</td>
                  <td>
                    <b>{entry.actor}</b>
                    <small>{entry.actorType}</small>
                  </td>
                  <td><Badge tone={entry.action.includes('FAILED') || entry.action.includes('DEACTIVATED') ? 'warn' : 'neutral'}>{titleCase(entry.action)}</Badge></td>
                  <td>
                    {entry.entityType}
                    <small>#{entry.entityId}</small>
                  </td>
                  <td className="mono">{entry.ipAddress ?? '—'}</td>
                  <td>
                    {entry.detail !== null && entry.detail !== undefined && (
                      <button className="btn btn-ghost btn-xs" type="button" onClick={() => setSelected(entry)}>
                        Detail
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {(data?.content ?? []).length === 0 && <Empty label="No audit entries match this filter" />}

        <div className="pagination">
          <button
            className="btn btn-ghost btn-sm"
            type="button"
            disabled={page <= 0}
            onClick={() => setPage((value) => Math.max(0, value - 1))}
          >
            <ChevronLeft size={15} /> Previous
          </button>
          <span>Page {(data?.number ?? 0) + 1} of {Math.max(1, data?.totalPages ?? 1)}</span>
          <button
            className="btn btn-ghost btn-sm"
            type="button"
            disabled={(data?.totalPages ?? 1) <= page + 1}
            onClick={() => setPage((value) => value + 1)}
          >
            Next <ChevronRight size={15} />
          </button>
        </div>
      </Panel>

      <Modal open={Boolean(selected)} title={`Audit entry #${selected?.id ?? ''}`} onClose={() => setSelected(null)}>
        {selected && (
          <>
            <div className="audit-detail">
              <div><span>Actor</span><b>{selected.actor}</b></div>
              <div><span>Action</span><b>{selected.action}</b></div>
              <div><span>Entity</span><b>{selected.entityType} #{selected.entityId}</b></div>
              <div><span>Recorded</span><b>{dateTime(selected.createdAt)}</b></div>
              <div><span>IP address</span><b>{selected.ipAddress ?? '—'}</b></div>
            </div>
            <div className="eyebrow">Detail payload</div>
            <pre className="json-panel">{JSON.stringify(selected.detail, null, 2)}</pre>
          </>
        )}
      </Modal>

      <p className="page-disclaimer">
        Audit entries are generated server-side. This view is read-only; database-level immutability and retention
        must be configured in the deployment environment.
      </p>
    </>
  )
}
