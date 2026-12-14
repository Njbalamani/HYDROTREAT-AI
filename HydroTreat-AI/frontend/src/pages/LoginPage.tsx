import { motion } from 'framer-motion'
import { ArrowRight, Droplets, ShieldCheck, Waves } from 'lucide-react'
import { useEffect, useState, type FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../state'

const demoAccounts = [
  { username: 'admin', role: 'Administrator' },
  { username: 'engineer', role: 'Process Engineer' },
  { username: 'operator', role: 'Operator' },
  { username: 'viewer', role: 'Viewer' },
]

export default function LoginPage() {
  const { user, login } = useAuth()
  const navigate = useNavigate()
  const [username, setUsername] = useState('engineer')
  const [password, setPassword] = useState('HydroDemo!2026')
  const [error, setError] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    if (user) navigate('/', { replace: true })
  }, [user, navigate])

  if (user) return <Navigate to="/" replace />

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await login(username.trim(), password)
      navigate('/', { replace: true })
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed')
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-bg">
        <div className="grid-plane" />
        <motion.div
          className="orb orb-one"
          animate={{ x: [0, 30, 0], y: [0, -24, 0] }}
          transition={{ duration: 14, repeat: Infinity, ease: 'easeInOut' }}
        />
        <motion.div
          className="orb orb-two"
          animate={{ x: [0, -18, 0], y: [0, 18, 0] }}
          transition={{ duration: 11, repeat: Infinity, ease: 'easeInOut' }}
        />
        <svg className="wave-lines" viewBox="0 0 800 400" preserveAspectRatio="none">
          {Array.from({ length: 7 }).map((_, index) => (
            <path
              key={index}
              d={`M0 ${120 + index * 26} C 150 ${70 + index * 24}, 290 ${210 + index * 12}, 430 ${
                150 + index * 24
              } S 680 ${70 + index * 20}, 800 ${130 + index * 22}`}
              fill="none"
              stroke="rgba(70, 240, 196, 0.10)"
              strokeWidth="1"
            />
          ))}
        </svg>
      </div>

      <motion.div
        className="login-shell"
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.6, ease: 'easeOut' }}
      >
        <section className="login-story">
          <div className="login-brand">
            <div className="brand-mark large">
              <Waves size={26} />
            </div>
            <span>HYDROTREAT AI</span>
          </div>
          <div className="eyebrow">Wastewater intelligence platform</div>
          <h1>
            See the plant.
            <br />
            <span>Forecast the water.</span>
          </h1>
          <p>
            A live operational layer for treatment stages, sensor health, maintenance risk, sludge,
            and AI-assisted process forecasting. Built with synthetic demo data and review-first
            decision support.
          </p>
          <div className="login-points">
            <div>
              <Droplets size={18} />
              <span>Stage-by-stage process telemetry</span>
            </div>
            <div>
              <ShieldCheck size={18} />
              <span>Role-aware compliance workflow</span>
            </div>
            <div>
              <Waves size={18} />
              <span>Schematic 3D digital twin</span>
            </div>
          </div>
        </section>

        <section className="login-card">
          <div className="login-card-head">
            <div className="eyebrow">Secure access</div>
            <h2>Enter the control room</h2>
            <p>Use a seeded demonstration account or your provisioned credentials.</p>
          </div>
          <form onSubmit={submit}>
            <label className="field">
              <span>Username</span>
              <input
                value={username}
                onChange={(event) => setUsername(event.target.value)}
                autoComplete="username"
                required
              />
            </label>
            <label className="field">
              <span>Password</span>
              <input
                type="password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                autoComplete="current-password"
                required
              />
            </label>
            {error && <div className="form-error">{error}</div>}
            <button className="btn btn-primary btn-wide" disabled={busy} type="submit">
              {busy ? 'Authenticating…' : 'Sign in'}
              {!busy && <ArrowRight size={17} />}
            </button>
          </form>

          <div className="demo-accounts">
            <div className="eyebrow">Demo roles · password HydroDemo!2026</div>
            <div className="demo-grid">
              {demoAccounts.map((account) => (
                <button
                  key={account.username}
                  type="button"
                  className="demo-account"
                  onClick={() => {
                    setUsername(account.username)
                    setPassword('HydroDemo!2026')
                  }}
                >
                  <strong>{account.username}</strong>
                  <span>{account.role}</span>
                </button>
              ))}
            </div>
          </div>
          <p className="login-note">
            Demo data is synthetic. AI forecasts are not regulatory determinations and do not issue
            automatic control commands.
          </p>
        </section>
      </motion.div>
    </div>
  )
}
