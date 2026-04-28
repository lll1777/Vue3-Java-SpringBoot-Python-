<template>
  <div class="detail-page">
    <el-page-header @back="goBack">
      <template #content>
        <span>报修详情</span>
      </template>
    </el-page-header>
    
    <div class="detail-content" v-if="order">
      <el-row :gutter="20">
        <el-col :span="16">
          <div class="card-container">
            <h4 style="margin-bottom: 16px;">基本信息</h4>
            
            <div class="detail-row">
              <span class="detail-label">工单号：</span>
              <span class="detail-value">{{ order.orderNumber }}</span>
            </div>
            
            <div class="detail-row">
              <span class="detail-label">标题：</span>
              <span class="detail-value">{{ order.title }}</span>
            </div>
            
            <div class="detail-row">
              <span class="detail-label">故障分类：</span>
              <span class="detail-value">{{ order.faultCategory }}</span>
            </div>
            
            <div class="detail-row">
              <span class="detail-label">优先级：</span>
              <span class="detail-value">
                <el-tag :type="getPriorityType(order.priority)">
                  {{ getPriorityText(order.priority) }}
                </el-tag>
              </span>
            </div>
            
            <div class="detail-row">
              <span class="detail-label">状态：</span>
              <span class="detail-value">
                <el-tag :type="getStatusType(order.status)">
                  {{ getStatusText(order.status) }}
                </el-tag>
              </span>
            </div>
            
            <div class="detail-row">
              <span class="detail-label">位置：</span>
              <span class="detail-value">{{ order.location || '-' }}</span>
            </div>
            
            <div class="detail-row">
              <span class="detail-label">联系方式：</span>
              <span class="detail-value">{{ order.contactInfo || '-' }}</span>
            </div>
            
            <div class="detail-row" v-if="order.urgencyCount > 0">
              <span class="detail-label">催单次数：</span>
              <span class="detail-value" style="color: #f56c6c; font-weight: bold;">
                {{ order.urgencyCount }} 次
              </span>
            </div>
            
            <div class="detail-row" style="margin-top: 16px;">
              <span class="detail-label">故障描述：</span>
              <span class="detail-value">{{ order.description || '-' }}</span>
            </div>
            
            <div class="detail-row" v-if="order.solution">
              <span class="detail-label">维修方案：</span>
              <span class="detail-value">{{ order.solution }}</span>
            </div>
            
            <div class="detail-row" v-if="order.materialsUsed">
              <span class="detail-label">使用耗材：</span>
              <span class="detail-value">{{ order.materialsUsed }}</span>
            </div>
            
            <div class="detail-row" v-if="order.laborHours">
              <span class="detail-label">工时：</span>
              <span class="detail-value">{{ order.laborHours }} 小时</span>
            </div>
          </div>
          
          <div class="card-container" style="margin-top: 20px;">
            <h4 style="margin-bottom: 16px;">处理人员</h4>
            
            <div class="detail-row">
              <span class="detail-label">提交人：</span>
              <span class="detail-value">{{ order.submitterName || '-' }}</span>
            </div>
            
            <div class="detail-row">
              <span class="detail-label">维修人员：</span>
              <span class="detail-value">{{ order.assignedToName || '-' }}</span>
            </div>
          </div>
          
          <div class="card-container" style="margin-top: 20px;">
            <h4 style="margin-bottom: 16px;">时间线</h4>
            
            <el-timeline>
              <el-timeline-item
                v-for="(history, index) in statusHistories"
                :key="index"
                :timestamp="formatDate(history.createdAt)"
                placement="top"
              >
                <el-card>
                  <h4>{{ getStatusText(history.toStatus) }}</h4>
                  <p>{{ history.remark || '状态变更' }}</p>
                  <p v-if="history.operator" style="color: #999; font-size: 12px;">
                    操作人：{{ history.operator.realName }}
                  </p>
                </el-card>
              </el-timeline-item>
            </el-timeline>
            
            <el-empty v-if="statusHistories.length === 0" description="暂无状态记录" />
          </div>
        </el-col>
        
        <el-col :span="8">
          <div class="card-container">
            <h4 style="margin-bottom: 16px;">操作</h4>
            
            <div class="action-buttons" style="flex-direction: column;">
              <el-button
                v-if="canUrge"
                type="warning"
                @click="handleUrge"
                style="width: 100%; margin-bottom: 8px;"
              >
                催单
              </el-button>
              <el-button
                v-if="canCancel"
                type="danger"
                @click="handleCancel"
                style="width: 100%; margin-bottom: 8px;"
              >
                取消报修
              </el-button>
              <el-button
                v-if="canEvaluate"
                type="success"
                @click="handleEvaluate"
                style="width: 100%; margin-bottom: 8px;"
              >
                评价
              </el-button>
              <el-button
                v-if="userStore.isMaintenance && canStart"
                type="primary"
                @click="handleStart"
                style="width: 100%; margin-bottom: 8px;"
              >
                开始维修
              </el-button>
              <el-button
                v-if="userStore.isMaintenance && canComplete"
                type="success"
                @click="handleComplete"
                style="width: 100%; margin-bottom: 8px;"
              >
                完成维修
              </el-button>
              <el-button
                v-if="userStore.isMaintenance && canTransfer"
                @click="handleTransfer"
                style="width: 100%; margin-bottom: 8px;"
              >
                转派
              </el-button>
            </div>
          </div>
          
          <div class="card-container" style="margin-top: 20px;">
            <h4 style="margin-bottom: 16px;">时间信息</h4>
            
            <div class="detail-row">
              <span class="detail-label">提交时间：</span>
              <span class="detail-value">{{ formatDate(order.submittedAt) }}</span>
            </div>
            
            <div class="detail-row" v-if="order.assignedAt">
              <span class="detail-label">派单时间：</span>
              <span class="detail-value">{{ formatDate(order.assignedAt) }}</span>
            </div>
            
            <div class="detail-row" v-if="order.startedAt">
              <span class="detail-label">开始时间：</span>
              <span class="detail-value">{{ formatDate(order.startedAt) }}</span>
            </div>
            
            <div class="detail-row" v-if="order.completedAt">
              <span class="detail-label">完成时间：</span>
              <span class="detail-value">{{ formatDate(order.completedAt) }}</span>
            </div>
          </div>
        </el-col>
      </el-row>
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
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { repairOrderApi, evaluationApi, userApi } from '@/api'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const orderId = computed(() => Number(route.params.id))

const order = ref<any>(null)
const statusHistories = ref<any[]>([])
const maintenanceWorkers = ref<any[]>([])

const evaluateDialogVisible = ref(false)
const evaluating = ref(false)
const completeDialogVisible = ref(false)
const completing = ref(false)
const transferDialogVisible = ref(false)
const transferring = ref(false)

const evaluateForm = reactive({
  rating: 5,
  comment: '',
  tags: [] as string[]
})

const completeForm = reactive({
  solution: '',
  materialsUsed: '',
  laborHours: 0
})

const transferForm = reactive({
  targetTechnicianId: null as number | null,
  reason: ''
})

const rateTexts = ['极差', '失望', '一般', '满意', '惊喜']

const canUrge = computed(() => {
  if (!order.value) return false
  return ['PENDING', 'ASSIGNED', 'IN_PROGRESS'].includes(order.value.status)
})

const canCancel = computed(() => {
  if (!order.value) return false
  return ['PENDING', 'ASSIGNED'].includes(order.value.status)
})

const canEvaluate = computed(() => {
  if (!order.value) return false
  return order.value.status === 'COMPLETED'
})

const canStart = computed(() => {
  if (!order.value) return false
  return order.value.status === 'ASSIGNED'
})

const canComplete = computed(() => {
  if (!order.value) return false
  return order.value.status === 'IN_PROGRESS'
})

const canTransfer = computed(() => {
  if (!order.value) return false
  return ['ASSIGNED', 'IN_PROGRESS'].includes(order.value.status)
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

const goBack = () => {
  router.back()
}

const loadOrder = async () => {
  try {
    order.value = await repairOrderApi.getById(orderId.value)
    statusHistories.value = await repairOrderApi.getStatusHistory(orderId.value)
  } catch (error) {
    ElMessage.error('加载数据失败')
  }
}

const loadMaintenanceWorkers = async () => {
  try {
    maintenanceWorkers.value = await userApi.getMaintenanceWorkers()
  } catch (error) {
    console.error('加载维修人员列表失败', error)
  }
}

const handleUrge = async () => {
  try {
    await ElMessageBox.confirm('确定要催单吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.urge(orderId.value)
    ElMessage.success('催单成功')
    loadOrder()
  } catch {
  }
}

const handleCancel = async () => {
  try {
    await ElMessageBox.confirm('确定要取消该报修单吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.cancel(orderId.value)
    ElMessage.success('已取消')
    loadOrder()
  } catch {
  }
}

const handleEvaluate = () => {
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
      repairOrderId: orderId.value,
      rating: evaluateForm.rating,
      comment: evaluateForm.comment,
      onTime: evaluateForm.tags.includes('onTime'),
      professional: evaluateForm.tags.includes('professional'),
      friendly: evaluateForm.tags.includes('friendly')
    }
    await evaluationApi.create(data)
    ElMessage.success('评价成功')
    evaluateDialogVisible.value = false
    loadOrder()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '评价失败')
  } finally {
    evaluating.value = false
  }
}

const handleStart = async () => {
  try {
    await ElMessageBox.confirm('确定要开始维修吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await repairOrderApi.startRepair(orderId.value)
    ElMessage.success('已开始维修')
    loadOrder()
  } catch {
  }
}

const handleComplete = () => {
  completeForm.solution = ''
  completeForm.materialsUsed = ''
  completeForm.laborHours = 0
  completeDialogVisible.value = true
}

const submitComplete = async () => {
  completing.value = true
  try {
    await repairOrderApi.completeRepair(orderId.value, {
      solution: completeForm.solution,
      materialsUsed: completeForm.materialsUsed,
      laborHours: completeForm.laborHours
    })
    ElMessage.success('维修已完成')
    completeDialogVisible.value = false
    loadOrder()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  } finally {
    completing.value = false
  }
}

const handleTransfer = () => {
  transferForm.targetTechnicianId = null
  transferForm.reason = ''
  transferDialogVisible.value = true
}

const submitTransfer = async () => {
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
    await repairOrderApi.transfer(orderId.value, {
      targetTechnicianId: transferForm.targetTechnicianId!,
      reason: transferForm.reason
    })
    ElMessage.success('转派成功')
    transferDialogVisible.value = false
    loadOrder()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '转派失败')
  } finally {
    transferring.value = false
  }
}

onMounted(() => {
  loadOrder()
  if (userStore.isMaintenance) {
    loadMaintenanceWorkers()
  }
})
</script>

<style scoped lang="scss">
.detail-page {
  .detail-content {
    margin-top: 20px;
  }
}
</style>
