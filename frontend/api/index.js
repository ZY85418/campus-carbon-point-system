// api/index.js
// 导入任务模块的API（从task.js中导入）
import { taskApi } from './task.js';

// 统一导出所有API（后续新增其他模块，如userApi、pointApi，都加在这里）
export {
  taskApi
};