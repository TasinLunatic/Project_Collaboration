import http from './http'

export default {
  register: (payload) => http.post('/auth/register', payload).then((r) => r.data),
  login: (payload) => http.post('/auth/login', payload).then((r) => r.data),
  logout: () => http.post('/auth/logout').then((r) => r.data),
  me: () => http.get('/auth/me').then((r) => r.data),
  updateProfile: (payload) => http.put('/users/me', payload).then((r) => r.data),
  changePassword: (payload) => http.put('/users/me/password', payload).then((r) => r.data),
  searchUsers: (q) => http.get('/users/search', { params: { q } }).then((r) => r.data)
}
