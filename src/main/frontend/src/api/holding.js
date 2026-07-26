import api from './index'

export const holdingApi = {
  list() {
    return api.get('/holdings')
  },
  get(id) {
    return api.get(`/holdings/${id}`)
  },
  create(data) {
    return api.post('/holdings', data)
  },
  update(id, data) {
    return api.put(`/holdings/${id}`, data)
  },
  delete(id) {
    return api.delete(`/holdings/${id}`)
  }
}
