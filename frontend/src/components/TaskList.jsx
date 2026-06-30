const priorityClass = { LOW: 'low', MEDIUM: 'medium', HIGH: 'high' }

export default function TaskList({ tasks, onEdit, onDelete, onToggleDone }) {
  if (tasks.length === 0) {
    return <p className="empty-state">No tasks match the current filters.</p>
  }

  return (
    <table className="task-table">
      <thead>
        <tr>
          <th>Title</th>
          <th>Project</th>
          <th>Status</th>
          <th>Priority</th>
          <th>Due date</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        {tasks.map((task) => (
          <tr key={task.id} className={task.status === 'DONE' ? 'done-row' : ''}>
            <td>
              <strong>{task.title}</strong>
              {task.description && <div className="task-desc">{task.description}</div>}
            </td>
            <td>{task.projectName}</td>
            <td>{task.status}</td>
            <td><span className={`badge ${priorityClass[task.priority]}`}>{task.priority}</span></td>
            <td>{task.dueDate || '—'}</td>
            <td className="actions">
              <button onClick={() => onToggleDone(task)}>
                {task.status === 'DONE' ? 'Reopen' : 'Complete'}
              </button>
              <button onClick={() => onEdit(task)}>Edit</button>
              <button className="danger" onClick={() => onDelete(task)}>Delete</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}
