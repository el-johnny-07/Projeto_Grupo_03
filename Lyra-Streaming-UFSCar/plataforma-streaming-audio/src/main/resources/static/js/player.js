/*
 * Lyra UFSCar — comportamento do cliente.
 *
 * As PÁGINAS são renderizadas pelo servidor (Spring MVC + Thymeleaf). Este script faz apenas:
 *  1) player de áudio persistente (RNF001) com fila, shuffle, repetição e registro de audição (>30 s);
 *  2) navegação "suave": busca a página renderizada pelo servidor e troca só #app-content/#app-sidebar,
 *     para que o áudio não seja interrompido. Se algo falhar, cai para a navegação normal do navegador;
 *  3) pequenos utilitários de UI (tema claro/escuro e leitura de duração/bitrate no upload).
 */
(function () {
  'use strict';

  var STORE = 'lyra-player';
  var audio = new Audio();
  audio.preload = 'metadata';

  var state = { queue: [], index: -1, shuffle: false, repeat: 'off', volume: 80 };
  var seq = 0, validated = false, listened = 0, lastTime = 0, lastSave = 0;

  function $(sel) { return document.querySelector(sel); }
  var EMPTY_TITLE = $('#playerTitle').textContent;

  function csrfHeaders() {
    var token = $('meta[name="_csrf"]'), header = $('meta[name="_csrf_header"]');
    var h = {};
    if (token && header) h[header.content] = token.content;
    return h;
  }

  function fmt(sec) {
    sec = Math.max(0, Math.floor(Number(sec) || 0));
    return String(Math.floor(sec / 60)).padStart(2, '0') + ':' + String(sec % 60).padStart(2, '0');
  }

  /* ------------------------------------------------------------ persistência */
  function save() {
    try {
      sessionStorage.setItem(STORE, JSON.stringify({
        queue: state.queue, index: state.index, shuffle: state.shuffle, repeat: state.repeat,
        volume: state.volume, time: audio.currentTime || 0
      }));
    } catch (e) { /* ignora */ }
  }

  function restore() {
    try {
      var saved = JSON.parse(sessionStorage.getItem(STORE) || 'null');
      if (!saved) return;
      state.queue = Array.isArray(saved.queue) ? saved.queue : [];
      state.shuffle = !!saved.shuffle;
      state.repeat = saved.repeat || 'off';
      state.volume = typeof saved.volume === 'number' ? saved.volume : 80;
      audio.volume = state.volume / 100;
      $('#playerVolume').value = state.volume;
      if (state.queue.length && saved.index >= 0 && saved.index < state.queue.length) {
        load(saved.index, false, saved.time || 0);
      } else {
        render();
      }
    } catch (e) { /* ignora */ }
  }

  /* ------------------------------------------------------------ reprodução */
  function current() { return state.queue[state.index] || null; }

  function load(index, autoplay, startAt) {
    var track = state.queue[index];
    if (!track) return Promise.resolve();
    var mine = ++seq;
    state.index = index;
    validated = false; listened = 0; lastTime = startAt || 0;
    render();
    return fetch('/stream/' + track.id + '/url', { credentials: 'same-origin' })
      .then(function (r) { if (!r.ok) throw new Error('status ' + r.status); return r.json(); })
      .then(function (data) {
        if (mine !== seq) return;
        audio.src = data.streamUrl;
        if (startAt) {
          audio.addEventListener('loadedmetadata', function () { audio.currentTime = startAt; }, { once: true });
        }
        return autoplay ? audio.play() : undefined;
      })
      .catch(function () {
        if (mine !== seq) return;
        // faixa indisponível (suspensa/removida) ou bloqueio do navegador: pula se estava tocando
        if (autoplay && state.queue.length > 1) next(true);
      })
      .then(function () { render(); save(); });
  }

  function playTrackList(tracks, index) {
    var track = tracks[index];
    var cur = current();
    if (cur && cur.id === track.id && audio.src) { toggle(); return; }
    state.queue = tracks;
    load(index, true, 0);
  }

  function toggle() {
    if (!current()) return;
    if (audio.paused) { audio.play().catch(function () {}); } else { audio.pause(); }
  }

  function next(auto) {
    if (!state.queue.length) return;
    var n = state.queue.length, i = state.index;
    if (auto && state.repeat === 'one') { audio.currentTime = 0; audio.play().catch(function () {}); return; }
    if (state.shuffle && n > 1) {
      do { i = Math.floor(Math.random() * n); } while (i === state.index);
    } else if (i + 1 < n) {
      i = i + 1;
    } else if (state.repeat === 'all' || !auto) {
      i = 0;
    } else {
      audio.pause(); audio.currentTime = 0; render(); return;
    }
    load(i, true, 0);
  }

  function prev() {
    if (!state.queue.length) return;
    if (audio.currentTime > 3) { audio.currentTime = 0; return; }
    load((state.index - 1 + state.queue.length) % state.queue.length, true, 0);
  }

  /* ------------------------------------------------------------ interface do player */
  function render() {
    var track = current();
    $('#playerTitle').textContent = track ? track.title : EMPTY_TITLE;
    $('#playerAuthors').textContent = track ? track.authors + (track.format ? ' • ' + track.format : '') : '—';
    var cover = $('#playerCover');
    cover.className = 'player-cover';
    cover.style.backgroundImage = '';
    if (track && track.cover && track.cover.indexOf('/imagens/') === 0) {
      cover.style.backgroundImage = 'url("' + track.cover + '")';
    } else {
      cover.classList.add(track && track.cover && track.cover.indexOf('grad-') === 0 ? track.cover : 'grad-emerald');
    }
    $('#btnPlay').innerHTML = '<i class="bi bi-' + (audio.paused ? 'play' : 'pause') + '-fill"></i>';
    $('#btnShuffle').classList.toggle('active', state.shuffle);
    var rep = $('#btnRepeat');
    rep.classList.toggle('active', state.repeat !== 'off');
    rep.innerHTML = '<i class="bi bi-repeat' + (state.repeat === 'one' ? '-1' : '') + '"></i>';
    $('#queueCount').textContent = state.queue.length;
    updateProgress();
    renderQueue();
    markPlaying();
  }

  function updateProgress() {
    var track = current();
    var dur = isFinite(audio.duration) && audio.duration > 0 ? audio.duration : (track ? track.duration : 0);
    var seek = $('#playerSeek');
    seek.max = Math.max(1, Math.floor(dur));
    seek.value = Math.floor(audio.currentTime || 0);
    $('#playerCurrent').textContent = fmt(audio.currentTime);
    $('#playerTotal').textContent = fmt(dur);
  }

  function renderQueue() {
    var list = $('#queueList');
    list.innerHTML = '';
    state.queue.forEach(function (t, i) {
      var li = document.createElement('li');
      li.className = 'list-group-item d-flex justify-content-between align-items-center gap-2' + (i === state.index ? ' active' : '');
      var span = document.createElement('span');
      span.className = 'text-truncate';
      span.textContent = t.title + ' — ' + t.authors;
      var box = document.createElement('span');
      box.className = 'd-flex gap-1';
      var play = document.createElement('button');
      play.type = 'button'; play.className = 'btn btn-sm btn-success'; play.dataset.qplay = i;
      play.innerHTML = '<i class="bi bi-play-fill"></i>';
      var del = document.createElement('button');
      del.type = 'button'; del.className = 'btn btn-sm btn-outline-secondary'; del.dataset.qdel = i;
      del.innerHTML = '<i class="bi bi-x-lg"></i>';
      box.appendChild(play); box.appendChild(del);
      li.appendChild(span); li.appendChild(box);
      list.appendChild(li);
    });
    $('#queueEmpty').hidden = state.queue.length > 0;
  }

  /** Destaca o cartão da faixa em reprodução na página atual. */
  function markPlaying() {
    var cur = current();
    document.querySelectorAll('.music-card[data-track-id]').forEach(function (el) {
      el.classList.toggle('is-playing', !!cur && !audio.paused && Number(el.dataset.trackId) === cur.id);
    });
  }

  /* ------------------------------------------------------------ eventos do áudio */
  audio.addEventListener('play', render);
  audio.addEventListener('pause', function () { render(); save(); });
  audio.addEventListener('ended', function () { next(true); });
  audio.addEventListener('timeupdate', function () {
    var t = audio.currentTime, delta = t - lastTime;
    if (delta > 0 && delta < 2) listened += delta; // só conta reprodução contínua (seek não conta)
    lastTime = t;
    updateProgress();
    var track = current();
    if (track && !validated && listened >= 30) {
      validated = true;
      fetch('/stream/' + track.id + '/reproducao?segundos=' + Math.floor(listened), {
        method: 'POST', credentials: 'same-origin', headers: csrfHeaders()
      }).catch(function () { validated = false; });
    }
    var now = Date.now();
    if (now - lastSave > 2000) { lastSave = now; save(); }
  });

  /* ------------------------------------------------------------ navegação suave */
  function softGo(url, opts, push) {
    opts = opts || {};
    return fetch(url, Object.assign({ credentials: 'same-origin' }, opts)).then(function (res) {
      var type = res.headers.get('content-type') || '';
      var finalUrl = new URL(res.url);
      if (type.indexOf('text/html') < 0 || finalUrl.origin !== location.origin) { location.href = res.url; return; }
      return res.text().then(function (html) {
        var doc = new DOMParser().parseFromString(html, 'text/html');
        var content = doc.querySelector('#app-content');
        var posted = (opts.method || 'GET').toUpperCase() === 'POST';
        if (!content) {
          if (posted && !res.redirected) { document.open(); document.write(html); document.close(); }
          else { location.href = res.url; }
          return;
        }
        document.title = doc.title;
        var side = doc.querySelector('#app-sidebar');
        if (side && $('#app-sidebar')) $('#app-sidebar').replaceWith(document.importNode(side, true));
        $('#app-content').replaceWith(document.importNode(content, true));
        if (push !== false && (!posted || res.redirected)) history.pushState({}, '', res.url);
        window.scrollTo(0, 0);
        markPlaying();
      });
    }).catch(function () { location.href = url; });
  }

  document.addEventListener('click', function (e) {
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    var el = e.target.closest ? e.target : e.target.parentElement;

    var playBtn = el.closest('.js-play');
    if (playBtn) {
      e.preventDefault();
      var box = playBtn.closest('[data-queue]');
      var nodes = box ? Array.prototype.slice.call(box.querySelectorAll('[data-track-id]')) : [playBtn.closest('[data-track-id]')];
      var tracks = [], idx = 0, self = playBtn.closest('[data-track-id]');
      nodes.forEach(function (n) {
        if (!tracks.some(function (t) { return t.id === Number(n.dataset.trackId); })) tracks.push(readTrack(n));
        if (n === self) idx = tracks.length - 1;
      });
      if (!tracks.length || !self) return;
      var pos = tracks.findIndex(function (t) { return t.id === Number(self.dataset.trackId); });
      playTrackList(tracks, pos >= 0 ? pos : idx);
      return;
    }
    var enqueueBtn = el.closest('.js-enqueue');
    if (enqueueBtn) {
      e.preventDefault();
      var t = readTrack(enqueueBtn.closest('[data-track-id]'));
      if (t && !state.queue.some(function (q) { return q.id === t.id; })) {
        state.queue.push(t);
        if (state.index < 0) load(0, false, 0); else render();
        save();
      }
      return;
    }

    var a = el.closest('a[href]');
    if (!a || a.target || a.hasAttribute('download') || a.hasAttribute('data-hard') || a.origin !== location.origin) return;
    var href = a.getAttribute('href');
    if (href.charAt(0) === '#' || a.pathname === '/logout') return;
    e.preventDefault();
    softGo(a.href);
  });

  document.addEventListener('submit', function (e) {
    var form = e.target;
    if (e.defaultPrevented) return;
    var action = new URL(form.action, location.href);
    if (action.pathname === '/logout') { try { sessionStorage.removeItem(STORE); } catch (x) { /* ignora */ } return; }
    if (form.hasAttribute('data-hard') || form.target || action.origin !== location.origin) return;
    e.preventDefault();
    var data = new FormData(form);
    if (e.submitter && e.submitter.name) data.append(e.submitter.name, e.submitter.value);
    var method = (form.getAttribute('method') || 'get').toUpperCase();
    if (method === 'GET') {
      action.search = new URLSearchParams(data).toString();
      softGo(action.href);
      return;
    }
    var buttons = form.querySelectorAll('[type="submit"]');
    buttons.forEach(function (b) { b.disabled = true; });
    var multipart = (form.enctype || '').indexOf('multipart') >= 0;
    softGo(action.href, { method: 'POST', body: multipart ? data : new URLSearchParams(data) })
      .then(function () { buttons.forEach(function (b) { b.disabled = false; }); });
  });

  window.addEventListener('popstate', function () { softGo(location.href, {}, false); });

  /* ------------------------------------------------------------ controles do player */
  function readTrack(node) {
    return {
      id: Number(node.dataset.trackId), title: node.dataset.title, authors: node.dataset.authors,
      cover: node.dataset.cover, duration: Number(node.dataset.duration) || 0, format: node.dataset.format
    };
  }

  $('#btnPlay').addEventListener('click', toggle);
  $('#btnNext').addEventListener('click', function () { next(false); });
  $('#btnPrev').addEventListener('click', prev);
  $('#btnBack').addEventListener('click', function () { audio.currentTime = Math.max(0, audio.currentTime - 10); });
  $('#btnFwd').addEventListener('click', function () { audio.currentTime = audio.currentTime + 10; });
  $('#btnShuffle').addEventListener('click', function () { state.shuffle = !state.shuffle; render(); save(); });
  $('#btnRepeat').addEventListener('click', function () {
    state.repeat = state.repeat === 'off' ? 'all' : (state.repeat === 'all' ? 'one' : 'off');
    render(); save();
  });
  $('#playerSeek').addEventListener('input', function () { audio.currentTime = Number(this.value); lastTime = audio.currentTime; });
  $('#playerVolume').addEventListener('input', function () { state.volume = Number(this.value); audio.volume = state.volume / 100; save(); });
  $('#btnClearQueue').addEventListener('click', function () {
    audio.pause(); audio.removeAttribute('src'); audio.load();
    state.queue = []; state.index = -1; seq++; render(); save();
  });
  $('#queueList').addEventListener('click', function (e) {
    var b = e.target.closest('button');
    if (!b) return;
    if (b.dataset.qplay !== undefined) { load(Number(b.dataset.qplay), true, 0); return; }
    if (b.dataset.qdel !== undefined) {
      var i = Number(b.dataset.qdel), wasCurrent = i === state.index;
      state.queue.splice(i, 1);
      if (i < state.index) state.index--;
      if (wasCurrent) {
        if (state.queue.length) { load(Math.min(i, state.queue.length - 1), !audio.paused, 0); }
        else { audio.pause(); audio.removeAttribute('src'); state.index = -1; render(); }
      } else { render(); }
      save();
    }
  });
  window.addEventListener('beforeunload', save);

  /* ------------------------------------------------------------ utilitários de UI */
  document.addEventListener('click', function (e) {
    if (e.target.closest && e.target.closest('#themeToggle')) {
      var root = document.documentElement;
      var next = root.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark';
      root.setAttribute('data-bs-theme', next);
      try { localStorage.setItem('lyra-theme', next); } catch (x) { /* ignora */ }
    }
  });

  /** Ao escolher o arquivo no estúdio, calcula formato, duração e bitrate (o servidor revalida tudo). */
  document.addEventListener('change', function (e) {
    var input = e.target;
    if (!input.matches || !input.matches('input[data-audio-file]') || !input.files[0]) return;
    var file = input.files[0], form = input.form;
    function set(name, value) { var f = form.querySelector('[name="' + name + '"]'); if (f) f.value = value; }
    var ext = (file.name.split('.').pop() || '').toUpperCase();
    set('audioFormat', ext);
    var title = form.querySelector('[name="title"]');
    if (title && !title.value) title.value = file.name.replace(/\.[^.]+$/, '');
    var info = $('#audioInfo');
    var probe = new Audio(), url = URL.createObjectURL(file);
    probe.preload = 'metadata';
    probe.onloadedmetadata = function () {
      var dur = Math.max(1, Math.round(probe.duration));
      var kbps = Math.max(1, Math.round(file.size * 8 / probe.duration / 1000));
      set('durationSeconds', dur); set('bitrateKbps', kbps);
      if (info) info.textContent = ext + ' · ' + fmt(dur) + ' · ' + kbps + ' kbps';
      URL.revokeObjectURL(url);
    };
    probe.onerror = function () { if (info) info.textContent = ext; URL.revokeObjectURL(url); };
    probe.src = url;
  });

  restore();
  render();
})();
