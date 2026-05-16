import { createRouter, createWebHistory } from 'vue-router'
import Dashboard from '../views/Dashboard.vue'
import WorkOrders from '../views/WorkOrders.vue'
import SpareParts from '../views/SpareParts.vue'
import PurchaseOrders from '../views/PurchaseOrders.vue'
import Alerts from '../views/Alerts.vue'

const routes = [
  {
    path: '/',
    name: 'Dashboard',
    component: Dashboard
  },
  {
    path: '/work-orders',
    name: 'WorkOrders',
    component: WorkOrders
  },
  {
    path: '/spare-parts',
    name: 'SpareParts',
    component: SpareParts
  },
  {
    path: '/purchase-orders',
    name: 'PurchaseOrders',
    component: PurchaseOrders
  },
  {
    path: '/alerts',
    name: 'Alerts',
    component: Alerts
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
