// project/carbon-app/utils/request.js （项目根目录/utils）
// 纯 uni-app 原生 request 封装，适配后端Token校验、跨域、文件上传
export const request = (options) => {
  // 显示加载中（根据传入的showLoading参数）
  if (options.showLoading) {
    uni.showLoading({ title: '加载中...', mask: true });
  }

  // 1. 构建请求头（兼容JSON和文件上传）
  const header = {
    // 跨域凭证（和后端@CrossOrigin(allowCredentials = "true")对应）
    'Access-Control-Allow-Credentials': 'true',
    ...options.header // 合并自定义请求头
  };

  // 2. 处理Content-Type：文件上传时不手动设置（让浏览器自动生成boundary）
  if (!header['Content-Type']) {
    // 默认JSON格式
    header['Content-Type'] = 'application/json';
  }

  // 3. 添加Token：后端要求Bearer Token格式（替换原来的token字段）
  const token = uni.getStorageSync('token');
  if (token) {
    header['Authorization'] = `Bearer ${token}`;
  }

  return new Promise((resolve, reject) => {
    uni.request({
      // 拼接完整请求地址（开发环境走代理，生产环境可直接写后端地址）
      url: options.url,
      method: options.method || 'GET',
      data: options.data || {},
      params: options.params || {}, // 新增：支持query参数（适配completeTask的proofImage）
      header: header,
      success: (res) => {
        // 隐藏加载中
        if (options.showLoading) uni.hideLoading();
        
        // 4. 统一响应处理
        // 后端HTTP状态码200是请求成功，再判断业务码code
        if (res.statusCode === 200) {
          const responseData = res.data;
          // 业务码400：后端返回的业务异常（如无权限、参数错误）
          if (responseData.code === 400) {
            uni.showToast({ title: responseData.message || '操作失败', icon: 'none' });
            reject(responseData);
          } 
          // 业务码200：成功
          else {
            resolve(responseData); // 返回完整的后端响应（包含code/message/data）
          }
        } 
        // HTTP状态码非200：网络/服务器异常
        else {
          // 401未授权：Token失效/无权限（后端校验管理员/用户权限失败）
          if (res.statusCode === 401) {
            uni.showToast({ title: '登录已过期，请重新登录', icon: 'none' });
            uni.removeStorageSync('token'); // 清除失效Token
            setTimeout(() => {
              uni.navigateTo({ url: '/pages/login/login' }); // 跳转登录页
            }, 1500);
          } else {
            uni.showToast({ title: `请求失败：${res.statusCode}`, icon: 'none' });
          }
          reject(res);
        }
      },
      fail: (err) => {
        // 网络错误处理（如断网、跨域）
        if (options.showLoading) uni.hideLoading();
        uni.showToast({ title: '网络异常，请检查网络后重试', icon: 'none' });
        reject(err);
      }
    });
  });
};

// 新增：文件上传专用方法（适配后端MultipartFile接口）
export const uploadFile = (options) => {
  if (options.showLoading) {
    uni.showLoading({ title: '文件上传中...', mask: true });
  }

  // 添加Token到上传请求头
  const token = uni.getStorageSync('token');
  const header = {
    'Authorization': token ? `Bearer ${token}` : '',
    ...options.header
  };

  return new Promise((resolve, reject) => {
    uni.uploadFile({
      url: options.url,
      filePath: options.filePath,
      name: options.name || 'file', // 对应后端@RequestParam("file")
      formData: options.formData || {}, // 额外参数（如taskIds）
      header: header,
      success: (res) => {
        if (options.showLoading) uni.hideLoading();
        // 解析上传响应（后端返回JSON字符串）
        const responseData = JSON.parse(res.data);
        if (res.statusCode === 200 && responseData.code === 200) {
          resolve(responseData);
        } else {
          uni.showToast({ title: responseData.message || '文件上传失败', icon: 'none' });
          reject(responseData);
        }
      },
      fail: (err) => {
        if (options.showLoading) uni.hideLoading();
        uni.showToast({ title: '文件上传失败，请重试', icon: 'none' });
        reject(err);
      }
    });
  });
};