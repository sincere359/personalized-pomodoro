/* 番茄钟原型共享逻辑层：状态、计时、环境音合成、模拟数据。仅用于原型演示，不含真实原生能力。 */
(function () {
  'use strict';

  var SOUNDS = [
    { id: 'white', name: '白噪音' }, { id: 'rain', name: '雨声' }, { id: 'thunder', name: '雷雨' },
    { id: 'cafe', name: '咖啡店' }, { id: 'forest', name: '森林鸟鸣' }, { id: 'ocean', name: '海浪' },
    { id: 'stream', name: '溪流' }, { id: 'fire', name: '篝火' }, { id: 'keys', name: '键盘敲击' },
    { id: 'pages', name: '翻书声' }, { id: 'wind', name: '风声' }, { id: 'night', name: '夜晚虫鸣' }
  ];
  var COLORS = [
    { name: '番茄红', hex: '#E5484D' }, { name: '落日橙', hex: '#F26B38' }, { name: '薄荷绿', hex: '#1FA37A' },
    { name: '雾霾蓝', hex: '#4C7DF0' }, { name: '藕粉', hex: '#D4809A' }, { name: '石墨灰', hex: '#5C6675' }
  ];
  var TASK_COLORS = ['#E5484D', '#F26B38', '#1FA37A', '#4C7DF0', '#D4809A', '#5C6675', '#B08968', '#2F3437'];
  var APPS = ['抖音', '哔哩哔哩', '小红书', '微博', '微信', '浏览器', '知乎', '游戏中心'];
  var PERM_DEFS = [
    { key: 'notify', group: '计时提醒', name: '通知', desc: '前台服务常驻通知与结束提醒' },
    { key: 'fullscreen', group: '计时提醒', name: '全屏通知', desc: '在锁屏或其他应用上弹出结束提醒页' },
    { key: 'overlay', group: '应用封锁', name: '显示在其他应用上层', desc: '展示封锁遮罩' },
    { key: 'usage', group: '应用封锁', name: '使用情况访问', desc: '读取当前前台应用，判断是否放行' },
    { key: 'popup', group: 'HyperOS 后台保活', name: '后台弹出界面', desc: '后台弹出遮罩与结束页' },
    { key: 'autostart', group: 'HyperOS 后台保活', name: '自启动', desc: '被清理后恢复前台服务' },
    { key: 'battery', group: 'HyperOS 后台保活', name: '省电策略 → 无限制', desc: '防止计时与封锁被休眠' }
  ];
  var TODAY = '2026-12-25';
  var TODAY_LABEL = '12月25日 周四';
  var WEEKDAY_LABELS = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];

  function pad(n) { return String(n).padStart(2, '0'); }
  function fmtSec(sec) {
    sec = Math.max(0, Math.ceil(sec));
    var h = Math.floor(sec / 3600), m = Math.floor((sec % 3600) / 60), s = sec % 60;
    return h > 0 ? h + ':' + pad(m) + ':' + pad(s) : pad(m) + ':' + pad(s);
  }
  function fmtDurCN(min) {
    min = Math.max(0, Math.round(min));
    if (min < 60) return min + ' 分钟';
    var h = Math.floor(min / 60), m = min % 60;
    return m ? h + ' 小时 ' + m + ' 分' : h + ' 小时';
  }
  function fmtMinSecCN(sec) {
    sec = Math.max(0, Math.round(sec));
    if (sec < 60) return sec + ' 秒';
    var m = Math.floor(sec / 60), s = sec % 60;
    return s ? m + ' 分 ' + s + ' 秒' : m + ' 分';
  }
  function clockStr(d) { return pad(d.getHours()) + ':' + pad(d.getMinutes()); }
  function endClock(remainSec) { var d = new Date(Date.now() + remainSec * 1000); return clockStr(d); }
  function clone(o) { return JSON.parse(JSON.stringify(o)); }
  function soundName(id) { var s = SOUNDS.find(function (x) { return x.id === id; }); return s ? s.name : id; }

  /* ---------- 环境音合成（WebAudio 噪声 + 滤波，仅原型演示用） ---------- */
  var AUDIO_DEFS = {
    white: { type: 'bandpass', freq: 2600, q: 0.25, gain: 0.35 },
    rain: { type: 'bandpass', freq: 2200, q: 0.45, gain: 0.55 },
    thunder: { type: 'lowpass', freq: 180, gain: 0.9 },
    cafe: { type: 'lowpass', freq: 650, gain: 0.6 },
    forest: { type: 'bandpass', freq: 1300, q: 1.1, gain: 0.5 },
    ocean: { type: 'lowpass', freq: 480, gain: 0.7, lfo: 0.13, depth: 0.5 },
    stream: { type: 'bandpass', freq: 1000, q: 0.7, gain: 0.5 },
    fire: { type: 'lowpass', freq: 850, gain: 0.65 },
    keys: { type: 'highpass', freq: 1700, gain: 0.4 },
    pages: { type: 'bandpass', freq: 1700, q: 0.6, gain: 0.4 },
    wind: { type: 'lowpass', freq: 520, gain: 0.65, lfo: 0.09, depth: 0.65 },
    night: { type: 'highpass', freq: 3200, gain: 0.28 }
  };

  function Ambience() {
    this.ctx = null; this.master = null; this.nodes = []; this.previewNode = null; this._buf = null;
  }
  Ambience.prototype.ensure = function () {
    if (this.ctx) { if (this.ctx.state === 'suspended') { try { this.ctx.resume(); } catch (e) { } } return true; }
    var AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return false;
    try {
      this.ctx = new AC();
      this.master = this.ctx.createGain();
      this.master.gain.value = 1;
      this.master.connect(this.ctx.destination);
      return true;
    } catch (e) { return false; }
  };
  Ambience.prototype._buffer = function () {
    if (this._buf) return this._buf;
    var ctx = this.ctx, len = ctx.sampleRate * 2, buf = ctx.createBuffer(1, len, ctx.sampleRate), d = buf.getChannelData(0);
    for (var i = 0; i < len; i++) d[i] = Math.random() * 2 - 1;
    this._buf = buf; return buf;
  };
  Ambience.prototype._make = function (id, vol, target) {
    var def = AUDIO_DEFS[id]; if (!def) return null;
    var ctx = this.ctx;
    var src = ctx.createBufferSource(); src.buffer = this._buffer(); src.loop = true;
    var filter = ctx.createBiquadFilter(); filter.type = def.type; filter.frequency.value = def.freq; filter.Q.value = def.q || 0.7;
    var gain = ctx.createGain(); gain.gain.value = 0.0001;
    src.connect(filter); filter.connect(gain); gain.connect(target);
    src.start();
    var tg = Math.max(0.0001, (vol / 100) * (def.gain || 0.5) * 0.9);
    gain.gain.linearRampToValueAtTime(tg, ctx.currentTime + 0.25);
    var lfo = null, lfoGain = null;
    if (def.lfo) {
      lfo = ctx.createOscillator(); lfo.frequency.value = def.lfo;
      lfoGain = ctx.createGain(); lfoGain.gain.value = tg * (def.depth || 0.4);
      lfo.connect(lfoGain); lfoGain.connect(gain.gain); lfo.start();
    }
    return { src: src, gain: gain, lfo: lfo, lfoGain: lfoGain, id: id, vol: vol, def: def, targetGain: tg };
  };
  Ambience.prototype.play = function (tracks) {
    this.stopAll();
    if (!tracks || !tracks.length) return;
    if (!this.ensure()) return;
    for (var i = 0; i < tracks.length; i++) {
      var n = this._make(tracks[i].id, tracks[i].vol, this.master);
      if (n) this.nodes.push(n);
    }
  };
  Ambience.prototype.setVolume = function (id, vol) {
    for (var i = 0; i < this.nodes.length; i++) {
      var n = this.nodes[i];
      if (n.id !== id) continue;
      var tg = Math.max(0.0001, (vol / 100) * (n.def.gain || 0.5) * 0.9);
      n.vol = vol;
      try {
        var t = this.ctx.currentTime;
        n.gain.gain.cancelScheduledValues(t);
        n.gain.gain.setTargetAtTime(tg, t, 0.08);
        if (n.lfoGain) n.lfoGain.gain.setTargetAtTime(tg * (n.def.depth || 0.4), t, 0.08);
      } catch (e) { }
    }
  };
  Ambience.prototype.stopAll = function () {
    if (!this.ctx) { this.nodes = []; return; }
    var now = this.ctx.currentTime;
    this.nodes.forEach(function (n) {
      try {
        n.gain.gain.cancelScheduledValues(now);
        n.gain.gain.setTargetAtTime(0.0001, now, 0.1);
        n.src.stop(now + 0.6);
        if (n.lfo) n.lfo.stop(now + 0.6);
      } catch (e) { }
    });
    this.nodes = [];
  };
  Ambience.prototype.preview = function (id, vol) {
    this.stopPreview();
    if (!this.ensure()) return;
    var g = this.ctx.createGain(); g.gain.value = 1; g.connect(this.master);
    var n = this._make(id, vol == null ? 60 : vol, g);
    if (n) this.previewNode = { n: n, g: g };
  };
  Ambience.prototype.stopPreview = function () {
    if (!this.previewNode || !this.ctx) return;
    var p = this.previewNode; this.previewNode = null;
    try {
      var now = this.ctx.currentTime;
      p.n.gain.gain.setTargetAtTime(0.0001, now, 0.05);
      p.n.src.stop(now + 0.4);
      if (p.n.lfo) p.n.lfo.stop(now + 0.4);
      setTimeout(function () { try { p.g.disconnect(); } catch (e) { } }, 500);
    } catch (e) { }
  };
  Ambience.prototype.beep = function () {
    if (!this.ensure()) return;
    var ctx = this.ctx, now = ctx.currentTime;
    [880, 1174.66].forEach(function (f, i) {
      try {
        var t = now + i * 0.24;
        var o = ctx.createOscillator(), g = ctx.createGain();
        o.type = 'sine'; o.frequency.value = f;
        g.gain.setValueAtTime(0.0001, t);
        g.gain.exponentialRampToValueAtTime(0.22, t + 0.02);
        g.gain.exponentialRampToValueAtTime(0.0001, t + 0.5);
        o.connect(g); g.connect(ctx.destination); o.start(t); o.stop(t + 0.55);
      } catch (e) { }
    });
    if (navigator.vibrate) { try { navigator.vibrate([180, 90, 180, 90, 420]); } catch (e) { } }
  };

  /* ---------- 初始数据 ---------- */
  function seed() {
    return {
      tasks: [
        { id: 't1', name: '学习 Kotlin 协程', color: '#E5484D', note: '第 4 章 · 结构化并发', timer: { focusMin: 45, shortMin: 10, longMin: 20, longEvery: 4 }, tracks: [{ id: 'rain', vol: 70 }, { id: 'pages', vol: 40 }], archived: false, pomodoros: 12, last: '12月24日', order: 1 },
        { id: 't2', name: '阅读《设计心理学》', color: '#4C7DF0', note: '每天 20 页', timer: null, tracks: [{ id: 'cafe', vol: 55 }], archived: false, pomodoros: 6, last: '12月23日', order: 2 },
        { id: 't3', name: '整理周报', color: '#1FA37A', note: '', timer: null, tracks: [], archived: false, pomodoros: 2, last: '12月22日', order: 3 },
        { id: 't4', name: '背单词', color: '#F26B38', note: '考研核心词 Unit 3', timer: null, tracks: [], archived: true, pomodoros: 18, last: '12月10日', order: 4 }
      ],
      history: [
        { id: 'h1', date: TODAY, start: '09:00', end: '09:25', taskName: '学习 Kotlin 协程', color: '#E5484D', minutes: 25, plannedMin: 25, status: 'completed', leaveCount: 0, leaveSec: 0 },
        { id: 'h2', date: TODAY, start: '10:05', end: '10:50', taskName: '学习 Kotlin 协程', color: '#E5484D', minutes: 45, plannedMin: 45, status: 'completed', leaveCount: 2, leaveSec: 60 },
        { id: 'h3', date: TODAY, start: '14:00', end: '14:25', taskName: '阅读《设计心理学》', color: '#4C7DF0', minutes: 25, plannedMin: 25, status: 'completed', leaveCount: 2, leaveSec: 70 },
        { id: 'h4', date: TODAY, start: '15:10', end: '15:22', taskName: '整理周报', color: '#1FA37A', minutes: 12, plannedMin: 25, status: 'abandoned', leaveCount: 0, leaveSec: 0 },
        { id: 'h5', date: '2026-12-24', start: '20:00', end: '20:45', taskName: '学习 Kotlin 协程', color: '#E5484D', minutes: 45, plannedMin: 45, status: 'completed', leaveCount: 1, leaveSec: 25 }
      ],
      combos: [
        { name: '雨夜书房', tracks: [{ id: 'rain', vol: 70 }, { id: 'pages', vol: 40 }] },
        { name: '咖啡馆午后', tracks: [{ id: 'cafe', vol: 55 }, { id: 'keys', vol: 30 }] }
      ],
      /* 热力图静态演示数据：12 周 × 7 天（周一为行首） */
      heatmap: [0, 2, 5, 3, 0, 4, 6, 1, 2, 4, 7, 3, 0, 2, 5, 3, 2, 6, 4, 1, 0, 3, 4, 8, 5, 2, 0, 1, 3, 5, 4, 6, 7, 2, 0, 2, 4, 3, 5, 8, 6, 1, 0, 3, 5, 4, 2, 7, 3, 0, 1, 4, 6, 5, 3, 8, 4, 5, 2, 0, 1, 3, 5, 4, 6, 7, 3, 5, 4, 3, 6, 4, 2, 0, 3, 5, 3, 4, 5, 2, 4, 3, 6, 5],
      weekBars: [4, 6, 3, 0, 5, 2, 0],
      monthBars: [4, 6, 3, 2, 5, 7, 4, 3, 6, 2, 5, 4, 3, 0, 6, 5, 4, 3, 7, 2, 5, 4, 6, 3, 4, 5, 3, 2, 0, 4, 6]
    };
  }

  function createApp(cfg) {
    cfg = cfg || {};
    var seedData = seed();
    var subs = [];
    var audio = new Ambience();

    var state = {
      onboardingDone: false,
      tab: 'home',
      step: 'home',            /* home | focus | end */
      theme: cfg.theme || 'light',
      accent: cfg.accent || '#E5484D',
      accentName: cfg.accentName || '番茄红',
      clockStyle: cfg.clockStyle || 'ring',
      settings: {
        focusMin: 25, shortMin: 5, longMin: 15, longEvery: 4, autoStart: false,
        alertSound: '内置 1', vibrate: true, fullscreen: true, keepOn: true,
        restSound: '无（静音）', defaultVol: 60,
        blockOn: true, listMode: 'whitelist', strict: false,
        goalOn: true, goal: 8
      },
      config: { focusMin: 25, shortMin: 5, longMin: 15, longEvery: 4, autoStart: false },
      home: { taskName: '', tracks: [], preset: 25, customMin: 25 },
      session: null,
      overlay: false,
      pending: null,
      pendingInfo: null,
      completedInCycle: 0,
      tasks: seedData.tasks,
      history: seedData.history,
      combos: seedData.combos,
      heatmap: seedData.heatmap,
      weekBars: seedData.weekBars,
      monthBars: seedData.monthBars,
      trendRange: 'week',
      taskRange: 'all',
      allowList: [],
      restrictList: [],
      permissions: { notify: true, fullscreen: true, overlay: true, usage: true, popup: false, autostart: true, battery: false },
      notice: null,        /* {text, at} 2 秒轻提示 */
      endTip: null
    };

    function emit(reason, extra) { subs.forEach(function (fn) { try { fn(state, reason || 'change', extra); } catch (e) { console.error(e); } }); }
    function notice(text) { state.notice = { text: text, at: Date.now() }; emit('change'); }
    function todayStats() {
      var done = 0, focusMin = 0, abandoned = 0, leaveCount = 0, leaveSec = 0;
      state.history.forEach(function (h) {
        if (h.date !== TODAY) return;
        if (h.status === 'completed') done++;
        if (h.status === 'abandoned') abandoned++;
        focusMin += h.minutes;
        leaveCount += h.leaveCount || 0;
        leaveSec += h.leaveSec || 0;
      });
      return { done: done, focusMin: focusMin, abandoned: abandoned, leaveCount: leaveCount, leaveSec: leaveSec };
    }
    function activeTask() { return state.tasks.find(function (t) { return !t.deleted && t.name === state.home.taskName; }); }
    function pushHistory(rec) {
      rec.id = 'h' + Date.now() + Math.floor(Math.random() * 1000);
      rec.date = TODAY;
      state.history.unshift(rec);
    }
    function syncAudio() {
      if (state.session && !state.session.paused && !state.overlay) {
        if (state.session.phase === 'focus') audio.play(state.session.tracks);
        else audio.play(state.session.restTracks);
      } else {
        audio.stopAll();
      }
    }

    /* ---------- 计时循环 ---------- */
    var lastMs = null, lastShown = null;
    function tick() {
      var now = performance.now();
      if (lastMs == null) lastMs = now;
      var dt = (now - lastMs) / 1000; lastMs = now;
      if (!state.session) { lastShown = null; return; }
      if (state.overlay) { state.session.leaveSec += dt; }
      if (!state.session.paused) {
        state.session.remainSec -= dt;
        if (state.session.remainSec <= 0) { finishSegment(); return; }
        var shown = Math.ceil(state.session.remainSec);
        if (shown !== lastShown) { lastShown = shown; emit('tick'); }
      }
    }
    var timerId = setInterval(tick, 200);

    function startFocusSession(opts) {
      var task = activeTask();
      if (!task) {
        var order = state.tasks.reduce(function (m, t) { return Math.max(m, t.order || 0); }, 0) + 1;
        task = { id: 't' + Date.now(), name: state.home.taskName, color: null, note: '', timer: null, tracks: [], archived: false, pomodoros: 0, last: '', order: order };
        state.tasks.unshift(task);
      }
      task.last = '今天';
      var every = state.config.longEvery;
      var roundPos = (state.completedInCycle % every) + 1;
      state.session = {
        taskId: task.id, taskName: task.name, color: task.color,
        phase: 'focus', totalSec: state.config.focusMin * 60, remainSec: state.config.focusMin * 60,
        paused: false, roundPos: roundPos, totalRounds: every,
        leaveCount: 0, leaveSec: 0, startedAt: new Date(),
        tracks: clone(state.home.tracks), restTracks: [], plannedMin: state.config.focusMin
      };
      state.step = 'focus'; state.overlay = false; state.pending = null;
      lastMs = null; syncAudio(); emit('change');
    }

    function restTracksFor(phase) {
      var rs = state.settings.restSound;
      if (!rs || rs === '无（静音）') return [];
      var combo = state.combos.find(function (c) { return c.name === rs; });
      if (combo) return clone(combo.tracks);
      var s = SOUNDS.find(function (x) { return x.name === rs; });
      if (s) return [{ id: s.id, vol: state.settings.defaultVol }];
      return [];
    }

    function startBreak(isLong) {
      var mins = isLong ? state.config.longMin : state.config.shortMin;
      var prev = state.pendingInfo || {};
      state.session = {
        taskId: prev.taskId || (activeTask() ? activeTask().id : null),
        taskName: prev.taskName || state.home.taskName,
        color: prev.color || null,
        phase: isLong ? 'long' : 'short', totalSec: mins * 60, remainSec: mins * 60,
        paused: false, roundPos: state.completedInCycle, totalRounds: state.config.longEvery,
        leaveCount: 0, leaveSec: 0, startedAt: new Date(),
        tracks: [], restTracks: restTracksFor(isLong ? 'long' : 'short'), plannedMin: mins
      };
      state.step = 'focus'; state.overlay = false; state.pending = null;
      lastMs = null; syncAudio(); emit('change');
    }

    function finishSegment() {
      var s = state.session; if (!s) return;
      state.overlay = false;
      if (s.phase === 'focus') {
        var end = new Date();
        var actualMin = Math.max(1, Math.round(s.plannedMin));
        pushHistory({
          start: clockStr(s.startedAt), end: clockStr(end),
          taskName: s.taskName, color: s.color, minutes: actualMin, plannedMin: s.plannedMin,
          status: 'completed', leaveCount: s.leaveCount, leaveSec: Math.round(s.leaveSec)
        });
        var task = state.tasks.find(function (t) { return t.id === s.taskId; });
        if (task) { task.pomodoros = (task.pomodoros || 0) + 1; task.last = '今天'; }
        state.completedInCycle++;
        var st = todayStats();
        var goalHit = state.settings.goalOn && st.done >= state.settings.goal && !state._goalCelebrated;
        if (goalHit) state._goalCelebrated = true;
        var isLong = state.completedInCycle % state.config.longEvery === 0;
        state.pendingInfo = {
          taskId: s.taskId, taskName: s.taskName, color: s.color, focusMin: s.plannedMin,
          leaveCount: s.leaveCount, leaveSec: Math.round(s.leaveSec), isLong: isLong,
          goalHit: goalHit, nextFocusMin: state.config.focusMin,
          breakMin: isLong ? state.config.longMin : state.config.shortMin
        };
        state.session = null;
        audio.stopAll(); audio.beep();
        state._lastTask = { taskId: s.taskId, taskName: s.taskName, color: s.color };
        if (state.config.autoStart) {
          state.endTip = isLong ? '已自动开始长休' : '已自动开始短休';
          startBreak(isLong);
        } else {
          state.pending = 'focusDone'; state.step = 'end'; emit('change');
        }
      } else {
        state.session = null; audio.stopAll(); audio.beep();
        if (state.config.autoStart) {
          state.endTip = '已自动开始下一个番茄';
          state.step = 'home'; state.tab = 'home';
          startFocusFromLast();
        } else {
          state.pending = 'breakDone'; state.step = 'end'; emit('change');
        }
      }
    }

    function startFocusFromLast() {
      if (state._lastTask) {
        state.home.taskName = state._lastTask.taskName;
      }
      startFocusSession();
    }

    /* ---------- actions ---------- */
    var app = {
      state: state, audio: audio,
      subscribe: function (fn) { subs.push(fn); return function () { subs = subs.filter(function (f) { return f !== fn; }); }; },
      todayStats: todayStats,
      soundName: soundName,
      destroy: function () { clearInterval(timerId); audio.stopAll(); },

      completeOnboarding: function () { state.onboardingDone = true; emit('change'); },
      grantPerm: function (key) { state.permissions[key] = true; emit('change'); },
      setTab: function (t) { state.tab = t; state.step = 'home'; emit('change'); },

      /* 首页配置 */
      setName: function (v) { state.home.taskName = v; },
      addTrack: function (id) {
        if (state.home.tracks.length >= 3) { notice('最多同时播放 3 种环境音'); return false; }
        if (state.home.tracks.find(function (t) { return t.id === id; })) return false;
        state.home.tracks.push({ id: id, vol: state.settings.defaultVol });
        audio.setVolume(id, state.settings.defaultVol);
        emit('change'); return true;
      },
      removeTrack: function (id) { state.home.tracks = state.home.tracks.filter(function (t) { return t.id !== id; }); emit('change'); },
      setTrackVol: function (id, v) {
        var t = state.home.tracks.find(function (x) { return x.id === id; });
        if (t) t.vol = v;
        if (state.step === 'focus' && state.session) {
          var s = state.session.tracks.find(function (x) { return x.id === id; });
          if (s) { s.vol = v; audio.setVolume(id, v); }
        }
        emit('change');
      },
      clearTracks: function () { state.home.tracks = []; emit('change'); },
      applyCombo: function (name) {
        var c = state.combos.find(function (x) { return x.name === name; });
        if (c) { state.home.tracks = clone(c.tracks); emit('change'); }
      },
      saveCombo: function (name) {
        if (!state.home.tracks.length) { notice('请先选择至少 1 条环境音'); return false; }
        if (state.combos.length >= 8) { notice('最多保存 8 个组合，请先删除一个'); return false; }
        state.combos.push({ name: name.slice(0, 12), tracks: clone(state.home.tracks) });
        emit('change'); return true;
      },
      deleteCombo: function (name) { state.combos = state.combos.filter(function (c) { return c.name !== name; }); emit('change'); },

      selectTask: function (id) {
        var t = state.tasks.find(function (x) { return x.id === id; });
        if (!t) return;
        state.home.taskName = t.name;
        if (t.timer) {
          state.config.focusMin = t.timer.focusMin; state.config.shortMin = t.timer.shortMin;
          state.config.longMin = t.timer.longMin; state.config.longEvery = t.timer.longEvery;
          state.home.preset = [25, 45, 60].indexOf(t.timer.focusMin) >= 0 ? t.timer.focusMin : 'custom';
        }
        if (t.tracks && t.tracks.length) state.home.tracks = clone(t.tracks);
        emit('change');
      },
      setPreset: function (min) {
        state.home.preset = [25, 45, 60].indexOf(min) >= 0 ? min : 'custom';
        state.config.focusMin = min;
        if (min !== 'custom') state.home.customMin = min;
        emit('change');
      },
      setCustomFocus: function (min) {
        min = Math.max(1, Math.min(180, Math.round(min)));
        state.config.focusMin = min; state.home.customMin = min;
        state.home.preset = [25, 45, 60].indexOf(min) >= 0 ? min : 'custom';
        emit('change');
      },
      setConfig: function (patch) { Object.assign(state.config, patch); emit('change'); },
      setHomeField: function (k, v) { state.home[k] = v; },

      /* 任务库 */
      startFromHome: function () {
        var name = (state.home.taskName || '').trim();
        if (!name) { notice('请输入或选择任务名'); return false; }
        state.home.taskName = name;
        startFocusSession(); return true;
      },
      startFromTask: function (id) {
        if (state.session) { notice('当前有正在进行的专注'); return; }
        var t = state.tasks.find(function (x) { return x.id === id; });
        if (!t) return;
        state.home.taskName = t.name;
        var g = state.settings;
        var cfg = t.timer ? clone(t.timer) : { focusMin: g.focusMin, shortMin: g.shortMin, longMin: g.longMin, longEvery: g.longEvery };
        Object.assign(state.config, cfg);
        state.home.preset = [25, 45, 60].indexOf(state.config.focusMin) >= 0 ? state.config.focusMin : 'custom';
        state.home.tracks = clone(t.tracks || []);
        startFocusSession();
      },
      saveTask: function (payload) {
        var name = (payload.name || '').trim();
        if (!name) { notice('请输入任务名称'); return false; }
        if (name.length > 20) { notice('任务名不能超过 20 字'); return false; }
        var exist = state.tasks.find(function (t) { return !t.deleted && t.name === name; });
        if (exist) {
          if (payload.overwrite) {
            if (payload.color !== undefined) exist.color = payload.color;
            if (payload.note !== undefined) exist.note = payload.note;
            if (payload.saveTimer) exist.timer = { focusMin: state.config.focusMin, shortMin: state.config.shortMin, longMin: state.config.longMin, longEvery: state.config.longEvery };
            if (payload.saveTracks) exist.tracks = clone(state.home.tracks);
            exist.archived = false;
            emit('change'); return true;
          }
          notice('已存在同名任务，可改为更新它的配置'); return false;
        }
        var order = state.tasks.reduce(function (m, t) { return Math.max(m, t.order || 0); }, 0) + 1;
        state.tasks.unshift({
          id: 't' + Date.now(), name: name, color: payload.color || null, note: payload.note || '',
          timer: payload.saveTimer ? { focusMin: state.config.focusMin, shortMin: state.config.shortMin, longMin: state.config.longMin, longEvery: state.config.longEvery } : null,
          tracks: payload.saveTracks ? clone(state.home.tracks) : [],
          archived: false, pomodoros: 0, last: '', order: order
        });
        emit('change'); return true;
      },
      updateTask: function (id, patch) {
        var t = state.tasks.find(function (x) { return x.id === id; });
        if (!t) return;
        Object.assign(t, patch); emit('change');
      },
      deleteTask: function (id) {
        var t = state.tasks.find(function (x) { return x.id === id; });
        if (t) { t.deleted = true; emit('change'); }
      },

      /* 会话控制 */
      pauseResume: function () {
        var s = state.session; if (!s) return;
        if (s.phase === 'focus' && state.settings.strict && !s.paused) { notice('严格模式已开启，专注中不可暂停'); return; }
        s.paused = !s.paused; lastMs = null; syncAudio(); emit('change');
      },
      abandon: function () {
        var s = state.session; if (!s || s.phase !== 'focus') return;
        var elapsed = s.totalSec - s.remainSec;
        var mins = Math.max(1, Math.round(elapsed / 60));
        pushHistory({
          start: clockStr(s.startedAt), end: clockStr(new Date()), taskName: s.taskName, color: s.color,
          minutes: elapsed >= 60 ? mins : 1, plannedMin: s.plannedMin, status: 'abandoned',
          leaveCount: s.leaveCount, leaveSec: Math.round(s.leaveSec)
        });
        state.session = null; state.step = 'home'; state.tab = 'home'; state.overlay = false;
        syncAudio(); emit('change');
      },
      simulateLeave: function () {
        var s = state.session;
        if (!s || s.phase !== 'focus' || s.paused || state.overlay) return false;
        if (!state.settings.blockOn) { notice('封锁已关闭'); return false; }
        if (!state.permissions.overlay || !state.permissions.usage) { notice('封锁未生效：缺少权限'); return false; }
        state.overlay = true; s.leaveCount++;
        syncAudio(); emit('change'); return true;
      },
      returnFromOverlay: function () { state.overlay = false; syncAudio(); emit('change'); },
      skipBreak: function () {
        var s = state.session; if (!s || s.phase === 'focus') return;
        state.session = null; state.step = 'home'; state.tab = 'home'; state.endTip = null;
        syncAudio();
        if (state.config.autoStart) startFocusFromLast(); else emit('change');
      },
      pendingAction: function (choice) {
        if (state.pending === 'focusDone') {
          var info = state.pendingInfo || {};
          if (choice === 'break') { startBreak(!!info.isLong); }
          else { state.pending = null; state.step = 'home'; state.tab = 'home'; emit('change'); }
        } else if (state.pending === 'breakDone') {
          if (choice === 'next') { state.pending = null; state.step = 'home'; state.tab = 'home'; startFocusFromLast(); }
          else { state.pending = null; state.step = 'home'; state.tab = 'home'; emit('change'); }
        }
      },
      backToHome: function () {
        if (state.session) { state.step = 'home'; state.tab = 'home'; emit('change'); }
        else { state.step = 'home'; state.tab = 'home'; emit('change'); }
      },
      backToFocus: function () { if (state.session) { state.step = 'focus'; emit('change'); } },
      fastForward: function () {
        if (state.session) { state.session.remainSec = 0.3; lastMs = null; }
      },
      clearEndTip: function () { state.endTip = null; emit('change'); },

      /* 设置与外观 */
      setSetting: function (k, v) {
        state.settings[k] = v;
        if (['focusMin', 'shortMin', 'longMin', 'longEvery', 'autoStart'].indexOf(k) >= 0) {
          state.config[k] = v;
          if (k === 'focusMin') state.home.preset = [25, 45, 60].indexOf(v) >= 0 ? v : 'custom';
        }
        emit('change');
      },
      setTheme: function (v) { state.theme = v; emit('change'); },
      setAccent: function (hex, name) { state.accent = hex; state.accentName = name || '自定义'; emit('change'); },
      setClockStyle: function (v) { state.clockStyle = v; emit('change'); },
      toggleApp: function (list, name) {
        var arr = state[list];
        var i = arr.indexOf(name);
        if (i >= 0) arr.splice(i, 1); else arr.push(name);
        emit('change');
      },

      /* 历史与数据 */
      deleteHistory: function (id) { state.history = state.history.filter(function (h) { return h.id !== id; }); emit('change'); },
      clearHistory: function () { state.history = []; emit('change'); },
      canImport: function () { return !state.session && state.step !== 'end'; }
    };

    return app;
  }

  function hexToRgb(hex) {
    hex = String(hex || '').replace('#', '');
    if (hex.length === 3) hex = hex.split('').map(function (c) { return c + c; }).join('');
    var n = parseInt(hex, 16);
    if (isNaN(n)) return [0, 0, 0];
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
  }
  function rgbToHex(r, g, b) {
    return '#' + [r, g, b].map(function (v) { return pad(Math.max(0, Math.min(255, Math.round(v))).toString(16)); }).join('');
  }
  function lum(hex) {
    var c = hexToRgb(hex).map(function (v) { v /= 255; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); });
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
  }
  function contrast(a, b) { var l1 = lum(a), l2 = lum(b); return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05); }
  function readableOn(hex) { return lum(hex) > 0.42 ? '#15130f' : '#ffffff'; }
  /* 把主色朝与背景相反的方向调整，直到与背景对比度 ≥ ratio */
  function ensureContrast(accent, bg, ratio) {
    ratio = ratio || 3;
    var bgLum = lum(bg), a = hexToRgb(accent);
    var towardWhite = bgLum < 0.4;
    for (var i = 0; i < 40 && contrast(rgbToHex(a[0], a[1], a[2]), bg) < ratio; i++) {
      a = a.map(function (v) { return towardWhite ? v + (255 - v) * 0.08 : v * 0.92; });
    }
    return rgbToHex(a[0], a[1], a[2]);
  }

  window.PomoCore = {
    SOUNDS: SOUNDS, COLORS: COLORS, TASK_COLORS: TASK_COLORS, APPS: APPS, PERM_DEFS: PERM_DEFS,
    TODAY: TODAY, TODAY_LABEL: TODAY_LABEL, WEEKDAY_LABELS: WEEKDAY_LABELS,
    fmtSec: fmtSec, fmtDurCN: fmtDurCN, fmtMinSecCN: fmtMinSecCN, endClock: endClock,
    soundName: soundName, createApp: createApp,
    hexToRgb: hexToRgb, readableOn: readableOn, ensureContrast: ensureContrast, contrast: contrast
  };
})();
