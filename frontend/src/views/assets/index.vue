<template>
  <div class="assets-page">
    <h3 class="page-title">资产台账</h3>
    
    <div class="card-container">
      <div class="search-form">
        <div class="search-item">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索资产名称/编码"
            style="width: 200px"
            clearable
          />
        </div>
        <div class="search-item">
          <el-select v-model="searchStatus" placeholder="全部状态" clearable style="width: 120px">
            <el-option label="正常" value="NORMAL" />
            <el-option label="维修中" value="IN_MAINTENANCE" />
            <el-option label="故障" value="FAULTY" />
            <el-option label="报废" value="SCRAPPED" />
          </el-select>
        </div>
        <div class="search-item">
          <el-button type="primary" @click="loadAssets">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </div>
        <div class="search-item" style="margin-left: auto;">
          <el-button type="primary" @click="handleAdd" v-if="userStore.isAdmin">
            <el-icon><Plus /></el-icon>
            新增资产
          </el-button>
        </div>
      </div>
      
      <el-table :data="filteredAssets" style="width: 100%" v-loading="loading">
        <el-table-column prop="assetCode" label="资产编码" width="150" />
        <el-table-column prop="name" label="资产名称" min-width="150" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column prop="model" label="型号" width="120" />
        <el-table-column prop="location" label="存放位置" width="150" show-overflow-tooltip />
        <el-table-column prop="department" label="所属部门" width="120" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)" size="small">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="purchaseDate" label="购置日期" width="120">
          <template #default="scope">
            {{ scope.row.purchaseDate || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="purchasePrice" label="购置价格" width="100">
          <template #default="scope">
            {{ scope.row.purchasePrice ? '¥' + scope.row.purchasePrice : '-' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right" v-if="userStore.isAdmin">
          <template #default="scope">
            <el-button text type="primary" @click="handleEdit(scope.row)">
              编辑
            </el-button>
            <el-button text type="danger" @click="handleDelete(scope.row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="assets.length === 0 && !loading" description="暂无资产数据" />
    </div>
    
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑资产' : '新增资产'"
      width="600px"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="资产编码" prop="assetCode">
              <el-input v-model="form.assetCode" placeholder="请输入资产编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="资产名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入资产名称" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
                <el-option label="电子设备" value="电子设备" />
                <el-option label="办公家具" value="办公家具" />
                <el-option label="机械设备" value="机械设备" />
                <el-option label="实验设备" value="实验设备" />
                <el-option label="其他" value="其他" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="型号" prop="model">
              <el-input v-model="form.model" placeholder="请输入型号" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="存放位置" prop="location">
              <el-input v-model="form.location" placeholder="请输入存放位置" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="所属部门" prop="department">
              <el-input v-model="form.department" placeholder="请输入所属部门" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" placeholder="请选择状态" style="width: 100%">
                <el-option label="正常" value="NORMAL" />
                <el-option label="维修中" value="IN_MAINTENANCE" />
                <el-option label="故障" value="FAULTY" />
                <el-option label="报废" value="SCRAPPED" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="购置日期" prop="purchaseDate">
              <el-date-picker
                v-model="form.purchaseDate"
                type="date"
                placeholder="选择日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="购置价格" prop="purchasePrice">
              <el-input-number v-model="form.purchasePrice" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="责任人" prop="responsiblePersonId">
              <el-select
                v-model="form.responsiblePersonId"
                placeholder="请选择责任人"
                style="width: 100%"
                filterable
                clearable
              >
                <el-option
                  v-for="user in users"
                  :key="user.id"
                  :label="user.realName"
                  :value="user.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="规格说明" prop="specifications">
          <el-input
            v-model="form.specifications"
            type="textarea"
            :rows="2"
            placeholder="请输入规格说明"
          />
        </el-form-item>
        
        <el-form-item label="保修信息" prop="warrantyInfo">
          <el-input
            v-model="form.warrantyInfo"
            type="textarea"
            :rows="2"
            placeholder="请输入保修信息"
          />
        </el-form-item>
        
        <el-form-item label="备注" prop="remarks">
          <el-input
            v-model="form.remarks"
            type="textarea"
            :rows="2"
            placeholder="请输入备注"
          />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">
          保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { assetApi, userApi } from '@/api'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'

const userStore = useUserStore()

const assets = ref<any[]>([])
const users = ref<any[]>([])
const loading = ref(false)
const searchKeyword = ref('')
const searchStatus = ref('')

const dialogVisible = ref(false)
const isEdit = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

const form = reactive({
  id: null as number | null,
  assetCode: '',
  name: '',
  category: '',
  model: '',
  serialNumber: '',
  purchaseDate: '',
  purchasePrice: null as number | null,
  location: '',
  department: '',
  status: 'NORMAL',
  responsiblePersonId: null as number | null,
  specifications: '',
  warrantyInfo: '',
  remarks: ''
})

const rules: FormRules = {
  assetCode: [{ required: true, message: '请输入资产编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入资产名称', trigger: 'blur' }]
}

const filteredAssets = computed(() => {
  let result = assets.value
  
  if (searchKeyword.value) {
    const keyword = searchKeyword.value.toLowerCase()
    result = result.filter(a => 
      a.name.toLowerCase().includes(keyword) || 
      a.assetCode.toLowerCase().includes(keyword)
    )
  }
  
  if (searchStatus.value) {
    result = result.filter(a => a.status === searchStatus.value)
  }
  
  return result
})

const getStatusType = (status: string) => {
  const typeMap: Record<string, string> = {
    'NORMAL': 'success',
    'IN_MAINTENANCE': 'warning',
    'FAULTY': 'danger',
    'SCRAPPED': 'info'
  }
  return typeMap[status] || 'info'
}

const getStatusText = (status: string) => {
  const textMap: Record<string, string> = {
    'NORMAL': '正常',
    'IN_MAINTENANCE': '维修中',
    'FAULTY': '故障',
    'SCRAPPED': '报废'
  }
  return textMap[status] || status
}

const loadAssets = async () => {
  loading.value = true
  try {
    assets.value = await assetApi.getAll()
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const loadUsers = async () => {
  try {
    users.value = await userApi.getAllUsers()
  } catch (error) {
    console.error('加载用户列表失败', error)
  }
}

const resetSearch = () => {
  searchKeyword.value = ''
  searchStatus.value = ''
  loadAssets()
}

const resetForm = () => {
  form.id = null
  form.assetCode = ''
  form.name = ''
  form.category = ''
  form.model = ''
  form.serialNumber = ''
  form.purchaseDate = ''
  form.purchasePrice = null
  form.location = ''
  form.department = ''
  form.status = 'NORMAL'
  form.responsiblePersonId = null
  form.specifications = ''
  form.warrantyInfo = ''
  form.remarks = ''
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (row: any) => {
  isEdit.value = true
  form.id = row.id
  form.assetCode = row.assetCode
  form.name = row.name
  form.category = row.category || ''
  form.model = row.model || ''
  form.serialNumber = row.serialNumber || ''
  form.purchaseDate = row.purchaseDate || ''
  form.purchasePrice = row.purchasePrice
  form.location = row.location || ''
  form.department = row.department || ''
  form.status = row.status || 'NORMAL'
  form.responsiblePersonId = row.responsiblePersonId
  form.specifications = row.specifications || ''
  form.warrantyInfo = row.warrantyInfo || ''
  form.remarks = row.remarks || ''
  dialogVisible.value = true
}

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要删除资产 "${row.name}" 吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await assetApi.delete(row.id)
    ElMessage.success('删除成功')
    loadAssets()
  } catch {
  }
}

const handleSave = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      saving.value = true
      try {
        if (isEdit.value && form.id) {
          await assetApi.update(form.id, form)
          ElMessage.success('更新成功')
        } else {
          await assetApi.create(form)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        loadAssets()
      } catch (error: any) {
        ElMessage.error(error.response?.data?.message || '操作失败')
      } finally {
        saving.value = false
      }
    }
  })
}

onMounted(() => {
  loadAssets()
  if (userStore.isAdmin) {
    loadUsers()
  }
})
</script>

<style scoped lang="scss">
.assets-page {
}
</style>
