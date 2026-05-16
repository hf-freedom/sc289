<template>
  <div>
    <div style="display: flex; justify-content: space-between; margin-bottom: 24px;">
      <h2 style="margin: 0;">备件库存</h2>
      <a-space>
        <a-button type="primary" @click="showCreateModal = true">
          <PlusOutlined /> 添加备件
        </a-button>
        <a-button @click="showStockInModal = true">
          <DownloadOutlined /> 入库
        </a-button>
      </a-space>
    </div>

    <a-table :dataSource="spareParts" :columns="columns" :loading="loading" row-key="id">
      <template #bodyCell="{ column, record }">
        <template v-if="column.key === 'availableQuantity'">
          <a-tag :color="record.quantity - record.reservedQuantity <= record.safetyStock ? 'orange' : 'green'">
            {{ record.quantity - record.reservedQuantity }}
          </a-tag>
        </template>
        <template v-else-if="column.key === 'waitingOrders'">
          <a-tag v-if="getWaitingOrderCount(record.id) > 0" color="red">
            {{ getWaitingOrderCount(record.id) }}
          </a-tag>
          <span v-else style="color: #999;">0</span>
        </template>
        <template v-else-if="column.key === 'stockStatus'">
          <a-tag v-if="record.isLowStock()" color="orange">低于安全库存</a-tag>
          <a-tag v-else-if="record.isOverStock()" color="purple">超过最大库存</a-tag>
          <a-tag v-else color="green">正常</a-tag>
        </template>
        <template v-else-if="column.key === 'stockProgress'">
          <a-progress :percent="getStockPercent(record)" :status="getStockStatus(record)" size="small" />
          <div style="font-size: 10px; color: #999; margin-top: 4px;">
            {{ record.quantity }} / {{ record.maxStock }}
          </div>
        </template>
        <template v-else-if="column.key === 'action'">
          <a-space>
            <a-button size="small" @click="viewDetails(record)">详情</a-button>
            <a-button size="small" type="primary" @click="openStockIn(record)">入库</a-button>
          </a-space>
        </template>
      </template>
    </a-table>

    <a-modal v-model:open="showCreateModal" title="添加备件" @ok="createSparePart">
      <a-form :model="newSparePart" layout="vertical">
        <a-form-item label="备件编号" required>
          <a-input v-model:value="newSparePart.code" placeholder="如: SP-001" />
        </a-form-item>
        <a-form-item label="备件名称" required>
          <a-input v-model:value="newSparePart.name" placeholder="请输入备件名称" />
        </a-form-item>
        <a-form-item label="规格">
          <a-input v-model:value="newSparePart.specification" placeholder="请输入规格" />
        </a-form-item>
        <a-form-item label="单位">
          <a-input v-model:value="newSparePart.unit" placeholder="如: 个、米、块" />
        </a-form-item>
        <a-form-item label="初始库存">
          <a-input-number v-model:value="newSparePart.quantity" :min="0" style="width: 100%;" />
        </a-form-item>
        <a-form-item label="安全库存" required>
          <a-input-number v-model:value="newSparePart.safetyStock" :min="0" style="width: 100%;" />
        </a-form-item>
        <a-form-item label="最大库存" required>
          <a-input-number v-model:value="newSparePart.maxStock" :min="0" style="width: 100%;" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="showStockInModal" title="备件入库" @ok="stockIn">
      <a-form :model="stockInData" layout="vertical">
        <a-form-item label="选择备件" required>
          <a-select v-model="stockInData.sparePartId" placeholder="请选择备件">
            <a-select-option v-for="part in spareParts" :key="part.id" :value="part.id">
              {{ part.name }} ({{ part.code }})
            </a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item label="入库数量" required>
          <a-input-number v-model:value="stockInData.quantity" :min="1" style="width: 100%;" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal v-model:open="showDetailModal" title="备件详情" width="700px" :footer="null">
      <a-descriptions :column="2" bordered v-if="selectedSparePart">
        <a-descriptions-item label="备件编号">{{ selectedSparePart.code }}</a-descriptions-item>
        <a-descriptions-item label="备件名称">{{ selectedSparePart.name }}</a-descriptions-item>
        <a-descriptions-item label="规格">{{ selectedSparePart.specification }}</a-descriptions-item>
        <a-descriptions-item label="单位">{{ selectedSparePart.unit }}</a-descriptions-item>
        <a-descriptions-item label="当前库存">{{ selectedSparePart.quantity }}</a-descriptions-item>
        <a-descriptions-item label="预占数量">{{ selectedSparePart.reservedQuantity }}</a-descriptions-item>
        <a-descriptions-item label="可用数量">{{ selectedSparePart.quantity - selectedSparePart.reservedQuantity }}</a-descriptions-item>
        <a-descriptions-item label="安全库存">{{ selectedSparePart.safetyStock }}</a-descriptions-item>
        <a-descriptions-item label="最大库存">{{ selectedSparePart.maxStock }}</a-descriptions-item>
        <a-descriptions-item label="库存状态">
          <a-tag v-if="selectedSparePart.isLowStock()" color="orange">低于安全库存</a-tag>
          <a-tag v-else-if="selectedSparePart.isOverStock()" color="purple">超过最大库存</a-tag>
          <a-tag v-else color="green">正常</a-tag>
        </a-descriptions-item>
        <a-descriptions-item label="创建时间" :span="2">{{ formatTime(selectedSparePart.createTime) }}</a-descriptions-item>
      </a-descriptions>
    </a-modal>
  </div>
</template>

<script>
import { ref, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { PlusOutlined, DownloadOutlined } from '@ant-design/icons-vue'
import { useAppStore } from '../stores/app'
import api from '../api'

export default {
  name: 'SpareParts',
  components: { PlusOutlined, DownloadOutlined },
  setup() {
    const store = useAppStore()
    const loading = ref(false)
    const showCreateModal = ref(false)
    const showStockInModal = ref(false)
    const showDetailModal = ref(false)
    const selectedSparePart = ref(null)

    const newSparePart = ref({
      code: '',
      name: '',
      specification: '',
      unit: '',
      quantity: 0,
      safetyStock: 0,
      maxStock: 0
    })

    const stockInData = ref({
      sparePartId: '',
      quantity: 1
    })

    const columns = [
      { title: '备件编号', dataIndex: 'code', key: 'code' },
      { title: '备件名称', dataIndex: 'name', key: 'name' },
      { title: '规格', dataIndex: 'specification', key: 'specification' },
      { title: '安全库存', dataIndex: 'safetyStock', key: 'safetyStock', width: 100 },
      { title: '最大库存', dataIndex: 'maxStock', key: 'maxStock', width: 100 },
      { title: '当前库存', dataIndex: 'quantity', key: 'quantity', width: 100 },
      { title: '预占数量', dataIndex: 'reservedQuantity', key: 'reservedQuantity', width: 100 },
      { title: '可用数量', key: 'availableQuantity', width: 100 },
      { title: '等待工单', key: 'waitingOrders', width: 100 },
      { title: '库存状态', key: 'stockStatus' },
      { title: '库存进度', key: 'stockProgress', width: 150 },
      { title: '操作', key: 'action', width: 150 }
    ]

    const spareParts = computed(() => store.spareParts)
    const workOrders = computed(() => store.workOrders)

    const getWaitingOrderCount = (sparePartId) => {
      let count = 0
      for (const wo of workOrders.value) {
        if (wo.status === 'PENDING') {
          for (const sp of wo.spareParts) {
            if (sp.sparePartId === sparePartId && 
                (sp.status === 'WAITING' || sp.status === 'PARTIAL')) {
              count++
              break
            }
          }
        }
      }
      return count
    }

    const getStockPercent = (record) => {
      if (record.maxStock === 0) return 100
      return Math.round((record.quantity / record.maxStock) * 100)
    }

    const getStockStatus = (record) => {
      if (record.isLowStock()) return 'exception'
      if (record.isOverStock()) return 'success'
      return 'normal'
    }

    const formatTime = (time) => {
      if (!time) return ''
      return new Date(time).toLocaleString('zh-CN')
    }

    const createSparePart = async () => {
      try {
        await api.spareParts.create(newSparePart.value)
        message.success('备件添加成功')
        showCreateModal.value = false
        newSparePart.value = {
          code: '',
          name: '',
          specification: '',
          unit: '',
          quantity: 0,
          safetyStock: 0,
          maxStock: 0
        }
        store.fetchSpareParts()
        store.fetchStats()
      } catch (error) {
        message.error('添加失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const openStockIn = (record) => {
      stockInData.value.sparePartId = record.id
      stockInData.value.quantity = 1
      showStockInModal.value = true
    }

    const stockIn = async () => {
      try {
        const beforeWorkOrders = [...workOrders.value]
        await api.spareParts.stockIn(stockInData.value.sparePartId, stockInData.value.quantity)
        await store.fetchWorkOrders()
        await store.fetchSpareParts()
        await store.fetchStats()
        
        const afterWorkOrders = workOrders.value
        
        let fulfilledCount = 0
        let partialFulfilledCount = 0
        
        for (const afterOrder of afterWorkOrders) {
          const beforeOrder = beforeWorkOrders.find(w => w.id === afterOrder.id)
          if (beforeOrder) {
            for (const afterSp of afterOrder.spareParts) {
              const beforeSp = beforeOrder.spareParts.find(s => s.sparePartId === afterSp.sparePartId)
              if (beforeSp && beforeSp.status === 'WAITING' && afterSp.status === 'RESERVED') {
                fulfilledCount++
              } else if (beforeSp && beforeSp.status === 'PARTIAL' && afterSp.status === 'RESERVED') {
                partialFulfilledCount++
              }
            }
          }
        }
        
        let msg = '入库成功'
        if (fulfilledCount > 0) {
          msg += `，${fulfilledCount} 个等待工单已自动补齐`
        }
        if (partialFulfilledCount > 0) {
          msg += `，${partialFulfilledCount} 个部分预占工单已完成预占`
        }
        
        message.success(msg)
        showStockInModal.value = false
      } catch (error) {
        message.error('入库失败: ' + (error.response?.data?.message || error.message))
      }
    }

    const viewDetails = (record) => {
      selectedSparePart.value = record
      showDetailModal.value = true
    }

    onMounted(() => {
      store.fetchSpareParts()
    })

    return {
      loading,
      spareParts,
      columns,
      showCreateModal,
      showStockInModal,
      showDetailModal,
      selectedSparePart,
      newSparePart,
      stockInData,
      getStockPercent,
      getStockStatus,
      formatTime,
      createSparePart,
      openStockIn,
      stockIn,
      viewDetails
    }
  }
}
</script>
