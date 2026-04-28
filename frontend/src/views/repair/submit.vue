<template>
  <div class="submit-page">
    <h3 class="page-title">报修提交</h3>
    
    <div class="card-container form-container">
      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        label-position="right"
      >
        <el-form-item label="报修标题" prop="title">
          <el-input
            v-model="form.title"
            placeholder="请输入报修标题"
            maxlength="50"
            show-word-limit
          />
        </el-form-item>
        
        <el-form-item label="故障分类" prop="faultCategory">
          <el-select
            v-model="form.faultCategory"
            placeholder="请选择故障分类"
            style="width: 100%"
            filterable
            @change="onCategoryChange"
          >
            <el-option
              v-for="category in faultCategories"
              :key="category.code"
              :label="category.name"
              :value="category.name"
            />
          </el-select>
          <div class="category-hint" v-if="aiSuggestions.length > 0">
            <el-tag type="info">AI 推荐</el-tag>
            <span v-for="(sug, idx) in aiSuggestions" :key="idx" class="suggestion-tag">
              {{ sug.category }} ({{ (sug.confidence * 100).toFixed(0) }}%)
            </span>
          </div>
        </el-form-item>
        
        <el-form-item label="故障描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            placeholder="请详细描述故障情况"
            :rows="5"
            maxlength="500"
            show-word-limit
            @blur="analyzeDescription"
          />
        </el-form-item>
        
        <el-form-item label="优先级" prop="priority">
          <el-radio-group v-model="form.priority">
            <el-radio value="LOW">低</el-radio>
            <el-radio value="NORMAL">普通</el-radio>
            <el-radio value="HIGH">高</el-radio>
            <el-radio value="URGENT">紧急</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <el-form-item label="所在位置" prop="location">
          <el-input
            v-model="form.location"
            placeholder="请输入具体位置，如：教学楼A座302室"
          />
        </el-form-item>
        
        <el-form-item label="联系方式" prop="contactInfo">
          <el-input
            v-model="form.contactInfo"
            placeholder="请输入联系电话"
          />
        </el-form-item>
        
        <el-form-item label="关联资产">
          <el-select
            v-model="form.assetId"
            placeholder="选择关联的资产（可选）"
            style="width: 100%"
            clearable
            filterable
          >
            <el-option
              v-for="asset in assets"
              :key="asset.id"
              :label="`${asset.assetCode} - ${asset.name}`"
              :value="asset.id"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="上传图片">
          <el-upload
            class="image-uploader"
            action="#"
            :auto-upload="false"
            :on-change="handleImageChange"
            :on-remove="handleImageRemove"
            :file-list="fileList"
            list-type="picture-card"
            :limit="5"
          >
            <el-icon><Plus /></el-icon>
            <template #tip>
              <div class="el-upload__tip">最多上传5张图片</div>
            </template>
          </el-upload>
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSubmit" size="large">
            提交报修
          </el-button>
          <el-button @click="resetForm" size="large">重置</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { repairOrderApi, faultCategoryApi, assetApi, aiApi } from '@/api'
import { ElMessage, type FormInstance, type FormRules, type UploadFile, type UploadFiles } from 'element-plus'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)

const faultCategories = ref<any[]>([])
const assets = ref<any[]>([])
const fileList = ref<UploadFile[]>([])
const imageUrls = ref<string>('')
const aiSuggestions = ref<any[]>([])

const form = reactive({
  title: '',
  description: '',
  faultCategory: '',
  priority: 'NORMAL',
  location: '',
  contactInfo: '',
  assetId: null as number | null
})

const rules: FormRules = {
  title: [
    { required: true, message: '请输入报修标题', trigger: 'blur' },
    { min: 5, max: 50, message: '标题长度在 5 到 50 个字符', trigger: 'blur' }
  ],
  faultCategory: [
    { required: true, message: '请选择故障分类', trigger: 'change' }
  ],
  description: [
    { required: true, message: '请输入故障描述', trigger: 'blur' },
    { min: 10, message: '故障描述至少10个字符', trigger: 'blur' }
  ]
}

const loadFaultCategories = async () => {
  try {
    faultCategories.value = await faultCategoryApi.getEnabled()
  } catch (error) {
    console.error('加载故障分类失败', error)
  }
}

const loadAssets = async () => {
  try {
    assets.value = await assetApi.getAll()
  } catch (error) {
    console.error('加载资产列表失败', error)
  }
}

const analyzeDescription = async () => {
  if (!form.title || form.title.length < 5) return
  
  try {
    const result = await aiApi.classifyFault(form.title, form.description)
    aiSuggestions.value = result.suggested_categories || []
    
    if (aiSuggestions.value.length > 0 && !form.faultCategory) {
      form.faultCategory = aiSuggestions.value[0].category
    }
  } catch (error) {
    console.error('AI 分析失败', error)
  }
}

watch(() => form.title, (newVal) => {
  if (newVal && newVal.length > 3) {
    analyzeDescription()
  }
})

const onCategoryChange = () => {
  aiSuggestions.value = []
}

const handleImageChange = (file: UploadFile, files: UploadFiles) => {
  fileList.value = files
}

const handleImageRemove = (_file: UploadFile, files: UploadFiles) => {
  fileList.value = files
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const submitData = {
          ...form,
          imageUrls: imageUrls.value
        }
        await repairOrderApi.create(submitData)
        ElMessage.success('报修提交成功')
        router.push('/repair/my')
      } catch (error: any) {
        ElMessage.error(error.response?.data?.message || '提交失败')
      } finally {
        loading.value = false
      }
    }
  })
}

const resetForm = () => {
  formRef.value?.resetFields()
  form.assetId = null
  form.priority = 'NORMAL'
  fileList.value = []
  imageUrls.value = ''
  aiSuggestions.value = []
}

onMounted(() => {
  loadFaultCategories()
  loadAssets()
})
</script>

<style scoped lang="scss">
.submit-page {
  .category-hint {
    margin-top: 8px;
    
    .suggestion-tag {
      margin-left: 8px;
      color: #409eff;
      cursor: pointer;
      
      &:hover {
        text-decoration: underline;
      }
    }
  }
  
  .image-uploader {
    :deep(.el-upload--picture-card) {
      width: 100px;
      height: 100px;
    }
  }
}
</style>
