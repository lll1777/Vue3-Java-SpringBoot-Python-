<template>
  <div class="profile-page">
    <h3 class="page-title">个人中心</h3>
    
    <el-row :gutter="20">
      <el-col :span="8">
        <div class="card-container" style="text-align: center; padding: 40px 20px;">
          <el-avatar :size="100" icon="UserFilled" />
          <h3 style="margin-top: 16px;">{{ userInfo?.realName }}</h3>
          <p style="color: #999; margin-top: 8px;">{{ userInfo?.username }}</p>
          <div style="margin-top: 16px;">
            <el-tag v-for="role in userInfo?.roles" :key="role" style="margin: 4px;">
              {{ getRoleName(role) }}
            </el-tag>
          </div>
        </div>
      </el-col>
      
      <el-col :span="16">
        <div class="card-container">
          <h4 style="margin-bottom: 20px;">基本信息</h4>
          
          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-width="100px"
          >
            <el-form-item label="用户名">
              <el-input v-model="form.username" disabled />
            </el-form-item>
            
            <el-form-item label="真实姓名" prop="realName">
              <el-input v-model="form.realName" placeholder="请输入真实姓名" />
            </el-form-item>
            
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入手机号" />
            </el-form-item>
            
            <el-form-item label="邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入邮箱" />
            </el-form-item>
            
            <el-form-item label="部门">
              <el-input v-model="form.department" placeholder="请输入部门" />
            </el-form-item>
            
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="handleSave">
                保存修改
              </el-button>
            </el-form-item>
          </el-form>
        </div>
        
        <div class="card-container" style="margin-top: 20px;">
          <h4 style="margin-bottom: 20px;">修改密码</h4>
          
          <el-form
            ref="passwordFormRef"
            :model="passwordForm"
            :rules="passwordRules"
            label-width="100px"
          >
            <el-form-item label="新密码" prop="newPassword">
              <el-input
                v-model="passwordForm.newPassword"
                type="password"
                placeholder="请输入新密码"
                show-password
              />
            </el-form-item>
            
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input
                v-model="passwordForm.confirmPassword"
                type="password"
                placeholder="请再次输入新密码"
                show-password
              />
            </el-form-item>
            
            <el-form-item>
              <el-button type="primary" :loading="changingPassword" @click="handleChangePassword">
                修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useUserStore } from '@/store/user'
import { userApi } from '@/api'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'

const userStore = useUserStore()

const userInfo = computed(() => userStore.userInfo)

const formRef = ref<FormInstance>()
const passwordFormRef = ref<FormInstance>()
const saving = ref(false)
const changingPassword = ref(false)

const form = reactive({
  username: '',
  realName: '',
  phone: '',
  email: '',
  department: ''
})

const passwordForm = reactive({
  newPassword: '',
  confirmPassword: ''
})

const rules: FormRules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }]
}

const validateConfirmPassword = (rule: any, value: string, callback: any) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules: FormRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const getRoleName = (role: string) => {
  const roleMap: Record<string, string> = {
    'ROLE_STUDENT': '学生',
    'ROLE_TEACHER': '教师',
    'ROLE_MAINTENANCE': '维修人员',
    'ROLE_ADMIN': '管理员'
  }
  return roleMap[role] || role
}

const loadUserInfo = () => {
  if (userInfo.value) {
    form.username = userInfo.value.username || ''
    form.realName = userInfo.value.realName || ''
    form.phone = userInfo.value.phone || ''
    form.email = userInfo.value.email || ''
    form.department = userInfo.value.department || ''
  }
}

const handleSave = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      saving.value = true
      try {
        await userApi.updateUser(userInfo.value.id, form)
        await userStore.getUserInfo()
        ElMessage.success('保存成功')
      } catch (error: any) {
        ElMessage.error(error.response?.data?.message || '保存失败')
      } finally {
        saving.value = false
      }
    }
  })
}

const handleChangePassword = async () => {
  if (!passwordFormRef.value) return
  
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      changingPassword.value = true
      try {
        await userApi.updateUser(userInfo.value.id, {
          password: passwordForm.newPassword
        })
        ElMessage.success('密码修改成功')
        passwordForm.newPassword = ''
        passwordForm.confirmPassword = ''
      } catch (error: any) {
        ElMessage.error(error.response?.data?.message || '修改失败')
      } finally {
        changingPassword.value = false
      }
    }
  })
}

onMounted(() => {
  loadUserInfo()
})
</script>

<style scoped lang="scss">
.profile-page {
}
</style>
