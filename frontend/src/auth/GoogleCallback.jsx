import { useEffect } from 'react'
import { useAuth } from './AuthContext'
import { takeLoginAttempt } from './googleRedirect'

let started = false // React StrictMode runs effects twice, a Google code can only be used once

// Page Google redirects back to. Checks the state, sends the code to the backend,
// then goes to "/" (logged in, or the login page with the error message).
export default function GoogleCallback() {
  const { loginWithGoogle } = useAuth()

  useEffect(() => {
    if (started) return
    started = true

    function leave(message) {
      if (message) sessionStorage.setItem('loginError', message)
      window.location.replace('/')
    }

    const query = new URLSearchParams(window.location.search)
    const attempt = takeLoginAttempt()

    if (query.get('error')) return leave('Google sign-in was cancelled')
    if (!attempt || !query.get('code') || query.get('state') !== attempt.state) {
      return leave('Sign-in failed, please try again')
    }

    loginWithGoogle(query.get('code'), attempt.verifier, attempt.role)
      .then(() => leave(''))
      .catch(err => leave(err.message))
  }, [loginWithGoogle])

  return <p className="lead" style={{ padding: '2rem' }}>Signing you in…</p>
}
