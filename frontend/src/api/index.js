import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8002/api',
  timeout: 10000
})

export default {
  spareParts: {
    getAll: () => api.get('/spare-parts'),
    getById: (id) => api.get(`/spare-parts/${id}`),
    create: (data) => api.post('/spare-parts', data),
    update: (id, data) => api.put(`/spare-parts/${id}`, data),
    delete: (id) => api.delete(`/spare-parts/${id}`),
    stockIn: (id, quantity) => api.post(`/spare-parts/${id}/stock-in`, { quantity }),
    getLowStock: () => api.get('/spare-parts/low-stock'),
    getSubstitutes: (id) => api.get(`/spare-parts/${id}/substitutes`)
  },

  workOrders: {
    getAll: () => api.get('/work-orders'),
    getById: (id) => api.get(`/work-orders/${id}`),
    create: (data) => api.post('/work-orders', data),
    update: (id, data) => api.put(`/work-orders/${id}`, data),
    cancel: (id) => api.put(`/work-orders/${id}/cancel`),
    complete: (id) => api.put(`/work-orders/${id}/complete`),
    start: (id) => api.put(`/work-orders/${id}/start`),
    preempt: (id) => api.put(`/work-orders/${id}/preempt`),
    getBacklog: () => api.get('/work-orders/backlog'),
    getRecommendation: (sparePartId, quantity) => 
      api.get('/work-orders/recommendation', { params: { sparePartId, quantity } })
  },

  purchaseOrders: {
    getAll: () => api.get('/purchase-orders'),
    getById: (id) => api.get(`/purchase-orders/${id}`),
    create: (data) => api.post('/purchase-orders', data),
    updateStatus: (id, status) => api.put(`/purchase-orders/${id}/status`, { status }),
    confirmArrival: (id) => api.post(`/purchase-orders/${id}/arrival`),
    cancel: (id) => api.post(`/purchase-orders/${id}/cancel`),
    getPending: () => api.get('/purchase-orders/pending'),
    getTimeout: () => api.get('/purchase-orders/timeout')
  },

  dashboard: {
    getStats: () => api.get('/dashboard/stats'),
    getAlerts: () => api.get('/dashboard/alerts'),
    getAlertsByType: (type) => api.get(`/dashboard/alerts/${type}`),
    resolveAlert: (id) => api.put(`/dashboard/alerts/${id}/resolve`),
    getLowStockReport: () => api.get('/dashboard/reports/low-stock'),
    getBacklogReport: () => api.get('/dashboard/reports/backlog'),
    getPurchaseTimeoutReport: () => api.get('/dashboard/reports/purchase-timeout')
  }
}
