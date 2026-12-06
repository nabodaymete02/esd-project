import { GoogleLogin } from '@react-oauth/google'
import './Login.css'

const ROLES = {
  STUDENT: {
    label: 'Student',
    icon: (
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="M22 9 12 4 2 9l10 5 10-5Z" />
        <path d="M6 11.5V16c0 1.5 2.7 3 6 3s6-1.5 6-3v-4.5M22 9v6" />
      </svg>
    )
  },
  ADMIN: {
    label: 'Admin',
    icon: (
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="M12 3 4 6v5c0 5 3.4 8.5 8 10 4.6-1.5 8-5 8-10V6l-8-3Z" />
        <path d="m9 12 2 2 4-4" />
      </svg>
    )
  }
}

export default function Login({ role, onRoleChange, onLogin, error }) {
  return (
    <div className="login-page">
      <main className="login-card">
        <div className="role-options" role="radiogroup" aria-label="Role">
          {Object.entries(ROLES).map(([key, item]) => (
            <label key={key} className={role === key ? 'role-option active' : 'role-option'}>
              <input
                type="radio"
                name="role"
                value={key}
                checked={role === key}
                onChange={() => onRoleChange(key)}
              />
              {item.icon}
              <strong>{item.label}</strong>
            </label>
          ))}
        </div>

         <div className="google-button">
          <button type="button" className="google-btn" onClick={onLogin}>
            <svg viewBox="0 0 48 48" aria-hidden="true">
              <path fill="#EA4335" d="M24 9.5c3.5 0 6.6 1.2 9.1 3.6l6.8-6.8C35.9 2.4 30.4 0 24 0 14.6 0 6.5 5.4 2.6 13.2l7.9 6.1C12.4 13.6 17.7 9.5 24 9.5z"/>
              <path fill="#4285F4" d="M46.5 24.5c0-1.6-.1-3.1-.4-4.5H24v9h12.7c-.6 3-2.3 5.5-4.8 7.2l7.6 5.9c4.4-4.1 7-10.1 7-17.6z"/>
              <path fill="#FBBC05" d="M10.5 28.7c-.5-1.4-.8-3-.8-4.7s.3-3.2.8-4.7l-7.9-6.1C.9 16.4 0 20.1 0 24s.9 7.6 2.6 10.8l7.9-6.1z"/>
              <path fill="#34A853" d="M24 48c6.5 0 11.9-2.1 15.9-5.8l-7.6-5.9c-2.1 1.4-4.9 2.3-8.3 2.3-6.3 0-11.6-4.1-13.5-9.8l-7.9 6.1C6.5 42.6 14.6 48 24 48z"/>
            </svg>
            Sign in with Google
          </button>
        </div>

        {error && <p className="login-error" role="alert">{error}</p>}
      </main>
    </div>
  )
}
