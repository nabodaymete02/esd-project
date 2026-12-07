import { useEffect, useState } from 'react'
import { api } from '../api'
import Seats from '../components/Seats'

export default function AdminCourses() {
  const [courses, setCourses] = useState([])
  const [current, setCurrent] = useState(null)
  const [students, setStudents] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    api('/courses').then(setCourses).catch(err => setError(err.message))
  }, [])

  async function showStudents(course) {
    setError('')
    try {
      setStudents(await api('/admin/courses/' + course.id + '/students'))
      setCurrent(course)
    } catch (err) {
      setError(err.message)
    }
  }

  const enrolments = courses.reduce((sum, c) => sum + c.enrolled, 0)
  const openSeats = courses.reduce((sum, c) => sum + Math.max(0, c.capacity - c.enrolled), 0)

  return (
    <>
      <h1 className="page-title">
        Courses &amp; <em>enrolments</em>
      </h1>
      <p className="lead">See how full each course is and who has selected it.</p>

      <div className="stats">
        <div className="stat">
          <span>Courses</span>
          <strong>{courses.length}</strong>
        </div>
        <div className="stat">
          <span>Total enrolments</span>
          <strong>{enrolments}</strong>
        </div>
        <div className="stat">
          <span>Available seats</span>
          <strong>{openSeats}</strong>
        </div>
      </div>

      {error && <p className="error" role="alert">{error}</p>}

      <section className="card">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Code</th>
                <th>Course</th>
                <th>Professor</th>
                <th>Prerequisites</th>
                <th>Enrolled</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {courses.map(course => (
                <tr key={course.id} className={current?.id === course.id ? 'selected' : ''}>
                  <td className="code">{course.code}</td>
                  <td>{course.name}</td>
                  <td>{course.faculty}</td>
                  <td>
                    {course.prerequisites.length
                      ? course.prerequisites.map(p => <span key={p.id} className="badge">{p.code}</span>)
                      : '-'}
                  </td>
                  <td><Seats enrolled={course.enrolled} capacity={course.capacity} /></td>
                  <td><button onClick={() => showStudents(course)}>View students</button></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {current && (
        // scrolls the list into view when a course is picked
        <section className="card" key={current.id} ref={el => { el?.scrollIntoView({ behavior: 'smooth', block: 'nearest' }) }}>
          <div className="card-header">
            <strong>{current.code} - {current.name}</strong>
            <button onClick={() => setCurrent(null)}>Close</button>
          </div>
          {students.length === 0 ? (
            <p className="empty">No students have selected this course yet.</p>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Roll Number</th>
                    <th>Name</th>
                    <th>Email</th>
                  </tr>
                </thead>
                <tbody>
                  {students.map(s => (
                    <tr key={s.id}>
                      <td className="code">{s.rollNumber}</td>
                      <td>{s.name}</td>
                      <td>{s.email}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </>
  )
}
