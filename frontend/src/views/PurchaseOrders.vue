<template>
  <div>
    <div style="display: flex; justify-content: space-between; margin-bottom: 24px;">
      <h2 style="margin: 0;">采购管理</h2>
      <a-space>
        <a-button type="primary" @click="showCreateModal = true">
          <PlusOutlined /> 创建采购单
        </a-button>
        <a-button @click="refreshData">
          <ReloadOutlined /> 刷新
        </a-button>
      </a-space>
    </div>

    <a-tabs v-model:activeKey="activeTab">
      <a-tab-pane key="all" tab="全部采购单">
        <a-table :dataSource="purchaseOrders" :columns="columns" :loading="loading" row-key="id">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'status'">
              <a-tag :color="getStatusColor(record.status)">
                {{ getStatusName(record.status) }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'timeout'">
              <a-tag v-if="record.timeout || isTimeout(record)" color="red">超时</a-tag>
              <span v-else>-</span>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-space>
                <a-button size="small" type="primary" 
                  v-if="record.status !== 'ARRIVED' && record.status !== 'CANCELLED'" 
                  @click="confirmArrival(record)">确认到货</a-button>
                <a-button size="small" danger 
                  v-if="record.status !== 'ARRIVED' && record.status !== 'CANCELLED'" 
                  @click="cancelOrder(record)">取消</a-button>
              </a-space>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
      <a-tab-pane key="pending" tab="待处理">
        <a-table :dataSource="pendingOrders" :columns="columns" :loading="loading" row-key="id">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'status'">
              <a-tag :color="getStatusColor(record.status)">
                {{ getStatusName(record.status) }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'timeout'">
              <a-tag v-if="record.timeout || isTimeout(record)" color="red">超时</a-tag>
              <span v-else>-</span>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-space>
                <a-button size="small" type="primary" @click="confirmArrival(record)">确认到货</a-button>
                <a-button size="small" danger @click="cancelOrder(record)">取消</a-button>
              </a-space>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
      <a-tab-pane key="timeout" tab="超时采购">
        <a-table :dataSource="timeoutOrders" :columns="columns" :loading="loading" row-key="id">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'status'">
              <a-tag :color="getStatusColor(record.status)">
                {{ getStatusName(record.status) }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'timeout'">
              <a-tag color="red">超时</a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button size="small" type="primary" @click="confirmArrival(record)">确认到货</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
    </a-tabs>

    <a-modal v-model:open="showCreateModal" title="创建采购单" @ok="createPurchaseOrder">
      <a-form :model="newPurchaseOrder" layout="vertical">
        <a-form-item label="选择备件" required>
          <a-select v-model="newPurchaseOrder.sparePartId" placeholder="请选择需要采购的备件">
            <a-select-option v-for="part in spareParts" :key="part.id" :value="part.id">
              {{ part.name }} ({{ part.code }}) - 当前库存: {{ part.quantity }}
            </a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="采购数量" required>
          <a-input-number v-model:value="newPurchaseOrder.quantity" :min="1" style="width: 100%;" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script>
import { ref, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, ReloadOutlined } from '@ant-design/icons-vue'
import { useAppStore } from '../stores/app'
import api from '../api'

export default {
  name: 'PurchaseOrders',
  components: { PlusOutlined, ReloadOutlined },
  setup() {
    const store = useAppStore()
    const loading = ref(false)
    const showCreateModal = ref(false)
    const activeTab = ref('all')

    const newPurchaseOrder = ref({
      sparePartId: '',
      quantity: 1
    })

    const columns = [
      { title: '采购单号', dataIndex: 'id', key: 'id' },
      { title: '备件ID', dataIndex: 'sparePartId', key: 'sparePartId' },
      { title: '采购数量', dataIndex: 'quantity', key: 'quantity' },
      { title: '状态', key: 'status' },
      { title: '超时', key: 'timeout' },
      { title: '创建时间', dataIndex: 'createTime', key: 'createTime' },
      { title: '操作', key: 'action', width: 200 }
    ]

    const purchaseOrders = computed(() => store.purchaseOrders)
    const spareParts = computed(() => store.spareParts)

    const pendingOrders = computed(() => {
      return purchaseOrders.value.filter(po => 
        po.status === 'PENDING' || po.status === 'PURCHASING'
      )
    })

    const timeoutOrders = computed(() => {
      return purchaseOrders.value.filter(po => 
        (po.timeout || isTimeout(po)) && po.status !== 'ARRIVED' && po.status !== 'CANCELLED'
      )
    })

    const getStatusColor = (status) => {
      const colors = {
        'PENDING': 'orange',
        'PURCHASING': 'blue',
        'ARRIVED': 'green',
        'CANCELLED': 'gray'
      }
      return colors[status] || 'default'
    }

    const getStatusName = (status) => {
      const names = {
        'PENDING': '待采购',
        'PURCHASING': '采购中',
        'ARRIVED': '已到货',
        'CANCELLED': '已取消'
      }
      return names[status] || status
    }

    const isTimeout = (record) => {
      if (!record.createTime) return false
      const createTime = new Date(record.createTime)
      const now = new Date()
      const hours = (now - createTime) / (1000 * 60 * 60)
      return hours > 48
    }

    const refreshData = () => {
      store.fetchPurchaseOrders()
      store.fetchSpareParts()
    }

    const createPurchaseOrder = async () => {
      try {
        await api.purchaseOrders.create(newPurchaseOrder.value)
        message.success('采购单创建成功')
        showCreateModal.value = false
        newPurchaseOrder.value = {
          sparePartId: '',
          quantity: 1
        }
        store.fetchPurchaseOrders()
        store.fetchStats()
      } catch (error) {
        message.error('创建失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const confirmArrival = async (record) => {
      try {
        await api.purchaseOrders.confirmArrival(record.id)
        message.success('已确认到货')
        store.fetchPurchaseOrders()
        store.fetchSpareParts()
        store.fetchWorkOrders()
        store.fetchStats()
      } catch (error) {
        message.error('操作失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const cancelOrder = async (record) => {
      try {
        await api.purchaseOrders.cancel(record.id)
        message.success('采购单已取消')
        store.fetchPurchaseOrders()
        store.fetchStats()
      } catch (error) {
        message.error('操作失败: ' + (error.response?.data?.message || error.message))
      }
    }

    onMounted(() => {
      store.fetchPurchaseOrders()
      store.fetchSpareParts()
    })

    return {
      loading,
      purchaseOrders,
      spareParts,
      pendingOrders,
      timeoutOrders,
      columns,
      showCreateModal,
      newPurchaseOrder,
      activeTab,
      getStatusColor,
      getStatusName,
      isTimeout,
      refreshData,
      createPurchaseOrder,
      confirmArrival,
      cancelOrder
    }
  }
}
</script>
