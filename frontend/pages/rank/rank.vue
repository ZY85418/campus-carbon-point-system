<template>
  <view class="rank-container">
    <!-- 头部 -->
    <view class="header">
      <text class="title">🏆 碳积分排行榜</text>
      <text class="subtitle">看看谁是环保达人</text>
    </view>
    
    <!-- 我的排名 -->
    <view class="my-rank-card" v-if="myRank">
      <view class="avatar-container">
        <view class="avatar">
          <text>{{ myRank.username?.charAt(0) || 'U' }}</text>
        </view>
        <view class="crown" v-if="toNumber(myRank.rank) <= 3">👑</view>
      </view>
      
      <view class="my-info">
        <text class="my-name">{{ myRank.username || '我' }}</text>
        <text class="my-points">{{ myRank.points || '0.00' }} 积分</text>
      </view>
      
      <view class="rank-badge">
        <text class="rank-number">第{{ myRank.rank || '0' }}名</text>
        <text class="rank-percent">前{{ myRank.percent || '0.00' }}%</text>
      </view>
    </view>
    
    <!-- 排行榜切换 -->
    <view class="rank-tabs">
      <view 
        v-for="tab in tabs" 
        :key="tab.id"
        class="tab-item"
        :class="{ 'active': activeTab === tab.id }"
        @tap="switchTab(tab.id)"
      >
        <text>{{ tab.name }}</text>
        <view class="tab-indicator" v-if="activeTab === tab.id"></view>
      </view>
    </view>
    
    <!-- 排行榜内容 -->
    <scroll-view scroll-y class="rank-list">
      <!-- 前三名奖台 -->
      <view class="podium" v-if="topThree.length > 0">
        <view class="podium-item second" v-if="topThree[1]">
          <view class="medal">🥈</view>
          <view class="podium-avatar">
            <text>{{ topThree[1]?.username?.charAt(0) || '?' }}</text>
          </view>
          <text class="podium-name">{{ topThree[1]?.username || '-' }}</text>
          <text class="podium-points">{{ topThree[1]?.points || '0.00' }}</text>
        </view>
        
        <view class="podium-item first" v-if="topThree[0]">
          <view class="medal">🥇</view>
          <view class="podium-avatar">
            <text>{{ topThree[0]?.username?.charAt(0) || '?' }}</text>
          </view>
          <text class="podium-name">{{ topThree[0]?.username || '-' }}</text>
          <text class="podium-points">{{ topThree[0]?.points || '0.00' }}</text>
        </view>
        
        <view class="podium-item third" v-if="topThree[2]">
          <view class="medal">🥉</view>
          <view class="podium-avatar">
            <text>{{ topThree[2]?.username?.charAt(0) || '?' }}</text>
          </view>
          <text class="podium-name">{{ topThree[2]?.username || '-' }}</text>
          <text class="podium-points">{{ topThree[2]?.points || '0.00' }}</text>
        </view>
      </view>
      
      <!-- 排行榜列表 -->
      <view class="list-container">
        <view 
          v-for="(user, index) in rankList" 
          :key="user.id || index"
          class="rank-item"
          :class="{ 
            'top-three': toNumber(user.rank) <= 3,
            'current-user': toNumber(user.id) === toNumber(currentUserId) 
          }"
        >
          <!-- 排名 -->
          <view class="rank-order">
            <text v-if="toNumber(user.rank) <= 3" class="medal-icon">
              {{ toNumber(user.rank) === 1 ? '🥇' : toNumber(user.rank) === 2 ? '🥈' : '🥉' }}
            </text>
            <text v-else class="rank-number">{{ user.rank || '0' }}</text>
          </view>
          
          <!-- 头像 -->
          <view class="user-avatar">
            <text>{{ user.username?.charAt(0) || 'U' }}</text>
          </view>
          
          <!-- 用户信息 -->
          <view class="user-info">
            <text class="user-name">{{ user.username }}</text>
            <text class="user-stats">
              完成任务: {{ user.completedTasks || '0' }}个
            </text>
          </view>
          
          <!-- 积分 -->
          <view class="user-points">
            <text class="points-value">{{ user.points || '0.00' }}</text>
            <text class="points-label">积分</text>
          </view>
          
          <!-- 等级徽章 -->
          <view class="level-badge" :class="getLevelClass(user.points)">
            <text>{{ getLevel(user.points) }}</text>
          </view>
        </view>
      </view>
      
      <!-- 加载状态 -->
      <view class="loading" v-if="loading">
        <text>加载中...</text>
      </view>
      
      <!-- 空状态 -->
      <view class="empty" v-if="!loading && rankList.length === 0 && topThree.length === 0">
        <text class="empty-icon">📊</text>
        <text class="empty-text">暂无排行榜数据</text>
        <text class="empty-hint">快去完成任务赚取积分吧！</text>
      </view>
    </scroll-view>
    
    <!-- 排行榜规则 -->
    <view class="rules">
      <text class="rules-title">📋 排行榜规则</text>
      <view class="rules-content">
        <text>1. 积分通过完成环保任务获得</text>
        <text>2. 每日凌晨更新排名数据</text>
        <text>3. 每月前10名可获得额外奖励</text>
        <text>4. 连续7天完成任务获得"坚持达人"称号</text>
      </view>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      activeTab: 'total',
      tabs: [
        { id: 'total', name: '总榜' },
        { id: 'week', name: '周榜' },
        { id: 'month', name: '月榜' }
      ],
      rankList: [],
      topThree: [],
      myRank: null,
      currentUserId: null,
      loading: false,
      baseUrl: "http://localhost:8080",
      token: uni.getStorageSync('token') || '',
      isLogin: false
    };
  },
  
  methods: {
    // 核心工具方法：安全转换字符串为数字（兼容BigDecimal序列化的字符串）
    toNumber(value) {
      if (value === null || value === undefined || value === '') {
        return 0;
      }
      // 直接转数字，保留精度（如"100.00"→100，"50.50"→50.5）
      return Number(value);
    },
    
    // 等级判断（兼容字符串数值）
    getLevelClass(points) {
      const numPoints = this.toNumber(points);
      if (numPoints >= 1000) return 'level-master';
      if (numPoints >= 500) return 'level-expert';
      if (numPoints >= 200) return 'level-advanced';
      if (numPoints >= 50) return 'level-intermediate';
      return 'level-beginner';
    },
    
    // 获取等级名称（兼容字符串数值）
    getLevel(points) {
      const numPoints = this.toNumber(points);
      if (numPoints >= 1000) return '大师';
      if (numPoints >= 500) return '专家';
      if (numPoints >= 200) return '高级';
      if (numPoints >= 50) return '中级';
      return '初级';
    },
    
    switchTab(tabId) {
      this.activeTab = tabId;
      this.loadRankData();
    },
    
    async loadRankData() {
      this.loading = true;
      this.rankList = [];
      this.topThree = [];
      
      try {
        const apiPathMap = {
          total: 'total',
          week: 'weekly',
          month: 'monthly'
        };
        const apiPath = apiPathMap[this.activeTab];
        
        const response = await uni.request({
          url: `${this.baseUrl}/api/rank/${apiPath}`,
          method: 'GET',
          header: {
            'Content-Type': 'application/json',
            'Accept': 'application/json'
          },
          data: {
            page: 1,
            size: 20
          }
        });

        if (response.statusCode >= 200 && response.statusCode < 300) {
          const resData = response.data;
          if (resData && resData.code === 200) {
            const rankData = resData.data || {};
            // 核心：不转换数值类型，仅保留原始字符串（兼容BigDecimal）
            const dataList = (rankData.users || []).map(item => ({
              ...item,
              // 仅兜底空值，不转换类型
              id: item.id || '0',
              points: item.points || '0.00',
              totalCarbonReduction: item.totalCarbonReduction || '0.00',
              rank: item.rank || '0',
              completedTasks: item.completedTasks || '0'
            }));
            
            this.topThree = dataList.slice(0, 3);
            this.rankList = dataList.slice(3);
            console.log('排行榜数据加载成功:', dataList);
          } else {
            throw new Error(resData?.message || '获取排行榜数据失败：接口返回错误码');
          }
        } else {
          throw new Error(`服务器错误：${response.statusCode}`);
        }
        
      } catch (error) {
        console.error('加载排行榜失败:', error);
        uni.showToast({
          title: error.message || '加载失败',
          icon: 'none',
          duration: 2000
        });
      } finally {
        this.loading = false;
      }
    },
    
    async loadMyRank() {
      if (!this.isLogin || !this.currentUserId) {
        uni.showToast({
          title: '请先登录查看我的排名',
          icon: 'none'
        });
        return;
      }
      
      try {
        const response = await uni.request({
          url: `${this.baseUrl}/api/rank/my`,
          method: 'GET',
          header: {
            'Content-Type': 'application/json',
            'Authorization': `Bearer ${this.token}`,
            'Accept': 'application/json'
          },
          data: {
            userId: this.currentUserId
          }
        });

        if (response.statusCode >= 200 && response.statusCode < 300) {
          const resData = response.data;
          if (resData && resData.code === 200) {
            const myRankData = resData.data || {};
            const userInfo = myRankData.user || {};
            const totalRankInfo = myRankData.totalRank || {};
            
            // 适配我的排名数据，保留原始字符串类型
            this.myRank = {
              id: userInfo.id || this.currentUserId,
              username: userInfo.username || '未知用户',
              points: userInfo.points || '0.00',
              rank: totalRankInfo.position || '0',
              percent: totalRankInfo.topPercentage || '0.00'
            };
            console.log('我的排名数据加载成功:', this.myRank);
          } else {
            throw new Error(resData?.message || '获取我的排名失败：接口返回错误码');
          }
        } else if (response.statusCode === 401) {
          uni.removeStorageSync('token');
          uni.removeStorageSync('userInfo');
          this.token = '';
          this.isLogin = false;
          this.myRank = null;
          throw new Error('登录已过期，请重新登录');
        } else {
          throw new Error(`服务器错误：${response.statusCode}`);
        }
        
      } catch (error) {
        console.error('加载我的排名失败:', error);
        uni.showToast({
          title: error.message || '获取我的排名失败',
          icon: 'none'
        });
        this.myRank = null;
      }
    },
    
    viewUserDetail(userId) {
      uni.navigateTo({
        url: `/pages/user/detail?id=${userId}`
      });
    }
  },
  
  onLoad() {
    this.isLogin = !!this.token;
    const userInfo = uni.getStorageSync('userInfo');
    if (userInfo && userInfo.id) {
      this.currentUserId = userInfo.id; // 保留原始类型（字符串/数字）
    }
  },
  
  onShow() {
    this.token = uni.getStorageSync('token') || '';
    this.isLogin = !!this.token;
    this.loadRankData();
    if (this.isLogin && this.currentUserId) {
      this.loadMyRank();
    } else {
      this.myRank = null;
    }
  }
};
</script>

<style scoped>
/* 样式部分完全不变，无需修改 */
.rank-container {
  background: linear-gradient(180deg, #f5f7fa 0%, #ffffff 100%);
  min-height: 100vh;
}

.header {
  padding: 60rpx 40rpx 30rpx;
  text-align: center;
}

.title {
  display: block;
  font-size: 40rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 10rpx;
}

.subtitle {
  font-size: 28rpx;
  color: #666;
}

.my-rank-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 24rpx;
  margin: 0 40rpx 30rpx;
  padding: 40rpx;
  display: flex;
  align-items: center;
  color: white;
  box-shadow: 0 8rpx 30rpx rgba(102, 126, 234, 0.3);
}

.avatar-container {
  position: relative;
  margin-right: 30rpx;
}

.avatar {
  width: 100rpx;
  height: 100rpx;
  background: rgba(255, 255, 255, 0.3);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
  font-weight: bold;
}

.crown {
  position: absolute;
  top: -20rpx;
  right: -10rpx;
  font-size: 30rpx;
}

.my-info {
  flex: 1;
}

.my-name {
  display: block;
  font-size: 36rpx;
  font-weight: bold;
  margin-bottom: 10rpx;
}

.my-points {
  font-size: 28rpx;
  opacity: 0.9;
}

.rank-badge {
  text-align: center;
  background: rgba(255, 255, 255, 0.2);
  border-radius: 20rpx;
  padding: 15rpx 25rpx;
}

.rank-number {
  display: block;
  font-size: 32rpx;
  font-weight: bold;
}

.rank-percent {
  font-size: 24rpx;
  opacity: 0.8;
}

.rank-tabs {
  display: flex;
  background: white;
  margin: 0 40rpx 30rpx;
  border-radius: 12rpx;
  padding: 10rpx;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
}

.tab-item {
  flex: 1;
  text-align: center;
  padding: 20rpx;
  font-size: 30rpx;
  color: #666;
  position: relative;
}

.tab-item.active {
  color: #667eea;
  font-weight: bold;
}

.tab-indicator {
  position: absolute;
  bottom: 0;
  left: 50%;
  transform: translateX(-50%);
  width: 60%;
  height: 4rpx;
  background: #667eea;
  border-radius: 2rpx;
}

.rank-list {
  height: calc(100vh - 600rpx);
  padding: 0 40rpx;
}

.podium {
  display: flex;
  justify-content: center;
  align-items: flex-end;
  margin-bottom: 50rpx;
  height: 200rpx;
}

.podium-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 20rpx;
  position: relative;
}

.podium-item.first {
  order: 2;
  height: 200rpx;
  background: linear-gradient(180deg, #ffd700 0%, #ffed4e 100%);
  border-radius: 20rpx 20rpx 0 0;
  margin: 0 10rpx;
}

.podium-item.second {
  order: 1;
  height: 160rpx;
  background: linear-gradient(180deg, #c0c0c0 0%, #e0e0e0 100%);
  border-radius: 20rpx 20rpx 0 0;
}

.podium-item.third {
  order: 3;
  height: 140rpx;
  background: linear-gradient(180deg, #cd7f32 0%, #e6a65c 100%);
  border-radius: 20rpx 20rpx 0 0;
}

.medal {
  font-size: 40rpx;
  margin-bottom: 15rpx;
}

.podium-avatar {
  width: 80rpx;
  height: 80rpx;
  background: rgba(255, 255, 255, 0.3);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: bold;
  margin-bottom: 10rpx;
}

.podium-name {
  font-size: 26rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 5rpx;
}

.podium-points {
  font-size: 24rpx;
  color: #666;
}

.list-container {
  background: white;
  border-radius: 20rpx;
  overflow: hidden;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
}

.rank-item {
  display: flex;
  align-items: center;
  padding: 30rpx;
  border-bottom: 1rpx solid #f0f0f0;
  transition: all 0.3s;
}

.rank-item:last-child {
  border-bottom: none;
}

.rank-item.current-user {
  background: rgba(102, 126, 234, 0.1);
}

.rank-order {
  width: 80rpx;
  text-align: center;
}

.rank-number {
  font-size: 36rpx;
  font-weight: bold;
  color: #333;
}

.medal-icon {
  font-size: 40rpx;
}

.user-avatar {
  width: 80rpx;
  height: 80rpx;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 32rpx;
  font-weight: bold;
  margin: 0 20rpx;
}

.user-info {
  flex: 1;
}

.user-name {
  display: block;
  font-size: 32rpx;
  font-weight: 500;
  color: #333;
  margin-bottom: 5rpx;
}

.user-stats {
  font-size: 24rpx;
  color: #999;
}

.user-points {
  text-align: center;
  margin: 0 20rpx;
}

.points-value {
  display: block;
  font-size: 36rpx;
  font-weight: bold;
  color: #ff9900;
}

.points-label {
  font-size: 22rpx;
  color: #999;
}

.level-badge {
  padding: 10rpx 20rpx;
  border-radius: 20rpx;
  font-size: 24rpx;
  font-weight: bold;
  color: white;
}

.level-beginner {
  background: #95a5a6;
}

.level-intermediate {
  background: #3498db;
}

.level-advanced {
  background: #9b59b6;
}

.level-expert {
  background: #e74c3c;
}

.level-master {
  background: linear-gradient(135deg, #ffd700 0%, #ff9900 100%);
}

.loading {
  text-align: center;
  padding: 60rpx;
  color: #999;
}

.empty {
  text-align: center;
  padding: 100rpx 40rpx;
}

.empty-icon {
  font-size: 80rpx;
  display: block;
  margin-bottom: 30rpx;
}

.empty-text {
  display: block;
  font-size: 32rpx;
  color: #666;
  margin-bottom: 15rpx;
}

.empty-hint {
  font-size: 26rpx;
  color: #999;
}

.rules {
  background: white;
  margin: 30rpx 40rpx;
  padding: 30rpx;
  border-radius: 20rpx;
  box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.05);
}

.rules-title {
  display: block;
  font-size: 32rpx;
  font-weight: bold;
  margin-bottom: 20rpx;
  color: #333;
}

.rules-content {
  display: flex;
  flex-direction: column;
  gap: 15rpx;
}

.rules-content text {
  font-size: 26rpx;
  color: #666;
  line-height: 1.6;
}  
</style>