<template>
  <div class="inventory-page">
    <h3 class="page-title">耗材库存</h3>
    
    <div class="card-container">
      <div class="search-form">
        <div class="search-item">
          <el-input
            v-model="searchKeyword"
            placeholder="搜索物品名称/编码"
            style="width: 200px"
            clearable
          />
        </div>
        <div class="search-item">
          <el-button type="primary" @click="loadInventory">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </div>
        <div class="search-item" style="margin-left: auto;">
          <el-button type="primary" @click="handleAdd" v-if="userStore.isAdmin">
            <el-icon><Plus /></el-icon>
            新增库存
          </el-button>
        </div>
      </div>
      
      <el-alert
        v-if="lowStockItems.length > 0"
        title="库存预警"
        type="warning"
        :closable="false"
        style="margin-bottom: 16px;"
      >
        <template #default>
          <span>有 {{ lowStockItems.length }} 种物品库存不足，请及时补充。</span>
          <el-button text type="primary" @click="showLowStock = !showLowStock">
            {{ showLowStock ? '收起' : '查看详情' }}
          </el-button>
        </template>
      </el-alert>
      
      <el-table v-if="showLowStock" :data="lowStockItems" style="width: 100%; margin-bottom: 20px;">
        <el-table-column prop="itemCode" label="物品编码" width="120" />
        <el-table-column prop="name" label="物品名称" min-width="150" />
        <el-table-column prop="quantity" label="当前库存" width="100">
          <template #default="scope">
            <span style="color: #f56c6c; font-weight: bold;">{{ scope.row.quantity }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="minStock" label="最低库存" width="100" />
      </el-table>
      
      <el-table :data="filteredInventory" style="width: 100%" v-loading="loading">
        <el-table-column prop="itemCode" label="物品编码" width="120" />
        <el-table-column prop="name" label="物品名称" min-width="150" />
        <el-table-column prop="category" label="分类" width="100" />
        <el-table-column prop="specifications" label="规格" width="120" />
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column prop="quantity" label="库存数量" width="100">
          <template #default="scope">
            <span :style="{ color: scope.row.quantity <= scope.row.minStock ? '#f56c6c' : '#333', fontWeight: scope.row.quantity <= scope.row.minStock ? 'bold' : 'normal' }">
              {{ scope.row.quantity }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="minStock" label="最低库存" width="80" />
        <el-table-column prop="maxStock" label="最高库存" width="80" />
        <el-table-column prop="unitPrice" label="单价" width="100">
          <template #default="scope">
            {{ scope.row.unitPrice ? '¥' + scope.row.unitPrice : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="supplier" label="供应商" width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right" v-if="userStore.isAdmin">
          <template #default="scope">
            <el-button text type="primary" @click="handleEdit(scope.row)">
              编辑
            </el-button>
            <el-button text type="success" @click="handleStock(scope.row, 1)">
              入库
            </el-button>
            <el-button text type="warning" @click="handleStock(scope.row, -1)">
              出库
            </el-button>
            <el-button text type="danger" @click="handleDelete(scope.row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-empty v-if="inventory.length === 0 && !loading" description="暂无库存数据" />
    </div>
    
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑库存' : '新增库存'"
      width="500px"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
      >
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="物品编码" prop="itemCode">
              <el-input v-model="form.itemCode" placeholder="请输入物品编码" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="物品名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入物品名称" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择分类" style="width: 100%">
                <el-option label="电子配件" value="电子配件" />
                <el-option label="工具耗材" value="工具耗材" />
                <el-option label="清洁用品" value="清洁用品" />
                <el-option label="办公耗材" value="办公耗材" />
                <el-option label="其他" value="其他" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单位" prop="unit">
              <el-select v-model="form.unit" placeholder="请选择单位" style="width: 100%">
                <el-option label="个" value="个" />
                <el-option label="件" value="件" />
                <el-option label="套" value="套" />
                <el-option label="箱" value="箱" />
                <el-option label="瓶" value="瓶" />
                <el-option label="米" value="米" />
                <el-option label="千克" value="千克" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="库存数量" prop="quantity">
              <el-input-number v-model="form.quantity" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最低库存" prop="minStock">
              <el-input-number v-model="form.minStock" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="最高库存" prop="maxStock">
              <el-input-number v-model="form.maxStock" :min="0" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单价" prop="unitPrice">
              <el-input-number v-model="form.unitPrice" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        
        <el-form-item label="规格" prop="specifications">
          <el-input v-model="form.specifications" placeholder="请输入规格" />
        </el-form-item>
        
        <el-form-item label="供应商" prop="supplier">
          <el-input v-model="form.supplier" placeholder="请输入供应商" />
        </el-form-item>
        
        <el-form-item label="备注" prop="remarks">
          <el-input v-model="form.remarks" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">
          保存
        </el-button>
      </template>
    </el-dialog>
    
    <el-dialog
      v-model="stockDialogVisible"
      :title="stockChange > 0 ? '入库' : '出库'"
      width="400px"
    >
      <el-form label-width="80px">
        <el-form-item label="物品名称">
          <span>{{ currentStockItem?.name }}</span>
        </el-form-item>
        <el-form-item label="当前库存">
          <span>{{ currentStockItem?.quantity }}</span>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="stockQuantity" :min="1" style="width: 100%" />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="stockDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="stocking" @click="submitStockChange">
          确认
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { inventoryApi } from '@/api'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'

const userStore = useUserStore()

const inventory = ref<any[]>([])
const loading = ref(false)
const searchKeyword = ref('')
const showLowStock = ref(false)

const dialogVisible = ref(false)
const isEdit = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()

const stockDialogVisible = ref(false)
const stockChange = ref(0)
const stockQuantity = ref(1)
const currentStockItem = ref<any>(null)
const stocking = ref(false)

const form = reactive({
  id: null as number | null,
  itemCode: '',
  name: '',
  category: '',
  unit: '个',
  specifications: '',
  quantity: 0,
  minStock: 10,
  maxStock: 100,
  unitPrice: null as number | null,
  supplier: '',
  remarks: ''
})

const rules: FormRules = {
  itemCode: [{ required: true, message: '请输入物品编码', trigger: 'blur' }],
  name: [{ required: true, message: '请输入物品名称', trigger: 'blur' }]
}

const filteredInventory = computed(() => {
  if (!searchKeyword.value) {
    return inventory.value
  }
  const keyword = searchKeyword.value.toLowerCase()
  return inventory.value.filter(i => 
    i.name.toLowerCase().includes(keyword) || 
    i.itemCode.toLowerCase().includes(keyword)
  )
})

const lowStockItems = computed(() => {
  return inventory.value.filter(i => i.quantity <= i.minStock)
})

const loadInventory = async () => {
  loading.value = true
  try {
    inventory.value = await inventoryApi.getAll()
  } catch (error) {
    ElMessage.error('加载数据失败')
  } finally {
    loading.value = false
  }
}

const resetSearch = () => {
  searchKeyword.value = ''
  loadInventory()
}

const resetForm = () => {
  form.id = null
  form.itemCode = ''
  form.name = ''
  form.category = ''
  form.unit = '个'
  form.specifications = ''
  form.quantity = 0
  form.minStock = 10
  form.maxStock = 100
  form.unitPrice = null
  form.supplier = ''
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
  form.itemCode = row.itemCode
  form.name = row.name
  form.category = row.category || ''
  form.unit = row.unit || '个'
  form.specifications = row.specifications || ''
  form.quantity = row.quantity || 0
  form.minStock = row.minStock || 10
  form.maxStock = row.maxStock || 100
  form.unitPrice = row.unitPrice
  form.supplier = row.supplier || ''
  form.remarks = row.remarks || ''
  dialogVisible.value = true
}

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要删除物品 "${row.name}" 吗？`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await inventoryApi.delete(row.id)
    ElMessage.success('删除成功')
    loadInventory()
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
          await inventoryApi.update(form.id, form)
          ElMessage.success('更新成功')
        } else {
          await inventoryApi.create(form)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        loadInventory()
      } catch (error: any) {
        ElMessage.error(error.response?.data?.message || '操作失败')
      } finally {
        saving.value = false
      }
    }
  })
}

const handleStock = (row: any, change: number) => {
  currentStockItem.value = row
  stockChange.value = change
  stockQuantity.value = 1
  stockDialogVisible.value = true
}

const submitStockChange = async () => {
  if (!currentStockItem.value) return
  
  const actualChange = stockQuantity.value * stockChange.value
  
  if (stockChange.value < 0 && currentStockItem.value.quantity + actualChange < 0) {
    ElMessage.warning('库存不足')
    return
  }
  
  stocking.value = true
  try {
    await inventoryApi.updateStock(currentStockItem.value.id, actualChange)
    ElMessage.success(stockChange.value > 0 ? '入库成功' : '出库成功')
    stockDialogVisible.value = false
    loadInventory()
  } catch (error: any) {
    ElMessage.error(error.response?.data?.message || '操作失败')
  } finally {
    stocking.value = false
  }
}

onMounted(() => {
  loadInventory()
})
</script>

<style scoped lang="scss">
.inventory-page {
}
</style>
