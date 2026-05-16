<template>
  <a-config-provider :theme="{
    token: {
      colorPrimary: '#1890ff',
    },
  }">
    <a-layout style="min-height: 100vh">
      <a-layout-sider v-model:collapsed="collapsed" :trigger="null" collapsible>
        <div class="logo">
          <span v-if="!collapsed">备件系统</span>
          <span v-else>备件</span>
        </div>
        <a-menu v-model:selectedKeys="selectedKeys" theme="dark" mode="inline">
          <a-menu-item key="1" @click="$router.push('/')">
            <DashboardOutlined />
            <span>仪表盘</span>
          </a-menu-item>
          <a-menu-item key="2" @click="$router.push('/work-orders')">
            <FileTextOutlined />
            <span>工单管理</span>
          </a-menu-item>
          <a-menu-item key="3" @click="$router.push('/spare-parts')">
            <ToolOutlined />
            <span>备件库存</span>
          </a-menu-item>
          <a-menu-item key="4" @click="$router.push('/purchase-orders')">
            <ShoppingCartOutlined />
            <span>采购管理</span>
          </a-menu-item>
          <a-menu-item key="5" @click="$router.push('/alerts')">
            <AlertOutlined />
            <span>预警中心</span>
          </a-menu-item>
        </a-menu>
      </a-layout-sider>
      <a-layout>
        <a-layout-header style="background: #fff; padding: 0 24px; display: flex; align-items: center; justify-content: space-between;">
          <MenuUnfoldOutlined v-if="collapsed" @click="() => (collapsed = !collapsed)" style="font-size: 18px; cursor: pointer;" />
          <MenuFoldOutlined v-else @click="() => (collapsed = !collapsed)" style="font-size: 18px; cursor: pointer;" />
          <div style="font-weight: 500;">维修备件库存管理系统</div>
        </a-layout-header>
        <a-layout-content :style="{ margin: '24px 16px', padding: '24px', background: '#fff', minHeight: '280px' }">
          <router-view />
        </a-layout-content>
      </a-layout>
    </a-layout>
  </a-config-provider>
</template>

<script>
import { ref, onMounted } from 'vue'
import { MenuUnfoldOutlined, MenuFoldOutlined, DashboardOutlined, FileTextOutlined, ToolOutlined, ShoppingCartOutlined, AlertOutlined } from '@ant-design/icons-vue'
import { useAppStore } from './stores/app'

export default {
  name: 'App',
  components: {
    MenuUnfoldOutlined,
    MenuFoldOutlined,
    DashboardOutlined,
    FileTextOutlined,
    ToolOutlined,
    ShoppingCartOutlined,
    AlertOutlined
  },
  setup() {
    const collapsed = ref(false)
    const selectedKeys = ref(['1'])
    const store = useAppStore()

    onMounted(() => {
      store.refreshAll()
      setInterval(() => {
        store.fetchStats()
        store.fetchAlerts()
      }, 30000)
    })

    return {
      collapsed,
      selectedKeys
    }
  }
}
</script>

<style>
#app {
  font-family: 'PingFang SC', 'Microsoft YaHei', sans-serif;
}
.logo {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
  background: rgba(255, 255, 255, 0.1);
  margin: 16px;
  border-radius: 8px;
}
</style>
