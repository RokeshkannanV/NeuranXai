export default function Filters({ filters, onChange, projects }) {
  function update(field, value) {
    onChange({ ...filters, [field]: value, page: 0 })
  }

  return (
    <div className="filters">
      <select value={filters.status} onChange={(e) => update('status', e.target.value)}>
        <option value="">All statuses</option>
        <option value="TODO">To do</option>
        <option value="DOING">Doing</option>
        <option value="DONE">Done</option>
      </select>

      <select value={filters.priority} onChange={(e) => update('priority', e.target.value)}>
        <option value="">All priorities</option>
        <option value="LOW">Low</option>
        <option value="MEDIUM">Medium</option>
        <option value="HIGH">High</option>
      </select>

      <select value={filters.projectId} onChange={(e) => update('projectId', e.target.value)}>
        <option value="">All projects</option>
        {projects.map((p) => (
          <option key={p.id} value={p.id}>{p.name}</option>
        ))}
      </select>

      <select value={filters.sortBy} onChange={(e) => update('sortBy', e.target.value)}>
        <option value="dueDate">Sort by due date</option>
        <option value="priority">Sort by priority</option>
        <option value="createdAt">Sort by created date</option>
        <option value="title">Sort by title</option>
        <option value="status">Sort by status</option>
      </select>

      <select value={filters.sortDir} onChange={(e) => update('sortDir', e.target.value)}>
        <option value="asc">Ascending</option>
        <option value="desc">Descending</option>
      </select>
    </div>
  )
}
