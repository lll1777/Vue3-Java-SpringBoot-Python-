<template>
  <div class="all-repairs-page">
    <h3 class="page-title">全部报修</h3>
    
    <div class="card-container">
      <div class="search-form">
        <div class="search-item">
          <span>状态：</span>
          <el-select v-model="searchParams.status" placeholder="全部状态" clearable style="width: 120px">
            <el-option label="待接单" value="PENDING" />
            <el-option label="已派单" value="ASSIGNED" />
            <el-option label="维修中" value="IN_PROGRESS" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已评价" value="EVALUATED" />
            <el-option label="已关闭" value="CLOSED" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
        </div>
        <div class="search-item">
          <el-button type="primary" @click="loadOrders">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </div>
      </div>
      
      <el-table :data="filteredOrders" style="width: 100%" v-loading="loading">
        <el-table-column prop="orderNumber" label="工单号" width="180" />
        <el-table-column prop="title" label="标题" min-width="150" show-overflow-tooltip />
        <el-table-column prop="submitterName" label="提交人" width="100" />
        <el-table-column prop="assignedToName" label="维修人员" width="100">
          <template #default="scope">
            <span>{{ scope.row.assignedToName || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="faultCategory" label="故障类型" width="100" />
        <el-table-column prop="priority" label="优先级" width="80">
          <template #default="scope">
            <el-tag :type="getPriorityType(scope.row.priority)" size="small">
              {{ getPriorityText(scope.row.priority) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)" size="small">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submittedAt" label="提交时间" width="160">
          <template #default="scope">
            {{ formatDate(scope.row.submittedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="scope">
            <el-button text type="primary" @click="viewDetail(scope.row.id)">
              详情
            </el-button>
            <el-button
              v-if="scope.row.status === 'PENDING'"
              text
              type="primary"
              @click="handleAutoAssign(scope.row)"
            >
              自动派单
            </el-button>
            <el-button
              v-if="scope.row.status === 'PENDING'"
              text
              @click="handleManualAssign(scope.row)"
            >
              手动派单
            </el-button>
            <el-button
              v-if="['EVALUATED'].includes(scope.row.status)"
              text
              type="success"
              @click="handleClose(scope.row)"
            >
              关闭
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="orders.length === 0 && !loading" description="暂无数据" />
    </div>
    
    <el-dialog
      v-model="assignDialogVisible"
      title="手动派单"
      width="400px"
    >
      <el-form label-width="100px">
        <el-form-item label="选择维修人员">
          <el-select
            v-model="selectedTechnicianId"
            placeholder="请选择维修人员"
            style="width: 100%"
            filterable
          >
            <el-option
              v-for="worker in maintenanceWorkers"
              :key="worker.id"
              :label="worker.realName"
              :value="worker.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="assigning" @click="submitAssign">
          确认派单
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { repairOrderApi, userApi } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()

const orders = ref<any[]>([])
const maintenanceWorkers = ref<any[]>([])
const loading = ref(false)
const searchParams = reactive({
  status: ''
})

const assignDialogVisible = ref(false)
const assigning = ref(false)
const currentAssignOrderId = ref<number | null>(null)
const selectedTechnicianId = ref<number | null>(null)

const filteredOrders = computed(() => {
  if (!searchParams.status) {
    return orders.value
  }
  return orders.value.filter(o => o.status === searchParams.status)
})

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

const getPriorityType = (priority: string) => {
  const typeMap: Record<string, string> = {
    'LOW': 'info',
    'NORMAL': 'success',
    'HIGH': 'warning',
    'URGENT': 'danger'
  }
  return typeMap[priority] || 'info'
}

const getPriorityText = (priority: string) => {
  const textMap: Record<string, string> = {
    'LOW': '低',
    'NORMAL': '普通',
    'HIGH': '高',
    'URGENT': '紧急'
  }
  return textMap[priority] || priority
}

const formatDate = (date: string) => {
  if (!date) return '-'
  return dayjs(date).format('YYYY-MM-DD HH:mm')
}

const loadOrders = async () => {
  loading.value = true
  try {
    orders.value = await repairOrderApi.getAll()
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const loadMaintenanceWorkers = async () => {
  try {
    maintenanceWorkers.value = await userApi.getMaintenanceWorkers()
  } catch (error) {
    console.error('加载维修人员列表失败', error)
  }
}

const resetSearch = () => {
  searchParams.status = ''
  loadOrders()
}

const viewDetail = (id: number) => {
  router.push(`/repair/detail/${id}`)
}

const handleAutoAssign = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要自动派单吗？系统会选择最合适的维修人员。`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.autoAssign(row.id)
    ElMessage.success('派单成功')
    loadOrders()
  } catch {
  }
}

const handleManualAssign = (row: any) => {
  currentAssignOrderId.value = row.id
  selectedTechnicianId.value = null
  assignDialogVisible.value = true
}

const submitAssign = async () => {
  if (!currentAssignOrderId.value || !selectedTechnicianId.value) {
    ElMessage.warning('请选择维修人员')
    return
  }
  
  assigning.value = true
  try {
    await repairOrderApi.manualAssign(currentAssignOrderId.value, selectedTechnicianId.value!)
    ElMessage.success('派单成功')
    assignDialogVisible.value = false
    loadOrders()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '派单失败')
  } finally {
    assigning.value = false
  }
}

const handleClose = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要关闭该报修单吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.close(row.id)
    ElMessage.success('已关闭')
    loadOrders()
  } catch {
  }
}

onMounted(() => {
  loadOrders()
  loadMaintenanceWorkers()
})
</script>

<style scoped lang="scss">
.all-repairs-page {
}
</style>
