import { useEffect, useState } from 'react'
import { api } from '../api'
import Seats from '../components/Seats'

const MIN = 4
const MAX = 6

export default function CourseSelection() {
  const [courses, setCourses] = useState([])
  const [selected, setSelected] = useState([])
  const [saved, setSaved] = useState([])
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  useEffect(() => {
    load()
  }, [])

  async function load() {
    try {
      const [allCourses, mine] = await Promise.all([api('/courses'), api('/registrations/me')])
      setCourses(allCourses)
      setSelected(mine)
      setSaved(mine)
    } catch (err) {
      setError(err.message)
    }
  }

  function prereqsMet(course, list) {
    return course.prerequisites.every(p => list.includes(p.id))
  }

  function isFull(course) {
    return course.enrolled >= course.capacity && !saved.includes(course.id)
  }

  function toggle(course) {
    setMessage('')
    setError('')
    if (selected.includes(course.id)) {
      // removing a course also removes the courses that need it
      let list = selected.filter(id => id !== course.id)
      let changed = true
      while (changed) {
        const next = list.filter(id => prereqsMet(courses.find(c => c.id === id), list))
        changed = next.length !== list.length
        list = next
      }
      setSelected(list)
    } else {
      setSelected([...selected, course.id])
    }
  }

  async function save() {
    setMessage('')
    setError('')
    try {
      const ids = await api('/registrations/me', {
        method: 'PUT',
        body: JSON.stringify({ courseIds: selected })
      })
      setMessage('Your courses have been saved')
      setSaved(ids)
      setSelected(ids)
      setCourses(await api('/courses'))
    } catch (err) {
      setError(err.message)
    }
  }

  const totalCredits = courses
    .filter(c => selected.includes(c.id))
    .reduce((sum, c) => sum + c.credits, 0)

  const unsaved = selected.length !== saved.length || selected.some(id => !saved.includes(id))

  return (
    <>
      <h1 className="page-title">
        Choose your <em>courses</em>
      </h1>

      <div className="stats">
        <div className="stat">
          <span>Selected courses</span>
          <strong>
            {selected.length}
          </strong>
        </div>
        <div className="stat">
          <span>Total credits</span>
          <strong>{totalCredits}</strong>
        </div>
        <div className="stat">
          <span>Saved courses</span>
          <strong>{saved.length}</strong>
        </div>
      </div>

      {message && <p className="success" role="status">{message}</p>}
      {error && <p className="error" role="alert">{error}</p>}

      <section className="card">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th></th>
                <th>Code</th>
                <th>Course</th>
                <th>Professor</th>
                <th>Credits</th>
                <th>Prerequisites</th>
                <th>Seats</th>
              </tr>
            </thead>
            <tbody>
              {courses.map(course => {
                const checked = selected.includes(course.id)
                const disabled = !checked && (
                  !prereqsMet(course, selected) || selected.length >= MAX || isFull(course)
                )
                return (
                  <tr key={course.id} className={checked ? 'selected' : disabled ? 'disabled' : ''}>
                    <td>
                      <input
                        type="checkbox"
                        aria-label={'Select ' + course.code}
                        checked={checked}
                        disabled={disabled}
                        onChange={() => toggle(course)}
                      />
                    </td>
                    <td className="code">{course.code}</td>
                    <td>{course.name}</td>
                    <td>{course.faculty}</td>
                    <td>{course.credits}</td>
                    <td>
                      {course.prerequisites.length
                        ? course.prerequisites.map(p => (
                          <span key={p.id} className={selected.includes(p.id) ? 'badge ok' : 'badge'}>{p.code}</span>
                        ))
                        : '-'}
                    </td>
                    <td>
                      {isFull(course)
                        ? <span className="badge full">Full</span>
                        : <Seats enrolled={course.enrolled} capacity={course.capacity} />}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
        <div className="card-footer">
          <button className="primary" onClick={save} disabled={!unsaved}>Save</button>
        </div>
      </section>
    </>
  )
}
