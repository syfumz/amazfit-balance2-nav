import interconnect from '@system.interconnect'

let conn = null
let onTelemetryCb = null
let onStatusCb = null

/**
 * Bridge over Xiaomi Vela @system.interconnect.
 * Note: Android companion package name and signing certificate must match manifest.json
 * when paired through Mi Fitness Interconnect SDK.
 */
export function initInterconnect(onTelemetry, onStatus) {
  onTelemetryCb = onTelemetry
  onStatusCb = onStatus

  try {
    conn = interconnect.instance()
    if (!conn) {
      if (onStatusCb) onStatusCb(false, 'Interconnect tidak tersedia')
      return
    }

    conn.onmessage = (event) => {
      try {
        const raw = event && event.data
        const payload = typeof raw === 'string' ? JSON.parse(raw) : raw
        if (payload && onTelemetryCb) {
          onTelemetryCb(payload)
        }
      } catch (e) {
        console.warn('Invalid interconnect payload:', e)
      }
    }

    conn.onopen = () => {
      if (onStatusCb) onStatusCb(true, 'Terhubung ke HP')
      sendCommand('sync', {})
    }

    conn.onclose = () => {
      if (onStatusCb) onStatusCb(false, 'Koneksi terputus')
    }

    conn.onerror = () => {
      if (onStatusCb) onStatusCb(false, 'Menunggu Mi Fitness...')
    }

    conn.getReadyState({
      success: (res) => {
        const ready = res && res.status === 1
        if (onStatusCb) onStatusCb(ready, ready ? 'Terhubung ke HP' : 'Menunggu HP...')
      },
      fail: () => {
        if (onStatusCb) onStatusCb(false, 'Menunggu Mi Fitness...')
      }
    })
  } catch (e) {
    if (onStatusCb) onStatusCb(false, 'Mode pratinjau / offline')
  }
}

export function sendCommand(action, extra) {
  if (!conn) return
  try {
    const msg = Object.assign({ action }, extra || {})
    conn.send({
      data: JSON.stringify(msg),
      fail: () => {}
    })
  } catch (e) {}
}
