import { useCallback, useEffect, useRef, useState } from 'react'
import { websocketUrl } from './api'
import type { TelemetryEvent } from './types'

export interface AsyncState<T> {
  data: T | null
  loading: boolean
  error: string | null
  reload: () => void
  setData: (value: T | null) => void
}

export function useAsync<T>(loader: () => Promise<T>, deps: unknown[]): AsyncState<T> {
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [revision, setRevision] = useState(0)
  const loaderRef = useRef(loader)
  loaderRef.current = loader

  useEffect(() => {
    let active = true
    setLoading(true)
    setError(null)
    loaderRef
      .current()
      .then((result) => {
        if (active) setData(result)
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
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, revision])

  const reload = useCallback(() => setRevision((value) => value + 1), [])
  return { data, loading, error, reload, setData }
}

export function useTelemetry() {
  const [lastEvent, setLastEvent] = useState<TelemetryEvent | null>(null)
  const [connected, setConnected] = useState(false)
  const [events, setEvents] = useState<TelemetryEvent[]>([])

  useEffect(() => {
    const url = websocketUrl()
    if (!url) return
    let socket: WebSocket | null = null
    let retry: number | null = null
    let closed = false

    const connect = () => {
      if (closed) return
      socket = new WebSocket(url)
      socket.onopen = () => setConnected(true)
      socket.onclose = () => {
        setConnected(false)
        if (!closed) retry = window.setTimeout(connect, 5000)
      }
      socket.onerror = () => setConnected(false)
      socket.onmessage = (message) => {
        try {
          const event = JSON.parse(message.data) as TelemetryEvent
          setLastEvent(event)
          setEvents((items) => [event, ...items].slice(0, 25))
        } catch {
          // Ignore malformed frames.
        }
      }
    }

    connect()
    return () => {
      closed = true
      if (retry) window.clearTimeout(retry)
      socket?.close()
    }
  }, [])

  return { lastEvent, events, connected }
}

export function useClock(interval = 1000) {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    const handle = window.setInterval(() => setNow(new Date()), interval)
    return () => window.clearInterval(handle)
  }, [interval])
  return now
}
