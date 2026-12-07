import { useState } from 'react'
import { useAuth } from './auth/AuthContext'
import GoogleCallback from './auth/GoogleCallback'
import { CALLBACK_PATH } from './auth/googleRedirect'
import Login from './pages/Login'
import CourseSelection from './pages/CourseSelection'
import AdminCourses from './pages/AdminCourses'

export default function App() {
  const { user, logout } = useAuth()
  const [role, setRole] = useState('STUDENT')

  if (window.location.pathname === CALLBACK_PATH) return <GoogleCallback />
  if (!user) return <Login role={role} onRoleChange={setRole} />

  return (
    <>
      <header className="topbar">
        <div className="topbar-inner">
          <span className="brand">Academic <span>ERP</span></span>
          <span className="user-name">{user.name}</span>
          <span className="badge">{user.role === 'ADMIN' ? 'Admin' : 'Student'}</span>
          <button onClick={logout}>Logout</button>
        </div>
      </header>
      <main className="container">
        {user.role === 'ADMIN' ? <AdminCourses /> : <CourseSelection />}
      </main>
    </>
  )
}
