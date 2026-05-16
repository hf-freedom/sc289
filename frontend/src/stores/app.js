import { defineStore } from 'pinia'
import api from '../api'

export const useAppStore = defineStore('app', {
  state: () => ({
    spareParts: [],
    workOrders: [],
    purchaseOrders: [],
    alerts: [],
    stats: {},
    loading: false
  }),

  actions: {
    async fetchSpareParts() {
      this.loading = true
      try {
        const response = await api.spareParts.getAll()
        this.spareParts = response.data
      } finally {
        this.loading = false
      }
    },

    async fetchWorkOrders() {
      this.loading = true
      try {
        const response = await api.workOrders.getAll()
        this.workOrders = response.data
      } finally {
        this.loading = false
      }
    },

    async fetchPurchaseOrders() {
      this.loading = true
      try {
        const response = await api.purchaseOrders.getAll()
        this.purchaseOrders = response.data
      } finally {
        this.loading = false
      }
    },

    async fetchAlerts() {
      try {
        const response = await api.dashboard.getAlerts()
        this.alerts = response.data
      } catch (error) {
        console.error('Failed to fetch alerts:', error)
      }
    },

    async fetchStats() {
      try {
        const response = await api.dashboard.getStats()
        this.stats = response.data
      } catch (error) {
        console.error('Failed to fetch stats:', error)
      }
    },

    async refreshAll() {
      await Promise.all([
        this.fetchSpareParts(),
        this.fetchWorkOrders(),
        this.fetchPurchaseOrders(),
        this.fetchAlerts(),
        this.fetchStats()
      ])
    }
  }
})
