// Google's authorization code flow with PKCE, browser side.
// Step 1 (startGoogleLogin): remember a random state + PKCE verifier, then send the browser to Google.
// Step 2 happens on /auth/callback: Google sends the browser back with ?code=...&state=...
const AUTH_URL = 'https://accounts.google.com/o/oauth2/v2/auth'
export const CALLBACK_PATH = '/auth/callback'
const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID

function randomString(bytes = 32) {
  const array = crypto.getRandomValues(new Uint8Array(bytes))
  return base64Url(array)
}

function base64Url(bytes) {
  return btoa(String.fromCharCode(...bytes)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
}

async function challengeFor(verifier) {
  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(verifier))
  return base64Url(new Uint8Array(digest))
}

export async function startGoogleLogin(role) {
  const state = randomString()
  const verifier = randomString(48)
  // survives the trip to Google, gone when the tab closes
  sessionStorage.setItem('oauth', JSON.stringify({ state, verifier, role }))

  const params = new URLSearchParams({
    client_id: CLIENT_ID,
    redirect_uri: window.location.origin + CALLBACK_PATH,
    response_type: 'code',
    scope: 'openid email profile',
    state,
    code_challenge: await challengeFor(verifier),
    code_challenge_method: 'S256',
    prompt: 'select_account'
  })
  window.location.assign(AUTH_URL + '?' + params)
}

// Reads and removes what startGoogleLogin saved. Returns null when there is nothing saved.
export function takeLoginAttempt() {
  const saved = sessionStorage.getItem('oauth')
  sessionStorage.removeItem('oauth')
  try {
    return JSON.parse(saved)
  } catch {
    return null
  }
}
