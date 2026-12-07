import { useEffect, useRef, useState } from 'react'
import { useAuth } from './AuthContext'
import { startGoogleLogin } from './googleRedirect'

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID

// The Google part of the login page. role = the role picked above the button.
export default function GoogleLoginBox({ role }) {
  const { notice } = useAuth()
  const [error, setError] = useState(notice)

  // picking another role clears the old message (but not on first load, that would hide
  // the message the callback page left, e.g. "User not registered")
  const firstRole = useRef(role)
  useEffect(() => {
    if (role !== firstRole.current) setError('')
  }, [role])

  // leaves the page: Google asks the user to pick an account, then sends the browser back to /auth/callback
  async function handleGoogle() {
    setError('')
    try {
      await startGoogleLogin(role)
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <>
      {CLIENT_ID ? (
        <button type="button" className="google-button" onClick={handleGoogle}>
          Sign in with Google
        </button>
      ) : (
        <p className="login-note" role="note">
          Google sign-in isn't set up: add VITE_GOOGLE_CLIENT_ID to frontend/.env
        </p>
      )}
      {error && <p className="login-error" role="alert">{error}</p>}
    </>
  )
}
