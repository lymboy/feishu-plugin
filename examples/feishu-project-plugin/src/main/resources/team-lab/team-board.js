// 本机 HTML 与飞书详情构成共用此页面。request 由宿主注入，UI 不决定用户身份。
export function mountTeamBoard(host, request, expectedItemId) {
  const view = element('section');
  view.style.cssText = 'font: 15px/1.6 system-ui,sans-serif; padding: 12px 0; overflow-wrap: anywhere';
  host.replaceChildren(view);
  const scope = element('p', '正在加载工作项与当前身份…');
  const feedback = element('p');
  feedback.setAttribute('role', 'status');
  const actions = element('div');
  const board = element('div');
  view.append(scope, feedback, actions, board);

  let disposed = false;
  let busy = false;
  let context;
  const today = localDate();
  const from = input('date', today.slice(0, 8) + '01');
  const to = input('date', today);
  const workDate = input('date', today);
  const minutes = input('number', '90');
  Object.assign(minutes, { min: '1', max: '1440', step: '1' });
  const summary = input('text', '');
  summary.maxLength = 300;
  let pendingDraft;

  function lock(value) {
    busy = value;
    for (const field of view.querySelectorAll('input, button')) field.disabled = value;
  }

  async function run(task) {
    if (busy || disposed) return;
    lock(true);
    feedback.textContent = '';
    try {
      await task();
    } catch (error) {
      feedback.textContent = error instanceof Error ? error.message : '请求失败';
    } finally {
      lock(false);
    }
  }

  async function refresh() {
    const query = new URLSearchParams({ from: from.value, to: to.value });
    const data = await request('/api/team/board?' + query);
    if (!disposed) draw(data);
  }

  async function refreshAfter(message) {
    try {
      await refresh();
      feedback.textContent = message;
    } catch {
      feedback.textContent = message + ' 列表重新加载失败，请点击刷新核对。';
    }
  }

  function draw(data) {
    board.replaceChildren(
      element('h3', '工时记录'),
      element('p', data.worklogs.length ? '' : '当前范围没有记录。'),
    );

    for (const row of data.worklogs) {
      const article = element('article');
      article.style.cssText = 'border-top: 1px solid #dfe5ec; padding: 8px 0';
      article.dataset.worklogId = row.id;
      article.append(
        element('strong', `${row.workDate} · ${row.minutes} 分钟 · ${row.state}`),
        element('p', `${row.summary}（填报人 ${row.author}）`),
      );
      if (row.reviewedAt) {
        article.append(element('p', `审核 ${row.reviewer} · ${row.reviewNote} · ${row.reviewedAt}`));
      }
      if (!context.actor.reviewer && row.state === 'DRAFT') {
        article.append(button('提交审核', () => run(async () => {
          await request(`/api/team/worklogs/${row.id}/submit`, {});
          await refreshAfter('已提交审核。');
        })));
      }
      if (context.actor.reviewer && row.state === 'SUBMITTED') {
        const note = input('text', '');
        note.required = true;
        note.maxLength = 300;
        article.append(label('审核理由', note));
        for (const approved of [true, false]) {
          article.append(button(approved ? '批准' : '驳回', () => run(async () => {
            if (!note.value.trim()) throw new Error('请填写审核理由。');
            await request(`/api/team/worklogs/${row.id}/review`, { approved, note: note.value.trim() });
            await refreshAfter(approved ? '已批准。' : '已驳回。');
          })));
        }
      }
      board.append(article);
    }

    board.append(element('h3', '已批准工时与贡献度'));
    if (!data.contributions.length) board.append(element('p', '本时段还没有已批准工时。'));
    for (const row of data.contributions) {
      board.append(element('p',
        `${row.author} · ${row.approvedEntries} 条 · ${row.approvedMinutes} 分钟 · ${row.score} 分`,
      ));
    }
  }

  void run(async () => {
    context = await request('/api/team/context');
    if (disposed) return;
    const target = context.scope;
    scope.textContent = `${target.projectKey} / ${target.typeKey} / #${target.itemId} · `
      + (context.actor.reviewer ? '审核人' : '填报人');
    if (expectedItemId !== undefined && String(target.itemId) !== String(expectedItemId)) {
      throw new Error('此构成仅对配置的试点工作项开放。请切换到该事项的详情页。');
    }

    actions.append(label('开始日期', from), label('结束日期', to),
      button('刷新列表', () => run(refresh)));
    if (!context.actor.reviewer) {
      const form = element('form');
      form.append(element('h3', '登记工时'), label('工作日期', workDate),
        label('分钟', minutes), label('工作摘要', summary));
      for (const field of [workDate, minutes, summary]) field.required = true;
      const save = element('button', '保存草稿');
      save.type = 'submit';
      form.append(save);
      form.addEventListener('submit', event => {
        event.preventDefault();
        void run(async () => {
          const content = { workDate: workDate.value, minutes: Number(minutes.value), summary: summary.value.trim() };
          const fingerprint = JSON.stringify(content);
          if (!pendingDraft || pendingDraft.fingerprint !== fingerprint) {
            pendingDraft = { fingerprint, id: crypto.randomUUID() };
          }
          // 请求超时后，相同内容再次保存会沿用登记键。数据库唯一键防止写两次。
          await request('/api/team/worklogs', { id: pendingDraft.id, ...content });
          pendingDraft = undefined;
          summary.value = '';
          await refreshAfter('草稿已保存。若日期在列表区间之外，请调整日期后刷新。');
        });
      });
      actions.append(form);
    }
    await refresh();
  });

  // 切换本机身份时停用旧视图，避免旧请求晚返回后覆盖新视图。
  return () => {
    disposed = true;
    view.remove();
  };
}

function element(tag, text = '') {
  const node = document.createElement(tag);
  node.textContent = text;
  return node;
}

function input(type, value) {
  const node = element('input');
  node.type = type;
  node.value = value;
  return node;
}

function label(title, field) {
  const node = element('label', title + ' ');
  node.style.cssText = 'display: inline-block; margin: 4px 12px 4px 0';
  node.append(field);
  return node;
}

function button(title, onClick) {
  const node = element('button', title);
  node.type = 'button';
  node.style.marginRight = '8px';
  node.addEventListener('click', onClick);
  return node;
}

function localDate() {
  const date = new Date();
  const part = value => String(value).padStart(2, '0');
  return `${date.getFullYear()}-${part(date.getMonth() + 1)}-${part(date.getDate())}`;
}
