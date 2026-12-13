/* Samyuktha Yoga Members PWA — Sadhana Progress, Tarot Drops, Archival Album & Quests (100% Roboto) */
(function (root) {
  'use strict';

  const M = root.SamyukthaModels;
  const P = root.SamyukthaPoses;
  const A = root.SamyukthaAudio;

  function esc(val) {
    return String(val ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function svgIcon(name, size = 18) {
    const map = {
      medal: '<path d="M19 5h-2V3H7v2H5c-1.1 0-2 .9-2 2v1c0 2.55 1.92 4.63 4.39 4.94A5.01 5.01 0 0 0 11 15.9V19H7v2h10v-2h-4v-3.1a5.01 5.01 0 0 0 3.61-2.96C19.08 12.63 21 10.55 21 8V7c0-1.1-.9-2-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8zm14 0c0 1.3-.84 2.4-2 2.82V7h2v1z"/>',
      sparkle: '<path d="m19 9 1.25-2.75L23 5l-2.75-1.25L19 1l-1.25 2.75L15 5l2.75 1.25L19 9zm-7.5.5L9 4 6.5 9.5 1 12l5.5 2.5L9 20l2.5-5.5L17 12l-5.5-2.5zM19 15l-1.25 2.75L15 19l2.75 1.25L19 23l1.25-2.75L23 19l-2.75-1.25L19 15z"/>',
      lock: '<path d="M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zm-6 9c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2zm3.1-9H8.9V6c0-1.71 1.39-3.1 3.1-3.1 1.71 0 3.1 1.39 3.1 3.1v2z"/>',
      check: '<path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/>',
      chevronL: '<path d="M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z"/>',
      chevronR: '<path d="M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"/>',
      spa: '<path d="M15.49 9.63c-.18-2.79-1.31-5.51-3.43-7.63-2.14 2.14-3.32 4.86-3.55 7.63 1.28.68 2.46 1.56 3.49 2.63 1.03-1.06 2.21-1.94 3.49-2.63zM12 15.45C9.85 12.17 6.18 10 2 10c0 5.32 3.36 9.82 8.03 11.49.63.23 1.29.4 1.97.51.68-.12 1.33-.29 1.97-.51C18.64 19.82 22 15.32 22 10c-4.18 0-7.85 2.17-10 5.45z"/>',
      flame: '<path d="M13.5.67s.74 2.65.74 4.8c0 2.06-1.35 3.73-3.41 3.73-2.07 0-3.63-1.67-3.63-3.73l.03-.36C5.21 7.51 4 10.62 4 14c0 4.42 3.58 8 8 8s8-3.58 8-8C20 8.61 17.41 3.8 13.5.67z"/>',
      air: '<path d="M14.5 17c0 1.65-1.35 3-3 3s-3-1.35-3-3h2c0 .55.45 1 1 1s1-.45 1-1-.45-1-1-1H2v-2h9.5c1.65 0 3 1.35 3 3zM19 6.5C19 4.57 17.43 3 15.5 3S12 4.57 12 6.5h2c0-.83.67-1.5 1.5-1.5s1.5.67 1.5 1.5S16.33 8 15.5 8H2v2h13.5c1.93 0 3.5-1.57 3.5-3.5z"/>'
    };
    return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">${map[name] || ''}</svg>`;
  }

  function loadClaimedMap() {
    try {
      const parsed = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.PROGRESS_CLAIMS) || '{}');
      return parsed && typeof parsed === 'object' ? parsed : {};
    } catch (_) {
      return {};
    }
  }

  function saveClaimKey(key) {
    const map = loadClaimedMap();
    map[key] = M.toIsoKey(new Date());
    try {
      localStorage.setItem(M.STORAGE_KEYS.PROGRESS_CLAIMS, JSON.stringify(map));
    } catch (_) {}
    return map;
  }

  function loadWeeklyWellnessCounts(weekStartDate) {
    const startKey = M.toIsoKey(weekStartDate);
    const endKey = M.toIsoKey(M.addDays(weekStartDate, 6));
    let breathCount = 0;
    let mindfulCount = 0;

    try {
      const bh = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.BREATHING_HISTORY) || '[]');
      if (Array.isArray(bh)) {
        bh.forEach((entry) => {
          const dk = M.toIsoKey(M.parseFlexibleDate(entry.date || entry.isoDate));
          if (dk && dk >= startKey && dk <= endKey) {
            breathCount += Number(entry.sessions || entry.sessionCount || 1);
          }
        });
      }
    } catch (_) {}

    try {
      const mh = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.MINDFULNESS_HISTORY) || '[]');
      if (Array.isArray(mh)) {
        mh.forEach((entry) => {
          const dk = M.toIsoKey(M.parseFlexibleDate(entry.date || entry.ts));
          if (dk && dk >= startKey && dk <= endKey) mindfulCount++;
        });
      }
    } catch (_) {}

    return { breathCount, mindfulCount };
  }

  function drawAllCardCanvases(containerEl, lookupMap) {
    if (!containerEl || !P?.renderPoseOnCanvas) return;
    containerEl.querySelectorAll('canvas[data-pose-card]').forEach((cv) => {
      const entry = lookupMap.get(cv.dataset.poseCard);
      if (!entry) return;
      const { card, palette } = entry;
      const isClaimed = card.state === 'CLAIMED';
      const isReady = card.state === 'READY';
      cv.width = 240;
      cv.height = 224;
      P.renderPoseOnCanvas(cv, card.poseId, palette, card.flip, isClaimed, isReady, card.rarity.id);
    });
  }

  /* =========================================================================
     CARD UNLOCK & 3D FLIP MODAL (CardUnlockModal.kt)
     ========================================================================= */
  function openCardUnlockModal(card, theme, memberWeekNumber, handlers) {
    const mRoot = document.getElementById('modal-root');
    if (!mRoot || !card) return;
    const palette = theme.palette;

    function renderModal(currentCard, startFlipped) {
      const isReady = currentCard.state === 'READY';
      const isClaimed = currentCard.state === 'CLAIMED';

      mRoot.innerHTML = `
        <div class="sy-modal-backdrop" id="card-unlock-bg" style="background:rgba(8,14,10,0.88);">
          <div class="sy-flip-scene" role="dialog" aria-modal="true" aria-label="${esc(isClaimed ? currentCard.englishName : 'Mystery Yoga Pose')}">
            <div class="sy-flip-card ${startFlipped ? 'flipped' : ''}" id="sy-flip-card-el" style="min-height:485px;">
              <!-- Front Face -->
              <div class="sy-flip-face" style="border-color:${palette.primary};justify-content:space-between;">
                <div style="width:100%;display:flex;align-items:center;justify-content:space-between;gap:8px;">
                  <span class="sy-pill" style="background:${currentCard.rarity.borderStart}24;color:${currentCard.rarity.borderEnd};border:1px solid ${currentCard.rarity.borderStart}80;">
                    ✦ ${esc(currentCard.rarity.label.toUpperCase())} · GEM #${currentCard.cardNumber}
                  </span>
                  <button type="button" class="sy-icon-btn" id="modal-card-close-f" style="width:36px;height:36px;min-width:36px;min-height:36px;" aria-label="Close">✕</button>
                </div>

                <div style="width:210px;height:186px;border-radius:20px;padding:10px;display:flex;align-items:center;justify-content:center;cursor:${isReady ? 'pointer' : 'default'};border:1.5px solid ${isClaimed ? palette.primary : (isReady ? '#C5A367' : '#4A4035')};background:${isClaimed ? palette.surface : (isReady ? 'linear-gradient(135deg,#3A2E1E,#1A1510)' : 'linear-gradient(135deg,#2B2520,#141210)')};" id="front-artwork-trigger">
                  <canvas id="modal-pose-canvas-f" width="240" height="224" style="width:100%;height:100%;display:block;"></canvas>
                </div>

                <div>
                  <h2 style="margin:0;font-size:24px;font-weight:700;color:var(--sy-ink);">
                    ${esc(isClaimed ? currentCard.englishName : (isReady ? 'Ready to Reveal' : 'Mystery Yoga Pose'))}
                  </h2>
                  <div style="font-size:15px;font-style:italic;font-weight:600;color:${isReady ? '#8C6B32' : palette.secondary};margin-top:3px;">
                    ${esc(isClaimed ? currentCard.sanskritName : (isReady ? 'Tap below to unveil & collect' : 'Unrevealed Archival Posture'))}
                  </div>
                </div>

                <div class="sy-meta-cell" style="width:100%;font-size:13px;color:var(--sy-ink-soft);line-height:1.45;">
                  ${esc(isClaimed
                    ? currentCard.meaning
                    : (isReady
                      ? `Tap to reveal this posture and collect +${currentCard.rarity.xp} XP.`
                      : `Attend ${currentCard.remaining} more class${currentCard.remaining === 1 ? '' : 'es'} this week to unlock this posture.`))}
                </div>

                <div style="font-size:11.5px;font-weight:600;color:var(--sy-ink-muted);">
                  Week ${memberWeekNumber} · ${esc(theme.name)}
                </div>

                ${isClaimed ? `
                  <div class="sy-pill sy-pill-active" style="width:100%;justify-content:center;padding:12px;font-size:13px;">
                    ${svgIcon('check', 16)} Collected in Archival Sanctuary
                  </div>
                ` : (isReady ? `
                  <button type="button" class="sy-btn sy-btn-gold sy-btn-block" id="btn-reveal-collect" data-testid="card_reveal_collect_btn">
                    ${svgIcon('sparkle', 18)}
                    <span>Reveal &amp; Collect (+${currentCard.rarity.xp} XP)</span>
                  </button>
                ` : `
                  <div class="sy-pill" style="width:100%;justify-content:center;padding:12px;background:rgba(58,29,18,0.06);color:var(--sy-ink-soft);">
                    ${svgIcon('lock', 15)} Locked · ${currentCard.remaining} more class${currentCard.remaining === 1 ? '' : 'es'} needed
                  </div>
                `)}
              </div>

              <!-- Back Face (Shown after 3D Y-Axis Flip) -->
              <div class="sy-flip-face sy-flip-back" style="border-color:#C5A367;">
                <div style="width:100%;display:flex;align-items:center;justify-content:space-between;gap:8px;">
                  <span class="sy-pill sy-pill-gold">✦ REVEALED · +${currentCard.rarity.xp} XP</span>
                  <button type="button" class="sy-icon-btn" id="modal-card-close-b" style="width:36px;height:36px;min-width:36px;min-height:36px;" aria-label="Close">✕</button>
                </div>

                <div style="width:210px;height:186px;border-radius:20px;padding:10px;border:1.5px solid ${palette.primary};background:${palette.surface};">
                  <canvas id="modal-pose-canvas-b" width="240" height="224" style="width:100%;height:100%;display:block;"></canvas>
                </div>

                <div>
                  <h2 style="margin:0;font-size:24px;font-weight:700;color:var(--sy-ink);">${esc(currentCard.englishName)}</h2>
                  <div style="font-size:15px;font-style:italic;font-weight:600;color:${palette.secondary};margin-top:3px;">${esc(currentCard.sanskritName)}</div>
                </div>

                <div class="sy-meta-cell" style="width:100%;font-size:13px;color:var(--sy-ink-soft);line-height:1.45;">
                  ${esc(currentCard.meaning)}
                </div>

                <div class="sy-pill sy-pill-active" style="width:100%;justify-content:center;padding:12px;font-size:13px;">
                  ${svgIcon('check', 16)} Collected in Archival Sanctuary
                </div>
              </div>
            </div>
          </div>
        </div>
      `;

      const cvF = document.getElementById('modal-pose-canvas-f');
      if (cvF && P?.renderPoseOnCanvas) {
        P.renderPoseOnCanvas(cvF, currentCard.poseId, palette, currentCard.flip, isClaimed, isReady, currentCard.rarity.id);
      }
      const cvB = document.getElementById('modal-pose-canvas-b');
      if (cvB && P?.renderPoseOnCanvas) {
        P.renderPoseOnCanvas(cvB, currentCard.poseId, palette, currentCard.flip, true, false, currentCard.rarity.id);
      }

      const dismiss = () => {
        mRoot.innerHTML = '';
        handlers.onUpdateProgressUi({});
      };
      mRoot.querySelector('#modal-card-close-f')?.addEventListener('click', dismiss);
      mRoot.querySelector('#modal-card-close-b')?.addEventListener('click', dismiss);
      mRoot.querySelector('#card-unlock-bg')?.addEventListener('click', (e) => {
        if (e.target.id === 'card-unlock-bg') dismiss();
      });

      const handleReveal = () => {
        if (currentCard.state !== 'READY') return;
        saveClaimKey(currentCard.id);
        A?.playRewardChime?.();
        const flipEl = document.getElementById('sy-flip-card-el');
        flipEl?.classList.add('flipped');
        handlers.onToast?.(`Revealed ${currentCard.englishName} · +${currentCard.rarity.xp} XP collected`);
        currentCard.state = 'CLAIMED';
      };

      mRoot.querySelector('#btn-reveal-collect')?.addEventListener('click', handleReveal);
      if (isReady) {
        mRoot.querySelector('#front-artwork-trigger')?.addEventListener('click', handleReveal);
      }
    }

    renderModal({ ...card }, false);
  }

  /* =========================================================================
     PROGRESS SCREEN (ProgressScreen.kt)
     ========================================================================= */
  function renderProgressScreen(stageEl, state, handlers) {
    const bundle = state.portalBundle;
    const member = bundle?.member || null;
    const logs = bundle?.attendanceLogs || [];

    const presentKeySet = new Set();
    logs.forEach((l) => {
      if ((l.status || 'PRESENT') === 'PRESENT') {
        const dt = M.parseFlexibleDate(l.date);
        if (dt) presentKeySet.add(M.toIsoKey(dt));
      }
    });
    const presentDatesAsc = Array.from(presentKeySet).sort().map((k) => M.parseFlexibleDate(k)).filter(Boolean);
    const streakStats = M.computeStreaks(presentDatesAsc);

    const nowWeekIdx = M.ProgressEngine.weekIndex(new Date());
    const joinDate = M.parseFlexibleDate(member?.startDate) || presentDatesAsc[0] || new Date();
    const joinWeekIdx = M.ProgressEngine.resolveJoinWeekIndex(joinDate, presentDatesAsc[0]);
    const totalMemberWeeks = Math.max(1, nowWeekIdx - joinWeekIdx + 1);

    const displayWeekIdx = Math.max(
      joinWeekIdx,
      Math.min(nowWeekIdx, typeof state.progressWeekIdx === 'number' ? state.progressWeekIdx : nowWeekIdx)
    );
    const displayMemberWeekNumber = M.ProgressEngine.memberWeekNumber(displayWeekIdx, joinWeekIdx);

    const claimedMap = loadClaimedMap();
    const currentWeek = M.ProgressEngine.buildWeek(presentDatesAsc, claimedMap, displayWeekIdx);
    const { breathCount, mindfulCount } = loadWeeklyWellnessCounts(currentWeek.startDate);
    const playerStats = M.ProgressEngine.computeStats(claimedMap);
    const evaluatedQuests = M.ProgressEngine.evaluateQuests(currentWeek, streakStats.currentStreak, breathCount, mindfulCount, claimedMap);
    const countdownLabel = M.ProgressEngine.nextDropCountdownLabel(displayWeekIdx);

    const subTab = state.progressSubTab || 'DROP';
    const canvasLookup = new Map();

    // Build album weeks
    const albumWeeks = [];
    const rarityCounts = { COMMON: 0, RARE: 0, EPIC: 0, LEGENDARY: 0 };
    for (let w = nowWeekIdx; w >= joinWeekIdx; w--) {
      const ws = M.ProgressEngine.buildWeek(presentDatesAsc, claimedMap, w);
      albumWeeks.push(ws);
      ws.cards.forEach((c) => {
        if (c.state === 'CLAIMED') rarityCounts[c.rarity.id] = (rarityCounts[c.rarity.id] || 0) + 1;
      });
    }

    const canPrev = displayWeekIdx > joinWeekIdx;
    const canNext = displayWeekIdx < nowWeekIdx;

    stageEl.innerHTML = `
      <div class="sy-portal-stack" data-testid="progress_screen_list">
        <!-- Sanctuary XP Rank Crest Hero -->
        <section class="sy-progress-hero">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;">
            <div style="display:flex;align-items:center;gap:12px;">
              <div style="width:52px;height:52px;border-radius:50%;background:radial-gradient(circle,#C5A367,#8C6B32);border:1.5px solid #FFECB3;display:flex;align-items:center;justify-content:center;color:#142B22;">
                ${svgIcon('medal', 28)}
              </div>
              <div>
                <div style="font-size:11px;font-weight:700;letter-spacing:1.2px;color:var(--sy-gold-light);">
                  SADHANA RANK · LVL ${playerStats.level}
                </div>
                <div style="font-size:26px;font-weight:700;color:#FFFFFF;line-height:1.15;">${esc(playerStats.rankTitle)}</div>
              </div>
            </div>
            <span class="sy-pill" style="background:rgba(255,255,255,0.1);border:1px solid rgba(197,163,103,0.5);color:var(--sy-gold-light);padding:7px 14px;">
              ${svgIcon('medal', 15)} ${playerStats.cardsCollected} Cards
            </span>
          </div>

          <div style="background:rgba(255,255,255,0.06);border-radius:12px;padding:7px 12px;font-size:13px;font-style:italic;color:var(--sy-gold-light);display:flex;align-items:center;gap:8px;">
            <span>✦</span>
            <span>Sthira Sukham Asanam · Steady &amp; Joyful in Practice</span>
          </div>

          <div>
            <div style="display:flex;justify-content:space-between;font-size:12px;margin-bottom:6px;">
              <strong style="color:#FFFFFF;">Total XP ${playerStats.xp}</strong>
              <span style="color:var(--sy-gold-light);">Next Rank: ${playerStats.nextXp} XP</span>
            </div>
            <div style="width:100%;height:8px;border-radius:999px;background:rgba(255,255,255,0.14);overflow:hidden;">
              <div style="width:${Math.round(playerStats.levelFraction * 100)}%;height:100%;border-radius:999px;background:linear-gradient(90deg,#FFECB3,#C5A367,#8C6B32,#FFE082);"></div>
            </div>
          </div>
        </section>

        <!-- Segmented Tab Row -->
        <div class="sy-progress-tabs" role="tablist">
          ${[
            { id: 'DROP', label: 'Weekly Drop', badge: currentWeek.readyCount },
            { id: 'ALBUM', label: 'Card Album', badge: 0 },
            { id: 'QUESTS', label: 'Quests & XP', badge: evaluatedQuests.filter((q) => q.isDone && !q.isClaimed).length }
          ].map((t) => `
            <button type="button" role="tab" aria-selected="${subTab === t.id}" class="sy-progress-tab-btn ${subTab === t.id ? 'active' : ''}" data-prog-tab="${t.id}" data-testid="progress_tab_${t.id.toLowerCase()}">
              <span>${esc(t.label)}</span>
              ${t.badge > 0 ? `<span class="sy-pill" style="background:var(--sy-gold);color:#122820;padding:1px 6px;margin-left:4px;">${t.badge}</span>` : ''}
            </button>
          `).join('')}
        </div>

        ${subTab === 'DROP' ? (() => {
          const pal = currentWeek.theme.palette;
          return `
            <!-- Celestial Theme Header Card -->
            <section class="sy-card" style="background:${pal.surface};border-color:${pal.primary}70;display:flex;flex-direction:column;gap:14px;">
              <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
                <button type="button" class="sy-icon-btn" id="prog-prev-week" ${canPrev ? '' : 'disabled'} data-testid="progress_week_prev" aria-label="Previous week">
                  ${svgIcon('chevronL', 20)}
                </button>
                <div style="text-align:center;">
                  <div style="font-size:11px;font-weight:700;letter-spacing:1.2px;color:${pal.secondary};">WEEK ${displayMemberWeekNumber} OF ${totalMemberWeeks}</div>
                  <div style="font-size:13px;font-weight:600;color:var(--sy-ink-soft);">${esc(currentWeek.dateRangeLabel)}</div>
                  ${displayWeekIdx !== nowWeekIdx ? `
                    <button type="button" class="sy-btn sy-btn-soft sy-btn-compact" id="prog-jump-now" style="margin-top:4px;min-height:28px;font-size:11px;">
                      Jump to Current Week
                    </button>
                  ` : ''}
                </div>
                <button type="button" class="sy-icon-btn" id="prog-next-week" ${canNext ? '' : 'disabled'} data-testid="progress_week_next" aria-label="Next week">
                  ${svgIcon('chevronR', 20)}
                </button>
              </div>

              <div style="text-align:center;">
                <div style="font-size:26px;font-weight:700;color:${pal.ink};">✦ ${esc(currentWeek.theme.name)} ✦</div>
                <div style="font-size:15px;font-style:italic;color:var(--sy-ink-soft);margin-top:2px;">${esc(currentWeek.theme.tagline)}</div>
              </div>

              <!-- 5-Class Lotus Attendance Beads -->
              <div class="sy-meta-cell" style="background:rgba(255,255,255,0.88);padding:12px 14px;">
                <div style="display:flex;justify-content:space-between;gap:8px;flex-wrap:wrap;font-size:12px;margin-bottom:8px;">
                  <strong style="color:var(--sy-ink);">Weekly Attendance (${currentWeek.classCount}/5 Classes)</strong>
                  <span style="font-weight:700;color:${pal.secondary};">Next Drop: ${esc(countdownLabel)}</span>
                </div>
                <div style="display:grid;grid-template-columns:repeat(5,minmax(0,1fr));gap:8px;">
                  ${[1, 2, 3, 4, 5].map((bead) => {
                    const hit = bead <= currentWeek.classCount;
                    return `
                      <div style="height:30px;border-radius:8px;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:700;background:${hit ? 'linear-gradient(180deg,#2E6F56,#1B4E3C)' : 'var(--sy-surface-hover)'};color:${hit ? '#D1FAE5' : 'var(--sy-ink-muted)'};border:1px solid ${hit ? '#8CE3C3' : 'var(--sy-border)'};">
                        ${hit ? svgIcon('check', 16) : bead}
                      </div>
                    `;
                  }).join('')}
                </div>
              </div>
            </section>

            <!-- 4 Weekly Drop Cards -->
            <div style="display:flex;flex-direction:column;gap:12px;">
              ${currentWeek.cards.map((card) => {
                const isReady = card.state === 'READY';
                const isClaimed = card.state === 'CLAIMED';
                const cvKey = `drop_${card.id}`;
                canvasLookup.set(cvKey, { card, palette: pal });
                return `
                  <article class="sy-card" style="padding:14px;display:flex;align-items:center;gap:14px;cursor:pointer;background:${isReady ? pal.surface : 'var(--sy-card-surface)'};border-color:${isReady ? '#C5A367' : (isClaimed ? 'rgba(46,111,86,0.5)' : 'var(--sy-border)')};" data-inspect-card="${esc(card.id)}" data-week-idx="${currentWeek.weekIndex}" data-testid="progress_card_row_${esc(card.id)}">
                    <div style="width:74px;height:66px;border-radius:14px;padding:3px;flex-shrink:0;background:${isClaimed ? pal.surface : (isReady ? '#2C2318' : '#1E1A17')};border:1.2px solid ${isClaimed ? pal.primary : (isReady ? '#C5A367' : '#3E362E')};">
                      <canvas data-pose-card="${esc(cvKey)}" style="width:100%;height:100%;display:block;"></canvas>
                    </div>
                    <div style="flex:1;min-width:0;">
                      <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;margin-bottom:3px;">
                        <span class="sy-pill" style="background:${card.rarity.borderStart}22;color:${card.rarity.borderEnd};border:1px solid ${card.rarity.borderStart}70;font-size:10px;">
                          ${esc(card.rarity.label.toUpperCase())} · ${card.rarity.classesNeeded} CLASSES
                        </span>
                        <span style="font-size:11px;font-weight:700;color:#8C6B32;">+${card.rarity.xp} XP</span>
                      </div>
                      <div style="font-size:17px;font-weight:700;color:var(--sy-ink);">
                        ${esc(isClaimed ? card.englishName : (isReady ? 'Ready to Reveal' : 'Locked Yoga Posture'))}
                      </div>
                      <div style="font-size:13px;font-style:italic;color:${isClaimed ? pal.secondary : (isReady ? '#8C6B32' : 'var(--sy-ink-muted)')};">
                        ${esc(isClaimed ? card.sanskritName : (isReady ? 'Tap to reveal & collect' : `Attend ${card.remaining} more class${card.remaining === 1 ? '' : 'es'} to unlock`))}
                      </div>
                    </div>
                    <div style="flex-shrink:0;">
                      ${isClaimed ? `<span class="sy-pill sy-pill-active">${svgIcon('check', 14)} Claimed</span>` : (isReady ? `
                        <span class="sy-btn sy-btn-gold sy-btn-compact">${svgIcon('sparkle', 14)} Reveal</span>
                      ` : `
                        <span class="sy-icon-btn" style="width:38px;height:38px;min-width:38px;min-height:38px;" aria-hidden="true">${svgIcon('lock', 16)}</span>
                      `)}
                    </div>
                  </article>
                `;
              }).join('')}
            </div>
          `;
        })() : (subTab === 'ALBUM' ? `
          <section class="sy-card" style="display:flex;flex-direction:column;gap:12px;">
            <div>
              <h2 class="sy-section-title">Samyuktha Archival Album</h2>
              <p class="sy-section-sub">Your timeless chronicle of yogic postures and weekly milestones.</p>
            </div>
            <div class="sy-rarity-strip">
              ${M.CARD_RARITIES.map((r) => `
                <div class="sy-meta-cell" style="text-align:center;background:${r.borderStart}1F;border-color:${r.borderStart}75;">
                  <div style="font-size:18px;font-weight:700;color:${r.borderEnd};">${rarityCounts[r.id] || 0}</div>
                  <div style="font-size:11px;font-weight:600;color:var(--sy-ink-muted);">${esc(r.label)}</div>
                </div>
              `).join('')}
            </div>
          </section>

          <div style="display:flex;flex-direction:column;gap:12px;">
            ${albumWeeks.map((ws) => {
              const wkNum = M.ProgressEngine.memberWeekNumber(ws.weekIndex, joinWeekIdx);
              const collectedHere = ws.cards.filter((c) => c.state === 'CLAIMED').length;
              const pal = ws.theme.palette;
              return `
                <section class="sy-card" style="border-color:${pal.primary}55;display:flex;flex-direction:column;gap:12px;">
                  <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
                    <div>
                      <strong style="font-size:16px;color:${pal.secondary};">Week ${wkNum} · ${esc(ws.theme.name)}</strong>
                      <div style="font-size:11.5px;color:var(--sy-ink-muted);">${esc(ws.dateRangeLabel)}</div>
                    </div>
                    <span class="sy-pill" style="background:${pal.primary}20;color:${pal.secondary};">${collectedHere} / 4 Collected</span>
                  </div>
                  <div class="sy-album-mini-grid">
                    ${ws.cards.map((card) => {
                      const isClaimed = card.state === 'CLAIMED';
                      const isReady = card.state === 'READY';
                      const cvKey = `alb_${card.id}`;
                      canvasLookup.set(cvKey, { card, palette: pal });
                      return `
                        <button type="button" class="sy-album-mini-tile" style="background:${isClaimed ? pal.surface : (isReady ? `${pal.primary}30` : '#1E1A17')};border-color:${isClaimed ? pal.primary : (isReady ? '#C5A367' : '#38312B')};" data-inspect-card="${esc(card.id)}" data-week-idx="${ws.weekIndex}">
                          <div style="width:52px;height:48px;">
                            <canvas data-pose-card="${esc(cvKey)}" style="width:100%;height:100%;display:block;"></canvas>
                          </div>
                          <span style="font-size:10px;font-weight:700;color:${isClaimed ? pal.secondary : 'rgba(255,255,255,0.75)'};">${esc(card.rarity.label.toUpperCase().slice(0, 3))}</span>
                        </button>
                      `;
                    }).join('')}
                  </div>
                </section>
              `;
            }).join('')}
          </div>
        ` : `
          <section class="sy-card">
            <h2 class="sy-section-title">Weekly Sadhana Quests</h2>
            <p class="sy-section-sub">Daily devotion, mindful breathing, and regular asana practice grant bonus XP to elevate your yogic rank.</p>
          </section>

          <div style="display:flex;flex-direction:column;gap:12px;">
            ${evaluatedQuests.map((q) => {
              const pct = Math.min(100, Math.round((q.current / Math.max(1, q.spec.target)) * 100));
              const qIcon = q.spec.id === 'studio' ? 'medal' : (q.spec.id === 'flame' ? 'flame' : (q.spec.id === 'breath' ? 'air' : 'spa'));
              return `
                <article class="sy-card" style="background:${q.isDone && !q.isClaimed ? '#FFFDF5' : 'var(--sy-card-surface)'};border-color:${q.isDone && !q.isClaimed ? '#C5A367' : 'var(--sy-border)'};display:flex;flex-direction:column;gap:12px;">
                  <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
                    <div style="display:flex;align-items:center;gap:12px;flex:1;">
                      <div class="sy-quest-icon-badge" style="background:${q.isDone ? '#E9D8B4' : 'var(--sy-cream)'};color:${q.isDone ? '#8C6B32' : 'var(--sy-clay)'};border:1px solid ${q.isDone ? '#C5A367' : 'var(--sy-border)'};">
                        ${svgIcon(qIcon, 22)}
                      </div>
                      <div>
                        <strong style="font-size:16px;color:var(--sy-ink);">${esc(q.spec.title)}</strong>
                        <div style="font-size:12.5px;color:var(--sy-ink-soft);margin-top:2px;">${esc(q.spec.description)}</div>
                      </div>
                    </div>
                    <span class="sy-pill sy-pill-gold">+${q.spec.xp} XP</span>
                  </div>

                  <div>
                    <div style="display:flex;justify-content:space-between;font-size:11.5px;font-weight:700;margin-bottom:5px;color:var(--sy-ink-muted);">
                      <span>Progress: ${q.current} / ${q.spec.target}</span>
                      <span style="color:${q.isDone ? '#2E6F56' : 'var(--sy-ink-muted)'};">${pct}%</span>
                    </div>
                    <div style="width:100%;height:7px;border-radius:999px;background:#EBE6DC;overflow:hidden;">
                      <div style="width:${pct}%;height:100%;border-radius:999px;background:${q.isDone ? 'linear-gradient(90deg,#2E6F56,#48BB78)' : 'linear-gradient(90deg,#B45433,#D4883A)'};"></div>
                    </div>
                  </div>

                  ${q.isDone && !q.isClaimed ? `
                    <button type="button" class="sy-btn sy-btn-gold sy-btn-block" data-claim-quest="${esc(q.claimKey)}" data-quest-xp="${q.spec.xp}" data-quest-title="${esc(q.spec.title)}">
                      ${svgIcon('sparkle', 18)} Claim Sadhana Reward (+${q.spec.xp} XP)
                    </button>
                  ` : (q.isClaimed ? `
                    <div class="sy-pill sy-pill-active" style="width:100%;justify-content:center;padding:10px;font-size:13px;">
                      ${svgIcon('check', 16)} Completed &amp; Blessed
                    </div>
                  ` : '')}
                </article>
              `;
            }).join('')}
          </div>
        `)}
      </div>
    `;

    drawAllCardCanvases(stageEl, canvasLookup);

    stageEl.querySelectorAll('[data-prog-tab]').forEach((btn) => {
      btn.addEventListener('click', () => handlers.onUpdateProgressUi({ progressSubTab: btn.dataset.progTab }));
    });

    stageEl.querySelector('#prog-prev-week')?.addEventListener('click', () => {
      if (canPrev) handlers.onUpdateProgressUi({ progressWeekIdx: displayWeekIdx - 1 });
    });
    stageEl.querySelector('#prog-next-week')?.addEventListener('click', () => {
      if (canNext) handlers.onUpdateProgressUi({ progressWeekIdx: displayWeekIdx + 1 });
    });
    stageEl.querySelector('#prog-jump-now')?.addEventListener('click', () => {
      handlers.onUpdateProgressUi({ progressWeekIdx: nowWeekIdx });
    });

    stageEl.querySelectorAll('[data-inspect-card]').forEach((el) => {
      el.addEventListener('click', () => {
        const wIdx = Number(el.dataset.weekIdx);
        const targetSet = wIdx === currentWeek.weekIndex ? currentWeek : albumWeeks.find((a) => a.weekIndex === wIdx);
        const foundCard = targetSet?.cards?.find((c) => c.id === el.dataset.inspectCard);
        if (foundCard) {
          openCardUnlockModal(foundCard, targetSet.theme, M.ProgressEngine.memberWeekNumber(wIdx, joinWeekIdx), handlers);
        }
      });
    });

    stageEl.querySelectorAll('[data-claim-quest]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const key = btn.dataset.claimQuest;
        const xp = btn.dataset.questXp;
        const title = btn.dataset.questTitle;
        saveClaimKey(key);
        A?.playRewardChime?.();
        handlers.onToast?.(`Blessed "${title}" · +${xp} XP collected`);
        handlers.onUpdateProgressUi({});
      });
    });
  }

  root.SamyukthaProgressUI = {
    renderProgressScreen
  };
})(typeof window !== 'undefined' ? window : globalThis);
