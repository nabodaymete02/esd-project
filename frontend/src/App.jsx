import { useEffect, useState } from 'react'
import { api, INVALID_LOGIN } from './api'
import Login from './pages/Login'
import CourseSelection from './pages/CourseSelection'
import AdminCourses from './pages/AdminCourses'

// message for the error code the backend adds to the URL after a failed Google login
function loginErrorFromUrl() {
  const params = new URLSearchParams(window.location.search)
  const code = params.get('loginError')
  if (!code) return ''
  window.history.replaceState({}, '', window.location.pathname)
  return code === 'invalid' ? INVALID_LOGIN : 'Google sign-in failed, please try again'
}

export default function App() {
  const [user, setUser] = useState(null)
  const [role, setRole] = useState('STUDENT')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(() => {
    // message left by api.js after the login expired
    const saved = sessionStorage.getItem('loginError') || ''
    sessionStorage.removeItem('loginError')
    return loginErrorFromUrl() || saved
  })

  // the browser already has the login cookie if the user is logged in
  useEffect(() => {
    api('/me')
      .then(async me => {
        // role picked on the login page before going to Google (not set when reopening the app)
        const expectedRole = sessionStorage.getItem('expectedRole')
        sessionStorage.removeItem('expectedRole')
        if (expectedRole && me.role !== expectedRole) {
          await api('/logout', { method: 'POST' })
          throw new Error(INVALID_LOGIN)
        }
        setUser(me)
      })
      .catch(err => {
        if (err.status !== 401) setError(err.message)
      })
      .finally(() => setLoading(false))
  }, [])

  function loginWithGoogle() {
    sessionStorage.setItem('expectedRole', role)
    // the backend redirects to Google and handles the code that comes back
    window.location.href = '/oauth2/authorization/google'
  }

  function changeRole(value) {
    setRole(value)
    setError('')
  }

  async function logout() {
    await api('/logout', { method: 'POST' }).catch(() => {})
    setUser(null)
  }

  if (loading) return <p className="container">Loading...</p>

  if (!user) {
    return (
      <Login
        role={role}
        onRoleChange={changeRole}
        onLogin={loginWithGoogle}
        error={error}
      />
    )
  }

  return (
    <>
      <header className="topbar">
        <strong>{user.name}</strong>
        <button onClick={logout}>Logout</button>
      </header>
      <main className="container">
        {user.role === 'ADMIN' ? <AdminCourses /> : <CourseSelection />}
      </main>
    </>
  )
}