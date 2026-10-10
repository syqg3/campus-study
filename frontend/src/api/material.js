import request from './request'

export function pageMaterials(params) {
  return request.get('/materials', { params })
}

export function getMaterial(materialId) {
  return request.get(`/materials/${materialId}`)
}

export function publishMaterial(data) {
  return request.post('/materials', data)
}

export function uploadImage(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/files/upload', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  })
}
