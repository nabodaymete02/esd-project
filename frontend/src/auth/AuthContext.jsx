import { createContext, useContext, useState } from 'react'
import { INVALID_LOGIN, apiFetch, clearSession, loadSession, saveSession, serverLogout } from '../api'

const AuthContext = createContext(null)

export function useAuth() {
  return useContext(AuthContext)
}

export function AuthProvider({ children }) {
  const [session, setSession] = useState(loadSession)
  // message left by api.js after the login expired, shown once on the login page
  const [notice] = useState(() => {
    const saved = sessionStorage.getItem('loginError') || ''
    sessionStorage.removeItem('loginError')
    return saved
  })

  // code = the one-time code Google put in the redirect, verifier = our PKCE secret for it.
  // The backend turns them into a login token. Errors are not caught here, the callback page shows them.
  async function loginWithGoogle(code, codeVerifier, role) {
    const { accessToken } = await apiFetch('/auth/google', {
      method: 'POST',
      body: JSON.stringify({ code, codeVerifier })
    })
    const user = await apiFetch('/me', { headers: { Authorization: 'Bearer ' + accessToken } })
    // the role picked on the login page has to match the account's role
    if (role && user.role !== role) throw new Error(INVALID_LOGIN)

    const next = { token: accessToken, user }
    saveSession(next)
    setSession(next)
  }

  function logout() {
    serverLogout() // revokes the refresh token, the screen does not wait for it
    clearSession()
    setSession(null)
  }

  return (
    <AuthContext.Provider value={{ user: session?.user ?? null, notice, loginWithGoogle, logout }}>
      {children}
    </AuthContext.Provider>
  )
}
