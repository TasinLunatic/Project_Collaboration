import http from './http'

export default {
  list: (projectId, category) =>
    http
      .get(`/projects/${projectId}/documents`, { params: category ? { category } : {} })
      .then((r) => r.data),

  get: (id) => http.get(`/documents/${id}`).then((r) => r.data),

  /** Multipart upload — the browser sets the boundary; never set Content-Type manually. */
  upload: (projectId, { file, category, description }) => {
    const form = new FormData()
    form.append('file', file)
    if (category) form.append('category', category)
    if (description) form.append('description', description)
    return http.post(`/projects/${projectId}/documents`, form).then((r) => r.data)
  },

  /** Returns the axios response (blob) so the caller can read headers + data. */
  download: (id) => http.get(`/documents/${id}/download`, { responseType: 'blob' }),

  remove: (id) => http.delete(`/documents/${id}`).then((r) => r.data),

  feedbackList: (id) => http.get(`/documents/${id}/feedback`).then((r) => r.data),

  addFeedback: (id, comment) =>
    http.post(`/documents/${id}/feedback`, { comment }).then((r) => r.data)
}
