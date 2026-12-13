/* Samyuktha Yoga Members PWA — Mindfulness Sanctuary & Study Materials Libraries */
(function (root) {
  'use strict';

  const M = root.SamyukthaModels;
  const A = root.SamyukthaAudio;

  let activeAudioEl = null;
  let speakingItemId = null;

  function esc(val) {
    return String(val ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function iconSvg(name, size = 18) {
    const map = {
      search: '<path d="M15.5 14h-.79l-.28-.27A6.471 6.471 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z"/>',
      sync: '<path d="M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46A7.93 7.93 0 0 0 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74A7.93 7.93 0 0 0 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z"/>',
      play: '<path d="M8 5v14l11-7z"/>',
      pause: '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>',
      audio: '<path d="M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z"/>',
      video: '<path d="M17 10.5V7c0-.55-.45-1-1-1H4c-.55 0-1 .45-1 1v10c0 .55.45 1 1 1h12c.55 0 1-.45 1-1v-3.5l4 4v-11l-4 4z"/>',
      image: '<path d="M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z"/>',
      article: '<path d="M14 2H6c-1.1 0-1.99.9-1.99 2L4 20c0 1.1.89 2 1.99 2H18c1.1 0 2-.9 2-2V8l-6-6zm2 16H8v-2h8v2zm0-4H8v-2h8v2zm-3-5V3.5L18.5 9H13z"/>',
      guide: '<path d="M18 2H6c-1.1 0-2 .9-2 2v16c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zM6 4h5v8l-2.5-1.5L6 12V4z"/>',
      zoom: '<path d="M15.5 14h-.79l-.28-.27A6.471 6.471 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14zm.5-7H9v2H7v1h2v2h1v-2h2V9h-2V7z"/>',
      check: '<path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/>',
      volume: '<path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"/>'
    };
    return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">${map[name] || ''}</svg>`;
  }

  function mediaTypeKey(typeStr) {
    const t = String(typeStr || 'ARTICLE').toUpperCase();
    if (t === 'AUDIO') return 'audio';
    if (t === 'VIDEO') return 'video';
    if (t === 'IMAGE') return 'image';
    if (t === 'GUIDE') return 'guide';
    return 'article';
  }

  function mediaTypeLabel(typeStr) {
    const t = String(typeStr || 'ARTICLE').toUpperCase();
    if (t === 'AUDIO') return 'Audio';
    if (t === 'VIDEO') return 'Video';
    if (t === 'IMAGE') return 'Image';
    if (t === 'GUIDE') return 'Guide';
    return 'Article';
  }

  function logMindfulnessCompletion(item, handlers) {
    try {
      const hist = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.MINDFULNESS_HISTORY) || '[]');
      hist.unshift({
        id: item.id,
        title: item.title,
        category: item.category,
        date: M.toIsoKey(new Date()),
        ts: Date.now()
      });
      localStorage.setItem(M.STORAGE_KEYS.MINDFULNESS_HISTORY, JSON.stringify(hist.slice(0, 200)));
      handlers?.onToast?.(`Logged "${item.title}" to your Mindfulness Practice!`);
    } catch (_) {}
  }

  function closeAllModals() {
    if (activeAudioEl) {
      try { activeAudioEl.pause(); } catch (_) {}
      activeAudioEl = null;
    }
    if (speakingItemId) {
      A?.stopAll?.();
      speakingItemId = null;
    }
    const mRoot = document.getElementById('modal-root');
    if (mRoot) mRoot.innerHTML = '';
  }

  function formatMmSs(sec) {
    const s = Math.max(0, Math.floor(sec || 0));
    const m = Math.floor(s / 60);
    const r = s % 60;
    return `${m}:${String(r).padStart(2, '0')}`;
  }

  /* =========================================================================
     VIEWERS & MODALS (MindfulnessDialogs.kt & StudyMaterialDialogs.kt)
     ========================================================================= */
  function openZoomImageModal(url, title, subtitle, caption) {
    const mRoot = document.getElementById('modal-root');
    if (!mRoot || !url) return;
    let zoomed = false;
    mRoot.innerHTML = `
      <div class="sy-modal-backdrop" id="lib-zoom-bg">
        <div class="sy-modal-sheet" style="max-width:860px;background:#101915;color:#FFFDF8;border-color:rgba(197,163,103,0.4);" role="dialog" aria-modal="true">
          <div class="sy-modal-header">
            <div>
              <strong class="sy-modal-title" style="color:#FFFDF8;">${esc(title || 'Visual Resource')}</strong>
              ${subtitle ? `<div style="font-size:12px;color:var(--sy-gold-light);">${esc(subtitle)}</div>` : ''}
            </div>
            <div style="display:flex;gap:8px;align-items:center;">
              <button type="button" class="sy-btn sy-btn-outline sy-btn-compact" id="zoom-toggle-btn">Zoom 1.6x</button>
              <button type="button" class="sy-icon-btn" id="zoom-close-btn" aria-label="Close">✕</button>
            </div>
          </div>
          <div style="overflow:auto;max-height:70dvh;border-radius:14px;background:#08100D;display:flex;align-items:center;justify-content:center;padding:8px;">
            <img id="zoom-img-el" src="${esc(url)}" alt="${esc(title)}" style="max-width:100%;max-height:66dvh;object-fit:contain;transition:transform 0.2s ease;border-radius:10px;" />
          </div>
          ${caption ? `<p style="font-size:13px;color:rgba(255,253,248,0.85);margin:12px 0 0;line-height:1.5;">${esc(caption)}</p>` : ''}
        </div>
      </div>
    `;
    const close = () => { mRoot.innerHTML = ''; };
    mRoot.querySelector('#zoom-close-btn')?.addEventListener('click', close);
    mRoot.querySelector('#lib-zoom-bg')?.addEventListener('click', (e) => { if (e.target.id === 'lib-zoom-bg') close(); });
    mRoot.querySelector('#zoom-toggle-btn')?.addEventListener('click', (e) => {
      zoomed = !zoomed;
      const img = document.getElementById('zoom-img-el');
      if (img) img.style.transform = zoomed ? 'scale(1.6)' : 'scale(1)';
      e.currentTarget.textContent = zoomed ? 'Reset 1x' : 'Zoom 1.6x';
    });
  }

  function openAudioPlayerModal(item, isMindfulness, handlers) {
    closeAllModals();
    const mRoot = document.getElementById('modal-root');
    if (!mRoot) return;

    const kind = M.classifyMediaUrl(item.mediaUrl, 'AUDIO');
    const isEmbedAudio = kind === 'EMBED_SOUNDCLOUD' || kind === 'EMBED_SPOTIFY' || kind === 'EMBED_GOOGLE_DRIVE';
    const embedUrl = isEmbedAudio ? M.toEmbedUrl(item.mediaUrl) : '';
    const cover = item.previewImageUrl || item.thumbnailUrl;

    mRoot.innerHTML = `
      <div class="sy-modal-backdrop" id="audio-modal-bg">
        <div class="sy-modal-sheet dark sy-modal-sm" style="max-width:520px;" role="dialog" aria-modal="true" aria-label="${esc(item.title)}">
          <div class="sy-modal-header">
            <div>
              <div class="sy-kicker" style="color:var(--sy-gold-light);">${esc(item.category)}${item.durationLabel ? ` · ${esc(item.durationLabel)}` : ''}</div>
              <strong class="sy-modal-title">${esc(item.title)}</strong>
            </div>
            <button type="button" class="sy-icon-btn" id="audio-modal-close" aria-label="Close">✕</button>
          </div>

          <div class="sy-audio-orbit-wrap">
            <div class="sy-audio-orbit-ring" id="audio-orbit-ring"></div>
            <div class="sy-audio-orbit-core" id="audio-orbit-core" style="cursor:${cover ? 'pointer' : 'default'};">
              ${cover ? `<img src="${esc(cover)}" alt="${esc(item.title)}" />` : iconSvg('audio', 44)}
            </div>
          </div>

          ${cover ? '<div style="text-align:center;font-size:11px;color:var(--sy-gold-light);margin-bottom:8px;">Tap artwork to zoom</div>' : ''}

          ${isEmbedAudio ? `
            <div style="border-radius:14px;overflow:hidden;border:1px solid rgba(197,163,103,0.35);background:#0B1612;margin-bottom:12px;">
              <iframe src="${esc(embedUrl)}" width="100%" height="${kind === 'EMBED_SPOTIFY' ? '152' : '166'}" allow="autoplay; encrypted-media" loading="lazy" style="border:0;display:block;"></iframe>
            </div>
          ` : item.mediaUrl ? `
            <div style="background:rgba(0,0,0,0.28);border:1px solid rgba(197,163,103,0.28);border-radius:16px;padding:12px 14px;margin-bottom:12px;">
              <audio id="sy-modal-audio-el" preload="metadata" src="${esc(item.mediaUrl)}"></audio>
              <div style="display:flex;align-items:center;justify-content:space-between;font-size:11.5px;color:var(--sy-gold-light);margin-bottom:6px;">
                <span id="aud-cur">0:00</span>
                <span id="aud-dur">${esc(item.durationLabel || '--:--')}</span>
              </div>
              <input type="range" id="aud-seek" min="0" max="100" value="0" class="sy-range-slider" />
              <div style="display:flex;align-items:center;justify-content:center;gap:10px;margin-top:10px;flex-wrap:wrap;">
                <button type="button" class="sy-dark-pill-btn" id="aud-rew">-10s</button>
                <button type="button" class="sy-btn sy-btn-gold sy-btn-compact" id="aud-play-btn" style="min-width:112px;">
                  ${iconSvg('play', 18)} <span>Play</span>
                </button>
                <button type="button" class="sy-dark-pill-btn" id="aud-fwd">+10s</button>
                <button type="button" class="sy-dark-pill-btn" id="aud-loop-btn" aria-pressed="false">Loop Off</button>
                <select id="aud-speed-sel" class="sy-dark-pill-btn" aria-label="Playback speed">
                  <option value="0.75">0.75x</option>
                  <option value="1" selected>1.0x</option>
                  <option value="1.25">1.25x</option>
                  <option value="1.5">1.5x</option>
                </select>
              </div>
              <div id="aud-err" style="display:none;color:#FCA5A5;font-size:12px;margin-top:8px;text-align:center;"></div>
            </div>
          ` : ''}

          ${item.postureCue ? `
            <div style="background:rgba(197,163,103,0.14);border:1px solid rgba(197,163,103,0.35);border-radius:12px;padding:8px 12px;font-size:12.5px;margin-bottom:10px;">
              <strong style="color:var(--sy-gold-light);letter-spacing:0.6px;font-size:10.5px;">POSTURE CUE · </strong>${esc(item.postureCue)}
            </div>
          ` : ''}

          ${(item.guidanceScript || item.description) ? `
            <div style="background:rgba(255,255,255,0.06);border:1px solid rgba(255,255,255,0.12);border-radius:14px;padding:12px;max-height:190px;overflow-y:auto;margin-bottom:12px;">
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:6px;">
                <span style="font-size:11px;font-weight:700;color:var(--sy-gold-light);text-transform:uppercase;letter-spacing:0.8px;">Guidance &amp; Script</span>
                <button type="button" class="sy-dark-pill-btn" id="aud-tts-btn">${iconSvg('volume', 14)} Read Aloud</button>
              </div>
              <div style="font-size:13.5px;line-height:1.55;color:#FFFDF8;white-space:pre-line;">${esc(item.guidanceScript || item.description)}</div>
            </div>
          ` : ''}

          ${isMindfulness ? `
            <button type="button" class="sy-btn sy-btn-gold sy-btn-block" id="aud-log-complete-btn" data-testid="mindfulness_log_complete_btn">
              ${iconSvg('check', 18)}
              <span>Log Practice Complete</span>
            </button>
          ` : ''}
        </div>
      </div>
    `;

    mRoot.querySelector('#audio-modal-close')?.addEventListener('click', closeAllModals);
    mRoot.querySelector('#audio-modal-bg')?.addEventListener('click', (e) => {
      if (e.target.id === 'audio-modal-bg') closeAllModals();
    });

    if (cover) {
      mRoot.querySelector('#audio-orbit-core')?.addEventListener('click', () => {
        openZoomImageModal(cover, item.title, item.subtitle, item.description);
      });
    }

    const aud = mRoot.querySelector('#sy-modal-audio-el');
    if (aud) {
      activeAudioEl = aud;
      const playBtn = mRoot.querySelector('#aud-play-btn');
      const ring = mRoot.querySelector('#audio-orbit-ring');
      const seek = mRoot.querySelector('#aud-seek');
      const curEl = mRoot.querySelector('#aud-cur');
      const durEl = mRoot.querySelector('#aud-dur');
      const errEl = mRoot.querySelector('#aud-err');

      const syncPlayBtn = () => {
        const playing = !aud.paused && !aud.ended;
        ring?.classList.toggle('playing', playing);
        if (playBtn) playBtn.innerHTML = playing ? `${iconSvg('pause', 18)} <span>Pause</span>` : `${iconSvg('play', 18)} <span>Play</span>`;
      };

      playBtn?.addEventListener('click', () => {
        if (aud.paused) {
          aud.play().catch((e) => {
            if (errEl) {
              errEl.style.display = 'block';
              errEl.textContent = e?.message || 'Unable to stream audio directly.';
            }
          });
        } else {
          aud.pause();
        }
      });

      aud.addEventListener('play', syncPlayBtn);
      aud.addEventListener('pause', syncPlayBtn);
      aud.addEventListener('ended', syncPlayBtn);
      aud.addEventListener('loadedmetadata', () => {
        if (durEl && isFinite(aud.duration)) durEl.textContent = formatMmSs(aud.duration);
        if (seek && isFinite(aud.duration)) seek.max = Math.max(1, Math.floor(aud.duration));
      });
      aud.addEventListener('timeupdate', () => {
        if (curEl) curEl.textContent = formatMmSs(aud.currentTime);
        if (seek && !seek.dataset.dragging) seek.value = Math.floor(aud.currentTime);
      });

      seek?.addEventListener('input', (e) => {
        seek.dataset.dragging = '1';
        aud.currentTime = Number(e.target.value || 0);
      });
      seek?.addEventListener('change', () => { delete seek.dataset.dragging; });

      mRoot.querySelector('#aud-rew')?.addEventListener('click', () => { aud.currentTime = Math.max(0, aud.currentTime - 10); });
      mRoot.querySelector('#aud-fwd')?.addEventListener('click', () => { aud.currentTime = Math.min(aud.duration || 9999, aud.currentTime + 10); });
      mRoot.querySelector('#aud-loop-btn')?.addEventListener('click', (e) => {
        aud.loop = !aud.loop;
        e.currentTarget.classList.toggle('active', aud.loop);
        e.currentTarget.textContent = aud.loop ? 'Loop On' : 'Loop Off';
      });
      mRoot.querySelector('#aud-speed-sel')?.addEventListener('change', (e) => {
        aud.playbackRate = Number(e.target.value || 1);
      });
    }

    mRoot.querySelector('#aud-tts-btn')?.addEventListener('click', (e) => {
      const txt = item.guidanceScript || item.description;
      if (speakingItemId === item.id) {
        A?.stopAll?.();
        speakingItemId = null;
        e.currentTarget.innerHTML = `${iconSvg('volume', 14)} Read Aloud`;
      } else {
        A?.stopAll?.();
        speakingItemId = item.id;
        A?.speakText?.(txt, 0.9);
        e.currentTarget.innerHTML = `${iconSvg('pause', 14)} Stop Voice`;
      }
    });

    mRoot.querySelector('#aud-log-complete-btn')?.addEventListener('click', () => {
      logMindfulnessCompletion(item, handlers);
      closeAllModals();
    });
  }

  function openVideoPlayerModal(item, isMindfulness, handlers) {
    closeAllModals();
    const mRoot = document.getElementById('modal-root');
    if (!mRoot) return;

    const kind = M.classifyMediaUrl(item.mediaUrl, 'VIDEO');
    const isDirect = kind === 'DIRECT_VIDEO';
    const embedUrl = isDirect ? item.mediaUrl : M.toEmbedUrl(item.mediaUrl);

    mRoot.innerHTML = `
      <div class="sy-modal-backdrop" id="vid-modal-bg">
        <div class="sy-modal-sheet dark" style="max-width:780px;" role="dialog" aria-modal="true">
          <div class="sy-modal-header">
            <div>
              <div class="sy-kicker" style="color:var(--sy-gold-light);">${esc(item.category)}${item.durationLabel ? ` · ${esc(item.durationLabel)}` : ''}</div>
              <strong class="sy-modal-title">${esc(item.title)}</strong>
            </div>
            <button type="button" class="sy-icon-btn" id="vid-modal-close" aria-label="Close">✕</button>
          </div>

          <div style="border-radius:16px;overflow:hidden;background:#070E0B;border:1px solid rgba(197,163,103,0.35);aspect-ratio:16/9;margin-bottom:14px;">
            ${isDirect
              ? `<video controls playsinline autoplay style="width:100%;height:100%;display:block;" src="${esc(item.mediaUrl)}"></video>`
              : `<iframe src="${esc(embedUrl)}" style="width:100%;height:100%;border:0;display:block;" allow="autoplay; fullscreen; picture-in-picture" allowfullscreen></iframe>`}
          </div>

          ${(item.instructor || item.level) ? `
            <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px;">
              ${item.instructor ? `<span class="sy-pill sy-pill-gold">Guide: ${esc(item.instructor)}</span>` : ''}
              ${item.level ? `<span class="sy-pill sy-pill-forest" style="color:var(--sy-gold-light);border:1px solid rgba(197,163,103,0.3);">Level: ${esc(item.level)}</span>` : ''}
            </div>
          ` : ''}

          ${(item.description || item.guidanceScript) ? `
            <div style="background:rgba(255,255,255,0.06);border:1px solid rgba(255,255,255,0.12);border-radius:14px;padding:12px;margin-bottom:12px;font-size:13.5px;line-height:1.55;white-space:pre-line;">
              ${esc(item.description || item.guidanceScript)}
            </div>
          ` : ''}

          <div style="display:flex;gap:10px;flex-wrap:wrap;">
            ${item.mediaUrl ? `<a class="sy-btn sy-btn-outline sy-btn-compact" href="${esc(item.mediaUrl)}" target="_blank" rel="noopener noreferrer">Open External Video ↗</a>` : ''}
            ${isMindfulness ? `
              <button type="button" class="sy-btn sy-btn-gold" style="flex:1;" id="vid-log-complete-btn">
                ${iconSvg('check', 18)} Log Practice Complete
              </button>
            ` : ''}
          </div>
        </div>
      </div>
    `;

    mRoot.querySelector('#vid-modal-close')?.addEventListener('click', closeAllModals);
    mRoot.querySelector('#vid-modal-bg')?.addEventListener('click', (e) => { if (e.target.id === 'vid-modal-bg') closeAllModals(); });
    mRoot.querySelector('#vid-log-complete-btn')?.addEventListener('click', () => {
      logMindfulnessCompletion(item, handlers);
      closeAllModals();
    });
  }

  function openReaderModal(item, isMindfulness, handlers) {
    closeAllModals();
    const mRoot = document.getElementById('modal-root');
    if (!mRoot) return;

    const urlKind = M.classifyMediaUrl(item.mediaUrl, item.mediaType);
    const hasDocEmbed = Boolean(item.mediaUrl) && (urlKind === 'PDF_DOCUMENT' || urlKind === 'EMBED_GOOGLE_DRIVE' || urlKind === 'WEB_ARTICLE');
    let activeReaderTab = urlKind === 'PDF_DOCUMENT' && !(item.guidanceScript || item.description) ? 'DOC' : 'NOTES';
    const docPreviewUrl = urlKind === 'EMBED_GOOGLE_DRIVE' ? M.toEmbedUrl(item.mediaUrl) : item.mediaUrl;
    const cover = item.previewImageUrl || item.thumbnailUrl;

    function drawReader() {
      mRoot.innerHTML = `
        <div class="sy-modal-backdrop" id="read-modal-bg">
          <div class="sy-modal-sheet" style="max-width:740px;" role="dialog" aria-modal="true">
            <div class="sy-modal-header">
              <div>
                <div class="sy-kicker">${esc(item.category)}${item.durationLabel ? ` · ${esc(item.durationLabel)}` : ''}</div>
                <strong class="sy-modal-title">${esc(item.title)}</strong>
              </div>
              <button type="button" class="sy-icon-btn" id="read-modal-close" aria-label="Close">✕</button>
            </div>

            ${hasDocEmbed ? `
              <div class="sy-reader-tabs">
                <button type="button" class="sy-reader-tab ${activeReaderTab === 'NOTES' ? 'active' : ''}" data-rtab="NOTES">Article &amp; Notes</button>
                <button type="button" class="sy-reader-tab ${activeReaderTab === 'DOC' ? 'active' : ''}" data-rtab="DOC">PDF / Document</button>
              </div>
            ` : ''}

            ${activeReaderTab === 'DOC' && hasDocEmbed ? `
              <div style="border-radius:14px;overflow:hidden;border:1px solid var(--sy-border);background:#FFFFFF;height:60dvh;margin-bottom:14px;">
                <iframe src="${esc(docPreviewUrl)}" style="width:100%;height:100%;border:0;"></iframe>
              </div>
            ` : `
              ${cover ? `
                <div style="position:relative;border-radius:16px;overflow:hidden;max-height:240px;margin-bottom:12px;border:1px solid var(--sy-border);">
                  <img src="${esc(cover)}" alt="${esc(item.title)}" style="width:100%;max-height:240px;object-fit:cover;display:block;" />
                  <button type="button" class="sy-zoom-float-btn" id="read-cover-zoom" aria-label="Zoom image">${iconSvg('zoom', 18)}</button>
                </div>
              ` : ''}

              ${item.postureCue ? `
                <div class="sy-meta-cell" style="margin-bottom:10px;background:var(--sy-olive-soft);">
                  <div class="sy-meta-label">Posture &amp; Focus</div>
                  <div style="font-size:13.5px;font-weight:600;color:var(--sy-sage-deep);margin-top:2px;">${esc(item.postureCue)}</div>
                </div>
              ` : ''}

              <div class="sy-meta-cell" style="padding:14px 16px;margin-bottom:12px;">
                <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:8px;">
                  <span class="sy-meta-label">${esc(item.subtitle || 'Practice Guide')}</span>
                  ${(item.guidanceScript || item.description) ? `
                    <button type="button" class="sy-btn sy-btn-soft sy-btn-compact" id="read-tts-btn">
                      ${iconSvg('volume', 14)} ${speakingItemId === item.id ? 'Stop Reading' : 'Read Aloud'}
                    </button>
                  ` : ''}
                </div>
                <div style="font-size:14.5px;color:var(--sy-ink);line-height:1.62;white-space:pre-line;">
                  ${esc(item.guidanceScript || item.description || 'Tap the PDF / Document tab or Open Resource below to view this study material.')}
                </div>
              </div>
            `}

            <div style="display:flex;gap:10px;flex-wrap:wrap;">
              ${item.mediaUrl ? `<a class="sy-btn sy-btn-outline" href="${esc(item.mediaUrl)}" target="_blank" rel="noopener noreferrer">Open Resource ↗</a>` : ''}
              ${isMindfulness ? `
                <button type="button" class="sy-btn sy-btn-forest" style="flex:1;" id="read-log-complete-btn">
                  ${iconSvg('check', 18)} Log Practice Complete
                </button>
              ` : ''}
            </div>
          </div>
        </div>
      `;

      mRoot.querySelector('#read-modal-close')?.addEventListener('click', closeAllModals);
      mRoot.querySelector('#read-modal-bg')?.addEventListener('click', (e) => { if (e.target.id === 'read-modal-bg') closeAllModals(); });
      mRoot.querySelectorAll('[data-rtab]').forEach((btn) => {
        btn.addEventListener('click', () => {
          activeReaderTab = btn.dataset.rtab;
          drawReader();
        });
      });
      mRoot.querySelector('#read-cover-zoom')?.addEventListener('click', () => openZoomImageModal(cover, item.title, item.subtitle, item.description));
      mRoot.querySelector('#read-tts-btn')?.addEventListener('click', () => {
        const txt = [item.title, item.description, item.guidanceScript].filter(Boolean).join('. ');
        if (speakingItemId === item.id) {
          A?.stopAll?.();
          speakingItemId = null;
        } else {
          A?.stopAll?.();
          speakingItemId = item.id;
          A?.speakText?.(txt, 0.92);
        }
        drawReader();
      });
      mRoot.querySelector('#read-log-complete-btn')?.addEventListener('click', () => {
        logMindfulnessCompletion(item, handlers);
        closeAllModals();
      });
    }
    drawReader();
  }

  function openItemViewer(item, isMindfulness, handlers) {
    if (!item) return;
    if (item.mediaType === 'AUDIO') openAudioPlayerModal(item, isMindfulness, handlers);
    else if (item.mediaType === 'VIDEO') openVideoPlayerModal(item, isMindfulness, handlers);
    else if (item.mediaType === 'IMAGE' && item.previewImageUrl && !item.guidanceScript) {
      openZoomImageModal(item.previewImageUrl, item.title, item.category, item.description);
    } else {
      openReaderModal(item, isMindfulness, handlers);
    }
  }

  /* =========================================================================
     SHARED FILTERING
     ========================================================================= */
  function filterItems(items, filter) {
    const q = String(filter?.search || '').trim().toLowerCase();
    const t = String(filter?.type || 'ALL').toUpperCase();
    const c = String(filter?.category || 'ALL');
    return (items || []).filter((it) => {
      if (t !== 'ALL' && it.mediaType !== t) return false;
      if (c !== 'ALL' && it.category !== c) return false;
      if (q) {
        const hay = `${it.title} ${it.subtitle} ${it.description} ${it.instructor} ${it.category} ${it.guidanceScript}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }

  /* =========================================================================
     MINDFULNESS SCREEN (MindfulnessScreen.kt — Dark Emerald Hero)
     ========================================================================= */
  function renderMindfulnessScreen(stageEl, state, handlers) {
    const items = state.mindfulnessItems || [];
    const filter = state.mindfulnessFilter || { search: '', type: 'ALL', category: 'ALL' };
    const categories = ['ALL', ...Array.from(new Set(items.map((i) => i.category).filter(Boolean)))];
    const filtered = filterItems(items, filter);

    const counts = { AUDIO: 0, VIDEO: 0, IMAGE: 0, ARTICLE: 0, GUIDE: 0 };
    items.forEach((i) => { if (counts[i.mediaType] !== undefined) counts[i.mediaType]++; });

    const types = [
      { id: 'ALL', label: 'All' },
      { id: 'AUDIO', label: 'Audio' },
      { id: 'VIDEO', label: 'Video' },
      { id: 'IMAGE', label: 'Image' },
      { id: 'ARTICLE', label: 'Article' },
      { id: 'GUIDE', label: 'Guides' }
    ];

    stageEl.innerHTML = `
      <div class="sy-portal-stack" data-testid="mindfulness_screen">
        <!-- Dark Emerald Sanctuary Hero -->
        <section class="sy-mindfulness-hero">
          <div class="sy-sanctuary-ring" style="width:240px;height:240px;right:-60px;top:-70px;"></div>
          <div class="sy-sanctuary-ring" style="width:160px;height:160px;right:-20px;top:-30px;"></div>
          <div class="sy-sanctuary-ring" style="width:90px;height:90px;right:15px;top:5px;"></div>

          <div style="display:flex;align-items:flex-start;justify-content:space-between;gap:12px;flex-wrap:wrap;position:relative;z-index:1;">
            <div>
              <div class="sy-kicker" style="color:var(--sy-gold-light);">LIVE FROM STUDIO</div>
              <h1 style="margin:4px 0 0;font-size:28px;font-weight:700;color:#FFFFFF;">Mindfulness Sanctuary</h1>
              <p style="margin:4px 0 0;font-size:13.5px;color:rgba(255,253,248,0.84);max-width:560px;">
                Guided relaxations, meditations, soundscapes, articles &amp; visuals curated by your studio.
              </p>
            </div>
            <button type="button" class="sy-btn sy-btn-gold sy-btn-compact" id="mf-sync-btn" data-testid="mindfulness_sync_button">
              ${iconSvg('sync', 16)}
              <span>${state.mindfulnessLoading ? 'SYNCING...' : 'SYNC WITH STUDIO'}</span>
            </button>
          </div>

          <div class="sy-lib-stats-row" style="position:relative;z-index:1;">
            <span class="sy-mindfulness-stat-pill">${counts.AUDIO} Audio</span>
            <span class="sy-mindfulness-stat-pill">${counts.VIDEO} Video</span>
            <span class="sy-mindfulness-stat-pill">${counts.IMAGE} Image</span>
            <span class="sy-mindfulness-stat-pill">${counts.ARTICLE} Article</span>
            <span class="sy-mindfulness-stat-pill">${counts.GUIDE} Guides</span>
          </div>
        </section>

        <!-- Search & Filters -->
        <div class="sy-input-wrap">
          <span class="sy-input-icon">${iconSvg('search', 20)}</span>
          <input id="lib-search-input" type="search" placeholder="Search meditations, teachers, cues…" value="${esc(filter.search)}" data-testid="mindfulness_search_input" />
        </div>

        <div class="sy-filter-strip">
          ${types.map((t) => `
            <button type="button" class="sy-filter-chip ${filter.type === t.id ? 'active-forest' : ''}" data-mf-type="${t.id}">
              ${esc(t.label)}
            </button>
          `).join('')}
        </div>

        ${categories.length > 1 ? `
          <div class="sy-filter-strip">
            ${categories.map((cat) => `
              <button type="button" class="sy-filter-chip ${filter.category === cat ? 'active-clay' : ''}" data-mf-cat="${esc(cat)}">
                ${cat === 'ALL' ? 'All Categories' : esc(cat)}
              </button>
            `).join('')}
          </div>
        ` : ''}

        ${state.mindfulnessError ? `
          <div class="sy-error-box">
            <span>${esc(state.mindfulnessError)}</span>
            <button type="button" class="sy-btn sy-btn-outline sy-btn-compact" id="mf-retry-btn">Retry</button>
          </div>
        ` : ''}

        ${state.mindfulnessLoading && !items.length ? `
          <div class="sy-card" style="text-align:center;padding:38px 20px;">
            <div class="sy-spinner" style="margin:0 auto 12px;"></div>
            <strong>Syncing studio sanctuary…</strong>
            <div class="sy-section-sub">Fetching the latest guided sessions uploaded by your studio.</div>
          </div>
        ` : (!filtered.length ? `
          <div class="sy-card" style="text-align:center;padding:38px 20px;">
            <strong style="font-size:17px;">${items.length ? 'No matching sessions' : 'Studio sessions coming soon'}</strong>
            <p class="sy-section-sub" style="margin-top:6px;">
              ${items.length ? 'Try clearing a filter chip or search term.' : 'Mindfulness audio, videos, images, articles, and scripts uploaded from the Studio app appear here automatically in real time.'}
            </p>
          </div>
        ` : `
          <div class="sy-lib-grid">
            ${filtered.map((item) => {
              const isVideo = item.mediaType === 'VIDEO';
              const mIcon = mediaTypeKey(item.mediaType);
              const cover = item.thumbnailUrl || item.previewImageUrl;
              const ctaText = item.mediaType === 'AUDIO' ? 'Open Audio Player'
                : (item.mediaType === 'VIDEO' ? 'Watch Video'
                : (item.mediaType === 'IMAGE' ? 'View Poster' : 'Read Guide'));
              return `
                <article class="sy-lib-card" data-mf-open="${esc(item.id)}" data-testid="mindfulness_card_${esc(item.id)}">
                  <div class="sy-lib-media-head" style="background:linear-gradient(135deg,#122820,#1B3B2F);">
                    ${cover
                      ? `<img src="${esc(cover)}" alt="${esc(item.title)}" loading="lazy" />`
                      : `<div style="width:110px;height:110px;border-radius:50%;border:1.5px solid rgba(197,163,103,0.4);display:flex;align-items:center;justify-content:center;color:var(--sy-gold-light);">${iconSvg(mIcon, 36)}</div>`}
                    ${cover ? `
                      <div style="position:absolute;inset:0;background:rgba(12,24,19,0.28);display:flex;align-items:center;justify-content:center;">
                        <span style="width:46px;height:46px;border-radius:50%;background:rgba(255,253,242,0.88);color:var(--sy-forest-deep);display:inline-flex;align-items:center;justify-content:center;">
                          ${iconSvg(item.mediaType === 'AUDIO' || item.mediaType === 'VIDEO' ? 'play' : mIcon, 22)}
                        </span>
                      </div>
                    ` : ''}
                    <div style="position:absolute;top:10px;left:10px;display:flex;gap:6px;">
                      <span class="sy-pill sy-pill-gold">${esc(mediaTypeLabel(item.mediaType))}</span>
                      ${item.featured ? '<span class="sy-pill sy-pill-clay">Featured</span>' : ''}
                    </div>
                    ${item.durationLabel ? `<span class="sy-pill" style="position:absolute;top:10px;right:10px;background:rgba(12,24,19,0.75);color:#FFFFFF;">${esc(item.durationLabel)}</span>` : ''}
                    ${cover ? `<button type="button" class="sy-zoom-float-btn" data-mf-zoom="${esc(item.id)}" aria-label="Zoom artwork">${iconSvg('zoom', 18)}</button>` : ''}
                  </div>
                  <div class="sy-lib-card-body ${isVideo ? 'dark-video' : ''}">
                    <div style="font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:0.6px;color:${isVideo ? 'var(--sy-gold-light)' : 'var(--sy-clay-dark)'};">
                      ${esc(item.category)}${item.instructor ? ` · ${esc(item.instructor)}` : ''}
                    </div>
                    <strong style="font-size:17px;line-height:1.25;">${esc(item.title)}</strong>
                    ${(item.description || item.subtitle) ? `
                      <div style="font-size:13px;line-height:1.45;opacity:0.86;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">
                        ${esc(item.description || item.subtitle)}
                      </div>
                    ` : ''}
                    <div style="margin-top:auto;padding-top:6px;">
                      <span class="sy-btn ${isVideo ? 'sy-btn-gold' : 'sy-btn-forest'} sy-btn-compact">${esc(ctaText)}</span>
                    </div>
                  </div>
                </article>
              `;
            }).join('')}
          </div>
        `)}
      </div>
    `;

    stageEl.querySelector('#mf-sync-btn')?.addEventListener('click', () => handlers.onRefreshLibrary('MINDFULNESS'));
    stageEl.querySelector('#mf-retry-btn')?.addEventListener('click', () => handlers.onRefreshLibrary('MINDFULNESS'));
    stageEl.querySelector('#lib-search-input')?.addEventListener('input', (e) => {
      handlers.onUpdateLibraryFilter('MINDFULNESS', { search: e.target.value }, { skipFocusLoss: true });
    });
    stageEl.querySelectorAll('[data-mf-type]').forEach((btn) => {
      btn.addEventListener('click', () => handlers.onUpdateLibraryFilter('MINDFULNESS', { type: btn.dataset.mfType }));
    });
    stageEl.querySelectorAll('[data-mf-cat]').forEach((btn) => {
      btn.addEventListener('click', () => handlers.onUpdateLibraryFilter('MINDFULNESS', { category: btn.dataset.mfCat }));
    });
    stageEl.querySelectorAll('[data-mf-zoom]').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const found = items.find((x) => x.id === btn.dataset.mfZoom);
        if (found) openZoomImageModal(found.previewImageUrl || found.thumbnailUrl, found.title, found.category, found.description);
      });
    });
    stageEl.querySelectorAll('[data-mf-open]').forEach((card) => {
      card.addEventListener('click', () => {
        const found = items.find((x) => x.id === card.dataset.mfOpen);
        openItemViewer(found, true, handlers);
      });
    });
  }

  /* =========================================================================
     STUDY MATERIALS SCREEN (StudyMaterialsScreen.kt — Warm Cream Hero)
     ========================================================================= */
  function renderStudyScreen(stageEl, state, handlers) {
    const items = state.studyItems || [];
    const filter = state.studyFilter || { search: '', type: 'ALL', category: 'ALL' };
    const categories = ['ALL', ...Array.from(new Set(items.map((i) => i.category).filter(Boolean)))];
    const filtered = filterItems(items, filter);

    const counts = { VIDEO: 0, IMAGE: 0, AUDIO: 0, ARTICLE: 0, GUIDE: 0 };
    items.forEach((i) => { if (counts[i.mediaType] !== undefined) counts[i.mediaType]++; });

    const types = [
      { id: 'ALL', label: 'All Media' },
      { id: 'VIDEO', label: 'Videos' },
      { id: 'IMAGE', label: 'Images' },
      { id: 'AUDIO', label: 'Audio' },
      { id: 'ARTICLE', label: 'Articles' },
      { id: 'GUIDE', label: 'Guides' }
    ];

    stageEl.innerHTML = `
      <div class="sy-portal-stack" data-testid="study_materials_screen">
        <!-- Warm Cream Study Hero -->
        <section class="sy-study-hero">
          <div style="display:flex;align-items:flex-start;justify-content:space-between;gap:12px;flex-wrap:wrap;">
            <div>
              <div class="sy-kicker">SAMYUKTHA YOGA · STUDY LIBRARY</div>
              <h1 style="margin:4px 0 0;font-size:28px;font-weight:700;color:var(--sy-ink);">Yoga Study &amp; Practice Materials</h1>
              <p style="margin:4px 0 0;font-size:13.5px;color:var(--sy-ink-soft);max-width:560px;">
                Alignment breakdowns, pranayama handouts, posture visuals, lectures &amp; guided recordings from your teachers.
              </p>
            </div>
            <button type="button" class="sy-btn sy-btn-primary sy-btn-compact" id="st-sync-btn" data-testid="study_sync_button">
              ${iconSvg('sync', 16)}
              <span>${state.studyLoading ? 'Syncing…' : 'Sync Studio'}</span>
            </button>
          </div>

          <div class="sy-lib-stats-row">
            <span class="sy-study-stat-chip">${items.length} Total</span>
            <span class="sy-study-stat-chip">${counts.VIDEO} Videos</span>
            <span class="sy-study-stat-chip">${counts.IMAGE} Images</span>
            <span class="sy-study-stat-chip">${counts.AUDIO} Audio</span>
            <span class="sy-study-stat-chip">${counts.ARTICLE} Articles</span>
            <span class="sy-study-stat-chip">${counts.GUIDE} Guides</span>
          </div>
        </section>

        <div class="sy-input-wrap">
          <span class="sy-input-icon">${iconSvg('search', 20)}</span>
          <input id="lib-search-input" type="search" placeholder="Search study guides, asanas, PDFs, lectures…" value="${esc(filter.search)}" data-testid="study_search_input" />
        </div>

        <div class="sy-filter-strip">
          ${types.map((t) => `
            <button type="button" class="sy-filter-chip ${filter.type === t.id ? 'active-clay' : ''}" data-st-type="${t.id}">
              ${esc(t.label)}
            </button>
          `).join('')}
        </div>

        ${categories.length > 1 ? `
          <div class="sy-filter-strip">
            ${categories.map((cat) => `
              <button type="button" class="sy-filter-chip ${filter.category === cat ? 'active-sage' : ''}" data-st-cat="${esc(cat)}">
                ${cat === 'ALL' ? 'All Topics' : esc(cat)}
              </button>
            `).join('')}
          </div>
        ` : ''}

        ${state.studyError ? `
          <div class="sy-error-box">
            <span>${esc(state.studyError)}</span>
            <button type="button" class="sy-btn sy-btn-outline sy-btn-compact" id="st-retry-btn">Retry</button>
          </div>
        ` : ''}

        ${state.studyLoading && !items.length ? `
          <div class="sy-card" style="text-align:center;padding:38px 20px;">
            <div class="sy-spinner" style="margin:0 auto 12px;"></div>
            <strong>Syncing Study Library…</strong>
            <div class="sy-section-sub">Fetching articles, videos &amp; study notes from Samyuktha Studio.</div>
          </div>
        ` : (!filtered.length ? `
          <div class="sy-card" style="text-align:center;padding:38px 20px;">
            <strong style="font-size:17px;">${items.length ? 'No matching study materials' : 'No study materials published yet'}</strong>
            <p class="sy-section-sub" style="margin-top:6px;">
              ${items.length ? 'Try another filter or search keyword.' : 'Materials added in the Studio Admin app sync here automatically.'}
            </p>
          </div>
        ` : `
          <div class="sy-lib-grid">
            ${filtered.map((item) => {
              const isVideo = item.mediaType === 'VIDEO';
              const mIcon = mediaTypeKey(item.mediaType);
              const cover = item.thumbnailUrl || item.previewImageUrl;
              const pillCls = isVideo ? 'sy-pill-clay' : (item.mediaType === 'IMAGE' ? 'sy-pill-olive' : 'sy-pill-gold');
              return `
                <article class="sy-lib-card" data-st-open="${esc(item.id)}" data-testid="study_card_${esc(item.id)}">
                  <div class="sy-study-media-head" style="background:${isVideo ? 'linear-gradient(135deg,#122820,#1B3B2F)' : 'var(--sy-surface-hover)'};">
                    ${cover
                      ? `<img src="${esc(cover)}" alt="${esc(item.title)}" loading="lazy" />`
                      : `<div style="color:${isVideo ? 'var(--sy-gold-light)' : 'var(--sy-clay)'};">${iconSvg(mIcon, 42)}</div>`}
                    <div style="position:absolute;top:10px;left:10px;display:flex;gap:6px;flex-wrap:wrap;">
                      <span class="sy-pill ${pillCls}">${esc(mediaTypeLabel(item.mediaType))}</span>
                      ${item.durationLabel ? `<span class="sy-pill" style="background:rgba(18,40,32,0.75);color:#FFFFFF;">${esc(item.durationLabel)}</span>` : ''}
                    </div>
                    ${(!isVideo && cover) ? `<button type="button" class="sy-zoom-float-btn" data-st-zoom="${esc(item.id)}" aria-label="Zoom preview">${iconSvg('zoom', 18)}</button>` : ''}
                  </div>
                  <div class="sy-lib-card-body ${isVideo ? 'dark-video' : ''}">
                    <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
                      <span style="font-size:11px;font-weight:700;text-transform:uppercase;color:${isVideo ? 'var(--sy-gold-light)' : 'var(--sy-clay-dark)'};">${esc(item.category)}</span>
                      ${item.dateDisplay ? `<span style="font-size:11px;opacity:0.7;">${esc(item.dateDisplay)}</span>` : ''}
                    </div>
                    <strong style="font-size:17px;line-height:1.25;">${esc(item.title)}</strong>
                    ${(item.description || item.subtitle) ? `
                      <div style="font-size:13px;line-height:1.45;opacity:0.86;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">
                        ${esc(item.description || item.subtitle)}
                      </div>
                    ` : ''}
                    ${item.instructor ? `<div style="font-size:11.5px;font-weight:600;opacity:0.78;margin-top:auto;">By ${esc(item.instructor)}</div>` : ''}
                  </div>
                </article>
              `;
            }).join('')}
          </div>
        `)}
      </div>
    `;

    stageEl.querySelector('#st-sync-btn')?.addEventListener('click', () => handlers.onRefreshLibrary('STUDY'));
    stageEl.querySelector('#st-retry-btn')?.addEventListener('click', () => handlers.onRefreshLibrary('STUDY'));
    stageEl.querySelector('#lib-search-input')?.addEventListener('input', (e) => {
      handlers.onUpdateLibraryFilter('STUDY', { search: e.target.value }, { skipFocusLoss: true });
    });
    stageEl.querySelectorAll('[data-st-type]').forEach((btn) => {
      btn.addEventListener('click', () => handlers.onUpdateLibraryFilter('STUDY', { type: btn.dataset.stType }));
    });
    stageEl.querySelectorAll('[data-st-cat]').forEach((btn) => {
      btn.addEventListener('click', () => handlers.onUpdateLibraryFilter('STUDY', { category: btn.dataset.stCat }));
    });
    stageEl.querySelectorAll('[data-st-zoom]').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const found = items.find((x) => x.id === btn.dataset.stZoom);
        if (found) openZoomImageModal(found.previewImageUrl || found.thumbnailUrl, found.title, found.category, found.description);
      });
    });
    stageEl.querySelectorAll('[data-st-open]').forEach((card) => {
      card.addEventListener('click', () => {
        const found = items.find((x) => x.id === card.dataset.stOpen);
        openItemViewer(found, false, handlers);
      });
    });
  }

  root.SamyukthaLibrariesUI = {
    renderMindfulnessScreen,
    renderStudyScreen,
    closeAllModals
  };
})(typeof window !== 'undefined' ? window : globalThis);
