<template>
  <div>
    <div style="display: flex; justify-content: space-between; margin-bottom: 24px;">
      <h2 style="margin: 0;">工单管理</h2>
      <a-button type="primary" @click="showCreateModal = true">
        <PlusOutlined /> 创建工单
      </a-button>
    </div>

    <a-table :dataSource="workOrders" :columns="columns" :loading="loading" row-key="id">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'priority'">
          <a-tag :color="record.priority === 'URGENT' ? 'red' : 'blue'">
            {{ record.priority === 'URGENT' ? '紧急' : '普通' }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'status'">
          <a-tag :color="getStatusColor(record.status)">
            {{ getStatusName(record.status) }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'spareStatus'">
          <a-tag :color="getSpareStatusColor(record)">
            {{ getSpareStatusText(record) }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a-button size="small" @click="viewDetails(record)">详情</a-button>
            <a-button size="small" type="primary" 
              v-if="record.status === 'PENDING'" 
              @click="startOrder(record)">开始</a-button>
            <a-button size="small" type="primary" 
              v-if="record.status === 'IN_PROGRESS'" 
              @click="completeOrder(record)">完成</a-button>
            <a-button size="small" danger 
              v-if="record.status !== 'COMPLETED' && record.status !== 'CANCELLED'" 
              @click="cancelOrder(record)">取消</a-button>
            <a-button size="small" 
              v-if="record.priority === 'URGENT' && record.status === 'PENDING'" 
              @click="preemptOrder(record)">抢占备件</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="showCreateModal" title="创建维修工单" width="700px" @ok="createOrder">
      <a-form :model="newOrder" layout="vertical">
        <a-form-item label="工单标题" required>
          <a-input v-model="newOrder.title" placeholder="请输入工单标题" />
        </a-form-item>
        <a-form-item label="工单描述">
          <a-textarea v-model="newOrder.description" placeholder="请输入工单描述" :rows="3" />
        </a-form-item>
        <a-form-item label="优先级" required>
          <a-radio-group v-model="newOrder.priority">
            <a-radio value="NORMAL">普通</a-radio>
            <a-radio value="URGENT">紧急</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item label="所需备件" required>
          <div v-for="(sp, index) in newOrder.spareParts" :key="index" style="margin-bottom: 12px; display: flex; gap: 8px; align-items: flex-start;">
            <a-select v-model="sp.sparePartId" placeholder="选择备件" style="flex: 2;" @change="checkSparePartStock(sp)">
              <a-select-option v-for="part in spareParts" :key="part.id" :value="part.id">
                {{ part.name }} ({{ part.code }}) - 可用: {{ part.quantity - part.reservedQuantity }}
              </a-select-option>
            </a-select>
            <a-input-number v-model="sp.quantity" :min="1" placeholder="数量" style="flex: 1;" @change="checkSparePartStock(sp)" />
            <a-button type="text" danger @click="removeSparePart(index)">删除</a-button>
            <div v-if="sp.reservedResult" style="margin-top: 8px; font-size: 12px;">
              <a-tag :color="sp.reservedResult.success ? 'green' : 'orange'">
                {{ sp.reservedResult.message }}
              </a-tag>
            </div>
          </div>
          <a-button type="dashed" block @click="addSparePart">+ 添加备件</a-button>
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="showDetailModal" title="工单详情" width="700px" :footer="null">
      <a-descriptions :column="2" bordered v-if="selectedOrder">
        <a-descriptions-item label="工单编号">{{ selectedOrder.code }}</a-descriptions-item>
        <a-descriptions-item label="优先级">
          <a-tag :color="selectedOrder.priority === 'URGENT' ? 'red' : 'blue'">
            {{ selectedOrder.priority === 'URGENT' ? '紧急' : '普通' }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="getStatusColor(selectedOrder.status)">
            {{ getStatusName(selectedOrder.status) }}
          </a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="创建时间">{{ formatTime(selectedOrder.createTime) }}</a-descriptions-item>
        <a-descriptions-item label="标题" :span="2">{{ selectedOrder.title }}</a-descriptions-item>
        <a-descriptions-item label="描述" :span="2">{{ selectedOrder.description || '无' }}</a-descriptions-item>
        <a-descriptions-item label="所需备件" :span="2">
          <a-table :data-source="selectedOrder.spareParts" :columns="sparePartColumns" size="small" :pagination="false" row-key="sparePartId">
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'name'">
                {{ getSparePartName(record.sparePartId) }}
              </template>
              <template v-else-if="column.key === 'status'">
                <a-tag :color="getReservationStatusColor(record.status)">
                  {{ getReservationStatusName(record.status) }}
                </a-tag>
              </template>
            </template>
          </a-table>
        </a-descriptions-item>
      </a-descriptions>
    </a-modal>
  </div>
</template>

<script>
import { ref, onMounted, computed, reactive } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined } from '@ant-design/icons-vue'
import { useAppStore } from '../stores/app'
import api from '../api'

export default {
  name: 'WorkOrders',
  components: { PlusOutlined },
  setup() {
    const store = useAppStore()
    const loading = ref(false)
    const showCreateModal = ref(false)
    const showDetailModal = ref(false)
    const selectedOrder = ref(null)

    const newOrder = reactive({
      title: '',
      description: '',
      priority: 'NORMAL',
      spareParts: [reactive({ sparePartId: '', quantity: 1, reservedResult: null })]
    })

    const columns = [
      { title: '工单编号', dataIndex: 'code', key: 'code' },
      { title: '标题', dataIndex: 'title', key: 'title' },
      { title: '优先级', key: 'priority' },
      { title: '状态', key: 'status' },
      { title: '备件状态', key: 'spareStatus' },
      { title: '创建时间', dataIndex: 'createTime', key: 'createTime' },
      { title: '操作', key: 'action', width: 300 }
    ]

    const sparePartColumns = [
      { title: '备件名称', key: 'name' },
      { title: '需求数量', dataIndex: 'quantity', key: 'quantity' },
      { title: '预占数量', dataIndex: 'reservedQuantity', key: 'reservedQuantity' },
      { title: '状态', key: 'status' }
    ]

    const workOrders = computed(() => store.workOrders)
    const spareParts = computed(() => store.spareParts)

    const getStatusColor = (status) => {
      const colors = {
        'PENDING': 'orange',
        'IN_PROGRESS': 'blue',
        'COMPLETED': 'green',
        'CANCELLED': 'gray'
      }
      return colors[status] || 'default'
    }

    const getStatusName = (status) => {
      const names = {
        'PENDING': '待处理',
        'IN_PROGRESS': '进行中',
        'COMPLETED': '已完成',
        'CANCELLED': '已取消'
      }
      return names[status] || status
    }

    const getReservationStatusColor = (status) => {
      const colors = {
        'RESERVED': 'green',
        'PARTIAL': 'orange',
        'WAITING': 'red',
        'FULFILLED': 'blue'
      }
      return colors[status] || 'default'
    }

    const getReservationStatusName = (status) => {
      const names = {
        'RESERVED': '已预占',
        'PARTIAL': '部分预占',
        'WAITING': '等待备件',
        'FULFILLED': '已满足'
      }
      return names[status] || status
    }

    const getSpareStatusText = (record) => {
      if (!record.spareParts || record.spareParts.length === 0) {
        return '无备件'
      }
      const waitingCount = record.spareParts.filter(sp => sp.status === 'WAITING').length
      const partialCount = record.spareParts.filter(sp => sp.status === 'PARTIAL').length
      const reservedCount = record.spareParts.filter(sp => sp.status === 'RESERVED').length
      
      if (waitingCount > 0) {
        return `等待补齐 (${waitingCount})`
      }
      if (partialCount > 0) {
        return `部分预占 (${partialCount})`
      }
      if (reservedCount === record.spareParts.length) {
        return '已预占'
      }
      return '未知'
    }

    const getSpareStatusColor = (record) => {
      if (!record.spareParts || record.spareParts.length === 0) {
        return 'gray'
      }
      const hasWaiting = record.spareParts.some(sp => sp.status === 'WAITING')
      const hasPartial = record.spareParts.some(sp => sp.status === 'PARTIAL')
      
      if (hasWaiting) {
        return 'red'
      }
      if (hasPartial) {
        return 'orange'
      }
      return 'green'
    }

    const getSparePartName = (id) => {
      const part = spareParts.value.find(p => p.id === id)
      return part ? `${part.name} (${part.code})` : id
    }

    const formatTime = (time) => {
      if (!time) return ''
      return new Date(time).toLocaleString('zh-CN')
    }

    const checkSparePartStock = (sp) => {
      if (!sp.sparePartId || !sp.quantity) {
        sp.reservedResult = null
        return
      }
      const part = spareParts.value.find(p => p.id === sp.sparePartId)
      if (part) {
        const available = part.quantity - part.reservedQuantity
        if (available >= sp.quantity) {
          sp.reservedResult = { success: true, message: `库存充足，可预占 ${sp.quantity} 个` }
        } else {
          sp.reservedResult = { success: false, message: `库存不足，仅剩余 ${available} 个可用` }
        }
      }
    }

    const addSparePart = () => {
      newOrder.spareParts.push(reactive({ sparePartId: '', quantity: 1, reservedResult: null }))
    }

    const removeSparePart = (index) => {
      newOrder.spareParts.splice(index, 1)
    }

    const createOrder = async () => {
      try {
        const orderData = {
          title: newOrder.title,
          description: newOrder.description,
          priority: newOrder.priority,
          spareParts: newOrder.spareParts.map(sp => ({
            sparePartId: sp.sparePartId,
            quantity: sp.quantity
          }))
        }
        const response = await api.workOrders.create(orderData)
        const order = response.data
        
        const waitingParts = order.spareParts.filter(sp => sp.status === 'WAITING')
        const reservedParts = order.spareParts.filter(sp => sp.status === 'RESERVED')
        
        let msg = '工单创建成功'
        if (waitingParts.length > 0) {
          msg += `，${waitingParts.length} 个备件等待补齐`
        }
        if (reservedParts.length > 0) {
          msg += `，${reservedParts.length} 个备件已预占`
        }
        
        message.success(msg)
        showCreateModal.value = false
        newOrder.title = ''
        newOrder.description = ''
        newOrder.priority = 'NORMAL'
        newOrder.spareParts = [reactive({ sparePartId: '', quantity: 1, reservedResult: null })]
        store.fetchWorkOrders()
        store.fetchStats()
      } catch (error) {
        message.error('创建失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const viewDetails = (record) => {
      selectedOrder.value = record
      showDetailModal.value = true
    }

    const startOrder = async (record) => {
      try {
        await api.workOrders.start(record.id)
        message.success('工单已开始')
        store.fetchWorkOrders()
      } catch (error) {
        message.error('操作失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const completeOrder = async (record) => {
      try {
        await api.workOrders.complete(record.id)
        message.success('工单已完成')
        store.fetchWorkOrders()
        store.fetchStats()
      } catch (error) {
        message.error('操作失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const cancelOrder = async (record) => {
      try {
        await api.workOrders.cancel(record.id)
        message.success('工单已取消')
        store.fetchWorkOrders()
        store.fetchStats()
      } catch (error) {
        message.error('操作失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const preemptOrder = async (record) => {
      try {
        await api.workOrders.preempt(record.id)
        message.success('已为紧急工单抢占备件')
        store.fetchWorkOrders()
        store.fetchStats()
      } catch (error) {
        message.error('抢占失败: ' + (error.response?.data?.message || error.message))
      }
    }

    onMounted(() => {
      store.fetchWorkOrders()
      store.fetchSpareParts()
    })

    return {
      loading,
      workOrders,
      spareParts,
      columns,
      sparePartColumns,
      showCreateModal,
      showDetailModal,
      selectedOrder,
      newOrder,
      getStatusColor,
      getStatusName,
      getReservationStatusColor,
      getReservationStatusName,
      getSparePartName,
      formatTime,
      addSparePart,
      removeSparePart,
      createOrder,
      viewDetails,
      startOrder,
      completeOrder,
      cancelOrder,
      preemptOrder
    }
  }
}
</script>
