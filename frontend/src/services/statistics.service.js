import http from './http'

export default {
  dashboard: () => http.get('/dashboard/statistics').then((r) => r.data),
  project: (id) => http.get(`/projects/${id}/statistics`).then((r) => r.data),
  taskStatus: (id) => http.get(`/projects/${id}/statistics/task-status`).then((r) => r.data),
  memberWorkload: (id) =>
    http.get(`/projects/${id}/statistics/member-workload`).then((r) => r.data)
}
