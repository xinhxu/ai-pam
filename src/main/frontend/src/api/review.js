import api from './index'

export const reviewApi = {
  getLatest() {
    return api.get('/reviews/latest')
  },
  get(id) {
    return api.get(`/reviews/${id}`)
  },
  list() {
    return api.get('/reviews')
  },
  generate() {
    return api.post('/reviews/generate')
  }
}
