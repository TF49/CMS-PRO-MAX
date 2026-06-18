<template>
  <view class="edit-profile-container">
    <!-- 头部导航 -->
    <view class="header" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="header-left">
        <button class="back-btn" @click="handleBack">
          <uni-icons type="back" size="28" color="#333"></uni-icons>
        </button>
      </view>
      <view class="header-title">编辑资料</view>
      <view class="header-right">
        <button class="save-btn" @click="handleSave" :disabled="loading">
          <text v-if="loading" class="save-text-loading">保存中...</text>
          <text v-else class="save-text">保存</text>
        </button>
      </view>
    </view>
    
    <!-- 内容容器 -->
    <view class="content-container">
      <view class="form-section">
        <!-- 用户名 -->
        <view class="form-item">
          <view class="form-label">
            <text class="label-text">用户名</text>
            <text class="required">*</text>
          </view>
          <view class="form-control">
            <input
              class="input-field"
              type="text"
              placeholder="请输入用户名"
              v-model="userInfo.username"
              maxlength="20"
            />
          </view>
          <view v-if="errors.username" class="error-message">{{ errors.username }}</view>
        </view>
        
        <!-- 手机号 -->
        <view class="form-item">
          <view class="form-label">
            <text class="label-text">手机号</text>
          </view>
          <view class="form-control">
            <input
              class="input-field"
              type="number"
              placeholder="请输入手机号"
              v-model="userInfo.phone"
              maxlength="11"
            />
          </view>
          <view v-if="errors.phone" class="error-message">{{ errors.phone }}</view>
        </view>
        
        <!-- 邮箱 -->
        <view class="form-item">
          <view class="form-label">
            <text class="label-text">邮箱</text>
          </view>
          <view class="form-control">
            <input
              class="input-field"
              type="text"
              placeholder="请输入邮箱"
              v-model="userInfo.email"
              maxlength="50"
            />
          </view>
          <view v-if="errors.email" class="error-message">{{ errors.email }}</view>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
import { defineComponent } from 'vue'
import { get, put } from '@/utils/request'

export default defineComponent({
  data() {
    return {
      statusBarHeight: 0,
      loading: false,
      userInfo: {
        username: '',
        phone: '',
        email: ''
      },
      errors: {
        username: '',
        phone: '',
        email: ''
      }
    }
  },
  onLoad() {
    this.getStatusBarHeight()
    if (this.checkLoginStatus()) {
      this.loadUserInfo()
    }
  },
  methods: {
    getStatusBarHeight() {
      // #ifdef MP-WEIXIN
      const systemInfo = uni.getSystemInfoSync()
      this.statusBarHeight = systemInfo.statusBarHeight || 0
      // #endif
    },

    checkLoginStatus() {
      const token = uni.getStorageSync('token')
      if (!token) {
        uni.redirectTo({
          url: '/pages/login/login'
        })
        return false
      }
      return true
    },

    handleBack() {
      const pages = getCurrentPages()
      if (pages.length > 1) {
        uni.navigateBack()
      } else {
        uni.switchTab({ url: '/pages/index/index' })
      }
    },
    
    loadUserInfo() {
      this.loading = true
      get('/api/auth/current')
        .then(res => {
          if (res.code === 200 && res.data) {
            this.userInfo = {
              username: res.data.username || '',
              phone: res.data.phone || '',
              email: res.data.email || ''
            }
          } else {
            uni.showToast({
              title: res.msg || res.message || '获取用户信息失败',
              icon: 'none'
            })
          }
        })
        .catch(err => {
          console.error('获取用户信息失败', err)
          uni.showToast({
            title: '网络错误，请稍后重试',
            icon: 'none'
          })
        })
        .finally(() => {
          this.loading = false
        })
    },
    
    validateForm() {
      let isValid = true
      this.errors = {
        username: '',
        phone: '',
        email: ''
      }
      
      if (!this.userInfo.username.trim()) {
        this.errors.username = '用户名不能为空'
        isValid = false
      } else if (this.userInfo.username.length < 3 || this.userInfo.username.length > 20) {
        this.errors.username = '用户名长度必须在3-20个字符之间'
        isValid = false
      }
      
      if (this.userInfo.phone && !/^1[3-9]\d{9}$/.test(this.userInfo.phone)) {
        this.errors.phone = '请输入正确的手机号'
        isValid = false
      }
      
      if (this.userInfo.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(this.userInfo.email)) {
        this.errors.email = '请输入正确的邮箱地址'
        isValid = false
      }
      
      return isValid
    },
    
    syncLocalUserInfo(data) {
      const stored = uni.getStorageSync('userInfo') || {}
      const updated = {
        ...stored,
        id: data.id,
        userId: data.id,
        username: data.username,
        role: data.role,
        email: data.email,
        phone: data.phone,
        idCard: data.idCard
      }
      uni.setStorageSync('userInfo', updated)
    },
    
    handleSave() {
      if (!this.validateForm()) {
        return
      }
      
      this.loading = true
      
      put('/api/user/profile', this.userInfo)
        .then(res => {
          if (res.code === 200) {
            if (res.data) {
              this.syncLocalUserInfo(res.data)
            }
            uni.showToast({
              title: '资料保存成功',
              icon: 'success',
              duration: 2000,
              success: () => {
                setTimeout(() => {
                  this.handleBack()
                }, 2000)
              }
            })
          } else {
            uni.showToast({
              title: res.msg || res.message || '资料保存失败',
              icon: 'none'
            })
          }
        })
        .catch(err => {
          console.error('保存资料失败', err)
          uni.showToast({
            title: '网络错误，请稍后重试',
            icon: 'none'
          })
        })
        .finally(() => {
          this.loading = false
        })
    }
  }
})
</script>

<style scoped>
.edit-profile-container {
  background: #f5f7fa;
  min-height: 100vh;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 88rpx;
  background: white;
  padding: 0 20rpx;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.05);
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-left, .header-right {
  display: flex;
  align-items: center;
}

.back-btn {
  background: none;
  border: none;
  padding: 10rpx;
  border-radius: 50%;
}

.header-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333;
}

.save-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8rpx;
  padding: 12rpx 24rpx;
  font-size: 28rpx;
  font-weight: bold;
}

.save-btn:disabled {
  opacity: 0.6;
}

.content-container {
  padding: 20rpx;
}

.form-section {
  background: white;
  border-radius: 16rpx;
  padding: 20rpx;
  box-shadow: 0 4px 15px rgba(0, 0, 0, 0.05);
}

.form-item {
  margin-bottom: 30rpx;
}

.form-label {
  display: flex;
  align-items: center;
  margin-bottom: 15rpx;
}

.label-text {
  font-size: 28rpx;
  font-weight: bold;
  color: #333;
}

.required {
  color: #ff4757;
  margin-left: 5rpx;
  font-size: 32rpx;
}

.form-control {
  background: #f8f9fa;
  border-radius: 12rpx;
  border: 2rpx solid transparent;
  padding: 0 20rpx;
}

.input-field {
  width: 100%;
  height: 80rpx;
  font-size: 28rpx;
  color: #333;
  background: transparent;
  border: none;
}

.error-message {
  margin-top: 10rpx;
  font-size: 24rpx;
  color: #ff4757;
}
</style>
