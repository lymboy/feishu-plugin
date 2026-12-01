import axios from 'axios';
import api from '../api';
import { mountTeamBoard } from './team-board.js';

/** CLI 的第二种详情页构成入口。安装前将共享 JS 复制到该文件旁边。 */
export default async function main() {
  const root = document.createElement('div');
  document.body.appendChild(root);
  try {
    const context = await window.JSSDK.control.getContext();
    if (!context?.workItemId) {
      root.textContent = '请从配置了该构成的工作项详情页打开。';
      return;
    }

    mountTeamBoard(root, async (path, body) => {
      try {
        const response = body === undefined ? await api.get(path) : await api.post(path, body);
        return response.data;
      } catch (error) {
        // 仅展示服务端明确返回的业务提示，不显示带会话头的 Axios 调试对象。
        if (axios.isAxiosError(error)) {
          const message = error.response?.data?.message;
          throw new Error(typeof message === 'string' && message
            ? message : `请求失败（HTTP ${error.response?.status ?? '网络异常'}）`);
        }
        throw error;
      }
    }, String(context.workItemId));
  } catch {
    root.textContent = '读取飞书项目详情页上下文失败。请检查构成点位和本地调试配置。';
  }
}
