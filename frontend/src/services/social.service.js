import http from './http'

/** Lists the social providers enabled on the backend (public endpoint). */
export default {
  providers: () => http.get('/auth/social-providers').then((r) => r.data)
}
