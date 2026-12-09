// "Someday" list UI, shared by his page (English) and my control page (Chinese).
// WishesUI.mount(container, { lang, side, request, toast, otherName, onPlan })
//   side: 'owner' (me) or 'view' (him) — decides whose heart "Me too" fills
//   onPlan(title): called by "Plan it" to open the date form
(function () {
  const EMOJIS = ['✨', '🦒', '✈️', '🏖️', '⛰️', '🍜', '🎡', '🎶', '🎬', '🏙️'];

  const TEXT = {
    en: {
      title: 'Someday list 🌈',
      sub: 'Places and things we both want to do. No date yet.',
      placeholder: 'Zoo, Melbourne, hot springs…',
      add: 'Add',
      empty: 'Nothing here yet. What would you love to do together?',
      both: '💕 You both want this',
      otherWants: (n) => `${n} wants this, you too?`,
      meToo: '❤️ Me too',
      waiting: (n) => `Waiting for ${n} ❤️`,
      unlike: 'Undo ❤️',
      plan: '📅 Plan it',
      done: '✓ Done it',
      undone: 'Undo',
      remove: 'Remove',
      confirm: 'Tap again to remove',
      doneTitle: (n) => `Done together ✅ (${n})`,
      addedBy: (n) => `added by ${n}`,
      added: 'Added 🌈',
      yay: 'Yay! Another memory together 🎉',
      errEmpty: 'Write a place or idea first',
    },
    zh: {
      title: '🌈 以后一起去',
      sub: '还没定时间，但都想一起去的地方和想做的事。',
      placeholder: '动物园、墨尔本、泡温泉…',
      add: '添加',
      empty: '还没有，想和他一起做什么？',
      both: '💕 你们都想去',
      otherWants: () => '他想去，你也想吗？',
      meToo: '❤️ 我也想',
      waiting: () => '等他点 ❤️',
      unlike: '取消 ❤️',
      plan: '📅 安排它',
      done: '✓ 去过了',
      undone: '撤销',
      remove: '删除',
      confirm: '再点一次确认删除',
      doneTitle: (n) => `一起完成的 ✅（${n}）`,
      addedBy: (n) => `${n} 添加`,
      added: '已添加 🌈',
      yay: '又多了一个共同回忆 🎉',
      errEmpty: '先写一个地方或想法',
    },
  };

  function esc(s) {
    return String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  function mount(root, opts) {
    const t = TEXT[opts.lang] || TEXT.en;
    const mineKey = opts.side === 'owner' ? 'likedByMe' : 'likedByHim';
    const theirsKey = opts.side === 'owner' ? 'likedByHim' : 'likedByMe';
    const other = () => opts.otherName || (opts.lang === 'zh' ? '他' : 'her');
    let emoji = EMOJIS[0];
    let items = [];

    root.innerHTML = `
      <h2 class="sec">${t.title}</h2>
      <p class="muted wish-sub">${t.sub}</p>
      <form class="wish-form" novalidate>
        <div class="emoji-row">${EMOJIS.map((e, i) =>
          `<button type="button" class="emoji-chip${i === 0 ? ' on' : ''}" data-e="${e}" aria-label="${e}">${e}</button>`).join('')}</div>
        <div class="wish-input-row">
          <input type="text" name="title" maxlength="60" placeholder="${t.placeholder}">
          <button type="submit" class="primary">${t.add}</button>
        </div>
        <p class="form-error hidden"></p>
      </form>
      <div class="wish-list"></div>
      <details class="wish-done hidden"><summary></summary><div class="wish-done-list"></div></details>`;

    const $ = (sel) => root.querySelector(sel);
    const form = $('.wish-form');

    function showError(msg) {
      const el = form.querySelector('.form-error');
      el.textContent = msg || '';
      el.classList.toggle('hidden', !msg);
    }

    function heartLine(w) {
      if (w.bothWant) return `<span class="both">${t.both}</span>`;
      if (w[theirsKey]) return `<span>${esc(t.otherWants(other()))}</span>`;
      return `<span class="muted">${esc(t.waiting(other()))}</span>`;
    }

    function itemHtml(w) {
      const mine = w[mineKey];
      const doneActions = `
        <button type="button" class="mini ghost" data-act="done">${t.undone}</button>
        <button type="button" class="mini ghost" data-act="remove">${t.remove}</button>`;
      const openActions = `
        ${mine ? '' : `<button type="button" class="mini primary" data-act="like">${t.meToo}</button>`}
        <button type="button" class="mini" data-act="plan">${t.plan}</button>
        <button type="button" class="mini" data-act="done">${t.done}</button>
        ${mine && !w.bothWant ? `<button type="button" class="mini ghost" data-act="like">${t.unlike}</button>` : ''}
        <button type="button" class="mini ghost" data-act="remove">${t.remove}</button>`;
      return `
        <div class="wish-item${w.done ? ' is-done' : ''}${w.bothWant ? ' is-both' : ''}" data-id="${w.id}">
          <div class="wish-emoji">${esc(w.emoji || '✨')}</div>
          <div class="wish-body">
            <div class="wish-title">${esc(w.title)}</div>
            <div class="wish-meta">${w.done ? '' : heartLine(w) + ' · '}<span class="muted">${esc(t.addedBy(w.addedByName))}</span></div>
            <div class="date-actions">${w.done ? doneActions : openActions}</div>
          </div>
        </div>`;
    }

    function render() {
      const open = items.filter((w) => !w.done);
      const done = items.filter((w) => w.done);
      $('.wish-list').innerHTML = open.length ? open.map(itemHtml).join('') : `<p class="muted empty">${t.empty}</p>`;
      $('.wish-done').classList.toggle('hidden', !done.length);
      $('.wish-done summary').textContent = t.doneTitle(done.length);
      $('.wish-done-list').innerHTML = done.map(itemHtml).join('');
    }

    async function load() {
      try { items = await opts.request('/wishes'); render(); } catch (e) { }
    }

    root.addEventListener('click', async (ev) => {
      const chip = ev.target.closest('.emoji-chip');
      if (chip) {
        emoji = chip.dataset.e;
        root.querySelectorAll('.emoji-chip').forEach((c) => c.classList.toggle('on', c === chip));
        return;
      }
      const btn = ev.target.closest('[data-act]');
      if (!btn) return;
      const item = btn.closest('.wish-item');
      const id = item.dataset.id;
      const w = items.find((x) => String(x.id) === id);
      try {
        switch (btn.dataset.act) {
          case 'like':
            await opts.request(`/wishes/${id}/like`, 'POST');
            break;
          case 'done': {
            const updated = await opts.request(`/wishes/${id}/done`, 'POST');
            if (updated.done) opts.toast(t.yay);
            break;
          }
          case 'plan':
            if (opts.onPlan && w) opts.onPlan(w.title);
            return;
          case 'remove':
            if (!btn.dataset.armed) {
              btn.dataset.armed = '1';
              btn.textContent = t.confirm;
              setTimeout(() => { delete btn.dataset.armed; btn.textContent = t.remove; }, 3000);
              return;
            }
            await opts.request(`/wishes/${id}`, 'DELETE');
            break;
          default:
            return;
        }
        load();
      } catch (e) { /* request() already showed the error */ }
    });

    form.addEventListener('input', () => showError(''));
    form.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const title = form.elements.title.value.trim();
      if (!title) { showError(t.errEmpty); return; }
      try {
        await opts.request('/wishes', 'POST', { title, emoji });
        form.elements.title.value = '';
        opts.toast(t.added);
        load();
      } catch (e) {
        showError(e.message);
      }
    });

    return { refresh: load };
  }

  window.WishesUI = { mount };
})();
