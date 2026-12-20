import http from './http'

export default {
  list: () => http.get('/projects').then((r) => r.data),
  get: (id) => http.get(`/projects/${id}`).then((r) => r.data),
  create: (payload) => http.post('/projects', payload).then((r) => r.data),
  update: (id, payload) => http.put(`/projects/${id}`, payload).then((r) => r.data),
  remove: (id) => http.delete(`/projects/${id}`).then((r) => r.data),

  members: (id) => http.get(`/projects/${id}/members`).then((r) => r.data),
  addMember: (id, payload) =>
    http.post(`/projects/${id}/members`, payload).then((r) => r.data),
  updateMemberRole: (id, membershipId, payload) =>
    http.put(`/projects/${id}/members/${membershipId}`, payload).then((r) => r.data),
  removeMember: (id, membershipId) =>
    http.delete(`/projects/${id}/members/${membershipId}`).then((r) => r.data)
}
