import axios from 'axios'

const baseURL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

export const api = axios.create({ baseURL })

export async function fetchTasks({ status, priority, projectId, page = 0, size = 10, sortBy = 'dueDate', sortDir = 'asc' }) {
  const params = { page, size, sortBy, sortDir }
  if (status) params.status = status
  if (priority) params.priority = priority
  if (projectId) params.projectId = projectId
  const res = await api.get('/tasks', { params })
  return res.data
}

export async function createTask(payload) {
  const res = await api.post('/tasks', payload)
  return res.data
}

export async function updateTask(id, payload) {
  const res = await api.put(`/tasks/${id}`, payload)
  return res.data
}

export async function updateTaskStatus(id, status) {
  const res = await api.patch(`/tasks/${id}/status`, { status })
  return res.data
}

export async function deleteTask(id) {
  await api.delete(`/tasks/${id}`)
}

export async function fetchProjects() {
  const res = await api.get('/projects')
  return res.data
}

export function extractErrorMessage(error) {
  const data = error?.response?.data
  if (!data) return error.message || 'Something went wrong'
  if (data.details && data.details.length) return data.details.join(', ')
  return data.message || 'Something went wrong'
}
