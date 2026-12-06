import { useEffect, useState } from 'react'
import { googleLogout } from '@react-oauth/google'
import { api, INVALID_LOGIN } from './api'
import Login from './pages/Login'
import CourseSelection from './pages/CourseSelection'
import AdminCourses from './pages/AdminCourses'

export default function App() {
  const [user, setUser] = useState(null)
  const [role, setRole] = useState('STUDENT')
  const [loading, setLoading] = useState(!!sessionStorage.getItem('token'))
  const [error, setError] = useState(() => {
    // message left by api.js after a 401
    const msg = sessionStorage.getItem('loginError') || ''
    sessionStorage.removeItem('loginError')
    return msg
  })

  useEffect(() => {
    if (sessionStorage.getItem('token')) loadUser()
  }, [])

  // expectedRole is the role picked on the login page (not set when restoring a session)
  function loadUser(expectedRole) {
    setLoading(true)
    api('/me')
      .then(me => {
        // account exists but not for the role picked on the login page
        if (expectedRole && me.role !== expectedRole) {
          throw new Error(INVALID_LOGIN)
        }
        setUser(me)
      })
      .catch(err => {
        sessionStorage.removeItem('token')
        setError(err.message)
      })
      .finally(() => setLoading(false))
  }

  function onLogin(response) {
    setError('')
    sessionStorage.setItem('token', response.credential)
    loadUser(role)
  }

  function changeRole(value) {
    setRole(value)
    setError('')
  }

  function logout() {
    googleLogout()
    sessionStorage.removeItem('token')
    setUser(null)
  }

  if (loading) return <p className="container">Loading...</p>

  if (!user) {
    return (
      <Login
        role={role}
        onRoleChange={changeRole}
        onSuccess={onLogin}
        onError={() => setError('Google sign-in failed, please try again')}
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