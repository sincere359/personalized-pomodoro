/* 番茄钟原型 · 共享界面渲染与交互层（三套主题共用） */
(function () {
  'use strict';
  var C = window.PomoCore;

  var ICONS = {
    home: '<path d="M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-4.5v-6h-5v6H5a1 1 0 0 1-1-1z"/>',
    tasks: '<path d="M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01"/>',
    stats: '<path d="M5 20V10M12 20V4M19 20v-7"/>',
    settings: '<path d="M4 7h9M18 7h2M4 17h2M11 17h9"/><circle cx="15.5" cy="7" r="2.2"/><circle cx="8.5" cy="17" r="2.2"/>',
    chevD: '<path d="m6 9 6 6 6-6"/>',
    chevR: '<path d="m9 6 6 6-6 6"/>',
    close: '<path d="M6 6l12 12M18 6 6 18"/>',
    plus: '<path d="M12 5v14M5 12h14"/>',
    minus: '<path d="M5 12h14"/>',
    check: '<path d="m5 12.5 4.5 4.5L19 7.5"/>',
    search: '<circle cx="11" cy="11" r="6.5"/><path d="m16 16 4.5 4.5"/>',
    pause: '<rect x="7" y="5" width="3.4" height="14" rx="1.2" fill="currentColor" stroke="none"/><rect x="13.6" y="5" width="3.4" height="14" rx="1.2" fill="currentColor" stroke="none"/>',
    play: '<path d="M8 5.5v13l11-6.5z" fill="currentColor" stroke="none"/>',
    volume: '<path d="M4 10v4h3l4 3.5v-11L7 10z"/><path d="M15 9.5a4 4 0 0 1 0 5M17.5 7a7.5 7.5 0 0 1 0 10"/>',
    tomato: '<circle cx="12" cy="13.5" r="7"/><path d="M8.5 6.5c1.2.9 2.3 1.2 3.5 1.2s2.3-.3 3.5-1.2M12 4.5v3"/>',
    lock: '<rect x="5" y="10.5" width="14" height="9.5" rx="2.5"/><path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5"/>',
    sun: '<circle cx="12" cy="12" r="4"/><path d="M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6 7 7M17 17l1.4 1.4M18.4 5.6 17 7M7 17l-1.4 1.4"/>',
    clock: '<circle cx="12" cy="12" r="8"/><path d="M12 7.5V12l3 2"/>',
    leaf: '<path d="M5 19c0-8 5-13 14-13 0 9-5 13-11 13"/><path d="M5 19c2-4 5-6 9-8"/>',
    edit: '<path d="M4 20h4l10-10-4-4L4 16z"/><path d="m13.5 6.5 4 4"/>',
    archive: '<rect x="4" y="5" width="16" height="4" rx="1"/><path d="M5.5 9v9a1 1 0 0 0 1 1h11a1 1 0 0 0 1-1V9M10 13h4"/>',
    trash: '<path d="M5 7h14M9 7V5h6v2M7 7l1 12h8l1-12"/>',
    arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>',
    grip: '<path d="M9 7h.01M15 7h.01M9 12h.01M15 12h.01M9 17h.01M15 17h.01"/>',
    compass: '<circle cx="12" cy="12" r="8.5"/><path d="m15 9-1.6 4.4L9 15l1.6-4.4z"/>'
  };
  var SOUND_PATHS = {
    white: '<path d="M4 8.5h16M4 12h13M4 15.5h16M7 19h10"/>',
    rain: '<path d="M7 14a4 4 0 0 1 .6-8 5 5 0 0 1 9.4 1.6A3.5 3.5 0 0 1 17 14z"/><path d="M8 17l-1 3M12 17l-1 3M16 17l-1 3"/>',
    thunder: '<path d="M13 3 5 13h5l-1 8 8-11h-5z"/>',
    cafe: '<path d="M5 9h11v6a4 4 0 0 1-4 4H9a4 4 0 0 1-4-4z"/><path d="M16 10h2a2.5 2.5 0 0 1 0 5h-2M8 4v2M12 4v2"/>',
    forest: '<path d="M12 3 6 11h3l-3 5h5v5h2v-5h5l-3-5h3z"/>',
    ocean: '<path d="M3 9c2-2 4-2 6 0s4 2 6 0 4-2 6 0M3 14c2-2 4-2 6 0s4 2 6 0 4-2 6 0M3 19c2-2 4-2 6 0s4 2 6 0 4-2 6 0"/>',
    stream: '<path d="M8 4c-2 3 2 5 0 8s2 5 0 8M13 4c-2 3 2 5 0 8s2 5 0 8M18 4c-2 3 2 5 0 8s2 5 0 8"/>',
    fire: '<path d="M12 3c2 3 5 5 5 9a5 5 0 0 1-10 0c0-2 1-3 2-4 0 2 1 3 2 3 0-3-1-5 1-8z"/>',
    keys: '<rect x="3" y="7" width="18" height="11" rx="2"/><path d="M7 11h.01M11 11h.01M15 11h.01M18 11h.01M8 15h8"/>',
    pages: '<path d="M4 5c3-1 5-1 8 1 3-2 5-2 8-1v13c-3-1-5-1-8 1-3-2-5-2-8-1z"/><path d="M12 6v13"/>',
    wind: '<path d="M3 8h11a3 3 0 1 0-3-3M3 12h15a3 3 0 1 1-3 3M3 16h7a2.5 2.5 0 1 1-2.5 2.5"/>',
    night: '<path d="M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"/><path d="M17 4v3M15.5 5.5h3"/>'
  };
  function ic(name, size, sw) {
    size = size || 20; sw = sw || 1.8;
    var p = ICONS[name] || '';
    return '<svg class="ic" width="' + size + '" height="' + size + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="' + sw + '" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + p + '</svg>';
  }
  function soundIcon(id, size, sw) {
    size = size || 20; sw = sw || 1.7;
    var p = SOUND_PATHS[id] || '';
    return '<svg class="ic" width="' + size + '" height="' + size + '" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="' + sw + '" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + p + '</svg>';
  }
  function esc(v) {
    return String(v == null ? '' : v).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }
  function clone(o) { return JSON.parse(JSON.stringify(o)); }
  var RANGES = { focusMin: [1, 180], shortMin: [1, 60], longMin: [1, 120], longEvery: [2, 8], goal: [1, 24] };
  var STEP_LABELS = { focusMin: '专注时长', shortMin: '短休时长', longMin: '长休时长', longEvery: '长休间隔', goal: '每日目标值' };
  var RING_R = 118, RING_C = 2 * Math.PI * RING_R;

  function ticksSvg() {
    var out = '';
    for (var i = 0; i < 60; i++) {
      var a = i * 6 * Math.PI / 180;
      var r1 = i % 5 === 0 ? 130 : 134, r2 = 139;
      out += '<line x1="' + (142 + Math.cos(a) * r1).toFixed(1) + '" y1="' + (142 + Math.sin(a) * r1).toFixed(1) + '" x2="' + (142 + Math.cos(a) * r2).toFixed(1) + '" y2="' + (142 + Math.sin(a) * r2).toFixed(1) + '" stroke-width="' + (i % 5 === 0 ? 1.6 : 1) + '"/>';
    }
    return '<g class="ring-ticks">' + out + '</g>';
  }

  function dateLabel(dateStr) {
    if (dateStr === C.TODAY) return C.TODAY_LABEL;
    var parts = dateStr.split('-');
    var d = new Date(+parts[0], +parts[1] - 1, +parts[2], 12);
    var wd = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
    return (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + wd;
  }
  function heatDate(w, d) {
    /* TODAY=2026-12-25 周五（d=4），w=11 为本周 */
    var base = new Date(2026, 11, 25, 12);
    var diff = (11 - w) * 7 + (d - 4);
    var dt = new Date(base.getTime() - diff * 86400000);
    return (dt.getMonth() + 1) + '月' + dt.getDate() + '日';
  }
  function hmLevel(v) { return v === 0 ? '' : (v <= 2 ? 'l1' : (v <= 4 ? 'l2' : (v <= 6 ? 'l3' : 'l4'))); }

  function mount(cfg) {
    cfg = cfg || {};
    var app = C.createApp({ theme: cfg.theme || 'light', accent: cfg.accent || '#E5484D', accentName: cfg.accentName || '番茄红', clockStyle: cfg.clockStyle || 'ring' });
    var KEY = cfg.onboardKey || 'pomo-onboard';
    try { if (localStorage.getItem(KEY) === '1') app.state.onboardingDone = true; } catch (e) { }

    var ui = {
      sheet: null, data: {}, form: {}, confirm: null, optionCfg: null,
      onboardStep: 0, taskFilter: 'active', search: '', statsTab: 'overview',
      hotDetail: null, barDetail: null, previewId: null
    };
    var phone = document.getElementById('phone');
    phone.innerHTML =
      '<div class="screen">' +
      '<div class="statusbar" id="statusbar"><span>14:30</span><span class="sb-icons">' +
      '<svg width="15" height="11" viewBox="0 0 15 11" fill="currentColor"><rect x="0" y="7" width="2.6" height="4" rx=".6"/><rect x="4" y="5" width="2.6" height="6" rx=".6"/><rect x="8" y="2.5" width="2.6" height="8.5" rx=".6"/><rect x="12" y="0" width="2.6" height="11" rx="6"/></svg>' +
      '<svg width="15" height="11" viewBox="0 0 16 12" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"><path d="M1.5 4.2a9 9 0 0 1 13 0M4 6.8a5.6 5.6 0 0 1 8 0"/><circle cx="8" cy="9.6" r="1.1" fill="currentColor" stroke="none"/></svg>' +
      '<svg width="23" height="11" viewBox="0 0 25 12" fill="none"><rect x="1" y="1" width="20" height="10" rx="2.6" stroke="currentColor" stroke-width="1.2"/><rect x="3" y="3" width="14" height="6" rx="1.2" fill="currentColor"/><rect x="22.5" y="4" width="2" height="4" rx="1" fill="currentColor"/></svg>' +
      '</span></div>' +
      '<main class="view" id="view"></main>' +
      '<div id="floats"></div>' +
      '<div class="toast" id="toast" role="status"></div>' +
      '</div>';
    var view = document.getElementById('view');
    var floats = document.getElementById('floats');
    var statusbar = document.getElementById('statusbar');
    var toastEl = document.getElementById('toast');
    var toastTimer = null;

    /* ---------- 主题与对比度 ---------- */
    function applyTheme() {
      var s = app.state;
      var dark = s.theme === 'dark' || (s.theme === 'auto' && window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches);
      document.documentElement.dataset.theme = dark ? 'dark' : 'light';
      var bg = getComputedStyle(document.documentElement).getPropertyValue('--bg').trim() || '#F5F0E6';
      if (bg.charAt(0) !== '#') bg = '#F5F0E6';
      var acc = C.ensureContrast(s.accent, bg, 3);
      var root = document.documentElement.style;
      var rgb = C.hexToRgb(acc).join(',');
      root.setProperty('--accent', acc);
      root.setProperty('--accent-rgb', rgb);
      root.setProperty('--accent-ink', C.readableOn(acc));
      root.setProperty('--accent-soft', 'rgba(' + rgb + ', .12)');
    }

    function say(text) { app.state.notice = { text: text, at: Date.now() }; render(); }
    function closeSheet() { ui.sheet = null; ui.optionCfg = null; app.audio.stopPreview(); ui.previewId = null; }
    function openSheet(name, data) { closeSheet(); ui.sheet = name; ui.data = data || {}; render(); }
    function askConfirm(o) { ui.confirm = o; renderFloats(); }

    /* ---------- 渲染入口 ---------- */
    function render() {
      applyTheme();
      var s = app.state;
      var html;
      if (s.overlay && s.session) html = overlayHtml();
      else if (!s.onboardingDone) html = onboardHtml();
      else if (s.step === 'focus' && s.session) html = focusHtml();
      else if (s.step === 'end' && s.pending) html = endHtml();
      else html = tabHtml();
      view.innerHTML = html;
      phone.classList.toggle('overlay-open', !!(s.overlay && s.session));
      statusbar.classList.toggle('light', !!(s.overlay && s.session));
      renderFloats();
      renderToast();
      renderDemoState();
      bind();
    }
    function renderFloats() {
      var html = '';
      if (ui.sheet) html += sheetHtml();
      if (ui.confirm) html += confirmHtml();
      if (ui.onboardStep === 1 && !app.state.onboardingDone) { /* 引导在 view 内渲染，无需浮层 */ }
      floats.innerHTML = html;
      bindFloats();
    }
    function renderToast() {
      var n = app.state.notice;
      if (n && Date.now() - n.at < 2400) {
        toastEl.textContent = n.text;
        toastEl.classList.add('show');
        if (toastTimer) clearTimeout(toastTimer);
        toastTimer = setTimeout(renderToast, 2450 - (Date.now() - n.at));
      } else {
        toastEl.classList.remove('show');
      }
    }
    function renderDemoState() {
      var s = app.state;
      document.querySelectorAll('[data-demo]').forEach(function (b) {
        var d = b.dataset.demo;
        if (d === 'leave') b.disabled = !(s.session && s.session.phase === 'focus' && !s.session.paused && !s.overlay);
        if (d === 'fast') b.disabled = !s.session;
      });
    }

    /* ---------- 小工具 ---------- */
    function tracksText(tracks) {
      if (!tracks || !tracks.length) return '静音';
      return tracks.map(function (t) { return C.soundName(t.id) + ' ' + t.vol + '%'; }).join(' · ');
    }
    function tracksShort(tracks) {
      if (!tracks || !tracks.length) return '静音';
      if (tracks.length === 1) return C.soundName(tracks[0].id) + ' ' + tracks[0].vol + '%';
      return C.soundName(tracks[0].id) + ' 等 ' + tracks.length + ' 条';
    }
    function activeTask() { var n = app.state.home.taskName.trim(); return app.state.tasks.find(function (t) { return !t.deleted && t.name === n; }); }
    function restLabel(name) {
      if (!name) return '无（静音）';
      return name;
    }
    function resolveRest(name) {
      if (!name || name === '无（静音）') return [];
      var combo = app.state.combos.find(function (c) { return c.name === name; });
      if (combo) return clone(combo.tracks);
      var snd = C.SOUNDS.find(function (x) { return x.name === name; });
      if (snd) return [{ id: snd.id, vol: app.state.settings.defaultVol }];
      return [];
    }
    function resetForm() { ui.form = {}; }
    function sayNoticeThen(fn) { fn(); render(); }

    /* ---------- 页面：外壳 ---------- */
    function navHtml() {
      var tab = app.state.tab;
      function item(id, icon, label) {
        return '<button class="nav-item ' + (tab === id ? 'on' : '') + '" data-act="goTab" data-tab="' + id + '">' + ic(icon, 22, 1.7) + '<span>' + label + '</span></button>';
      }
      return '<nav class="bottom-nav"><div class="nav-inner">' + item('home', 'home', '首页') + item('tasks', 'tasks', '任务') + item('stats', 'stats', '统计') + item('settings', 'settings', '设置') + '</div></nav>';
    }
    function tabHtml() {
      var tab = app.state.tab, body;
      if (tab === 'home') body = homeHtml();
      else if (tab === 'tasks') body = '<div class="tab-scroll">' + tasksHtml() + '</div>';
      else if (tab === 'stats') body = '<div class="tab-scroll">' + statsHtml() + '</div>';
      else body = '<div class="tab-scroll">' + settingsHtml() + '</div>';
      return body + navHtml();
    }

    /* ---------- 首页 ---------- */
    function homeHtml() {
      var s = app.state, st = app.todayStats(), locked = !!s.session;
      var goalOn = s.settings.goalOn;
      var today = goalOn
        ? '<button class="today" data-act="goStats"><span class="today-num">今日 <b>' + st.done + '</b>/' + s.settings.goal + '</span><span class="today-bar"><i style="width:' + Math.min(100, (st.done / Math.max(1, s.settings.goal)) * 100).toFixed(1) + '%"></i></span></button>'
        : '<button class="today" data-act="goStats"><span class="today-num">今日 <b>' + st.done + '</b> 个番茄</span></button>';
      var banner = '';
      if (s.session) {
        var ses = s.session;
        banner = '<div class="running-banner"><span class="rb-dot"></span><span class="rb-tag">' + (ses.phase === 'focus' ? '专注中' : '休息中') + '</span>' +
          '<span class="rb-main">' + esc(ses.taskName) + '</span><span class="rb-time" id="bannerTime">' + C.fmtSec(ses.remainSec) + '</span>' +
          '<button data-act="backToFocus">返回</button></div>';
      }
      var task = activeTask();
      var saveLabel = task ? '更新常用配置' : '保存为常用';
      var cfg = s.config;
      var chips = [25, 45, 60].map(function (m) {
        return '<button class="chip ' + (s.home.preset === m ? 'on' : '') + '" data-act="setPreset" data-val="' + m + '" ' + (locked ? 'disabled' : '') + '>' + m + ' 分钟</button>';
      }).join('');
      chips += '<button class="chip ' + (s.home.preset === 'custom' ? 'on' : '') + '" data-act="openCustom" ' + (locked ? 'disabled' : '') + '>' + (s.home.preset === 'custom' ? '自定义 · ' + cfg.focusMin + ' 分' : '自定义') + '</button>';
      var envHtml = s.home.tracks.length
        ? '<div class="track-list">' + trackRowsHtml(s.home.tracks, { scope: 'home', removeAct: 'removeTrack', disabled: locked }) + '</div>'
        : '<button class="track-empty" data-act="openSound" ' + (locked ? 'disabled' : '') + '><span>静音开始 · 点击选择环境音</span><span>' + ic('plus', 16, 1.8) + '</span></button>';

      return '<div class="page home">' +
        '<header class="topbar"><div><div class="date">' + C.TODAY_LABEL + '</div>' + today + '</div>' +
        '<button class="icon-btn" data-act="goSettings" aria-label="设置">' + ic('settings', 21, 1.7) + '</button></header>' +
        banner +
        '<section class="block">' +
        '<div class="label-row"><span class="eyebrow">现在专注</span><button class="link-btn" data-act="openSaveTask" ' + (locked ? 'disabled' : '') + '>' + saveLabel + '</button></div>' +
        '<div class="task-line"><input id="taskInput" class="task-input" placeholder="要专注做什么？" maxlength="20" autocomplete="off" value="' + esc(s.home.taskName) + '" ' + (locked ? 'disabled' : '') + '>' +
        '<button class="ghost-pill" data-act="openPicker" ' + (locked ? 'disabled' : '') + '>选择</button></div>' +
        '</section>' +
        '<section class="block">' +
        '<div class="label-row"><span class="eyebrow">时长</span><span class="eyebrow" style="letter-spacing:.02em;text-transform:none">分钟</span></div>' +
        '<div class="chips">' + chips + '</div>' +
        '<button class="summary-btn" data-act="openConfig" ' + (locked ? 'disabled' : '') + '>短休 ' + cfg.shortMin + ' 分钟 · ' + cfg.longEvery + ' 轮后长休 ' + cfg.longMin + ' 分钟 ' + ic('chevR', 12, 1.8) + '</button>' +
        '</section>' +
        '<section class="block">' +
        '<div class="label-row"><span class="eyebrow">环境音</span><button class="link-btn" data-act="openSound" ' + (locked ? 'disabled' : '') + '>选择</button></div>' +
        envHtml +
        '</section>' +
        '<div class="home-spacer"></div>' +
        '<div class="home-cta">' + (locked
          ? '<button class="cta" data-act="backToFocus">返回专注</button>'
          : '<button class="cta" data-act="start">开始专注</button>') + '</div>' +
        '</div>';
    }
    function trackRowsHtml(tracks, opts) {
      opts = opts || {};
      return tracks.map(function (t) {
        return '<div class="track-row">' +
          '<span class="tr-ic">' + soundIcon(t.id, 18) + '</span>' +
          '<span class="track-name">' + C.soundName(t.id) + '</span>' +
          '<input class="track-slider" type="range" min="0" max="100" value="' + t.vol + '" style="--v:' + t.vol + '%" data-slider="' + (opts.scope || 'home') + '" data-id="' + t.id + '" aria-label="' + C.soundName(t.id) + ' 音量" ' + (opts.disabled ? 'disabled' : '') + '>' +
          '<span class="track-vol" data-vol-for="' + t.id + '">' + t.vol + '%</span>' +
          '<button class="remove-x" data-act="' + (opts.removeAct || 'removeTrack') + '" data-id="' + t.id + '" aria-label="移除" ' + (opts.disabled ? 'disabled' : '') + '>' + ic('close', 14, 1.8) + '</button>' +
          '</div>';
      }).join('');
    }

    /* ---------- 专注页 ---------- */
    function focusHtml() {
      var s = app.state, ses = s.session, isBreak = ses.phase !== 'focus';
      var frac = Math.max(0, Math.min(1, ses.remainSec / Math.max(1, ses.totalSec)));
      var title = isBreak ? (ses.phase === 'long' ? '长休' : '短休') : esc(ses.taskName);
      var round = isBreak ? '已完成 ' + ses.roundPos + '/' + ses.totalRounds + ' 个番茄' : '第 ' + ses.roundPos + '/' + ses.totalRounds + ' 个番茄';
      var envText = isBreak ? ('休息音轨 · ' + (ses.restTracks && ses.restTracks.length ? tracksShort(ses.restTracks) : '静音')) : tracksText(ses.tracks);
      var endAt = ses.paused ? '已暂停' : ('预计 ' + C.endClock(Math.max(0, ses.remainSec)) + ' 结束');
      var controls;
      if (!isBreak) {
        var pauseBtn;
        if (s.settings.strict) pauseBtn = '<span style="width:68px;flex:none"></span>';
        else pauseBtn = '<button class="round-btn" data-act="pause" aria-label="' + (ses.paused ? '继续' : '暂停') + '">' + ic(ses.paused ? 'play' : 'pause', 26, 2) + '</button>';
        controls = '<div class="focus-controls">' +
          '<button class="txt-btn" ' + (s.settings.strict ? 'id="abandonBtn" data-act="abandonStrict"' : 'data-act="abandon"') + '>放弃</button>' +
          pauseBtn +
          '<button class="txt-btn" data-act="openQuickEnv">声音</button>' +
          '</div>';
      } else {
        controls = '<div class="break-actions">' +
          '<button class="break-pause" data-act="pause" aria-label="' + (ses.paused ? '继续' : '暂停') + '">' + ic(ses.paused ? 'play' : 'pause', 20, 2) + '</button>' +
          '<button class="cta" data-act="skipBreak">跳过休息</button>' +
          '</div>';
      }
      return '<div class="focus-page ' + (isBreak ? 'break ' : '') + (s.clockStyle === 'minimal' ? 'minimal' : '') + '">' +
        '<div class="focus-progress-min"><i id="focusBar" style="width:' + ((1 - frac) * 100).toFixed(1) + '%"></i></div>' +
        '<div class="focus-top">' +
        '<button class="icon-btn" data-act="minimize" aria-label="返回首页">' + ic('chevD', 22, 1.8) + '</button>' +
        '<div class="focus-title"><div class="focus-task">' + title + '</div><div class="focus-round">' + round + '</div></div>' +
        '<span style="width:40px;height:40px;flex:none"></span>' +
        '</div>' +
        '<div class="focus-center">' +
        (s.endTip ? '<div class="auto-tip">' + esc(s.endTip) + '</div>' : '') +
        '<div class="ring-wrap">' +
        '<svg class="ring-svg" viewBox="0 0 284 284" aria-hidden="true">' + ticksSvg() +
        '<circle class="ring-track" cx="142" cy="142" r="' + RING_R + '"/>' +
        '<circle id="ringProg" class="ring-prog" cx="142" cy="142" r="' + RING_R + '" stroke-dasharray="' + RING_C.toFixed(1) + '" stroke-dashoffset="' + (RING_C * (1 - frac)).toFixed(1) + '" transform="rotate(-90 142 142)"/>' +
        '</svg>' +
        '<div class="clock-digits" id="clockDigits">' + C.fmtSec(ses.remainSec) + '</div>' +
        '</div>' +
        '<div class="focus-endat" id="focusEndAt">' + endAt + '</div>' +
        (ses.paused ? '<span class="paused-tag">已暂停</span>' : '') +
        '</div>' +
        '<button class="focus-env" data-act="openQuickEnv">' + ic('volume', 15, 1.7) + '<span>' + esc(envText) + '</span>' + ic('chevR', 12, 1.8) + '</button>' +
        controls +
        '<div class="focus-hint">' + (isBreak ? '休息一下，离开屏幕 · 环境音' + (ses.restTracks && ses.restTracks.length ? '播放中' : '静音') : (s.settings.blockOn ? '屏幕保持常亮 · 专注中封锁其他 App' : '屏幕保持常亮')) + '</div>' +
        '</div>';
    }

    /* ---------- 结束提醒页 ---------- */
    function endHtml() {
      var s = app.state, p = s.pending, info = s.pendingInfo || {};
      var isFocus = p === 'focusDone';
      var title = isFocus ? '专注完成' : '休息结束';
      var kicker = isFocus ? 'FOCUS COMPLETE' : 'BREAK OVER';
      var body, actions, meta;
      if (isFocus) {
        meta = info.focusMin + ' 分钟 · 刚刚完成';
        var leave = info.leaveCount > 0
          ? '本次离开 ' + info.leaveCount + ' 次 · 共 ' + C.fmtMinSecCN(info.leaveSec || 0)
          : '全程专注，没有离开';
        body = '<span class="end-mark">' + ic('check', 30, 2.2) + '</span>' +
          '<div class="eyebrow" style="margin-bottom:12px">' + kicker + '</div>' +
          '<h1 class="end-title">' + title + '</h1>' +
          '<div class="end-task">' + esc(info.taskName || '') + '</div>' +
          '<div class="end-meta">' + meta + '</div>' +
          (info.goalHit ? '<div class="goal-badge">' + ic('check', 13, 2) + '今日目标达成 ' + app.todayStats().done + '/' + s.settings.goal + '</div>' : '') +
          '<div class="leave-note">' + leave + '</div>';
        actions = '<div class="end-actions">' +
          '<button class="cta" data-act="pending" data-choice="break">开始休息 ' + info.breakMin + ':00</button>' +
          '<button class="txt-btn" data-act="pending" data-choice="skip">跳过休息</button>' +
          '</div>';
      } else {
        body = '<span class="end-mark" style="background:var(--ok)">' + ic('leaf', 30, 2) + '</span>' +
          '<div class="eyebrow" style="margin-bottom:12px">' + kicker + '</div>' +
          '<h1 class="end-title">' + title + '</h1>' +
          '<div class="end-task">' + (info.isLong ? '长休' : '短休') + '结束</div>' +
          '<div class="end-meta">' + esc(info.taskName || '') + ' · 已完成 ' + s.completedInCycle + ' 个番茄</div>' +
          '<div class="leave-note">完成下一段专注，继续今天的节奏。<br>今日进度 ' + app.todayStats().done + '/' + (s.settings.goalOn ? s.settings.goal : '—') + '</div>';
        actions = '<div class="end-actions">' +
          '<button class="cta" data-act="pending" data-choice="next">开始下一个番茄 ' + info.nextFocusMin + ':00</button>' +
          '<button class="txt-btn" data-act="pending" data-choice="later">稍后</button>' +
          '</div>';
      }
      return '<div class="endpage"><div class="end-body">' + body + '</div>' + actions + '</div>';
    }

    /* ---------- 封锁遮罩 ---------- */
    function overlayHtml() {
      var ses = app.state.session;
      return '<div class="overlay-page">' +
        '<div class="ov-body">' +
        '<span class="ov-mark">' + ic('lock', 24, 1.8) + '</span>' +
        '<div class="ov-kicker">FOCUS LOCK · 已离开专注</div>' +
        '<h1 class="ov-title">专注中</h1>' +
        '<div class="ov-time" id="ovTime">' + C.fmtSec(ses.remainSec) + '</div>' +
        '<div class="ov-task">' + esc(ses.taskName) + '</div>' +
        '<div class="ov-round">第 ' + ses.roundPos + '/' + ses.totalRounds + ' 个番茄</div>' +
        '<div class="ov-leave" id="ovLeave">本次已离开 ' + ses.leaveCount + ' 次</div>' +
        '</div>' +
        '<button class="ov-btn" data-act="returnOverlay">返回专注</button>' +
        '<div class="ov-hint">返回后计时继续</div>' +
        '</div>';
    }

    /* ---------- 首次引导 ---------- */
    function permGroupsHtml() {
      var perms = app.state.permissions, lastGroup = '', out = '';
      C.PERM_DEFS.forEach(function (p) {
        if (p.group !== lastGroup) { out += '<div class="perm-group-title">' + p.group + '</div>'; lastGroup = p.group; }
        var ok = !!perms[p.key];
        out += '<div class="perm-item"><div class="pi-main"><div class="pi-name">' + p.name + '</div><div class="pi-desc">' + p.desc + '</div></div>' +
          '<button class="perm-grant ' + (ok ? 'done' : '') + '" data-act="grantPerm" data-key="' + p.key + '">' + (ok ? '已授权' : '去设置') + '</button></div>';
      });
      return out;
    }
    function onboardHtml() {
      if (ui.onboardStep === 0) {
        return '<div class="onboard"><div class="ob-body">' +
          '<span class="ob-mark">' + ic('tomato', 30, 1.6) + '</span>' +
          '<h1 class="ob-title">只属于你的<br>番茄钟</h1>' +
          '<p class="ob-sub">输入任务、设好时长、挑一段环境音。接下来的 25 分钟，只做这一件事。</p>' +
          '<div class="ob-points">' +
          '<div class="ob-point"><i>' + ic('clock', 16, 1.8) + '</i>专注时屏幕常亮，大时钟一眼可见</div>' +
          '<div class="ob-point"><i>' + ic('lock', 16, 1.8) + '</i>专注中封锁其他 App，离开会被记录</div>' +
          '<div class="ob-point"><i>' + ic('leaf', 16, 1.8) + '</i>12 种离线环境音，最多 3 轨混音</div>' +
          '</div></div>' +
          '<div class="ob-actions"><button class="cta" data-act="onboardNext">开始设置</button><button class="txt-btn" data-act="onboardDone">稍后再说</button></div></div>';
      }
      return '<div class="onboard"><div class="ob-body" style="justify-content:flex-start;padding-top:10px">' +
        '<div class="eyebrow" style="margin-bottom:10px">首次启动 · 权限引导</div>' +
        '<h1 class="ob-title" style="font-size:25px;margin-bottom:10px">把权限交给它之前</h1>' +
        '<p class="ob-sub" style="margin-bottom:12px;font-size:13px">权限可以跳过，之后在「设置 → 应用封锁 → 权限检查」随时补齐。权限不全时，计时、环境音与提醒照常可用。</p>' +
        permGroupsHtml() +
        '</div>' +
        '<div class="ob-actions" style="padding-top:10px"><button class="cta" data-act="onboardDone">完成，进入首页</button><button class="txt-btn" data-act="onboardDone">稍后设置</button></div></div>';
    }

    /* ---------- 任务库 ---------- */
    function taskSubtitle(t) {
      var parts = ['累计 ' + (t.pomodoros || 0) + ' 个番茄'];
      parts.push(t.timer ? '默认 ' + t.timer.focusMin + ' 分钟' : '跟随全局');
      if (t.tracks && t.tracks.length) parts.push(tracksShort(t.tracks) + ' 环境音');
      return parts.join(' · ');
    }
    function tasksHtml() {
      var s = app.state;
      var list = s.tasks.filter(function (t) { return !t.deleted; });
      var active = list.filter(function (t) { return !t.archived; });
      var archived = list.filter(function (t) { return t.archived; });
      var show = ui.taskFilter === 'archived' ? archived : active;
      var q = ui.search.trim().toLowerCase();
      var rows = show.map(function (t) {
        var hide = q && t.name.toLowerCase().indexOf(q) < 0 && (t.note || '').toLowerCase().indexOf(q) < 0;
        return '<button class="task-item ' + (q ? 'searching' : '') + '" data-act="openTask" data-id="' + t.id + '" data-name="' + esc((t.name + ' ' + (t.note || '')).toLowerCase()) + '" style="' + (hide ? 'display:none' : '') + '">' +
          '<span class="dot" style="background:' + (t.color || 'var(--line-strong)') + '"></span>' +
          '<div class="task-main"><div class="task-name">' + esc(t.name) + '</div>' +
          (t.note ? '<div class="task-note">' + esc(t.note) + '</div>' : '') +
          '<div class="task-sub">' + esc(taskSubtitle(t)) + '</div></div>' +
          '<span class="drag-handle" aria-hidden="true">' + ic('grip', 18, 1.6) + '</span>' +
          '</button>';
      }).join('');
      var empty = '<div class="empty-hint">' + (ui.taskFilter === 'archived' ? '还没有归档的任务' : '还没有任务。点右上角「新建」，或在首页输入任务名直接开始。') + '</div>';
      return '<div class="tab-head"><h2>任务</h2><button class="head-action" data-act="newTask">' + ic('plus', 15, 1.8) + '新建</button></div>' +
        '<div class="search-box">' + ic('search', 16, 1.7) + '<input id="taskSearch" placeholder="搜索任务或备注" value="' + esc(ui.search) + '" autocomplete="off"></div>' +
        '<div class="range-row"><div class="seg"><button class="seg-btn ' + (ui.taskFilter === 'active' ? 'on' : '') + '" data-act="taskFilter" data-val="active">使用中 ' + active.length + '</button><button class="seg-btn ' + (ui.taskFilter === 'archived' ? 'on' : '') + '" data-act="taskFilter" data-val="archived">已归档 ' + archived.length + '</button></div>' +
        (q ? '<span class="eyebrow" style="letter-spacing:0">搜索中 · 已禁用排序</span>' : '') + '</div>' +
        '<div class="task-list" id="taskList">' + (rows || empty) + '</div>';
    }

    /* ---------- 统计 ---------- */
    function statsHtml() {
      var s = app.state;
      var seg = '<div class="seg full" style="margin-bottom:14px">' +
        [['overview', '概览'], ['trend', '趋势'], ['task', '任务'], ['history', '历史']].map(function (x) {
          return '<button class="seg-btn ' + (ui.statsTab === x[0] ? 'on' : '') + '" data-act="statsTab" data-val="' + x[0] + '">' + x[1] + '</button>';
        }).join('') + '</div>';
      return '<div class="tab-head"><h2>统计</h2></div>' + seg + statsBodyHtml();
    }
    function statsBodyHtml() {
      var s = app.state, st = app.todayStats();
      if (ui.statsTab === 'overview') {
        var goalOn = s.settings.goalOn, goal = s.settings.goal;
        var cards =
          '<div class="stat-card"><div class="stat-label"><span>今日番茄</span></div><div class="stat-val">' + st.done + (goalOn ? '<small>/' + goal + '</small>' : '<small> 个</small>') + '</div>' +
          (goalOn ? '<div class="stat-bar"><i style="width:' + Math.min(100, st.done / goal * 100).toFixed(1) + '%"></i></div>' : '') + '</div>' +
          '<div class="stat-card"><div class="stat-label"><span>专注时长</span></div><div class="stat-val" style="font-size:20px">' + C.fmtDurCN(st.focusMin) + '</div><div class="stat-sub">完成 + 放弃的实际时长</div></div>' +
          '<div class="stat-card"><div class="stat-label"><span>放弃次数</span></div><div class="stat-val">' + st.abandoned + '<small> 次</small></div></div>' +
          '<div class="stat-card"><div class="stat-label"><span>封锁离开</span></div><div class="stat-val">' + st.leaveCount + '<small> 次</small></div><div class="stat-sub">共 ' + C.fmtMinSecCN(st.leaveSec) + '</div></div>';
        var cells = '';
        for (var w = 0; w < 12; w++) for (var d = 0; d < 7; d++) {
          var v = s.heatmap[w * 7 + d] || 0;
          var sel = ui.hotDetail && ui.hotDetail.w === w && ui.hotDetail.d === d;
          cells += '<button class="hm-cell ' + hmLevel(v) + (sel ? ' sel' : '') + '" data-act="hmCell" data-w="' + w + '" data-d="' + d + '" aria-label="' + heatDate(w, d) + ' ' + v + ' 个番茄"></button>';
        }
        var detail = '';
        if (ui.hotDetail) {
          var hd = ui.hotDetail;
          detail = '<div class="hm-detail">' + heatDate(hd.w, hd.d) + ' · ' + C.WEEKDAY_LABELS[hd.d] + '：' + hd.v + ' 个番茄' + (hd.v >= 7 ? ' · 目标已达成' : '') + '</div>';
        }
        return '<div class="stat-grid">' + cards + '</div>' +
          '<div class="sec-title"><span>近 12 周热力图</span><small>原型演示数据</small></div>' +
          '<div class="hm-wrap"><div class="heatmap">' + cells + '</div>' +
          '<div class="hm-legend">少 <i style="background:var(--line)"></i><i style="background:rgba(var(--accent-rgb),.28)"></i><i style="background:rgba(var(--accent-rgb),.48)"></i><i style="background:rgba(var(--accent-rgb),.72)"></i><i style="background:var(--accent)"></i> 多</div>' +
          detail + '</div>';
      }
      if (ui.statsTab === 'trend') {
        var range = s.trendRange, vals = range === 'week' ? s.weekBars : s.monthBars;
        var labels = range === 'week' ? ['周一', '周二', '周三', '周四', '周五', '周六', '周日'] : vals.map(function (_, i) { return (i === 0 || (i + 1) % 5 === 0) ? String(i + 1) : ''; });
        var max = Math.max.apply(null, vals.concat([1]));
        var bars = vals.map(function (v, i) {
          var on = ui.barDetail && ui.barDetail.i === i && ui.barDetail.range === range;
          var h = Math.max(0, v / max * 100);
          var lbl = range === 'week' ? labels[i] : ('12月' + (i + 1) + '日');
          return '<button class="bar-col" data-act="barCol" data-i="' + i + '" data-range="' + range + '">' +
            (v ? '<span class="bar-val">' + v + '</span>' : '') +
            '<span class="bar ' + (on ? 'on' : '') + '" style="height:' + h + '%"></span></button>';
        }).join('');
        var total = vals.reduce(function (a, b) { return a + b; }, 0);
        var detail = '';
        if (ui.barDetail) {
          var bd = ui.barDetail;
          detail = '<div class="bar-detail">' + (bd.range === 'week' ? '周' + ['一', '二', '三', '四', '五', '六', '日'][bd.i] : '12月' + (bd.i + 1) + '日') + '：' + bd.val + ' 个番茄 · 专注约 ' + C.fmtDurCN(bd.val * 25) + '（原型演示数据）</div>';
        }
        return '<div class="range-row"><div class="seg"><button class="seg-btn ' + (range === 'week' ? 'on' : '') + '" data-act="trendRange" data-val="week">本周</button><button class="seg-btn ' + (range === 'month' ? 'on' : '') + '" data-act="trendRange" data-val="month">本月</button></div>' +
          '<span class="eyebrow" style="letter-spacing:0">单位：个番茄</span></div>' +
          '<div class="bars">' + bars + '</div>' +
          '<div class="bar-labels">' + labels.map(function (l) { return '<span>' + l + '</span>'; }).join('') + '</div>' +
          '<div class="sum-line">共 ' + total + ' 个番茄 · 专注约 ' + C.fmtDurCN(total * 25) + '</div>' + detail;
      }
      if (ui.statsTab === 'task') {
        var tr = s.taskRange;
        var rows = s.tasks.filter(function (t) { return !t.deleted; }).map(function (t) {
          var f = tr === 'all' ? 1 : (tr === 'month' ? 0.55 : 0.25);
          var p = Math.max(0, Math.round((t.pomodoros || 0) * f));
          var per = t.timer ? t.timer.focusMin : s.settings.focusMin;
          return { name: t.name, color: t.color, p: p, min: p * per, last: t.last || '—', deleted: false };
        });
        rows.push({ name: '旧版笔记整理', color: null, p: tr === 'week' ? 1 : 3, min: tr === 'week' ? 25 : 75, last: '12月18日', deleted: true });
        rows.sort(function (a, b) { return b.p - a.p; });
        var list = rows.map(function (r) {
          return '<div class="sum-item"><span class="dot" style="background:' + (r.color || 'var(--line-strong)') + '"></span>' +
            '<div class="sum-main"><div class="sum-name">' + esc(r.name) + (r.deleted ? '<span class="tag-mini">已删除</span>' : '') + '</div>' +
            '<div class="sum-sub">最近专注 ' + r.last + '</div></div>' +
            '<div class="sum-num"><b>' + r.p + ' 个</b><span>' + C.fmtDurCN(r.min) + '</span></div></div>';
        }).join('');
        return '<div class="range-row"><div class="seg">' + [['week', '本周'], ['month', '本月'], ['all', '全部']].map(function (x) {
          return '<button class="seg-btn ' + (tr === x[0] ? 'on' : '') + '" data-act="taskRange" data-val="' + x[0] + '">' + x[1] + '</button>';
        }).join('') + '</div><span class="eyebrow" style="letter-spacing:0">按番茄数排序</span></div>' +
          '<div class="sum-list">' + list + '</div>';
      }
      if (ui.statsTab === 'history') {
        if (!s.history.length) return '<div class="quiet-box">暂无历史记录。完成的专注与中途放弃的番茄都会出现在这里。</div>';
        var groups = [], map = {};
        s.history.forEach(function (h) {
          if (!map[h.date]) { map[h.date] = { date: h.date, items: [] }; groups.push(map[h.date]); }
          map[h.date].items.push(h);
        });
        var html = '<div class="hist-hint">长按单条记录可删除，删除后统计与图表同步重算</div>';
        html += groups.map(function (g) {
          return '<div class="hist-group"><div class="hist-date"><span>' + dateLabel(g.date) + '</span><span>' + g.items.filter(function (x) { return x.status === 'completed'; }).length + ' 个番茄</span></div>' +
            g.items.map(function (h) {
              return '<div class="hist-item" data-hist="' + h.id + '">' +
                '<span class="dot" style="background:' + (h.color || 'var(--line-strong)') + '"></span>' +
                '<div class="hist-main"><div class="hist-name">' + esc(h.taskName) + '</div>' +
                '<div class="hist-sub">' + h.start + '–' + h.end + ' · ' + h.minutes + ' 分钟' + (h.status === 'abandoned' ? '（计划 ' + (h.plannedMin || h.minutes) + ' 分钟）' : '') + '</div></div>' +
                '<div class="hist-side"><span class="hist-tag ' + (h.status === 'abandoned' ? 'abandoned' : '') + '">' + (h.status === 'completed' ? '完成' : '放弃') + '</span>' +
                (h.leaveCount ? '<span class="hist-leave">离开 ' + h.leaveCount + ' 次</span>' : '') + '</div></div>';
            }).join('') + '</div>';
        }).join('');
        return html;
      }
      return '';
    }

    /* ---------- 设置 ---------- */
    function switchHtml(key, on, scope) {
      return '<button class="switch ' + (on ? 'on' : '') + '" role="switch" aria-checked="' + (!!on) + '" data-act="toggleSwitch" data-scope="' + (scope || 'settings') + '" data-key="' + key + '"><i></i></button>';
    }
    function stepperHtml(scope, key, val, min, max) {
      return '<div class="stepper">' +
        '<button class="step-btn" data-act="step" data-scope="' + scope + '" data-key="' + key + '" data-d="-1" ' + (+val <= min ? 'disabled' : '') + ' aria-label="减少">−</button>' +
        '<span class="step-val">' + val + '</span>' +
        '<button class="step-btn" data-act="step" data-scope="' + scope + '" data-key="' + key + '" data-d="1" ' + (+val >= max ? 'disabled' : '') + ' aria-label="增加">+</button>' +
        '</div>';
    }
    function segHtml(act, key, val, options, cls) {
      return '<div class="seg ' + (cls || '') + '">' + options.map(function (o) {
        return '<button class="seg-btn ' + (val === o[0] ? 'on' : '') + '" data-act="' + act + '" data-key="' + key + '" data-val="' + o[0] + '">' + o[1] + '</button>';
      }).join('') + '</div>';
    }
    function rowStepper(title, scope, key, val, min, max, desc) {
      return '<div class="row"><div class="row-main"><div class="row-title">' + title + '</div>' + (desc ? '<div class="row-desc">' + desc + '</div>' : '') + '</div><div class="row-side">' + stepperHtml(scope, key, val, min, max) + '</div></div>';
    }
    function rowSwitch(title, key, on, desc, scope) {
      return '<div class="row"><div class="row-main"><div class="row-title">' + title + '</div>' + (desc ? '<div class="row-desc">' + desc + '</div>' : '') + '</div><div class="row-side">' + switchHtml(key, on, scope) + '</div></div>';
    }
    function rowLink(title, act, valText, desc, extra) {
      return '<button class="row clickable ' + (extra || '') + '" data-act="' + act + '"><div class="row-main"><div class="row-title">' + title + '</div>' + (desc ? '<div class="row-desc">' + desc + '</div>' : '') + '</div><div class="row-side"><span>' + valText + '</span>' + ic('chevR', 15, 1.8) + '</div></button>';
    }
    function settingsHtml() {
      var s = app.state, st = s.settings;
      var permsOk = C.PERM_DEFS.filter(function (p) { return s.permissions[p.key]; }).length;
      var allowVal = s.allowList.length ? s.allowList.length + ' 个应用' : '仅强制放行';
      var restrictVal = s.restrictList.length ? s.restrictList.length + ' 个应用' : '未选择';
      var restrictRow = st.listMode === 'blacklist'
        ? rowLink('限制名单', 'openApps', restrictVal, s.restrictList.length ? '仅拦截名单内应用，其他放行' : '限制名单为空，当前不会拦截任何应用', '')
        : rowLink('放行名单', 'openApps', allowVal, '名单内应用不被拦截；电话、短信、闹钟、输入法始终放行');

      var html = '';
      html += '<div class="set-group"><div class="set-title">计时</div><div class="set-card">' +
        rowStepper('专注时长', 'settings', 'focusMin', st.focusMin, 1, 180, '全局默认模板，单位分钟') +
        rowStepper('短休时长', 'settings', 'shortMin', st.shortMin, 1, 60) +
        rowStepper('长休时长', 'settings', 'longMin', st.longMin, 1, 120) +
        rowStepper('长休间隔', 'settings', 'longEvery', st.longEvery, 2, 8, '每完成 N 个专注进入一次长休') +
        rowSwitch('自动开始下一段', 'autoStart', st.autoStart, '专注结束自动开始休息，休息结束自动开始下一个番茄') +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">提醒</div><div class="set-card">' +
        rowLink('结束提示音', 'openOptionAlert', st.alertSound, '选中即试听；走系统闹钟音频流，只播一遍') +
        rowSwitch('震动', 'vibrate', st.vibrate, '两短一长') +
        rowSwitch('全屏提醒', 'fullscreen', st.fullscreen, '锁屏或其他应用上弹出结束页') +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">专注显示</div><div class="set-card">' +
        rowSwitch('专注时保持常亮', 'keepOn', st.keepOn, '关闭后专注页跟随系统息屏') +
        '<div class="row"><div class="row-main"><div class="row-title">时钟样式</div></div><div class="row-side">' +
        segHtml('setSeg', 'clockStyle', s.clockStyle, [['ring', '圆环 + 数字'], ['minimal', '纯数字极简']]) + '</div></div>' +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">环境音</div><div class="set-card">' +
        rowLink('休息音轨', 'openOptionRest', st.restSound, '休息段默认静音，可改为单条音轨或组合') +
        '<div class="row"><div class="row-main"><div class="row-title">默认音量</div><div class="row-desc">新加入音轨的初始音量</div></div><div class="row-side" style="width:128px">' +
        '<input class="track-slider" type="range" min="0" max="100" value="' + st.defaultVol + '" style="--v:' + st.defaultVol + '%" data-slider="setting" data-id="defaultVol" aria-label="默认音量">' +
        '<span class="track-vol" id="defaultVolLabel">' + st.defaultVol + '%</span></div></div>' +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">应用封锁</div><div class="set-card">' +
        rowSwitch('专注时封锁其他 App', 'blockOn', st.blockOn, permsOk < 7 ? '权限检查：' + permsOk + '/7 已授权，缺少的权限会影响封锁生效' : '权限齐全，专注中拦截非放行应用') +
        '<div class="row"><div class="row-main"><div class="row-title">名单模式</div></div><div class="row-side">' +
        segHtml('setSeg', 'listMode', st.listMode, [['whitelist', '白名单'], ['blacklist', '黑名单']]) + '</div></div>' +
        restrictRow +
        rowSwitch('严格模式', 'strict', st.strict, '专注页隐藏暂停；放弃需长按 3 秒确认') +
        rowLink('权限检查', 'openPerms', permsOk + '/7 已授权', '通知、悬浮窗、使用情况访问与 HyperOS 后台设置') +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">统计与目标</div><div class="set-card">' +
        rowSwitch('每日目标', 'goalOn', st.goalOn, '首页与统计显示今日进度') +
        rowStepper('每日目标值', 'settings', 'goal', st.goal, 1, 24, '完成多少个番茄算达成') +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">外观</div><div class="set-card">' +
        '<div class="row"><div class="row-main"><div class="row-title">主题</div></div><div class="row-side">' +
        segHtml('setTheme', 'theme', s.theme, [['light', '浅色'], ['dark', '深色'], ['auto', '跟随系统']]) + '</div></div>' +
        '<div class="row" style="flex-direction:column;align-items:stretch;gap:8px"><div style="display:flex;justify-content:space-between;align-items:center"><div class="row-title">主色</div><span class="row-desc" style="margin:0">' + esc(s.accentName) + ' · ' + s.accent.toUpperCase() + '</span></div>' +
        '<div class="color-row">' + C.COLORS.map(function (c) {
          return '<button class="swatch ' + (s.accent.toUpperCase() === c.hex.toUpperCase() ? 'on' : '') + '" style="background:' + c.hex + '" data-act="setAccent" data-hex="' + c.hex + '" data-name="' + c.name + '" aria-label="' + c.name + '"></button>';
        }).join('') +
        '<label class="color-pick" aria-label="自定义主色">' + ic('plus', 14, 1.8) + '<input type="color" id="customAccent" value="' + s.accent + '"></label></div>' +
        '<div class="mini-note">自定义主色会自动保证与背景的对比度不低于 3:1。</div></div>' +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">数据</div><div class="set-card">' +
        rowLink('导出 JSON', 'exportJson', '全量备份', '任务、组合、设置、历史与名单') +
        rowLink('导出 CSV', 'exportCsv', '仅历史', 'UTF-8 带 BOM，可用 Excel 打开') +
        rowLink('导入 JSON', 'importJson', '全量覆盖', '专注或休息进行中不可用') +
        rowLink('清空全部历史记录', 'clearHistory', '', '不影响任务、组合、设置与名单', 'row-danger') +
        '</div></div>';

      html += '<div class="set-group"><div class="set-title">关于</div><div class="set-card">' +
        '<div class="row"><div class="row-main"><div class="row-title">版本</div></div><div class="row-side"><span>1.1.0 · 原型</span></div></div>' +
        rowLink('权限说明', 'openAboutPerms', '', '7 项权限用途与不拦截的系统行为') +
        '</div></div>';

      return html;
    }

    /* ---------- 弹层 ---------- */
    function sheetFrame(title, body, foot, extraCls) {
      return '<div class="scrim" data-act="scrimClose"><div class="sheet ' + (extraCls || '') + '" role="dialog" aria-label="' + esc(title) + '">' +
        '<div class="sheet-handle"></div>' +
        '<div class="sheet-head"><h3 class="sheet-title">' + title + '</h3><button class="icon-btn" data-act="closeSheet" aria-label="关闭">' + ic('close', 18, 1.8) + '</button></div>' +
        '<div class="sheet-body">' + body + '</div>' +
        (foot ? '<div class="sheet-foot">' + foot + '</div>' : '') + '</div></div>';
    }
    function confirmHtml() {
      var c = ui.confirm;
      return '<div class="scrim center" data-act="scrimClose"><div class="modal" role="alertdialog" aria-label="' + esc(c.title) + '">' +
        '<h3 class="modal-title">' + esc(c.title) + '</h3>' +
        '<p class="modal-desc">' + esc(c.desc || '') + '</p>' +
        '<div class="modal-actions"><button class="btn" data-act="closeConfirm">' + esc(c.cancelLabel || '取消') + '</button>' +
        '<button class="btn ' + (c.danger ? 'btn-danger' : 'btn-primary') + '" data-act="confirmOk">' + esc(c.okLabel || '确认') + '</button></div></div></div>';
    }
    function pickerBody() {
      var s = app.state;
      var active = s.tasks.filter(function (t) { return !t.deleted && !t.archived; });
      var recent = active.filter(function (t) { return t.last; }).slice(0, 3);
      function row(t) {
        return '<button class="pick-row" data-act="selectTask" data-id="' + t.id + '">' +
          '<span class="dot" style="background:' + (t.color || 'var(--line-strong)') + '"></span>' +
          '<div class="pick-main"><div class="pick-name">' + esc(t.name) + '</div>' +
          (t.note ? '<div class="pick-note">' + esc(t.note) + '</div>' : '<div class="pick-sub">' + esc(taskSubtitle(t)) + '</div>') + '</div>' +
          (t.timer ? '<span class="tag-mini">' + t.timer.focusMin + ' 分钟</span>' : '<span class="tag-mini">跟随全局</span>') +
          '</button>';
      }
      return '<div class="search-box">' + ic('search', 16, 1.7) + '<input id="pickSearch" placeholder="搜索常用任务" autocomplete="off"></div>' +
        '<div class="sheet-sec-title" style="margin-top:2px">最近使用</div>' +
        (recent.length ? recent.map(row).join('') : '<div class="empty-hint" style="padding:10px 0;text-align:left">暂无最近使用的任务</div>') +
        '<div class="sheet-sec-title">全部任务</div>' +
        (active.length ? active.map(row).join('') : '<div class="empty-hint" style="padding:10px 0;text-align:left">还没有保存的任务</div>');
    }
    function customBody() {
      var m = parseInt(ui.form.customMin, 10);
      if (!isFinite(m)) m = app.state.config.focusMin;
      return '<div class="custom-wrap">' +
        '<button class="custom-step" data-act="customDelta" data-d="-1">−</button>' +
        '<div style="text-align:center"><div class="custom-val" id="customVal">' + m + '</div><div class="eyebrow" style="margin-top:6px">分钟</div></div>' +
        '<button class="custom-step" data-act="customDelta" data-d="1">+</button></div>' +
        '<div class="form-row"><label class="form-label" for="customInput">直接输入（1–180 分钟）</label>' +
        '<input id="customInput" class="text-input" type="number" inputmode="numeric" min="1" max="180" value="' + m + '" data-model="customMin"></div>' +
        '<p class="sheet-sub" style="margin-bottom:0">仅修改本次专注的时长，不改全局默认与任务默认。</p>';
    }
    function configBody() {
      var c = app.state.config;
      return '<p class="sheet-sub">仅对本次专注生效，不改全局默认与任务默认。</p>' +
        rowStepper('专注时长', 'config', 'focusMin', c.focusMin, 1, 180, '分钟') +
        rowStepper('短休时长', 'config', 'shortMin', c.shortMin, 1, 60, '分钟') +
        rowStepper('长休时长', 'config', 'longMin', c.longMin, 1, 120, '分钟') +
        rowStepper('长休间隔', 'config', 'longEvery', c.longEvery, 2, 8, '每完成 N 个专注进入长休') +
        '<div class="row" style="padding-left:0;padding-right:0"><div class="row-main"><div class="row-title">自动开始下一段</div><div class="row-desc">专注结束自动开始休息，休息结束自动开始下一个番茄</div></div><div class="row-side">' + switchHtml('autoStart', !!c.autoStart, 'config') + '</div></div>';
    }
    function soundBody() {
      var s = app.state;
      var sel = s.home.tracks;
      var rows = sel.length
        ? '<div class="track-list">' + trackRowsHtml(sel, { scope: 'home', removeAct: 'removeTrack' }) + '</div>'
        : '<div class="quiet-box" style="margin-bottom:4px">还没有选择环境音。点下面任意音效加入，最多同时 3 条；点「▶」可试听。</div>';
      var grid = C.SOUNDS.map(function (x) {
        var on = !!sel.find(function (t) { return t.id === x.id; });
        var playing = ui.previewId === x.id;
        return '<div class="sound-cell ' + (on ? 'on' : '') + '">' +
          '<button class="sc-main" data-act="toggleSound" data-id="' + x.id + '">' + soundIcon(x.id, 22) + '<span class="sc-name">' + x.name + '</span></button>' +
          '<button class="sound-prev" data-act="previewSound" data-id="' + x.id + '" aria-label="试听' + x.name + '">' + ic(playing ? 'pause' : 'play', 11, 0) + '</button>' +
          '</div>';
      }).join('');
      var combos = s.combos.length
        ? '<div class="combo-row">' + s.combos.map(function (c) {
          return '<span class="combo-chip"><button class="combo-apply" data-act="applyCombo" data-name="' + esc(c.name) + '">' + esc(c.name) + ' · ' + c.tracks.length + ' 轨</button>' +
            '<button class="combo-del" data-act="deleteCombo" data-name="' + esc(c.name) + '" aria-label="删除组合">' + ic('close', 12, 1.8) + '</button></span>';
        }).join('') + '</div>'
        : '<div class="empty-hint" style="padding:8px 0;text-align:left">还没有组合。选好音轨后点下方「保存为组合」。</div>';
      return '<div class="sheet-sec-title" style="margin-top:0">已选音轨（' + sel.length + '/3）</div>' + rows +
        '<div class="sheet-sec-title">音效库 · 12 种离线循环</div><div class="sound-grid">' + grid + '</div>' +
        '<div class="sheet-sec-title">我的组合（' + s.combos.length + '/8）</div>' + combos;
    }
    function saveTaskBody() {
      var f = ui.form;
      var name = (f.saveName || '').trim();
      var existing = app.state.tasks.find(function (t) { return !t.deleted && t.name === name; });
      return (existing ? '<div class="hint-box">已存在同名任务「' + esc(existing.name) + '」。保存将更新它的默认计时配置与默认环境音。</div>' : '') +
        '<div class="form-row"><label class="form-label" for="saveName">任务名称</label><input id="saveName" class="text-input" maxlength="20" placeholder="≤20 字" value="' + esc(f.saveName || '') + '" data-model="saveName" autocomplete="off"></div>' +
        '<div class="form-row"><span class="form-label">色标（可选）</span><div class="swatches">' +
        '<button class="swatch none ' + (!f.color ? 'on' : '') + '" data-act="setFormColor" data-hex="">无</button>' +
        C.TASK_COLORS.map(function (hex) {
          return '<button class="swatch ' + (f.color === hex ? 'on' : '') + '" style="background:' + hex + '" data-act="setFormColor" data-hex="' + hex + '" aria-label="色标"></button>';
        }).join('') + '</div></div>' +
        '<div class="form-row"><label class="form-label" for="saveNote">备注（可选，≤100 字）</label><textarea id="saveNote" class="textarea" maxlength="100" data-model="saveNote">' + esc(f.saveNote || '') + '</textarea></div>' +
        '<div class="form-row"><span class="form-label">同时保存为任务默认</span>' +
        '<button class="check-row" data-act="toggleFormCheck" data-key="saveTimer"><span class="cbox ' + (f.saveTimer ? 'on' : '') + '">' + ic('check', 13, 2.4) + '</span>当前计时配置（专注 ' + app.state.config.focusMin + ' 分钟等）</button>' +
        '<button class="check-row" data-act="toggleFormCheck" data-key="saveTracks"><span class="cbox ' + (f.saveTracks ? 'on' : '') + '">' + ic('check', 13, 2.4) + '</span>当前环境音（' + tracksShort(app.state.home.tracks) + '）</button></div>';
    }
    function taskActionsBody() {
      var t = app.state.tasks.find(function (x) { return x.id === ui.data.id; });
      if (!t) return '';
      return '<div class="quiet-box"><div style="font-weight:600;color:var(--ink);margin-bottom:3px">' + esc(t.name) + '</div>' + esc(taskSubtitle(t)) + (t.note ? '<br>' + esc(t.note) : '') + '</div>' +
        '<div class="action-list">' +
        '<button class="btn btn-primary" data-act="startTask" data-id="' + t.id + '">开始专注</button>' +
        '<button class="btn" data-act="editTask" data-id="' + t.id + '">' + ic('edit', 15, 1.8) + ' 编辑</button>' +
        '<button class="btn" data-act="archiveTask" data-id="' + t.id + '">' + ic('archive', 15, 1.8) + ' ' + (t.archived ? '恢复使用' : '归档') + '</button>' +
        '<button class="btn btn-danger" data-act="deleteTask" data-id="' + t.id + '">' + ic('trash', 15, 1.8) + ' 删除</button>' +
        '</div>';
    }
    function taskEditBody() {
      var f = ui.form;
      return '<div class="form-row"><label class="form-label" for="teName">任务名称</label><input id="teName" class="text-input" maxlength="20" placeholder="≤20 字" value="' + esc(f.name || '') + '" data-model="name" autocomplete="off"></div>' +
        '<div class="form-row"><span class="form-label">色标（可选）</span><div class="swatches">' +
        '<button class="swatch none ' + (!f.color ? 'on' : '') + '" data-act="toggleFormColor" data-hex="">无</button>' +
        C.TASK_COLORS.map(function (hex) {
          return '<button class="swatch ' + (f.color === hex ? 'on' : '') + '" style="background:' + hex + '" data-act="toggleFormColor" data-hex="' + hex + '"></button>';
        }).join('') + '</div></div>' +
        '<div class="form-row"><label class="form-label" for="teNote">备注（可选，≤100 字）</label><textarea id="teNote" class="textarea" maxlength="100" data-model="note">' + esc(f.note || '') + '</textarea></div>' +
        '<div class="form-row"><button class="check-row" data-act="toggleFormCheck" data-key="customTimer"><span class="cbox ' + (f.customTimer ? 'on' : '') + '">' + ic('check', 13, 2.4) + '</span>为此任务单独设置计时</button>' +
        (f.customTimer ? '<div style="margin-top:4px">' +
          rowStepper('专注时长', 'taskform', 'focusMin', f.focusMin, 1, 180, '分钟') +
          rowStepper('短休时长', 'taskform', 'shortMin', f.shortMin, 1, 60, '分钟') +
          rowStepper('长休时长', 'taskform', 'longMin', f.longMin, 1, 120, '分钟') +
          rowStepper('长休间隔', 'taskform', 'longEvery', f.longEvery, 2, 8, '轮') +
          '</div>' : '<div class="mini-note">关闭时跟随全局默认模板（专注 ' + app.state.settings.focusMin + ' 分钟）。</div>') +
        '</div>' +
        '<div class="form-row"><button class="check-row" data-act="toggleFormCheck" data-key="useHomeTracks"><span class="cbox ' + (f.useHomeTracks ? 'on' : '') + '">' + ic('check', 13, 2.4) + '</span>把当前首页混音存为默认环境音</button><div class="mini-note">当前首页混音：' + esc(tracksText(app.state.home.tracks)) + '</div></div>';
    }
    function quickEnvBody() {
      var s = app.state, ses = s.session;
      if (!ses) return '';
      if (ses.phase === 'focus') {
        var sel = ses.tracks;
        var rows = sel.length
          ? '<div class="track-list">' + trackRowsHtml(sel, { scope: 'quick', removeAct: 'qRemove' }) + '</div>'
          : '<div class="quiet-box">当前静音。可从下方组合切换，或收起后继续静音专注。</div>';
        var combos = s.combos.map(function (c) {
          return '<button class="combo-apply" style="border:1px solid var(--line-strong);border-radius:20px;height:34px;padding:0 13px" data-act="qCombo" data-name="' + esc(c.name) + '">' + esc(c.name) + ' · ' + c.tracks.length + ' 轨</button>';
        }).join(' ');
        return '<div class="sheet-sec-title" style="margin-top:0">本次专注的环境音（' + sel.length + '/3）</div>' + rows +
          (s.combos.length ? '<div class="sheet-sec-title">一键切换组合</div><div class="combo-row">' + combos + '</div>' : '');
      }
      var opts = ['无（静音）', '雨声', '森林鸟鸣', '雨夜书房'];
      var cur = s.settings.restSound;
      return '<p class="sheet-sub">休息音轨跟随设置「' + esc(cur) + '」，这里只修改本次休息。</p>' +
        opts.map(function (o) {
          var isCur = (ses.restTracks && ses.restTracks.length ? true : false) && false;
          return '<button class="option-row" data-act="qRest" data-val="' + esc(o) + '"><span>' + esc(o) + '</span>' + (o === cur ? '<span class="hist-tag">默认</span>' : '') + '</button>';
        }).join('');
    }
    function optionBody() {
      var cfg = ui.optionCfg || { title: '', options: [], current: '' };
      return cfg.options.map(function (o) {
        return '<button class="option-row ' + (o === cfg.current ? 'on' : '') + '" data-act="pickOption" data-val="' + esc(o) + '"><span>' + esc(o) + '</span><span class="check">' + ic('check', 16, 2) + '</span></button>';
      }).join('');
    }
    function appsBody() {
      var list = ui.data.list || 'allowList';
      var s = app.state, arr = s[list];
      var isBlack = list === 'restrictList';
      var body = '';
      if (isBlack && !arr.length) body += '<div class="hint-box">限制名单为空，当前不会拦截任何应用。勾选需要拦截的 App。</div>';
      if (!isBlack) body += '<div class="sheet-sub">勾选专注中允许使用的应用。电话、短信、闹钟、输入法与番茄钟始终放行。</div>';
      body += C.APPS.map(function (name) {
        var on = arr.indexOf(name) >= 0;
        return '<div class="app-row"><span>' + name + '</span><button class="cbox ' + (on ? 'on' : '') + '" data-act="toggleApp" data-name="' + name + '">' + ic('check', 13, 2.4) + '</button></div>';
      }).join('');
      return body;
    }
    function permsBody() {
      var perms = app.state.permissions, lastGroup = '', out = '';
      out += '<p class="sheet-sub">权限可以随时补齐。缺少悬浮窗或使用情况访问时封锁不可用，其余功能照常。</p>';
      C.PERM_DEFS.forEach(function (p) {
        if (p.group !== lastGroup) { out += '<div class="perm-group-title">' + p.group + '</div>'; lastGroup = p.group; }
        var ok = !!perms[p.key];
        out += '<div class="perm-item"><div class="pi-main"><div class="pi-name">' + p.name + '</div><div class="pi-desc">' + p.desc + '</div></div>' +
          '<button class="perm-grant ' + (ok ? 'done' : '') + '" data-act="grantPerm" data-key="' + p.key + '">' + (ok ? '已授权' : '去设置') + '</button></div>';
      });
      out += '<button class="btn" style="width:100%;margin-top:8px" data-act="reopenOnboard">' + ic('compass', 15, 1.8) + ' 重新查看权限引导</button>';
      return out;
    }
    function permInfoBody() {
      return '<p class="sheet-sub">番茄钟只在本机运行，不联网、不上传。以下说明 7 项权限的用途，以及一个个人工具不尝试拦截的系统行为。</p>' +
        C.PERM_DEFS.map(function (p) { return '<div class="perm-item"><div class="pi-main"><div class="pi-name">' + p.name + '</div><div class="pi-desc">' + p.desc + '</div></div></div>'; }).join('') +
        '<div class="sheet-sec-title">不拦截的系统行为</div>' +
        '<p class="sheet-sub" style="margin-bottom:0">下拉通知栏与快捷面板、关机或重启、进入系统设置撤销权限或强停应用、分屏小窗由系统决定。封锁依靠使用情况访问 + 悬浮窗实现，不做无法解除的硬锁。</p>';
    }
    function sheetHtml() {
      switch (ui.sheet) {
        case 'picker':
          return sheetFrame('选择常用任务', pickerBody(), '');
        case 'custom':
          return sheetFrame('自定义专注时长', customBody(),
            '<button class="btn" data-act="closeSheet">取消</button><button class="btn btn-primary" data-act="customApply">确定</button>');
        case 'config':
          return sheetFrame('本轮计时配置', configBody(),
            '<button class="btn btn-primary" data-act="closeSheet">完成</button>');
        case 'sound':
          return sheetFrame('选择环境音', soundBody(),
            '<button class="btn btn-primary" data-act="askSaveCombo" ' + (!app.state.home.tracks.length ? 'disabled' : '') + '>保存为组合</button>' +
            '<button class="btn" data-act="clearTracks" ' + (!app.state.home.tracks.length ? 'disabled' : '') + '>清空</button>');
        case 'comboSave':
          return sheetFrame('保存混音组合', '<div class="form-row"><label class="form-label" for="comboName">组合名称（≤12 字）</label>' +
            '<input id="comboName" class="text-input" maxlength="12" placeholder="例如：雨夜书房" value="' + esc(ui.form.comboName || '') + '" data-model="comboName" autocomplete="off"></div>' +
            '<div class="quiet-box">包含当前已选音轨：' + esc(tracksText(app.state.home.tracks)) + '</div>',
            '<button class="btn" data-act="openSound">返回</button><button class="btn btn-primary" data-act="saveComboSubmit">保存</button>');
        case 'saveTask':
          return sheetFrame('保存为常用任务', saveTaskBody(),
            '<button class="btn" data-act="closeSheet">取消</button><button class="btn btn-primary" data-act="saveTaskSubmit">' + (function () { var n = (ui.form.saveName || '').trim(); return app.state.tasks.some(function (t) { return !t.deleted && t.name === n; }) ? '更新配置' : '保存'; })() + '</button>');
        case 'taskActions':
          return sheetFrame('任务操作', taskActionsBody(), '');
        case 'taskEdit':
          return sheetFrame(ui.data.taskId ? '编辑任务' : '新建任务', taskEditBody(),
            '<button class="btn" data-act="closeSheet">取消</button><button class="btn btn-primary" data-act="taskEditSubmit">保存</button>');
        case 'quickEnv':
          return sheetFrame('环境音', quickEnvBody(), '<button class="btn btn-primary" data-act="closeSheet">完成</button>');
        case 'option':
          return sheetFrame((ui.optionCfg && ui.optionCfg.title) || '选择', optionBody(), '');
        case 'apps':
          return sheetFrame(ui.data.list === 'restrictList' ? '限制名单（黑名单）' : '放行名单（白名单）', appsBody(), '<button class="btn btn-primary" data-act="closeSheet">完成</button>');
        case 'perms':
          return sheetFrame('权限检查', permsBody(), '<button class="btn btn-primary" data-act="closeSheet">完成</button>');
        case 'permInfo':
          return sheetFrame('权限说明', permInfoBody(), '<button class="btn btn-primary" data-act="closeSheet">知道了</button>');
      }
      return '';
    }

    /* ---------- 动作 ---------- */
    function initSaveForm() {
      var cur = app.state.home.taskName.trim();
      var existing = app.state.tasks.find(function (t) { return !t.deleted && t.name === cur; });
      ui.form = {
        saveName: cur, color: existing ? existing.color : null, saveNote: existing ? (existing.note || '') : '',
        saveTimer: true, saveTracks: app.state.home.tracks.length > 0
      };
    }
    function openTaskEdit(task) {
      closeSheet();
      ui.sheet = 'taskEdit'; ui.data = { taskId: task ? task.id : null };
      var g = app.state.settings;
      ui.form = task ? {
        name: task.name, color: task.color, note: task.note || '',
        customTimer: !!task.timer,
        focusMin: task.timer ? task.timer.focusMin : g.focusMin,
        shortMin: task.timer ? task.timer.shortMin : g.shortMin,
        longMin: task.timer ? task.timer.longMin : g.longMin,
        longEvery: task.timer ? task.timer.longEvery : g.longEvery,
        useHomeTracks: false
      } : {
        name: '', color: null, note: '', customTimer: false,
        focusMin: g.focusMin, shortMin: g.shortMin, longMin: g.longMin, longEvery: g.longEvery,
        useHomeTracks: app.state.home.tracks.length > 0
      };
      render();
    }
    function openModalPerms() { openSheet('perms'); }

    function doAbandon() { app.abandon(); }

    function onAct(act, el) {
      var s = app.state;
      switch (act) {
        case 'goStats': ui.statsTab = 'overview'; app.setTab('stats'); break;
        case 'goSettings': app.setTab('settings'); break;
        case 'goTab': app.setTab(el.dataset.tab); break;
        case 'start': app.startFromHome(); break;
        case 'backToFocus': app.backToFocus(); break;
        case 'openPicker': ui.search = ''; openSheet('picker'); break;
        case 'selectTask': app.selectTask(el.dataset.id); closeSheet(); render(); break;
        case 'openSaveTask': initSaveForm(); openSheet('saveTask'); break;
        case 'setPreset': app.setPreset(+el.dataset.val); break;
        case 'openCustom': ui.form.customMin = s.config.focusMin; openSheet('custom'); break;
        case 'customDelta':
          var cur = parseInt(ui.form.customMin, 10); if (!isFinite(cur)) cur = s.config.focusMin;
          ui.form.customMin = Math.max(1, Math.min(180, cur + (+el.dataset.d) * (cur >= 60 ? 5 : 1)));
          render(); break;
        case 'customApply':
          var cv = parseInt(ui.form.customMin, 10);
          if (!isFinite(cv) || cv < 1 || cv > 180) { say('请输入 1–180 之间的分钟数'); break; }
          app.setCustomFocus(cv); closeSheet(); render(); break;
        case 'openConfig': openSheet('config'); break;
        case 'openSound': openSheet('sound'); break;
        case 'openQuickEnv': openSheet('quickEnv'); break;
        case 'removeTrack': app.removeTrack(el.dataset.id); break;
        case 'toggleSound': {
          var id = el.dataset.id;
          if (s.home.tracks.find(function (t) { return t.id === id; })) app.removeTrack(id); else app.addTrack(id);
          break;
        }
        case 'previewSound': {
          var pid = el.dataset.id;
          if (ui.previewId === pid) { app.audio.stopPreview(); ui.previewId = null; }
          else { ui.previewId = pid; app.audio.preview(pid, s.settings.defaultVol); }
          render(); break;
        }
        case 'applyCombo': app.applyCombo(el.dataset.name); break;
        case 'deleteCombo': {
          var dn = el.dataset.name;
          askConfirm({ title: '删除组合', desc: '删除「' + dn + '」？已将它设为默认环境音的任务不受影响。', okLabel: '删除', danger: true, onOk: function () { app.deleteCombo(dn); } });
          break;
        }
        case 'askSaveCombo': ui.form.comboName = ''; openSheet('comboSave'); break;
        case 'saveComboSubmit': {
          var cn = (ui.form.comboName || '').trim() || '未命名组合';
          var ok = app.saveCombo(cn);
          if (ok) { ui.sheet = 'sound'; ui.data = {}; render(); }
          break;
        }
        case 'clearTracks': app.clearTracks(); break;
        case 'closeSheet': closeSheet(); render(); break;
        case 'pause': app.pauseResume(); break;
        case 'abandon':
          askConfirm({ title: '放弃本次专注？', desc: '本次专注将记为「放弃」，不计入番茄数，但实际专注时长仍会记入统计。', okLabel: '放弃', danger: true, onOk: doAbandon });
          break;
        case 'abandonStrict': say('严格模式：长按 3 秒放弃'); break;
        case 'minimize': app.backToHome(); break;
        case 'returnOverlay': app.returnFromOverlay(); break;
        case 'skipBreak': app.skipBreak(); break;
        case 'pending': app.pendingAction(el.dataset.choice); break;
        case 'onboardNext': ui.onboardStep = 1; render(); break;
        case 'onboardDone': ui.onboardStep = 0; try { localStorage.setItem(KEY, '1'); } catch (e) { } app.completeOnboarding(); break;
        case 'grantPerm': app.grantPerm(el.dataset.key); break;
        case 'reopenOnboard':
          closeSheet(); s.onboardingDone = false; ui.onboardStep = 1; render(); break;
        case 'toggleSwitch': {
          var key = el.dataset.key, scope = el.dataset.scope || 'settings';
          if (scope === 'config') { var p = {}; p[key] = !s.config[key]; app.setConfig(p); }
          else app.setSetting(key, !s.settings[key]);
          break;
        }
        case 'step': {
          var sc = el.dataset.scope, k = el.dataset.key, d = +el.dataset.d;
          if (sc === 'taskform') {
            var r = RANGES[k]; ui.form[k] = Math.max(r[0], Math.min(r[1], (+ui.form[k] || 0) + d)); render();
          } else {
            var r2 = RANGES[k];
            var base = sc === 'config' ? s.config[k] : s.settings[k];
            var nv = Math.max(r2[0], Math.min(r2[1], (+base || 0) + d));
            if (sc === 'config') { var p2 = {}; p2[k] = nv; app.setConfig(p2); }
            else app.setSetting(k, nv);
          }
          break;
        }
        case 'setSeg': {
          var sk = el.dataset.key, sv = el.dataset.val;
          if (sk === 'clockStyle') app.setClockStyle(sv);
          else if (sk === 'listMode') app.setSetting('listMode', sv);
          break;
        }
        case 'setTheme': app.setTheme(el.dataset.val); break;
        case 'setAccent': app.setAccent(el.dataset.hex, el.dataset.name); break;
        case 'openOptionAlert':
          ui.optionCfg = {
            title: '结束提示音', options: ['内置 1', '内置 2', '内置 3', '系统铃声'], current: s.settings.alertSound,
            onPick: function (v) { app.setSetting('alertSound', v); app.audio.beep(); }
          };
          ui.sheet = 'option'; render(); break;
        case 'openOptionRest':
          ui.optionCfg = {
            title: '休息音轨', options: ['无（静音）', '雨声', '森林鸟鸣', '雨夜书房'], current: s.settings.restSound,
            onPick: function (v) { app.setSetting('restSound', v); }
          };
          ui.sheet = 'option'; render(); break;
        case 'pickOption': {
          var fn = ui.optionCfg && ui.optionCfg.onPick; var val = el.dataset.val;
          ui.sheet = null; ui.optionCfg = null;
          if (fn) fn(val);
          render(); break;
        }
        case 'tabFilterPlaceholder': break;
        case 'taskFilter': ui.taskFilter = el.dataset.val; render(); break;
        case 'newTask': openTaskEdit(null); break;
        case 'openTask': openSheet('taskActions', { id: el.dataset.id }); break;
        case 'startTask': closeSheet(); app.startFromTask(el.dataset.id); render(); break;
        case 'editTask': {
          var tid = el.dataset.id; var task = s.tasks.find(function (t) { return t.id === tid; });
          if (task) openTaskEdit(task); break;
        }
        case 'archiveTask': {
          var at = s.tasks.find(function (t) { return t.id === el.dataset.id; });
          if (at) { app.updateTask(at.id, { archived: !at.archived }); closeSheet(); render(); }
          break;
        }
        case 'deleteTask': {
          var dt = s.tasks.find(function (t) { return t.id === el.dataset.id; });
          if (!dt) break;
          askConfirm({
            title: '删除任务「' + dt.name + '」？', desc: '删除后任务将从列表移除，历史记录保留，且不可恢复。', okLabel: '删除', danger: true,
            onOk: function () { app.deleteTask(dt.id); closeSheet(); render(); }
          });
          break;
        }
        case 'toggleFormColor': ui.form.color = el.dataset.hex || null; render(); break;
        case 'toggleFormCheck': { var fk = el.dataset.key; ui.form[fk] = !ui.form[fk]; render(); break; }
        case 'saveTaskSubmit': {
          var name = (ui.form.saveName || '').trim();
          if (!name) { say('请输入任务名称'); break; }
          if (name.length > 20) { say('任务名不能超过 20 字'); break; }
          var existing = s.tasks.find(function (t) { return !t.deleted && t.name === name; });
          var ok = app.saveTask({
            name: name, color: ui.form.color, note: (ui.form.saveNote || '').trim(),
            saveTimer: !!ui.form.saveTimer, saveTracks: !!ui.form.saveTracks, overwrite: !!existing
          });
          if (ok) { say(existing ? '已更新「' + name + '」的常用配置' : '已保存为常用任务'); closeSheet(); render(); }
          break;
        }
        case 'taskEditSubmit': {
          var nm = (ui.form.name || '').trim();
          if (!nm) { say('请输入任务名称'); break; }
          if (nm.length > 20) { say('任务名不能超过 20 字'); break; }
          var dup = s.tasks.find(function (t) { return !t.deleted && t.name === nm && t.id !== ui.data.taskId; });
          if (dup) { say('已存在同名任务'); break; }
          var timer = ui.form.customTimer ? { focusMin: +ui.form.focusMin, shortMin: +ui.form.shortMin, longMin: +ui.form.longMin, longEvery: +ui.form.longEvery } : null;
          var tracks = ui.form.useHomeTracks ? clone(s.home.tracks) : undefined;
          if (ui.data.taskId) {
            var patch = { name: nm, color: ui.form.color, note: (ui.form.note || '').trim(), timer: timer };
            if (tracks !== undefined) patch.tracks = tracks;
            app.updateTask(ui.data.taskId, patch);
          } else {
            app.saveTask({ name: nm, color: ui.form.color, note: (ui.form.note || '').trim(), saveTimer: false, saveTracks: false, overwrite: false });
            var created = s.tasks.find(function (t) { return !t.deleted && t.name === nm; });
            if (created) app.updateTask(created.id, { timer: timer, tracks: tracks || [] });
          }
          closeSheet(); say('任务已保存'); render(); break;
        }
        case 'qRemove': {
          var qid = el.dataset.id, ses = s.session;
          if (ses) {
            ses.tracks = ses.tracks.filter(function (t) { return t.id !== qid; });
            s.home.tracks = s.home.tracks.filter(function (t) { return t.id !== qid; });
            app.audio.play(ses.tracks);
          }
          render(); break;
        }
        case 'qMute': {
          var sesM = s.session; if (sesM) { sesM.tracks = []; s.home.tracks = []; app.audio.stopAll(); }
          render(); break;
        }
        case 'qCombo': {
          var sesC = s.session; if (!sesC) break;
          var cb = s.combos.find(function (c) { return c.name === el.dataset.name; });
          if (cb) {
            sesC.tracks = clone(cb.tracks); s.home.tracks = clone(cb.tracks);
            app.audio.play(sesC.tracks); render();
          }
          break;
        }
        case 'qRest': {
          var sesR = s.session; if (!sesR) break;
          sesR.restTracks = resolveRest(el.dataset.val);
          app.audio.play(sesR.restTracks); render(); break;
        }
        case 'statsTab': ui.statsTab = el.dataset.val; render(); break;
        case 'trendRange': s.trendRange = el.dataset.val; ui.barDetail = null; render(); break;
        case 'taskRange': s.taskRange = el.dataset.val; render(); break;
        case 'hmCell': ui.hotDetail = { w: +el.dataset.w, d: +el.dataset.d, v: s.heatmap[(+el.dataset.w) * 7 + (+el.dataset.d)] || 0 }; render(); break;
        case 'barCol': {
          var range = el.dataset.range, i = +el.dataset.i;
          var vals = range === 'week' ? s.weekBars : s.monthBars;
          ui.barDetail = { i: i, range: range, val: vals[i] };
          render(); break;
        }
        case 'exportJson': say('已导出 番茄钟备份-20261225-1430.json（原型演示）'); break;
        case 'exportCsv': say('已导出 番茄钟历史-20261225-1430.csv（原型演示）'); break;
        case 'importJson':
          if (!app.canImport()) { say('请先结束当前专注'); break; }
          askConfirm({
            title: '导入将覆盖当前数据', desc: '导入将覆盖当前全部任务、设置与历史记录，且不可撤销。', okLabel: '覆盖导入', danger: true,
            onOk: function () { say('已恢复：4 个任务、5 条记录（原型演示）'); }
          });
          break;
        case 'clearHistory':
          if (!app.canImport()) { say('请先结束当前专注'); break; }
          askConfirm({
            title: '清空全部历史记录？', desc: '将删除全部专注记录与统计，不影响任务、环境音组合、设置与名单，且不可恢复。', okLabel: '清空', danger: true,
            onOk: function () { app.clearHistory(); say('历史记录已清空'); }
          });
          break;
        case 'openApps': openSheet('apps', { list: s.settings.listMode === 'blacklist' ? 'restrictList' : 'allowList' }); break;
        case 'toggleApp': app.toggleApp(ui.data.list, el.dataset.name); break;
        case 'openPerms': openModalPerms(); break;
        case 'openAboutPerms': openSheet('permInfo'); break;
        case 'closeConfirm': ui.confirm = null; renderFloats(); break;
        case 'confirmOk': {
          var fn2 = ui.confirm && ui.confirm.onOk;
          ui.confirm = null; renderFloats();
          if (fn2) fn2();
          break;
        }
        case 'scrimClose': break;
      }
    }

    /* ---------- 事件绑定 ---------- */
    function attachRange(inp) {
      if (inp._bound) return; inp._bound = true;
      var scope = inp.dataset.slider, id = inp.dataset.id;
      inp.addEventListener('input', function () {
        var v = +inp.value;
        inp.style.setProperty('--v', v + '%');
        var lbl = document.querySelector('[data-vol-for="' + id + '"]');
        if (lbl) lbl.textContent = v + '%';
        if (scope === 'setting') {
          var dl = document.getElementById('defaultVolLabel'); if (dl) dl.textContent = v + '%';
          return;
        }
        if (scope === 'quick') {
          var hs = app.state.home.tracks.find(function (x) { return x.id === id; }); if (hs) hs.vol = v;
          if (app.state.session) {
            var qs = app.state.session.tracks.find(function (x) { return x.id === id; });
            if (qs) { qs.vol = v; app.audio.setVolume(id, v); }
          }
          return;
        }
        var ht = app.state.home.tracks.find(function (x) { return x.id === id; }); if (ht) ht.vol = v;
      });
      inp.addEventListener('change', function () {
        var v = +inp.value;
        if (scope === 'setting') app.setSetting('defaultVol', v);
        else if (scope === 'quick') render();
        else app.setTrackVol(id, v);
      });
    }
    function attachModel(inp) {
      if (inp._bound) return; inp._bound = true;
      inp.addEventListener('input', function () {
        var k = inp.dataset.model;
        ui.form[k] = inp.value;
        if (k === 'customMin') {
          var el = document.getElementById('customVal');
          if (el) el.textContent = inp.value || '—';
        }
      });
    }
    function bind() {
      var s = app.state;
      var taskInput = document.getElementById('taskInput');
      if (taskInput) {
        taskInput.addEventListener('input', function () { app.setName(taskInput.value); });
      }
      var search = document.getElementById('taskSearch');
      if (search) {
        search.addEventListener('input', function () {
          ui.search = search.value;
          var q = ui.search.trim().toLowerCase();
          var list = document.getElementById('taskList');
          if (!list) return;
          list.querySelectorAll('.task-item').forEach(function (it) {
            var hit = !q || (it.dataset.name || '').indexOf(q) >= 0;
            it.style.display = hit ? '' : 'none';
            it.classList.toggle('searching', !!q);
          });
        });
      }
      /* 滑块与输入 */
      view.querySelectorAll('input[data-slider]').forEach(attachRange);
      view.querySelectorAll('[data-model]').forEach(attachModel);
      var color = document.getElementById('customAccent');
      if (color) {
        color.addEventListener('change', function () { app.setAccent(color.value, '自定义'); });
      }
      /* 严格模式：长按 3 秒放弃 */
      var ab = document.getElementById('abandonBtn');
      if (ab) {
        var abTimer = null;
        function abStart(e) {
          e.preventDefault();
          ab.classList.add('pressing');
          abTimer = setTimeout(function () { ab.classList.remove('pressing'); abTimer = null; app.abandon(); }, 3000);
        }
        function abCancel() { if (abTimer) { clearTimeout(abTimer); abTimer = null; } ab.classList.remove('pressing'); }
        ab.addEventListener('pointerdown', abStart);
        ab.addEventListener('pointerup', abCancel);
        ab.addEventListener('pointerleave', abCancel);
        ab.addEventListener('pointercancel', abCancel);
      }
      /* 历史记录：长按删除 */
      view.querySelectorAll('.hist-item').forEach(function (item) {
        var t = null, fired = false;
        function start(e) {
          fired = false;
          t = setTimeout(function () {
            fired = true; t = null;
            var id = item.dataset.hist;
            askConfirm({
              title: '删除这条记录？', desc: '删除后统计与图表将同步更新，且不可恢复。', okLabel: '删除', danger: true,
              onOk: function () { app.deleteHistory(id); }
            });
          }, 600);
        }
        function cancel() { if (t) { clearTimeout(t); t = null; } }
        item.addEventListener('pointerdown', start);
        item.addEventListener('pointerup', cancel);
        item.addEventListener('pointerleave', cancel);
        item.addEventListener('pointercancel', cancel);
        item.addEventListener('click', function () { if (!fired) say('长按记录可删除'); });
        item.addEventListener('contextmenu', function (e) { e.preventDefault(); });
      });
    }
    function bindFloats() { /* 浮层点击由 phone 上的统一委托处理 */ }
    /* 浮层里的滑块与输入在每次渲染后单独绑定 */
    var _render = render;
    render = function () {
      _render();
      floats.querySelectorAll('input[data-slider]').forEach(attachRange);
      floats.querySelectorAll('[data-model]').forEach(attachModel);
    };

    /* 统一委托 */
    phone.addEventListener('click', function (e) {
      var el = e.target.closest('[data-act]');
      if (!el) return;
      var act = el.dataset.act;
      if (act === 'scrimClose') {
        if (e.target === el) { if (ui.confirm) { ui.confirm = null; renderFloats(); } else { closeSheet(); render(); } }
        return;
      }
      onAct(act, el);
    });
    /* 演示工具 */
    document.querySelectorAll('[data-demo]').forEach(function (b) {
      b.addEventListener('click', function () {
        var d = b.dataset.demo;
        if (d === 'leave') app.simulateLeave();
        else if (d === 'fast') app.fastForward();
        else if (d === 'onboard') { app.state.onboardingDone = false; ui.onboardStep = 1; render(); }
        else if (d === 'reset') { try { localStorage.removeItem(KEY); } catch (e) { } location.reload(); }
      });
    });

    app.subscribe(function (state, reason) {
      if (reason === 'tick') { updateTick(); return; }
      render();
    });
    function updateTick() {
      var s = app.state; if (!s.session) return;
      var ses = s.session;
      var digits = document.getElementById('clockDigits'); if (digits) digits.textContent = C.fmtSec(ses.remainSec);
      var ring = document.getElementById('ringProg');
      if (ring) {
        var frac = Math.max(0, Math.min(1, ses.remainSec / Math.max(1, ses.totalSec)));
        ring.setAttribute('stroke-dashoffset', (RING_C * (1 - frac)).toFixed(1));
      }
      var bar = document.getElementById('focusBar');
      if (bar) bar.style.width = (Math.max(0, Math.min(1, 1 - ses.remainSec / Math.max(1, ses.totalSec))) * 100).toFixed(1) + '%';
      var endAt = document.getElementById('focusEndAt');
      if (endAt && !ses.paused) endAt.textContent = '预计 ' + C.endClock(Math.max(0, ses.remainSec)) + ' 结束';
      var bt = document.getElementById('bannerTime'); if (bt) bt.textContent = C.fmtSec(ses.remainSec);
      if (s.overlay) {
        var ot = document.getElementById('ovTime'); if (ot) ot.textContent = C.fmtSec(ses.remainSec);
        var ol = document.getElementById('ovLeave'); if (ol) ol.textContent = '本次已离开 ' + ses.leaveCount + ' 次';
      }
    }
    window.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') {
        if (ui.confirm) { ui.confirm = null; renderFloats(); }
        else if (ui.sheet) { closeSheet(); render(); }
      }
    });

    render();
  }

  window.PomoUI = { mount: mount };
})();
