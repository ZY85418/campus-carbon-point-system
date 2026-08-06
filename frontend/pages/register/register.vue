<template>
  <view class="register-container">
    <!-- 返回按钮 -->
    <view class="back-btn" @tap="goBack">
      <text class="icon">←</text>
      <text>返回</text>
    </view>
    
    <!-- 标题 -->
    <view class="header">
      <text class="title">碳足迹管理系统</text>
      <text class="subtitle">注册账号</text>
    </view>
    
    <!-- 注册表单 -->
    <view class="form">
      <!-- 学号（核心字段，和登录一致） -->
      <view class="input-item">
        <text class="label">学号</text>
        <input 
          v-model="formData.studentId" 
          type="text" 
          placeholder="请输入学号" 
          class="input"
          @blur="validateStudentId"
        />
        <text v-if="errors.studentId" class="error-text">{{ errors.studentId }}</text>
      </view>
      
      <!-- 用户名 -->
      <view class="input-item">
        <text class="label">用户名</text>
        <input 
          v-model="formData.username" 
          placeholder="请输入用户名（3-12位字符）"
          class="input"
          maxlength="12"
          @blur="validateUsername"
        />
        <text v-if="errors.username" class="error-text">{{ errors.username }}</text>
      </view>
      
      <!-- 密码 -->
      <view class="input-item">
        <text class="label">密码</text>
        <input 
          v-model="formData.password" 
          placeholder="请输入密码（6-16位字符）"
          password
          class="input"
          maxlength="16"
          @blur="validatePassword"
        />
        <text v-if="errors.password" class="error-text">{{ errors.password }}</text>
      </view>
      
      <!-- 确认密码 -->
      <view class="input-item">
        <text class="label">确认密码</text>
        <input 
          v-model="formData.confirmPassword" 
          placeholder="请再次输入密码"
          password
          class="input"
          maxlength="16"
          @blur="validateConfirmPassword"
        />
        <text v-if="errors.confirmPassword" class="error-text">{{ errors.confirmPassword }}</text>
      </view>
      
      <!-- 移除昵称输入项 -->
      
      <!-- 用户协议 -->
      <view class="agreement">
        <checkbox-group @change="toggleAgreement">
          <label class="checkbox-item">
            <checkbox :checked="agreementChecked" color="#667eea" />
            <text>我已阅读并同意</text>
            <text class="link" @tap.stop="showAgreement">《用户协议》</text>
            <text>和</text>
            <text class="link" @tap.stop="showPrivacy">《隐私政策》</text>
          </label>
        </checkbox-group>
        <text v-if="errors.agreement" class="error-text agreement-error">{{ errors.agreement }}</text>
      </view>
      
      <!-- 注册按钮 -->
      <button 
        @tap="handleRegister" 
        :loading="loading" 
        :disabled="!agreementChecked || loading"
        class="register-btn"
      >
        {{ loading ? '注册中...' : '立即注册' }}
      </button>
      
      <!-- 跳转到登录 -->
      <view class="login-link">
        <text>已有账号？</text>
        <text class="link" @tap="goToLogin">立即登录</text>
      </view>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      // 表单数据：移除nickname字段
      formData: {
        studentId: "",    // 核心：学号（和登录接口一致）
        username: "",     // 用户名
        password: "",     // 密码
        confirmPassword: "" // 确认密码
      },
      // 错误提示：移除nickname相关
      errors: {
        studentId: "",
        username: "",
        password: "",
        confirmPassword: "",
        agreement: ""
      },
      agreementChecked: false, // 协议勾选状态
      loading: false,          // 加载状态
      baseUrl: "http://localhost:8080" // 后端地址（和登录页一致）
    };
  },
  methods: {
    // 返回上一页
    goBack() {
      uni.navigateBack();
    },
    
    // 跳转到登录页
    goToLogin() {
      uni.navigateTo({
        url: '/pages/login/login'
      });
    },
    
    // 验证学号
    validateStudentId() {
      const { studentId } = this.formData;
      if (!studentId.trim()) {
        this.errors.studentId = '学号不能为空';
        return false;
      }
      this.errors.studentId = '';
      return true;
    },
    
    // 验证用户名
    validateUsername() {
      const { username } = this.formData;
      if (!username.trim()) {
        this.errors.username = '用户名不能为空';
        return false;
      }
      if (username.length < 3 || username.length > 12) {
        this.errors.username = '用户名长度需为3-12位';
        return false;
      }
      // 简单校验：仅允许字母、数字、下划线
      const pattern = /^[a-zA-Z0-9_]+$/;
      if (!pattern.test(username)) {
        this.errors.username = '用户名只能包含字母、数字和下划线';
        return false;
      }
      this.errors.username = '';
      return true;
    },
    
    // 验证密码
    validatePassword() {
      const { password } = this.formData;
      if (!password) {
        this.errors.password = '密码不能为空';
        return false;
      }
      if (password.length < 6 || password.length > 16) {
        this.errors.password = '密码长度需为6-16位';
        return false;
      }
      this.errors.password = '';
      return true;
    },
    
    // 验证确认密码
    validateConfirmPassword() {
      const { password, confirmPassword } = this.formData;
      if (!confirmPassword) {
        this.errors.confirmPassword = '请确认密码';
        return false;
      }
      if (password !== confirmPassword) {
        this.errors.confirmPassword = '两次输入的密码不一致';
        return false;
      }
      this.errors.confirmPassword = '';
      return true;
    },
    
    // 切换协议勾选
    toggleAgreement(e) {
      this.agreementChecked = e.detail.value.length > 0;
      if (this.agreementChecked) {
        this.errors.agreement = '';
      }
    },
    
    // 显示用户协议
    showAgreement() {
      uni.showModal({
        title: '用户协议',
        content: '欢迎使用碳足迹管理系统，使用前请仔细阅读本协议...',
        showCancel: false,
        confirmText: '我知道了'
      });
    },
    
    // 显示隐私政策
    showPrivacy() {
      uni.showModal({
        title: '隐私政策',
        content: '我们重视您的隐私保护，您的个人信息仅用于系统登录和积分管理...',
        showCancel: false,
        confirmText: '我知道了'
      });
    },
    
    // 表单整体验证
    validateForm() {
      let isValid = true;
      
      // 验证核心字段
      const validations = [
        this.validateStudentId(),
        this.validateUsername(),
        this.validatePassword(),
        this.validateConfirmPassword()
      ];
      
      if (validations.includes(false)) {
        isValid = false;
      }
      
      // 验证协议勾选
      if (!this.agreementChecked) {
        this.errors.agreement = '请阅读并同意用户协议和隐私政策';
        isValid = false;
      } else {
        this.errors.agreement = '';
      }
      
      return isValid;
    },
    
    // 处理注册逻辑（移除nickname相关）
    async handleRegister() {
      // 1. 表单验证
      if (!this.validateForm()) {
        uni.showToast({
          title: '请检查表单信息',
          icon: 'none'
        });
        return;
      }
      
      // 2. 防止重复提交
      if (this.loading) return;
      this.loading = true;
      
      // 3. 准备提交数据：移除nickname字段
      const submitData = {
        studentId: this.formData.studentId.trim(),
        username: this.formData.username.trim(),
        password: this.formData.password
      };
      
      try {
        uni.showLoading({
          title: '注册中...',
          mask: true
        });
        
        // 4. 调用后端注册接口（和登录页请求格式一致）
        const res = await uni.request({
          url: `${this.baseUrl}/api/user/register`,
          method: "POST",
          header: {
            "Content-Type": "application/json",
            "X-Requested-With": "XMLHttpRequest"
          },
          data: submitData
        });
        
        uni.hideLoading();
        
        // 5. 解析响应（和后端返回格式匹配）
        if (res.statusCode === 200) {
          const response = res.data;
          if (response.code === 200) {
            // 注册成功
            uni.showToast({
              title: '注册成功！',
              icon: 'success',
              duration: 1500
            });
            
            // 自动跳转到登录页
            setTimeout(() => {
              this.goToLogin();
            }, 1500);
            
          } else {
            // 注册失败（业务错误：如学号已存在）
            uni.showToast({
              title: response.message || '注册失败',
              icon: 'none',
              duration: 2000
            });
          }
        } else {
          // HTTP状态码错误
          uni.showToast({
            title: `注册失败：${res.statusCode}`,
            icon: 'none',
            duration: 2000
          });
        }
        
      } catch (error) {
        // 6. 网络异常处理
        uni.hideLoading();
        console.error('注册请求异常：', error);
        
        uni.showToast({
          title: '网络异常，请检查后端服务',
          icon: 'none'
        });
        
      } finally {
        // 7. 重置加载状态
        this.loading = false;
      }
    }
  }
};
</script>

<style scoped>
/* 整体样式和登录页保持一致 */
.register-container {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background-color: #f5f5f5;
  padding: 30rpx;
}

/* 返回按钮 */
.back-btn {
  display: flex;
  align-items: center;
  margin-bottom: 40rpx;
  color: #666;
  font-size: 28rpx;
}

.back-btn .icon {
  margin-right: 10rpx;
  font-size: 32rpx;
}

/* 标题区域（和登录页风格统一） */
.header {
  text-align: center;
  margin-bottom: 60rpx;
}

.title {
  display: block;
  font-size: 36rpx;
  font-weight: bold;
  color: #667eea;
  margin-bottom: 10rpx;
}

.subtitle {
  font-size: 28rpx;
  color: #666;
}

/* 表单容器（和登录页一致） */
.form {
  width: 100%;
  max-width: 500rpx;
  background: white;
  padding: 60rpx 40rpx;
  border-radius: 20rpx;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.1);
  margin: 0 auto;
}

/* 输入项样式（和登录页统一） */
.input-item {
  margin-bottom: 40rpx;
}

.label {
  display: block;
  font-size: 28rpx;
  color: #333;
  margin-bottom: 10rpx;
}

.input {
  width: 100%;
  padding: 20rpx;
  border: 1rpx solid #eee;
  border-radius: 10rpx;
  font-size: 28rpx;
}

/* 错误提示 */
.error-text {
  display: block;
  color: #ff4444;
  font-size: 24rpx;
  margin-top: 8rpx;
}

/* 用户协议 */
.agreement {
  margin: 30rpx 0 40rpx;
}

.checkbox-item {
  display: flex;
  align-items: center;
  font-size: 26rpx;
  color: #666;
}

.link {
  color: #667eea;
  margin: 0 5rpx;
}

.agreement-error {
  margin-top: 10rpx;
  padding-left: 10rpx;
}

/* 注册按钮（和登录按钮风格统一） */
.register-btn {
  width: 100%;
  padding: 20rpx;
  background-color: #667eea;
  color: white;
  border: none;
  border-radius: 10rpx;
  font-size: 30rpx;
  margin-bottom: 40rpx;
}

.register-btn:disabled {
  background: #ccc;
  color: #999;
}

/* 登录链接 */
.login-link {
  text-align: center;
  font-size: 28rpx;
  color: #666;
}

.login-link .link {
  color: #667eea;
  margin-left: 10rpx;
  font-weight: 500;
}
</style>