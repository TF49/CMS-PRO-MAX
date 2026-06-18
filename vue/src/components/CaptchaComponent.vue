<template>
  <div class="captcha-wrapper">
    <div class="captcha-container" @click="refresh" title="点击刷新验证码">
      <div class="captcha-image-box" :class="{ 'loading': loading }">
        <img v-if="captchaImage && !loading" :src="captchaImage" alt="验证码" class="captcha-img" />
        <div v-else class="captcha-placeholder">
          <svg v-if="loading" class="loading-spinner" viewBox="0 0 24 24" fill="none">
            <circle cx="12" cy="12" r="10" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
            <path d="M12 2a10 10 0 0 1 10 10" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
          </svg>
          <span v-else>点击刷新</span>
        </div>
      </div>
      <div class="captcha-overlay">
        <div class="refresh-icon">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M23 4v6h-6M1 20v-6h6M3.51 9a9 9 0 0114.85-3.36L23 10M1 14l4.64 4.36A9 9 0 0020.49 15" />
          </svg>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import { getCaptcha } from '@/api/auth'

export default {
  name: 'CaptchaComponent',
  props: {
    modelValue: {
      type: String,
      default: ''
    }
  },
  emits: ['update:modelValue', 'update:captchaKey'],
  data() {
    return {
      captchaImage: '',
      captchaKey: '',
      loading: false
    }
  },
  mounted() {
    this.refresh()
  },
  methods: {
    async refresh() {
      if (this.loading) return
      
      this.loading = true
      try {
        const response = await getCaptcha()
        if (response && response.code === 200 && response.data) {
          this.captchaImage = response.data.image
          this.captchaKey = response.data.key
          this.$emit('update:captchaKey', this.captchaKey)
        } else {
          this.$message.error('获取验证码失败')
        }
      } catch (error) {
        console.error('获取验证码失败:', error)
        this.$message.error('获取验证码失败，请稍后重试')
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.captcha-wrapper {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.captcha-container {
  position: relative;
  min-width: 140px;
  min-height: 48px;
  width: 140px;
  height: 48px;
  cursor: pointer;
  border-radius: 10px;
  overflow: hidden;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.captcha-container:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(108, 99, 255, 0.25);
}

.captcha-image-box {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s ease;
}

.captcha-image-box.loading {
  background: linear-gradient(135deg, #e0e7ff 0%, #c7d2fe 100%);
}

.captcha-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.captcha-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
  color: #64748b;
  font-size: 12px;
  height: 100%;
  width: 100%;
  background: linear-gradient(135deg, #f5f7fa 0%, #c3cfe2 100%);
}

.loading-spinner {
  width: 24px;
  height: 24px;
  animation: spin 1s linear infinite;
  color: #6c63ff;
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.captcha-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(108, 99, 255, 0);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.3s ease;
}

.captcha-container:hover .captcha-overlay {
  background: rgba(108, 99, 255, 0.15);
  opacity: 1;
}

.refresh-icon {
  width: 36px;
  height: 36px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  transform: scale(0.8);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.captcha-container:hover .refresh-icon {
  transform: scale(1);
}

.refresh-icon svg {
  width: 18px;
  height: 18px;
  color: #6c63ff;
  transition: transform 0.3s ease;
}

.captcha-container:hover .refresh-icon svg {
  transform: rotate(180deg);
}
</style>
