import React from 'react';
import ReactDOM from 'react-dom';
import { createRoot } from 'react-dom/client';
import type { ComponentType } from 'react';
import './demos.css';

type ControlHost = {
  shared: { setSharedModules(modules: Record<string, unknown>): Promise<void> };
  control: { getContext(): Promise<{ workItemId?: string | number }> };
};

/**
 * 飞书项目入口负责宿主上下文和挂载。组件本身只接收浏览器事件，可以用 Vite 独立预览。
 * 这里只显示工作项 ID；业务状态留在当前页面，整页刷新或重新挂载会还原。
 */
export async function mountControl(Demo: ComponentType) {
  const mount = document.createElement('div');
  mount.className = 'project-demo demo-embedded';
  document.body.appendChild(mount);
  const root = createRoot(mount);
  const host = (window as { JSSDK?: ControlHost }).JSSDK;

  // 用户打开的是插件的 HTML 资源时，提示他如何进入真正有工作项上下文的宿主。
  let contextLabel = '未读取到工作项，交互仍可在当前页面体验。';
  if (host) {
    try {
      await host.shared.setSharedModules({ React, ReactDOM });
      const context = await host.control.getContext();
      if (context?.workItemId) contextLabel = `当前工作项 · ${context.workItemId}`;
    } catch {
      // 界面可以独立工作；宿主配置不匹配时，仍显示清晰的上下文状态。
    }
  }

  root.render(
    <>
      <p className="demo-context">{contextLabel}</p>
      <Demo />
    </>,
  );
}
