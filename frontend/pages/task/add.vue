<template>
  <view class="task-add-page">
    <!-- 顶部标题 -->
    <view class="page-header">
      <text class="page-title">添加新任务</text>
    </view>

    <!-- 添加任务表单 -->
    <view class="form-container">
      <!-- 任务标题 -->
      <view class="form-item">
        <text class="label">任务标题 *</text>
        <input 
          v-model="taskForm.title" 
          type="text" 
          placeholder="请输入任务标题（如：垃圾分类实践）"
          class="input"
          @input="checkFormValid"
        />
        <text v-if="error.title" class="error-tip">{{ error.title }}</text>
      </view>

      <!-- 任务类型 -->
      <view class="form-item">
        <text class="label">任务类型 *</text>
        <picker 
          v-model="taskForm.taskTypeIndex" 
          mode="selector" 
          :range="taskTypeOptions"
          @change="onTaskTypeChange"
        >
          <view class="picker">
            {{ taskTypeOptions[taskForm.taskTypeIndex] }}
          </view>
        </picker>
      </view>

      <!-- 难度等级 -->
      <view class="form-item">
        <text class="label">难度等级 *</text>
        <picker 
          v-model="taskForm.difficultyIndex" 
          mode="selector" 
          :range="difficultyOptions"
          @change="onDifficultyChange"
        >
          <view class="picker">
            {{ difficultyOptions[taskForm.difficultyIndex] }}
          </view>
        </picker>
      </view>

      <!-- 碳积分 -->
      <view class="form-item">
        <text class="label">碳积分 *</text>
        <input 
          v-model="taskForm.carbonPoints" 
          type="number" 
          placeholder="请输入碳积分（正数）"
          class="input"
          @input="checkFormValid"
        />
        <text v-if="error.carbonPoints" class="error-tip">{{ error.carbonPoints }}</text>
      </view>

      <!-- 预计耗时 -->
      <view class="form-item">
        <text class="label">预计耗时（分钟）</text>
        <input 
          v-model="taskForm.estimatedTime" 
          type="number" 
          placeholder="请输入预计耗时（默认10分钟）"
          class="input"
        />
      </view>

      <!-- 任务描述 -->
      <view class="form-item">
        <text class="label">任务描述</text>
        <textarea 
          v-model="taskForm.description" 
          placeholder="请输入任务详细描述（如：在校园垃圾站完成一次正确垃圾分类，拍照记录）"
          class="textarea"
        ></textarea>
      </view>

      <!-- 发布任务按钮 -->
      <button 
        class="submit-btn" 
        @tap="submitTask"
        :disabled="!isFormValid"
      >
        发布任务
      </button>
    </view>
  </view>
</template>

<script>
// 引入Vue3响应式API
import { ref, reactive, computed } from 'vue';

export default {
  setup() {
    // 1. 响应式表单数据
    const taskForm = reactive({
      title: '',
      taskTypeIndex: 0,
      difficultyIndex: 0,
      carbonPoints: '',
      estimatedTime: '',
      description: ''
    });

    // 2. 下拉选项
    const taskTypeOptions = ref(['日常任务', '周任务', '月任务', '绿色出行', '节约能源', '资源回收', '光盘行动', '其他任务']);
    const difficultyOptions = ref(['简单', '中等', '困难']);

    // 3. 错误提示
    const error = reactive({
      title: '',
      carbonPoints: ''
    });

    // 4. 表单是否有效（计算属性）
    const isFormValid = computed(() => {
      // 标题校验
      if (!taskForm.title.trim()) {
        error.title = '任务标题不能为空';
        return false;
      } else {
        error.title = '';
      }

      // 碳积分校验
      const points = Number(taskForm.carbonPoints);
      if (isNaN(points) || points <= 0) {
        error.carbonPoints = '碳积分必须是大于0的数字';
        return false;
      } else {
        error.carbonPoints = '';
      }

      return true;
    });

    // 5. 基础URL（根据你的后端地址修改）
    const baseUrl = ref("http://localhost:8080");

    return {
      taskForm,
      taskTypeOptions,
      difficultyOptions,
      error,
      isFormValid,
      baseUrl
    };
  },
  methods: {
    // 任务类型选择
    onTaskTypeChange(e) {
      this.taskForm.taskTypeIndex = e.detail.value;
    },

    // 难度等级选择
    onDifficultyChange(e) {
      this.taskForm.difficultyIndex = e.detail.value;
    },

    // 实时检查表单有效性
    checkFormValid() {
      this.isFormValid; // 触发计算属性更新
    },

    // 提交发布任务（核心修复：uniapp request 正确用法）
    submitTask() {
      try {
        // 1. 表单兜底校验
        if (!this.isFormValid) {
          return;
        }

        // 2. 组装提交数据
        const taskData = {
          title: this.taskForm.title.trim(),
          taskType: this.getTaskTypeValue(this.taskForm.taskTypeIndex),
          difficulty: this.getDifficultyValue(this.taskForm.difficultyIndex),
          carbonPoints: Number(this.taskForm.carbonPoints),
          estimatedTime: this.taskForm.estimatedTime ? Number(this.taskForm.estimatedTime) : 10,
          description: this.taskForm.description.trim() || '无'
        };

        // 3. 获取登录令牌
        const token = uni.getStorageSync("token") || '';
        if (!token) {
          uni.showToast({ title: '请先登录管理员账号', icon: 'none' });
          uni.navigateTo({ url: '/pages/login/login' });
          return;
        }

        // 4. 提交到后端（uniapp request 正确写法）
        uni.showLoading({ title: '发布中...' });
        
        uni.request({
          url: `${this.baseUrl}/api/task/create`,
          method: "POST",
          header: {
            "Authorization": `Bearer ${token}`,
            "Content-Type": "application/json"
          },
          data: taskData,
          // 成功回调
          success: (res) => {
            uni.hideLoading();
            if (res.data && res.data.code === 200) {
              uni.showToast({ title: '任务发布成功！', icon: 'success' });
              this.resetForm(); // 清空表单
              // 可选：返回任务列表页
              // uni.navigateBack();
            } else {
              uni.showToast({ title: res.data?.message || '发布失败', icon: 'none' });
            }
          },
          // 失败回调
          fail: (err) => {
            uni.hideLoading();
            console.error('接口请求失败:', err);
            uni.showToast({ title: '网络异常，请重试', icon: 'none' });
          }
        });

      } catch (error) {
        uni.hideLoading();
        console.error('发布任务异常:', error);
        uni.showToast({ title: '发布失败，请重试', icon: 'none' });
      }
    },

    // 重置表单
    resetForm() {
      this.taskForm.title = '';
      this.taskForm.taskTypeIndex = 0;
      this.taskForm.difficultyIndex = 0;
      this.taskForm.carbonPoints = '';
      this.taskForm.estimatedTime = '';
      this.taskForm.description = '';
    },

    // 转换任务类型为后端枚举值
    getTaskTypeValue(index) {
      const typeMap = ['DAILY', 'WEEKLY', 'MONTHLY', 'TRANSPORT', 'ENERGY', 'RECYCLE', 'FOOD', 'OTHER'];
      return typeMap[index] || 'DAILY';
    },

    // 转换难度等级为后端枚举值
    getDifficultyValue(index) {
      const diffMap = ['EASY', 'MEDIUM', 'HARD'];
      return diffMap[index] || 'EASY';
    }
  }
};
</script>

<style scoped>
/* 基础样式 */
.task-add-page {
  padding: 30rpx;
  min-height: 100vh;
  background-color: #f5f5f5;
}

/* 页面标题 */
.page-header {
  text-align: center;
  padding: 20rpx 0 40rpx;
}
.page-title {
  font-size: 36rpx;
  font-weight: bold;
  color: #333;
}

/* 表单容器 */
.form-container {
  background: white;
  border-radius: 16rpx;
  padding: 30rpx;
  box-shadow: 0 2rpx 10rpx rgba(0,0,0,0.05);
}

/* 表单项 */
.form-item {
  margin-bottom: 30rpx;
}
.label {
  display: block;
  font-size: 28rpx;
  color: #333;
  margin-bottom: 10rpx;
}

/* 输入框样式 */
.input {
  width: 100%;
  height: 80rpx;
  line-height: 80rpx;
  padding: 0 20rpx;
  border: 1px solid #e5e5e5;
  border-radius: 8rpx;
  font-size: 28rpx;
  color: #333;
  background: #fff;
}
.input::placeholder {
  color: #999;
  font-size: 26rpx;
}

/* 选择器样式 */
.picker {
  width: 100%;
  height: 80rpx;
  line-height: 80rpx;
  padding: 0 20rpx;
  border: 1px solid #e5e5e5;
  border-radius: 8rpx;
  font-size: 28rpx;
  color: #333;
  background: #fff;
}

/* 文本域样式 */
.textarea {
  width: 100%;
  min-height: 150rpx;
  padding: 20rpx;
  border: 1px solid #e5e5e5;
  border-radius: 8rpx;
  font-size: 28rpx;
  color: #333;
  background: #fff;
  resize: none;
}
.textarea::placeholder {
  color: #999;
  font-size: 26rpx;
}

/* 错误提示 */
.error-tip {
  font-size: 24rpx;
  color: #ff4444;
  margin-top: 10rpx;
  display: block;
}

/* 提交按钮 */
.submit-btn {
  width: 100%;
  height: 90rpx;
  line-height: 90rpx;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 8rpx;
  font-size: 30rpx;
  margin-top: 20rpx;
}
.submit-btn:disabled {
  background: #ccc;
  color: #999;
}
</style>