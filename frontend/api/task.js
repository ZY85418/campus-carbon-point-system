// api/task.js
import { request } from '../utils/request.js';

export const taskApi = {
  // 1. 获取所有活跃任务
  getTasks: async () => {
    return await request({
      url: '/api/task/all',
      method: 'GET',
      showLoading: true
    });
  },

  // 2. 获取任务详情
  getTaskById: async (taskId) => {
    if (!taskId) {
      uni.showToast({ title: '任务ID不能为空', icon: 'none' });
      return Promise.reject(new Error('任务ID不能为空'));
    }
    return await request({
      url: `/api/task/${taskId}`,
      method: 'GET',
      showLoading: true
    });
  },

  // 3. 创建任务（管理员专属，需携带Token）
  createTask: async (taskData) => {
    // 前端基础校验（和后端一致）
    if (!taskData || !taskData.title) {
      uni.showToast({ title: '任务名称不能为空', icon: 'none' });
      return Promise.reject(new Error('任务名称不能为空'));
    }
    return await request({
      url: '/api/task/create',
      method: 'POST',
      data: taskData,
      showLoading: true,
      // 后端需要Token验证管理员权限，request.js需自动携带Authorization请求头
    });
  },

  // 4. 完成任务（支持上传凭证图片）
  completeTask: async (taskId, proofImage = '') => {
    if (!taskId) {
      uni.showToast({ title: '任务ID不能为空', icon: 'none' });
      return Promise.reject(new Error('任务ID不能为空'));
    }
    return await request({
      url: `/api/task/complete/${taskId}`,
      method: 'POST',
      // 后端接收query参数proofImage
      params: { proofImage },
      showLoading: true
    });
  },

  // 5. 获取用户任务状态
  getUserTaskStatus: async () => {
    return await request({
      url: '/api/task/my-status',
      method: 'GET',
      showLoading: true
    });
  },

  // 6. 获取推荐任务
  getRecommendedTasks: async () => {
    return await request({
      url: '/api/task/recommended',
      method: 'GET',
      showLoading: true
    });
  },

  // 7. 搜索任务
  searchTasks: async (keyword) => {
    if (!keyword) {
      uni.showToast({ title: '请输入搜索关键词', icon: 'none' });
      return Promise.reject(new Error('搜索关键词不能为空'));
    }
    return await request({
      url: '/api/task/search',
      method: 'GET',
      params: { keyword },
      showLoading: true
    });
  },

  // 8. 批量完成任务
  completeTasksBatch: async (taskIds, proofImage = '') => {
    if (!taskIds || taskIds.length === 0) {
      uni.showToast({ title: '请选择要完成的任务', icon: 'none' });
      return Promise.reject(new Error('任务列表不能为空'));
    }
    return await request({
      url: '/api/task/complete-batch',
      method: 'POST',
      data: {
        taskIds,
        proofImage
      },
      showLoading: true
    });
  },

  // 9. 获取待审核任务（管理员专属）
  getPendingTasks: async () => {
    return await request({
      url: '/api/task/pending',
      method: 'GET',
      showLoading: true
    });
  },

  // 10. 审核任务（管理员专属）
  reviewTask: async (userTaskId, approved, remark = '') => {
    if (!userTaskId) {
      uni.showToast({ title: '待审核任务ID不能为空', icon: 'none' });
      return Promise.reject(new Error('待审核任务ID不能为空'));
    }
    if (approved === undefined || typeof approved !== 'boolean') {
      uni.showToast({ title: '请指定审核结果（通过/拒绝）', icon: 'none' });
      return Promise.reject(new Error('审核结果格式错误'));
    }
    return await request({
      url: `/api/task/review/${userTaskId}`,
      method: 'POST',
      data: {
        approved,
        remark: remark || (approved ? '审核通过' : '审核拒绝')
      },
      showLoading: true
    });
  },

  // 11. 完成任务（支持文件上传）
  completeTaskWithFile: async (taskId, file) => {
    if (!taskId) {
      uni.showToast({ title: '任务ID不能为空', icon: 'none' });
      return Promise.reject(new Error('任务ID不能为空'));
    }
    if (!file) {
      uni.showToast({ title: '请选择要上传的凭证文件', icon: 'none' });
      return Promise.reject(new Error('凭证文件不能为空'));
    }
    // 创建FormData（适配文件上传）
    const formData = new FormData();
    formData.append('file', file);
    
    return await request({
      url: `/api/task/complete-with-file/${taskId}`,
      method: 'POST',
      data: formData,
      // 文件上传需设置请求头
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      showLoading: true
    });
  },

  // 12. 批量完成任务（支持文件上传）
  completeTasksBatchWithFile: async (taskIds, files) => {
    if (!taskIds || taskIds.length === 0) {
      uni.showToast({ title: '请选择要完成的任务', icon: 'none' });
      return Promise.reject(new Error('任务列表不能为空'));
    }
    if (!files || files.length === 0) {
      uni.showToast({ title: '请选择要上传的凭证文件', icon: 'none' });
      return Promise.reject(new Error('凭证文件不能为空'));
    }
    // 创建FormData
    const formData = new FormData();
    // 批量任务ID（后端接收List<Long>）
    taskIds.forEach(id => formData.append('taskIds', id));
    // 文件（取第一个文件即可，和后端逻辑一致）
    formData.append('files', files[0]);
    
    return await request({
      url: '/api/task/complete-batch-with-file',
      method: 'POST',
      data: formData,
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      showLoading: true
    });
  }
};