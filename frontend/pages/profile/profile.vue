<template>
  <view class="profile-container">
    <view v-if="loading" class="loading-container">
      <view class="spinner"></view>
      <text>加载用户信息中...</text>
    </view>
    <view v-else-if="!hasUserInfo" class="no-user-info">
      <text class="no-user-icon">👤</text>
      <text class="no-user-text">{{ error || '未检测到登录信息' }}</text>
      <button class="login-btn" @tap="goToLogin">立即登录</button>
      <button class="test-btn" @tap="setTestUserId">填充测试用户ID(1/4)</button>
    </view>
    <view v-else-if="error" class="error-message">
      <text class="icon-error">⚠️</text>
      <text>{{ error }}</text>
    </view>
    <view v-else class="profile-card">
      <view class="avatar-section">
        <view class="avatar-container">
          <image 
            :src="userInfo.avatar || defaultAvatar" 
            alt="用户头像" 
            class="avatar"
            mode="aspectFill"
          ></image>
          <view class="avatar-upload-btn" @tap="chooseAvatar">
            <text class="icon-upload">📷</text>
            <text> 更换头像</text>
          </view>
        </view>
        <text class="username">{{ userInfo.username || '未设置' }}</text>
        <text class="student-id">{{ userInfo.studentId || '未设置' }}</text>
      </view>
      <view class="info-cards">
        <view class="info-card">
          <text class="card-title">基本信息</text>
          <view class="info-item">
            <text class="info-label">学院：</text>
            <text class="info-value">{{ userInfo.college || '未设置' }}</text>
          </view>
          <view class="info-item">
            <text class="info-label">年级：</text>
            <text class="info-value">{{ userInfo.grade || '未设置' }}</text>
          </view>
          <view class="info-item">
            <text class="info-label">学号：</text>
            <text class="info-value">{{ userInfo.studentId || '未设置' }}</text>
          </view>
          <view class="info-item">
            <text class="info-label">注册时间：</text>
            <text class="info-value">{{ formatDate(userInfo.createdAt) }}</text>
          </view>
        </view>
        <view class="info-card">
          <text class="card-title">碳账户</text>
          <view class="info-item carbon-points">
            <text class="info-label">当前碳积分：</text>
            <text class="info-value">{{ formatNumber(userInfo.carbonPoints) }}</text>
          </view>
          <view class="info-item">
            <text class="info-label">总减碳量：</text>
            <text class="info-value">{{ formatNumber(userInfo.totalCarbonReduction) }} kg</text>
          </view>
          <button class="view-details-btn" @tap="navigateToCarbonDetails">
            <text>查看详情</text>
            <text class="icon-arrow-right">→</text>
          </button>
        </view>
      </view>
      <view class="action-buttons">
        <button class="edit-btn" @tap="enterEditMode">
          <text>编辑资料</text>
        </button>
        <button class="logout-btn" @tap="handleLogout">
          <text>退出登录</text>
        </button>
      </view>
    </view>
    <view v-if="isEditing" class="modal-backdrop" @tap="exitEditMode">
      <view class="modal" @tap.stop>
        <view class="modal-header">
          <text class="modal-title">编辑个人资料</text>
          <button class="close-btn" @tap="exitEditMode">
            <text>×</text>
          </button>
        </view>
        <view class="modal-body">
          <view class="form-group">
            <text class="form-label">用户名</text>
            <input 
              type="text" 
              v-model="editForm.username" 
              placeholder="请输入用户名"
            ></input>
          </view>
          <view class="form-group">
            <text class="form-label">学院</text>
            <input 
              type="text" 
              v-model="editForm.college"
              placeholder="请输入学院"
            ></input>
          </view>
          <view class="form-group">
            <text class="form-label">年级</text>
            <input 
              type="text" 
              v-model="editForm.grade"
              placeholder="请输入年级"
            ></input>
          </view>
          <view class="form-actions">
            <button class="cancel-btn" @tap="exitEditMode">
              <text>取消</text>
            </button>
            <button class="save-btn" @tap="saveProfile">
              <text>保存</text>
            </button>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      userInfo: {},
      loading: true,
      error: '',
      isEditing: false,
      editForm: {
        username: '',
        college: '',
        grade: ''
      },
      defaultAvatar: '/static/images/default-avatar.png',
      hasUserInfo: false,
      baseUrl: "http://localhost:8080"
    };
  },
  onShow() {
    console.log("===== profile onShow 调试 =====");
    const token = uni.getStorageSync("token");
    console.log("token：", token);
    
    // 核心修复：先从Token解析userId，再补充到本地存储
    const userIdFromToken = this.parseUserIdFromToken(token);
    console.log("userId（从Token解析）：", userIdFromToken);
    console.log("userId（本地存储）：", uni.getStorageSync("userId"));
    
    // 如果Token中有userId但本地没有，自动补充
    if (userIdFromToken && !uni.getStorageSync("userId")) {
      uni.setStorageSync("userId", userIdFromToken);
      console.log("已从Token自动补充userId到本地存储：", userIdFromToken);
    }
    
    if (!token) {
      this.loading = false;
      this.error = '';
      return;
    }
    this.fetchUserInfo();
  },
  methods: {
    /**
     * 核心修复：从JWT Token中解析userId（解决atob解码问题）
     */
    parseUserIdFromToken(token) {
      if (!token) return '';
      
      try {
        // JWT格式：header.payload.signature，只解析payload部分
        const parts = token.split('.');
        if (parts.length !== 3) return '';
        
        // 修复atob解码问题：处理URL安全的Base64和填充字符
        const payloadBase64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
        // 补充Base64填充字符（长度必须是4的倍数）
        const padded = payloadBase64.padEnd(payloadBase64.length + (4 - payloadBase64.length % 4) % 4, '=');
        
        // 解码并解析JSON
        const payload = JSON.parse(decodeURIComponent(escape(atob(padded))));
        return payload.userId || payload.user_id || '';
      } catch (e) {
        console.error("解析Token中的userId失败：", e);
        return '';
      }
    },
    
    formatNumber(num) {
      if (!num) return 0;
      return Number(num).toFixed(2);
    },
    
    /**
     * 修复：优先从Token解析userId，本地存储兜底
     */
    getUserId() {
      // 1. 先从本地存储获取
      let userId = uni.getStorageSync('userId');
      // 2. 本地没有则从Token解析
      if (!userId) {
        userId = this.parseUserIdFromToken(uni.getStorageSync("token"));
        // 3. 解析到则更新本地存储
        if (userId) {
          uni.setStorageSync('userId', userId);
        }
      }
      return userId || '';
    },
    
    goToLogin() {
      uni.redirectTo({ url: "/pages/login/login" });
    },
    
    setTestUserId() {
      const testUserId = '4'; // 匹配你的Token中的userId=4
      uni.setStorageSync('userId', testUserId);
      uni.setStorageSync('token', uni.getStorageSync('token') || 'test_token_123');
      uni.showToast({ title: '已填充测试用户ID(4)', icon: 'success' });
      this.fetchUserInfo();
    },
    
    fetchUserInfo() {
      const userId = this.getUserId();
      console.log("===== fetchUserInfo 调试 =====");
      console.log("最终使用的userId：", userId);
      console.log("token：", `Bearer ${uni.getStorageSync("token")}`);
      
      if (!userId) {
        this.loading = false;
        this.hasUserInfo = false;
        this.error = '缺少用户ID，请先登录';
        return;
      }

      uni.request({
        url: `${this.baseUrl}/api/user/info/${userId}`,
        method: "GET",
        header: {
          "Authorization": `Bearer ${uni.getStorageSync("token")}`,
          "Content-Type": "application/json"
        },
        success: (res) => {
          console.log("===== 接口返回 =====");
          console.log("statusCode：", res.statusCode);
          console.log("data：", res.data);
          
          if (res.statusCode === 200) {
            const response = res.data;
            if (response.code === 200) {
              // 兼容后端下划线/驼峰字段
              this.userInfo = {
                username: response.data.username || response.data.user_name || '',
                studentId: response.data.studentId || response.data.student_id || '',
                college: response.data.college || response.data.college_name || '',
                grade: response.data.grade || response.data.grade_name || '',
                carbonPoints: response.data.carbonPoints || response.data.carbon_points || 0,
                totalCarbonReduction: response.data.totalCarbonReduction || response.data.total_carbon_reduction || 0,
                createdAt: response.data.createdAt || response.data.create_time || '',
                avatar: response.data.avatar || ''
              };
              this.hasUserInfo = true;
              this.error = '';
              this.editForm = {
                username: this.userInfo.username || '',
                college: this.userInfo.college || '',
                grade: this.userInfo.grade || ''
              };
            } else {
              this.error = response.message || '获取用户信息失败';
              this.hasUserInfo = false;
            }
          } else if (res.statusCode === 401) {
            this.error = '登录已过期，请重新登录';
            this.hasUserInfo = false;
            uni.removeStorageSync('token');
            uni.removeStorageSync('userId');
          } else {
            this.error = `请求失败：${res.statusCode}`;
            this.hasUserInfo = false;
          }
        },
        fail: (err) => {
          console.error("请求失败：", err);
          this.error = '网络错误，请检查后端服务';
          this.hasUserInfo = false;
        },
        complete: () => {
          this.loading = false;
        }
      });
    },
    
    formatDate(dateString) {
      if (!dateString) return '未设置';
      const date = new Date(dateString);
      return `${date.getFullYear()}-${(date.getMonth() + 1).toString().padStart(2, '0')}-${date.getDate().toString().padStart(2, '0')} ${date.getHours().toString().padStart(2, '0')}:${date.getMinutes().toString().padStart(2, '0')}`;
    },
    
    enterEditMode() {
      this.editForm = {
        username: this.userInfo.username || '',
        college: this.userInfo.college || '',
        grade: this.userInfo.grade || ''
      };
      this.isEditing = true;
    },
    
    exitEditMode() {
      this.isEditing = false;
    },
    
    saveProfile() {
      const userId = this.getUserId();
      if (!userId) {
        uni.showToast({ title: "用户ID不存在", icon: "none" });
        return;
      }

      uni.request({
        url: `${this.baseUrl}/api/user/update/${userId}`,
        method: "PUT",
        header: {
          "Authorization": `Bearer ${uni.getStorageSync("token")}`,
          "Content-Type": "application/json"
        },
        data: this.editForm,
        success: (res) => {
          if (res.statusCode === 200 && res.data.code === 200) {
            this.fetchUserInfo();
            this.isEditing = false;
            uni.showToast({ title: '资料更新成功', icon: 'success' });
          } else {
            uni.showToast({ title: res.data?.message || '更新失败', icon: 'none' });
          }
        },
        fail: (err) => {
          console.error('更新资料失败:', err);
          uni.showToast({ title: '更新资料失败，请重试', icon: 'none' });
        }
      });
    },
    
    chooseAvatar() {
      uni.chooseImage({
        count: 1,
        sizeType: ['original', 'compressed'],
        sourceType: ['album', 'camera'],
        success: (res) => {
          const tempFilePath = res.tempFilePaths[0];
          this.uploadAvatar(tempFilePath);
        }
      });
    },
    
    uploadAvatar(filePath) {
      const userId = this.getUserId();
      if (!userId) return;

      uni.uploadFile({
        url: `${this.baseUrl}/api/user/update-avatar/${userId}`,
        filePath: filePath,
        name: 'avatar',
        header: {
          "Authorization": `Bearer ${uni.getStorageSync("token")}`
        },
        success: () => {
          this.fetchUserInfo();
          uni.showToast({ title: '头像更新成功', icon: 'success' });
        },
        fail: (err) => {
          console.error('上传头像失败:', err);
          uni.showToast({ title: '上传头像失败，请重试', icon: 'none' });
        }
      });
    },
    
    handleLogout() {
      uni.showModal({
        title: '提示',
        content: '确定要退出登录吗？',
        success: (res) => {
          if (res.confirm) {
            uni.removeStorageSync('userId');
            uni.removeStorageSync('token');
            uni.removeStorageSync('userInfo');
            this.goToLogin();
          }
        }
      });
    },
    
    navigateToCarbonDetails() {
      uni.navigateTo({ 
        url: "/pages/carbon-details/carbon-details",
        fail: (err) => {
          console.error("跳转碳积分详情失败：", err);
          uni.showToast({ title: "无法打开碳积分详情", icon: "none" });
        }
      });
    }
  }
};
</script>

<style scoped>
.profile-container {
  width: 100%;
  min-height: 100vh;
  padding: 20rpx;
  box-sizing: border-box;
  background-color: #f5f5f5;
}
.loading-container {
  text-align: center;
  padding: 50rpx 0;
}
.spinner {
  width: 40rpx;
  height: 40rpx;
  margin: 0 auto;
  border: 4rpx solid #f3f3f3;
  border-top: 4rpx solid #667eea;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}
@keyframes spin {
  0% { transform: rotate(0deg); }
  100% { transform: rotate(360deg); }
}
.no-user-info {
  text-align: center;
  padding: 100rpx 20rpx;
}
.no-user-icon {
  font-size: 120rpx;
  display: block;
  margin-bottom: 30rpx;
}
.no-user-text {
  font-size: 36rpx;
  color: #666;
  margin-bottom: 40rpx;
  display: block;
}
.login-btn {
  background: #667eea;
  color: white;
  border: none;
  border-radius: 40rpx;
  padding: 20rpx 60rpx;
  font-size: 32rpx;
  margin-bottom: 20rpx;
}
.test-btn {
  background: #f5f5f5;
  color: #666;
  border: 1rpx solid #ddd;
  border-radius: 40rpx;
  padding: 20rpx 60rpx;
  font-size: 28rpx;
}
.error-message {
  color: #e74c3c;
  background-color: #fadbd8;
  padding: 15rpx;
  border-radius: 4rpx;
  text-align: center;
  margin-bottom: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
}
.icon-error {
  margin-right: 8rpx;
  font-size: 32rpx;
}
.profile-card {
  background: white;
  border-radius: 10rpx;
  box-shadow: 0 2rpx 10rpx rgba(0, 0, 0, 0.1);
  overflow: hidden;
}
.avatar-section {
  text-align: center;
  padding: 30rpx 20rpx;
  border-bottom: 1rpx solid #f0f0f0;
}
.avatar-container {
  position: relative;
  width: 150rpx;
  height: 150rpx;
  margin: 0 auto 20rpx;
}
.avatar {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  border: 4rpx solid #f5f5f5;
}
.avatar-upload-btn {
  position: absolute;
  bottom: 0;
  right: 0;
  background: #667eea;
  color: white;
  border-radius: 20rpx;
  padding: 10rpx;
  font-size: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.username {
  display: block;
  margin: 0 0 10rpx;
  font-size: 48rpx;
  color: #333;
  font-weight: bold;
}
.student-id {
  color: #666;
  margin: 0 0 20rpx;
  font-size: 32rpx;
  display: block;
}
.info-cards {
  display: flex;
  flex-wrap: wrap;
  padding: 20rpx;
  gap: 20rpx;
}
.info-card {
  flex: 1;
  min-width: 300rpx;
  background: #f9f9f9;
  border-radius: 8rpx;
  padding: 20rpx;
}
.card-title {
  margin-top: 0;
  color: #333;
  border-bottom: 1rpx solid #e0e0e0;
  padding-bottom: 10rpx;
  margin-bottom: 15rpx;
  font-size: 36rpx;
  font-weight: bold;
  display: block;
}
.info-item {
  margin-bottom: 15rpx;
  display: flex;
  justify-content: space-between;
  font-size: 28rpx;
}
.info-label {
  color: #666;
  font-weight: 500;
}
.info-value {
  color: #333;
}
.carbon-points .info-value {
  color: #07c160;
  font-weight: bold;
  font-size: 36rpx;
}
.view-details-btn {
  background: #667eea;
  color: white;
  border: none;
  padding: 8rpx 15rpx;
  border-radius: 4rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 10rpx;
  font-size: 28rpx;
}
.icon-arrow-right {
  margin-left: 5rpx;
  font-size: 28rpx;
}
.action-buttons {
  display: flex;
  justify-content: center;
  gap: 20rpx;
  padding: 20rpx;
  border-top: 1rpx solid #f0f0f0;
}
.edit-btn, .logout-btn {
  padding: 10rpx 20rpx;
  border-radius: 4rpx;
  font-size: 32rpx;
  height: 80rpx;
  line-height: 80rpx;
}
.edit-btn {
  background: #667eea;
  color: white;
  border: none;
}
.logout-btn {
  background: transparent;
  color: #e74c3c;
  border: 1rpx solid #e74c3c;
}
.modal-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}
.modal {
  background: white;
  border-radius: 8rpx;
  width: 90%;
  max-width: 500rpx;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.15);
}
.modal-header {
  padding: 15rpx 20rpx;
  border-bottom: 1rpx solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.modal-title {
  margin: 0;
  color: #333;
  font-size: 36rpx;
  font-weight: bold;
}
.close-btn {
  background: transparent;
  border: none;
  font-size: 40rpx;
  color: #666;
  width: 60rpx;
  height: 60rpx;
  line-height: 60rpx;
  padding: 0;
}
.modal-body {
  padding: 20rpx;
}
.form-group {
  margin-bottom: 15rpx;
}
.form-label {
  display: block;
  margin-bottom: 5rpx;
  color: #666;
  font-size: 28rpx;
}
.form-group input {
  width: 100%;
  padding: 10rpx;
  border: 1rpx solid #ddd;
  border-radius: 4rpx;
  font-size: 28rpx;
  height: 80rpx;
  box-sizing: border-box;
}
.form-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10rpx;
  margin-top: 20rpx;
}
.cancel-btn, .save-btn {
  padding: 8rpx 15rpx;
  border-radius: 4rpx;
  font-size: 28rpx;
  height: 70rpx;
  line-height: 70rpx;
}
.cancel-btn {
  background: transparent;
  color: #666;
  border: 1rpx solid #ddd;
}
.save-btn {
  background: #07c160;
  color: white;
  border: none;
}
</style>