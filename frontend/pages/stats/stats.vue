<template>
  <view class="stats-container">
    <!-- 页面头部 -->
    <view class="page-header">
      <text class="page-title">我的数据统计</text>
    </view>

    <!-- 日期筛选器（仅input，无button/uni.datePicker） -->
    <view class="date-filter">
      <input 
        type="date" 
        :value="selectedDate" 
        @change="onDateChange"
        class="date-input"
        :max="today"
      />
    </view>

    <!-- 加载中 -->
    <view class="loading-mask" v-if="loading">
      <text class="loading-text">数据加载中...</text>
    </view>

    <!-- 登录提示 -->
    <view class="login-tip" v-else-if="!token">
      <text class="login-icon">🔑</text>
      <text class="login-text">请先登录后查看数据</text>
      <button class="login-btn" @tap="gotoLogin">去登录</button>
    </view>

    <!-- 核心数据卡片 -->
    <view class="card-grid" v-else-if="Object.keys(stats).length > 0">
      <view class="stat-card">
        <text class="card-label">累计完成任务</text>
        <text class="card-value">{{ stats.completedCount || 0 }}</text>
        <text class="card-unit">个</text>
      </view>
      <view class="stat-card">
        <text class="card-label">待审核任务</text>
        <text class="card-value">{{ stats.pendingCount || 0 }}</text>
        <text class="card-unit">个</text>
      </view>
      <view class="stat-card">
        <text class="card-label">已拒绝任务</text>
        <text class="card-value">{{ stats.rejectedCount || 0 }}</text>
        <text class="card-unit">个</text>
      </view>
      <view class="stat-card">
        <text class="card-label">总碳减排量</text>
        <text class="card-value">{{ formatNumber(stats.totalCarbonReduction || 0) }}</text>
        <text class="card-unit">kg</text>
      </view>
    </view>

    <!-- 无统计数据提示 -->
    <view class="empty-tip" v-else-if="!loading && token">
      <text class="empty-icon">📊</text>
      <text class="empty-text">暂无统计数据</text>
    </view>

    <!-- 任务列表 -->
    <view class="detail-card" v-if="!loading && token && dailyTasks.length > 0">
      <view class="section-title">
        <text>{{ selectedDate === today ? '今日' : selectedDate }}完成的任务</text>
      </view>
      <view class="detail-list">
        <view class="detail-item" v-for="(item, index) in dailyTasks" :key="index">
          <view class="task-info">
            <text class="task-name">{{ item.taskName || '未知任务' }}</text>
            <text class="task-time">完成时间：{{ formatTime(item.completionTime) }}</text>
            <text class="task-status" :class="`status-${item.status?.toLowerCase()}`">
              {{ getStatusText(item.status) }}
            </text>
            <text class="task-remark" v-if="item.reviewRemark">
              审核备注：{{ item.reviewRemark }}
            </text>
          </view>
          <text class="task-carbon">{{ formatNumber(item.carbonPoints || 0) }} kg</text>
        </view>
      </view>
    </view>

    <!-- 当日无任务提示 -->
    <view class="empty-tip" v-if="!loading && token && dailyTasks.length === 0 && Object.keys(stats).length > 0">
      <text>{{ selectedDate === today ? '今日' : selectedDate }}暂无完成任务</text>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      today: '',
      selectedDate: '',
      loading: false,
      token: '', // 登录令牌
      stats: {}, // 统计数据（来自/api/dashboard/stats）
      dailyTasks: [], // 当日任务数据（来自/api/task/my-status）
      baseUrl: 'http://localhost:8080' // 你的后端地址
    };
  },
  onLoad() {
    // 初始化日期
    const now = new Date();
    this.today = this.formatDate(now);
    this.selectedDate = this.today;
    
    // 获取本地Token
    this.token = uni.getStorageSync('token');
    
    // 如果已登录，加载真实数据
    if (this.token) {
      this.loadStatsData();
    }
  },
  methods: {
    /**
     * 跳转到登录页
     */
    gotoLogin() {
      uni.navigateTo({
        url: '/pages/login/login' // 替换为你的登录页路径
      });
    },

    /**
     * 加载真实统计数据（核心：对接你的后端接口）
     */
    async loadStatsData() {
      this.loading = true;
      try {
        // 1. 并行调用两个核心接口，获取真实数据
        const [statsRes, taskRes] = await Promise.all([
          // 调用仪表盘统计接口（用户总数据）
          this.request(`${this.baseUrl}/api/dashboard/stats`, 'GET'),
          // 调用任务状态接口（用户任务列表）
          this.request(`${this.baseUrl}/api/task/my-status`, 'GET')
        ]);

        // 2. 处理统计数据响应
        if (statsRes.code === 200) {
          this.stats = statsRes.data; // 存储真实统计数据
        } else {
          throw new Error(statsRes.message || '获取统计数据失败');
        }

        // 3. 处理任务数据响应，筛选指定日期的任务
        if (taskRes.code === 200) {
          this.dailyTasks = this.filterTasksByDate(taskRes.data.tasks || [], this.selectedDate);
        } else {
          throw new Error(taskRes.message || '获取任务数据失败');
        }

      } catch (err) {
        uni.showToast({ title: err.message, icon: 'none', duration: 3000 });
        console.error('数据加载失败：', err);
        // 清空错误数据
        this.stats = {};
        this.dailyTasks = [];
      } finally {
        this.loading = false;
      }
    },

    /**
     * 通用请求封装（带Token鉴权）
     */
    request(url, method = 'GET', data = {}) {
      return new Promise((resolve, reject) => {
        uni.request({
          url,
          method,
          data,
          header: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${this.token}` // 携带Token鉴权
          },
          success: (res) => {
            if (res.statusCode === 200) {
              resolve(res.data); // 返回后端原始响应
            } else if (res.statusCode === 401) {
              // Token过期/无效，清除本地Token并提示
              uni.removeStorageSync('token');
              this.token = '';
              reject(new Error('登录已过期，请重新登录'));
            } else {
              reject(new Error(`请求失败：${res.statusCode}`));
            }
          },
          fail: (err) => {
            reject(new Error(`网络错误：${err.errMsg}`));
          }
        });
      });
    },

    /**
     * 筛选指定日期的任务（适配后端时间格式）
     */
    filterTasksByDate(tasks, targetDate) {
      if (!Array.isArray(tasks) || tasks.length === 0) return [];
      
      return tasks.filter(task => {
        if (!task.completionTime) return false;
        // 兼容后端两种时间格式：yyyy-MM-ddTHH:mm:ss 或 yyyy-MM-dd HH:mm:ss
        const taskDate = task.completionTime.split('T')[0] || task.completionTime.split(' ')[0];
        return taskDate === targetDate;
      });
    },

    /**
     * 日期变更处理（重新加载对应日期的真实数据）
     */
    onDateChange(e) {
      if (e.detail.value) {
        this.selectedDate = e.detail.value;
        // 重新加载选定日期的真实数据
        if (this.token) {
          this.loadStatsData();
        }
      }
    },

    /**
     * 格式化日期为 yyyy-MM-dd
     */
    formatDate(date) {
      const y = date.getFullYear();
      const m = String(date.getMonth() + 1).padStart(2, '0');
      const d = String(date.getDate()).padStart(2, '0');
      return `${y}-${m}-${d}`;
    },

    /**
     * 格式化数字（保留2位小数）
     */
    formatNumber(num) {
      return isNaN(Number(num)) ? '0.00' : Number(num).toFixed(2);
    },

    /**
     * 格式化时间（适配后端返回格式）
     */
    formatTime(timeStr) {
      if (!timeStr) return '未知时间';
      // 替换T为空格，只显示时分
      return timeStr.replace('T', ' ').substring(0, 16);
    },

    /**
     * 任务状态文本转换（匹配后端状态）
     */
    getStatusText(status) {
      const statusMap = {
        'PENDING': '待审核',
        'COMPLETED': '已完成',
        'REJECTED': '已拒绝'
      };
      return statusMap[status] || '未知状态';
    }
  }
};
</script>

<style scoped>
.stats-container {
  padding: 30rpx;
  background: #f5f5f5;
  min-height: 100vh;
}
.page-header {
  margin-bottom: 30rpx;
}
.page-title {
  font-size: 40rpx;
  font-weight: bold;
  color: #333;
}
.date-filter {
  text-align: right;
  margin-bottom: 30rpx;
}
.date-input {
  padding: 10rpx 20rpx;
  border: 1px solid #667eea;
  border-radius: 20rpx;
  font-size: 24rpx;
  width: 280rpx;
  background: #fff;
}
.loading-mask {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(255,255,255,0.8);
  display: flex;
  justify-content: center;
  align-items: center;
  z-index: 999;
}
.loading-text {
  font-size: 28rpx;
  color: #666;
}
/* 登录提示样式 */
.login-tip {
  text-align: center;
  padding: 100rpx 20rpx;
}
.login-icon {
  font-size: 120rpx;
  display: block;
  margin-bottom: 30rpx;
}
.login-text {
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
}
/* 统计卡片样式 */
.card-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
  margin-bottom: 40rpx;
}
.stat-card {
  flex: 1;
  min-width: 45%;
  background: #fff;
  padding: 30rpx 20rpx;
  border-radius: 16rpx;
  text-align: center;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
  box-sizing: border-box;
}
.card-label {
  font-size: 24rpx;
  color: #666;
  display: block;
  margin-bottom: 10rpx;
}
.card-value {
  font-size: 40rpx;
  font-weight: bold;
  color: #667eea;
  display: block;
}
.card-unit {
  font-size: 20rpx;
  color: #999;
}
/* 任务列表样式 */
.detail-card {
  background: #fff;
  padding: 30rpx;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
}
.section-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 30rpx;
}
.detail-list {
  border-top: 1rpx solid #eee;
  padding-top: 20rpx;
}
.detail-item {
  display: flex;
  justify-content: space-between;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #eee;
}
.task-info {
  flex: 1;
}
.task-name {
  font-size: 30rpx;
  color: #333;
  margin-bottom: 5rpx;
  display: block;
}
.task-time {
  font-size: 22rpx;
  color: #999;
  margin-bottom: 5rpx;
  display: block;
}
.task-status {
  font-size: 22rpx;
  padding: 2rpx 10rpx;
  border-radius: 10rpx;
  display: inline-block;
  margin-bottom: 5rpx;
}
.status-completed {
  color: #4CD964;
  background: rgba(76,217,100,0.1);
}
.status-pending {
  color: #FFCC00;
  background: rgba(255,204,0,0.1);
}
.status-rejected {
  color: #FF6B6B;
  background: rgba(255,107,107,0.1);
}
.task-remark {
  font-size: 22rpx;
  color: #666;
}
.task-carbon {
  font-size: 26rpx;
  color: #667eea;
  font-weight: bold;
  min-width: 120rpx;
  text-align: right;
}
/* 空数据提示 */
.empty-tip {
  text-align: center;
  padding: 40rpx 0;
  color: #999;
  font-size: 28rpx;
  background: #fff;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
  margin-bottom: 40rpx;
}
.empty-icon {
  font-size: 120rpx;
  display: block;
  margin-bottom: 30rpx;
}
.empty-text {
  font-size: 36rpx;
  color: #666;
}
</style>