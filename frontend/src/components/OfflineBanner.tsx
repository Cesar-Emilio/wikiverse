import { useOnlineStatus } from '../hooks/useOnlineStatus'

export function OfflineBanner() {
  const online = useOnlineStatus()
  return (
    <div role="status" aria-live="polite" className="offline-banner" hidden={online}>
      <svg aria-hidden="true" viewBox="0 0 24 24" width="20" height="20">
        <path d="M3 3l18 18M8.5 16.4a5 5 0 0 1 7 0M5 12.9a10 10 0 0 1 5.2-2.7M19 12.9a10 10 0 0 0-2.3-1.6M1.4 9a16 16 0 0 1 4.3-2.8M22.6 9A16 16 0 0 0 11 4.6" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
        <circle cx="12" cy="20" r="1.4" fill="currentColor" />
      </svg>
      <p>Estás sin conexión. Lo que requiera internet se habilitará cuando vuelvas a conectarte.</p>
    </div>
  )
}
