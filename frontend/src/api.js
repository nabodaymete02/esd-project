export const INVALID_LOGIN = 'User not registered or invalid credentials'

// The session ({ token, user }) lives in sessionStorage, so it survives a reload.
// Only OUR token is kept there, never the Google token.
const SESSION_KEY = 'session'

export function loadSession() {
  try {
    return JSON.parse(sessionStorage.getItem(SESSION_KEY))
  } catch {
    return null
  }
}

export function saveSession(session) {
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
}

export function clearSession() {
  sessionStorage.removeItem(SESSION_KEY)
}

// Plain request, no login needed (used for the Google sign-in itself).
// Throws an Error with the message from the backend, and the HTTP status in error.status.
export async function apiFetch(path, options = {}) {
  const res = await fetch('/api' + path, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...options.headers }
  })

  const body = await res.json().catch(() => null)
  if (!res.ok) {
    let message = 'Request failed (' + res.status + ')'
    if (body && body.message) message = body.message
    else if (res.status === 403) message = 'You are not allowed to do this'
    const error = new Error(message)
    error.status = res.status
    throw error
  }
  return body
}

// Request for a logged-in user: sends the Bearer token
export async function api(path, options = {}) {
  const token = loadSession()?.token
  try {
    return await apiFetch(path, {
      ...options,
      headers: { ...options.headers, Authorization: 'Bearer ' + token }
    })
  } catch (err) {
    if (err.status === 401) {
      // login expired while using the app: reload shows the login page with a message
      clearSession()
      sessionStorage.setItem('loginError', 'Session expired, please sign in again')
      window.location.reload()
    }
    throw err
  }
}
