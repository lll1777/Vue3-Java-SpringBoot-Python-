<template>
  <div class="my-repairs-page">
    <h3 class="page-title">我的报修</h3>
    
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
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column prop="faultCategory" label="故障类型" width="120" />
        <el-table-column prop="location" label="位置" width="150" show-overflow-tooltip />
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
        <el-table-column prop="urgencyCount" label="催单次数" width="90" align="center">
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
              v-if="canUrge(scope.row)"
              text
              type="warning"
              @click="handleUrge(scope.row)"
            >
              催单
            </el-button>
            <el-button
              v-if="canCancel(scope.row)"
              text
              type="danger"
              @click="handleCancel(scope.row)"
            >
              取消
            </el-button>
            <el-button
              v-if="canEvaluate(scope.row)"
              text
              type="success"
              @click="handleEvaluate(scope.row)"
            >
              评价
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="orders.length === 0 && !loading" description="暂无报修记录" />
    </div>
    
    <el-dialog
      v-model="evaluateDialogVisible"
      title="评价维修"
      width="500px"
    >
      <el-form :model="evaluateForm" label-width="80px">
        <el-form-item label="评分">
          <el-rate v-model="evaluateForm.rating" show-text :texts="rateTexts" />
        </el-form-item>
        <el-form-item label="评价内容">
          <el-input
            v-model="evaluateForm.comment"
            type="textarea"
            :rows="4"
            placeholder="请输入评价内容（可选）"
          />
        </el-form-item>
        <el-form-item label="服务评价">
          <el-checkbox-group v-model="evaluateForm.tags">
            <el-checkbox label="onTime">准时</el-checkbox>
            <el-checkbox label="professional">专业</el-checkbox>
            <el-checkbox label="friendly">态度好</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="evaluateDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="evaluating" @click="submitEvaluation">
          提交评价
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { repairOrderApi, evaluationApi } from '@/api'
import { ElMessage, ElMessageBox, type UploadFile } from 'element-plus'
import dayjs from 'dayjs'

const router = useRouter()

const orders = ref<any[]>([])
const loading = ref(false)
const searchParams = reactive({
  status: ''
})

const evaluateDialogVisible = ref(false)
const evaluating = ref(false)
const currentEvaluateOrder = ref<any>(null)

const evaluateForm = reactive({
  rating: 5,
  comment: '',
  tags: [] as string[]
})

const rateTexts = ['极差', '失望', '一般', '满意', '惊喜']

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

const canUrge = (row: any) => {
  return ['PENDING', 'ASSIGNED', 'IN_PROGRESS'].includes(row.status)
}

const canCancel = (row: any) => {
  return ['PENDING', 'ASSIGNED'].includes(row.status)
}

const canEvaluate = (row: any) => {
  return row.status === 'COMPLETED'
}

const loadOrders = async () => {
  loading.value = true
  try {
    orders.value = await repairOrderApi.getMySubmitted()
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const resetSearch = () => {
  searchParams.status = ''
  loadOrders()
}

const viewDetail = (id: number) => {
  router.push(`/repair/detail/${id}`)
}

const handleUrge = async (row: any) => {
  try {
    await ElMessageBox.confirm('确定要催单吗？催单会提高工单优先级。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.urge(row.id)
    ElMessage.success('催单成功')
    loadOrders()
  } catch {
  }
}

const handleCancel = async (row: any) => {
  try {
    await ElMessageBox.confirm('确定要取消该报修单吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.cancel(row.id)
    ElMessage.success('已取消')
    loadOrders()
  } catch {
  }
}

const handleEvaluate = (row: any) => {
  currentEvaluateOrder.value = row
  evaluateForm.rating = 5
  evaluateForm.comment = ''
  evaluateForm.tags = []
  evaluateDialogVisible.value = true
}

const submitEvaluation = async () => {
  if (!evaluateForm.rating) {
    ElMessage.warning('请选择评分')
    return
  }
  
  evaluating.value = true
  try {
    const data = {
      repairOrderId: currentEvaluateOrder.value.id,
      rating: evaluateForm.rating,
      comment: evaluateForm.comment,
      onTime: evaluateForm.tags.includes('onTime'),
      professional: evaluateForm.tags.includes('professional'),
      friendly: evaluateForm.tags.includes('friendly')
    }
    await evaluationApi.create(data)
    ElMessage.success('评价成功')
    evaluateDialogVisible.value = false
    loadOrders()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '评价失败')
  } finally {
    evaluating.value = false
  }
}

onMounted(() => {
  loadOrders()
})
</script>

<style scoped lang="scss">
.my-repairs-page {
}
</style>
