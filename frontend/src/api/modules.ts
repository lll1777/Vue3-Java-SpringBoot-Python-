import { request } from './index'

export const userApi = {
  login(data: { username: string; password: string }) {
    return request.post('/auth/login', data)
  },
  
  register(data: any) {
    return request.post('/auth/register', data)
  },
  
  getCurrentUser() {
    return request.get('/auth/me')
  },
  
  getAllUsers() {
    return request.get('/users')
  },
  
  getUserById(id: number) {
    return request.get(`/users/${id}`)
  },
  
  updateUser(id: number, data: any) {
    return request.put(`/users/${id}`, data)
  },
  
  getMaintenanceWorkers() {
    return request.get('/users/maintenance-workers')
  }
}

export const repairOrderApi = {
  create(data: any) {
    return request.post('/repair-orders', data)
  },
  
  getAll() {
    return request.get('/repair-orders')
  },
  
  getMySubmitted() {
    return request.get('/repair-orders/my-submitted')
  },
  
  getMyAssigned() {
    return request.get('/repair-orders/my-assigned')
  },
  
  getById(id: number) {
    return request.get(`/repair-orders/${id}`)
  },
  
  autoAssign(id: number) {
    return request.post(`/repair-orders/${id}/auto-assign`)
  },
  
  manualAssign(id: number, technicianId: number) {
    return request.post(`/repair-orders/${id}/manual-assign?technicianId=${technicianId}`)
  },
  
  startRepair(id: number) {
    return request.post(`/repair-orders/${id}/start`)
  },
  
  completeRepair(id: number, data?: any) {
    return request.post(`/repair-orders/${id}/complete`, data)
  },
  
  transfer(id: number, data: { targetTechnicianId: number; reason: string }) {
    return request.post(`/repair-orders/${id}/transfer`, data)
  },
  
  urge(id: number) {
    return request.post(`/repair-orders/${id}/urge`)
  },
  
  cancel(id: number) {
    return request.post(`/repair-orders/${id}/cancel`)
  },
  
  close(id: number) {
    return request.post(`/repair-orders/${id}/close`)
  },
  
  getStatusHistory(id: number) {
    return request.get(`/repair-orders/${id}/status-history`)
  },
  
  getTransferHistory(id: number) {
    return request.get(`/repair-orders/${id}/transfer-history`)
  }
}

export const evaluationApi = {
  create(data: any) {
    return request.post('/evaluations', data)
  },
  
  getByOrderId(orderId: number) {
    return request.get(`/evaluations/order/${orderId}`)
  },
  
  getMyEvaluations() {
    return request.get('/evaluations/my')
  },
  
  getAverageRating(technicianId?: number) {
    const params = technicianId ? `?technicianId=${technicianId}` : ''
    return request.get(`/evaluations/average-rating${params}`)
  }
}

export const assetApi = {
  create(data: any) {
    return request.post('/assets', data)
  },
  
  getAll() {
    return request.get('/assets')
  },
  
  getById(id: number) {
    return request.get(`/assets/${id}`)
  },
  
  update(id: number, data: any) {
    return request.put(`/assets/${id}`, data)
  },
  
  delete(id: number) {
    return request.delete(`/assets/${id}`)
  }
}

export const inventoryApi = {
  create(data: any) {
    return request.post('/inventory', data)
  },
  
  getAll() {
    return request.get('/inventory')
  },
  
  getLowStock() {
    return request.get('/inventory/low-stock')
  },
  
  getById(id: number) {
    return request.get(`/inventory/${id}`)
  },
  
  update(id: number, data: any) {
    return request.put(`/inventory/${id}`, data)
  },
  
  updateStock(id: number, quantityChange: number) {
    return request.put(`/inventory/${id}/stock?quantityChange=${quantityChange}`)
  },
  
  delete(id: number) {
    return request.delete(`/inventory/${id}`)
  }
}

export const faultCategoryApi = {
  getEnabled() {
    return request.get('/fault-categories/enabled')
  },
  
  getTop() {
    return request.get('/fault-categories/top')
  },
  
  recommend(keyword: string) {
    return request.get(`/fault-categories/recommend?keyword=${encodeURIComponent(keyword)}`)
  }
}

export const statisticsApi = {
  getDashboard() {
    return request.get('/statistics/dashboard')
  },
  
  getFaultCategories() {
    return request.get('/statistics/fault-categories')
  },
  
  getAssetCategories() {
    return request.get('/statistics/asset-categories')
  },
  
  getInventoryCategories() {
    return request.get('/statistics/inventory-categories')
  }
}

export const aiApi = {
  classifyFault(title: string, description?: string) {
    return request.post('/ai-api/fault/classify', { title, description })
  },
  
  recommendCategories(title: string, description?: string) {
    const desc = description ? `&description=${encodeURIComponent(description)}` : ''
    return request.get(`/ai-api/fault/recommend?title=${encodeURIComponent(title)}${desc}`)
  },
  
  extractKeywords(text: string) {
    return request.post('/ai-api/keyword/extract', { text })
  },
  
  analyzeDescription(text: string) {
    return request.post(`/ai-api/keyword/analyze?text=${encodeURIComponent(text)}`)
  },
  
  predictAsset(data: any) {
    return request.post('/ai-api/asset/predict', data)
  }
}

export const roomApi = {
  getAll() {
    return request.get('/rooms')
  },
  
  getById(id: number) {
    return request.get(`/rooms/${id}`)
  },
  
  getBuildings() {
    return request.get('/rooms/buildings')
  },
  
  getFloors(building: string) {
    return request.get(`/rooms/floors?building=${encodeURIComponent(building)}`)
  },
  
  getRooms(building: string, floor: string) {
    return request.get(`/rooms/list?building=${encodeURIComponent(building)}&floor=${encodeURIComponent(floor)}`)
  },
  
  create(data: any) {
    return request.post('/rooms', data)
  },
  
  update(id: number, data: any) {
    return request.put(`/rooms/${id}`, data)
  },
  
  delete(id: number) {
    return request.delete(`/rooms/${id}`)
  }
}

export const workTypeApi = {
  getAll() {
    return request.get('/work-types')
  },
  
  getEnabled() {
    return request.get('/work-types/enabled')
  },
  
  getById(id: number) {
    return request.get(`/work-types/${id}`)
  },
  
  getByTechnician(technicianId: number) {
    return request.get(`/work-types/technician/${technicianId}`)
  }
}
