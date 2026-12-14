import { Activity, CalendarClock, Radio, Search, SlidersHorizontal } from 'lucide-react'
import { useMemo, useState } from 'react'
import { api } from '../api'
import { dateTime, number, relative, titleCase } from '../format'
import { useAsync } from '../hooks'
import { usePlant } from '../state'
import type { ChartPoint } from '../components/ui'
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

export default function SensorsPage() {
  const { plant } = usePlant()
  const sensors = useAsync(() => (plant ? api.sensors(plant.id) : Promise.resolve([])), [plant?.id])
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [range, setRange] = useState<24 | 168>(24)
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('ALL')

  const filtered = useMemo(() => {
    const term = search.trim().toLowerCase()
    return (sensors.data ?? []).filter((sensor) => {
      const matchStatus = status === 'ALL' || sensor.status === status
      const matchTerm =
        !term ||
        sensor.tag.toLowerCase().includes(term) ||
        sensor.name.toLowerCase().includes(term) ||
        sensor.measurementType.toLowerCase().includes(term)
      return matchStatus && matchTerm
    })
  }, [sensors.data, search, status])

  const selected =
    (sensors.data ?? []).find((sensor) => sensor.id === selectedId) ?? filtered[0] ?? null
  const readings = useAsync(
    () =>
      selected
        ? range === 24
          ? api.sensorReadings(selected.id, 24)
          : api.sensorHourly(selected.id, 7)
        : Promise.resolve([]),
    [selected?.id, range],
  )
  const stats = useAsync(
    () => (selected ? api.sensorStats(selected.id, 24) : Promise.resolve(null)),
    [selected?.id],
  )

  if (!plant) return <Empty label="No plant selected" />
  if (sensors.loading && !sensors.data) return <Loading label="Scanning instrument network" />
  if (sensors.error) return <ErrorPanel message={sensors.error} retry={sensors.reload} />

  const online = (sensors.data ?? []).filter((sensor) => sensor.status === 'ACTIVE').length
  const suspects = (sensors.data ?? []).filter((sensor) => sensor.qualityFlag === 'SUSPECT').length
  const calibrationDue = (sensors.data ?? []).filter(
    (sensor) => sensor.calibrationDueAt && new Date(sensor.calibrationDueAt).getTime() < Date.now(),
  ).length
  const chartData: ChartPoint[] =
    readings.data?.map((reading) => ({ t: reading.recordedAt, v: reading.value })) ?? []

  return (
    <>
      <PageHeader
        eyebrow="Instrumentation"
        title="Sensor network"
        description="Latest field values, quality flags, calibration state, and rolling trends. Values are synthetic unless the source column says otherwise."
        action={
          <div className="header-chip">
            <Radio size={16} />
            <span>{online}/{sensors.data?.length ?? 0} online</span>
          </div>
        }
      />

      <div className="stat-grid compact-grid">
        <Stat label="Online" value={`${online}`} hint={`${sensors.data?.length ?? 0} instruments mapped`} icon={<Activity size={18} />} tone="good" />
        <Stat label="Suspect quality" value={`${suspects}`} hint="Rejected or out-of-range readings" icon={<SlidersHorizontal size={18} />} tone={suspects ? 'warn' : 'good'} />
        <Stat label="Calibration due" value={`${calibrationDue}`} hint="Based on recorded calibration date" icon={<CalendarClock size={18} />} tone={calibrationDue ? 'danger' : 'good'} />
        <Stat label="Latest sample" value={relative(stats.data?.lastRecordedAt)} hint={dateTime(stats.data?.lastRecordedAt)} icon={<Radio size={18} />} />
      </div>

      <div className="sensor-layout">
        <Panel
          className="sensor-list-panel"
          title="Instruments"
          eyebrow={`${filtered.length} shown`}
          action={
            <div className="filter-row">
              <div className="search-box">
                <Search size={14} />
                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search tag or analyte"
                  aria-label="Search sensors"
                />
              </div>
              <select value={status} onChange={(event) => setStatus(event.target.value)} aria-label="Filter sensor status">
                <option value="ALL">All states</option>
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
                <option value="CALIBRATION_DUE">Calibration due</option>
                
              </select>
            </div>
          }
        >
          <div className="sensor-table-wrap">
            <table className="data-table sensor-table">
              <thead>
                <tr>
                  <th>Tag</th>
                  <th>Measurement</th>
                  <th>Latest</th>
                  <th>Quality</th>
                  <th>Status</th>
                  <th>Calibration</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((sensor) => (
                  <tr
                    key={sensor.id}
                    className={selected?.id === sensor.id ? 'selected' : ''}
                    onClick={() => setSelectedId(sensor.id)}
                  >
                    <td>
                      <b>{sensor.tag}</b>
                      <small>{sensor.name}</small>
                    </td>
                    <td>{titleCase(sensor.measurementType)}</td>
                    <td className="mono">
                      {number(sensor.lastValue, 2)} <small>{sensor.unit}</small>
                    </td>
                    <td><StatusBadge value={sensor.qualityFlag ?? 'UNKNOWN'} /></td>
                    <td><StatusBadge value={sensor.status} /></td>
                    <td className="mono-danger">
                      {sensor.calibrationDueAt ? dateTime(sensor.calibrationDueAt) : '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
            {filtered.length === 0 && <Empty label="No instruments match these filters" />}
          </div>
        </Panel>

        <div className="sensor-detail">
          <Panel
            title={selected ? `${selected.tag} · ${selected.name}` : 'Select an instrument'}
            eyebrow={selected ? `${titleCase(selected.measurementType)} · ${selected.unit}` : 'Instrument detail'}
            accent
            action={selected ? <StatusBadge value={selected.qualityFlag ?? 'UNKNOWN'} /> : undefined}
          >
            {!selected ? (
              <Empty label="Choose a sensor from the network table" />
            ) : (
              <>
                <div className="sensor-hero">
                  <div>
                    <span>Latest reading</span>
                    <strong>{number(selected.lastValue, 2)} <small>{selected.unit}</small></strong>
                    <p>{relative(selected.lastRecordedAt)} · {dateTime(selected.lastRecordedAt)}</p>
                  </div>
                  <div className="sensor-range">
                    <span>Valid range</span>
                    <b>{number(selected.minValid, 1)} – {number(selected.maxValid, 1)} {selected.unit}</b>
                    <ProgressBar
                      value={
                        selected.lastValue !== null && selected.maxValid !== null && selected.minValid !== null
                          ? ((selected.lastValue - selected.minValid) / (selected.maxValid - selected.minValid)) * 100
                          : null
                      }
                    />
                  </div>
                </div>

                <div className="chart-toolbar">
                  <div className="segmented">
                    <button type="button" className={range === 24 ? 'active' : ''} onClick={() => setRange(24)}>
                      24 hours
                    </button>
                    <button type="button" className={range === 168 ? 'active' : ''} onClick={() => setRange(168)}>
                      7 days hourly
                    </button>
                  </div>
                  <Badge tone={readings.data && readings.data.length > 0 ? 'good' : 'warn'}>
                    {readings.data?.length ?? 0} points
                  </Badge>
                </div>

                {readings.loading && !readings.data ? (
                  <Loading label="Loading trend" />
                ) : (
                  <LineChart data={chartData} height={250} unit={selected.unit} />
                )}

                <div className="sensor-stats">
                  <div><span>Average</span><b>{number(stats.data?.avg, 2)} {selected.unit}</b></div>
                  <div><span>Minimum</span><b>{number(stats.data?.min, 2)} {selected.unit}</b></div>
                  <div><span>Maximum</span><b>{number(stats.data?.max, 2)} {selected.unit}</b></div>
                  <div><span>Samples</span><b>{number(stats.data?.count, 0)}</b></div>
                </div>
              </>
            )}
          </Panel>

          {selected && (
            <Panel title="Recent readings" eyebrow="Newest first">
              <table className="data-table small-table">
                <thead>
                  <tr>
                    <th>Timestamp</th>
                    <th>Value</th>
                    <th>Quality</th>
                    <th>Source</th>
                  </tr>
                </thead>
                <tbody>
                  {(readings.data ?? []).slice(-8).reverse().map((reading) => (
                    <tr key={reading.id}>
                      <td>{dateTime(reading.recordedAt)}</td>
                      <td className="mono">{number(reading.value, 3)} {reading.unit}</td>
                      <td><StatusBadge value={reading.qualityFlag} /></td>
                      <td>{reading.synthetic ? 'Synthetic' : titleCase(reading.source)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {(readings.data ?? []).length === 0 && <Empty label="No readings in this window" />}
            </Panel>
          )}
        </div>
      </div>
    </>
  )
}
