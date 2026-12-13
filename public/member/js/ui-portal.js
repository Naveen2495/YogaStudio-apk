/* Samyuktha Yoga Members PWA — Login & Member Portal Screens (100% Roboto Sans-Serif Parity) */
(function (root) {
  'use strict';

  const M = root.SamyukthaModels;

  function esc(val) {
    return String(val ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function svgIcon(name, size = 18) {
    const paths = {
      person: '<path d="M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z"/>',
      phone: '<path d="M6.62 10.79a15.05 15.05 0 0 0 6.59 6.59l2.2-2.2c.27-.27.67-.36 1.02-.24 1.12.37 2.33.57 3.57.57.55 0 1 .45 1 1V20c0 .55-.45 1-1 1-9.39 0-17-7.61-17-17 0-.55.45-1 1-1h3.5c.55 0 1 .45 1 1 0 1.25.2 2.45.57 3.57.11.35.03.74-.25 1.02l-2.2 2.2z"/>',
      bell: '<path d="M12 22c1.1 0 2-.9 2-2h-4a2 2 0 0 0 2 2zm6-6v-5c0-3.07-1.64-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z"/>',
      logout: '<path d="M17 7l-1.41 1.41L18.17 11H8v2h10.17l-2.58 2.58L17 17l5-5zM4 5h8V3H4c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h8v-2H4V5z"/>',
      pin: '<path d="M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5a2.5 2.5 0 1 1 0-5 2.5 2.5 0 0 1 0 5z"/>',
      clock: '<path d="M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z"/>',
      check: '<path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-2 15-5-5 1.41-1.41L10 14.17l7.59-7.59L19 8l-9 9z"/>',
      flame: '<path d="M13.5.67s.74 2.65.74 4.8c0 2.06-1.35 3.73-3.41 3.73-2.07 0-3.63-1.67-3.63-3.73l.03-.36C5.21 7.51 4 10.62 4 14c0 4.42 3.58 8 8 8s8-3.58 8-8C20 8.61 17.41 3.8 13.5.67zM11.71 19c-1.78 0-3.22-1.4-3.22-3.14 0-1.62 1.05-2.76 2.81-3.12 1.77-.36 3.6-1.21 4.62-2.58.39 1.29.59 2.65.59 4.04 0 2.65-2.15 4.8-4.8 4.8z"/>',
      trophy: '<path d="M19 5h-2V3H7v2H5c-1.1 0-2 .9-2 2v1c0 2.55 1.92 4.63 4.39 4.94A5.01 5.01 0 0 0 11 15.9V19H7v2h10v-2h-4v-3.1a5.01 5.01 0 0 0 3.61-2.96C19.08 12.63 21 10.55 21 8V7c0-1.1-.9-2-2-2zM5 8V7h2v3.82C5.84 10.4 5 9.3 5 8zm14 0c0 1.3-.84 2.4-2 2.82V7h2v1z"/>',
      chevronL: '<path d="M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z"/>',
      chevronR: '<path d="M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"/>',
      campaign: '<path d="M18 11v2h4v-2h-4zm-2 6.61c.96.71 2.21 1.65 3.2 2.39.4-.53.8-1.07 1.2-1.6-.99-.74-2.24-1.68-3.2-2.4-.4.54-.8 1.08-1.2 1.61zM20.4 5.6c-.4-.53-.8-1.07-1.2-1.6-.99.74-2.24 1.68-3.2 2.4.4.53.8 1.07 1.2 1.6.96-.72 2.21-1.65 3.2-2.4zM4 9c-1.1 0-2 .9-2 2v2c0 1.1.9 2 2 2h1v4h2v-4h1l5 3V6L8 9H4zm11.5 3c0-1.33-.58-2.53-1.5-3.35v6.69c.92-.81 1.5-2.01 1.5-3.34z"/>',
      receipt: '<path d="M19.5 3.5 18 2l-1.5 1.5L15 2l-1.5 1.5L12 2l-1.5 1.5L9 2 7.5 3.5 6 2v14H3v3c0 1.66 1.34 3 3 3h12c1.66 0 3-1.34 3-3V2l-1.5 1.5zM19 19c0 .55-.45 1-1 1s-1-.45-1-1v-3H8V5h11v14z"/>',
      spa: '<path d="M15.49 9.63c-.18-2.79-1.31-5.51-3.43-7.63-2.14 2.14-3.32 4.86-3.55 7.63 1.28.68 2.46 1.56 3.49 2.63 1.03-1.06 2.21-1.94 3.49-2.63zm-6.5 2.65c-.14-.1-.3-.19-.45-.29.15.11.31.19.45.29zm6.42-.25c-.13.09-.27.16-.4.26.13-.1.27-.17.4-.26zM12 15.45C9.85 12.17 6.18 10 2 10c0 5.32 3.36 9.82 8.03 11.49.63.23 1.29.4 1.97.51.68-.12 1.33-.29 1.97-.51C18.64 19.82 22 15.32 22 10c-4.18 0-7.85 2.17-10 5.45z"/>',
      star: '<path d="m12 17.27 6.18 3.73-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"/>',
      arrowR: '<path d="M12 4l-1.41 1.41L16.17 11H4v2h12.17l-5.58 5.59L12 20l8-8z"/>',
      refresh: '<path d="M17.65 6.35A7.958 7.958 0 0 0 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08A5.99 5.99 0 0 1 12 18c-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"/>'
    };
    return `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">${paths[name] || ''}</svg>`;
  }

  function initials(name) {
    const parts = String(name || 'S').trim().split(/\s+/).filter(Boolean);
    if (!parts.length) return 'S';
    if (parts.length === 1) return parts[0][0].toUpperCase();
    return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
  }

  /* =========================================================================
     LOGIN SCREEN (LoginScreen.kt exact parity)
     ========================================================================= */
  function renderLoginScreen(appRoot, state, { onLogin }) {
    delete appRoot.dataset.shellMounted;
    appRoot.innerHTML = `
      <div class="sy-login-screen" data-testid="login_screen">
        <div class="sy-login-card">
          <div class="sy-login-logo-box">
            <img src="./assets/brand_logo.png" alt="Samyuktha Yoga Logo" />
          </div>
          <h1 class="sy-login-title">Samyuktha Yoga Members Login</h1>

          <form class="sy-login-form" id="sy-login-form" novalidate>
            <label class="sy-outlined-field">
              <span class="sy-outlined-label">Registered Full Name *</span>
              <div class="sy-input-wrap">
                <span class="sy-input-icon">${svgIcon('person', 20)}</span>
                <input
                  id="login-name-input"
                  type="text"
                  autocomplete="name"
                  placeholder="Enter your registered full name"
                  value="${esc(state.loginName)}"
                  data-testid="login_name_input"
                  required
                />
              </div>
            </label>

            <label class="sy-outlined-field">
              <span class="sy-outlined-label">Registered Mobile Number *</span>
              <div class="sy-input-wrap">
                <span class="sy-input-icon">${svgIcon('phone', 20)}</span>
                <input
                  id="login-mobile-input"
                  type="tel"
                  inputmode="tel"
                  autocomplete="tel"
                  placeholder="Enter your registered mobile number"
                  value="${esc(state.loginMobile)}"
                  data-testid="login_mobile_input"
                  required
                />
              </div>
            </label>

            <p class="sy-login-helper">Sign in with the same name &amp; mobile registered in the Samyuktha Members app.</p>

            ${state.loginError ? `<p class="sy-login-error" role="alert" data-testid="login_error_text">${esc(state.loginError)}</p>` : ''}

            <button
              type="submit"
              class="sy-btn sy-btn-primary sy-btn-block sy-login-submit"
              ${state.loginSubmitting ? 'disabled' : ''}
              data-testid="login_submit_button"
            >
              ${state.loginSubmitting ? 'Syncing Profile...' : 'Enter Member Profile'}
            </button>
          </form>
        </div>
      </div>
    `;

    const form = document.getElementById('sy-login-form');
    const nameEl = document.getElementById('login-name-input');
    const mobEl = document.getElementById('login-mobile-input');
    form?.addEventListener('submit', (e) => {
      e.preventDefault();
      if (state.loginSubmitting) return;
      onLogin(nameEl?.value || '', mobEl?.value || '');
    });
  }

  /* =========================================================================
     NOTIFICATION & PAYMENT HISTORY MODALS
     ========================================================================= */
  function buildMemberNotifications(bundle, membershipInfo, streakStats) {
    const items = [];
    const m = bundle?.member || {};
    const pkg = bundle?.packageSummary || {};

    if (m.customMessage && String(m.customMessage).trim()) {
      items.push({
        kind: 'STUDIO',
        pill: 'Studio Note',
        pillClass: 'sy-pill-clay',
        title: 'Studio Message for You',
        body: String(m.customMessage).trim(),
        meta: bundle.branchDisplay || 'Studio'
      });
    }

    if (membershipInfo.daysUntilExpiry !== null) {
      if (membershipInfo.daysUntilExpiry < 0) {
        items.push({
          kind: 'RENEWAL',
          pill: 'Expired',
          pillClass: 'sy-pill-error',
          title: 'Membership Renewal Due',
          body: `Your ${pkg.packageName} plan expired ${Math.abs(membershipInfo.daysUntilExpiry)} day(s) ago. Visit front desk to renew.`,
          meta: `Ended ${pkg.endDateDisplay}`
        });
      } else if (membershipInfo.daysUntilExpiry <= 7) {
        items.push({
          kind: 'RENEWAL',
          pill: 'Expiring Soon',
          pillClass: 'sy-pill-warning',
          title: 'Plan Renewing Soon',
          body: membershipInfo.daysUntilExpiry === 0
            ? `Your ${pkg.packageName} membership renews today.`
            : `${membershipInfo.daysUntilExpiry} day(s) left in your ${pkg.packageName} cycle.`,
          meta: `Ends ${pkg.endDateDisplay}`
        });
      }
    }

    if (pkg.dueAmount > 0) {
      const formattedDue = M.formatCurrencyAmount(pkg.dueAmount, bundle?.studioSettings?.currency || 'INR');
      items.push({
        kind: 'BILLING',
        pill: 'Balance Due',
        pillClass: 'sy-pill-warning',
        title: `Pending Balance: ${formattedDue}`,
        body: pkg.dueDate ? `Scheduled due date: ${M.formatDisplayDate(pkg.dueDate) || pkg.dueDate}.` : 'Synced from Studio Front Desk.',
        meta: pkg.paymentStatusLabel
      });
    }

    if (m.trainerAssessment || m.fitnessActionPlan) {
      items.push({
        kind: 'ASSESSMENT',
        pill: 'Coach Note',
        pillClass: 'sy-pill-olive',
        title: 'Latest Trainer Assessment Available',
        body: (m.trainerAssessment || m.fitnessActionPlan || '').slice(0, 140),
        meta: [m.trainerName, m.assessmentDate].filter(Boolean).join(' • ') || 'Coach Feedback'
      });
    }

    if (streakStats.currentStreak >= 3) {
      items.push({
        kind: 'STREAK',
        pill: 'Milestone Flow',
        pillClass: 'sy-pill-active',
        title: `${streakStats.currentStreak}-Day Practice Streak!`,
        body: 'Keep your consistent rhythm going — check Weekly Drops in the Progress tab for posture cards.',
        meta: `Best streak: ${streakStats.longestStreak} days`
      });
    }

    if (!items.length) {
      items.push({
        kind: 'INFO',
        pill: 'Synced',
        pillClass: 'sy-pill-active',
        title: 'Everything is Up to Date',
        body: 'Your membership, attendance, billing, and coach notes are live-synced with Samyuktha Studio.',
        meta: bundle?.branchDisplay || 'Studio Member'
      });
    }
    return items;
  }

  function openNotificationsModal(notifications) {
    const mRoot = document.getElementById('modal-root');
    if (!mRoot) return;
    mRoot.innerHTML = `
      <div class="sy-modal-backdrop" id="notif-modal-bg">
        <div class="sy-modal-sheet sy-modal-sm" role="dialog" aria-modal="true" aria-label="Studio Notifications">
          <div class="sy-modal-header">
            <strong class="sy-modal-title">Studio Updates &amp; Alerts</strong>
            <button type="button" class="sy-icon-btn" id="notif-modal-close" aria-label="Close">✕</button>
          </div>
          <div style="display:flex;flex-direction:column;gap:10px;">
            ${notifications.map((n) => `
              <div class="sy-meta-cell" style="padding:12px 14px;">
                <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:4px;">
                  <span class="sy-pill ${n.pillClass}">${esc(n.pill)}</span>
                  <span style="font-size:11px;color:var(--sy-ink-muted);font-weight:600;">${esc(n.meta)}</span>
                </div>
                <div style="font-weight:700;font-size:14px;color:var(--sy-ink);margin-bottom:3px;">${esc(n.title)}</div>
                <div style="font-size:13px;color:var(--sy-ink-soft);line-height:1.45;">${esc(n.body)}</div>
              </div>
            `).join('')}
          </div>
        </div>
      </div>
    `;
    const close = () => { mRoot.innerHTML = ''; };
    mRoot.querySelector('#notif-modal-close')?.addEventListener('click', close);
    mRoot.querySelector('#notif-modal-bg')?.addEventListener('click', (e) => {
      if (e.target.id === 'notif-modal-bg') close();
    });
  }

  function openPaymentsModal(packageSummary, studioCurrency) {
    const mRoot = document.getElementById('modal-root');
    if (!mRoot) return;
    const payments = packageSummary.recentPayments || [];
    mRoot.innerHTML = `
      <div class="sy-modal-backdrop" id="pay-modal-bg">
        <div class="sy-modal-sheet sy-modal-sm" role="dialog" aria-modal="true" aria-label="Payment History">
          <div class="sy-modal-header">
            <strong class="sy-modal-title">Fees &amp; Payment History</strong>
            <button type="button" class="sy-icon-btn" id="pay-modal-close" aria-label="Close">✕</button>
          </div>
          <div class="sy-billing-strip" style="margin-bottom:12px;">
            <div>
              <div class="sy-meta-label">Current Package</div>
              <div class="sy-billing-amount">${esc(packageSummary.packageName)} · ${esc(packageSummary.feesPaidDisplay)}</div>
              <div class="sy-billing-sub">${esc(packageSummary.paymentDetailsDisplay)}</div>
            </div>
            <span class="sy-pill ${packageSummary.dueAmount > 0 ? 'sy-pill-warning' : 'sy-pill-active'}">${esc(packageSummary.paymentStatusLabel)}</span>
          </div>
          <div style="display:flex;flex-direction:column;gap:8px;">
            ${payments.length ? payments.map((p) => {
              const amtStr = M.formatCurrencyAmount(p.amount, p.currency || studioCurrency) || String(p.amount || 'Recorded');
              const dtStr = M.formatDisplayDate(p.paidDate || p.createdAtDate) || p.paidDate || 'Studio Entry';
              const subBits = [p.packageName, p.method, p.receiptNumber ? `Ref: ${p.receiptNumber}` : '', p.notes].filter(Boolean);
              return `
                <div class="sy-day-log-row" style="padding:10px 12px;">
                  <div>
                    <div style="font-weight:700;color:var(--sy-ink);font-size:14px;">${esc(amtStr)}</div>
                    <div style="font-size:12px;color:var(--sy-ink-soft);margin-top:2px;">${esc(subBits.join(' • ') || 'Studio Payment')}</div>
                  </div>
                  <div style="text-align:right;">
                    <span class="sy-pill sy-pill-clay">${esc(p.status || 'Paid')}</span>
                    <div style="font-size:11px;color:var(--sy-ink-muted);margin-top:3px;">${esc(dtStr)}</div>
                  </div>
                </div>
              `;
            }).join('') : `
              <p class="sy-modal-copy" style="text-align:center;margin:12px 0;">No itemized fee receipts recorded separately yet.</p>
            `}
          </div>
        </div>
      </div>
    `;
    const close = () => { mRoot.innerHTML = ''; };
    mRoot.querySelector('#pay-modal-close')?.addEventListener('click', close);
    mRoot.querySelector('#pay-modal-bg')?.addEventListener('click', (e) => {
      if (e.target.id === 'pay-modal-bg') close();
    });
  }

  /* =========================================================================
     PORTAL CHARTS (WellnessPracticeChart + PracticeIntensityArc Canvas)
     ========================================================================= */
  function drawPracticeChartCanvas(canvas, points, selectedIdx, avgPerSlot) {
    if (!canvas || !points.length) return;
    const dpr = window.devicePixelRatio || 1;
    const cssW = Math.max(260, canvas.clientWidth || 320);
    const cssH = 175;
    canvas.width = Math.round(cssW * dpr);
    canvas.height = Math.round(cssH * dpr);
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, cssW, cssH);

    const maxVal = Math.max(1, ...points.map((p) => p.value || 0));
    const slotW = cssW / points.length;
    const padTop = 18;
    const padBot = 16;
    const drawH = cssH - padTop - padBot;
    const trackW = Math.min(52, Math.max(24, slotW * 0.62));
    const peakVal = Math.max(...points.map((p) => p.value || 0));

    // Capsule track slots behind every data column
    points.forEach((p, idx) => {
      const cx = (idx + 0.5) * slotW;
      const isSelected = idx === selectedIdx;
      ctx.beginPath();
      const rx = cx - trackW / 2;
      const ry = padTop;
      const rr = trackW / 2;
      ctx.roundRect(rx, ry, trackW, drawH, rr);
      ctx.fillStyle = isSelected ? 'rgba(180, 84, 51, 0.12)' : 'rgba(255, 229, 196, 0.24)';
      ctx.fill();
      if (isSelected) {
        ctx.strokeStyle = 'rgba(180, 84, 51, 0.45)';
        ctx.lineWidth = 1.2;
        ctx.stroke();
      }
    });

    // Midpoint dotted line
    const midY = padTop + drawH * 0.5;
    ctx.save();
    ctx.setLineDash([3, 5]);
    ctx.strokeStyle = 'rgba(141, 122, 106, 0.26)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(8, midY);
    ctx.lineTo(cssW - 8, midY);
    ctx.stroke();
    ctx.restore();

    // Average dashed line
    if (avgPerSlot > 0) {
      const avgY = padTop + drawH * (1 - Math.min(1, avgPerSlot / maxVal));
      ctx.save();
      ctx.setLineDash([5, 4]);
      ctx.strokeStyle = 'rgba(141, 154, 91, 0.78)';
      ctx.lineWidth = 1.3;
      ctx.beginPath();
      ctx.moveTo(8, avgY);
      ctx.lineTo(cssW - 8, avgY);
      ctx.stroke();
      ctx.setLineDash([]);
      ctx.beginPath();
      ctx.arc(cssW - 10, avgY, 3.2, 0, Math.PI * 2);
      ctx.fillStyle = '#8D9A5B';
      ctx.fill();
      ctx.restore();
    }

    // Baseline
    const baseY = padTop + drawH;
    ctx.strokeStyle = 'rgba(107, 70, 54, 0.18)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(10, baseY);
    ctx.lineTo(cssW - 10, baseY);
    ctx.stroke();

    // Vertical tapered stems & glowing top orbs
    points.forEach((p, idx) => {
      const val = p.value || 0;
      const cx = (idx + 0.5) * slotW;
      const isSelected = idx === selectedIdx;
      const isPeak = val > 0 && val === peakVal;

      if (val <= 0) {
        // Hollow rest ring on baseline
        ctx.beginPath();
        ctx.arc(cx, baseY - 6, isSelected ? 5.5 : 4.2, 0, Math.PI * 2);
        ctx.fillStyle = '#FFFFFDF2';
        ctx.fill();
        ctx.strokeStyle = isSelected ? '#B45433' : 'rgba(141, 122, 106, 0.55)';
        ctx.lineWidth = isSelected ? 2 : 1.5;
        ctx.stroke();
        return;
      }

      const ratio = Math.min(1, val / maxVal);
      const topY = padTop + drawH * (1 - ratio * 0.90);
      const stemBot = baseY - 4;

      // Gradient stem
      const grad = ctx.createLinearGradient(cx, topY, cx, stemBot);
      if (isPeak) {
        grad.addColorStop(0, '#8F3F24');
        grad.addColorStop(1, 'rgba(180, 84, 51, 0.35)');
      } else {
        grad.addColorStop(0, '#2E381F');
        grad.addColorStop(1, 'rgba(141, 154, 91, 0.32)');
      }
      ctx.strokeStyle = grad;
      ctx.lineWidth = isSelected ? 5.5 : 4;
      ctx.lineCap = 'round';
      ctx.beginPath();
      ctx.moveTo(cx, stemBot);
      ctx.lineTo(cx, topY);
      ctx.stroke();

      // Rhythm notch ticks on tall stems
      for (let ty = stemBot - 14; ty > topY + 8; ty -= 14) {
        ctx.beginPath();
        ctx.moveTo(cx - 4.5, ty);
        ctx.lineTo(cx + 4.5, ty);
        ctx.strokeStyle = 'rgba(255, 253, 249, 0.55)';
        ctx.lineWidth = 1.2;
        ctx.stroke();
      }

      // Root dot
      ctx.beginPath();
      ctx.arc(cx, stemBot, 3, 0, Math.PI * 2);
      ctx.fillStyle = isPeak ? 'rgba(180, 84, 51, 0.55)' : 'rgba(141, 154, 91, 0.65)';
      ctx.fill();

      // Glowing halo + orbital ring + core bead
      const mainColor = isPeak ? '#B45433' : '#2E381F';
      ctx.beginPath();
      ctx.arc(cx, topY, isSelected ? 12 : 9, 0, Math.PI * 2);
      ctx.fillStyle = isPeak ? 'rgba(180, 84, 51, 0.18)' : 'rgba(46, 56, 31, 0.16)';
      ctx.fill();

      if (isSelected) {
        ctx.beginPath();
        ctx.arc(cx, topY, 9.5, 0, Math.PI * 2);
        ctx.strokeStyle = mainColor;
        ctx.lineWidth = 1.4;
        ctx.stroke();
      }

      ctx.beginPath();
      ctx.arc(cx, topY, isSelected ? 6.5 : 5.5, 0, Math.PI * 2);
      ctx.fillStyle = mainColor;
      ctx.fill();

      ctx.beginPath();
      ctx.arc(cx, topY, 2.5, 0, Math.PI * 2);
      ctx.fillStyle = '#FFFFFDF2';
      ctx.fill();
    });
  }

  function drawIntensityArcCanvas(canvas, score) {
    if (!canvas) return;
    const dpr = window.devicePixelRatio || 1;
    const size = 228;
    canvas.width = size * dpr;
    canvas.height = size * dpr;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, size, size);

    const cx = size / 2;
    const cy = size / 2 + 6;
    const startDeg = 145;
    const sweepDeg = 250;
    const toRad = (deg) => (deg * Math.PI) / 180;

    // 25 subtle outer scale ticks
    const rOuter = 98;
    for (let i = 0; i <= 24; i++) {
      const a = toRad(startDeg + (sweepDeg * i) / 24);
      const isMajor = i % 6 === 0;
      const r1 = rOuter - (isMajor ? 6 : 3);
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(a) * r1, cy + Math.sin(a) * r1);
      ctx.lineTo(cx + Math.cos(a) * rOuter, cy + Math.sin(a) * rOuter);
      ctx.strokeStyle = isMajor ? 'rgba(107, 70, 54, 0.35)' : 'rgba(141, 122, 106, 0.22)';
      ctx.lineWidth = isMajor ? 1.6 : 1;
      ctx.stroke();
    }

    // Inner guide arc
    const rInner = 68;
    ctx.beginPath();
    ctx.arc(cx, cy, rInner, toRad(startDeg), toRad(startDeg + sweepDeg));
    ctx.strokeStyle = 'rgba(255, 229, 196, 0.55)';
    ctx.lineWidth = 1.2;
    ctx.stroke();

    // Main track arc
    const rMain = 84;
    ctx.beginPath();
    ctx.arc(cx, cy, rMain, toRad(startDeg), toRad(startDeg + sweepDeg));
    ctx.strokeStyle = 'rgba(180, 84, 51, 0.14)';
    ctx.lineWidth = 14;
    ctx.lineCap = 'round';
    ctx.stroke();

    const pct = Math.max(0, Math.min(1, Number(score || 0) / 100));
    if (pct > 0) {
      const endDeg = startDeg + sweepDeg * pct;
      const grad = ctx.createLinearGradient(cx - rMain, cy, cx + rMain, cy);
      grad.addColorStop(0, '#F6E3D7');
      grad.addColorStop(0.35, '#B45433');
      grad.addColorStop(0.7, '#8F3F24');
      grad.addColorStop(1, '#8D9A5B');

      // Soft glow
      ctx.beginPath();
      ctx.arc(cx, cy, rMain, toRad(startDeg), toRad(endDeg));
      ctx.strokeStyle = 'rgba(180, 84, 51, 0.22)';
      ctx.lineWidth = 20;
      ctx.lineCap = 'round';
      ctx.stroke();

      // Active arc
      ctx.beginPath();
      ctx.arc(cx, cy, rMain, toRad(startDeg), toRad(endDeg));
      ctx.strokeStyle = grad;
      ctx.lineWidth = 14;
      ctx.lineCap = 'round';
      ctx.stroke();

      // 3-layer tip orb
      const tipRad = toRad(endDeg);
      const tx = cx + Math.cos(tipRad) * rMain;
      const ty = cy + Math.sin(tipRad) * rMain;
      ctx.beginPath();
      ctx.arc(tx, ty, 11, 0, Math.PI * 2);
      ctx.fillStyle = 'rgba(180, 84, 51, 0.22)';
      ctx.fill();
      ctx.beginPath();
      ctx.arc(tx, ty, 7, 0, Math.PI * 2);
      ctx.fillStyle = '#B45433';
      ctx.fill();
      ctx.beginPath();
      ctx.arc(tx, ty, 3, 0, Math.PI * 2);
      ctx.fillStyle = '#FFFFFDF2';
      ctx.fill();
    }
  }

  /* =========================================================================
     PORTAL PROFILE SCREEN (MemberPortalScreen.kt + Cards)
     ========================================================================= */
  function renderProfileScreen(stageEl, state, handlers) {
    const bundle = state.portalBundle;

    if (state.portalError && !bundle) {
      stageEl.innerHTML = `
        <div class="sy-card" style="text-align:center;padding:32px 22px;" data-testid="portal_error_card">
          <div class="sy-kicker">STUDIO CONNECTION</div>
          <h2 class="sy-section-title" style="margin-top:6px;">Unable to Sync Profile</h2>
          <p class="sy-section-sub" style="margin:8px 0 18px;">${esc(state.portalError)}</p>
          <div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">
            <button type="button" class="sy-btn sy-btn-primary" id="portal-retry-btn">Retry Sync</button>
            <button type="button" class="sy-btn sy-btn-outline" id="portal-err-logout">Log Out</button>
          </div>
        </div>
      `;
      stageEl.querySelector('#portal-retry-btn')?.addEventListener('click', handlers.onManualSync);
      stageEl.querySelector('#portal-err-logout')?.addEventListener('click', handlers.onLogout);
      return;
    }

    if (!bundle || !bundle.member) {
      stageEl.innerHTML = `
        <div class="sy-card" style="display:flex;flex-direction:column;align-items:center;padding:42px 20px;gap:12px;">
          <div class="sy-spinner"></div>
          <strong style="font-size:16px;">Syncing your Samyuktha Yoga Profile…</strong>
          <span style="font-size:13px;color:var(--sy-ink-soft);">Fetching membership, calendar attendance &amp; assessments</span>
        </div>
      `;
      return;
    }

    const member = bundle.member;
    const pkg = bundle.packageSummary || {};
    const logs = bundle.attendanceLogs || [];
    const membershipInfo = M.computeMembershipStatus(member, pkg);

    // Date maps for Calendar & Trends
    const dateStatusMap = new Map();
    const dateLogsMap = new Map();
    const presentKeySet = new Set();
    const monthTotalsMap = new Map(); // yyyy-MM -> { present, postponed, cancelled }

    logs.forEach((log) => {
      const dt = M.parseFlexibleDate(log.date);
      if (!dt) return;
      const iso = M.toIsoKey(dt);
      const mk = `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}`;
      if (!dateLogsMap.has(iso)) dateLogsMap.set(iso, []);
      dateLogsMap.get(iso).push(log);

      const prev = dateStatusMap.get(iso);
      const st = log.status || 'PRESENT';
      if (st === 'PRESENT' || !prev) dateStatusMap.set(iso, st);
      if (st === 'PRESENT') presentKeySet.add(iso);

      const mStats = monthTotalsMap.get(mk) || { present: 0, postponed: 0, cancelled: 0 };
      if (st === 'PRESENT') mStats.present++;
      else if (st === 'POSTPONED') mStats.postponed++;
      else mStats.cancelled++;
      monthTotalsMap.set(mk, mStats);
    });

    const presentDatesAsc = Array.from(presentKeySet).sort().map((k) => M.parseFlexibleDate(k)).filter(Boolean);
    const streakStats = M.computeStreaks(presentDatesAsc);
    const { intensityMetrics, milestoneJourney } = M.evaluateMilestonesAndIntensity(presentDatesAsc, streakStats);

    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const todayIso = M.toIsoKey(today);
    const currentMonthKey = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}`;

    // Build month list: recent 6 months + any older logged months
    const monthKeysSet = new Set();
    for (let i = 0; i < 6; i++) {
      const md = new Date(today.getFullYear(), today.getMonth() - i, 1);
      monthKeysSet.add(`${md.getFullYear()}-${String(md.getMonth() + 1).padStart(2, '0')}`);
    }
    monthTotalsMap.forEach((_, mk) => monthKeysSet.add(mk));
    const availableMonths = Array.from(monthKeysSet).sort().reverse();
    const activeMonthKey = availableMonths.includes(state.activeCalendarMonthKey)
      ? state.activeCalendarMonthKey
      : currentMonthKey;
    const activeMonthIdx = availableMonths.indexOf(activeMonthKey);

    const [calYear, calMonth1] = activeMonthKey.split('-').map(Number);
    const calMonth0 = calMonth1 - 1;
    const monthDateObj = new Date(calYear, calMonth0, 1);
    const monthDisplayLabel = monthDateObj.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
    const firstWeekdayMon0 = (monthDateObj.getDay() + 6) % 7;
    const daysInCalMonth = new Date(calYear, calMonth0 + 1, 0).getDate();
    const monthStats = monthTotalsMap.get(activeMonthKey) || { present: 0, postponed: 0, cancelled: 0 };

    const selectedDayKey = state.selectedCalendarDayKey !== undefined
      ? state.selectedCalendarDayKey
      : (activeMonthKey === currentMonthKey ? todayIso : `${activeMonthKey}-01`);

    // Period Analytics
    const period = state.portalPeriod || 'WEEKLY';
    const offset = state.portalOffsets?.[period] || 0;
    const periodStats = M.buildPeriodAttendanceStats(presentDatesAsc, period, offset);
    const points = periodStats.points || [];
    const defaultSelPt = (() => {
      for (let i = points.length - 1; i >= 0; i--) {
        if ((points[i].value || 0) > 0) return i;
      }
      return Math.max(0, points.length - 1);
    })();
    const selectedPtIdx = (typeof state.portalChartSelectedIdx === 'number' && state.portalChartSelectedIdx < points.length)
      ? state.portalChartSelectedIdx
      : defaultSelPt;
    const activePt = points[selectedPtIdx] || points[0] || { label: '', value: 0 };
    const totalWindowSessions = points.reduce((s, p) => s + (p.value || 0), 0);
    const avgPerSlot = points.length ? totalWindowSessions / points.length : 0;
    const maxPtVal = Math.max(1, ...points.map((p) => p.value || 0));

    const notifications = buildMemberNotifications(bundle, membershipInfo, streakStats);
    const alertBadgeCount = notifications.filter((n) => n.kind !== 'INFO').length;

    const statusBadgeClass = membershipInfo.statusLabel === 'Active'
      ? 'sy-pill-active'
      : (membershipInfo.statusLabel === 'Expiring Soon' ? 'sy-pill-warning' : (membershipInfo.statusLabel === 'Expired' ? 'sy-pill-error' : 'sy-pill-clay'));

    let cycleText = 'Ongoing membership cycle';
    let cycleWarn = false;
    if (membershipInfo.daysUntilExpiry !== null) {
      if (membershipInfo.daysUntilExpiry < 0) {
        cycleText = `Membership expired ${Math.abs(membershipInfo.daysUntilExpiry)} day(s) ago`;
        cycleWarn = true;
      } else if (membershipInfo.daysUntilExpiry === 0) {
        cycleText = 'Membership renews today';
        cycleWarn = true;
      } else {
        cycleText = `${membershipInfo.daysUntilExpiry} days remaining in current cycle`;
        cycleWarn = membershipInfo.daysUntilExpiry <= 7;
      }
    }

    const currentMilestone = milestoneJourney.find((m) => m.status === 'CURRENT') || milestoneJourney[milestoneJourney.length - 1];
    const completedMilestoneCount = milestoneJourney.filter((m) => m.status === 'COMPLETED').length;

    const assessHistory = member.assessmentHistory || [];
    const shownHistory = state.showAllAssessmentHistory ? assessHistory : assessHistory.slice(0, 3);

    stageEl.innerHTML = `
      <div class="sy-portal-stack" data-testid="member_portal_screen">
        <!-- Top Header Row (MemberPortalScreen.kt) -->
        <div class="sy-portal-topbar">
          <div class="sy-portal-title-group">
            <div class="sy-kicker">SAMYUKTHA YOGA · MEMBER</div>
            <h1 style="font-size:30px;margin-top:2px;">Profile</h1>
          </div>
          <div class="sy-portal-actions-group">
            <button type="button" class="sy-icon-btn" id="portal-notif-btn" aria-label="Studio notifications" data-testid="portal_notifications_button">
              ${svgIcon('bell', 20)}
              ${alertBadgeCount > 0 ? `<span class="sy-bell-dot">${alertBadgeCount}</span>` : ''}
            </button>
            <button type="button" class="sy-sync-pill ${state.isOffline ? 'offline' : ''}" id="portal-live-sync-btn" data-testid="portal_sync_pill">
              <span class="sy-sync-dot"></span>
              <span>${state.isSyncing ? 'Syncing…' : (state.isOffline ? 'Offline' : (state.lastSyncedLabel ? `Live · ${esc(state.lastSyncedLabel)}` : 'Live Sync'))}</span>
            </button>
          </div>
        </div>

        ${member.customMessage ? `
          <div class="sy-announcement-card" data-testid="portal_announcement_card">
            <div class="sy-announcement-icon">${svgIcon('campaign', 20)}</div>
            <div style="flex:1;">
              <div style="font-size:11px;font-weight:700;letter-spacing:1px;text-transform:uppercase;color:var(--sy-gold-light);">Studio Announcement</div>
              <div style="font-size:14px;font-weight:500;margin-top:3px;line-height:1.45;">${esc(member.customMessage)}</div>
            </div>
          </div>
        ` : ''}

        <!-- PortalHeroProfileCard.kt -->
        <section class="sy-hero-profile-card" data-testid="portal_hero_profile_card">
          <div class="sy-hero-banner-bg">
            <img class="sy-hero-banner-img" src="./assets/sanctuary_banner.jpg" alt="" />
            <div class="sy-hero-banner-scrim"></div>
            <div class="sy-hero-banner-inner">
              <div class="sy-hero-top-row">
                <div class="sy-brand-badge-chip">
                  <img src="./assets/brand_logo.png" alt="Samyuktha Yoga" />
                  <span>SAMYUKTHA YOGA</span>
                </div>
                <button type="button" class="sy-logout-pill-btn" id="hero-logout-btn" data-testid="member_portal_logout_button">
                  ${svgIcon('logout', 16)}
                  <span>Log Out</span>
                </button>
              </div>

              <div class="sy-hero-wide-row">
                <div class="sy-avatar-frame">
                  ${member.photoUri
                    ? `<img src="${esc(member.photoUri)}" alt="${esc(member.name)}" onerror="this.remove()" />`
                    : ''}
                  <span>${esc(initials(member.name))}</span>
                </div>

                <div class="sy-identity-center">
                  <div style="font-size:12px;font-weight:600;color:var(--sy-clay-dark);">Namaste, welcome back</div>
                  <h2 class="sy-member-name" style="font-size:28px;">${esc(member.name || 'Samyuktha Member')}</h2>
                  <div class="sy-identity-badges">
                    <span class="sy-pill ${statusBadgeClass}">● ${esc(membershipInfo.statusLabel)}</span>
                    <span class="sy-pill sy-pill-clay">${esc(pkg.packageName || 'Studio Plan')}</span>
                    ${bundle.branchDisplay ? `<span class="sy-pill sy-pill-olive">${svgIcon('pin', 12)} ${esc(bundle.branchDisplay)}</span>` : ''}
                    ${member.preferredSlot ? `<span class="sy-pill sy-pill-gold">${svgIcon('clock', 12)} ${esc(member.preferredSlot)}</span>` : ''}
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div class="sy-membership-body">
            <div class="sy-meta-2x2">
              <div class="sy-meta-cell">
                <div class="sy-meta-label">Fees Paid</div>
                <div class="sy-meta-value">${esc(pkg.feesPaidDisplay || 'Pending sync')}</div>
              </div>
              <div class="sy-meta-cell">
                <div class="sy-meta-label">Payment Date</div>
                <div class="sy-meta-value">${esc(pkg.feesPaidDateDisplay || 'Not recorded')}</div>
              </div>
              <div class="sy-meta-cell">
                <div class="sy-meta-label">Starting Date</div>
                <div class="sy-meta-value">${esc(pkg.startDateDisplay || 'Not set')}</div>
              </div>
              <div class="sy-meta-cell">
                <div class="sy-meta-label">Ending Date</div>
                <div class="sy-meta-value">${esc(pkg.endDateDisplay || 'Ongoing')}</div>
              </div>
            </div>

            <div class="sy-billing-strip">
              <div style="flex:1;min-width:190px;">
                <div class="sy-billing-amount-row">
                  <span class="sy-pill ${pkg.dueAmount > 0 ? 'sy-pill-warning' : 'sy-pill-active'}">${esc(pkg.paymentStatusLabel || 'Synced')}</span>
                  ${pkg.isFromPackageRateFallback ? '<span class="sy-pill sy-pill-gold">Package Rate</span>' : ''}
                </div>
                <div class="sy-billing-sub">${esc(pkg.paymentDetailsDisplay)}</div>
              </div>
              <button type="button" class="sy-btn sy-btn-outline sy-btn-compact" id="portal-payment-history-btn" data-testid="portal_payment_history_button">
                ${svgIcon('receipt', 15)}
                <span>History${(pkg.recentPayments || []).length ? ` (${pkg.recentPayments.length})` : ''}</span>
              </button>
            </div>

            <div class="sy-cycle-box" style="${cycleWarn ? 'border-color:rgba(217,119,6,0.45);background:var(--sy-warning-bg);' : ''}">
              <div class="sy-cycle-head" style="${cycleWarn ? 'color:#92400E;' : ''}">
                <span>${esc(cycleText)}</span>
                <span>${membershipInfo.cyclePercent}%</span>
              </div>
              <div class="sy-progress-track">
                <div class="sy-progress-fill" style="width:${membershipInfo.cyclePercent}%;${cycleWarn ? 'background:linear-gradient(90deg,#D97706,#F59E0B);' : ''}"></div>
              </div>
            </div>
          </div>
        </section>

        <!-- PortalQuickSummaryStrip (3 Columns Always) -->
        <section class="sy-overview-grid" data-testid="portal_quick_summary">
          <div class="sy-stat-tile">
            <div class="sy-stat-tile-icon" style="background:var(--sy-active-bg);color:#065F46;">${svgIcon('check', 18)}</div>
            <div>
              <div class="sy-stat-tile-num">${presentDatesAsc.length}</div>
              <div class="sy-stat-tile-lbl">Total Sessions</div>
            </div>
          </div>
          <div class="sy-stat-tile">
            <div class="sy-stat-tile-icon" style="background:var(--sy-clay-soft);color:var(--sy-clay-dark);">${svgIcon('flame', 18)}</div>
            <div>
              <div class="sy-stat-tile-num">${streakStats.currentStreak} d</div>
              <div class="sy-stat-tile-lbl">Active Streak</div>
            </div>
          </div>
          <div class="sy-stat-tile">
            <div class="sy-stat-tile-icon" style="background:var(--sy-olive-soft);color:var(--sy-sage-deep);">${svgIcon('trophy', 18)}</div>
            <div>
              <div class="sy-stat-tile-num">${streakStats.longestStreak} d</div>
              <div class="sy-stat-tile-lbl">Best Streak</div>
            </div>
          </div>
        </section>

        <!-- PortalCalendarStreakCard.kt -->
        <section class="sy-card sy-calendar-card" data-testid="portal_calendar_card">
          <div class="sy-cal-header">
            <div>
              <h2 class="sy-section-title">Practice Calendar Streak</h2>
              <p class="sy-section-sub">Your daily attendance log synced directly from studio check-ins</p>
            </div>
            <span class="sy-pill sy-pill-clay">${svgIcon('flame', 13)} ${streakStats.currentStreak} Day Streak</span>
          </div>

          <!-- Month Strip Pills -->
          <div class="sy-month-strip">
            ${availableMonths.map((mk) => {
              const [y, m1] = mk.split('-').map(Number);
              const lbl = new Date(y, m1 - 1, 1).toLocaleDateString('en-US', { month: 'short', year: '2-digit' });
              const ms = monthTotalsMap.get(mk);
              const hasActivity = ms && (ms.present + ms.postponed + ms.cancelled) > 0;
              return `
                <button type="button" class="sy-month-chip ${mk === activeMonthKey ? 'active' : ''}" data-cal-month="${mk}">
                  <span>${esc(lbl)}</span>
                  ${hasActivity ? `<span class="sy-month-dot" style="background:${mk === activeMonthKey ? '#FFF7CD' : (ms.present > 0 ? 'var(--sy-active)' : 'var(--sy-warning)')};"></span>` : ''}
                </button>
              `;
            }).join('')}
          </div>

          <div class="sy-range-nav">
            <button type="button" class="sy-icon-btn" id="cal-prev-month" ${activeMonthIdx >= availableMonths.length - 1 ? 'disabled' : ''} aria-label="Older month">
              ${svgIcon('chevronL', 20)}
            </button>
            <div class="sy-range-nav-center">
              <div class="sy-range-nav-title">${esc(monthDisplayLabel)}</div>
              <div class="sy-range-nav-dates">
                ${monthStats.present} Present · ${monthStats.postponed} Postponed · ${monthStats.cancelled} Cancelled
                ${activeMonthKey === currentMonthKey ? ' · Today' : ''}
              </div>
            </div>
            <button type="button" class="sy-icon-btn" id="cal-next-month" ${activeMonthIdx <= 0 ? 'disabled' : ''} aria-label="Newer month">
              ${svgIcon('chevronR', 20)}
            </button>
          </div>

          <div class="sy-cal-weekdays">
            <span>Mon</span><span>Tue</span><span>Wed</span><span>Thu</span><span>Fri</span><span>Sat</span><span>Sun</span>
          </div>

          <div class="sy-cal-grid">
            ${Array.from({ length: firstWeekdayMon0 }).map(() => '<div class="sy-cal-cell empty" aria-hidden="true"></div>').join('')}
            ${Array.from({ length: daysInCalMonth }).map((_, idx) => {
              const dayNum = idx + 1;
              const iso = `${activeMonthKey}-${String(dayNum).padStart(2, '0')}`;
              const st = dateStatusMap.get(iso);
              const stCls = st === 'PRESENT' ? 'present' : (st === 'POSTPONED' ? 'postponed' : (st === 'CANCELLED' ? 'cancelled' : ''));
              const isToday = iso === todayIso;
              const isSel = iso === selectedDayKey;
              return `
                <button type="button" class="sy-cal-cell ${stCls} ${isToday ? 'today' : ''} ${isSel ? 'selected' : ''}" data-cal-day="${iso}">
                  <span>${dayNum}</span>
                  ${st ? '<span class="sy-cal-dot"></span>' : ''}
                </button>
              `;
            }).join('')}
          </div>

          <div class="sy-cal-legend">
            <span class="sy-cal-legend-item"><span class="sy-cal-swatch" style="background:var(--sy-active);"></span> Present</span>
            <span class="sy-cal-legend-item"><span class="sy-cal-swatch" style="background:var(--sy-warning);"></span> Postponed</span>
            <span class="sy-cal-legend-item"><span class="sy-cal-swatch" style="background:var(--sy-error);"></span> Cancelled</span>
            <span style="margin-left:auto;font-weight:700;">Best: ${streakStats.longestStreak} d</span>
          </div>

          <!-- SelectedDateStatusPanel -->
          <div class="sy-day-inspector" data-testid="calendar_day_inspector">
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
              <strong style="font-size:13px;color:var(--sy-ink);">${esc(M.formatDisplayDate(selectedDayKey) || selectedDayKey)}</strong>
              ${selectedDayKey === todayIso ? '<span class="sy-pill sy-pill-clay">Today</span>' : ''}
            </div>
            ${(() => {
              const dayLogs = dateLogsMap.get(selectedDayKey) || [];
              if (!dayLogs.length) {
                return '<div style="font-size:12.5px;color:var(--sy-ink-muted);">No studio session check-ins recorded on this date.</div>';
              }
              return dayLogs.map((l) => {
                const stPill = l.status === 'PRESENT' ? 'sy-pill-active' : (l.status === 'POSTPONED' ? 'sy-pill-warning' : 'sy-pill-error');
                return `
                  <div class="sy-day-log-row">
                    <div>
                      <div style="font-weight:700;color:var(--sy-ink);">${esc(l.classType || 'Yoga Session')}</div>
                      <div style="font-size:11.5px;color:var(--sy-ink-soft);">${esc([l.time, l.method].filter(Boolean).join(' · ') || 'Studio Check-in')}</div>
                    </div>
                    <span class="sy-pill ${stPill}">${esc(l.status)}</span>
                  </div>
                `;
              }).join('');
            })()}
          </div>
        </section>

        <!-- 2-Column Analytics Grid on Tablet/Desktop -->
        <div class="sy-portal-analytics-grid">
          <!-- PortalAttendanceTrendsCard.kt -->
          <section class="sy-card" style="display:flex;flex-direction:column;gap:12px;" data-testid="portal_trends_card">
            <div>
              <h2 class="sy-section-title">Attendance Trends</h2>
              <p class="sy-section-sub">${esc(periodStats.periodSubtitle)}</p>
            </div>

            <div class="sy-segmented-row" role="tablist">
              ${['WEEKLY', 'MONTHLY', 'QUARTERLY'].map((p) => `
                <button type="button" role="tab" aria-selected="${period === p}" class="sy-seg-btn ${period === p ? 'active' : ''}" data-trend-period="${p}">
                  ${p === 'WEEKLY' ? 'Weekly' : (p === 'MONTHLY' ? 'Monthly' : 'Quarterly')}
                </button>
              `).join('')}
            </div>

            <div class="sy-range-nav">
              <button type="button" class="sy-icon-btn" id="trend-older-btn" ${periodStats.canSlideOlder ? '' : 'disabled'} aria-label="Older period">
                ${svgIcon('chevronL', 20)}
              </button>
              <div class="sy-range-nav-center">
                <div class="sy-range-nav-title">${esc(periodStats.windowRangeTitle)}</div>
                <div class="sy-range-nav-dates">${esc(periodStats.windowDateRange)}</div>
              </div>
              <button type="button" class="sy-icon-btn" id="trend-newer-btn" ${periodStats.canSlideNewer ? '' : 'disabled'} aria-label="Newer period">
                ${svgIcon('chevronR', 20)}
              </button>
            </div>

            <div class="sy-kpi-4grid">
              <div class="sy-kpi-mini">
                <div class="sy-kpi-mini-val">${periodStats.attendedSessions}</div>
                <div class="sy-kpi-mini-lbl">Attended</div>
              </div>
              <div class="sy-kpi-mini">
                <div class="sy-kpi-mini-val">${periodStats.targetSessions}</div>
                <div class="sy-kpi-mini-lbl">Target</div>
              </div>
              <div class="sy-kpi-mini">
                <div class="sy-kpi-mini-val">${periodStats.missedSessions}</div>
                <div class="sy-kpi-mini-lbl">Remaining</div>
              </div>
              <div class="sy-kpi-mini">
                <div class="sy-kpi-mini-val">${periodStats.attendancePercent}%</div>
                <div class="sy-kpi-mini-lbl">Consistency</div>
              </div>
            </div>

            <div class="sy-chart-box" id="sy-trend-chart-box">
              <div class="sy-chart-inspect-bar">
                <div>
                  <strong style="font-size:13px;color:var(--sy-ink);">${esc(activePt.label)} · ${activePt.value || 0} session${(activePt.value || 0) === 1 ? '' : 's'}</strong>
                  <div style="font-size:11px;color:var(--sy-ink-muted);">
                    ${(() => {
                      const v = activePt.value || 0;
                      if (v === 0) return 'Rest / unlogged';
                      const share = totalWindowSessions > 0 ? Math.round((v / totalWindowSessions) * 100) : 0;
                      const tier = v === maxPtVal ? 'Peak' : (v >= avgPerSlot ? 'Above avg' : 'Active');
                      return `${tier} · ${share}% of window`;
                    })()}
                  </div>
                </div>
                <span class="sy-chart-avg-pill">Avg ${avgPerSlot.toFixed(1)}</span>
              </div>

              <div class="sy-chart-counts-row" style="grid-template-columns:repeat(${points.length}, minmax(0, 1fr));">
                ${points.map((pt) => {
                  const v = pt.value || 0;
                  const cls = v === 0 ? '' : (v === maxPtVal ? 'peak' : 'active');
                  return `<span class="sy-chart-count-val ${cls}">${v > 0 ? v : '—'}</span>`;
                }).join('')}
              </div>

              <canvas class="sy-chart-canvas" id="sy-practice-chart-canvas"></canvas>

              <div class="sy-chart-labels-row" style="grid-template-columns:repeat(${points.length}, minmax(0, 1fr));">
                ${points.map((pt, idx) => `
                  <button type="button" class="sy-chart-label-btn ${idx === selectedPtIdx ? 'selected' : ''}" data-chart-pt="${idx}">
                    ${esc(pt.label)}
                  </button>
                `).join('')}
              </div>

              <div class="sy-chart-footer">
                <div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap;">
                  <span class="sy-cal-legend-item"><span class="sy-cal-swatch" style="border-radius:50%;background:var(--sy-clay);"></span> Peak</span>
                  <span class="sy-cal-legend-item"><span class="sy-cal-swatch" style="border-radius:50%;background:var(--sy-sage-deep);"></span> Active</span>
                  <span class="sy-cal-legend-item"><span class="sy-cal-swatch" style="border-radius:50%;border:1.5px solid var(--sy-ink-muted);background:transparent;"></span> Rest</span>
                </div>
                <span>Tap point to inspect · Swipe range</span>
              </div>
            </div>
          </section>

          <!-- PortalIntensityArcCard.kt -->
          <section class="sy-card" style="display:flex;flex-direction:column;gap:14px;" data-testid="portal_intensity_card">
            <div>
              <h2 class="sy-section-title">Practice Intensity</h2>
              <p class="sy-section-sub">Rolling 30-day rhythm, frequency &amp; streak momentum</p>
            </div>

            <div class="sy-intensity-top">
              <div class="sy-intensity-arc-wrap">
                <canvas id="sy-intensity-arc-canvas" width="228" height="228"></canvas>
                <div class="sy-intensity-center">
                  <div class="sy-intensity-kicker">INTENSITY</div>
                  <div class="sy-intensity-score">${intensityMetrics.score}</div>
                  <span class="sy-pill sy-pill-clay" style="margin-top:4px;">${esc(intensityMetrics.zone.title)}</span>
                </div>
              </div>

              <div class="sy-arc-metrics-row">
                <div class="sy-arc-metric-pill">
                  <div class="sy-arc-metric-val">${intensityMetrics.consistencyPercent}%</div>
                  <div class="sy-arc-metric-lbl">Consistency</div>
                </div>
                <div class="sy-arc-metric-pill">
                  <div class="sy-arc-metric-val">${intensityMetrics.sessionsPerWeek.toFixed(1)}/wk</div>
                  <div class="sy-arc-metric-lbl">Frequency</div>
                </div>
                <div class="sy-arc-metric-pill">
                  <div class="sy-arc-metric-val">${intensityMetrics.activeStreakDays} d</div>
                  <div class="sy-arc-metric-lbl">Active Streak</div>
                </div>
              </div>
            </div>

            <div class="sy-zones-grid">
              ${(intensityMetrics.zones || []).map((z) => `
                <div class="sy-zone-pill ${z.key === intensityMetrics.zone.key ? 'active' : ''}">
                  <div style="font-weight:700;font-size:12px;color:var(--sy-ink);">${esc(z.shortLabel)}</div>
                  <div style="font-size:11px;color:var(--sy-ink-muted);margin-top:2px;">${esc(z.rangeLabel)}</div>
                </div>
              `).join('')}
            </div>

            <div class="sy-reflection-card">
              <div style="font-weight:700;font-size:13px;color:var(--sy-clay-dark);margin-bottom:3px;">${esc(intensityMetrics.zone.title)} Reflection</div>
              <div style="font-size:13px;color:var(--sy-ink-soft);line-height:1.45;">${esc(intensityMetrics.zone.interpretation)}</div>
            </div>
          </section>
        </div>

        <!-- MilestoneTrackerSection.kt -->
        <section class="sy-card" style="display:flex;flex-direction:column;gap:14px;" data-testid="portal_milestone_card">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
            <div>
              <h2 class="sy-section-title">Yoga Milestone Path</h2>
              <p class="sy-section-sub">7 progressive stages from First Breath to 200+ Guru Mandala</p>
            </div>
            <span class="sy-pill sy-pill-clay">${presentDatesAsc.length} Mats · ${completedMilestoneCount}/7 Stages</span>
          </div>

          ${currentMilestone ? `
            <div class="sy-milestone-banner">
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
                <strong style="font-size:14px;">Current Focus: ${esc(currentMilestone.title)}</strong>
                <span style="font-size:12px;font-weight:700;">${Math.round((currentMilestone.progressFraction || 0) * 100)}%</span>
              </div>
              <div class="sy-milestone-track-bar">
                <div class="sy-milestone-track-fill" style="width:${Math.round((currentMilestone.progressFraction || 0) * 100)}%;"></div>
              </div>
              <div style="font-size:12px;opacity:0.92;">
                ${currentMilestone.status === 'COMPLETED'
                  ? `Stage achieved on ${esc(currentMilestone.achievementDate || 'your mat journey')}`
                  : `${currentMilestone.classesRemaining} more session${currentMilestone.classesRemaining === 1 ? '' : 's'} to unlock "${esc(currentMilestone.badgeTitle)}"`}
              </div>
            </div>
          ` : ''}

          <div>
            ${milestoneJourney.map((stage, idx) => {
              const isCompleted = stage.status === 'COMPLETED';
              const isCurrent = stage.status === 'CURRENT';
              const iconKey = stage.id === 'beginner' || stage.id === 'dedicated' ? 'spa'
                : (stage.id === 'advanced' || stage.id === 'pro_advanced' ? 'trophy' : 'star');
              return `
                <div class="sy-milestone-row">
                  <div class="sy-milestone-rail">
                    <div class="sy-milestone-line ${idx === 0 ? 'hidden' : (isCompleted || isCurrent ? 'completed' : '')}"></div>
                    <div class="sy-milestone-node ${isCompleted ? 'completed' : (isCurrent ? 'current' : '')}">
                      ${isCompleted ? '✓' : stage.stageNumber}
                    </div>
                    <div class="sy-milestone-line ${idx === milestoneJourney.length - 1 ? 'hidden' : (isCompleted ? 'completed' : '')}"></div>
                  </div>
                  <div class="sy-milestone-content ${isCompleted ? 'completed' : (isCurrent ? 'current' : '')}">
                    <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
                      <strong style="font-size:14px;color:var(--sy-ink);display:inline-flex;align-items:center;gap:6px;">
                        ${svgIcon(iconKey, 15)} ${esc(stage.title)}
                      </strong>
                      <span class="sy-pill ${isCompleted ? 'sy-pill-active' : (isCurrent ? 'sy-pill-clay' : 'sy-pill-gold')}">
                        ${esc(stage.badgeTitle)}
                      </span>
                    </div>
                    <div style="font-size:12px;font-weight:600;color:var(--sy-clay-dark);margin-top:2px;">${esc(stage.subtitle)}</div>
                    <div style="font-size:12.5px;color:var(--sy-ink-soft);margin-top:4px;line-height:1.4;">${esc(stage.description)}</div>
                    <div style="font-size:11.5px;font-weight:600;margin-top:6px;color:${isCompleted ? '#065F46' : 'var(--sy-ink-muted)'};">
                      ${isCompleted
                        ? `Achieved on ${esc(stage.achievementDate || 'studio log')}`
                        : (isCurrent
                          ? `${Math.round(stage.progressFraction * 100)}% toward stage · ${stage.classesRemaining} class${stage.classesRemaining === 1 ? '' : 'es'} remaining`
                          : `${stage.classesRemaining} classes away`)}
                    </div>
                  </div>
                </div>
              `;
            }).join('')}
          </div>

          <button type="button" class="sy-btn sy-btn-outline sy-btn-block" id="portal-view-rewards-btn" data-testid="portal_view_rewards_button">
            <span>View Achievement Rewards</span>
            ${svgIcon('arrowR', 18)}
          </button>
        </section>

        <!-- PortalTrainerAssessmentCard.kt -->
        <section class="sy-card" style="display:flex;flex-direction:column;gap:12px;" data-testid="portal_assessment_card">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
            <div>
              <div class="sy-kicker">COACH FEEDBACK · HEALTH RECORD</div>
              <h2 class="sy-section-title" style="margin-top:2px;">Trainer Assessment</h2>
            </div>
            <span class="sy-pill ${assessHistory.length || member.trainerAssessment ? 'sy-pill-olive' : 'sy-pill-gold'}">
              ${assessHistory.length ? `${assessHistory.length} logged` : (member.trainerAssessment ? 'Synced' : 'Awaiting update')}
            </span>
          </div>

          <div class="sy-meta-2x2" style="grid-template-columns:repeat(2, minmax(0, 1fr));">
            <div class="sy-meta-cell">
              <div class="sy-meta-label">Trainer</div>
              <div class="sy-meta-value">${esc(member.trainerName || 'Assigned by studio')}</div>
            </div>
            <div class="sy-meta-cell">
              <div class="sy-meta-label">Assessment Date</div>
              <div class="sy-meta-value">${esc(M.formatDisplayDate(member.assessmentDate) || member.assessmentDate || 'Not recorded yet')}</div>
            </div>
          </div>

          <div class="sy-meta-cell">
            <div class="sy-meta-label">Fitness Goals</div>
            <div style="font-size:13.5px;color:var(--sy-ink);margin-top:4px;white-space:pre-line;line-height:1.45;">
              ${esc(member.fitnessGoals || 'No fitness goals synced from studio yet.')}
            </div>
          </div>

          <div class="sy-meta-cell">
            <div class="sy-meta-label">Trainer Assessment</div>
            <div style="font-size:13.5px;color:var(--sy-ink);margin-top:4px;white-space:pre-line;line-height:1.45;">
              ${esc(member.trainerAssessment || 'Trainer assessment notes will appear here once updated by your studio.')}
            </div>
          </div>

          <div class="sy-meta-cell">
            <div class="sy-meta-label">Fitness Action Plan</div>
            <div style="font-size:13.5px;color:var(--sy-ink);margin-top:4px;white-space:pre-line;line-height:1.45;">
              ${esc(member.fitnessActionPlan || 'Your personalized fitness action plan will appear here once synced.')}
            </div>
          </div>

          ${assessHistory.length ? `
            <div style="display:flex;flex-direction:column;gap:8px;margin-top:4px;">
              <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
                <span class="sy-meta-label">Assessment History (${assessHistory.length})</span>
                ${assessHistory.length > 3 ? `
                  <button type="button" class="sy-btn sy-btn-outline sy-btn-compact" id="toggle-assess-history-btn">
                    ${state.showAllAssessmentHistory ? 'Show fewer' : `Show all (${assessHistory.length})`}
                  </button>
                ` : ''}
              </div>
              ${shownHistory.map((h) => `
                <div class="sy-day-inspector" style="padding:10px 12px;">
                  <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
                    <strong style="font-size:13px;color:var(--sy-ink);">${esc(h.date || 'Studio Evaluation')}</strong>
                    ${h.trainerName ? `<span class="sy-pill sy-pill-clay">${esc(h.trainerName)}</span>` : ''}
                  </div>
                  ${h.fitnessGoals ? `<div style="font-size:12.5px;color:var(--sy-ink-soft);"><strong>Goals:</strong> ${esc(h.fitnessGoals)}</div>` : ''}
                  ${h.trainerAssessment ? `<div style="font-size:12.5px;color:var(--sy-ink);">${esc(h.trainerAssessment)}</div>` : ''}
                  ${h.fitnessActionPlan ? `<div style="font-size:12.5px;color:var(--sy-sage-deep);"><strong>Plan:</strong> ${esc(h.fitnessActionPlan)}</div>` : ''}
                </div>
              `).join('')}
            </div>
          ` : ''}
        </section>
      </div>
    `;

    // Render Canvas gauges immediately
    drawPracticeChartCanvas(document.getElementById('sy-practice-chart-canvas'), points, selectedPtIdx, avgPerSlot);
    drawIntensityArcCanvas(document.getElementById('sy-intensity-arc-canvas'), intensityMetrics.score);

    // Event bindings
    stageEl.querySelector('#hero-logout-btn')?.addEventListener('click', handlers.onLogout);
    stageEl.querySelector('#portal-live-sync-btn')?.addEventListener('click', handlers.onManualSync);
    stageEl.querySelector('#portal-notif-btn')?.addEventListener('click', () => openNotificationsModal(notifications));
    stageEl.querySelector('#portal-payment-history-btn')?.addEventListener('click', () => openPaymentsModal(pkg, bundle.studioSettings?.currency || 'INR'));
    stageEl.querySelector('#portal-view-rewards-btn')?.addEventListener('click', () => handlers.onNavigateTab('progress'));

    stageEl.querySelector('#toggle-assess-history-btn')?.addEventListener('click', () => {
      handlers.onUpdatePortalUi({ showAllAssessmentHistory: !state.showAllAssessmentHistory });
    });

    // Calendar month & day navigation
    stageEl.querySelectorAll('[data-cal-month]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const mk = btn.dataset.calMonth;
        handlers.onUpdatePortalUi({
          activeCalendarMonthKey: mk,
          selectedCalendarDayKey: mk === currentMonthKey ? todayIso : `${mk}-01`
        });
      });
    });

    stageEl.querySelector('#cal-prev-month')?.addEventListener('click', () => {
      if (activeMonthIdx < availableMonths.length - 1) {
        const mk = availableMonths[activeMonthIdx + 1];
        handlers.onUpdatePortalUi({
          activeCalendarMonthKey: mk,
          selectedCalendarDayKey: mk === currentMonthKey ? todayIso : `${mk}-01`
        });
      }
    });

    stageEl.querySelector('#cal-next-month')?.addEventListener('click', () => {
      if (activeMonthIdx > 0) {
        const mk = availableMonths[activeMonthIdx - 1];
        handlers.onUpdatePortalUi({
          activeCalendarMonthKey: mk,
          selectedCalendarDayKey: mk === currentMonthKey ? todayIso : `${mk}-01`
        });
      }
    });

    stageEl.querySelectorAll('[data-cal-day]').forEach((btn) => {
      btn.addEventListener('click', () => {
        handlers.onUpdatePortalUi({ selectedCalendarDayKey: btn.dataset.calDay });
      });
    });

    // Period & Chart interactions
    stageEl.querySelectorAll('[data-trend-period]').forEach((btn) => {
      btn.addEventListener('click', () => {
        handlers.onUpdatePortalUi({
          portalPeriod: btn.dataset.trendPeriod,
          portalChartSelectedIdx: undefined
        });
      });
    });

    const shiftOffset = (delta) => {
      const next = Math.max(0, Math.min(periodStats.maxWindowOffset, offset + delta));
      const offsets = { ...(state.portalOffsets || { WEEKLY: 0, MONTHLY: 0, QUARTERLY: 0 }), [period]: next };
      handlers.onUpdatePortalUi({ portalOffsets: offsets, portalChartSelectedIdx: undefined });
    };

    stageEl.querySelector('#trend-older-btn')?.addEventListener('click', () => {
      if (periodStats.canSlideOlder) shiftOffset(1);
    });
    stageEl.querySelector('#trend-newer-btn')?.addEventListener('click', () => {
      if (periodStats.canSlideNewer) shiftOffset(-1);
    });

    stageEl.querySelectorAll('[data-chart-pt]').forEach((btn) => {
      btn.addEventListener('click', () => {
        handlers.onUpdatePortalUi({ portalChartSelectedIdx: Number(btn.dataset.chartPt) });
      });
    });

    // Canvas pointer tap + swipe
    const chartCanvas = stageEl.querySelector('#sy-practice-chart-canvas');
    const chartBox = stageEl.querySelector('#sy-trend-chart-box');
    let touchStartX = null;
    chartBox?.addEventListener('pointerdown', (e) => { touchStartX = e.clientX; });
    chartBox?.addEventListener('pointerup', (e) => {
      if (touchStartX === null) return;
      const dx = e.clientX - touchStartX;
      touchStartX = null;
      if (dx > 44 && periodStats.canSlideOlder) {
        shiftOffset(1);
        return;
      }
      if (dx < -44 && periodStats.canSlideNewer) {
        shiftOffset(-1);
        return;
      }
      if (Math.abs(dx) < 12 && e.target === chartCanvas && points.length) {
        const rect = chartCanvas.getBoundingClientRect();
        const relX = e.clientX - rect.left;
        const idx = Math.max(0, Math.min(points.length - 1, Math.floor((relX / rect.width) * points.length)));
        handlers.onUpdatePortalUi({ portalChartSelectedIdx: idx });
      }
    });
  }

  root.SamyukthaPortalUI = {
    renderLoginScreen,
    renderProfileScreen
  };
})(typeof window !== 'undefined' ? window : globalThis);
