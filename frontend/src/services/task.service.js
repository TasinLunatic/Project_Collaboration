import http from './http'

export default {
  list: (projectId, params) =>
    http.get(`/projects/${projectId}/tasks`, { params }).then((r) => r.data),
  get: (id) => http.get(`/tasks/${id}`).then((r) => r.data),
  create: (projectId, payload) =>
    http.post(`/projects/${projectId}/tasks`, payload).then((r) => r.data),
  update: (id, payload) => http.put(`/tasks/${id}`, payload).then((r) => r.data),
  changeStatus: (id, status) => http.patch(`/tasks/${id}/status`, { status }).then((r) => r.data),
  remove: (id) => http.delete(`/tasks/${id}`).then((r) => r.data)
}
