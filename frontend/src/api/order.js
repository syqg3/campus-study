import request from './request'

export function createOrder(data) {
  return request.post('/orders', data)
}

export function pageMyOrders(params) {
  return request.get('/orders', { params })
}

export function cancelOrder(orderId) {
  return request.put(`/orders/${orderId}/cancel`)
}

export function confirmOrder(orderId) {
  return request.put(`/orders/${orderId}/confirm`)
}
