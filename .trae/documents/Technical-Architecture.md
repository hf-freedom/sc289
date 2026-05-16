# 维修备件库存系统 - 技术架构文档

## 1. 架构设计

```mermaid
graph TB
    subgraph Frontend
        VE[Vue 3 前端]
        VR[Vue Router]
        VU[Vuex/Pinia]
        AX[Axios]
    end

    subgraph Backend
        SC[SpringBoot Controller]
        SV[Service Layer]
        RE[Repository Layer]
        MM[Memory Storage]
        ST[Scheduled Tasks]
    end

    VE --> VR
    VE --> VU
    VE --> AX
    AX -->|HTTP:8002| SC
    SC --> SV
    SV --> RE
    RE --> MM
    SV --> ST
```

## 2. 技术选型

### 后端技术栈
- **框架**: SpringBoot 2.7.x
- **Java版本**: Java 8
- **数据存储**: 内存（ConcurrentHashMap, ArrayList）
- **定时任务**: @Scheduled 注解
- **端口**: 8002

### 前端技术栈
- **框架**: Vue 3 (Composition API)
- **构建工具**: Vite
- **UI库**: Ant Design Vue 4.x
- **状态管理**: Pinia
- **HTTP客户端**: Axios
- **端口**: 3002

## 3. 数据模型

### 3.1 备件模型 (SparePart)

```typescript
interface SparePart {
  id: string;              // 备件ID
  code: string;            // 备件编号
  name: string;            // 备件名称
  specification: string;   // 规格
  unit: string;            // 单位
  quantity: number;        // 当前库存
  safetyStock: number;     // 安全库存
  maxStock: number;        // 最大库存
  reservedQuantity: number; // 预占数量
  substituteIds: string[]; // 替代备件ID列表
  createTime: Date;
  updateTime: Date;
}
```

### 3.2 工单模型 (WorkOrder)

```typescript
interface WorkOrder {
  id: string;              // 工单ID
  code: string;            // 工单编号
  title: string;           // 工单标题
  description: string;      // 描述
  priority: 'NORMAL' | 'URGENT'; // 优先级
  status: 'PENDING' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED';
  spareParts: WorkOrderSparePart[]; // 工单所需备件
  createTime: Date;
  updateTime: Date;
}

interface WorkOrderSparePart {
  sparePartId: string;
  quantity: number;
  reservedQuantity: number;
  status: 'RESERVED' | 'PARTIAL' | 'WAITING' | 'FULFILLED';
}
```

### 3.3 采购单模型 (PurchaseOrder)

```typescript
interface PurchaseOrder {
  id: string;              // 采购单ID
  code: string;            // 采购单编号
  sparePartId: string;     // 备件ID
  quantity: number;        // 采购数量
  status: 'PENDING' | 'PURCHASING' | 'ARRIVED' | 'CANCELLED';
  createTime: Date;
  updateTime: Date;
  timeout: boolean;        // 是否超时
}
```

## 4. API接口定义

### 4.1 备件管理

| 接口 | 方法 | 路径 | 描述 |
|-----|------|------|------|
| 获取备件列表 | GET | /api/spare-parts | 获取所有备件 |
| 获取备件详情 | GET | /api/spare-parts/{id} | 获取单个备件 |
| 添加备件 | POST | /api/spare-parts | 添加新备件 |
| 更新备件 | PUT | /api/spare-parts/{id} | 更新备件信息 |
| 删除备件 | DELETE | /api/spare-parts/{id} | 删除备件 |
| 备件入库 | POST | /api/spare-parts/{id}/stock-in | 入库操作 |

### 4.2 工单管理

| 接口 | 方法 | 路径 | 描述 |
|-----|------|------|------|
| 获取工单列表 | GET | /api/work-orders | 获取所有工单 |
| 获取工单详情 | GET | /api/work-orders/{id} | 获取单个工单 |
| 创建工单 | POST | /api/work-orders | 创建新工单 |
| 更新工单 | PUT | /api/work-orders/{id} | 更新工单 |
| 取消工单 | PUT | /api/work-orders/{id}/cancel | 取消工单 |
| 完成工单 | PUT | /api/work-orders/{id}/complete | 完成工单 |

### 4.3 采购管理

| 接口 | 方法 | 路径 | 描述 |
|-----|------|------|------|
| 获取采购单列表 | GET | /api/purchase-orders | 获取所有采购单 |
| 备件入库 | POST | /api/purchase-orders/{id}/arrival | 确认到货 |

### 4.4 仪表盘

| 接口 | 方法 | 路径 | 描述 |
|-----|------|------|------|
| 获取统计数据 | GET | /api/dashboard/stats | 获取统计信息 |
| 获取预警列表 | GET | /api/dashboard/alerts | 获取预警列表 |

## 5. 核心业务逻辑

### 5.1 备件预占机制

```
1. 创建工单时：
   - 遍历工单所需备件
   - 检查库存 = 当前库存 - 已预占数量
   - 如果满足需求：预占备件，更新预占数量
   - 如果不满足：
     a. 查找替代备件
     b. 触发采购申请
     c. 标记为等待状态

2. 紧急抢占逻辑：
   - 紧急工单可以强制预占普通工单的预占备件
   - 被抢占的普通工单自动降级或重新预占
```

### 5.2 定时任务

```
- 每分钟执行：检查低库存
- 每5分钟执行：检查积压备件（预占超过24小时未使用）
- 每10分钟执行：检查采购超时（超过48小时未到货）
- 每日凌晨2点：生成日报统计
```

## 6. 目录结构

### 后端结构
```
backend/
├── src/main/java/com/spareparts/
│   ├── controller/      # 控制器
│   ├── service/         # 业务逻辑
│   ├── model/          # 数据模型
│   ├── repository/     # 内存存储
│   ├── scheduler/      # 定时任务
│   └── Application.java
├── pom.xml
└── src/main/resources/
    └── application.yml
```

### 前端结构
```
frontend/
├── src/
│   ├── api/            # API调用
│   ├── views/          # 页面
│   ├── components/     # 组件
│   ├── stores/         # 状态管理
│   ├── router/         # 路由
│   └── App.vue
├── package.json
└── vite.config.js
```
