import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { Checklist } from './frontend-demos/checklist/Checklist';
import { Estimator } from './frontend-demos/estimator/Estimator';
import './frontend-demos/demos.css';

function locationPage() {
  return window.location.hash === '#estimator' ? 'estimator' : 'checklist';
}

function Playground() {
  const [page, setPage] = useState(locationPage);
  useEffect(() => {
    const updatePage = () => setPage(locationPage());
    window.addEventListener('hashchange', updatePage);
    return () => window.removeEventListener('hashchange', updatePage);
  }, []);

  return (
    <main className="project-demo demo-playground">
      <div className="demo-workspace">
        <header className="demo-playground-head">
          <h1>飞书项目前端示例</h1>
          <p>结算功能上线前，先核对验收项，再估算这一批任务的工时。</p>
        </header>
        <nav className="demo-nav" aria-label="前端示例">
          <a href="#checklist" aria-current={page === 'checklist' ? 'page' : undefined}>验收清单</a>
          <a href="#estimator" aria-current={page === 'estimator' ? 'page' : undefined}>工时估算</a>
        </nav>
        {/* 两个面板保持挂载，来回切换仍保留当次输入；刷新才重新初始化。 */}
        <div hidden={page !== 'checklist'}><Checklist /></div>
        <div hidden={page !== 'estimator'}><Estimator /></div>
      </div>
    </main>
  );
}

const container = document.getElementById('root');
if (!container) throw new Error('缺少前端预览容器 #root');
createRoot(container).render(<Playground />);
