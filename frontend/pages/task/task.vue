<template>
  <view class="task-page">
    <!-- 搜索栏 -->
    <view class="search-bar">
      <input 
        type="text" 
        v-model="searchKeyword" 
        placeholder="搜索任务名称/描述"
        class="search-input"
      />
      <button class="search-btn" @tap="handleSearch">搜索</button>
    </view>

    <!-- 顶部标签：区分任务类型（普通用户/管理员） -->
    <view v-if="isAdmin" class="tab-container">
      <view 
        class="tab-item" 
        :class="{ active: currentTab === 'active' }"
        @tap="currentTab = 'active'"
      >
        可完成任务
      </view>
      <view 
        class="tab-item" 
        :class="{ active: currentTab === 'pending' }"
        @tap="currentTab = 'pending'"
      >
        待审核任务
      </view>
    </view>

    <!-- 加载状态 -->
    <view v-if="loading" class="loading">
      <text>加载任务中...</text>
    </view>

    <!-- 内容区域 -->
    <view v-else>
      <!-- 接口错误提示 -->
      <view v-if="errorMsg" class="error">
        <text>{{ errorMsg }}</text>
      </view>

      <!-- 空数据提示 -->
      <view v-else-if="filteredTasks.length === 0" class="empty">
        <text>{{ currentTab === 'pending' ? '暂无待审核任务~' : '暂无可用任务~' }}</text>
      </view>

      <!-- 任务列表 -->
      <view v-else class="task-list">
        <view v-for="task in filteredTasks" :key="task.id + '-' + (task.userTaskId || '')" class="task-item">
          <view class="task-header">
            <text class="task-title">{{ task.title || '未命名任务' }}</text>
            <text class="task-time">创建时间：{{ formatDate(task.createdAt) }}</text>
          </view>

          <view class="task-tags">
            <text class="tag type-tag" :class="`type-${task.taskType?.toLowerCase()}`">
              {{ getTaskTypeText(task.taskType) }}
            </text>
            <text class="tag difficulty-tag" :class="`diff-${task.difficulty?.toLowerCase()}`">
              {{ getDifficultyText(task.difficulty) }}
            </text>
            <text class="tag time-tag">
              {{ task.estimatedTime || 10 }}分钟
            </text>
            <!-- 任务状态标签 -->
            <text 
              class="tag status-tag" 
              :class="getTaskStatusClass(task.userTaskStatus)"
            >
              {{ getTaskStatusText(task.userTaskStatus) }}
            </text>
            <!-- 新增：普通用户提交的待审核任务显示提交人 -->
            <text v-if="isAdmin && currentTab === 'pending' && task.userName" class="tag user-tag">
              提交人：{{ task.userName }}
            </text>
          </view>

          <view class="task-content">
            <text class="task-desc">{{ task.description || '无任务描述' }}</text>
            <text class="task-points">+{{ formatNumber(task.carbonPoints) }} 积分</text>
          </view>

          <!-- 新增：待审核任务显示凭证图片 -->
          <view v-if="task.proofImage" class="proof-image">
            <image :src="task.proofImage" mode="widthFix" @tap="previewImage(task.proofImage)"></image>
          </view>

          <!-- 操作按钮：区分用户/管理员+任务状态 -->
          <view class="action-buttons">
            <!-- 普通用户：仅对未完成任务显示“完成任务” -->
            <button 
              v-if="!isAdmin && task.userTaskStatus === 'NONE'"
              class="complete-btn"
              @tap="handleCompleteTaskWithProof(task.id)"
            >
              完成任务
            </button>
            
            <!-- 普通用户：已完成/待审核/已拒绝任务显示状态 -->
            <button 
              v-if="!isAdmin && task.userTaskStatus !== 'NONE'"
              class="status-btn"
              :class="getTaskStatusClass(task.userTaskStatus)"
              disabled
            >
              {{ getTaskStatusText(task.userTaskStatus) }}
            </button>

            <!-- 管理员：待审核任务显示“通过/拒绝” -->
            <view v-if="isAdmin && task.userTaskStatus === 'PENDING'">
              <button 
                class="review-btn pass"
                @tap="reviewTask(task.userTaskId, true)"
              >
                通过
              </button>
              <button 
                class="review-btn reject"
                @tap="reviewTask(task.userTaskId, false)"
              >
                拒绝
              </button>
            </view>
          </view>
        </view>
      </view>

      <!-- 分页组件 -->
      <view v-if="total > pageSize" class="pagination">
        <button 
          class="page-btn" 
          @tap="changePage(currentPage - 1)"
          :disabled="currentPage === 1"
        >
          上一页
        </button>
        <text class="page-info">
          {{ currentPage }}/{{ Math.ceil(total / pageSize) }}
        </text>
        <button 
          class="page-btn" 
          @tap="changePage(currentPage + 1)"
          :disabled="currentPage >= Math.ceil(total / pageSize)"
        >
          下一页
        </button>
      </view>
    </view>

    <!-- 底部操作栏：管理员专属（管理任务 + 添加任务） -->
    <view v-if="isAdmin" class="admin-actions">
      <button class="manage-btn" @tap="goToManageTask">
        管理任务
      </button>
      <button class="add-btn" @tap="goToAddTask">
        添加新任务
      </button>
    </view>
  </view>
</template>

<script>
export default {
  data() {
    return {
      // 任务列表（包含用户关联状态 + 审核表信息）
      tasks: [],
      // 加载状态
      loading: false,
      // 错误提示
      errorMsg: '',
      // 后端基础地址
      baseUrl: "http://localhost:8080",
      // 是否为管理员（默认false，兜底）
      isAdmin: false,
      // 管理员标签页：active-可完成任务 / pending-待审核任务
      currentTab: "active",
      // 新增：标记是否已加载过任务，避免重复请求
      isTaskLoaded: false,
      // 分页参数
      currentPage: 1,
      pageSize: 10,
      total: 0,
      // 搜索参数
      searchKeyword: ''
    };
  },
  computed: {
    // 核心修复：普通用户+管理员过滤逻辑
    filteredTasks() {
      const userId = uni.getStorageSync("userId") || '';
      let filtered = [...this.tasks];
      
      // 1. 搜索过滤
      if (this.searchKeyword) {
        filtered = filtered.filter(task => {
          const titleMatch = task.title && task.title.includes(this.searchKeyword);
          const descMatch = task.description && task.description.includes(this.searchKeyword);
          return titleMatch || descMatch;
        });
      }

      // 2. 角色+标签页过滤
      if (!this.isAdmin) {
        // 普通用户：显示【所有活跃任务】 + 【自己关联的任务】
        filtered = filtered.filter(task => {
          const isTaskActive = task.status === 'ACTIVE' || !task.status;
          const isOwnTask = !task.userTaskId || (task.userId === userId);
          return isTaskActive && isOwnTask;
        });
      } else {
        // 管理员：标签页过滤
        if (this.currentTab === "active") {
          // 可完成任务：无关联user_task + 任务活跃
          filtered = filtered.filter(task => {
            const isTaskActive = task.status === 'ACTIVE' || !task.status;
            return !task.userTaskId && isTaskActive;
          });
        } else {
          // 待审核任务：userTaskStatus = PENDING
          filtered = filtered.filter(task => task.userTaskStatus === "PENDING");
        }
      }

      // 3. 分页处理
      const start = (this.currentPage - 1) * this.pageSize;
      const end = start + this.pageSize;
      this.total = filtered.length;
      return filtered.slice(start, end);
    }
  },
  // 核心修复：重写onShow，移除$forceUpdate，添加全量异常捕获+延迟执行
  async onShow() {
    try {
      // 1. 先兜底所有状态，避免null引用
      this.loading = false;
      this.errorMsg = '';
      this.isAdmin = false;
      this.currentPage = 1; // 重置分页

      // 2. 检查Token是否存在，无则跳登录
      const token = uni.getStorageSync("token");
      if (!token) {
        this.goToLogin();
        return;
      }

      // 3. 延迟执行，避开页面渲染关键期（解决dirty报错的核心）
      await new Promise(resolve => setTimeout(resolve, 50));

      // 4. 检查用户角色（移除$forceUpdate）
      await this.checkUserRole();

      // 5. 加载任务数据（优化：避免重复请求）
      if (!this.isTaskLoaded) {
        await this.loadRealTasksWithUserStatus();
        this.isTaskLoaded = true;
      }
    } catch (error) {
      // 全局捕获所有异常，保证页面不崩溃
      console.error('Task页面onShow执行失败:', error);
      this.loading = false;
      this.errorMsg = '页面加载失败，请重试';
    }
  },
  methods: {
    /**
     * 分页切换
     */
    changePage(page) {
      if (page < 1 || page > Math.ceil(this.total / this.pageSize)) return;
      this.currentPage = page;
      // 滚动到顶部
      uni.pageScrollTo({
        scrollTop: 0,
        duration: 300
      });
    },

    /**
     * 搜索任务
     */
    async handleSearch() {
      this.currentPage = 1; // 搜索重置分页
      // 如果有输入关键词，调用后端搜索接口；否则重新加载所有任务
      if (this.searchKeyword) {
        try {
          this.loading = true;
          const res = await uni.request({
            url: `${this.baseUrl}/api/task/search`,
            method: "GET",
            header: {
              "Authorization": `Bearer ${uni.getStorageSync("token") || ''}`,
              "Content-Type": "application/json"
            },
            data: { keyword: this.searchKeyword }
          });

          if (res.statusCode === 200 && res.data.code === 200) {
            this.tasks = res.data.data || [];
            this.errorMsg = '';
          } else {
            this.errorMsg = res.data.message || '搜索失败';
          }
        } catch (error) {
          console.error('搜索任务异常:', error);
          this.errorMsg = '搜索失败，请重试';
        } finally {
          this.loading = false;
        }
      } else {
        // 清空关键词，重新加载所有任务
        await this.loadRealTasksWithUserStatus();
      }
    },

    /**
     * 新增：预览审核凭证图片
     */
    previewImage(url) {
      uni.previewImage({
        urls: [url],
        current: url
      });
    },

    /**
     * 新增：从Token解析用户信息（包含role）
     */
    parseTokenInfo() {
      const token = uni.getStorageSync("token");
      if (!token) return null;
      
      try {
        // 解析JWT Token的payload部分（Base64解码）
        const payloadBase64 = token.split('.')[1];
        const payloadJson = decodeURIComponent(
          atob(payloadBase64)
            .split('')
            .map(c => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
            .join('')
        );
        return JSON.parse(payloadJson);
      } catch (e) {
        console.error("解析Token失败:", e);
        return null;
      }
    },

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
      // 清空所有用户缓存
      uni.removeStorageSync("userInfo");
      uni.removeStorageSync("userId");
      uni.removeStorageSync("token");
      uni.redirectTo({ url: "/pages/login/login" });
    },

    /**
     * 检查用户角色（核心修复：移除$forceUpdate，用响应式更新）
     */
    async checkUserRole() {
      try {
        // 1. 获取本地缓存的userInfo，兜底
        let userInfo = uni.getStorageSync("userInfo") || {};
        console.log("【角色检查】原始userInfo:", userInfo);
        
        // 2. 如果userInfo中没有role，从Token解析并补充
        if (!userInfo.role) {
          const tokenInfo = this.parseTokenInfo();
          if (tokenInfo && tokenInfo.role) {
            userInfo.role = tokenInfo.role;
            // 更新本地缓存的userInfo
            uni.setStorageSync("userInfo", userInfo);
            console.log("【角色检查】从Token补充role:", tokenInfo.role);
          }
        }
        
        // 3. 统一转大写 + 响应式更新（无需forceUpdate）
        const role = userInfo?.role?.toUpperCase() || '';
        this.isAdmin = role === 'ADMIN';
        
        // 4. 日志输出
        console.log("【角色检查】role:", userInfo?.role);
        console.log("【角色检查】最终isAdmin:", this.isAdmin);
      } catch (error) {
        console.error('检查用户角色失败:', error);
        this.isAdmin = false;
      }
    },

    /**
     * 加载任务（关联user_task表的审核状态 + 防抖优化）
     */
    async loadRealTasksWithUserStatus() {
      // 防抖：避免重复请求
      if (this.loading) return;
      
      try {
        this.loading = true;
        this.errorMsg = '';

        const userId = uni.getStorageSync("userId") || '';
        const res = await uni.request({
          url: `${this.baseUrl}/api/task/all-with-user-status`,
          method: "GET",
          header: {
            "Authorization": `Bearer ${uni.getStorageSync("token") || ''}`,
            "Content-Type": "application/json"
          },
          data: { userId }
        });

        if (res.statusCode === 200) {
          const response = res.data;
          if (response.code === 200) {
            // 后端返回的任务需包含：
            // userTaskId（审核表ID）、userTaskStatus（NONE/PENDING/COMPLETED/REJECTED）
            // userName（提交人）、proofImage（凭证图片）
            this.tasks = response.data || [];
            this.total = response.total || this.tasks.length;
            console.log("任务加载成功（含审核状态）:", this.tasks);
          } else if (response.code === 401) {
            uni.showToast({ title: "登录已过期，请重新登录", icon: "none" });
            // 清空所有用户缓存
            uni.removeStorageSync("token");
            uni.removeStorageSync("userInfo");
            uni.removeStorageSync("userId");
            this.goToLogin();
          } else {
            this.errorMsg = response.message || '获取任务失败';
          }
        } else if (res.statusCode === 401) {
          uni.showToast({ title: "未授权，请重新登录", icon: "none" });
          // 清空所有用户缓存
          uni.removeStorageSync("token");
          uni.removeStorageSync("userInfo");
          uni.removeStorageSync("userId");
          this.goToLogin();
        } else {
          this.errorMsg = `请求失败：${res.statusCode}`;
        }
      } catch (error) {
        console.error('加载任务异常:', error);
        this.errorMsg = error.message || '网络异常，请检查后端服务';
      } finally {
        this.loading = false;
      }
    },

    /**
     * 上传文件到后端
     */
    async uploadFileToServer(tempFilePath) {
      try {
        const uploadRes = await uni.uploadFile({
          url: `${this.baseUrl}/api/file/upload`,
          filePath: tempFilePath,
          name: 'file',
          header: {
            "Authorization": `Bearer ${uni.getStorageSync("token") || ''}`
          }
        });

        const uploadResponse = JSON.parse(uploadRes.data);
        if (uploadRes.statusCode === 200 && uploadResponse.code === 200) {
          return uploadResponse.data.filePath;
        } else {
          throw new Error(uploadResponse.message || '文件上传失败');
        }
      } catch (error) {
        console.error('文件上传异常:', error);
        throw new Error(`文件上传失败：${error.message}`);
      }
    },

    /**
     * 核心修改：完成任务（提交后写入user_task表，状态为PENDING）
     */
    async handleCompleteTaskWithProof(taskId) {
      if (!taskId) {
        uni.showToast({ title: '任务ID不能为空', icon: 'none' });
        return;
      }

      // 检查是否已提交（含待审核）
      const task = this.tasks.find(t => t.id === taskId);
      if (task?.userTaskStatus !== 'NONE') {
        const tipText = task.userTaskStatus === 'PENDING' 
          ? '任务已提交，等待审核' 
          : '该任务已完成/已拒绝';
        uni.showToast({ 
          title: tipText, 
          icon: 'none', 
          duration: 3000 
        });
        return;
      }

      // 弹出操作选项
      uni.showActionSheet({
        itemList: ['直接完成', '上传凭证完成'],
        success: async (actionRes) => {
          let proofImage = "";
          if (actionRes.tapIndex === 1) {
            // 选择图片
            const chooseRes = await new Promise((resolve, reject) => {
              uni.chooseImage({
                count: 1,
                sizeType: ['compressed'],
                sourceType: ['album', 'camera'],
                success: resolve,
                fail: reject
              });
            });
            // 上传图片
            proofImage = await this.uploadFileToServer(chooseRes.tempFilePaths[0]);
          }

          // 提交任务（写入user_task表，status=PENDING）
          try {
            uni.showLoading({ title: '提交中...' });
            const res = await uni.request({
              url: `${this.baseUrl}/api/task/complete/${taskId}`,
              method: "POST",
              header: {
                "Authorization": `Bearer ${uni.getStorageSync("token") || ''}`,
                "Content-Type": "application/x-www-form-urlencoded"
              },
              data: { 
                proofImage,
                userId: uni.getStorageSync("userId") // 提交人ID，写入user_task表
              }
            });
            uni.hideLoading();

            if (res.statusCode === 200 && res.data.code === 200) {
              uni.showToast({ title: '任务提交成功，等待审核', icon: 'success' });
              this.loadRealTasksWithUserStatus(); // 刷新后显示“待审核”状态
            } else {
              uni.showToast({ title: res.data.message || '提交失败', icon: 'none' });
            }
          } catch (error) {
            uni.hideLoading();
            uni.showToast({ title: `操作失败：${error.message}`, icon: 'none' });
          }
        },
        fail: (err) => {
          console.log('取消操作:', err);
        }
      });
    },

    /**
     * 核心修复：管理员审核任务（修改接口路径为后端实际路径）
     */
    async reviewTask(userTaskId, approved) {
      if (!userTaskId) {
        uni.showToast({ title: '审核任务ID不能为空', icon: 'none' });
        return;
      }

      try {
        uni.showLoading({ title: '审核中...' });
        // 修复：接口路径从 /api/user-task/review 改为 /api/task/review
        const res = await uni.request({
          url: `${this.baseUrl}/api/task/review/${userTaskId}`, 
          method: "POST",
          header: {
            "Authorization": `Bearer ${uni.getStorageSync("token") || ''}`,
            "Content-Type": "application/json"
          },
          data: { 
            approved: approved,
            remark: approved ? '审核通过' : '审核拒绝'
          }
        });
        uni.hideLoading();

        if (res.statusCode === 200 && res.data.code === 200) {
          uni.showToast({ title: approved ? '审核通过' : '审核拒绝', icon: 'success' });
          this.loadRealTasksWithUserStatus(); // 刷新后待审核列表移除该任务
        } else {
          uni.showToast({ title: res.data.message || '审核失败', icon: 'none' });
        }
      } catch (error) {
        uni.hideLoading();
        console.error('审核任务异常:', error);
        uni.showToast({ title: `审核失败：${error.message}`, icon: 'none' });
      }
    },

    /**
     * 日期格式化
     */
    formatDate(dateStr) {
      if (!dateStr) return '无';
      try {
        return dateStr.split('T')[0] || dateStr;
      } catch (e) {
        return '格式错误';
      }
    },

    /**
     * 任务类型文本
     */
    getTaskTypeText(type) {
      const typeMap = {
        'DAILY': '日常任务',
        'WEEKLY': '周任务',
        'MONTHLY': '月任务',
        'TRANSPORT': '交通出行',
        'ENERGY': '节能减碳',
        'RECYCLE': '垃圾分类',
        'FOOD': '绿色饮食',
        'OTHER': '其他'
      };
      return typeMap[type] || '未知类型';
    },

    /**
     * 难度文本
     */
    getDifficultyText(difficulty) {
      const diffMap = {
        'EASY': '简单',
        'MEDIUM': '中等',
        'HARD': '困难'
      };
      return diffMap[difficulty] || '未知难度';
    },

    /**
     * 任务状态文本（适配user_task表）
     */
    getTaskStatusText(status) {
      const statusMap = {
        'NONE': '未完成',
        'PENDING': '待审核',
        'COMPLETED': '已完成',
        'REJECTED': '已拒绝'
      };
      return statusMap[status] || '未知状态';
    },

    /**
     * 任务状态样式（适配user_task表）
     */
    getTaskStatusClass(status) {
      const classMap = {
        'NONE': 'status-none',
        'PENDING': 'status-pending',
        'COMPLETED': 'status-completed',
        'REJECTED': 'status-rejected'
      };
      return classMap[status] || '';
    },

    /**
     * 跳转添加任务页面（添加模式）
     */
    goToAddTask() {
      uni.navigateTo({
        url: "/pages/task/add?type=add",
        fail: (err) => {
          console.error("跳转添加任务失败：", err);
          uni.showToast({ title: "无法打开添加任务页面", icon: "none" });
        }
      });
    },

    /**
     * 跳转管理任务页面（管理/审核模式）
     */
    goToManageTask() {
      uni.navigateTo({
        url: "/pages/task/add?type=manage",
        fail: (err) => {
          console.error("跳转管理任务失败：", err);
          uni.showToast({ title: "无法打开管理任务页面", icon: "none" });
        }
      });
    }
  }
};
</script>

<style scoped>
/* 页面基础样式 */
.task-page {
  padding: 30rpx;
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 200rpx; /* 预留底部按钮空间 */
}

/* 搜索栏 */
.search-bar {
  display: flex;
  gap: 10rpx;
  margin-bottom: 20rpx;
}
.search-input {
  flex: 1;
  padding: 15rpx 20rpx;
  background: white;
  border-radius: 8rpx;
  font-size: 28rpx;
  border: 1px solid #eee;
}
.search-btn {
  background: #667eea;
  color: white;
  border: none;
  border-radius: 8rpx;
  padding: 0 20rpx;
  font-size: 28rpx;
}

/* 管理员顶部标签 */
.tab-container {
  display: flex;
  margin-bottom: 30rpx;
  background: white;
  border-radius: 16rpx;
  overflow: hidden;
  box-shadow: 0 2rpx 10rpx rgba(0,0,0,0.05);
}
.tab-item {
  flex: 1;
  text-align: center;
  padding: 20rpx 0;
  font-size: 28rpx;
  color: #666;
}
.tab-item.active {
  background: #667eea;
  color: white;
  font-weight: bold;
}

/* 加载/错误/空数据提示 */
.loading, .error, .empty {
  text-align: center;
  padding: 80rpx 0;
  font-size: 30rpx;
}
.loading { color: #666; }
.error { color: #e53e3e; }
.empty { color: #999; }

/* 任务列表 */
.task-list {
  margin-top: 20rpx;
}
.task-item {
  background: white;
  border-radius: 16rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 10rpx rgba(0,0,0,0.05);
}

/* 任务头部 */
.task-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15rpx;
}
.task-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333;
}
.task-time {
  font-size: 24rpx;
  color: #999;
}

/* 任务标签 */
.task-tags {
  display: flex;
  gap: 10rpx;
  margin-bottom: 20rpx;
  flex-wrap: wrap;
}
.tag {
  padding: 5rpx 15rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  color: #fff;
}
.type-daily { background: #4299e1; }
.type-weekly { background: #38b2ac; }
.type-monthly { background: #9f7aea; }
.type-transport { background: #48bb78; }
.type-energy { background: #ed8936; }
.type-recycle { background: #4299e1; }
.type-food { background: #38b2ac; }
.type-other { background: #718096; }
.diff-easy { background: #48bb78; }
.diff-medium { background: #ed8936; }
.diff-hard { background: #e53e3e; }
.time-tag { background: #9f7aea; }
/* 新增：提交人标签 */
.user-tag { background: #718096; font-size: 20rpx; }

/* 任务状态标签样式 */
.status-tag.status-none { background: #999; }
.status-tag.status-pending { background: #ff9900; }
.status-tag.status-completed { background: #07c160; }
.status-tag.status-rejected { background: #ff4444; }

/* 任务内容 */
.task-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
  flex-wrap: wrap;
}
.task-desc {
  font-size: 28rpx;
  color: #666;
  flex: 1;
  line-height: 1.5;
  margin-right: 20rpx;
}
.task-points {
  font-size: 28rpx;
  color: #07c160;
  font-weight: bold;
  white-space: nowrap;
}

/* 新增：审核凭证图片 */
.proof-image {
  margin-bottom: 20rpx;
}
.proof-image image {
  width: 100%;
  border-radius: 8rpx;
  max-height: 400rpx;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 15rpx;
}
.complete-btn {
  flex: 1;
  background: #667eea;
  color: #fff;
  border: none;
  border-radius: 8rpx;
  padding: 20rpx 0;
  font-size: 28rpx;
}
.status-btn {
  flex: 1;
  border: none;
  border-radius: 8rpx;
  padding: 20rpx 0;
  font-size: 28rpx;
  color: white;
}
.status-btn.status-pending { background: #ff9900; }
.status-btn.status-completed { background: #07c160; }
.status-btn.status-rejected { background: #ff4444; }

/* 管理员审核按钮 */
.review-btn {
  flex: 1;
  border: none;
  border-radius: 8rpx;
  padding: 20rpx 0;
  font-size: 28rpx;
}
.review-btn.pass { background: #07c160; color: white; }
.review-btn.reject { background: #ff4444; color: white; }

/* 分页组件 */
.pagination {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 20rpx;
  margin-top: 30rpx;
}
.page-btn {
  padding: 10rpx 20rpx;
  background: #667eea;
  color: white;
  border: none;
  border-radius: 8rpx;
  font-size: 28rpx;
}
.page-btn:disabled {
  background: #ccc;
  color: #666;
}
.page-info {
  font-size: 28rpx;
  color: #666;
}

/* 管理员底部操作栏 - 优化版：缩小尺寸 + 上移避开底部导航 */
.admin-actions {
  position: fixed;
  bottom: 120rpx; /* 上移避开底部导航 */
  left: 30rpx;
  right: 30rpx;
  display: flex;
  gap: 15rpx; /* 缩小按钮间距 */
  z-index: 999;
  padding: 0 10rpx;
}
.manage-btn {
  flex: 1;
  background: linear-gradient(135deg, #38b2ac 0%, #4299e1 100%);
  color: #fff;
  border: none;
  border-radius: 12rpx; /* 更圆润的圆角 */
  padding: 15rpx 0; /* 缩小按钮高度 */
  font-size: 26rpx; /* 缩小字体 */
  box-shadow: 0 2rpx 8rpx rgba(0,0,0,0.15); /* 精致阴影 */
}
.add-btn {
  flex: 1;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: #fff;
  border: none;
  border-radius: 12rpx; /* 更圆润的圆角 */
  padding: 15rpx 0; /* 缩小按钮高度 */
  font-size: 26rpx; /* 缩小字体 */
  box-shadow: 0 2rpx 8rpx rgba(0,0,0,0.15); /* 精致阴影 */
}

/* 适配小屏幕 */
@media (max-height: 667px) {
  .admin-actions {
    bottom: 170rpx; /* 超小屏再上移 */
  }
}
</style>