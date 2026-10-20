import request from './request'

export function pagePosts(params) {
  return request.get('/community/posts', { params })
}

export function publishPost(data) {
  return request.post('/community/posts', data)
}
