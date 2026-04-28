<template>
  <div class="assigned-repairs-page">
    <h3 class="page-title">我的工单</h3>
    
    <div class="card-container">
      <div class="search-form">
        <div class="search-item">
          <span>状态：</span>
          <el-select v-model="searchParams.status" placeholder="全部状态" clearable style="width: 120px">
            <el-option label="已派单" value="ASSIGNED" />
            <el-option label="维修中" value="IN_PROGRESS" />
            <el-option label="已完成" value="COMPLETED" />
            <el-option label="已评价" value="EVALUATED" />
            <el-option label="已关闭" value="CLOSED" />
          </el-select>
        </div>
        <div class="search-item">
          <el-button type="primary" @click="loadOrders">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </div>
      </div>
      
      <el-table :data="filteredOrders" style="width: 100%" v-loading="loading">
        <el-table-column prop="orderNumber" label="工单号" width="180" />
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="faultCategory" label="故障类型" width="120" />
        <el-table-column prop="location" label="位置" width="150" show-overflow-tooltip />
        <el-table-column prop="submitterName" label="提交人" width="100" />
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
        <el-table-column prop="urgencyCount" label="催单" width="60" align="center">
          <template #default="scope">
            <span v-if="scope.row.urgencyCount > 0" style="color: #f56c6c; font-weight: bold;">
              {{ scope.row.urgencyCount }}
            </span>
            <span v-else>0</span>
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
              v-if="scope.row.status === 'ASSIGNED'"
              text
              type="primary"
              @click="handleStart(scope.row)"
            >
              开始
            </el-button>
            <el-button
              v-if="scope.row.status === 'IN_PROGRESS'"
              text
              type="success"
              @click="handleComplete(scope.row)"
            >
              完成
            </el-button>
            <el-button
              v-if="['ASSIGNED', 'IN_PROGRESS'].includes(scope.row.status)"
              text
              @click="handleTransfer(scope.row)"
            >
              转派
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="orders.length === 0 && !loading" description="暂无工单" />
    </div>
    
    <el-dialog
      v-model="completeDialogVisible"
      title="完成维修"
      width="500px"
    >
      <el-form :model="completeForm" label-width="80px">
        <el-form-item label="维修方案">
          <el-input
            v-model="completeForm.solution"
            type="textarea"
            :rows="3"
            placeholder="请描述维修方案"
          />
        </el-form-item>
        <el-form-item label="使用耗材">
          <el-input
            v-model="completeForm.materialsUsed"
            placeholder="请填写使用的耗材"
          />
        </el-form-item>
        <el-form-item label="工时">
          <el-input-number v-model="completeForm.laborHours" :min="0" :precision="1" />
          <span style="margin-left: 8px;">小时</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="completeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="completing" @click="submitComplete">
          确认完成
        </el-button>
      </template>
    </el-dialog>
    
    <el-dialog
      v-model="transferDialogVisible"
      title="转派工单"
      width="500px"
    >
      <el-form :model="transferForm" label-width="80px">
        <el-form-item label="目标维修人员">
          <el-select
            v-model="transferForm.targetTechnicianId"
            placeholder="请选择维修人员"
            style="width: 100%"
          >
            <el-option
              v-for="worker in maintenanceWorkers"
              :key="worker.id"
              :label="worker.realName"
              :value="worker.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="转派原因">
          <el-input
            v-model="transferForm.reason"
            type="textarea"
            :rows="3"
            placeholder="请填写转派原因"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="transferDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="transferring" @click="submitTransfer">
          确认转派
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
const loading = ref(false)
const maintenanceWorkers = ref<any[]>([])
const searchParams = reactive({
  status: ''
})

const completeDialogVisible = ref(false)
const completing = ref(false)
const transferDialogVisible = ref(false)
const transferring = ref(false)
const currentOrderId = ref<number | null>(null)

const completeForm = reactive({
  solution: '',
  materialsUsed: '',
  laborHours: 0
})

const transferForm = reactive({
  targetTechnicianId: null as number | null,
  reason: ''
})

const filteredOrders = computed(() => {
  if (!searchParams.status) {
    return orders.value
  }
  return orders.value.filter(o => o.status === searchParams.status)
})

const getStatusType = (status: string) => {
  const typeMap: Record<string, string> = {
    'ASSIGNED': 'primary',
    'IN_PROGRESS': 'info',
    'COMPLETED': 'success',
    'EVALUATED': 'success',
    'CLOSED': 'info'
  }
  return typeMap[status] || 'info'
}

const getStatusText = (status: string) => {
  const textMap: Record<string, string> = {
    'ASSIGNED': '已派单',
    'IN_PROGRESS': '维修中',
    'COMPLETED': '已完成',
    'EVALUATED': '已评价',
    'CLOSED': '已关闭'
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
    orders.value = await repairOrderApi.getMyAssigned()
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

const handleStart = async (row: any) => {
  try {
    await ElMessageBox.confirm('确定要开始维修吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.startRepair(row.id)
    ElMessage.success('已开始维修')
    loadOrders()
  } catch {
  }
}

const handleComplete = (row: any) => {
  currentOrderId.value = row.id
  completeForm.solution = ''
  completeForm.materialsUsed = ''
  completeForm.laborHours = 0
  completeDialogVisible.value = true
}

const submitComplete = async () => {
  if (!currentOrderId.value) return
  
  completing.value = true
  try {
    await repairOrderApi.completeRepair(currentOrderId.value, {
      solution: completeForm.solution,
      materialsUsed: completeForm.materialsUsed,
      laborHours: completeForm.laborHours
    })
    ElMessage.success('维修已完成')
    completeDialogVisible.value = false
    loadOrders()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  } finally {
    completing.value = false
  }
}

const handleTransfer = (row: any) => {
  currentOrderId.value = row.id
  transferForm.targetTechnicianId = null
  transferForm.reason = ''
  transferDialogVisible.value = true
}

const submitTransfer = async () => {
  if (!currentOrderId.value) return
  if (!transferForm.targetTechnicianId) {
    ElMessage.warning('请选择目标维修人员')
    return
  }
  if (!transferForm.reason) {
    ElMessage.warning('请填写转派原因')
    return
  }
  
  transferring.value = true
  try {
    await repairOrderApi.transfer(currentOrderId.value, {
      targetTechnicianId: transferForm.targetTechnicianId!,
      reason: transferForm.reason
    })
    ElMessage.success('转派成功')
    transferDialogVisible.value = false
    loadOrders()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '转派失败')
  } finally {
    transferring.value = false
  }
}

onMounted(() => {
  loadOrders()
  loadMaintenanceWorkers()
})
</script>

<style scoped lang="scss">
.assigned-repairs-page {
}
</style>
