import { useEffect, useState } from 'react'

const empty = { title: '', description: '', status: 'TODO', priority: 'MEDIUM', dueDate: '', projectId: '' }

export default function TaskForm({ projects, editingTask, onSubmit, onCancel }) {
  const [form, setForm] = useState(empty)

  useEffect(() => {
    if (editingTask) {
      setForm({
        title: editingTask.title || '',
        description: editingTask.description || '',
        status: editingTask.status || 'TODO',
        priority: editingTask.priority || 'MEDIUM',
        dueDate: editingTask.dueDate || '',
        projectId: editingTask.projectId || ''
      })
    } else {
      setForm({ ...empty, projectId: projects[0]?.id ?? '' })
    }
  }, [editingTask, projects])

  function handleChange(field, value) {
    setForm((f) => ({ ...f, [field]: value }))
  }

  function handleSubmit(e) {
    e.preventDefault()
    onSubmit({
      ...form,
      projectId: form.projectId ? Number(form.projectId) : null,
      dueDate: form.dueDate || null
    })
  }

  return (
    <form className="task-form" onSubmit={handleSubmit}>
      <h3>{editingTask ? 'Edit task' : 'New task'}</h3>

      <label>
        Title
        <input
          value={form.title}
          onChange={(e) => handleChange('title', e.target.value)}
          maxLength={200}
          required
        />
      </label>

      <label>
        Description
        <textarea
          value={form.description}
          onChange={(e) => handleChange('description', e.target.value)}
          maxLength={2000}
          rows={3}
        />
      </label>

      <div className="form-row">
        <label>
          Status
          <select value={form.status} onChange={(e) => handleChange('status', e.target.value)}>
            <option value="TODO">To do</option>
            <option value="DOING">Doing</option>
            <option value="DONE">Done</option>
          </select>
        </label>

        <label>
          Priority
          <select value={form.priority} onChange={(e) => handleChange('priority', e.target.value)}>
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
          </select>
        </label>
      </div>

      <div className="form-row">
        <label>
          Due date
          <input type="date" value={form.dueDate} onChange={(e) => handleChange('dueDate', e.target.value)} />
        </label>

        <label>
          Project
          <select
            value={form.projectId}
            onChange={(e) => handleChange('projectId', e.target.value)}
            required
          >
            <option value="" disabled>Select a project</option>
            {projects.map((p) => (
              <option key={p.id} value={p.id}>{p.name}</option>
            ))}
          </select>
        </label>
      </div>

      <div className="form-actions">
        <button type="submit">{editingTask ? 'Save changes' : 'Create task'}</button>
        {editingTask && <button type="button" onClick={onCancel}>Cancel</button>}
      </div>
    </form>
  )
}
