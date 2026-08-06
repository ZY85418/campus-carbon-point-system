<template>
  <view class="login-container">
    <view class="login-form">
      <view class="title">碳足迹管理系统</view>
      <view class="input-item">
        <text class="label">学号</text>
        <input v-model="studentId" type="text" placeholder="请输入学号" />
      </view>
      <view class="input-item">
        <text class="label">密码</text>
        <input v-model="password" type="password" placeholder="请输入密码" />
      </view>
      <button class="login-btn" @click="login">登录</button>
      
      <!-- 新增：注册入口 -->
      <view class="register-link">
        <text>还没有账号？</text>
        <text class="link" @tap="goToRegister">立即注册</text>
      </view>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      studentId: "",
      password: "",
      baseUrl: "http://localhost:8080"
    };
  },
  methods: {
    async login() {
      // 1. 仅校验学号和密码非空
      if (!this.studentId || !this.password) {
        uni.showToast({ title: "学号和密码不能为空", icon: "none" });
        return;
      }

      try {
        uni.showLoading({ title: "登录中..." });

        // 2. 调用登录接口
        const res = await uni.request({
          url: `${this.baseUrl}/api/user/login`,
          method: "POST",
          header: {
            "Content-Type": "application/json",
            "X-Requested-With": "XMLHttpRequest"
          },
          data: {
            studentId: this.studentId,
            password: this.password
          }
        });

        uni.hideLoading();

        // 3. 解析响应（存储数据库真实id）
        if (res.statusCode === 200) {
          const response = res.data;
          if (response.code === 200 && response.data.token) {
            // 核心：从登录返回值中提取数据库id（优先），或解析Token提取
            let dbUserId = '';
            // 方式1：如果后端登录接口直接返回id，优先用这个
            if (response.data.id) {
              dbUserId = response.data.id;
            } 
            // 方式2：如果后端没返回id，解析Token提取（兼容你的Token格式）
            else {
              try {
                const token = response.data.token;
                const payloadBase64 = token.split('.')[1];
                const payload = JSON.parse(decodeURIComponent(escape(atob(payloadBase64))));
                dbUserId = payload.userId || payload.user_id || '';
              } catch (e) {
                console.error("解析Token失败：", e);
                dbUserId = '';
              }
            }

            // 存储核心字段（dbUserId是数据库真实id：1/4）
            uni.setStorageSync("token", response.data.token);
            uni.setStorageSync("userId", dbUserId); // 存1/4，而非学号
            uni.setStorageSync("userInfo", {
              studentId: this.studentId,
              username: response.data.username || this.studentId
            });

            uni.showToast({ title: "登录成功", icon: "success" });
            
            // 跳转首页
            uni.switchTab({ 
              url: "/pages/index/index",
              fail: () => {
                uni.redirectTo({ url: "/pages/index/index" });
              }
            });
          } else {
            uni.showToast({ title: response.message || "登录失败", icon: "none" });
          }
        } else {
          uni.showToast({ title: `登录失败：${res.statusCode}`, icon: "none" });
        }
      } catch (error) {
        uni.hideLoading();
        console.error("登录请求异常：", error);
        uni.showToast({ title: "网络异常，请检查后端服务", icon: "none" });
      }
    },
    
    // 新增：跳转到注册页面
    goToRegister() {
      uni.navigateTo({
        url: '/pages/register/register' // 请根据你的注册页实际路径修改
      });
    }
  }
};
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background-color: #f5f5f5;
  padding: 30rpx;
}

.login-form {
  width: 100%;
  max-width: 500rpx;
  background: white;
  padding: 60rpx 40rpx;
  border-radius: 20rpx;
  box-shadow: 0 4rpx 20rpx rgba(0,0,0,0.1);
}

.title {
  font-size: 36rpx;
  font-weight: bold;
  text-align: center;
  margin-bottom: 60rpx;
  color: #667eea;
}

.input-item {
  margin-bottom: 40rpx;
}

.label {
  display: block;
  font-size: 28rpx;
  color: #333;
  margin-bottom: 10rpx;
}

input {
  width: 100%;
  padding: 20rpx;
  border: 1rpx solid #eee;
  border-radius: 10rpx;
  font-size: 28rpx;
}

.login-btn {
  width: 100%;
  padding: 20rpx;
  background-color: #667eea;
  color: white;
  border: none;
  border-radius: 10rpx;
  font-size: 30rpx;
  margin-bottom: 30rpx; /* 调整间距，给注册入口留出空间 */
}

/* 新增：注册入口样式 */
.register-link {
  text-align: center;
  font-size: 28rpx;
  color: #666;
}

.register-link .link {
  color: #667eea;
  margin-left: 10rpx;
  font-weight: 500;
}
</style>