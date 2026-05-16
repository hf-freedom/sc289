<template>
  <div>
    <div style="display: flex; justify-content: space-between; margin-bottom: 24px;">
      <h2 style="margin: 0;">预警中心</h2>
      <a-button @click="refreshAlerts">
        <ReloadOutlined /> 刷新
      </a-button>
    </div>

    <a-row :gutter="16" style="margin-bottom: 24px;">
      <a-col :span="6">
        <a-card>
          <a-statistic title="低库存预警" :value="getAlertCountByType('LOW_STOCK')">
            <template #prefix>
              <WarningOutlined style="color: orange;" />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="积压预警" :value="getAlertCountByType('BACKLOG')">
            <template #prefix>
              <ExclamationCircleOutlined style="color: red;" />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="采购超时" :value="getAlertCountByType('PURCHASE_TIMEOUT')">
            <template #prefix>
              <ClockCircleOutlined style="color: red;" />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
      <a-col :span="6">
        <a-card>
          <a-statistic title="抢占预警" :value="getAlertCountByType('WORK_ORDER_PREEMPTED')">
            <template #prefix>
              <ThunderboltOutlined style="color: blue;" />
            </template>
          </a-statistic>
        </a-card>
      </a-col>
    </a-row>

    <a-tabs v-model:activeKey="activeTab">
      <a-tab-pane key="all" tab="全部预警">
        <a-table :dataSource="alerts" :columns="columns" :loading="loading" row-key="id">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'type'">
              <a-tag :color="getAlertColor(record.type)">
                {{ getAlertTypeName(record.type) }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="record.resolved ? 'gray' : 'green'">
                {{ record.resolved ? '已处理' : '待处理' }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button size="small" type="primary" 
                v-if="!record.resolved" 
                @click="resolveAlert(record)">标记已处理</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
      <a-tab-pane key="lowStock" tab="低库存">
        <a-table :dataSource="lowStockAlerts" :columns="columns" :loading="loading" row-key="id">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'type'">
              <a-tag color="orange">低库存</a-tag>
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="record.resolved ? 'gray' : 'green'">
                {{ record.resolved ? '已处理' : '待处理' }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button size="small" type="primary" 
                v-if="!record.resolved" 
                @click="resolveAlert(record)">标记已处理</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
      <a-tab-pane key="backlog" tab="积压预警">
        <a-table :dataSource="backlogAlerts" :columns="columns" :loading="loading" row-key="id">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'type'">
              <a-tag color="red">积压</a-tag>
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="record.resolved ? 'gray' : 'green'">
                {{ record.resolved ? '已处理' : '待处理' }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button size="small" type="primary" 
                v-if="!record.resolved" 
                @click="resolveAlert(record)">标记已处理</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
      <a-tab-pane key="timeout" tab="采购超时">
        <a-table :dataSource="timeoutAlerts" :columns="columns" :loading="loading" row-key="id">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'type'">
              <a-tag color="red">采购超时</a-tag>
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="record.resolved ? 'gray' : 'green'">
                {{ record.resolved ? '已处理' : '待处理' }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'action'">
              <a-button size="small" type="primary" 
                v-if="!record.resolved" 
                @click="resolveAlert(record)">标记已处理</a-button>
            </template>
          </template>
        </a-table>
      </a-tab-pane>
    </a-tabs>
  </div>
</template>

<script>
import { ref, onMounted, computed } from 'vue'
import { message } from 'ant-design-vue'
import { ReloadOutlined, WarningOutlined, ExclamationCircleOutlined, ClockCircleOutlined, ThunderboltOutlined } from '@ant-design/icons-vue'
import { useAppStore } from '../stores/app'
import api from '../api'

export default {
  name: 'Alerts',
  components: { 
    ReloadOutlined, 
    WarningOutlined, 
    ExclamationCircleOutlined, 
    ClockCircleOutlined,
    ThunderboltOutlined 
  },
  setup() {
    const store = useAppStore()
    const loading = ref(false)
    const activeTab = ref('all')

    const columns = [
      { title: '预警类型', key: 'type', width: 120 },
      { title: '预警信息', dataIndex: 'message', key: 'message' },
      { title: '状态', key: 'status', width: 100 },
      { title: '创建时间', dataIndex: 'createTime', key: 'createTime', width: 180 },
      { title: '操作', key: 'action', width: 120 }
    ]

    const alerts = computed(() => store.alerts)

    const lowStockAlerts = computed(() => {
      return alerts.value.filter(a => a.type === 'LOW_STOCK')
    })

    const backlogAlerts = computed(() => {
      return alerts.value.filter(a => a.type === 'BACKLOG')
    })

    const timeoutAlerts = computed(() => {
      return alerts.value.filter(a => a.type === 'PURCHASE_TIMEOUT')
    })

    const getAlertCountByType = (type) => {
      return alerts.value.filter(a => a.type === type && !a.resolved).length
    }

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
      return new Date(time).toLocaleString('zh-CN')
    }

    const refreshAlerts = () => {
      store.fetchAlerts()
      store.fetchStats()
    }

    const resolveAlert = async (record) => {
      try {
        await api.dashboard.resolveAlert(record.id)
        message.success('预警已标记为已处理')
        store.fetchAlerts()
        store.fetchStats()
      } catch (error) {
        message.error('操作失败: ' + (error.response?.data?.message || error.message))
      }
    }

    onMounted(() => {
      store.fetchAlerts()
    })

    return {
      loading,
      alerts,
      lowStockAlerts,
      backlogAlerts,
      timeoutAlerts,
      columns,
      activeTab,
      getAlertCountByType,
      getAlertColor,
      getAlertTypeName,
      formatTime,
      refreshAlerts,
      resolveAlert
    }
  }
}
</script>
