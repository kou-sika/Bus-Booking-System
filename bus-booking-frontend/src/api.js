export const session = {
  get() {
    try { return JSON.parse(localStorage.getItem('session')) } catch { return null }
  },
  set(value) {
    if (value) localStorage.setItem('session', JSON.stringify(value))
    else localStorage.removeItem('session')
    window.dispatchEvent(new Event('session'))
  },
}

async function request(path, { method = 'GET', body, blob } = {}) {
  const token = session.get()?.token
  const response = await fetch('/api' + path, {
    method,
    headers: {
      ...(body ? { 'Content-Type': 'application/json' } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  })
  if (response.status === 401 && token) {
    session.set(null)
    window.location.hash = '#/login'
  }
  if (!response.ok) {
    const error = await response.json().catch(() => ({}))
    throw new Error(error.message || `Request failed (${response.status})`)
  }
  if (blob) return response.blob()
  const text = await response.text()
  return text ? JSON.parse(text) : null
}

export const api = {
  get: (path) => request(path),
  post: (path, body = {}) => request(path, { method: 'POST', body }),
  put: (path, body) => request(path, { method: 'PUT', body }),
  blob: (path) => request(path, { blob: true }),
}
