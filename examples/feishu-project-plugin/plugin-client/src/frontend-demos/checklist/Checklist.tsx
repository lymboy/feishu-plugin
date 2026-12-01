import React, { useId, useState } from 'react';
import type { FormEvent } from 'react';

const initialRows = [
  { id: 1, title: '库存充足时，结算页显示可领取', done: true },
  { id: 2, title: '库存为零时，结算页显示不可领取', done: false },
  { id: 3, title: '库存接口超时后，页面提示稍后重试', done: false },
];
const titleLimit = 60;

export function Checklist() {
  const titleId = useId();
  const inputId = useId();
  const errorId = useId();
  const [rows, setRows] = useState(initialRows);
  const [title, setTitle] = useState('');
  const [pendingOnly, setPendingOnly] = useState(false);
  const [problem, setProblem] = useState('');

  // 总进度始终使用完整清单，切换筛选不会改变分母。
  const completed = rows.filter(row => row.done).length;
  const visibleRows = pendingOnly ? rows.filter(row => !row.done) : rows;

  function addCriterion(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const text = title.trim();
    if (!text || [...text].length > titleLimit) {
      setProblem('请输入 1 至 60 个字符的验收项。');
      return;
    }
    if (rows.some(row => row.title === text)) {
      setProblem('清单里已经有这一项。');
      return;
    }
    // ID 与标题和显示顺序分开。筛选后同一行仍对应同一个 React key。
    setRows(current => [...current, { id: current.length + 1, title: text, done: false }]);
    setTitle('');
    setProblem('');
  }

  function reset() {
    setRows(initialRows);
    setTitle('');
    setPendingOnly(false);
    setProblem('');
  }

  return (
    <section className="demo-card checklist-card" aria-labelledby={titleId}>
      <header className="demo-card-head">
        <h2 id={titleId}>需求验收清单</h2>
        <p>逐项核对结算页的赠品库存状态。</p>
      </header>

      <div className="demo-progress">
        <p className="demo-progress-count" role="status">
          <strong>{completed} / {rows.length}</strong><span>项已通过</span>
        </p>
        <progress value={completed} max={rows.length} aria-label="验收通过进度" />
      </div>

      <div className="demo-list-heading">
        <h3>验收项</h3>
        <label className="demo-check">
          <input type="checkbox" checked={pendingOnly} onChange={event => setPendingOnly(event.target.checked)} />
          仅看未通过
        </label>
      </div>
      {visibleRows.length ? (
        <ul className="demo-checklist">
          {visibleRows.map(row => (
            <li key={row.id}>
              <label className="demo-check">
                <input type="checkbox" checked={row.done} onChange={() =>
                  setRows(current => current.map(item => item.id === row.id ? { ...item, done: !item.done } : item))
                } />
                <span>{row.title}</span>
              </label>
              <span className={row.done ? 'demo-tag passed' : 'demo-tag'}>{row.done ? '已通过' : '待验收'}</span>
            </li>
          ))}
        </ul>
      ) : (
        <p className="demo-empty">所有验收项均已通过。</p>
      )}

      <form className="demo-add" noValidate onSubmit={addCriterion}>
        <label htmlFor={inputId}>新增验收项</label>
        <div className="demo-add-row">
          <input id={inputId} type="text" value={title} aria-invalid={Boolean(problem)}
            aria-describedby={problem ? errorId : undefined}
            placeholder="例如：移动端结算页显示一致"
            onChange={event => { setTitle(event.target.value); setProblem(''); }} />
          <button className="demo-primary" type="submit">添加</button>
        </div>
        {problem && <p className="demo-error" id={errorId} role="alert">{problem}</p>}
      </form>
      <footer className="demo-footer">
        <span>刷新页面后恢复初始清单。</span>
        <button className="demo-button" type="button" onClick={reset}>重置清单</button>
      </footer>
    </section>
  );
}
