// Date plans UI, shared by his page (English) and my control page (Chinese).
// DatesUI.mount(container, { lang, request, viewerKey, toast, meName })
//   request(path, method, body) → Promise<json>  — already knows which side (/api/owner or /api/view)
(function () {
  const TEXT = {
    en: {
      title: 'Date plans 💕',
      empty: 'No plans yet. Plan something fun!',
      add: '+ Plan a date',
      what: 'What', whatPh: 'Dinner, movie, beach…',
      when: 'When', howLong: 'How long',
      where: 'Where (optional)', wherePh: 'Restaurant, suburb…',
      note: 'Note (optional)', notePh: 'Book a table, bring a jacket…',
      save: 'Add date 💕', close: 'Close',
      hint: 'We both get an email, plus reminders the day before and 2 hours before.',
      apple: '📅 Apple Calendar', google: 'Google', cancel: 'Cancel', confirm: 'Tap again to cancel',
      addedBy: (n) => `added by ${n}`,
      today: 'today', tomorrow: 'tomorrow', inDays: (d) => `in ${d} days`, now: 'happening now',
      subTitle: 'Put every plan in your calendar',
      subIphone: 'Subscribe on iPhone', subCopy: 'Copy calendar link',
      subHint: 'New plans then appear in your calendar by themselves. Google Calendar: Other calendars → From URL → paste the link.',
      emailsTitle: 'Email reminders',
      meLabel: (n) => `${n}'s email`, himLabel: 'Your email',
      saveEmails: 'Save emails', saved: 'Saved ✓',
      added: 'Date added 💕 Emails are on the way', cancelled: 'Plan cancelled',
      noEmails: 'Tip: add your emails below to get reminders',
      copied: 'Link copied', durations: [[60, '1 h'], [120, '2 h'], [180, '3 h'], [240, '4 h'], [360, '6 h'], [720, 'All day']],
      locale: 'en-AU',
    },
    zh: {
      title: '💕 约会计划',
      empty: '还没有计划，安排一个吧！',
      add: '+ 新的约会',
      what: '做什么', whatPh: '吃饭、看电影、海边…',
      when: '什么时候', howLong: '多久',
      where: '地点（可选）', wherePh: '餐厅、区…',
      note: '备注（可选）', notePh: '记得订位、带外套…',
      save: '添加 💕', close: '收起',
      hint: '我们俩都会收到邮件，约会前一天和前 2 小时还会再提醒。',
      apple: '📅 Apple 日历', google: 'Google', cancel: '取消', confirm: '再点一次确认取消',
      addedBy: (n) => `${n} 添加`,
      today: '今天', tomorrow: '明天', inDays: (d) => `${d} 天后`, now: '进行中',
      subTitle: '把所有计划放进日历',
      subIphone: '在 iPhone 上订阅', subCopy: '复制日历链接',
      subHint: '订阅后，新计划会自动出现在日历里。Google 日历：其他日历 → 通过网址添加 → 粘贴链接。',
      emailsTitle: '邮件提醒',
      meLabel: () => '我的邮箱', himLabel: '他的邮箱',
      saveEmails: '保存邮箱', saved: '已保存 ✓',
      added: '已添加 💕 邮件正在发送', cancelled: '已取消这个计划',
      noEmails: '提示：在下面填好邮箱才能收到提醒',
      copied: '已复制', durations: [[60, '1 小时'], [120, '2 小时'], [180, '3 小时'], [240, '4 小时'], [360, '6 小时'], [720, '一整天']],
      locale: 'zh-CN',
    },
  };

  function esc(s) {
    return String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  }

  function mount(root, opts) {
    const t = TEXT[opts.lang] || TEXT.en;
    const key = () => encodeURIComponent(opts.viewerKey());
    let hasEmails = true;

    root.innerHTML = `
      <h2 class="sec">${t.title}</h2>
      <div class="date-list"></div>
      <p class="muted no-emails hidden">${t.noEmails}</p>
      <button class="primary full open-form">${t.add}</button>
      <form class="date-form hidden" novalidate>
        <label>${t.what}<input type="text" name="title" maxlength="80" placeholder="${t.whatPh}" required></label>
        <div class="row">
          <label>${t.when}<input type="datetime-local" name="when" required></label>
          <label>${t.howLong}<select name="duration">${t.durations.map(([v, l]) =>
            `<option value="${v}"${v === 180 ? ' selected' : ''}>${l}</option>`).join('')}</select></label>
        </div>
        <label>${t.where}<input type="text" name="location" maxlength="120" placeholder="${t.wherePh}"></label>
        <label>${t.note}<input type="text" name="note" maxlength="300" placeholder="${t.notePh}"></label>
        <p class="form-error hidden"></p>
        <p class="muted">${t.hint}</p>
        <div class="row">
          <button type="button" class="close-form">${t.close}</button>
          <button type="submit" class="primary">${t.save}</button>
        </div>
      </form>

      <div class="sub-box">
        <div class="sub-title">${t.subTitle}</div>
        <div class="row">
          <a class="btn sub-iphone">${t.subIphone}</a>
          <button type="button" class="sub-copy">${t.subCopy}</button>
        </div>
        <p class="muted">${t.subHint}</p>
      </div>

      <form class="emails-form">
        <div class="sub-title">${t.emailsTitle}</div>
        <label>${t.meLabel(opts.meName || 'Her')}<input type="email" name="me" maxlength="254" placeholder="name@example.com"></label>
        <label>${t.himLabel}<input type="email" name="him" maxlength="254" placeholder="name@example.com"></label>
        <p class="form-error hidden"></p>
        <button type="submit" class="full">${t.saveEmails}</button>
      </form>`;

    const $ = (sel) => root.querySelector(sel);
    const form = $('.date-form');

    function feedUrl() {
      return `${location.origin}/api/view/calendar.ics?k=${key()}`;
    }

    function relative(start, end) {
      const now = new Date();
      if (start <= now && end > now) return t.now;
      const day = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate());
      const diff = Math.round((day(start) - day(now)) / 86400000);
      if (diff <= 0) return t.today;
      if (diff === 1) return t.tomorrow;
      return t.inDays(diff);
    }

    function renderList(list) {
      const box = $('.date-list');
      if (!list.length) {
        box.innerHTML = `<p class="muted empty">${t.empty}</p>`;
        return;
      }
      box.innerHTML = list.map((d) => {
        const s = new Date(d.startAt), e = new Date(d.endAt);
        const timeFmt = { hour: 'numeric', minute: '2-digit' };
        const whenText = `${s.toLocaleDateString(t.locale, { weekday: 'short' })} ${s.toLocaleTimeString(t.locale, timeFmt)} – ${e.toLocaleTimeString(t.locale, timeFmt)}`;
        return `
          <div class="date-item" data-id="${d.id}">
            <div class="date-badge">
              <span class="dd">${s.getDate()}</span>
              <span class="mm">${s.toLocaleDateString(t.locale, { month: 'short' })}</span>
            </div>
            <div class="date-body">
              <div class="date-title">${esc(d.title)}</div>
              <div class="date-meta">${esc(whenText)}${d.location ? ' · 📍 ' + esc(d.location) : ''}</div>
              ${d.note ? `<div class="date-note">${esc(d.note)}</div>` : ''}
              <div class="date-by">${esc(relative(s, e))} · ${esc(t.addedBy(d.createdByName))}</div>
              <div class="date-actions">
                <a class="btn mini" href="/api/view/dates/${d.id}/ics?k=${key()}">${t.apple}</a>
                <a class="btn mini" href="${esc(d.googleCalendarUrl)}" target="_blank" rel="noopener">${t.google}</a>
                <button type="button" class="mini ghost cancel">${t.cancel}</button>
              </div>
            </div>
          </div>`;
      }).join('');

      box.querySelectorAll('.cancel').forEach((btn) => {
        btn.addEventListener('click', async () => {
          if (!btn.dataset.armed) {
            btn.dataset.armed = '1';
            btn.textContent = t.confirm;
            setTimeout(() => { delete btn.dataset.armed; btn.textContent = t.cancel; }, 3000);
            return;
          }
          const id = btn.closest('.date-item').dataset.id;
          try {
            await opts.request(`/dates/${id}`, 'DELETE');
            opts.toast(t.cancelled);
            load();
          } catch (e) { /* request() shows the error */ }
        });
      });
    }

    async function load() {
      try { renderList(await opts.request('/dates')); } catch (e) { }
    }

    async function loadEmails() {
      try {
        const c = await opts.request('/contacts');
        $('.emails-form [name=me]').value = c.me || '';
        $('.emails-form [name=him]').value = c.him || '';
        hasEmails = !!(c.me || c.him);
        $('.no-emails').classList.toggle('hidden', hasEmails);
      } catch (e) { }
    }

    function showError(formEl, msg) {
      const el = formEl.querySelector('.form-error');
      el.textContent = msg || '';
      el.classList.toggle('hidden', !msg);
    }

    function localInputValue(d) {
      const pad = (n) => String(n).padStart(2, '0');
      return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
    }

    function openForm(prefillTitle) {
      form.classList.remove('hidden');
      $('.open-form').classList.add('hidden');
      const when = form.elements.when;
      when.min = localInputValue(new Date());
      if (!when.value) {
        const d = new Date();
        d.setDate(d.getDate() + 1);
        d.setHours(18, 30, 0, 0);
        when.value = localInputValue(d);
      }
      if (prefillTitle) {
        form.elements.title.value = prefillTitle;
        root.scrollIntoView({ behavior: 'smooth', block: 'start' });
        setTimeout(() => when.focus(), 400);
      } else {
        form.elements.title.focus();
      }
    }

    $('.open-form').addEventListener('click', () => openForm());

    $('.close-form').addEventListener('click', () => {
      form.classList.add('hidden');
      $('.open-form').classList.remove('hidden');
      showError(form, '');
    });

    form.addEventListener('input', () => showError(form, ''));
    form.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const f = form.elements;
      if (!f.title.value.trim()) { showError(form, opts.lang === 'zh' ? '先写做什么' : 'Give the date a name'); return; }
      if (!f.when.value) { showError(form, opts.lang === 'zh' ? '选一个时间' : 'Pick a date and time'); return; }
      const start = new Date(f.when.value);
      if (start <= new Date()) { showError(form, opts.lang === 'zh' ? '要选将来的时间' : 'Pick a time in the future'); return; }
      try {
        await opts.request('/dates', 'POST', {
          title: f.title.value.trim(),
          startAt: start.toISOString(),
          durationMinutes: Number(f.duration.value),
          location: f.location.value.trim() || null,
          note: f.note.value.trim() || null,
        });
        form.reset();
        form.classList.add('hidden');
        $('.open-form').classList.remove('hidden');
        opts.toast(t.added);
        load();
      } catch (e) {
        showError(form, e.message);
      }
    });

    const emailsForm = $('.emails-form');
    emailsForm.addEventListener('input', () => showError(emailsForm, ''));
    emailsForm.addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const me = emailsForm.elements.me, him = emailsForm.elements.him;
      if (!me.checkValidity() || !him.checkValidity()) {
        showError(emailsForm, opts.lang === 'zh' ? '邮箱格式不对' : 'That email doesn’t look right');
        return;
      }
      try {
        const c = await opts.request('/contacts', 'PUT', { me: me.value.trim() || null, him: him.value.trim() || null });
        hasEmails = !!(c.me || c.him);
        $('.no-emails').classList.toggle('hidden', hasEmails);
        opts.toast(t.saved);
      } catch (e) {
        showError(emailsForm, e.message);
      }
    });

    $('.sub-copy').addEventListener('click', async () => {
      try { await navigator.clipboard.writeText(feedUrl()); opts.toast(t.copied); }
      catch (e) { opts.toast(feedUrl()); }
    });

    function updateSubscribeLink() {
      $('.sub-iphone').href = feedUrl().replace(/^https?:/, 'webcal:');
    }

    return {
      refresh() { updateSubscribeLink(); load(); loadEmails(); },
      /** Opens the "new date" form with a title already filled in (used by the someday list). */
      planFor(title) { openForm(title); },
    };
  }

  window.DatesUI = { mount };
})();
