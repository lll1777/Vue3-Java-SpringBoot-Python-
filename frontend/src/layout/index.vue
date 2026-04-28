<template>
  <el-container class="layout-container">
    <el-header class="header">
      <div class="header-left">
        <el-button text @click="toggleSidebar">
          <el-icon><Fold v-if="!sidebarCollapsed" /><Expand v-else /></el-icon>
        </el-button>
        <span class="system-title">校园智能报修与资产管理平台</span>
      </div>
      <div class="header-right">
        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <el-avatar :size="32" icon="UserFilled" />
            <span class="username">{{ userStore.userInfo?.realName }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">
                <el-icon><User /></el-icon>
                个人中心
              </el-dropdown-item>
              <el-dropdown-item command="logout" divided>
                <el-icon><SwitchButton /></el-icon>
                退出登录
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>
    
    <el-container class="main-container">
      <el-aside :width="sidebarCollapsed ? '64px' : '220px'" class="sidebar">
        <el-menu
          :default-active="activeMenu"
          :collapse="sidebarCollapsed"
          :collapse-transition="false"
          router
          background-color="#304156"
          text-color="#bfcbd9"
          active-text-color="#409eff"
        >
          <el-menu-item index="/dashboard">
            <el-icon><HomeFilled /></el-icon>
            <template #title>工作台</template>
          </el-menu-item>
          
          <el-sub-menu index="repair">
            <template #title>
              <el-icon><Tools /></el-icon>
              <span>报修管理</span>
            </template>
            <el-menu-item index="/repair/submit">
              <el-icon><Plus /></el-icon>
              <template #title>报修提交</template>
            </el-menu-item>
            <el-menu-item index="/repair/my">
              <el-icon><Document /></el-icon>
              <template #title>我的报修</template>
            </el-menu-item>
            <el-menu-item v-if="userStore.isMaintenance" index="/repair/assigned">
              <el-icon><List /></el-icon>
              <template #title>我的工单</template>
            </el-menu-item>
            <el-menu-item v-if="userStore.isAdmin" index="/repair/all">
              <el-icon><DataBoard /></el-icon>
              <template #title>全部报修</template>
            </el-menu-item>
          </el-sub-menu>
          
          <el-menu-item index="/assets">
            <el-icon><Box /></el-icon>
            <template #title>资产台账</template>
          </el-menu-item>
          
          <el-menu-item v-if="userStore.isMaintenance" index="/inventory">
            <el-icon><Goods /></el-icon>
            <template #title>耗材库存</template>
          </el-menu-item>
          
          <el-menu-item v-if="userStore.isMaintenance" index="/statistics">
            <el-icon><DataAnalysis /></el-icon>
            <template #title>数据统计</template>
          </el-menu-item>
        </el-menu>
      </el-aside>
      
      <el-main class="content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const sidebarCollapsed = ref(false)

const activeMenu = computed(() => route.path)

const toggleSidebar = () => {
  sidebarCollapsed.value = !sidebarCollapsed.value
}

const handleCommand = async (command: string) => {
  if (command === 'profile') {
    router.push('/user/profile')
  } else if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      userStore.logout()
      router.push('/login')
      ElMessage.success('已退出登录')
    } catch {
    }
  }
}
</script>

<style scoped lang="scss">
.header {
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  
  .header-left {
    display: flex;
    align-items: center;
    gap: 10px;
    
    .system-title {
      font-size: 18px;
      font-weight: 600;
      color: #333;
    }
  }
  
  .header-right {
    .user-info {
      display: flex;
      align-items: center;
      gap: 8px;
      cursor: pointer;
      
      .username {
        font-size: 14px;
        color: #333;
      }
    }
  }
}

.sidebar {
  background-color: #304156;
  transition: width 0.3s;
  
  :deep(.el-menu) {
    border-right: none;
    
    .el-sub-menu__title:hover,
    .el-menu-item:hover {
      background-color: rgba(0, 0, 0, 0.1);
    }
    
    .is-active {
      background-color: rgba(64, 158, 255, 0.2) !important;
    }
  }
}

.content {
  background-color: #f0f2f5;
  padding: 20px;
  overflow-y: auto;
}
</style>
