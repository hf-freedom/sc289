<template>
  <div>
    <h2 style="margin-bottom: 24px;">仪表盘</h2>
    
    <a-row :gutter="16" style="margin-bottom: 24px;">
      <a-col :span="6">
        <a-card>
          <a-statistic title="备件总数" :value="stats.totalSpareParts">
            <template #prefix>
              <ToolOutlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="待处理工单" :value="stats.pendingWorkOrders">
            <template #prefix>
              <FileTextOutlined />
            </template>
            <template #suffix>
              <span style="font-size: 14px; color: #faad14;">/ {{ stats.totalWorkOrders }}</span>
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="待采购单" :value="stats.pendingPurchaseOrders">
            <template #prefix>
              <ShoppingCartOutlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="待处理预警" :value="stats.totalAlerts">
            <template #prefix>
              <AlertOutlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
    </a-row>

    <a-row :gutter="16" style="margin-bottom: 24px;">
      <a-col :span="6">
        <a-card>
          <a-statistic title="低库存备件" :value="stats.lowStockCount">
            <template #prefix>
              <WarningOutlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="进行中工单" :value="stats.inProgressWorkOrders">
            <template #prefix>
              <SyncOutlined spin />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="采购超时" :value="stats.timeoutPurchaseOrders">
            <template #prefix>
              <ClockCircleOutlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="积压工单" :value="stats.backloggedWorkOrders">
            <template #prefix>
              <ExclamationCircleOutlined />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
    </a-row>

    <a-row :gutter="16">
      <a-col :span="12">
        <a-card title="最新预警" :bordered="false">
          <a-list :data-source="alerts.slice(0, 5)" :loading="loading">
            <template #renderItem="{ item }">
              <a-list-item>
                <a-list-item-meta>
                  <template #title>
                    <a-tag :color="getAlertColor(item.type)">{{ getAlertTypeName(item.type) }}</a-tag>
                    {{ item.message }}
                  </template>
                  <template #description>
                    {{ formatTime(item.createTime) }}
                  </template>
                </a-list-item-meta>
              </a-list-item>
            </template>
            <template #emptyContent>
              <a-empty description="暂无预警" />
            </template>
          </a-list>
        </a-card>
      </a-col>
      <a-col :span="12">
        <a-card title="快捷操作" :bordered="false">
          <a-space direction="vertical" style="width: 100%;">
            <a-button type="primary" block @click="$router.push('/work-orders')">
              <PlusOutlined /> 创建维修工单
            </a-button>
            <a-button block @click="$router.push('/spare-parts')">
              <ToolOutlined /> 备件入库
            </a-button>
            <a-button block @click="$router.push('/purchase-orders')">
              <ShoppingCartOutlined /> 查看采购单
            </a-button>
            <a-button block @click="$router.push('/alerts')">
              <AlertOutlined /> 查看所有预警
            </a-button>
          </a-space>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script>
import { ref, onMounted, computed } from 'vue'
import { useAppStore } from '../stores/app'
import { ToolOutlined, FileTextOutlined, ShoppingCartOutlined, AlertOutlined, WarningOutlined, SyncOutlined, ClockCircleOutlined, ExclamationCircleOutlined, PlusOutlined } from '@ant-design/icons-vue'

export default {
  name: 'Dashboard',
  components: {
    ToolOutlined,
    FileTextOutlined,
    ShoppingCartOutlined,
    AlertOutlined,
    WarningOutlined,
    SyncOutlined,
    ClockCircleOutlined,
    ExclamationCircleOutlined,
    PlusOutlined
  },
  setup() {
    const store = useAppStore()
    const loading = ref(false)

    const stats = computed(() => store.stats)
    const alerts = computed(() => store.alerts)

    const getAlertColor = (type) => {
      const colors = {
        'LOW_STOCK': 'orange',
        'OVER_STOCK': 'purple',
        'BACKLOG': 'red',
        'PURCHASE_TIMEOUT': 'red',
        'WORK_ORDER_PREEMPTED': 'blue'
      }
      return colors[type] || 'default'
    }

    const getAlertTypeName = (type) => {
      const names = {
        'LOW_STOCK': '低库存',
        'OVER_STOCK': '超库存',
        'BACKLOG': '积压',
        'PURCHASE_TIMEOUT': '采购超时',
        'WORK_ORDER_PREEMPTED': '抢占'
      }
      return names[type] || type
    }

    const formatTime = (time) => {
      if (!time) return ''
      const date = new Date(time)
      return date.toLocaleString('zh-CN')
    }

    onMounted(() => {
      store.fetchStats()
      store.fetchAlerts()
    })

    return {
      stats,
      alerts,
      loading,
      getAlertColor,
      getAlertTypeName,
      formatTime
    }
  }
}
</script>
