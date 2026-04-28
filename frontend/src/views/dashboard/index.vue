<template>
  <div class="dashboard-page">
    <h3 class="page-title">工作台</h3>
    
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
        <div class="stats-value">{{ stats.inProgressOrders }}</div>
        <div class="stats-label">处理中</div>
      </div>
      
      <div class="stats-card stats-card-green">
        <div class="stats-value">{{ stats.completedOrders }}</div>
        <div class="stats-label">已完成</div>
      </div>
    </div>
    
    <el-row :gutter="20">
      <el-col :span="16">
        <div class="card-container">
          <h4 style="margin-bottom: 16px;">快捷操作</h4>
          <el-row :gutter="16">
            <el-col :span="6">
              <el-card shadow="hover" style="text-align: center; cursor: pointer;" @click="goToSubmit">
                <el-icon :size="40" color="#409eff"><Plus /></el-icon>
                <div style="margin-top: 8px;">提交报修</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="hover" style="text-align: center; cursor: pointer;" @click="goToMyRepairs">
                <el-icon :size="40" color="#67c23a"><Document /></el-icon>
                <div style="margin-top: 8px;">我的报修</div>
              </el-card>
            </el-col>
            <el-col :span="6" v-if="userStore.isMaintenance">
              <el-card shadow="hover" style="text-align: center; cursor: pointer;" @click="goToAssigned">
                <el-icon :size="40" color="#e6a23c"><Tools /></el-icon>
                <div style="margin-top: 8px;">我的工单</div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="hover" style="text-align: center; cursor: pointer;" @click="goToAssets">
                <el-icon :size="40" color="#909399"><Box /></el-icon>
                <div style="margin-top: 8px;">资产台账</div>
              </el-card>
            </el-col>
          </el-row>
        </div>
        
        <div class="card-container" style="margin-top: 20px;">
          <h4 style="margin-bottom: 16px;">
            {{ userStore.isMaintenance ? '最近工单' : '最近报修' }}
            <el-button text type="primary" style="float: right;" @click="goToMyRepairs">
              查看全部
            </el-button>
          </h4>
          
          <el-table :data="recentOrders" style="width: 100%" v-loading="loadingOrders">
            <el-table-column prop="orderNumber" label="工单号" width="180" />
            <el-table-column prop="title" label="标题" min-width="200" />
            <el-table-column prop="faultCategory" label="故障类型" width="120" />
            <el-table-column prop="status" label="状态" width="100">
              <template #default="scope">
                <el-tag :type="getStatusType(scope.row.status)">
                  {{ getStatusText(scope.row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="submittedAt" label="提交时间" width="160">
              <template #default="scope">
                {{ formatDate(scope.row.submittedAt) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="scope">
                <el-button text type="primary" @click="viewDetail(scope.row.id)">
                  详情
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          
          <el-empty v-if="recentOrders.length === 0 && !loadingOrders" description="暂无数据" />
        </div>
      </el-col>
      
      <el-col :span="8">
        <div class="card-container">
          <h4 style="margin-bottom: 16px;">今日统计</h4>
          <div class="today-stats">
            <div class="stat-item">
              <span class="stat-label">今日新增</span>
              <span class="stat-value">{{ stats?.todayOrders || 0 }}</span>
            </div>
            <div class="stat-item">
              <span class="stat-label">本周新增</span>
              <span class="stat-value">{{ stats?.weekOrders || 0 }}</span>
            </div>
            <div class="stat-item">
              <span class="stat-label">本月新增</span>
              <span class="stat-value">{{ stats?.monthOrders || 0 }}</span>
            </div>
          </div>
        </div>
        
        <div class="card-container" style="margin-top: 20px;">
          <h4 style="margin-bottom: 16px;">资产概览</h4>
          <div class="today-stats">
            <div class="stat-item">
              <span class="stat-label">总资产</span>
              <span class="stat-value">{{ stats?.totalAssets || 0 }}</span>
            </div>
            <div class="stat-item">
              <span class="stat-label">故障资产</span>
              <span class="stat-value" style="color: #f56c6c;">{{ stats?.faultyAssets || 0 }}</span>
            </div>
            <div class="stat-item">
              <span class="stat-label">库存预警</span>
              <span class="stat-value" style="color: #e6a23c;">{{ stats?.lowStockItems || 0 }}</span>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { statisticsApi, repairOrderApi } from '@/api'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()

const stats = ref<any>(null)
const recentOrders = ref<any[]>([])
const loadingOrders = ref(false)

const getStatusType = (status: string) => {
  const typeMap: Record<string, string> = {
    'PENDING': 'warning',
    'ASSIGNED': 'primary',
    'IN_PROGRESS': 'info',
    'COMPLETED': 'success',
    'EVALUATED': 'success',
    'CLOSED': 'info',
    'CANCELLED': 'danger'
  }
  return typeMap[status] || 'info'
}

const getStatusText = (status: string) => {
  const textMap: Record<string, string> = {
    'PENDING': '待接单',
    'ASSIGNED': '已派单',
    'IN_PROGRESS': '维修中',
    'COMPLETED': '已完成',
    'EVALUATED': '已评价',
    'CLOSED': '已关闭',
    'CANCELLED': '已取消'
  }
  return textMap[status] || status
}

const formatDate = (date: string) => {
  if (!date) return '-'
  return dayjs(date).format('YYYY-MM-DD HH:mm')
}

const loadStats = async () => {
  try {
    stats.value = await statisticsApi.getDashboard()
  } catch (error) {
    console.error('加载统计数据失败', error)
  }
}

const loadRecentOrders = async () => {
  loadingOrders.value = true
  try {
    let orders: any[]
    if (userStore.isMaintenance) {
      orders = await repairOrderApi.getMyAssigned()
    } else {
      orders = await repairOrderApi.getMySubmitted()
    }
    recentOrders.value = orders.slice(0, 5)
  } catch (error) {
    ElMessage.error('加载工单数据失败')
  } finally {
    loadingOrders.value = false
  }
}

const goToSubmit = () => router.push('/repair/submit')
const goToMyRepairs = () => router.push('/repair/my')
const goToAssigned = () => router.push('/repair/assigned')
const goToAssets = () => router.push('/assets')
const viewDetail = (id: number) => router.push(`/repair/detail/${id}`)

onMounted(() => {
  loadStats()
  loadRecentOrders()
})
</script>

<style scoped lang="scss">
.dashboard-page {
  .today-stats {
    .stat-item {
      display: flex;
      justify-content: space-between;
      padding: 12px 0;
      border-bottom: 1px solid #f0f0f0;
      
      &:last-child {
        border-bottom: none;
      }
      
      .stat-label {
        color: #666;
      }
      
      .stat-value {
        font-size: 18px;
        font-weight: 600;
        color: #333;
      }
    }
  }
}
</style>
