export const INVALID_LOGIN = 'User not registered or invalid credentials'

// The login token is an HttpOnly cookie set by the backend, so it is not handled here.
// For POST/PUT/DELETE the CSRF token from the XSRF-TOKEN cookie is sent back in a header.
function csrfToken() {
  const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
  return match ? decodeURIComponent(match[1]) : ''
}

export async function api(path, options = {}) {
  const method = (options.method || 'GET').toUpperCase()
  const headers = { 'Content-Type': 'application/json' }
  if (method !== 'GET') headers['X-XSRF-TOKEN'] = csrfToken()

  const res = await fetch('/api' + path, { ...options, headers })

  if (res.status === 401) {
    if (path !== '/me') {
      // login expired while using the app: reload shows the login page with a message
      sessionStorage.setItem('loginError', 'Session expired, please sign in again')
      window.location.reload()
    }
    const error = new Error('Not logged in')
    error.status = 401
    throw error
  }

  const body = await res.json().catch(() => null)
  if (!res.ok) {
    if (body && body.message) throw new Error(body.message)
    if (res.status === 403) throw new Error('You are not allowed to do this')
    throw new Error('Request failed (' + res.status + ')')
  }
  return body
}