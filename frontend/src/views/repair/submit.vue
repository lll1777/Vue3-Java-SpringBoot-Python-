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
            placeholder="请输入报修标题，简要描述故障"
            maxlength="200"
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
            <span 
              v-for="(sug, idx) in aiSuggestions" 
              :key="idx" 
              class="suggestion-tag"
              @click="selectSuggestion(sug.category)"
            >
              {{ sug.category }} ({{ (sug.confidence * 100).toFixed(0) }}%)
            </span>
          </div>
        </el-form-item>
        
        <el-form-item label="故障描述" prop="description">
          <el-input
            v-model="form.description"
            type="textarea"
            placeholder="请详细描述故障情况，包括故障现象、发生时间等信息"
            :rows="5"
            maxlength="2000"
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
          <div class="priority-hint" v-if="form.priority === 'URGENT'">
            <el-tag type="danger">紧急报修将优先派单处理</el-tag>
          </div>
        </el-form-item>
        
        <el-form-item label="位置选择">
          <el-radio-group v-model="locationMode" @change="onLocationModeChange">
            <el-radio value="room">选择房间</el-radio>
            <el-radio value="asset">选择资产</el-radio>
            <el-radio value="manual">手动输入</el-radio>
          </el-radio-group>
        </el-form-item>
        
        <template v-if="locationMode === 'room'">
          <el-form-item label="建筑" prop="building">
            <el-select
              v-model="form.building"
              placeholder="请选择建筑"
              style="width: 100%"
              @change="onBuildingChange"
              clearable
            >
              <el-option
                v-for="building in buildings"
                :key="building"
                :label="building"
                :value="building"
              />
            </el-select>
          </el-form-item>
          
          <el-form-item label="楼层" prop="floor">
            <el-select
              v-model="form.floor"
              placeholder="请选择楼层"
              style="width: 100%"
              :disabled="!form.building"
              @change="onFloorChange"
              clearable
            >
              <el-option
                v-for="floor in floors"
                :key="floor"
                :label="floor"
                :value="floor"
              />
            </el-select>
          </el-form-item>
          
          <el-form-item label="房间" prop="roomId">
            <el-select
              v-model="form.roomId"
              placeholder="请选择房间"
              style="width: 100%"
              :disabled="!form.building || !form.floor"
              @change="onRoomChange"
              clearable
              filterable
            >
              <el-option
                v-for="room in rooms"
                :key="room.id"
                :label="`${room.roomNumber} - ${room.roomName || ''}`"
                :value="room.id"
              />
            </el-select>
            <div class="room-hint" v-if="selectedRoom">
              <el-tag type="success">已选择房间</el-tag>
              <span>{{ selectedRoom.fullRoomName || selectedRoom.building + selectedRoom.floor + selectedRoom.roomNumber }}</span>
            </div>
          </el-form-item>
          
          <el-form-item label="房间内设备">
            <div v-if="roomAssets.length > 0" class="asset-list">
              <div 
                v-for="asset in roomAssets" 
                :key="asset.id"
                class="asset-item"
                :class="{ active: form.assetId === asset.id, 'in-maintenance': asset.status === 'IN_MAINTENANCE' }"
                @click="selectRoomAsset(asset)"
              >
                <div class="asset-name">
                  <el-icon v-if="asset.status === 'IN_MAINTENANCE'"><Warning /></el-icon>
                  <el-icon v-else><Box /></el-icon>
                  {{ asset.assetCode }} - {{ asset.name }}
                </div>
                <div class="asset-status">
                  <el-tag :type="asset.status === 'NORMAL' ? 'success' : 'warning'" size="small">
                    {{ getAssetStatusText(asset.status) }}
                  </el-tag>
                </div>
              </div>
            </div>
            <el-empty v-else description="该房间暂无资产" :image-size="60" />
          </el-form-item>
        </template>
        
        <template v-else-if="locationMode === 'asset'">
          <el-form-item label="选择资产" prop="assetId">
            <el-select
              v-model="form.assetId"
              placeholder="搜索并选择资产（支持按资产编号、名称搜索）"
              style="width: 100%"
              clearable
              filterable
              :filter-method="filterAssets"
              @change="onAssetChange"
            >
              <el-option
                v-for="asset in filteredAssets"
                :key="asset.id"
                :label="`${asset.assetCode} - ${asset.name} (${asset.location || asset.currentLocation || ''})`"
                :value="asset.id"
                :disabled="asset.status === 'IN_MAINTENANCE'"
              >
                <div class="asset-option">
                  <span>{{ asset.assetCode }} - {{ asset.name }}</span>
                  <el-tag :type="asset.status === 'NORMAL' ? 'success' : 'warning'" size="small" style="margin-left: 8px;">
                    {{ getAssetStatusText(asset.status) }}
                  </el-tag>
                </div>
              </el-option>
            </el-select>
            <div class="asset-info" v-if="selectedAsset">
              <div class="info-row">
                <span class="label">位置：</span>
                <span class="value">{{ selectedAsset.location || selectedAsset.currentLocation || '未知' }}</span>
              </div>
              <div class="info-row" v-if="selectedAsset.room">
                <span class="label">房间：</span>
                <span class="value">{{ selectedAsset.room.fullRoomName || selectedAsset.room.building + selectedAsset.room.floor + selectedAsset.room.roomNumber }}</span>
              </div>
              <div class="info-row" v-if="selectedAsset.workType">
                <span class="label">维修工种：</span>
                <el-tag type="primary" size="small">{{ selectedAsset.workType.name }}</el-tag>
              </div>
            </div>
          </el-form-item>
        </template>
        
        <template v-else>
          <el-form-item label="所在位置" prop="location">
            <el-input
              v-model="form.location"
              placeholder="请输入具体位置，如：教学楼A座302室"
            />
          </el-form-item>
        </template>
        
        <el-form-item label="联系方式" prop="contactInfo">
          <el-input
            v-model="form.contactInfo"
            placeholder="请输入联系电话"
          />
          <div class="contact-hint">
            <el-tag type="info">方便维修人员联系您</el-tag>
          </div>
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
              <div class="el-upload__tip">最多上传5张图片，可帮助维修人员提前了解故障情况</div>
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
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { useRouter } from 'vue-router'
import { repairOrderApi, faultCategoryApi, assetApi, aiApi, roomApi } from '@/api'
import { ElMessage, type FormInstance, type FormRules, type UploadFile, type UploadFiles } from 'element-plus'
import { Plus, Warning, Box } from '@element-plus/icons-vue'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)

const faultCategories = ref<any[]>([])
const assets = ref<any[]>([])
const fileList = ref<UploadFile[]>([])
const imageUrls = ref<string>('')
const aiSuggestions = ref<any[]>([])

const buildings = ref<string[]>([])
const floors = ref<string[]>([])
const rooms = ref<any[]>([])
const roomAssets = ref<any[]>([])
const filteredAssets = ref<any[]>([])

const locationMode = ref<'room' | 'asset' | 'manual'>('manual')

const selectedRoom = computed(() => {
  if (!form.roomId) return null
  return rooms.value.find(r => r.id === form.roomId) || null
})

const selectedAsset = computed(() => {
  if (!form.assetId) return null
  return assets.value.find(a => a.id === form.assetId) || 
         roomAssets.value.find(a => a.id === form.assetId) || null
})

const form = reactive({
  title: '',
  description: '',
  faultCategory: '',
  priority: 'NORMAL',
  location: '',
  contactInfo: '',
  assetId: null as number | null,
  roomId: null as number | null,
  building: '',
  floor: ''
})

const validateAssetNotInMaintenance = (rule: any, value: any, callback: any) => {
  if (form.assetId) {
    const asset = assets.value.find(a => a.id === form.assetId) ||
                  roomAssets.value.find(a => a.id === form.assetId)
    if (asset && asset.status === 'IN_MAINTENANCE') {
      callback(new Error('该资产正在维修中，请选择其他资产或等待维修完成'))
      return
    }
  }
  callback()
}

const validateLocation = (rule: any, value: any, callback: any) => {
  if (locationMode.value === 'room') {
    if (!form.roomId) {
      callback(new Error('请选择房间'))
      return
    }
  } else if (locationMode.value === 'manual') {
    if (!form.location || form.location.trim() === '') {
      callback(new Error('请输入位置信息'))
      return
    }
  }
  callback()
}

const rules: FormRules = {
  title: [
    { required: true, message: '请输入报修标题', trigger: 'blur' },
    { min: 2, max: 200, message: '标题长度在 2 到 200 个字符', trigger: 'blur' }
  ],
  faultCategory: [
    { required: true, message: '请选择故障分类', trigger: 'change' }
  ],
  description: [
    { required: true, message: '请输入故障描述', trigger: 'blur' },
    { min: 5, max: 2000, message: '故障描述在 5 到 2000 个字符', trigger: 'blur' }
  ],
  assetId: [
    { validator: validateAssetNotInMaintenance, trigger: 'change' }
  ],
  location: [
    { validator: validateLocation, trigger: 'blur' }
  ],
  contactInfo: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号码', trigger: 'blur' }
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
    filteredAssets.value = assets.value
  } catch (error) {
    console.error('加载资产列表失败', error)
  }
}

const loadBuildings = async () => {
  try {
    buildings.value = await roomApi.getBuildings()
  } catch (error) {
    console.error('加载建筑列表失败', error)
    buildings.value = []
  }
}

const analyzeDescription = async () => {
  if (!form.title || form.title.length < 2) return
  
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
  if (newVal && newVal.length > 2) {
    analyzeDescription()
  }
})

const onCategoryChange = () => {
  aiSuggestions.value = []
}

const selectSuggestion = (category: string) => {
  form.faultCategory = category
  aiSuggestions.value = []
}

const onLocationModeChange = (val: string) => {
  if (val === 'room') {
    form.assetId = null
    form.location = ''
    loadBuildings()
  } else if (val === 'asset') {
    form.roomId = null
    form.building = ''
    form.floor = ''
    form.location = ''
    roomAssets.value = []
    loadAssets()
  } else {
    form.assetId = null
    form.roomId = null
    form.building = ''
    form.floor = ''
    roomAssets.value = []
  }
}

const onBuildingChange = async (building: string) => {
  form.floor = ''
  form.roomId = null
  roomAssets.value = []
  if (building) {
    try {
      floors.value = await roomApi.getFloors(building)
    } catch (error) {
      console.error('加载楼层失败', error)
      floors.value = []
    }
  } else {
    floors.value = []
  }
}

const onFloorChange = async (floor: string) => {
  form.roomId = null
  roomAssets.value = []
  if (form.building && floor) {
    try {
      rooms.value = await roomApi.getRooms(form.building, floor)
    } catch (error) {
      console.error('加载房间列表失败', error)
      rooms.value = []
    }
  } else {
    rooms.value = []
  }
}

const onRoomChange = async (roomId: number | null) => {
  form.assetId = null
  if (roomId) {
    try {
      const room = rooms.value.find(r => r.id === roomId)
      if (room) {
        form.location = room.fullRoomName || `${room.building}${room.floor}${room.roomNumber}`
      }
      const allAssets = assets.value.length > 0 ? assets.value : await assetApi.getAll()
      roomAssets.value = allAssets.filter((a: any) => a.room?.id === roomId || a.roomId === roomId)
    } catch (error) {
      console.error('加载房间资产失败', error)
      roomAssets.value = []
    }
  } else {
    roomAssets.value = []
  }
}

const selectRoomAsset = (asset: any) => {
  if (asset.status === 'IN_MAINTENANCE') {
    ElMessage.warning('该资产正在维修中，请选择其他资产')
    return
  }
  if (form.assetId === asset.id) {
    form.assetId = null
  } else {
    form.assetId = asset.id
  }
}

const onAssetChange = (assetId: number | null) => {
  if (assetId) {
    const asset = assets.value.find(a => a.id === assetId)
    if (asset) {
      form.location = asset.location || asset.currentLocation || ''
      if (asset.room) {
        form.roomId = asset.room.id
      }
    }
  }
}

const filterAssets = (keyword: string) => {
  if (!keyword) {
    filteredAssets.value = assets.value
    return
  }
  const lowerKeyword = keyword.toLowerCase()
  filteredAssets.value = assets.value.filter((asset: any) => 
    asset.assetCode?.toLowerCase().includes(lowerKeyword) ||
    asset.name?.toLowerCase().includes(lowerKeyword) ||
    asset.location?.toLowerCase().includes(lowerKeyword)
  )
}

const getAssetStatusText = (status: string) => {
  const statusMap: Record<string, string> = {
    'NORMAL': '正常',
    'IN_MAINTENANCE': '维修中',
    'FAULTY': '故障',
    'SCRAPPED': '报废'
  }
  return statusMap[status] || status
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
        const submitData: any = {
          title: form.title,
          description: form.description,
          faultCategory: form.faultCategory,
          priority: form.priority,
          contactInfo: form.contactInfo,
          imageUrls: imageUrls.value
        }
        
        if (form.assetId) {
          submitData.assetId = form.assetId
        }
        
        if (form.roomId) {
          submitData.roomId = form.roomId
        }
        
        if (form.location) {
          submitData.location = form.location
        }
        
        await repairOrderApi.create(submitData)
        ElMessage.success('报修提交成功')
        router.push('/repair/my')
      } catch (error: any) {
        const errorMessage = error.response?.data?.message || error.message || '提交失败'
        ElMessage.error(errorMessage)
      } finally {
        loading.value = false
      }
    }
  })
}

const resetForm = () => {
  formRef.value?.resetFields()
  form.assetId = null
  form.roomId = null
  form.building = ''
  form.floor = ''
  form.priority = 'NORMAL'
  fileList.value = []
  imageUrls.value = ''
  aiSuggestions.value = []
  roomAssets.value = []
  locationMode.value = 'manual'
}

onMounted(() => {
  loadFaultCategories()
  loadAssets()
})
</script>

<style scoped lang="scss">
.submit-page {
  .card-container {
    max-width: 800px;
    margin: 0 auto;
  }
  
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
  
  .priority-hint {
    margin-top: 8px;
  }
  
  .contact-hint {
    margin-top: 8px;
  }
  
  .room-hint {
    margin-top: 8px;
    
    span {
      margin-left: 8px;
      color: #67c23a;
    }
  }
  
  .asset-list {
    max-height: 300px;
    overflow-y: auto;
    border: 1px solid #dcdfe6;
    border-radius: 4px;
  }
  
  .asset-item {
    padding: 12px 16px;
    border-bottom: 1px solid #ebeef5;
    cursor: pointer;
    display: flex;
    justify-content: space-between;
    align-items: center;
    transition: all 0.2s;
    
    &:last-child {
      border-bottom: none;
    }
    
    &:hover:not(.in-maintenance) {
      background-color: #ecf5ff;
    }
    
    &.active {
      background-color: #409eff;
      color: #fff;
      
      .asset-status {
        .el-tag {
          background-color: rgba(255, 255, 255, 0.2);
          border-color: rgba(255, 255, 255, 0.3);
          color: #fff;
        }
      }
    }
    
    &.in-maintenance {
      opacity: 0.6;
      cursor: not-allowed;
    }
    
    .asset-name {
      display: flex;
      align-items: center;
      gap: 8px;
    }
  }
  
  .asset-info {
    margin-top: 12px;
    padding: 12px;
    background-color: #f5f7fa;
    border-radius: 4px;
    
    .info-row {
      display: flex;
      margin-bottom: 8px;
      
      &:last-child {
        margin-bottom: 0;
      }
      
      .label {
        color: #909399;
        width: 80px;
      }
      
      .value {
        color: #303133;
      }
    }
  }
  
  .asset-option {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
  
  .image-uploader {
    :deep(.el-upload--picture-card) {
      width: 100px;
      height: 100px;
    }
  }
}
</style>
