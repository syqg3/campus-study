import request from './request'

export function askAi(data) {
  return request.post('/ai/ask', data)
}

export function getAiHistory(params) {
  return request.get('/ai/history', { params })
}

export function sendFeedback(chatId, feedback) {
  return request.post(`/ai/${chatId}/feedback`, null, { params: { feedback } })
}
