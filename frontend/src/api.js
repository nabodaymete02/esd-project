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

// ---- refresh token support -------------------------------------------------------------------
// The access token lives only a few minutes. The refresh token is an HttpOnly cookie that
// JavaScript cannot see: the browser sends it by itself to POST /api/auth/refresh.
const EXPIRED = 'Session expired, please sign in again'

// Reads the e-mail claim of a JWT. Only used to notice that the browser cookie now belongs to a
// different user (two accounts logged in in two tabs); the server never trusts this value.
function emailOf(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(payload)).email
  } catch {
    return null
  }
}

function endSession(message) {
  clearSession()
  sessionStorage.setItem('loginError', message)
  window.location.reload()
}

// Only one refresh at a time. A refresh token can be used once, so two parallel refreshes would look
// like a stolen token to the server. Inside this tab the promise is shared by all waiting calls; the
// Web Locks API makes other tabs of the same browser take turns as well.
let refreshing = null

function refreshAccessToken(failedToken) {
  if (!refreshing) {
    const run = async () => {
      const session = loadSession()
      // another call in this tab (or another tab) already got a new token while we were waiting
      if (session && session.token !== failedToken) return session.token

      // no Authorization header on purpose: the old token is expired and would be refused before the
      // request reaches the refresh endpoint. The cookie is attached by the browser.
      const { accessToken } = await apiFetch('/auth/refresh', { method: 'POST' })
      // the refresh cookie is shared by the whole browser; if somebody else signed in meanwhile,
      // it gave us THEIR token, which must not replace this tab's user
      if (!session || emailOf(accessToken) !== session.user.email) throw Object.assign(new Error(EXPIRED), { status: 401 })
      saveSession({ ...session, token: accessToken })
      return accessToken
    }
    const locked = navigator.locks ? navigator.locks.request('erp-refresh', run) : run()
    refreshing = locked.finally(() => { refreshing = null })
  }
  return refreshing
}

// Request for a logged-in user: sends the Bearer token.
// If the access token has expired (401) the call is repeated once with a fresh token from the refresh
// endpoint. Only when that fails too, the user is sent back to the login page.
export async function api(path, options = {}) {
  const send = token => apiFetch(path, {
    ...options,
    headers: { ...options.headers, Authorization: 'Bearer ' + token }
  })

  const token = loadSession()?.token
  try {
    return await send(token)
  } catch (err) {
    if (err.status !== 401) throw err

    let fresh
    try {
      fresh = await refreshAccessToken(token)
    } catch (refreshErr) {
      // refresh refused (expired, revoked, user removed): the login is really over.
      // A network error is not that, so the session is kept and the error is shown.
      if (refreshErr.status === 401 || refreshErr.status === 403) {
        endSession(refreshErr.status === 403 ? refreshErr.message : EXPIRED)
      }
      throw refreshErr
    }
    try {
      return await send(fresh)
    } catch (retryErr) {
      if (retryErr.status === 401) endSession(EXPIRED)
      throw retryErr
    }
  }
}

// Ends the login on the server too (revokes the refresh token and removes the cookie).
// Failing to reach the server must not stop the user from logging out here.
export async function serverLogout() {
  try {
    await apiFetch('/auth/logout', { method: 'POST' })
  } catch {
    // ignored
  }
}
