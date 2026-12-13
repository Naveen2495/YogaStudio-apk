/* Samyuktha Yoga Members PWA — Main Application Controller, Router, Sync Lifecycle & Install Manager */
(function (root) {
  'use strict';

  const M = root.SamyukthaModels;
  const F = root.SamyukthaFirebase;
  const A = root.SamyukthaAudio;
  const PortalUI = root.SamyukthaPortalUI;
  const BreathingUI = root.SamyukthaBreathingUI;
  const LibrariesUI = root.SamyukthaLibrariesUI;
  const ProgressUI = root.SamyukthaProgressUI;

  const BASE_PATH = '/member';
  const TABS = [
    { id: 'profile', label: 'Profile', path: '/member', icon: 'person', testTag: 'nav_member_portal' },
    { id: 'breathing', label: 'Breathing', path: '/member/breathing', icon: 'air', testTag: 'nav_breathing_studio' },
    { id: 'mindfulness', label: 'Mindfulness', path: '/member/mindfulness', icon: 'spa', testTag: 'nav_mindfulness_studio' },
    { id: 'study', label: 'Study', path: '/member/study', icon: 'book', testTag: 'nav_study_materials' },
    { id: 'progress', label: 'Progress', path: '/member/progress', icon: 'trophy', testTag: 'nav_progress_studio' }
  ];

  const state = {
    booting: true,
    session: null,
    activeTab: 'profile',
    isOffline: !navigator.onLine,
    isSyncing: false,
    lastSyncedLabel: '',
    portalBundle: null,
    portalError: '',
    portalPeriod: 'WEEKLY',
    portalOffsets: { WEEKLY: 0, MONTHLY: 0, QUARTERLY: 0 },
    activeCalendarMonthKey: null,
    selectedCalendarDayKey: undefined,
    showAllAssessmentHistory: false,
    loginName: '',
    loginMobile: '',
    loginError: '',
    loginSubmitting: false,
    mindfulnessItems: [],
    mindfulnessLoading: false,
    mindfulnessError: '',
    mindfulnessFilter: { search: '', type: 'ALL', category: 'ALL' },
    studyItems: [],
    studyLoading: false,
    studyError: '',
    studyFilter: { search: '', type: 'ALL', category: 'ALL' },
    progressSubTab: 'DROP',
    progressWeekIdx: undefined,
    installPromptEvent: null,
    installBannerDismissed: sessionStorage.getItem('sy_install_dismissed') === '1'
  };

  let syncIntervalId = null;

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function showToast(msg) {
    const tRoot = document.getElementById('toast-root');
    if (!tRoot || !msg) return;
    const el = document.createElement('div');
    el.className = 'sy-toast';
    el.textContent = msg;
    tRoot.appendChild(el);
    setTimeout(() => el.remove(), 3400);
  }

  function formatTimeLabel(epochMs) {
    if (!epochMs) return '';
    return new Date(epochMs).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  function getTabFromPathname(pathname) {
    const clean = String(pathname || '/member').replace(/\/+$/, '');
    if (clean === '/member/breathing') return 'breathing';
    if (clean === '/member/mindfulness') return 'mindfulness';
    if (clean === '/member/study') return 'study';
    if (clean === '/member/progress') return 'progress';
    return 'profile';
  }

  function navigateTab(tabId, replace = false) {
    const tab = TABS.find((t) => t.id === tabId) || TABS[0];
    if (state.activeTab === 'breathing' && tab.id !== 'breathing' && BreathingUI?.stopSession?.()) {
      // stopped active breathing session when navigating away
    } else if (state.activeTab === 'breathing' && tab.id !== 'breathing') {
      BreathingUI?.pauseAmbiencePreviewOnly?.();
    }
    state.activeTab = tab.id;
    const targetUrl = tab.path;
    if (window.location.pathname !== targetUrl) {
      if (replace) history.replaceState({ tab: tab.id }, '', targetUrl);
      else history.pushState({ tab: tab.id }, '', targetUrl);
    }
    render();
    window.scrollTo({ top: 0, behavior: 'auto' });

    if (tab.id === 'mindfulness' && !state.mindfulnessItems.length && !state.mindfulnessLoading) {
      refreshLibrary('MINDFULNESS');
    } else if (tab.id === 'study' && !state.studyItems.length && !state.studyLoading) {
      refreshLibrary('STUDY');
    }
  }

  /* Multi-user safe local vault so switching member accounts on one browser never mixes Quest/Progress state */
  const MEMBER_VAULT_KEYS = [
    M.STORAGE_KEYS.BREATHING_HISTORY,
    M.STORAGE_KEYS.BREATHING_SETTINGS,
    M.STORAGE_KEYS.MINDFULNESS_HISTORY,
    M.STORAGE_KEYS.PROGRESS_CLAIMS
  ];

  function saveLocalVaultForMember(memberId) {
    if (!memberId) return;
    try {
      const vault = {};
      MEMBER_VAULT_KEYS.forEach((k) => {
        const v = localStorage.getItem(k);
        if (v !== null) vault[k] = v;
      });
      localStorage.setItem(`sy_member_vault_${memberId}`, JSON.stringify(vault));
    } catch (_) {}
  }

  function activateLocalVaultForMember(memberId) {
    if (!memberId) return;
    try {
      const raw = localStorage.getItem(`sy_member_vault_${memberId}`);
      if (raw) {
        const vault = JSON.parse(raw);
        MEMBER_VAULT_KEYS.forEach((k) => {
          if (vault[k] !== undefined) localStorage.setItem(k, vault[k]);
          else localStorage.removeItem(k);
        });
      } else {
        const prevMember = localStorage.getItem('sy_last_active_member_id');
        if (prevMember && prevMember !== memberId) {
          MEMBER_VAULT_KEYS.forEach((k) => localStorage.removeItem(k));
        }
      }
      localStorage.setItem('sy_last_active_member_id', memberId);
      BreathingUI?.reloadSettings?.();
    } catch (_) {}
  }

  function loadSession() {
    try {
      const s = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.MEMBER_SESSION) || 'null');
      return s && s.memberId ? s : null;
    } catch (_) {
      return null;
    }
  }

  function saveSession(sessionObj) {
    try {
      if (sessionObj) localStorage.setItem(M.STORAGE_KEYS.MEMBER_SESSION, JSON.stringify(sessionObj));
      else localStorage.removeItem(M.STORAGE_KEYS.MEMBER_SESSION);
    } catch (_) {}
  }

  function savePortalSnapshot(bundle) {
    try {
      if (bundle && bundle.member) {
        localStorage.setItem(M.STORAGE_KEYS.MEMBER_SNAPSHOT, JSON.stringify(bundle));
      }
    } catch (_) {}
  }

  function loadPortalSnapshot(expectedMemberId) {
    try {
      const parsed = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.MEMBER_SNAPSHOT) || 'null');
      if (parsed && parsed.member && parsed.member.id === expectedMemberId) return parsed;
    } catch (_) {}
    return null;
  }

  async function syncPortalBundle(isInitial = false) {
    if (!state.session?.memberId) return;
    if (!navigator.onLine) {
      state.isOffline = true;
      state.isSyncing = false;
      render();
      return;
    }

    state.isSyncing = true;
    if (isInitial) render();

    try {
      const bundle = await F.fetchMemberPortalBundle(state.session.memberId);
      if (bundle.memberMissing) {
        showToast('Member profile no longer exists at studio.');
        handleLogout();
        return;
      }
      const fetchedVerifier = M.computeCredentialVerifier(bundle.member.name, bundle.member.mobile);
      const nameChanged = M.normalizeMemberName(bundle.member.name) !== M.normalizeMemberName(state.session.name);
      const credChanged = Boolean(state.session.credHash && fetchedVerifier !== state.session.credHash);
      if (nameChanged || credChanged) {
        showToast('Your studio login details were updated. Please sign in again.');
        handleLogout();
        return;
      }
      if ((bundle.member.branchId || '') !== (state.session.branchId || '') || bundle.member.name !== state.session.name) {
        state.session = {
          ...state.session,
          name: bundle.member.name,
          branchId: bundle.member.branchId || ''
        };
        saveSession(state.session);
      }
      state.isOffline = false;
      state.portalError = '';
      state.portalBundle = bundle;
      state.lastSyncedLabel = formatTimeLabel(bundle.syncedAtMs);
      savePortalSnapshot(bundle);
    } catch (err) {
      state.isOffline = !navigator.onLine;
      if (!state.portalBundle) {
        state.portalError = err?.message || 'Unable to connect to Studio Firebase.';
      }
    } finally {
      state.isSyncing = false;
      state.booting = false;
      render();
    }
  }

  async function refreshLibrary(mode) {
    const isMindfulness = mode === 'MINDFULNESS';
    const branchId = state.portalBundle?.member?.branchId || state.session?.branchId || '';

    if (isMindfulness) { state.mindfulnessLoading = true; state.mindfulnessError = ''; }
    else { state.studyLoading = true; state.studyError = ''; }
    render();

    try {
      const items = isMindfulness
        ? await F.fetchMindfulnessMaterials(branchId)
        : await F.fetchStudyMaterials(branchId);

      if (isMindfulness) {
        state.mindfulnessItems = items;
        try { localStorage.setItem(M.STORAGE_KEYS.MINDFULNESS_SNAPSHOT, JSON.stringify({ branchId, items })); } catch (_) {}
      } else {
        state.studyItems = items;
        try { localStorage.setItem(M.STORAGE_KEYS.STUDY_SNAPSHOT, JSON.stringify({ branchId, items })); } catch (_) {}
      }
    } catch (err) {
      const msg = err?.message || 'Failed to sync resources from Firebase.';
      if (isMindfulness) state.mindfulnessError = msg;
      else state.studyError = msg;
    } finally {
      if (isMindfulness) state.mindfulnessLoading = false;
      else state.studyLoading = false;
      render();
    }
  }

  async function handleLogin(name, mobile) {
    state.loginName = name;
    state.loginMobile = mobile;
    state.loginError = '';
    state.loginSubmitting = true;
    render();

    try {
      const res = await F.verifyMemberCredentials(name, mobile);
      if (!res.ok || !res.member) {
        state.loginError = res.error || 'Authentication failed.';
        state.loginSubmitting = false;
        render();
        return;
      }

      const member = res.member;
      if (state.session?.memberId && state.session.memberId !== member.id) {
        saveLocalVaultForMember(state.session.memberId);
      }
      activateLocalVaultForMember(member.id);

      const newSession = {
        memberId: member.id,
        name: member.name,
        branchId: member.branchId || '',
        credHash: M.computeCredentialVerifier(member.name, member.mobile),
        loggedInAt: Date.now()
      };
      state.session = newSession;
      saveSession(newSession);

      state.loginSubmitting = false;
      state.loginName = '';
      state.loginMobile = '';
      state.portalBundle = null;
      state.mindfulnessItems = [];
      state.studyItems = [];

      await syncPortalBundle(true);
      refreshLibrary('MINDFULNESS');
      refreshLibrary('STUDY');
      startForegroundPolling();
    } catch (err) {
      state.loginError = err?.message || 'Unable to verify credentials with Studio Firebase.';
      state.loginSubmitting = false;
      render();
    }
  }

  function handleLogout() {
    if (state.session?.memberId) {
      saveLocalVaultForMember(state.session.memberId);
    }
    stopForegroundPolling();
    BreathingUI?.stopSession?.();
    LibrariesUI?.closeAllModals?.();
    A?.stopAll?.();

    state.session = null;
    state.portalBundle = null;
    state.portalError = '';
    state.mindfulnessItems = [];
    state.studyItems = [];
    saveSession(null);
    try { localStorage.removeItem(M.STORAGE_KEYS.MEMBER_SNAPSHOT); } catch (_) {}

    history.replaceState({ tab: 'profile' }, '', BASE_PATH);
    state.activeTab = 'profile';
    const appRoot = document.getElementById('app-root');
    if (appRoot) delete appRoot.dataset.shellMounted;
    render();
  }

  function startForegroundPolling() {
    stopForegroundPolling();
    if (!state.session) return;
    syncIntervalId = setInterval(() => {
      if (document.visibilityState === 'visible' && navigator.onLine && state.session) {
        syncPortalBundle(false);
        if (state.activeTab === 'mindfulness') refreshLibrary('MINDFULNESS');
        else if (state.activeTab === 'study') refreshLibrary('STUDY');
      }
    }, 22000);
  }

  function stopForegroundPolling() {
    if (syncIntervalId) {
      clearInterval(syncIntervalId);
      syncIntervalId = null;
    }
  }

  function tabIconSvg(iconName) {
    switch (iconName) {
      case 'person':
        return `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z"/></svg>`;
      case 'air':
        return `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M14.5 17c0 1.65-1.35 3-3 3s-3-1.35-3-3h2c0 .55.45 1 1 1s1-.45 1-1-.45-1-1-1H2v-2h9.5c1.65 0 3 1.35 3 3zM19 6.5C19 4.57 17.43 3 15.5 3S12 4.57 12 6.5h2c0-.83.67-1.5 1.5-1.5s1.5.67 1.5 1.5S16.33 8 15.5 8H2v2h13.5c1.93 0 3.5-1.57 3.5-3.5zM18.5 11H2v2h16.5c.83 0 1.5.67 1.5 1.5s-.67 1.5-1.5 1.5v2c1.93 0 3.5-1.57 3.5-3.5S20.43 11 18.5 11z"/></svg>`;
      case 'spa':
        return `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M12 6c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm9 10v-2c-2.24 0-4.16-.96-5.6-2.68l-1.34-1.6c-.38-.46-.95-.72-1.55-.72h-1.02c-.6 0-1.17.26-1.55.72l-1.34 1.6C7.16 13.04 5.24 14 3 14v2c2.77 0 5.19-1.17 7-3.25V15l-3.88 1.55C5.45 16.82 5 17.48 5 18.21c0 1.1.9 2 2 2h10c1.1 0 2-.9 2-2 0-.73-.45-1.39-1.12-1.66L14 15v-2.25c1.81 2.08 4.23 3.25 7 3.25z"/></svg>`;
      case 'book':
        return `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1zm0 13.5c-1.1-.35-2.3-.5-3.5-.5-1.7 0-4.15.65-5.5 1.5V8c1.35-.85 3.8-1.5 5.5-1.5 1.2 0 2.4.15 3.5.5v11.5z"/></svg>`;
      case 'trophy':
        return `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M19 5h-2V3H7v2H5c-1.1 0-2 .9-2 2v1c0 2.55 1.92 4.63 4.39 4.94A5.01 5.01 0 0 0 11 15.9V19H7v2h10v-2h-4v-3.1a5.01 5.01 0 0 0 3.61-2.96C19.08 12.63 21 10.55 21 8V7c0-1.1-.9-2-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8zm14 0c0 1.3-.84 2.4-2 2.82V7h2v1z"/></svg>`;
      default:
        return '';
    }
  }

  function isIosNonStandalone() {
    const ua = navigator.userAgent || '';
    const isIos = /iPad|iPhone|iPod/.test(ua) && !window.MSStream;
    const isStandalone = window.matchMedia('(display-mode: standalone)').matches || navigator.standalone === true;
    return isIos && !isStandalone;
  }

  function renderGlobalBannersHtml() {
    const banners = [];
    if (state.isOffline) {
      banners.push(`
        <div class="sy-banner sy-banner-offline" role="status" data-testid="offline-banner">
          <span>Offline — showing cached snapshot${state.lastSyncedLabel ? ` saved at ${esc(state.lastSyncedLabel)}` : ''}. Not live data.</span>
          <button type="button" class="sy-btn sy-btn-outline sy-btn-compact" id="banner-retry-sync">Retry Sync</button>
        </div>
      `);
    }

    const canOfferInstall = !state.installBannerDismissed && (state.installPromptEvent || isIosNonStandalone());
    if (canOfferInstall) {
      banners.push(`
        <div class="sy-banner sy-banner-install" data-testid="pwa-install-banner">
          <div>
            <strong>Install Samyuktha Member App</strong>
            <div class="sy-banner-install-sub">Add to your home screen for one-tap access (optional)</div>
          </div>
          <div class="sy-banner-actions">
            <button type="button" class="sy-btn sy-btn-gold sy-btn-compact" id="btn-pwa-install">
              ${state.installPromptEvent ? 'Install' : 'How to Add'}
            </button>
            <button type="button" class="sy-btn sy-btn-outline sy-btn-compact sy-banner-dismiss" id="btn-pwa-dismiss">
              Dismiss
            </button>
          </div>
        </div>
      `);
    }
    if (!banners.length) return '';
    return `<div class="sy-global-banners">${banners.join('')}</div>`;
  }

  function render() {
    const appRoot = document.getElementById('app-root');
    if (!appRoot) return;

    if (state.booting) return;

    if (!state.session) {
      PortalUI.renderLoginScreen(appRoot, state, { onLogin: handleLogin });
      return;
    }

    // StudioAppShell.kt parity: 600px NavigationRail (no logo in rail, bottom Logout) & compact NavigationBar
    let stageEl = document.getElementById('sy-tab-stage');
    if (!stageEl || appRoot.dataset.shellMounted !== '1') {
      appRoot.dataset.shellMounted = '1';
      appRoot.innerHTML = `
        <div class="sy-shell" data-testid="member-shell">
          <aside class="sy-rail" aria-label="Primary Navigation">
            <div class="sy-rail-top-space"></div>
            ${TABS.map((t) => `
              <button type="button" class="sy-rail-item ${state.activeTab === t.id ? 'active' : ''}" data-nav-tab="${t.id}" data-testid="${t.testTag}">
                <span class="sy-rail-pill">${tabIconSvg(t.icon)}</span>
                <span class="sy-rail-label">${t.label}</span>
              </button>
            `).join('')}
            <div class="sy-rail-spacer"></div>
            <button type="button" class="sy-rail-item sy-rail-logout" id="rail-logout-btn" data-testid="rail_logout_button">
              <span class="sy-rail-pill">
                <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/></svg>
              </span>
              <span class="sy-rail-label">Logout</span>
            </button>
          </aside>

          <main class="sy-main-scroll">
            <div class="sy-main-inner">
              <div id="sy-banners-host"></div>
              <div id="sy-tab-stage"></div>
            </div>
          </main>

          <nav class="sy-bottom-nav" aria-label="Bottom Navigation">
            ${TABS.map((t) => `
              <button type="button" class="sy-bottom-item ${state.activeTab === t.id ? 'active' : ''}" data-nav-tab="${t.id}" data-testid="${t.testTag}_bottom">
                <span class="sy-nav-pill">${tabIconSvg(t.icon)}</span>
                <span class="sy-nav-label">${t.label}</span>
              </button>
            `).join('')}
          </nav>
        </div>
      `;

      appRoot.querySelectorAll('[data-nav-tab]').forEach((btn) => {
        btn.addEventListener('click', () => navigateTab(btn.dataset.navTab));
      });
      appRoot.querySelector('#rail-logout-btn')?.addEventListener('click', handleLogout);
    } else {
      appRoot.querySelectorAll('[data-nav-tab]').forEach((btn) => {
        btn.classList.toggle('active', btn.dataset.navTab === state.activeTab);
      });
    }

    const bannersHost = document.getElementById('sy-banners-host');
    if (bannersHost) {
      bannersHost.innerHTML = renderGlobalBannersHtml();
      bannersHost.querySelector('#banner-retry-sync')?.addEventListener('click', () => syncPortalBundle(false));
      bannersHost.querySelector('#btn-pwa-dismiss')?.addEventListener('click', () => {
        state.installBannerDismissed = true;
        sessionStorage.setItem('sy_install_dismissed', '1');
        render();
      });
      bannersHost.querySelector('#btn-pwa-install')?.addEventListener('click', async () => {
        if (state.installPromptEvent) {
          state.installPromptEvent.prompt();
          await state.installPromptEvent.userChoice.catch(() => {});
          state.installPromptEvent = null;
          render();
        } else {
          showIosInstallModal();
        }
      });
    }

    stageEl = document.getElementById('sy-tab-stage');
    if (!stageEl) return;

    const commonHandlers = {
      onLogout: handleLogout,
      onManualSync: () => syncPortalBundle(false),
      onNavigateTab: (t) => navigateTab(t),
      onToast: showToast,
      onUpdatePortalUi: (patch) => {
        Object.assign(state, patch);
        render();
      },
      onRefreshLibrary: (mode) => refreshLibrary(mode),
      onUpdateLibraryFilter: (mode, patch, opts) => {
        if (mode === 'MINDFULNESS') Object.assign(state.mindfulnessFilter, patch);
        else Object.assign(state.studyFilter, patch);
        const searchHadFocus = opts?.skipFocusLoss && document.activeElement?.id === 'lib-search-input';
        const selStart = searchHadFocus ? document.activeElement.selectionStart : null;
        render();
        if (searchHadFocus) {
          const inp = document.getElementById('lib-search-input');
          if (inp) {
            inp.focus();
            if (selStart !== null) inp.setSelectionRange(selStart, selStart);
          }
        }
      },
      onUpdateProgressUi: (patch) => {
        Object.assign(state, patch);
        render();
      }
    };

    if (state.activeTab === 'breathing') {
      BreathingUI.renderBreathingScreen(stageEl, state, commonHandlers);
    } else if (state.activeTab === 'mindfulness') {
      LibrariesUI.renderMindfulnessScreen(stageEl, state, commonHandlers);
    } else if (state.activeTab === 'study') {
      LibrariesUI.renderStudyScreen(stageEl, state, commonHandlers);
    } else if (state.activeTab === 'progress') {
      ProgressUI.renderProgressScreen(stageEl, state, commonHandlers);
    } else {
      PortalUI.renderProfileScreen(stageEl, state, commonHandlers);
    }
  }

  function showIosInstallModal() {
    const mRoot = document.getElementById('modal-root');
    if (!mRoot) return;
    mRoot.innerHTML = `
      <div class="sy-modal-backdrop" id="ios-install-bg">
        <div class="sy-modal-sheet sy-modal-sm" role="dialog" aria-modal="true">
          <div class="sy-modal-header">
            <strong class="sy-modal-title">Add to iPhone Home Screen</strong>
            <button type="button" class="sy-icon-btn" id="ios-install-close" aria-label="Close">✕</button>
          </div>
          <p class="sy-modal-copy">
            1. Tap the <strong>Share</strong> icon in Safari's toolbar.<br/>
            2. Scroll down and tap <strong>Add to Home Screen</strong>.<br/>
            3. Tap <strong>Add</strong> — Samyuktha Member opens full-screen just like an app.
          </p>
          <button type="button" class="sy-btn sy-btn-primary sy-btn-block" id="ios-install-ok">Got It</button>
        </div>
      </div>
    `;
    const close = () => { mRoot.innerHTML = ''; };
    mRoot.querySelector('#ios-install-close').addEventListener('click', close);
    mRoot.querySelector('#ios-install-ok').addEventListener('click', close);
    mRoot.querySelector('#ios-install-bg').addEventListener('click', (e) => { if (e.target.id === 'ios-install-bg') close(); });
  }

  async function boot() {
    state.activeTab = getTabFromPathname(window.location.pathname);

    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('./sw.js', { scope: './' }).catch(() => {});
    }

    window.addEventListener('beforeinstallprompt', (e) => {
      e.preventDefault();
      state.installPromptEvent = e;
      render();
    });

    window.addEventListener('popstate', () => {
      state.activeTab = getTabFromPathname(window.location.pathname);
      render();
    });

    window.addEventListener('online', () => {
      state.isOffline = false;
      if (state.session) {
        render();
        syncPortalBundle(true);
      } else {
        render();
      }
    });

    window.addEventListener('offline', () => {
      state.isOffline = true;
      render();
    });

    document.addEventListener('visibilitychange', () => {
      if (document.visibilityState === 'visible' && state.session && navigator.onLine) {
        syncPortalBundle(false);
      }
    });

    const savedSession = loadSession();
    if (savedSession) {
      state.session = savedSession;
      activateLocalVaultForMember(savedSession.memberId);

      const cachedBundle = loadPortalSnapshot(savedSession.memberId);
      if (cachedBundle) {
        state.portalBundle = cachedBundle;
        state.lastSyncedLabel = formatTimeLabel(cachedBundle.syncedAtMs);
      }
      try {
        const mfSnap = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.MINDFULNESS_SNAPSHOT) || 'null');
        if (mfSnap && Array.isArray(mfSnap.items)) state.mindfulnessItems = mfSnap.items;
        const stSnap = JSON.parse(localStorage.getItem(M.STORAGE_KEYS.STUDY_SNAPSHOT) || 'null');
        if (stSnap && Array.isArray(stSnap.items)) state.studyItems = stSnap.items;
      } catch (_) {}

      state.booting = false;
      render();
      if (navigator.onLine) {
        await syncPortalBundle(false);
        refreshLibrary('MINDFULNESS');
        refreshLibrary('STUDY');
      }
      startForegroundPolling();
    } else {
      state.booting = false;
      render();
    }
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})(typeof window !== 'undefined' ? window : globalThis);
