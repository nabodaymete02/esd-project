import GoogleLoginBox from '../auth/GoogleLoginBox'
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

export default function Login({ role, onRoleChange }) {
  return (
    <div className="login-page">
      <div className="login-wrap">
        <h1 className="page-title">
          Course <em>selection</em>
        </h1>
        <p className="lead">Sign in with your institute Google account to choose or review your courses.</p>
      <main className="login-card">
        <p className="login-label" id="role-label">Sign in as</p>
        <div className="role-options" role="radiogroup" aria-labelledby="role-label">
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

        <div className="login-options">
          <GoogleLoginBox role={role} />
        </div>
      </main>
      </div>
    </div>
  )
}
