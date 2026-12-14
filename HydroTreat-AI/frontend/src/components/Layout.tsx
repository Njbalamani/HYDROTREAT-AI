import { motion } from 'framer-motion'
import {
  Activity,
  AlertOctagon,
  Boxes,
  BrainCircuit,
  ChevronDown,
  Factory,
  FlaskConical,
  Gauge,
  LayoutDashboard,
  LogOut,
  Menu,
  Radio,
  ScrollText,
  ShieldCheck,
  Waves,
  X,
} from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router-dom'
import { relative } from '../format'
import { useClock, useTelemetry } from '../hooks'
import { useAuth, usePlant } from '../state'
import type { Role } from '../types'
import { Badge } from './ui'

interface NavItem {
  to: string
  label: string
  icon: typeof LayoutDashboard
  roles?: Role[]
}

const nav: NavItem[] = [
  { to: '/', label: 'Overview', icon: LayoutDashboard },
  { to: '/twin', label: 'Digital Twin', icon: Boxes },
  { to: '/sensors', label: 'Sensors', icon: Radio },
  { to: '/predictions', label: 'AI Forecast', icon: BrainCircuit },
  { to: '/equipment', label: 'Equipment', icon: Gauge },
  { to: '/sludge', label: 'Sludge', icon: FlaskConical },
  { to: '/compliance', label: 'Compliance', icon: ShieldCheck },
  { to: '/incidents', label: 'Incidents', icon: AlertOctagon },
  { to: '/audit', label: 'Audit Trail', icon: ScrollText, roles: ['ADMIN'] },
]

export default function Layout() {
  const { user, logout } = useAuth()
  const { plants, plant, selectPlant, loading } = usePlant()
  const { connected, lastEvent } = useTelemetry()
  const [open, setOpen] = useState(false)
  const location = useLocation()
  const now = useClock(30_000)
  const allowed = nav.filter((item) => !item.roles || (user && item.roles.includes(user.role)))

  return (
    <div className="shell">
      <aside className={`sidebar ${open ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <div className="brand-mark">
            <Waves size={22} />
          </div>
          <div>
            <strong>HYDROTREAT</strong>
            <span>AI CONTROL ROOM</span>
          </div>
          <button className="icon-btn sidebar-close" onClick={() => setOpen(false)} type="button">
            <X size={18} />
          </button>
        </div>

        <div className="plant-card">
          <div className="eyebrow">Active facility</div>
          <div className="plant-select-wrap">
            <Factory size={16} />
            <select
              value={plant?.id ?? ''}
              onChange={(event) => selectPlant(Number(event.target.value))}
              disabled={loading || plants.length === 0}
              aria-label="Select treatment plant"
            >
              {plants.map((item) => (
                <option key={item.id} value={item.id}>
                  {item.code} · {item.name}
                </option>
              ))}
              {plants.length === 0 && <option value="">No facilities available</option>}
            </select>
            <ChevronDown size={14} />
          </div>
          {plant && (
            <div className="plant-meta">
              <span>{plant.location ?? 'Location not set'}</span>
              <span>{plant.jurisdiction ?? 'Jurisdiction not set'}</span>
            </div>
          )}
        </div>

        <nav className="nav-list">
          {allowed.map((item) => {
            const Icon = item.icon
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === '/'}
                onClick={() => setOpen(false)}
                className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
              >
                <Icon size={18} />
                <span>{item.label}</span>
                <i />
              </NavLink>
            )
          })}
        </nav>

        <div className="sidebar-foot">
          <div className="live-card">
            <div>
              <span className={`live-dot ${connected ? 'on' : ''}`} />
              {connected ? 'Telemetry link live' : 'Reconnecting telemetry'}
            </div>
            <small>
              {lastEvent?.reading
                ? `${lastEvent.reading.sensorTag} · ${relative(lastEvent.reading.recordedAt)}`
                : 'Awaiting MQTT / API readings'}
            </small>
          </div>
          <div className="user-card">
            <div className="avatar">{user?.displayName?.slice(0, 1).toUpperCase() ?? 'H'}</div>
            <div>
              <strong>{user?.displayName}</strong>
              <span>{user?.role}</span>
            </div>
            <button className="icon-btn" onClick={() => void logout()} title="Sign out" type="button">
              <LogOut size={17} />
            </button>
          </div>
        </div>
      </aside>

      {open && <button className="sidebar-scrim" onClick={() => setOpen(false)} aria-label="Close menu" />}

      <main className="main">
        <header className="topbar">
          <button className="icon-btn menu-btn" onClick={() => setOpen(true)} type="button">
            <Menu size={20} />
          </button>
          <div className="topbar-context">
            <Activity size={16} />
            <span>{plant ? plant.name : 'Select a facility'}</span>
            <Badge tone="good">Synthetic demo data</Badge>
          </div>
          <div className="topbar-right">
            <span className="clock">{now.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' })}</span>
            <span className="system-pill">
              <span className="live-dot on" /> OPS NOMINAL
            </span>
          </div>
        </header>
        <motion.div
          key={location.pathname}
          className="page"
          initial={{ opacity: 0, y: 8 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.28, ease: 'easeOut' }}
        >
          <Outlet />
        </motion.div>
      </main>
    </div>
  )
}
