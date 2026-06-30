import { useEffect, useState, useCallback } from 'react'
import Filters from './components/Filters.jsx'
import TaskForm from './components/TaskForm.jsx'
import TaskList from './components/TaskList.jsx'
import Pagination from './components/Pagination.jsx'
import {
  fetchTasks, createTask, updateTask, updateTaskStatus, deleteTask, fetchProjects, extractErrorMessage
} from './api/client.js'

const defaultFilters = { status: '', priority: '', projectId: '', page: 0, size: 5, sortBy: 'dueDate', sortDir: 'asc' }

export default function App() {
  const [filters, setFilters] = useState(defaultFilters)
  const [pageData, setPageData] = useState({ content: [], totalPages: 0 })
  const [projects, setProjects] = useState([])
  const [editingTask, setEditingTask] = useState(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  const loadTasks = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const data = await fetchTasks(filters)
      setPageData(data)
    } catch (err) {
      setError(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [filters])

  useEffect(() => {
    fetchProjects().then(setProjects).catch((err) => setError(extractErrorMessage(err)))
  }, [])

  useEffect(() => {
    loadTasks()
  }, [loadTasks])

  async function handleCreateOrUpdate(payload) {
    setError('')
    try {
      if (editingTask) {
        await updateTask(editingTask.id, payload)
        setEditingTask(null)
      } else {
        await createTask(payload)
      }
      loadTasks()
    } catch (err) {
      setError(extractErrorMessage(err))
    }
  }

  async function handleDelete(task) {
    if (!window.confirm(`Delete "${task.title}"?`)) return
    setError('')
    try {
      await deleteTask(task.id)
      loadTasks()
    } catch (err) {
      setError(extractErrorMessage(err))
    }
  }

  async function handleToggleDone(task) {
    setError('')
    try {
      await updateTaskStatus(task.id, task.status === 'DONE' ? 'TODO' : 'DONE')
      loadTasks()
    } catch (err) {
      setError(extractErrorMessage(err))
    }
  }

  return (
    <div className="app">
      <header>
        <h1>Task Tracker</h1>
      </header>

      {error && <div className="error-banner">{error}</div>}

      <div className="layout">
        <aside>
          <TaskForm
            projects={projects}
            editingTask={editingTask}
            onSubmit={handleCreateOrUpdate}
            onCancel={() => setEditingTask(null)}
          />
        </aside>

        <main>
          <Filters filters={filters} onChange={setFilters} projects={projects} />

          {loading ? (
            <p>Loading…</p>
          ) : (
            <>
              <TaskList
                tasks={pageData.content}
                onEdit={setEditingTask}
                onDelete={handleDelete}
                onToggleDone={handleToggleDone}
              />
              <Pagination
                page={pageData.page ?? 0}
                totalPages={pageData.totalPages ?? 0}
                onPageChange={(page) => setFilters((f) => ({ ...f, page }))}
              />
            </>
          )}
        </main>
      </div>
    </div>
  )
}
