import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import { api, session } from './api'
import type { PlantRef, UserInfo } from './types'

interface AuthValue {
  user: UserInfo | null
  booting: boolean
  login: (username: string, password: string) => Promise<void>
  logout: () => Promise<void>
}

const AuthContext = createContext<AuthValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserInfo | null>(() => session.user())
  const [booting, setBooting] = useState(Boolean(session.token()))

  useEffect(() => {
    let active = true
    if (!session.token()) {
      setBooting(false)
      return
    }
    api
      .me()
      .then((profile) => {
        if (active) setUser(profile)
      })
      .catch(() => {
        session.clear()
        if (active) setUser(null)
      })
      .finally(() => {
        if (active) setBooting(false)
      })
    return () => {
      active = false
    }
  }, [])

  const login = useCallback(async (username: string, password: string) => {
    const result = await api.login(username, password)
    session.save(result.token, result.user)
    setUser(result.user)
  }, [])

  const logout = useCallback(async () => {
    try {
      await api.logout()
    } catch {
      // Local session is cleared even if the audit call fails.
    }
    session.clear()
    setUser(null)
  }, [])

  const value = useMemo(() => ({ user, booting, login, logout }), [user, booting, login, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthValue {
  const value = useContext(AuthContext)
  if (!value) throw new Error('useAuth must be used within AuthProvider')
  return value
}

interface PlantValue {
  plants: PlantRef[]
  plant: PlantRef | null
  loading: boolean
  error: string | null
  selectPlant: (id: number) => void
  reload: () => void
}

const PlantContext = createContext<PlantValue | null>(null)
const PLANT_KEY = 'hydrotreat_plant_id'

export function PlantProvider({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  const [plants, setPlants] = useState<PlantRef[]>([])
  const [selectedId, setSelectedId] = useState<number | null>(() => {
    const raw = localStorage.getItem(PLANT_KEY)
    return raw ? Number(raw) : null
  })
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [revision, setRevision] = useState(0)

  useEffect(() => {
    if (!user) return
    let active = true
    setLoading(true)
    setError(null)
    api
      .plants()
      .then((result) => {
        if (!active) return
        setPlants(result)
        const existing = result.find((item) => item.id === selectedId)
        if (!existing && result.length > 0) {
          setSelectedId(result[0].id)
          localStorage.setItem(PLANT_KEY, String(result[0].id))
        }
      })
      .catch((err: Error) => {
        if (active) setError(err.message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [user, selectedId, revision])

  const selectPlant = useCallback((id: number) => {
    setSelectedId(id)
    localStorage.setItem(PLANT_KEY, String(id))
  }, [])

  const plant = plants.find((item) => item.id === selectedId) ?? null
  const value = useMemo(
    () => ({
      plants,
      plant,
      loading,
      error,
      selectPlant,
      reload: () => setRevision((value) => value + 1),
    }),
    [plants, plant, loading, error, selectPlant],
  )
  return <PlantContext.Provider value={value}>{children}</PlantContext.Provider>
}

export function usePlant(): PlantValue {
  const value = useContext(PlantContext)
  if (!value) throw new Error('usePlant must be used within PlantProvider')
  return value
}
