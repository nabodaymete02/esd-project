export default function Seats({ enrolled, capacity }) {
  const percent = capacity > 0 ? Math.min(100, (enrolled / capacity) * 100) : 0
  return (
    <div className="seats">
      <div className="meter">
        <div style={{ width: percent + '%' }} />
      </div>
      {enrolled}/{capacity}
    </div>
  )
}
