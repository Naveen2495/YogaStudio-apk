/* Samyuktha Yoga Members PWA — Guided Breathing Studio (Android Jetpack Compose 1:1 Parity, 100% Roboto Sans-Serif) */
(function (root) {
  'use strict';

  const M = root.SamyukthaModels;
  const A = root.SamyukthaAudio;
  const P = root.SamyukthaPoses;

  const MINUTES_PRESETS = [2, 5, 10];
  const PROGRESSIVE_CHIPS = [5, 10, 15, 20, 30];
  const NON_COMBO_EXERCISES = M.ALL_BREATH_EXERCISES.filter((e) => !e.isCombo);

  function loadSettings() {
    try {
      const s = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.BREATHING_SETTINGS) || 'null');
      if (s && typeof s === 'object') return s;
    } catch (_) {}
    return null;
  }

  function defaultSettings() {
    return {
      selectedPresetId: 'coherent-5-5',
      voiceEnabled: true,
      voiceVolume: 0.85,
      voiceTrackId: 'studio-multi-speaker',
      ambienceEnabled: false,
      ambienceVolume: 0.55,
      ambienceTrackId: '432hz-tanpura',
      focusMode: false,
      customCadence: { inhale: 4, holdIn: 2, exhale: 6, holdOut: 2 },
      progressive: { enabled: false, growthPercentPerCycle: 10, maxScaleMultiplier: 2.5, target: 'ALL' },
      cardMinutes: {
        'coherent-5-5': 5,
        'relax-4-7-8': 5,
        'box-4-4-4-4': 5,
        'harmony-7-7': 5,
        'clear-mind-3-9': 5,
        'calming-6-9': 5,
        'anti-stress-9-2': 3,
        'triple-breath': 3,
        'double-breath': 3,
        'custom': 5
      },
      comboSteps: [
        { stepId: 'c1', exerciseId: 'double-breath', minutes: 2 },
        { stepId: 'c2', exerciseId: 'coherent-5-5', minutes: 3 },
        { stepId: 'c3', exerciseId: 'relax-4-7-8', minutes: 2 }
      ]
    };
  }

  let bState = Object.assign(defaultSettings(), loadSettings() || {});
  if (!bState.cardMinutes) bState.cardMinutes = defaultSettings().cardMinutes;
  if (!bState.progressive) bState.progressive = defaultSettings().progressive;
  if (!Array.isArray(bState.comboSteps) || !bState.comboSteps.length) bState.comboSteps = defaultSettings().comboSteps;

  function saveSettings() {
    try {
      localStorage.setItem(M.STORAGE_KEYS.BREATHING_SETTINGS, JSON.stringify(bState));
    } catch (_) {}
  }

  /* ---------- Compact SVG Icons ---------- */
  function svgIcon(name, size = 14) {
    const paths = {
      eye: '<path d="M12 4.5C7 4.5 2.73 7.61 1 12c1.73 4.39 6 7.5 11 7.5s9.27-3.11 11-7.5c-1.73-4.39-6-7.5-11-7.5zM12 17c-2.76 0-5-2.24-5-5s2.24-5 5-5 5 2.24 5 5-2.24 5-5 5zm0-8c-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3-1.34-3-3-3z"/>',
      'eye-off': '<path d="M12 7c2.76 0 5 2.24 5 5 0 .65-.13 1.26-.36 1.83l2.92 2.92c1.51-1.26 2.7-2.89 3.43-4.75-1.73-4.39-6-7.5-11-7.5-1.4 0-2.74.25-3.98.7l2.16 2.16C10.74 7.13 11.35 7 12 7zM2 4.27l2.28 2.28.46.46A11.8 11.8 0 0 0 1 12c1.73 4.39 6 7.5 11 7.5 1.55 0 3.03-.3 4.38-.84l.42.42L19.73 22 21 20.73 3.27 3 2 4.27zM7.53 9.8l1.55 1.55c-.05.21-.08.43-.08.65 0 1.66 1.34 3 3 3 .22 0 .44-.03.65-.08l1.55 1.55c-.67.33-1.41.53-2.2.53-2.76 0-5-2.24-5-5 0-.79.2-1.53.53-2.2z"/>',
      phone: '<path d="M6.62 10.79a15.05 15.05 0 0 0 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z"/>',
      'vol-on': '<path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"/>',
      'vol-off': '<path d="M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51A8.8 8.8 0 0 0 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3 3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06a8.99 8.99 0 0 0 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4 9.91 6.09 12 8.18V4z"/>',
      music: '<path d="M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z"/>',
      'music-off': '<path d="M4.27 3 3 4.27l9 9v.28c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4v-1.73L19.73 21 21 19.73 4.27 3zM14 7h4V3h-6v5.18l2 2V7z"/>',
      'chev-d': '<path d="M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6z"/>',
      'chev-l': '<path d="M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z"/>',
      'chev-r': '<path d="M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"/>',
      check: '<path d="M9 16.17 4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>',
      'check-circle': '<path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/>',
      fullscreen: '<path d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/>',
      'fullscreen-exit': '<path d="M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z"/>',
      play: '<path d="M8 5v14l11-7z"/>',
      pause: '<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>',
      refresh: '<path d="M17.65 6.35A7.958 7.958 0 0 0 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08A5.99 5.99 0 0 1 12 18c-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"/>',
      skip: '<path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/>',
      add: '<path d="M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"/>',
      up: '<path d="M7.41 15.41 12 10.83l4.59 4.58L18 14l-6-6-6 6z"/>',
      down: '<path d="M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6z"/>',
      close: '<path d="M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"/>',
      trend: '<path d="M16 6l2.29 2.29-4.88 4.88-4-4L2 16.59 3.41 18l6-6 4 4 6.3-6.29L22 12V6z"/>',
      calendar: '<path d="M19 3h-1V1h-2v2H8V1H6v2H5c-1.11 0-1.99.9-1.99 2L3 19a2 2 0 0 0 2 2h14c1.1 0 2-.9 2-2V5c0-1.1-.9-2-2-2zm0 16H5V8h14v11z"/>',
      fire: '<path d="M13.5.67s.74 2.65.74 4.8c0 2.06-1.35 3.73-3.41 3.73-2.07 0-3.63-1.67-3.63-3.73l.03-.36C5.21 7.51 4 10.62 4 14c0 4.42 3.58 8 8 8s8-3.58 8-8C20 8.61 17.41 3.8 13.5.67zM11.71 19c-1.78 0-3.22-1.4-3.22-3.14 0-1.62 1.05-2.76 2.81-3.12 1.77-.36 3.6-1.21 4.62-2.58.39 1.29.59 2.65.59 4.04 0 2.65-2.15 4.8-4.8 4.8z"/>',
      spa: '<path d="M15.49 9.63c-.18-2.79-1.31-5.51-3.43-7.63-2.14 2.14-3.32 4.86-3.55 7.63 1.28.68 2.46 1.56 3.49 2.63 1.03-1.06 2.21-1.94 3.49-2.63zM12 15.45C9.85 12.17 6.18 10 2 10c0 5.32 3.36 9.82 8.03 11.49.63.23 1.29.4 1.97.51.68-.12 1.33-.29 1.97-.51C18.64 19.82 22 15.32 22 10c-4.18 0-7.85 2.17-10 5.45z"/>'
    };
    return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">${paths[name] || ''}</svg>`;
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function hexToRgba(color, alpha) {
    if (!color || typeof color !== 'string') return `rgba(255,255,255,${alpha})`;
    const c = color.trim();
    if (c.startsWith('#')) {
      let hex = c.slice(1);
      if (hex.length === 3) hex = hex.split('').map((ch) => ch + ch).join('');
      if (hex.length === 6) {
        const r = parseInt(hex.slice(0, 2), 16);
        const g = parseInt(hex.slice(2, 4), 16);
        const b = parseInt(hex.slice(4, 6), 16);
        return `rgba(${r},${g},${b},${alpha})`;
      }
    }
    const m = c.match(/rgba?\(([^)]+)\)/i);
    if (m) {
      const parts = m[1].split(',').map((s) => parseFloat(s.trim()));
      if (parts.length >= 3) {
        const baseA = parts.length >= 4 && !Number.isNaN(parts[3]) ? parts[3] : 1;
        return `rgba(${Math.round(parts[0])},${Math.round(parts[1])},${Math.round(parts[2])},${(baseA * alpha).toFixed(3)})`;
      }
    }
    return color;
  }

  function cardSurfaceBg(theme) {
    return `radial-gradient(circle at 50% 42%, ${theme.surfaceGlow} 0%, transparent 72%), linear-gradient(180deg, ${theme.surfaceTop}, ${theme.surfaceMid}, ${theme.surfaceBottom})`;
  }

  /* ---------- Practice History & Calendar Store ---------- */
  function loadPracticeHistoryMap() {
    try {
      const parsed = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.BREATHING_HISTORY) || '{}');
      return parsed && typeof parsed === 'object' ? parsed : {};
    } catch (_) {
      return {};
    }
  }

  function recordCompletedPractice(exerciseName, minutesCount) {
    const map = loadPracticeHistoryMap();
    const todayKey = M.toIsoKey(new Date());
    const prev = map[todayKey] || { dateKey: todayKey, sessions: 0, minutes: 0, exerciseNames: [] };
    const names = Array.isArray(prev.exerciseNames) ? prev.exerciseNames.slice() : [];
    if (exerciseName && !names.includes(exerciseName)) names.push(exerciseName);
    map[todayKey] = {
      dateKey: todayKey,
      sessions: (Number(prev.sessions) || 0) + 1,
      minutes: (Number(prev.minutes) || 0) + Math.max(1, Number(minutesCount) || 1),
      exerciseNames: names
    };
    try { localStorage.setItem(M.STORAGE_KEYS.BREATHING_HISTORY, JSON.stringify(map)); } catch (_) {}
  }

  function computePracticeMetrics(historyMap) {
    const practicedDates = [];
    let totalSessions = 0;
    let totalMinutes = 0;
    Object.keys(historyMap || {}).forEach((k) => {
      const rec = historyMap[k];
      if (!rec) return;
      const s = Number(rec.sessions) || 0;
      const m = Number(rec.minutes) || 0;
      if (s > 0 || m > 0) {
        totalSessions += s;
        totalMinutes += m;
        const d = M.parseFlexibleDate(k);
        if (d) practicedDates.push(d);
      }
    });
    practicedDates.sort((a, b) => a.getTime() - b.getTime());
    const streaks = M.computeStreaks(practicedDates, new Date());

    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const dowMon0 = (today.getDay() + 6) % 7;
    const mon = M.addDays(today, -dowMon0);
    const dayLabels = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
    const weekly = dayLabels.map((lbl, idx) => {
      const d = M.addDays(mon, idx);
      const dk = M.toIsoKey(d);
      const rec = historyMap[dk];
      return {
        dateKey: dk,
        dayLabel: lbl,
        isToday: dk === M.toIsoKey(today),
        minutes: Number(rec?.minutes) || 0,
        sessions: Number(rec?.sessions) || 0
      };
    });

    return {
      totalSessions,
      totalMinutes,
      currentStreak: streaks.currentStreak,
      longestStreak: streaks.longestStreak,
      practicedCount: practicedDates.length,
      practicedDates,
      weekly
    };
  }

  /* ---------- Runtime State ---------- */
  const runtime = {
    activeRunningId: null,
    fullscreenId: null,
    runStartEpochMs: 0,
    elapsedById: {},
    completedById: {},
    lastCueById: {},
    lastComboGapActive: false,
    lastComboStepIndex: -1,
    openMenu: null,
    rafId: null,
    selectedCalendarMonthKey: null,
    selectedCalendarDayKey: M.toIsoKey(new Date()),
    lastStageEl: null,
    lastAppState: null,
    lastHandlers: null,
    docListenerAttached: false
  };

  function liveElapsedFor(cardId) {
    const base = runtime.elapsedById[cardId] || 0;
    if (runtime.activeRunningId === cardId && runtime.runStartEpochMs > 0) {
      return base + Math.max(0, performance.now() - runtime.runStartEpochMs);
    }
    return base;
  }

  function exerciseById(id) {
    return M.ALL_BREATH_EXERCISES.find((e) => e.id === id) || M.ALL_BREATH_EXERCISES[0];
  }

  function effectiveCardData(cardId, elapsedMs) {
    const spec = exerciseById(cardId);
    if (spec.isCombo) {
      const cs = M.BreathMath.resolveComboState(bState.comboSteps, elapsedMs);
      const totalMs = Math.max(1000, M.BreathMath.totalComboDurationMs(bState.comboSteps));
      const activeEx = cs.activeExercise;
      const activeCadence = activeEx.isCustom ? bState.customCadence : activeEx.cadence;
      const activeProg = activeEx.isCustom ? bState.progressive : { enabled: false };
      return {
        spec,
        activeEx,
        theme: activeEx.theme,
        cadence: activeCadence,
        progressive: activeProg,
        totalMs,
        stepElapsedMs: cs.stepElapsedMs,
        stepTotalMs: cs.stepTotalMs,
        comboSnapshot: cs,
        minutes: Math.max(1, Math.round(totalMs / 60000))
      };
    }
    const mins = Number(bState.cardMinutes[cardId]) || spec.defaultMinutes || 5;
    return {
      spec,
      activeEx: spec,
      theme: spec.theme,
      cadence: spec.isCustom ? bState.customCadence : spec.cadence,
      progressive: spec.isCustom ? bState.progressive : { enabled: false },
      totalMs: mins * 60000,
      stepElapsedMs: elapsedMs,
      stepTotalMs: mins * 60000,
      comboSnapshot: null,
      minutes: mins
    };
  }

  function cadenceHeaderLabel(spec, cadence, progressive) {
    if (spec.patternType === 'DOUBLE_BREATH') return 'Double breath in · long sigh out';
    if (spec.patternType === 'TRIPLE_SIPS') return 'Three little sips in · one long breath out';
    if (spec.isCustom && progressive?.enabled) {
      return `${M.BreathMath.formatWaveHeadline(cadence)} · +${progressive.growthPercentPerCycle}%/breath`;
    }
    return M.BreathMath.formatWaveHeadline(cadence);
  }

  function progressivePreviewText(cadence, progressive) {
    const cycles = [0, 1, 2, 4];
    return cycles.map((idx) => {
      const phs = M.BreathMath.getCyclePhases(cadence, idx, progressive);
      const total = M.BreathMath.formatSecondsTag(phs.reduce((s, p) => s + p.durationSec, 0));
      const inSec = M.BreathMath.formatSecondsTag(phs.find((p) => p.phase === 'INHALE')?.durationSec || 0);
      const outSec = M.BreathMath.formatSecondsTag(phs.find((p) => p.phase === 'EXHALE')?.durationSec || 0);
      return `B${idx + 1}: ${inSec}s/${outSec}s (${total}s)`;
    }).join('  ·  ');
  }

  function stopSession() {
    if (runtime.activeRunningId) {
      const id = runtime.activeRunningId;
      runtime.elapsedById[id] = liveElapsedFor(id);
      runtime.activeRunningId = null;
      runtime.runStartEpochMs = 0;
    }
    if (runtime.rafId) {
      cancelAnimationFrame(runtime.rafId);
      runtime.rafId = null;
    }
    A.stopCycleLoop();
    A.stopAmbience();
  }

  function syncAudioState() {
    A.setVoiceVolume(bState.voiceVolume);
    A.setAmbienceVolume(bState.ambienceVolume);
    A.syncAmbience(Boolean(bState.ambienceEnabled), bState.ambienceTrackId, bState.ambienceVolume);
    if (!bState.ambienceEnabled) A.stopAmbience();
  }

  /* ---------- Exact Live Prompt Text Calculation (BreathingExerciseCard & ComboBreathingCard) ---------- */
  function computePromptStrings(cardId, eff, snap, elapsedMs, isRunning, isCompleted) {
    if (eff.spec.isCombo) {
      const cs = eff.comboSnapshot;
      const totalMin = Math.max(1, Math.round(eff.totalMs / 60000));
      const s = snap || M.BreathMath.computeSnapshot(
        cs?.stepElapsedMs || 0,
        eff.cadence,
        eff.progressive,
        eff.activeEx.patternType === 'TRIPLE_SIPS',
        eff.activeEx.patternType === 'DOUBLE_BREATH'
      );
      const stepLeft = M.BreathMath.formatClock(Math.max(0, (cs?.stepRemainingMs || 0) / 1000));
      const gapSec = Math.max(1, Math.ceil((cs?.gapRemainingMs || 0) / 1000));
      const isIdleStart = !isRunning && !isCompleted && !cs?.isInTransitionGap && (s.phaseProgress === 0) && elapsedMs === 0;

      let headline;
      if (isCompleted) headline = 'Combo complete';
      else if (cs?.isInTransitionGap) headline = 'Next exercise';
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH' && isIdleStart) headline = 'Breathe in... top up... sigh';
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_in') headline = 'Breathe in';
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_topup') headline = 'Top up';
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH') headline = 'Sigh it out';
      else if (eff.activeEx.patternType === 'TRIPLE_SIPS' && isIdleStart) headline = 'Sip, sip, sip...';
      else if (eff.activeEx.patternType === 'TRIPLE_SIPS' && s.sipStep != null) headline = 'sip';
      else if (eff.activeEx.patternType === 'TRIPLE_SIPS') headline = 'release';
      else if (isIdleStart) headline = 'Ready for sequence';
      else headline = (M.BREATH_PHASE_META[s.phase] || M.BREATH_PHASE_META.INHALE).promptTitle;

      let countdown;
      if (isCompleted) countdown = 'Done';
      else if (cs?.isInTransitionGap) countdown = `${gapSec}s`;
      else if (isIdleStart) countdown = `${Math.ceil(s.phaseRemainingSec || 0)}s`;
      else countdown = `${Math.max(1, Math.ceil(s.phaseRemainingSec || 0))}s`;

      let cue;
      if (isCompleted) cue = `You completed all ${bState.comboSteps.length} steps (${totalMin} min)`;
      else if (cs?.isInTransitionGap) cue = `Rest & prepare for ${cs.nextExercise?.name || eff.activeEx.name}`;
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH' && isIdleStart) cue = 'A full breath through the nose, one more short sniff, then long sigh out';
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_in') cue = 'a full breath through the nose';
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_topup') cue = 'one more short sniff';
      else if (eff.activeEx.patternType === 'DOUBLE_BREATH') cue = 'slow and long through the mouth';
      else if (eff.activeEx.patternType === 'TRIPLE_SIPS' && isIdleStart) cue = 'Three little sips in, one long breath out';
      else if (eff.activeEx.patternType === 'TRIPLE_SIPS' && s.sipStep != null) cue = `three little sips in · sip ${s.sipStep} of 3`;
      else if (eff.activeEx.patternType === 'TRIPLE_SIPS') cue = 'one long breath out · slide out';
      else if (isIdleStart) cue = `Step 1 of ${bState.comboSteps.length}: ${eff.activeEx.name}`;
      else cue = (M.BREATH_PHASE_META[s.phase] || M.BREATH_PHASE_META.INHALE).cue;

      const loop = cs?.isInTransitionGap
        ? `10s REST GAP · UP NEXT STEP ${cs.activeStepIndex + 2}/${bState.comboSteps.length}`
        : `STEP LEFT ${stepLeft} · LOOP ${s.cycleCount || 0}`;

      return { headline, countdown, cue, loop, isMutedStrong: true, cycleCount: s.cycleCount || 0 };
    }

    return computeSinglePrompt(eff.activeEx, eff.cadence, eff.progressive, snap, elapsedMs, isRunning, isCompleted);
  }

  function computeSinglePrompt(exercise, cadence, progressive, snap, elapsedMs, isRunning, isCompleted) {
    const s = snap || M.BreathMath.computeSnapshot(elapsedMs, cadence, progressive, exercise.patternType === 'TRIPLE_SIPS', exercise.patternType === 'DOUBLE_BREATH');
    const isIdleStart = !isRunning && !isCompleted && s.phaseProgress === 0 && elapsedMs === 0;

    let headline;
    if (isCompleted) headline = 'Session complete';
    else if (exercise.patternType === 'DOUBLE_BREATH' && isIdleStart) headline = 'Breathe in... top up... sigh';
    else if (exercise.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_in') headline = 'Breathe in';
    else if (exercise.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_topup') headline = 'Top up';
    else if (exercise.patternType === 'DOUBLE_BREATH') headline = 'Sigh it out';
    else if (exercise.patternType === 'TRIPLE_SIPS' && isIdleStart) headline = 'Sip, sip, sip...';
    else if (exercise.patternType === 'TRIPLE_SIPS' && s.sipStep != null) headline = 'sip';
    else if (exercise.patternType === 'TRIPLE_SIPS') headline = 'release';
    else if (isIdleStart) headline = 'Ready to breathe';
    else headline = (M.BREATH_PHASE_META[s.phase] || M.BREATH_PHASE_META.INHALE).promptTitle;

    const countdown = isCompleted
      ? 'Done'
      : (isIdleStart ? `${Math.ceil(s.phaseRemainingSec || 0)}s` : `${Math.max(1, Math.ceil(s.phaseRemainingSec || 0))}s`);

    let cue;
    if (isCompleted) {
      const loops = s.cycleCount || 0;
      cue = `You completed ${loops} calm ${loops === 1 ? 'loop' : 'loops'} of ${exercise.name}`;
    } else if (exercise.patternType === 'DOUBLE_BREATH' && isIdleStart) {
      cue = 'A full breath through the nose, one more short sniff, then long sigh out';
    } else if (exercise.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_in') {
      cue = 'a full breath through the nose';
    } else if (exercise.patternType === 'DOUBLE_BREATH' && s.cueKey === 'double_topup') {
      cue = 'one more short sniff';
    } else if (exercise.patternType === 'DOUBLE_BREATH') {
      cue = 'slow and long through the mouth';
    } else if (exercise.patternType === 'TRIPLE_SIPS' && isIdleStart) {
      cue = 'Three little sips in, one long breath out';
    } else if (exercise.patternType === 'TRIPLE_SIPS' && s.sipStep != null) {
      cue = `three little sips in · sip ${s.sipStep} of 3`;
    } else if (exercise.patternType === 'TRIPLE_SIPS') {
      cue = 'one long breath out · slide out';
    } else if (isIdleStart) {
      cue = 'Follow the rising wave and watch your lungs fill';
    } else {
      cue = (M.BREATH_PHASE_META[s.phase] || M.BREATH_PHASE_META.INHALE).cue;
    }

    let loop;
    if (isCompleted) loop = 'SESSION COMPLETE';
    else if (s.cycleCount > 0 && exercise.isCustom && progressive?.enabled) {
      loop = `LOOP ${s.cycleCount} · ${Number(s.activeCycleScale).toFixed(2)}x PROGRESSIVE LOAD`;
    } else if (s.cycleCount > 0) {
      loop = `LOOP ${s.cycleCount}`;
    } else if (exercise.isCustom && progressive?.enabled) {
      loop = `READY · EXPONENTIAL +${progressive.growthPercentPerCycle}% PER BREATH`;
    } else {
      loop = 'READY TO BEGIN';
    }

    return {
      headline,
      countdown,
      cue,
      loop,
      isMutedStrong: (s.cycleCount > 0 || isCompleted),
      cycleCount: s.cycleCount || 0
    };
  }

  /* ---------- Fast Live DOM + Canvas Refresh Loop ---------- */
  function redrawCanvasAndHud(cardId) {
    const elapsedMs = liveElapsedFor(cardId);
    const eff = effectiveCardData(cardId, elapsedMs);
    const isRunning = runtime.activeRunningId === cardId;
    const isCompleted = Boolean(runtime.completedById[cardId]);

    let snap;
    if (eff.comboSnapshot?.isInTransitionGap) {
      snap = null;
    } else {
      snap = M.BreathMath.computeSnapshot(
        eff.spec.isCombo ? eff.stepElapsedMs : elapsedMs,
        eff.cadence,
        eff.progressive,
        eff.activeEx.patternType === 'TRIPLE_SIPS',
        eff.activeEx.patternType === 'DOUBLE_BREATH'
      );
    }

    // Audio phase / step / gap cue triggers during active session
    if (isRunning && !isCompleted) {
      if (eff.comboSnapshot?.isInTransitionGap) {
        if (!runtime.lastComboGapActive) {
          runtime.lastComboGapActive = true;
          A.stopCycleLoop();
          A.playChime(432, 850, 0.16);
        }
      } else if (snap) {
        const curStepIdx = eff.spec.isCombo ? (eff.comboSnapshot?.activeStepIndex || 0) : 0;
        if (runtime.lastComboGapActive || (eff.spec.isCombo && runtime.lastComboStepIndex !== curStepIdx)) {
          runtime.lastComboGapActive = false;
          runtime.lastComboStepIndex = curStepIdx;
          if (eff.activeEx.patternType === 'DOUBLE_BREATH') {
            A.startCycleLoop('DOUBLE', bState.voiceEnabled);
          } else if (eff.activeEx.patternType === 'TRIPLE_SIPS') {
            A.startCycleLoop('TRIPLE', bState.voiceEnabled);
          } else {
            A.stopCycleLoop();
          }
          // Highlight active step row without destroying DOM
          updateComboActiveHighlights(eff);
        }
        const cueToken = `${eff.activeEx.id}_${curStepIdx}_${snap.cueKey}_${snap.cycleCount}`;
        if (runtime.lastCueById[cardId] !== cueToken) {
          runtime.lastCueById[cardId] = cueToken;
          if (eff.activeEx.patternType === 'STANDARD') {
            A.playPhaseCue(snap.phase, bState.voiceEnabled, bState.voiceTrackId);
          }
        }
      }
    }

    updateDomNodesForPrefix(`card_${cardId}`, cardId, eff, snap, elapsedMs, isRunning, isCompleted);
    if (runtime.fullscreenId === cardId) {
      updateDomNodesForPrefix(`fs_${cardId}`, cardId, eff, snap, elapsedMs, isRunning, isCompleted);
    }
  }

  function updateComboActiveHighlights(eff) {
    if (!eff.spec.isCombo || !eff.comboSnapshot) return;
    const isCompleted = Boolean(runtime.completedById['combo-breathing']);
    const activeIdx = eff.comboSnapshot.activeStepIndex;
    document.querySelectorAll('[data-combo-step-row]').forEach((row) => {
      const idx = Number(row.dataset.comboStepRow);
      const isAct = idx === activeIdx && !isCompleted;
      row.style.background = isAct ? hexToRgba(eff.theme.accentColor, 0.16) : 'rgba(255,255,255,0.06)';
      row.style.borderWidth = isAct ? '1.2px' : '1px';
      row.style.borderColor = isAct ? hexToRgba(eff.theme.accentColor, 0.70) : 'rgba(255,255,255,0.10)';
      const badge = row.querySelector('.sy-combo-step-num');
      if (badge) {
        badge.style.background = isAct ? eff.theme.accentColor : 'rgba(255,255,255,0.14)';
        badge.style.color = isAct ? '#14111A' : '#FFFFFF';
      }
    });
  }

  function updateDomNodesForPrefix(prefix, cardId, eff, snap, elapsedMs, isRunning, isCompleted) {
    const canvas = document.getElementById(`${prefix}_canvas`);
    if (canvas) {
      P.renderBreathingVisualizer(canvas, {
        exercise: eff.activeEx,
        cadence: eff.cadence,
        progressive: eff.progressive,
        theme: eff.theme,
        elapsedMs: eff.spec.isCombo ? (eff.comboSnapshot?.isInTransitionGap ? 0 : eff.stepElapsedMs) : elapsedMs,
        isRunning: isRunning && !(eff.comboSnapshot?.isInTransitionGap),
        isCompleted,
        hideProgress: bState.focusMode
      });
    }

    const cardEl = document.getElementById(`${prefix}_root`);
    if (cardEl && eff.spec.isCombo) {
      cardEl.style.background = cardSurfaceBg(eff.theme);
      if (!prefix.startsWith('fs_')) {
        cardEl.style.borderWidth = isRunning ? '1.5px' : '1px';
        cardEl.style.borderColor = isRunning ? eff.theme.borderActive : eff.theme.borderIdle;
      }
    }

    const focusGapEl = document.getElementById(`${prefix}_focus_gap`);
    if (focusGapEl && eff.comboSnapshot) {
      if (eff.comboSnapshot.isInTransitionGap) {
        const gSec = Math.max(1, Math.ceil(eff.comboSnapshot.gapRemainingMs / 1000));
        focusGapEl.textContent = `Next: ${eff.comboSnapshot.nextExercise?.name || ''} in ${gSec}s`;
        focusGapEl.style.display = 'block';
      } else {
        focusGapEl.style.display = 'none';
      }
    }

    const subEl = document.getElementById(`${prefix}_substatus`);
    if (subEl && eff.comboSnapshot) {
      const cs = eff.comboSnapshot;
      if (cs.isInTransitionGap && cs.nextExercise) {
        subEl.textContent = `Next: Step ${cs.activeStepIndex + 2}/${bState.comboSteps.length} · ${cs.nextExercise.name}`;
      } else {
        subEl.textContent = `Now: Step ${cs.activeStepIndex + 1}/${bState.comboSteps.length} · ${eff.activeEx.name}`;
      }
      subEl.style.color = eff.theme.mutedText;
    }

    const remainingMs = Math.max(0, eff.totalMs - elapsedMs);
    const pct = eff.totalMs > 0 ? Math.min(100, (elapsedMs / eff.totalMs) * 100) : 0;
    const clockEl = document.getElementById(`${prefix}_clock`);
    if (clockEl) clockEl.textContent = M.BreathMath.formatClock(remainingMs / 1000);

    const fillEl = document.getElementById(`${prefix}_fill`);
    if (fillEl) {
      fillEl.style.width = `${pct.toFixed(2)}%`;
      fillEl.style.background = `linear-gradient(90deg, ${eff.theme.wavePastStart}, ${eff.theme.wavePastEnd})`;
    }

    const loopsTagEl = document.getElementById(`${prefix}_loops_tag`);
    if (loopsTagEl && !eff.spec.isCombo) {
      const cc = snap?.cycleCount || 0;
      loopsTagEl.textContent = cc > 0 ? ` · ${cc} loops` : '';
    }

    const prompt = computePromptStrings(cardId, eff, snap, elapsedMs, isRunning, isCompleted);
    const headEl = document.getElementById(`${prefix}_headline`);
    const cntEl = document.getElementById(`${prefix}_countdown`);
    const cueEl = document.getElementById(`${prefix}_cue`);
    const loopEl = document.getElementById(`${prefix}_loop`);
    if (headEl) headEl.textContent = prompt.headline;
    if (cntEl) {
      cntEl.textContent = prompt.countdown;
      cntEl.style.display = prompt.countdown ? 'inline-block' : 'none';
      cntEl.style.color = eff.theme.accentColor;
    }
    if (cueEl) cueEl.textContent = prompt.cue;
    if (loopEl) {
      loopEl.textContent = prompt.loop;
      loopEl.style.color = hexToRgba(eff.theme.mutedText, eff.spec.isCombo ? 0.78 : (prompt.isMutedStrong ? 0.85 : 0.58));
    }
  }

  function startFrameLoop() {
    if (runtime.rafId) cancelAnimationFrame(runtime.rafId);
    const step = () => {
      const id = runtime.activeRunningId;
      if (!id) {
        runtime.rafId = null;
        return;
      }
      const elapsedMs = liveElapsedFor(id);
      const eff = effectiveCardData(id, elapsedMs);
      if (elapsedMs >= eff.totalMs) {
        runtime.elapsedById[id] = eff.totalMs;
        runtime.completedById[id] = true;
        runtime.activeRunningId = null;
        runtime.runStartEpochMs = 0;
        runtime.lastComboGapActive = false;
        runtime.lastComboStepIndex = -1;
        A.stopCycleLoop();
        A.playCompleteCue();
        recordCompletedPractice(eff.spec.isCombo ? 'Combo Breathing' : eff.spec.name, eff.minutes);
        if (runtime.lastHandlers?.onToast) {
          runtime.lastHandlers.onToast(`${eff.spec.name} completed! Recorded to Practice Log.`);
        }
        rerender();
        return;
      }
      redrawCanvasAndHud(id);
      runtime.rafId = requestAnimationFrame(step);
    };
    runtime.rafId = requestAnimationFrame(step);
  }

  function togglePlay(cardId) {
    A.ensureContext();
    A.preloadVoiceAssets();
    if (runtime.activeRunningId === cardId) {
      runtime.elapsedById[cardId] = liveElapsedFor(cardId);
      runtime.activeRunningId = null;
      runtime.runStartEpochMs = 0;
      if (runtime.rafId) { cancelAnimationFrame(runtime.rafId); runtime.rafId = null; }
      A.stopCycleLoop();
      rerender();
      return;
    }

    if (runtime.activeRunningId) {
      runtime.elapsedById[runtime.activeRunningId] = liveElapsedFor(runtime.activeRunningId);
      A.stopCycleLoop();
    }

    if (runtime.completedById[cardId]) {
      runtime.elapsedById[cardId] = 0;
      runtime.completedById[cardId] = false;
    }

    runtime.activeRunningId = cardId;
    runtime.runStartEpochMs = performance.now();
    runtime.lastCueById[cardId] = '';
    runtime.lastComboGapActive = false;
    runtime.lastComboStepIndex = -1;

    const eff = effectiveCardData(cardId, liveElapsedFor(cardId));
    if (eff.activeEx.patternType === 'DOUBLE_BREATH') {
      A.startCycleLoop('DOUBLE', bState.voiceEnabled);
    } else if (eff.activeEx.patternType === 'TRIPLE_SIPS') {
      A.startCycleLoop('TRIPLE', bState.voiceEnabled);
    }

    syncAudioState();
    rerender();
    startFrameLoop();
  }

  function resetCard(cardId) {
    if (runtime.activeRunningId === cardId) {
      runtime.activeRunningId = null;
      runtime.runStartEpochMs = 0;
      if (runtime.rafId) { cancelAnimationFrame(runtime.rafId); runtime.rafId = null; }
      A.stopCycleLoop();
    }
    runtime.elapsedById[cardId] = 0;
    runtime.completedById[cardId] = false;
    runtime.lastCueById[cardId] = '';
    runtime.lastComboGapActive = false;
    runtime.lastComboStepIndex = -1;
    rerender();
  }

  function pauseIfCardRunning(cardId) {
    if (runtime.activeRunningId === cardId) {
      runtime.activeRunningId = null;
      runtime.runStartEpochMs = 0;
      if (runtime.rafId) { cancelAnimationFrame(runtime.rafId); runtime.rafId = null; }
      A.stopCycleLoop();
    }
    runtime.elapsedById[cardId] = 0;
    runtime.completedById[cardId] = false;
    runtime.lastCueById[cardId] = '';
  }

  function skipComboStep() {
    const id = 'combo-breathing';
    const curMs = liveElapsedFor(id);
    const snap = M.BreathMath.resolveComboState(bState.comboSteps, curMs);
    const nextIdx = snap.activeStepIndex + 1;
    if (nextIdx >= bState.comboSteps.length) return;
    const jumpMs = M.BreathMath.comboStepStartMs(bState.comboSteps, nextIdx);
    runtime.elapsedById[id] = jumpMs;
    if (runtime.activeRunningId === id) {
      runtime.runStartEpochMs = performance.now();
    }
    runtime.lastCueById[id] = '';
    runtime.lastComboGapActive = false;
    runtime.lastComboStepIndex = -1;
    rerender();
  }

  function rerender() {
    if (runtime.lastStageEl && runtime.lastAppState && runtime.lastHandlers) {
      renderBreathingScreen(runtime.lastStageEl, runtime.lastAppState, runtime.lastHandlers);
    }
  }

  /* ---------- Top Hero & Audio Controls (BreathingStudioScreen.kt) ---------- */
  function renderAudioControlsHtml() {
    const voiceTrack = M.VOICE_TRACKS.find((t) => t.id === bState.voiceTrackId) || M.VOICE_TRACKS[0];
    const ambIdx = Math.max(0, M.AMBIENCE_TRACKS.findIndex((t) => t.id === bState.ambienceTrackId));
    const ambTrack = M.AMBIENCE_TRACKS[ambIdx] || M.AMBIENCE_TRACKS[0];

    return `
      <div class="sy-breath-audio-card" data-testid="breathing_audio_controls_card">
        <div class="sy-breath-audio-head">
          <span class="sy-kicker" style="margin:0;">AUDIO &amp; FOCUS CONTROLS</span>
          <button type="button" class="sy-audio-pill-btn ${bState.focusMode ? 'active-clay' : ''}" id="btn-focus-toggle" data-testid="btn_focus_toggle">
            ${svgIcon(bState.focusMode ? 'eye' : 'eye-off', 15)}
            <span>Focus Mode: ${bState.focusMode ? 'ON' : 'OFF'}</span>
          </button>
        </div>

        <div class="sy-breath-audio-grid">
          <div class="sy-audio-tile">
            <div class="sy-audio-tile-controls">
              <button type="button" class="sy-audio-pill-btn ${bState.voiceEnabled ? 'active-clay' : ''}" data-audio-action="toggle-voice">
                ${svgIcon(bState.voiceEnabled ? 'vol-on' : 'vol-off', 14)}
                <span>${bState.voiceEnabled ? 'Voice On' : 'Voice Off'}</span>
              </button>
              <input type="range" min="0" max="100" value="${Math.round(bState.voiceVolume * 100)}" class="sy-range-slider" data-audio-action="voice-vol" aria-label="Voice volume" />
              <span class="sy-audio-pct" id="voice-vol-pct">${Math.round(bState.voiceVolume * 100)}%</span>
            </div>
            <button type="button" class="sy-audio-track-btn" data-toggle-menu="voice" aria-expanded="${runtime.openMenu === 'voice'}">
              <span class="sy-audio-track-main">
                <span class="sy-audio-track-tag">Voice:</span>
                <span class="sy-audio-track-name">${esc(voiceTrack.name)}</span>
              </span>
              <span style="font-size:11px;font-weight:500;color:var(--sy-ink-soft);display:inline-flex;align-items:center;gap:2px;flex-shrink:0;">
                <span>Default</span>
                ${svgIcon('chev-d', 15)}
              </span>
            </button>
            ${runtime.openMenu === 'voice' ? `
              <div class="sy-light-menu" role="menu">
                ${M.VOICE_TRACKS.map((t) => `
                  <button type="button" class="sy-light-menu-item ${t.id === bState.voiceTrackId ? 'selected' : ''}" data-pick-voice="${t.id}">
                    <span style="font-size:13px;font-weight:${t.id === bState.voiceTrackId ? '700' : '500'};color:var(--sy-ink);display:flex;align-items:center;justify-content:space-between;">
                      <span>${esc(t.name)}</span>
                      ${t.id === bState.voiceTrackId ? svgIcon('check', 15) : ''}
                    </span>
                    <span style="font-size:11px;color:var(--sy-ink-muted);">${esc(t.subtitle)}</span>
                  </button>
                `).join('')}
              </div>
            ` : ''}
          </div>

          <div class="sy-audio-tile">
            <div class="sy-audio-tile-controls">
              <button type="button" class="sy-audio-pill-btn ${bState.ambienceEnabled ? 'active-ink' : ''}" data-audio-action="toggle-ambience">
                ${svgIcon('music', 14)}
                <span>${bState.ambienceEnabled ? 'Ambience On' : 'Ambience Off'}</span>
              </button>
              <input type="range" min="0" max="100" value="${Math.round(bState.ambienceVolume * 100)}" class="sy-range-slider ink" data-audio-action="ambience-vol" aria-label="Ambience volume" />
              <span class="sy-audio-pct" id="ambience-vol-pct">${Math.round(bState.ambienceVolume * 100)}%</span>
            </div>
            <button type="button" class="sy-audio-track-btn" data-toggle-menu="ambience" aria-expanded="${runtime.openMenu === 'ambience'}">
              <span class="sy-audio-track-main">
                <span class="sy-audio-track-tag">Ambience:</span>
                <span class="sy-audio-track-name">${ambIdx + 1}. ${esc(ambTrack.name)}</span>
              </span>
              ${svgIcon('chev-d', 16)}
            </button>
            ${runtime.openMenu === 'ambience' ? `
              <div class="sy-light-menu" role="menu">
                ${M.AMBIENCE_TRACKS.map((t, i) => `
                  <button type="button" class="sy-light-menu-item ${t.id === bState.ambienceTrackId ? 'selected' : ''}" data-pick-ambience="${t.id}">
                    <span style="font-size:13px;font-weight:${t.id === bState.ambienceTrackId ? '700' : '500'};color:var(--sy-ink);display:flex;align-items:center;justify-content:space-between;">
                      <span>${i + 1}. ${esc(t.name)}</span>
                      ${t.id === bState.ambienceTrackId ? svgIcon('check', 15) : ''}
                    </span>
                    <span style="font-size:11px;color:var(--sy-ink-muted);">${esc(t.subtitle)}</span>
                  </button>
                `).join('')}
              </div>
            ` : ''}
          </div>
        </div>
      </div>
    `;
  }

  /* ---------- Custom Card 04 Controls (CustomCadenceControls + ProgressiveLoadPanel) ---------- */
  function renderCustomControlsHtml(theme) {
    const c = bState.customCadence;
    const p = bState.progressive;
    return `
      <div style="display:flex;flex-direction:column;gap:10px;" data-testid="custom_cadence_panel">
        <div style="font-size:12px;font-weight:600;color:${theme.accentColor};">Customize Breath Intervals (seconds)</div>
        <div class="sy-custom-slider-grid">
          ${[
            ['inhale', 'Inhale', 1, 20, c.inhale],
            ['holdIn', 'Hold Full', 0, 20, c.holdIn],
            ['exhale', 'Exhale', 1, 20, c.exhale],
            ['holdOut', 'Hold Empty', 0, 20, c.holdOut]
          ].map(([key, label, minV, maxV, val]) => `
            <div class="sy-cadence-tile">
              <div style="display:flex;justify-content:space-between;align-items:center;font-size:11.5px;margin-bottom:4px;">
                <span style="color:${theme.mutedText};font-weight:500;">${label}</span>
                <strong style="color:#FFFFFF;font-weight:700;" data-custom-val="${key}">${val}s</strong>
              </div>
              <input type="range" min="${minV}" max="${maxV}" value="${val}" class="sy-range-slider" style="accent-color:${theme.accentColor};" data-custom-slider="${key}" aria-label="${label}" />
            </div>
          `).join('')}
        </div>

        <div class="sy-prog-box" style="background:${p.enabled ? hexToRgba(theme.accentColor, 0.10) : 'rgba(255,255,255,0.06)'};border-color:${p.enabled ? hexToRgba(theme.accentColor, 0.45) : 'rgba(255,255,255,0.10)'};">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
            <div style="min-width:0;flex:1;">
              <div style="font-size:13.5px;font-weight:600;color:#FFFFFF;">Progressive Exponential Load</div>
              <div style="font-size:11.5px;color:${theme.mutedText};margin-top:2px;">${p.enabled ? `Grows +${p.growthPercentPerCycle}% exponentially each breath up to ${Number(p.maxScaleMultiplier).toFixed(2)}x` : 'Exponentially deepen every breath cycle with custom growth &amp; cap'}</div>
            </div>
            <button type="button" class="sy-m3-switch ${p.enabled ? 'on' : ''}" id="btn-prog-toggle" role="switch" aria-checked="${p.enabled}" aria-label="Toggle Progressive Exponential Load" style="${p.enabled ? `background:${theme.accentColor};` : ''}">
              <span class="sy-m3-switch-thumb"></span>
            </button>
          </div>

          ${p.enabled ? `
            <div>
              <div style="display:flex;justify-content:space-between;align-items:center;font-size:11.5px;margin-bottom:4px;">
                <span style="color:${theme.mutedText};">Exponential Growth / Breath</span>
                <strong style="color:${theme.accentColor};" id="prog-growth-val">+${p.growthPercentPerCycle}%</strong>
              </div>
              <input type="range" min="2" max="50" value="${p.growthPercentPerCycle}" class="sy-range-slider" style="accent-color:${theme.accentColor};" id="prog-growth-slider" aria-label="Growth rate per breath" />
              <div class="sy-rate-pills" style="margin-top:6px;">
                ${PROGRESSIVE_CHIPS.map((pct) => {
                  const sel = p.growthPercentPerCycle === pct;
                  return `
                    <button type="button" class="sy-rate-pill ${sel ? 'active' : ''}"
                      style="background:${sel ? theme.buttonBg : 'rgba(255,255,255,0.08)'};border-color:${sel ? theme.accentColor : 'rgba(255,255,255,0.14)'};color:#FFFFFF;"
                      data-prog-pct="${pct}">+${pct}%</button>
                  `;
                }).join('')}
              </div>
            </div>

            <div>
              <div style="display:flex;justify-content:space-between;align-items:center;font-size:11.5px;margin-bottom:4px;">
                <span style="color:${theme.mutedText};">Max Progressive Load Cap</span>
                <strong style="color:#FFFFFF;" id="prog-max-val">${Number(p.maxScaleMultiplier).toFixed(2)}x base</strong>
              </div>
              <input type="range" min="125" max="500" step="25" value="${Math.round(p.maxScaleMultiplier * 100)}" class="sy-range-slider" style="accent-color:${theme.accentColor};" id="prog-max-slider" aria-label="Max cap multiplier" />
            </div>

            <div>
              <div style="font-size:11.5px;color:${theme.mutedText};margin-bottom:6px;">Scale Target</div>
              <div class="sy-rate-pills">
                ${M.PROGRESSIVE_TARGETS.map((t) => {
                  const sel = p.target === t.id;
                  return `
                    <button type="button" class="sy-rate-pill ${sel ? 'active' : ''}"
                      style="background:${sel ? theme.buttonBg : 'rgba(255,255,255,0.08)'};border-color:${sel ? theme.accentColor : 'rgba(255,255,255,0.14)'};color:#FFFFFF;"
                      data-prog-target="${t.id}">${esc(t.label)}</button>
                  `;
                }).join('')}
              </div>
            </div>

            <div style="font-size:11.5px;font-weight:600;color:${hexToRgba(theme.accentColor, 0.92)};" id="prog-preview-line">${esc(progressivePreviewText(c, p))}</div>
          ` : ''}
        </div>
      </div>
    `;
  }

  /* ---------- Combo Sequence Builder (ComboBreathingCard.kt) ---------- */
  function renderComboBuilderHtml(eff, isFullscreen) {
    const cs = eff.comboSnapshot;
    const isCompleted = Boolean(runtime.completedById['combo-breathing']);
    const addMenuKey = isFullscreen ? 'combo_add_fs' : 'combo_add';

    return `
      <div style="display:flex;flex-direction:column;gap:8px;" data-testid="combo_sequence_builder">
        <div class="sy-combo-seq-head">
          <strong style="font-size:12.5px;font-weight:600;color:${eff.theme.accentColor};">Practice Sequence</strong>
          <div style="position:relative;">
            <button type="button" class="sy-card-header-pill" style="border-color:${hexToRgba(eff.theme.accentColor, 0.45)};" data-toggle-menu="${addMenuKey}" aria-expanded="${runtime.openMenu === addMenuKey}">
              <span style="color:${eff.theme.accentColor};display:inline-flex;">${svgIcon('add', 16)}</span>
              <span>Add Step</span>
            </button>
            ${runtime.openMenu === addMenuKey ? `
              <div class="sy-dark-menu sy-dark-menu-right" style="background:${eff.theme.surfaceMid};" role="menu">
                ${NON_COMBO_EXERCISES.map((ex) => `
                  <button type="button" class="sy-dark-menu-item" data-combo-add-ex="${ex.id}">
                    <span style="width:9px;height:9px;border-radius:50%;background:${ex.theme.accentColor};flex-shrink:0;"></span>
                    <span style="font-size:12.5px;flex:1;">${esc(ex.name)}</span>
                    <span style="font-size:11px;color:rgba(255,255,255,0.68);">(2m)</span>
                  </button>
                `).join('')}
              </div>
            ` : ''}
          </div>
        </div>

        <div class="sy-combo-step-list">
          ${bState.comboSteps.map((st, idx) => {
            const ex = exerciseById(st.exerciseId);
            const isActiveRow = cs && cs.activeStepIndex === idx && !isCompleted;
            const stepMenuKey = isFullscreen ? `combo_step_fs_${idx}` : `combo_step_${idx}`;
            return `
              <div class="sy-combo-step-row" data-combo-step-row="${idx}" style="background:${isActiveRow ? hexToRgba(eff.theme.accentColor, 0.16) : 'rgba(255,255,255,0.06)'};border-width:${isActiveRow ? '1.2px' : '1px'};border-color:${isActiveRow ? hexToRgba(eff.theme.accentColor, 0.70) : 'rgba(255,255,255,0.10)'};">
                <span class="sy-combo-step-num" style="${isActiveRow ? `background:${eff.theme.accentColor};color:#14111A;` : ''}">${idx + 1}</span>
                <div style="flex:1;min-width:110px;position:relative;">
                  <button type="button" class="sy-combo-step-picker-btn" data-toggle-menu="${stepMenuKey}" aria-expanded="${runtime.openMenu === stepMenuKey}">
                    <span style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap;font-weight:${isActiveRow ? '700' : '500'};">${esc(ex.name)}</span>
                    <span style="color:${eff.theme.accentColor};display:inline-flex;">${svgIcon('chev-d', 16)}</span>
                  </button>
                  ${runtime.openMenu === stepMenuKey ? `
                    <div class="sy-dark-menu" style="background:${eff.theme.surfaceMid};" role="menu">
                      ${NON_COMBO_EXERCISES.map((opt) => `
                        <button type="button" class="sy-dark-menu-item" data-combo-set-ex="${idx}:${opt.id}">
                          <span style="width:15px;color:${eff.theme.accentColor};display:inline-flex;">${opt.id === st.exerciseId ? svgIcon('check', 15) : ''}</span>
                          <span style="flex:1;min-width:0;">
                            <div style="font-size:12.5px;font-weight:${opt.id === st.exerciseId ? '700' : '400'};">${esc(opt.name)}</div>
                            <div style="font-size:10.5px;color:rgba(255,255,255,0.68);">${esc(M.BreathMath.formatWaveHeadline(opt.cadence))}</div>
                          </span>
                        </button>
                      `).join('')}
                    </div>
                  ` : ''}
                </div>
                <div class="sy-combo-step-stepper">
                  <button type="button" data-combo-min="${idx}:-1" aria-label="Decrease step ${idx + 1} minutes">−</button>
                  <span style="font-size:12px;font-weight:700;min-width:30px;text-align:center;">${st.minutes}m</span>
                  <button type="button" data-combo-min="${idx}:1" aria-label="Increase step ${idx + 1} minutes">+</button>
                </div>
                <div style="display:flex;align-items:center;">
                  ${idx > 0 ? `<button type="button" class="sy-combo-icon-btn" data-combo-move="${idx}:-1" aria-label="Move step up">${svgIcon('up', 16)}</button>` : ''}
                  ${idx < bState.comboSteps.length - 1 ? `<button type="button" class="sy-combo-icon-btn" data-combo-move="${idx}:1" aria-label="Move step down">${svgIcon('down', 16)}</button>` : ''}
                  ${bState.comboSteps.length > 1 ? `<button type="button" class="sy-combo-icon-btn" data-combo-del="${idx}" aria-label="Remove step">${svgIcon('close', 16)}</button>` : ''}
                </div>
              </div>
            `;
          }).join('')}
        </div>
      </div>
    `;
  }

  /* ---------- Breathing Card Renderer (Shared between Studio Grid & Fullscreen Dialog) ---------- */
  function renderCardInnerHtml(cardNumStr, cardId, isPresetCard, isFullscreen) {
    const elapsedMs = liveElapsedFor(cardId);
    const eff = effectiveCardData(cardId, elapsedMs);
    const isRunning = runtime.activeRunningId === cardId;
    const isCompleted = Boolean(runtime.completedById[cardId]);
    const prefix = `${isFullscreen ? 'fs' : 'card'}_${cardId}`;
    const snap = eff.comboSnapshot?.isInTransitionGap ? null : M.BreathMath.computeSnapshot(
      eff.spec.isCombo ? eff.stepElapsedMs : elapsedMs,
      eff.cadence,
      eff.progressive,
      eff.activeEx.patternType === 'TRIPLE_SIPS',
      eff.activeEx.patternType === 'DOUBLE_BREATH'
    );
    const prompt = computePromptStrings(cardId, eff, snap, elapsedMs, isRunning, isCompleted);
    const remainingMs = Math.max(0, eff.totalMs - elapsedMs);
    const pct = eff.totalMs > 0 ? Math.min(100, (elapsedMs / eff.totalMs) * 100) : 0;

    // 1. Focus Mode Collapsed Card (BreathingExerciseCard.kt & ComboBreathingCard.kt hideChrome = true)
    if (bState.focusMode) {
      return `
        <div class="sy-breath-focus-pill-wrap">
          <button type="button" class="sy-card-header-pill" data-toggle-focus="1" aria-label="Turn Focus Mode Off">
            ${svgIcon('eye', 14)}
            <span>Focus On</span>
          </button>
        </div>
        <div class="sy-viz-wrap">
          <canvas id="${prefix}_canvas" width="560" height="500" class="sy-viz-canvas"></canvas>
        </div>
        ${eff.spec.isCombo ? `
          <div id="${prefix}_focus_gap" style="text-align:center;font-size:15px;font-weight:600;color:${eff.theme.accentColor};display:${eff.comboSnapshot?.isInTransitionGap ? 'block' : 'none'};">
            ${eff.comboSnapshot?.isInTransitionGap ? `Next: ${esc(eff.comboSnapshot.nextExercise?.name || '')} in ${Math.max(1, Math.ceil(eff.comboSnapshot.gapRemainingMs / 1000))}s` : ''}
          </div>
        ` : ''}
      `;
    }

    // 2. Full Card Markup
    const presetMenuKey = isFullscreen ? 'preset_fs' : 'preset_01';
    const totalMinCombo = Math.max(1, Math.round(eff.totalMs / 60000));
    const hasElapsed = elapsedMs > 0 || isRunning || isCompleted;

    let playText;
    let playIcon;
    if (eff.spec.isCombo) {
      if (isRunning) { playText = 'Pause'; playIcon = 'pause'; }
      else if (isCompleted) { playText = 'Restart'; playIcon = 'refresh'; }
      else if (elapsedMs > 0) { playText = 'Resume'; playIcon = 'play'; }
      else { playText = 'Start Combo'; playIcon = 'play'; }
    } else {
      if (isRunning) { playText = 'Pause'; playIcon = 'pause'; }
      else if (isCompleted) { playText = 'Restart'; playIcon = 'refresh'; }
      else if (elapsedMs > 0) { playText = 'Resume'; playIcon = 'play'; }
      else { playText = 'Start Breathing'; playIcon = 'play'; }
    }

    const headerActions = isFullscreen
      ? `
        <div style="display:flex;gap:8px;align-items:center;justify-content:flex-end;width:100%;margin-bottom:4px;">
          <button type="button" class="sy-card-header-pill" data-toggle-focus="1" aria-label="Toggle Focus Mode">
            ${svgIcon('eye-off', 14)}
            <span>Focus</span>
          </button>
          <button type="button" class="sy-card-header-pill" data-fs-close="1" aria-label="Exit Fullscreen">
            ${svgIcon('fullscreen-exit', 14)}
            <span>Exit</span>
          </button>
        </div>
      `
      : `
        <button type="button" class="sy-card-header-pill" data-fs-open="${cardId}" aria-label="Open Fullscreen">
          ${svgIcon('fullscreen', 14)}
          <span>Fullscreen</span>
        </button>
      `;

    const eyebrowText = eff.spec.isCombo
      ? `${cardNumStr} SEQUENTIAL PRACTICE · ${bState.comboSteps.length} STEPS · ${totalMinCombo}m`
      : `${cardNumStr} ${eff.spec.subtitle} · ${cadenceHeaderLabel(eff.spec, eff.cadence, eff.progressive)}`;

    const titleHtml = isPresetCard
      ? `
        <div class="sy-breath-title-trigger">
          <button type="button" class="sy-breath-title-btn" data-toggle-menu="${presetMenuKey}" aria-expanded="${runtime.openMenu === presetMenuKey}">
            <span>${esc(eff.spec.name)}</span>
            <span style="color:${eff.theme.accentColor};display:inline-flex;">${svgIcon('chev-d', 24)}</span>
          </button>
          ${runtime.openMenu === presetMenuKey ? `
            <div class="sy-dark-menu" style="background:${eff.theme.surfaceMid};" role="menu">
              ${M.BREATH_PRESETS.map((pr, idx) => {
                const isSel = pr.id === bState.selectedPresetId;
                return `
                  <button type="button" class="sy-dark-menu-item" data-select-preset="${pr.id}">
                    <span style="width:10px;height:10px;border-radius:50%;background:${pr.theme.accentColor};flex-shrink:0;"></span>
                    <span style="flex:1;min-width:0;">
                      <div style="font-size:13px;font-weight:${isSel ? '700' : '500'};color:${isSel ? pr.theme.accentColor : '#FFFFFF'};">0${idx + 1}. ${esc(pr.name)}</div>
                      <div style="font-size:11px;color:rgba(255,255,255,0.72);">${esc(pr.subtitle)}</div>
                    </span>
                    ${isSel ? `<span style="color:${pr.theme.accentColor};">${svgIcon('check', 16)}</span>` : ''}
                  </button>
                `;
              }).join('')}
            </div>
          ` : ''}
        </div>
      `
      : `<h2 class="sy-breath-title">${esc(eff.spec.name)}</h2>`;

    const presetChipsHtml = isPresetCard ? `
      <div class="sy-preset-chips">
        ${M.BREATH_PRESETS.map((pr) => {
          const isSel = pr.id === bState.selectedPresetId;
          return `
            <button type="button" class="sy-preset-chip ${isSel ? 'active' : ''}"
              style="${isSel ? `background:${hexToRgba(pr.theme.buttonBg, 0.85)};border-color:${pr.theme.accentColor};` : ''}"
              data-select-preset="${pr.id}">
              <span style="width:7px;height:7px;border-radius:50%;background:${isSel ? '#FFFFFF' : pr.theme.accentColor};flex-shrink:0;"></span>
              <span>${esc(pr.name.replace(' Breathing', ''))}</span>
            </button>
          `;
        }).join('')}
      </div>
    ` : '';

    const comboSubstatus = eff.spec.isCombo ? `
      <div id="${prefix}_substatus" style="margin-top:2px;font-size:12.5px;font-weight:500;color:${eff.theme.mutedText};">
        ${eff.comboSnapshot?.isInTransitionGap && eff.comboSnapshot.nextExercise
          ? `Next: Step ${eff.comboSnapshot.activeStepIndex + 2}/${bState.comboSteps.length} · ${esc(eff.comboSnapshot.nextExercise.name)}`
          : `Now: Step ${(eff.comboSnapshot?.activeStepIndex || 0) + 1}/${bState.comboSteps.length} · ${esc(eff.activeEx.name)}`}
      </div>
    ` : `<p class="sy-breath-benefit" style="color:${eff.theme.mutedText};">${esc(eff.spec.benefit)}</p>`;

    return `
      <div style="display:flex;flex-direction:column;gap:12px;">
        ${isFullscreen ? headerActions : ''}
        <div class="sy-breath-card-head">
          <div style="min-width:0;flex:1;">
            <div class="sy-breath-eyebrow" id="${prefix}_eyebrow" style="color:${eff.theme.accentColor};">${esc(eyebrowText)}</div>
            ${titleHtml}
            ${eff.spec.isCombo ? comboSubstatus : ''}
          </div>
          ${!isFullscreen ? headerActions : ''}
        </div>

        ${presetChipsHtml}
        ${!eff.spec.isCombo ? comboSubstatus : ''}
        <div class="sy-breath-divider"></div>
      </div>

      <div style="display:flex;flex-direction:column;align-items:center;padding:${isFullscreen ? '10px 12px' : '8px'};">
        <div class="sy-viz-wrap">
          <canvas id="${prefix}_canvas" width="560" height="500" class="sy-viz-canvas"></canvas>
        </div>

        <div class="sy-live-prompt">
          <div class="sy-live-prompt-row">
            <span class="sy-live-headline" id="${prefix}_headline">${esc(prompt.headline)}</span>
            <span class="sy-live-countdown" id="${prefix}_countdown" style="color:${eff.theme.accentColor};display:${prompt.countdown ? 'inline-block' : 'none'};">${esc(prompt.countdown)}</span>
          </div>
          <div class="sy-live-cue" id="${prefix}_cue" style="color:${eff.theme.mutedText};">${esc(prompt.cue)}</div>
          <div class="sy-live-loop" id="${prefix}_loop" style="color:${hexToRgba(eff.theme.mutedText, eff.spec.isCombo ? 0.78 : (prompt.isMutedStrong ? 0.85 : 0.58))};">${esc(prompt.loop)}</div>
        </div>
      </div>

      <div style="display:flex;flex-direction:column;gap:12px;">
        ${eff.spec.isCustom ? renderCustomControlsHtml(eff.theme) : ''}
        ${eff.spec.isCombo ? renderComboBuilderHtml(eff, isFullscreen) : ''}

        ${!eff.spec.isCombo ? `
          <div class="sy-breath-divider" style="background:rgba(255,255,255,0.10);"></div>
          <div class="sy-breath-timer-row">
            <span style="font-size:12px;font-weight:600;color:${eff.theme.mutedText};">Custom Timer:</span>
            <div class="sy-timer-controls-group">
              ${MINUTES_PRESETS.map((m) => `
                <button type="button" class="sy-timer-chip ${eff.minutes === m ? 'active' : ''}" data-set-min="${cardId}:${m}">${m}m</button>
              `).join('')}
              <div class="sy-timer-stepper">
                <button type="button" class="sy-timer-step-btn" data-adj-min="${cardId}:-1" aria-label="Decrease minutes">−</button>
                <span style="font-size:13px;font-weight:700;padding:0 6px;color:#FFFFFF;">${eff.minutes}m</span>
                <button type="button" class="sy-timer-step-btn" data-adj-min="${cardId}:1" aria-label="Increase minutes">+</button>
              </div>
            </div>
          </div>
        ` : ''}

        <div>
          <div class="sy-breath-progress-meta">
            <span style="color:${eff.theme.mutedText};font-weight:500;">${eff.spec.isCombo ? 'Total Time Left: ' : 'Time Left: '}<span id="${prefix}_clock">${M.BreathMath.formatClock(remainingMs / 1000)}</span></span>
            <span style="color:#FFFFFF;font-weight:500;">${eff.spec.isCombo ? `Combo Total: ${totalMinCombo} min` : `Session: ${eff.minutes} min`}<span id="${prefix}_loops_tag">${!eff.spec.isCombo && snap && snap.cycleCount > 0 ? ` · ${snap.cycleCount} loops` : ''}</span></span>
          </div>
          <div class="sy-breath-progress-track">
            <div class="sy-breath-progress-fill" id="${prefix}_fill" style="width:${pct.toFixed(2)}%;background:linear-gradient(90deg, ${eff.theme.wavePastStart}, ${eff.theme.wavePastEnd});"></div>
          </div>
        </div>

        <div class="sy-breath-controls">
          <button type="button" class="sy-breath-play-btn" style="background:${eff.theme.buttonBg};" data-play-card="${cardId}" data-testid="${isFullscreen ? 'fs_' : ''}btn_play_${cardId}">
            ${svgIcon(playIcon, 18)}
            <span>${playText}</span>
          </button>
          ${eff.spec.isCombo && bState.comboSteps.length > 1 ? `
            <button type="button" class="sy-breath-outlined-btn" data-combo-skip="1"
              ${((eff.comboSnapshot?.activeStepIndex || 0) >= bState.comboSteps.length - 1 || isCompleted) ? 'disabled' : ''}>
              ${svgIcon('skip', 16)}
              <span>Skip</span>
            </button>
          ` : ''}
          <button type="button" class="sy-breath-outlined-btn" data-reset-card="${cardId}" ${!hasElapsed ? 'disabled' : ''}>
            ${svgIcon('refresh', 16)}
            <span>Reset</span>
          </button>
        </div>
      </div>
    `;
  }

  function renderCardHtml(cardNumStr, cardId, isPresetCard) {
    const elapsedMs = liveElapsedFor(cardId);
    const eff = effectiveCardData(cardId, elapsedMs);
    const isRunning = runtime.activeRunningId === cardId;
    const isFullscreen = runtime.fullscreenId === cardId;
    const prefix = `card_${cardId}`;

    if (isFullscreen) {
      return `
        <div class="sy-card" style="min-height:380px;display:flex;align-items:center;justify-content:center;text-align:center;">
          <div>
            <strong>Viewing ${esc(eff.spec.name)} in fullscreen</strong>
            <div style="margin-top:10px;">
              <button type="button" class="sy-btn sy-btn-outline sy-btn-compact" data-fs-close="1">Return to Studio</button>
            </div>
          </div>
        </div>
      `;
    }

    return `
      <article class="sy-breath-card ${bState.focusMode ? 'focus-only' : ''}" id="${prefix}_root" data-testid="breathing_card_${cardId}"
        style="background:${cardSurfaceBg(eff.theme)}; border:${isRunning ? '1.5px' : '1px'} solid ${isRunning ? eff.theme.borderActive : eff.theme.borderIdle};">
        ${renderCardInnerHtml(cardNumStr, cardId, isPresetCard, false)}
      </article>
    `;
  }

  /* ---------- Breathing Practice Streak Calendar & Weekly Analytics ---------- */
  function renderCalendarAndAnalyticsHtml() {
    if (bState.focusMode) return '';
    const historyMap = loadPracticeHistoryMap();
    const metrics = computePracticeMetrics(historyMap);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const todayKey = M.toIsoKey(today);
    const curMonthKey = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`;

    const monthsBackDiff = metrics.practicedDates.length
      ? ((today.getFullYear() - metrics.practicedDates[0].getFullYear()) * 12 + (today.getMonth() - metrics.practicedDates[0].getMonth()))
      : 0;
    const monthsBackCount = Math.min(23, Math.max(11, monthsBackDiff));
    const months = [];
    for (let offset = monthsBackCount; offset >= 0; offset--) {
      const cursor = new Date(today.getFullYear(), today.getMonth() - offset, 1);
      const ym = `${cursor.getFullYear()}-${String(cursor.getMonth() + 1).padStart(2, '0')}`;
      months.push({
        y: cursor.getFullYear(),
        m: cursor.getMonth(),
        key: ym,
        shortLabel: cursor.toLocaleDateString('en-US', { month: 'short' }),
        year: cursor.getFullYear(),
        fullLabel: cursor.toLocaleDateString('en-US', { month: 'long', year: 'numeric' })
      });
    }

    const activeIdx = Math.max(0, months.findIndex((x) => x.key === (runtime.selectedCalendarMonthKey || curMonthKey)));
    const activeM = months[activeIdx] || months[months.length - 1];
    const firstOfM = new Date(activeM.y, activeM.m, 1);
    const daysInM = new Date(activeM.y, activeM.m + 1, 0).getDate();
    const leadBlanks = (firstOfM.getDay() + 6) % 7;

    let monthSessions = 0;
    let monthMinutes = 0;
    let monthDays = 0;
    const cells = [];
    for (let b = 0; b < leadBlanks; b++) cells.push(null);
    for (let day = 1; day <= daysInM; day++) {
      const dt = new Date(activeM.y, activeM.m, day);
      const dk = M.toIsoKey(dt);
      const rec = historyMap[dk] || null;
      const practiced = Boolean(rec && (rec.sessions > 0 || rec.minutes > 0));
      if (practiced) {
        monthSessions += Number(rec.sessions) || 0;
        monthMinutes += Number(rec.minutes) || 0;
        monthDays += 1;
      }
      cells.push({
        day,
        dk,
        rec,
        practiced,
        isToday: dk === todayKey,
        isFuture: dt > today
      });
    }
    while (cells.length < 42) cells.push(null);

    const selRec = runtime.selectedCalendarDayKey ? historyMap[runtime.selectedCalendarDayKey] : null;
    const selHasPractice = Boolean(selRec && (selRec.sessions > 0 || selRec.minutes > 0));
    const weekSessions = metrics.weekly.reduce((s, d) => s + d.sessions, 0);
    const weekMinutes = metrics.weekly.reduce((s, d) => s + d.minutes, 0);
    const weekActiveDays = metrics.weekly.filter((d) => d.minutes > 0).length;
    const goalMins = 10;

    return `
      <section class="sy-card sy-calendar-card" data-testid="breathing_practice_calendar_card">
        <div class="sy-cal-header">
          <div>
            <p class="sy-kicker" style="margin:0;">PRANAYAMA PRACTICE LOG</p>
            <h2 class="sy-section-title" style="margin-top:2px;">Practice Calendar Streak</h2>
            <p class="sy-section-sub" style="margin:2px 0 0;">Tap any day to inspect completed breathing sessions and minutes.</p>
          </div>
          <div style="display:flex;flex-direction:column;align-items:flex-end;gap:4px;">
            <span class="sy-pill sy-pill-clay">${svgIcon('fire', 14)} ${metrics.currentStreak} Day Streak</span>
          </div>
        </div>

        <div class="sy-overview-grid">
          <div class="sy-kpi-mini">
            <div class="sy-kpi-mini-lbl">SESSIONS</div>
            <div class="sy-kpi-mini-val">${metrics.totalSessions}</div>
            <div class="sy-kpi-mini-lbl">completed</div>
          </div>
          <div class="sy-kpi-mini">
            <div class="sy-kpi-mini-lbl">MINUTES</div>
            <div class="sy-kpi-mini-val">${metrics.totalMinutes}</div>
            <div class="sy-kpi-mini-lbl">min</div>
          </div>
          <div class="sy-kpi-mini">
            <div class="sy-kpi-mini-lbl">BEST STREAK</div>
            <div class="sy-kpi-mini-val">${metrics.longestStreak}</div>
            <div class="sy-kpi-mini-lbl">${metrics.longestStreak === 1 ? 'day' : 'days'}</div>
          </div>
        </div>

        <div class="sy-month-strip">
          ${months.map((mo) => {
            const hasPrac = Object.keys(historyMap).some((k) => k.startsWith(mo.key) && ((historyMap[k]?.sessions || 0) > 0 || (historyMap[k]?.minutes || 0) > 0));
            const isSel = mo.key === activeM.key;
            return `
              <button type="button" class="sy-month-chip ${isSel ? 'active' : ''}" data-breath-month="${mo.key}">
                <span>${mo.y === today.getFullYear() ? esc(mo.shortLabel) : `${esc(mo.shortLabel)} '${String(mo.year).slice(-2)}`}</span>
                ${hasPrac ? `<span class="sy-month-dot" style="background:${isSel ? '#FFFFFF' : 'var(--sy-active)'};"></span>` : ''}
              </button>
            `;
          }).join('')}
        </div>

        <div class="sy-breath-cal-month-head">
          <button type="button" class="sy-icon-btn" ${activeIdx <= 0 ? 'disabled' : ''} data-breath-month="${months[Math.max(0, activeIdx - 1)].key}" aria-label="Previous month">
            ${svgIcon('chev-l', 18)}
          </button>
          <div style="text-align:center;">
            <strong style="font-size:15px;color:var(--sy-ink);">${esc(activeM.fullLabel)}</strong>
            <div style="font-size:11.5px;color:var(--sy-ink-soft);margin-top:2px;display:inline-flex;align-items:center;gap:6px;">
              <span>${monthSessions} ${monthSessions === 1 ? 'session' : 'sessions'} · ${monthMinutes} min · ${monthDays} ${monthDays === 1 ? 'day' : 'days'}</span>
              ${activeM.key !== curMonthKey ? `<button type="button" style="border:none;background:transparent;color:var(--sy-clay);font-size:11.5px;font-weight:700;cursor:pointer;padding:2px 4px;" data-breath-month="${curMonthKey}">• Today</button>` : ''}
            </div>
          </div>
          <button type="button" class="sy-icon-btn" ${activeIdx >= months.length - 1 ? 'disabled' : ''} data-breath-month="${months[Math.min(months.length - 1, activeIdx + 1)].key}" aria-label="Next month">
            ${svgIcon('chev-r', 18)}
          </button>
        </div>

        <div class="sy-cal-weekdays">
          <span>Mon</span><span>Tue</span><span>Wed</span><span>Thu</span><span>Fri</span><span>Sat</span><span>Sun</span>
        </div>

        <div class="sy-cal-grid">
          ${cells.map((c) => {
            if (!c) return `<div class="sy-breath-cal-cell" style="opacity:0;pointer-events:none;"></div>`;
            const selected = c.dk === runtime.selectedCalendarDayKey;
            const cls = [
              'sy-breath-cal-cell',
              c.practiced ? 'practiced' : '',
              c.isToday ? 'today' : '',
              c.isFuture ? 'future' : '',
              selected ? 'selected' : ''
            ].filter(Boolean).join(' ');
            return `
              <button type="button" class="${cls}" data-breath-day="${c.dk}">
                <span style="font-size:12.5px;font-weight:${c.practiced || c.isToday || selected ? '700' : '500'};">${c.day}</span>
                ${c.practiced
                  ? `<span style="font-size:9.5px;font-weight:700;">${c.rec.minutes}m</span>`
                  : (c.isToday ? `<span style="width:4px;height:4px;border-radius:50%;background:var(--sy-clay);margin-top:2px;"></span>` : '')}
              </button>
            `;
          }).join('')}
        </div>

        <div class="sy-breath-cal-legend">
          <div style="display:flex;align-items:center;gap:12px;font-size:11px;color:var(--sy-ink-soft);">
            <span style="display:inline-flex;align-items:center;gap:5px;"><span style="width:8px;height:8px;border-radius:50%;background:var(--sy-active);"></span>Practiced</span>
            <span style="display:inline-flex;align-items:center;gap:5px;"><span style="width:8px;height:8px;border-radius:50%;background:var(--sy-clay);"></span>Today</span>
          </div>
          <span style="font-size:11px;font-weight:600;color:var(--sy-clay-dark);">${metrics.practicedCount} active ${metrics.practicedCount === 1 ? 'day' : 'days'} total</span>
        </div>

        ${runtime.selectedCalendarDayKey ? `
          <div class="sy-day-inspector">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
              <div style="flex:1;min-width:0;">
                <strong style="font-size:13.5px;color:var(--sy-ink);display:block;">Practice on ${esc(M.formatDisplayDate(runtime.selectedCalendarDayKey) || runtime.selectedCalendarDayKey)}</strong>
                <div style="font-size:11.5px;color:var(--sy-ink-muted);margin-top:2px;">
                  ${selHasPractice && selRec?.exerciseNames?.length
                    ? esc(selRec.exerciseNames.join(' · '))
                    : (selHasPractice
                      ? `Completed ${selRec.sessions} ${selRec.sessions === 1 ? 'session' : 'sessions'} (${selRec.minutes} min total)`
                      : 'Complete a breathing session to mark this day on your streak calendar.')}
                </div>
              </div>
              <div style="display:flex;align-items:center;gap:4px;flex-shrink:0;">
                <span class="sy-pill ${selHasPractice ? 'sy-pill-active' : 'sy-pill-clay'}">${selHasPractice ? `${selRec.sessions} ${selRec.sessions === 1 ? 'Session' : 'Sessions'} · ${selRec.minutes} min` : 'No Session'}</span>
                <button type="button" class="sy-icon-btn" style="width:32px;height:32px;" id="btn-cal-dismiss-day" aria-label="Close selected day details">${svgIcon('close', 16)}</button>
              </div>
            </div>
          </div>
        ` : ''}
      </section>

      <section class="sy-card" data-testid="weekly_breathing_analytics_card">
        <div style="margin-bottom:14px;">
          <p class="sy-kicker" style="margin:0;">WEEKLY PRANAYAMA ANALYTICS</p>
          <h2 class="sy-section-title" style="margin-top:3px;">Breathing Practice Over the Last Week</h2>
          <p class="sy-section-sub" style="margin:3px 0 0;">Daily wellness progress and breathwork completion rings.</p>
        </div>

        <div class="sy-overview-grid">
          <div class="sy-kpi-mini">
            <div class="sy-kpi-mini-lbl">SESSIONS</div>
            <div class="sy-kpi-mini-val">${weekSessions}</div>
            <div class="sy-kpi-mini-lbl">this wk</div>
          </div>
          <div class="sy-kpi-mini">
            <div class="sy-kpi-mini-lbl">MINUTES</div>
            <div class="sy-kpi-mini-val">${weekMinutes}</div>
            <div class="sy-kpi-mini-lbl">min</div>
          </div>
          <div class="sy-kpi-mini">
            <div class="sy-kpi-mini-lbl">ACTIVE</div>
            <div class="sy-kpi-mini-val">${weekActiveDays}</div>
            <div class="sy-kpi-mini-lbl">/ 7 days</div>
          </div>
        </div>

        <div style="height:1px;background:rgba(255,229,196,0.70);margin:14px 0;"></div>

        <div style="display:flex;flex-direction:column;gap:8px;">
          ${metrics.weekly.map((w) => {
            const pct = Math.min(100, Math.round((w.minutes / goalMins) * 100));
            const completedGoal = w.minutes >= goalMins;
            return `
              <div class="sy-weekly-stat-row">
                <div class="sy-weekly-stat-icon" style="background:${w.minutes > 0 ? 'rgba(141,154,91,0.16)' : 'var(--sy-badge-bg)'};color:${w.minutes > 0 ? 'var(--sy-olive)' : 'var(--sy-ink-muted)'};">
                  ${svgIcon(completedGoal ? 'check-circle' : 'spa', 18)}
                </div>
                <div style="flex:1;min-width:0;">
                  <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                    <strong style="font-size:13.5px;color:var(--sy-ink);">${esc(w.dayLabel)}</strong>
                    <span style="font-size:12px;font-weight:500;color:var(--sy-clay-dark);">
                      ${w.sessions > 0 ? `${w.sessions} ${w.sessions === 1 ? 'session' : 'sessions'} · ${w.minutes} min` : `${w.minutes} min logged`}
                    </span>
                  </div>
                  <div class="sy-progress-track" style="margin-top:6px;">
                    <div class="sy-progress-fill" style="width:${pct}%;background:linear-gradient(90deg, #B45433, #8D9A5B);"></div>
                  </div>
                </div>
              </div>
            `;
          }).join('')}
        </div>

        <div class="sy-breath-cal-legend" style="margin-top:14px;">
          <span style="font-size:11px;color:var(--sy-ink-soft);">Practice logs update automatically upon completing a breathing session.</span>
          <span style="font-size:11px;font-weight:600;color:var(--sy-clay-dark);">Samyuktha Yoga Analytics</span>
        </div>
      </section>
    `;
  }

  /* ---------- Interactive Event Wiring Helper ---------- */
  function attachInteractiveHandlers(containerEl, cardId) {
    containerEl.querySelectorAll('[data-toggle-menu]').forEach((btn) => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const key = btn.dataset.toggleMenu;
        runtime.openMenu = runtime.openMenu === key ? null : key;
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-toggle-focus]').forEach((btn) => {
      btn.addEventListener('click', () => {
        runtime.openMenu = null;
        bState.focusMode = !bState.focusMode;
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-select-preset]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const nextId = btn.dataset.selectPreset;
        if (runtime.activeRunningId === bState.selectedPresetId) stopSession();
        bState.selectedPresetId = nextId;
        if (runtime.fullscreenId && cardId === runtime.fullscreenId) {
          runtime.fullscreenId = nextId;
        }
        runtime.openMenu = null;
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-fs-open]').forEach((btn) => {
      btn.addEventListener('click', () => {
        runtime.openMenu = null;
        runtime.fullscreenId = btn.dataset.fsOpen;
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-fs-close]').forEach((btn) => {
      btn.addEventListener('click', () => {
        runtime.openMenu = null;
        runtime.fullscreenId = null;
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-play-card]').forEach((btn) => {
      btn.addEventListener('click', () => {
        runtime.openMenu = null;
        togglePlay(btn.dataset.playCard);
      });
    });

    containerEl.querySelectorAll('[data-reset-card]').forEach((btn) => {
      btn.addEventListener('click', () => {
        runtime.openMenu = null;
        resetCard(btn.dataset.resetCard);
      });
    });

    containerEl.querySelectorAll('[data-set-min]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const [cid, m] = btn.dataset.setMin.split(':');
        pauseIfCardRunning(cid);
        bState.cardMinutes[cid] = Number(m);
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-adj-min]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const [cid, d] = btn.dataset.adjMin.split(':');
        const cur = Number(bState.cardMinutes[cid]) || 5;
        pauseIfCardRunning(cid);
        bState.cardMinutes[cid] = Math.min(60, Math.max(1, cur + Number(d)));
        saveSettings();
        rerender();
      });
    });

    // Custom cadence sliders: smooth live update without destroying slider DOM focus
    containerEl.querySelectorAll('[data-custom-slider]').forEach((inp) => {
      inp.addEventListener('input', (e) => {
        const key = inp.dataset.customSlider;
        const val = Number(e.target.value);
        bState.customCadence[key] = val;
        pauseIfCardRunning('custom');
        saveSettings();
        const valSpan = containerEl.querySelector(`[data-custom-val="${key}"]`);
        if (valSpan) valSpan.textContent = `${val}s`;
        const eff = effectiveCardData('custom', 0);
        const eb = document.getElementById(`${containerEl.id.startsWith('modal') ? 'fs' : 'card'}_custom_eyebrow`);
        if (eb) eb.textContent = `04. ${eff.spec.subtitle} · ${cadenceHeaderLabel(eff.spec, eff.cadence, eff.progressive)}`;
        const prevLine = containerEl.querySelector('#prog-preview-line');
        if (prevLine) prevLine.textContent = progressivePreviewText(bState.customCadence, bState.progressive);
        redrawCanvasAndHud('custom');
      });
      inp.addEventListener('change', () => {
        rerender();
      });
    });

    containerEl.querySelector('#btn-prog-toggle')?.addEventListener('click', () => {
      pauseIfCardRunning('custom');
      bState.progressive.enabled = !bState.progressive.enabled;
      saveSettings();
      rerender();
    });

    containerEl.querySelector('#prog-growth-slider')?.addEventListener('input', (e) => {
      const val = Number(e.target.value);
      bState.progressive.growthPercentPerCycle = val;
      pauseIfCardRunning('custom');
      saveSettings();
      const gv = containerEl.querySelector('#prog-growth-val');
      if (gv) gv.textContent = `+${val}%`;
      const prevLine = containerEl.querySelector('#prog-preview-line');
      if (prevLine) prevLine.textContent = progressivePreviewText(bState.customCadence, bState.progressive);
      redrawCanvasAndHud('custom');
    });
    containerEl.querySelector('#prog-growth-slider')?.addEventListener('change', () => rerender());

    containerEl.querySelectorAll('[data-prog-pct]').forEach((b) => {
      b.addEventListener('click', () => {
        pauseIfCardRunning('custom');
        bState.progressive.growthPercentPerCycle = Number(b.dataset.progPct);
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelector('#prog-max-slider')?.addEventListener('input', (e) => {
      const val = Number(e.target.value) / 100;
      bState.progressive.maxScaleMultiplier = val;
      pauseIfCardRunning('custom');
      saveSettings();
      const mv = containerEl.querySelector('#prog-max-val');
      if (mv) mv.textContent = `${val.toFixed(2)}x base`;
      const prevLine = containerEl.querySelector('#prog-preview-line');
      if (prevLine) prevLine.textContent = progressivePreviewText(bState.customCadence, bState.progressive);
      redrawCanvasAndHud('custom');
    });
    containerEl.querySelector('#prog-max-slider')?.addEventListener('change', () => rerender());

    containerEl.querySelectorAll('[data-prog-target]').forEach((b) => {
      b.addEventListener('click', () => {
        pauseIfCardRunning('custom');
        bState.progressive.target = b.dataset.progTarget;
        saveSettings();
        rerender();
      });
    });

    // Combo step controls
    containerEl.querySelectorAll('[data-combo-add-ex]').forEach((b) => {
      b.addEventListener('click', () => {
        pauseIfCardRunning('combo-breathing');
        bState.comboSteps.push({
          stepId: `c_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
          exerciseId: b.dataset.comboAddEx,
          minutes: 2
        });
        runtime.openMenu = null;
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-combo-set-ex]').forEach((b) => {
      b.addEventListener('click', () => {
        const [idxStr, exId] = b.dataset.comboSetEx.split(':');
        const idx = Number(idxStr);
        pauseIfCardRunning('combo-breathing');
        if (bState.comboSteps[idx]) bState.comboSteps[idx].exerciseId = exId;
        runtime.openMenu = null;
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-combo-min]').forEach((b) => {
      b.addEventListener('click', () => {
        const [idxStr, deltaStr] = b.dataset.comboMin.split(':');
        const idx = Number(idxStr);
        pauseIfCardRunning('combo-breathing');
        const st = bState.comboSteps[idx];
        if (st) st.minutes = Math.min(30, Math.max(1, (Number(st.minutes) || 2) + Number(deltaStr)));
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-combo-move]').forEach((b) => {
      b.addEventListener('click', () => {
        const [idxStr, deltaStr] = b.dataset.comboMove.split(':');
        const idx = Number(idxStr);
        const target = idx + Number(deltaStr);
        if (target < 0 || target >= bState.comboSteps.length) return;
        pauseIfCardRunning('combo-breathing');
        const tmp = bState.comboSteps[idx];
        bState.comboSteps[idx] = bState.comboSteps[target];
        bState.comboSteps[target] = tmp;
        runtime.openMenu = null;
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-combo-del]').forEach((b) => {
      b.addEventListener('click', () => {
        if (bState.comboSteps.length <= 1) return;
        const idx = Number(b.dataset.comboDel);
        pauseIfCardRunning('combo-breathing');
        bState.comboSteps.splice(idx, 1);
        runtime.openMenu = null;
        saveSettings();
        rerender();
      });
    });

    containerEl.querySelectorAll('[data-combo-skip]').forEach((b) => {
      b.addEventListener('click', skipComboStep);
    });
  }

  /* ---------- Fullscreen Guided Modal ---------- */
  function renderFullscreenModalIfOpen() {
    const mRoot = document.getElementById('modal-root');
    if (!mRoot) return;
    if (!runtime.fullscreenId) {
      if (mRoot.dataset.owner === 'breathing-fs') {
        mRoot.innerHTML = '';
        delete mRoot.dataset.owner;
      }
      return;
    }

    const cardId = runtime.fullscreenId;
    const elapsedMs = liveElapsedFor(cardId);
    const eff = effectiveCardData(cardId, elapsedMs);
    const prefix = `fs_${cardId}`;
    const isPresetCard = cardId === bState.selectedPresetId || (!['triple-breath', 'double-breath', 'custom', 'combo-breathing'].includes(cardId));
    const cardNumStr = isPresetCard ? '01.' : (cardId === 'triple-breath' ? '02.' : (cardId === 'double-breath' ? '03.' : (cardId === 'custom' ? '04.' : '05.')));

    mRoot.dataset.owner = 'breathing-fs';
    mRoot.innerHTML = `
      <div class="sy-fs-breath-backdrop" id="${prefix}_root" style="background:${cardSurfaceBg(eff.theme)};">
        <div class="sy-fs-breath-inner ${bState.focusMode ? 'focus-only' : ''}">
          ${renderCardInnerHtml(cardNumStr, cardId, isPresetCard, true)}
        </div>
      </div>
    `;

    attachInteractiveHandlers(mRoot, cardId);
    redrawCanvasAndHud(cardId);
  }

  /* ---------- Main Breathing Studio Screen ---------- */
  function renderBreathingScreen(stageEl, appState, handlers) {
    runtime.lastStageEl = stageEl;
    runtime.lastAppState = appState;
    runtime.lastHandlers = handlers;

    if (!runtime.docListenerAttached) {
      runtime.docListenerAttached = true;
      document.addEventListener('click', () => {
        if (runtime.openMenu) {
          runtime.openMenu = null;
          rerender();
        }
      });
      document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
          let dirty = false;
          if (runtime.openMenu) { runtime.openMenu = null; dirty = true; }
          if (runtime.fullscreenId) { runtime.fullscreenId = null; dirty = true; }
          if (dirty) rerender();
        }
      });
    }

    const gridCards = [
      ['01.', bState.selectedPresetId || 'coherent-5-5', true],
      ['02.', 'triple-breath', false],
      ['03.', 'double-breath', false],
      ['04.', 'custom', false]
    ];

    stageEl.innerHTML = `
      <div class="sy-portal-stack" data-testid="breathing_studio_list">
        <section class="sy-breath-hero">
          <div class="sy-breath-hero-top">
            ${!bState.focusMode
              ? '<p class="sy-kicker" style="margin:0;">SAMYUKTHA YOGA · GUIDED PRANAYAMA STUDIO</p>'
              : '<span></span>'}
            <a href="tel:+918892213318" class="sy-audio-pill-btn" style="text-decoration:none;color:var(--sy-clay);background:var(--sy-card-surface);" data-testid="breathing_call_studio_button">
              ${svgIcon('phone', 14)}
              <span>Call Studio</span>
            </a>
          </div>
          <h1 class="sy-breath-hero-title">Breathe with rhythm and calm your mind.</h1>
          ${renderAudioControlsHtml()}
        </section>

        <div class="sy-breath-grid">
          ${gridCards.map(([num, id, isPre]) => renderCardHtml(num, id, isPre)).join('')}
        </div>

        ${renderCardHtml('05.', 'combo-breathing', false)}

        ${renderCalendarAndAnalyticsHtml()}
      </div>
    `;

    // Audio Controls & Menu Handlers
    stageEl.querySelector('[data-audio-action="toggle-voice"]')?.addEventListener('click', () => {
      A.ensureContext();
      bState.voiceEnabled = !bState.voiceEnabled;
      saveSettings();
      rerender();
    });

    stageEl.querySelector('[data-audio-action="voice-vol"]')?.addEventListener('input', (e) => {
      bState.voiceVolume = Number(e.target.value) / 100;
      saveSettings();
      A.setVoiceVolume(bState.voiceVolume);
      const pctEl = stageEl.querySelector('#voice-vol-pct');
      if (pctEl) pctEl.textContent = `${e.target.value}%`;
    });

    stageEl.querySelectorAll('[data-pick-voice]').forEach((b) => {
      b.addEventListener('click', () => {
        bState.voiceTrackId = b.dataset.pickVoice;
        runtime.openMenu = null;
        saveSettings();
        A.ensureContext();
        A.playPhaseCue('INHALE', true, bState.voiceTrackId);
        rerender();
      });
    });

    stageEl.querySelector('[data-audio-action="toggle-ambience"]')?.addEventListener('click', () => {
      A.ensureContext();
      bState.ambienceEnabled = !bState.ambienceEnabled;
      saveSettings();
      syncAudioState();
      rerender();
    });

    stageEl.querySelector('[data-audio-action="ambience-vol"]')?.addEventListener('input', (e) => {
      bState.ambienceVolume = Number(e.target.value) / 100;
      saveSettings();
      syncAudioState();
      const pctEl = stageEl.querySelector('#ambience-vol-pct');
      if (pctEl) pctEl.textContent = `${e.target.value}%`;
    });

    stageEl.querySelectorAll('[data-pick-ambience]').forEach((b) => {
      b.addEventListener('click', () => {
        A.ensureContext();
        bState.ambienceTrackId = b.dataset.pickAmbience;
        runtime.openMenu = null;
        saveSettings();
        syncAudioState();
        rerender();
      });
    });

    stageEl.querySelector('#btn-focus-toggle')?.addEventListener('click', () => {
      runtime.openMenu = null;
      bState.focusMode = !bState.focusMode;
      saveSettings();
      rerender();
    });

    // Card interactive controls
    attachInteractiveHandlers(stageEl, null);

    // Calendar month & day navigation
    stageEl.querySelectorAll('[data-breath-month]').forEach((b) => {
      b.addEventListener('click', () => {
        runtime.selectedCalendarMonthKey = b.dataset.breathMonth;
        rerender();
      });
    });

    stageEl.querySelectorAll('[data-breath-day]').forEach((b) => {
      b.addEventListener('click', () => {
        runtime.selectedCalendarDayKey = runtime.selectedCalendarDayKey === b.dataset.breathDay ? null : b.dataset.breathDay;
        rerender();
      });
    });

    stageEl.querySelector('#btn-cal-dismiss-day')?.addEventListener('click', () => {
      runtime.selectedCalendarDayKey = null;
      rerender();
    });

    // Draw all 5 cards immediately
    gridCards.forEach(([, cid]) => {
      if (runtime.fullscreenId !== cid) redrawCanvasAndHud(cid);
    });
    if (runtime.fullscreenId !== 'combo-breathing') {
      redrawCanvasAndHud('combo-breathing');
    }

    renderFullscreenModalIfOpen();

    if (runtime.activeRunningId) {
      startFrameLoop();
    }
  }

  root.SamyukthaBreathingUI = {
    renderBreathingScreen,
    stopSession,
    pauseAmbienceOnTabLeave() {
      stopSession();
      if (runtime.fullscreenId) runtime.fullscreenId = null;
    }
  };
})(typeof window !== 'undefined' ? window : globalThis);
