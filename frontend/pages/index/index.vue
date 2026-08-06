<template>
  <view class="dashboard">
    <!-- 用户信息卡片 -->
    <view class="user-card">
      <view class="avatar">
        <text>{{ userInfo.username?.charAt(0) || 'U' }}</text>
      </view>
      <view class="user-info">
        <text class="username">{{ userInfo.username || '加载中...' }}</text>
        <text class="rank">排名: 第{{ userInfo.rank || '--' }}名</text>
      </view>
      <view class="points">
        <text class="points-value">{{ formatNumber(userInfo.carbonPoints) }}</text>
        <text class="points-label">碳积分</text>
      </view>
    </view>
    
    <!-- 今日数据统计 -->
    <view class="stats">
      <view class="stat-item" @tap="goToTasks">
        <text class="stat-value">{{ todayData.completedCount || 0 }}</text>
        <text class="stat-label">今日完成任务</text>
      </view>
      <view class="stat-item" @tap="goToTasks">
        <text class="stat-value">{{ todayData.availableTasks || 0 }}</text>
        <text class="stat-label">今日可做任务</text>
      </view>
      <view class="stat-item">
        <text class="stat-value">{{ todayData.streakDays || 0 }}</text>
        <text class="stat-label">连续完成天数</text>
      </view>
    </view>
    
    <!-- 快捷操作 -->
    <view class="quick-actions">
      <view class="section-title">
        <text>快捷操作</text>
      </view>
      <view class="action-grid">
        <view class="action-item" @tap="goToTasks">
          <view class="action-icon">📋</view>
          <text>任务列表</text>
        </view>
        <view class="action-item" @tap="goToStats">
          <view class="action-icon">📊</view>
          <text>数据统计</text>
        </view>
        <view class="action-item" @tap="goToRank">
          <view class="action-icon">🏆</view>
          <text>排行榜</text>
        </view>
        <view class="action-item" @tap="goToProfile">
          <view class="action-icon">👤</view>
          <text>个人中心</text>
        </view>
      </view>
    </view>
    
    <!-- 今日任务列表 -->
    <view class="today-tasks">
      <view class="section-title">
        <text>今日可做任务</text>
        <text @tap="goToTasks" class="more">查看更多 ></text>
      </view>
      <view v-if="recommendedTasks.length > 0">
        <view 
          v-for="task in recommendedTasks" 
          :key="task.id || task.name"
          class="task-item"
        >
          <text class="task-name">{{ task.name }}</text>
          <text class="task-points">+{{ formatNumber(task.carbonPoints) }} 积分</text>
        </view>
      </view>
      <view v-else class="empty">
        <text>今日暂无可做任务~</text>
      </view>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      // 用户基本信息
      userInfo: {
        username: "",
        rank: 0,
        carbonPoints: 0
      },
      // 今日数据
      todayData: {
        completedCount: 0,
        availableTasks: 0,
        streakDays: 0
      },
      // 推荐任务（今日可做）
      recommendedTasks: [],
      // 后端基础地址
      baseUrl: "http://localhost:8080"
    };
  },
  onShow() {
    // 1. 检查Token是否存在，无则跳登录
    const token = uni.getStorageSync("token");
    if (!token) {
      this.goToLogin();
      return;
    }

    // 2. 有Token则加载真实仪表盘数据
    this.loadDashboardData();

    // 3. 补充用户基本信息（从本地存储）
    const localUser = uni.getStorageSync("userInfo");
    if (localUser) {
      this.userInfo.username = localUser.username || localUser.studentId;
    }
  },
  methods: {
    /**
     * 格式化数字（适配BigDecimal）
     */
    formatNumber(num) {
      if (!num) return 0;
      return Number(num).toFixed(2);
    },

    /**
     * 跳转到登录页
     */
    goToLogin() {
      uni.redirectTo({ url: "/pages/login/login" });
    },

    /**
     * 核心：加载真实的仪表盘数据
     */
    async loadDashboardData() {
      try {
        uni.showLoading({ title: "加载数据中..." });

        // 调用后端仪表盘接口（带JWT Token）
        const res = await uni.request({
          url: `${this.baseUrl}/api/dashboard/home`,
          method: "GET",
          header: {
            "Authorization": `Bearer ${uni.getStorageSync("token")}`, // 核心：带Token
            "Content-Type": "application/json",
            "X-Requested-With": "XMLHttpRequest" // 适配你的SecurityConfig
          }
        });

        uni.hideLoading();

        // 解析响应
        if (res.statusCode === 200) {
          const response = res.data;
          if (response.code === 200) {
            // 接口成功，赋值真实数据
            const data = response.data;
            
            // 用户信息（覆盖本地）
            this.userInfo = {
              username: data.user?.username || this.userInfo.username,
              rank: data.user?.rank || 0,
              carbonPoints: data.user?.carbonPoints || 0
            };

            // 今日数据
            this.todayData = {
              completedCount: data.today?.completedCount || 0,
              availableTasks: data.today?.availableTasks || 0,
              streakDays: data.today?.streakDays || 0
            };

            // 推荐任务
            this.recommendedTasks = data.recommendedTasks || [];

            console.log("真实数据加载成功：", data);
          } else if (response.code === 401) {
            // Token失效/无效
            uni.showToast({ title: "登录已过期，请重新登录", icon: "none" });
            uni.removeStorageSync("token");
            this.goToLogin();
          } else {
            uni.showToast({ title: `获取数据失败：${response.message}`, icon: "none" });
          }
        } else if (res.statusCode === 401) {
          // 401未授权（JWT校验失败）
          uni.showToast({ title: "未授权，请重新登录", icon: "none" });
          uni.removeStorageSync("token");
          this.goToLogin();
        } else {
          uni.showToast({ title: `请求失败：${res.statusCode}`, icon: "none" });
        }
      } catch (error) {
        uni.hideLoading();
        console.error("真实数据加载失败：", error);
        uni.showToast({ title: "网络异常，无法加载真实数据", icon: "none" });
      }
    },

    // 修复后的路由跳转方法
    goToTasks() {
      // tabBar页面使用switchTab
      uni.switchTab({
        url: "/pages/task/task",
        fail: (err) => {
          console.error("跳转任务列表失败：", err);
          uni.showToast({ title: "无法打开任务列表", icon: "none" });
        }
      });
    },
    goToStats() {
      // 普通页面使用navigateTo
      uni.navigateTo({
        url: "/pages/stats/stats",
        fail: (err) => {
          console.error("跳转数据统计失败：", err);
          uni.showToast({ title: "无法打开数据统计", icon: "none" });
        }
      });
    },
    goToRank() {
      // 普通页面使用navigateTo
      uni.navigateTo({
        url: "/pages/rank/rank",
        fail: (err) => {
          console.error("跳转排行榜失败：", err);
          uni.showToast({ title: "无法打开排行榜", icon: "none" });
        }
      });
    },
    goToProfile() {
      // tabBar页面使用switchTab
      uni.switchTab({
        url: "/pages/profile/profile",
        fail: (err) => {
          console.error("跳转个人中心失败：", err);
          uni.showToast({ title: "无法打开个人中心", icon: "none" });
        }
      });
    }
  }
};
</script>

<style scoped>
.dashboard {
  padding: 30rpx;
  background-color: #f5f5f5;
  min-height: 100vh;
}

.user-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 24rpx;
  padding: 40rpx;
  display: flex;
  align-items: center;
  color: white;
  margin-bottom: 40rpx;
  box-sizing: border-box;
}

.avatar {
  width: 100rpx;
  height: 100rpx;
  background: rgba(255,255,255,0.2);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
  margin-right: 30rpx;
}

.user-info {
  flex: 1;
}

.username {
  display: block;
  font-size: 36rpx;
  font-weight: bold;
  margin-bottom: 10rpx;
}

.rank {
  font-size: 24rpx;
  opacity: 0.9;
}

.points {
  text-align: center;
}

.points-value {
  display: block;
  font-size: 48rpx;
  font-weight: bold;
}

.points-label {
  font-size: 24rpx;
  opacity: 0.9;
}

.stats {
  display: flex;
  justify-content: space-between;
  margin-bottom: 40rpx;
  box-sizing: border-box;
}

.stat-item {
  flex: 1;
  text-align: center;
  background: white;
  border-radius: 16rpx;
  padding: 30rpx 20rpx;
  margin: 0 10rpx;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
  box-sizing: border-box;
}

.stat-value {
  display: block;
  font-size: 40rpx;
  font-weight: bold;
  color: #667eea;
  margin-bottom: 10rpx;
}

.stat-label {
  color: #666;
  font-size: 24rpx;
}

.section-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30rpx;
  font-size: 32rpx;
  font-weight: bold;
}

.more {
  color: #667eea;
  font-size: 24rpx;
  font-weight: normal;
}

.action-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20rpx;
  margin-bottom: 40rpx;
}

.action-item {
  text-align: center;
  background: white;
  border-radius: 16rpx;
  padding: 30rpx 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
  /* 增加点击反馈 */
  cursor: pointer;
  touch-action: manipulation;
}

.action-item:active {
  background-color: #f8f8f8;
  transform: scale(0.98);
  transition: all 0.2s ease;
}

.action-icon {
  font-size: 50rpx;
  margin-bottom: 10rpx;
}

.today-tasks {
  background: white;
  border-radius: 16rpx;
  padding: 30rpx;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
}

.task-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #eee;
}

.task-name {
  font-size: 30rpx;
}

.task-points {
  color: #07c160;
  font-weight: bold;
}

.empty {
  text-align: center;
  padding: 40rpx;
  color: #999;
}
</style>