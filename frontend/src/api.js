export const INVALID_LOGIN = 'User not registered or invalid credentials'

export async function api(path, options = {}) {
  const token = sessionStorage.getItem('token')
  const res = await fetch('/api' + path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      Authorization: 'Bearer ' + token
    }
  })

  if (res.status === 401) {
    // token missing, invalid or expired: back to the login page with a message
    sessionStorage.removeItem('token')
    sessionStorage.setItem('loginError', INVALID_LOGIN)
    window.location.reload()
    throw new Error(INVALID_LOGIN)
  }

  const body = await res.json().catch(() => null)
  if (!res.ok) {
    if (body && body.message) throw new Error(body.message)
    if (res.status === 403) throw new Error('You are not allowed to do this')
    throw new Error('Request failed (' + res.status + ')')
  }
  return body
}