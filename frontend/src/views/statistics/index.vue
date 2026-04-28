<template>
  <div class="statistics-page">
    <h3 class="page-title">数据统计</h3>
    
    <div class="dashboard-grid" v-if="stats">
      <div class="stats-card stats-card-blue">
        <div class="stats-value">{{ stats.totalOrders }}</div>
        <div class="stats-label">总报修单</div>
      </div>
      
      <div class="stats-card stats-card-orange">
        <div class="stats-value">{{ stats.pendingOrders }}</div>
        <div class="stats-label">待处理</div>
      </div>
      
      <div class="stats-card stats-card-purple">
        <div class="stats-value">{{ stats.todayOrders }}</div>
        <div class="stats-label">今日新增</div>
      </div>
      
      <div class="stats-card stats-card-green">
        <div class="stats-value">{{ stats.completedOrders }}</div>
        <div class="stats-label">已完成</div>
      </div>
    </div>
    
    <el-row :gutter="20">
      <el-col :span="12">
        <div class="chart-container">
          <h4 style="margin-bottom: 16px;">故障类型分布</h4>
          <div ref="faultChartRef" style="height: 300px;"></div>
        </div>
      </el-col>
      
      <el-col :span="12">
        <div class="chart-container">
          <h4 style="margin-bottom: 16px;">资产状态分布</h4>
          <div ref="assetChartRef" style="height: 300px;"></div>
        </div>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <div class="chart-container">
          <h4 style="margin-bottom: 16px;">库存分类统计</h4>
          <div ref="inventoryChartRef" style="height: 300px;"></div>
        </div>
      </el-col>
      
      <el-col :span="12">
        <div class="card-container">
          <h4 style="margin-bottom: 16px;">资产概览</h4>
          
          <el-table :data="assetOverview" style="width: 100%">
            <el-table-column label="状态" prop="status" width="120">
              <template #default="scope">
                <el-tag :type="getStatusType(scope.row.status)">
                  {{ getStatusText(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="数量" prop="count" />
            <el-table-column label="占比" prop="percentage">
              <template #default="scope">
                {{ scope.row.percentage }}%
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>
    
    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <div class="card-container">
          <h4 style="margin-bottom: 16px;">工单状态统计</h4>
          
          <el-table :data="orderStatusOverview" style="width: 100%">
            <el-table-column label="状态" prop="status" width="120">
              <template #default="scope">
                <el-tag :type="getOrderStatusType(scope.row.status)">
                  {{ getOrderStatusText(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="数量" prop="count" />
            <el-table-column label="占比" prop="percentage">
              <template #default="scope">
                {{ scope.row.percentage }}%
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      
      <el-col :span="12">
        <div class="card-container">
          <h4 style="margin-bottom: 16px;">库存预警</h4>
          
          <el-table :data="lowStockItems" style="width: 100%">
            <el-table-column label="物品编码" prop="itemCode" width="120" />
            <el-table-column label="物品名称" prop="name" min-width="120" />
            <el-table-column label="当前库存" prop="quantity" width="100">
              <template #default="scope">
                <span style="color: #f56c6c; font-weight: bold;">{{ scope.row.quantity }}</span>
              </template>
            </el-table-column>
            <el-table-column label="最低库存" prop="minStock" width="100" />
          </el-table>
          
          <el-empty v-if="lowStockItems.length === 0" description="暂无库存预警" :image-size="60" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { statisticsApi, inventoryApi } from '@/api'
import { ElMessage } from 'element-plus'

const stats = ref<any>(null)
const faultCategories = ref<any[]>([])
const assetCategories = ref<any[]>([])
const inventoryCategories = ref<any[]>([])
const lowStockItems = ref<any[]>([])

const faultChartRef = ref<HTMLElement>()
const assetChartRef = ref<HTMLElement>()
const inventoryChartRef = ref<HTMLElement>()

let faultChart: echarts.ECharts | null = null
let assetChart: echarts.ECharts | null = null
let inventoryChart: echarts.ECharts | null = null

const assetOverview = computed(() => {
  if (!stats.value) return []
  
  const total = stats.value.totalAssets || 0
  const items = [
    { status: 'NORMAL', count: total - (stats.value.faultyAssets || 0) - (stats.value.inMaintenanceAssets || 0) },
    { status: 'FAULTY', count: stats.value.faultyAssets || 0 },
    { status: 'IN_MAINTENANCE', count: stats.value.inMaintenanceAssets || 0 }
  ]
  
  return items.map(item => ({
    ...item,
    percentage: total > 0 ? ((item.count / total) * 100).toFixed(1) : '0'
  }))
})

const orderStatusOverview = computed(() => {
  if (!stats.value) return []
  
  const total = stats.value.totalOrders || 0
  const items = [
    { status: 'PENDING', count: stats.value.pendingOrders || 0 },
    { status: 'IN_PROGRESS', count: stats.value.inProgressOrders || 0 },
    { status: 'COMPLETED', count: stats.value.completedOrders || 0 }
  ]
  
  return items.map(item => ({
    ...item,
    percentage: total > 0 ? ((item.count / total) * 100).toFixed(1) : '0'
  }))
})

const getStatusType = (status: string) => {
  const typeMap: Record<string, string> = {
    'NORMAL': 'success',
    'IN_MAINTENANCE': 'warning',
    'FAULTY': 'danger'
  }
  return typeMap[status] || 'info'
}

const getStatusText = (status: string) => {
  const textMap: Record<string, string> = {
    'NORMAL': '正常',
    'IN_MAINTENANCE': '维修中',
    'FAULTY': '故障'
  }
  return textMap[status] || status
}

const getOrderStatusType = (status: string) => {
  const typeMap: Record<string, string> = {
    'PENDING': 'warning',
    'IN_PROGRESS': 'info',
    'COMPLETED': 'success'
  }
  return typeMap[status] || 'info'
}

const getOrderStatusText = (status: string) => {
  const textMap: Record<string, string> = {
    'PENDING': '待处理',
    'IN_PROGRESS': '处理中',
    'COMPLETED': '已完成'
  }
  return textMap[status] || status
}

const loadStats = async () => {
  try {
    stats.value = await statisticsApi.getDashboard()
    faultCategories.value = await statisticsApi.getFaultCategories()
    assetCategories.value = await statisticsApi.getAssetCategories()
    inventoryCategories.value = await statisticsApi.getInventoryCategories()
  } catch (error) {
    ElMessage.error('加载统计数据失败')
  }
}

const loadLowStock = async () => {
  try {
    lowStockItems.value = await inventoryApi.getLowStock()
  } catch (error) {
    console.error('加载库存预警失败', error)
  }
}

const initFaultChart = () => {
  if (!faultChartRef.value) return
  
  faultChart = echarts.init(faultChartRef.value)
  
  const data = faultCategories.value.map((item: any[]) => ({
    name: item[0],
    value: item[1]
  }))
  
  const option = {
    tooltip: {
      trigger: 'item'
    },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center'
    },
    series: [
      {
        name: '故障类型',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: false,
          position: 'center'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold'
          }
        },
        labelLine: {
          show: false
        },
        data: data.length > 0 ? data : [
          { name: '暂无数据', value: 1 }
        ]
      }
    ]
  }
  
  faultChart.setOption(option)
}

const initAssetChart = () => {
  if (!assetChartRef.value) return
  
  assetChart = echarts.init(assetChartRef.value)
  
  const data = assetCategories.value.map((item: any[]) => ({
    name: item[0],
    value: item[1]
  }))
  
  const option = {
    tooltip: {
      trigger: 'item'
    },
    legend: {
      orient: 'vertical',
      right: 10,
      top: 'center'
    },
    series: [
      {
        name: '资产分类',
        type: 'pie',
        radius: '70%',
        data: data.length > 0 ? data : [
          { name: '暂无数据', value: 1 }
        ],
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        }
      }
    ]
  }
  
  assetChart.setOption(option)
}

const initInventoryChart = () => {
  if (!inventoryChartRef.value) return
  
  inventoryChart = echarts.init(inventoryChartRef.value)
  
  const categories = inventoryCategories.value.map((item: any[]) => item[0])
  const values = inventoryCategories.value.map((item: any[]) => item[1])
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      }
    },
    xAxis: {
      type: 'category',
      data: categories.length > 0 ? categories : ['暂无数据'],
      axisLabel: {
        interval: 0,
        rotate: 30
      }
    },
    yAxis: {
      type: 'value'
    },
    series: [
      {
        name: '库存数量',
        type: 'bar',
        data: values.length > 0 ? values : [0],
        itemStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: '#83bff6' },
            { offset: 0.5, color: '#188df0' },
            { offset: 1, color: '#188df0' }
          ])
        }
      }
    ]
  }
  
  inventoryChart.setOption(option)
}

const handleResize = () => {
  faultChart?.resize()
  assetChart?.resize()
  inventoryChart?.resize()
}

onMounted(async () => {
  await loadStats()
  await loadLowStock()
  
  setTimeout(() => {
    initFaultChart()
    initAssetChart()
    initInventoryChart()
  }, 100)
  
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  faultChart?.dispose()
  assetChart?.dispose()
  inventoryChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped lang="scss">
.statistics-page {
}
</style>
