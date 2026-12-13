/* Samyuktha Yoga Members PWA — Core Domain Models & Exact Android Parity Math */
(function (root) {
  'use strict';

  const STUDIO_DEFAULT_ID = 'samyuktha_studio_default';
  const STORAGE_KEYS = {
    MEMBER_SESSION: 'sy_member_session_v1',
    MEMBER_SNAPSHOT: 'sy_member_portal_snapshot_v1',
    MINDFULNESS_SNAPSHOT: 'sy_mindfulness_snapshot_v1',
    STUDY_SNAPSHOT: 'sy_study_snapshot_v1',
    BREATHING_HISTORY: 'samyuktha_breathing_history_real_v1',
    BREATHING_SETTINGS: 'samyuktha_breathing_settings_v1',
    MINDFULNESS_HISTORY: 'samyuktha_mindfulness_history_v1',
    PROGRESS_CLAIMS: 'samyuktha_progress_claims_v2'
  };

  function normalizeMemberName(name) {
    return String(name || '').trim().replace(/\s+/g, ' ').toLowerCase();
  }

  function normalizeDigits(phone) {
    return String(phone || '').replace(/\D+/g, '');
  }

  function mobilesMatch(enteredRaw, storedRaw) {
    const a = normalizeDigits(enteredRaw);
    const b = normalizeDigits(storedRaw);
    if (!a || !b) return false;
    if (a === b) return true;
    if (a.length >= 10 && b.length >= 10 && a.slice(-10) === b.slice(-10)) return true;
    if (a.length >= 8 && b.length >= 8 && a.slice(-8) === b.slice(-8)) return true;
    return false;
  }

  function computeCredentialVerifier(name, mobile) {
    const cleanName = normalizeMemberName(name);
    const cleanMob = normalizeDigits(mobile).slice(-8);
    const payload = `${cleanName}|${cleanMob}|samyuktha_v1`;
    let h1 = 0x811c9dc5;
    let h2 = 0x9e3779b9;
    for (let i = 0; i < payload.length; i++) {
      const c = payload.charCodeAt(i);
      h1 ^= c;
      h1 = Math.imul(h1, 0x01000193) >>> 0;
      h2 = Math.imul(h2 ^ (c + i), 0x85ebca6b) >>> 0;
    }
    return `${h1.toString(16)}_${h2.toString(16)}`;
  }

  function parseIsoDateLocal(iso) {
    if (!iso || typeof iso !== 'string') return null;
    const m = iso.trim().match(/^(\d{4})-(\d{1,2})-(\d{1,2})/);
    if (!m) return null;
    const y = Number(m[1]);
    const mo = Number(m[2]) - 1;
    const d = Number(m[3]);
    const dt = new Date(y, mo, d);
    if (dt.getFullYear() !== y || dt.getMonth() !== mo || dt.getDate() !== d) return null;
    dt.setHours(0, 0, 0, 0);
    return dt;
  }

  const MONTH_NAMES = {
    jan: 0, january: 0, feb: 1, february: 1, mar: 2, march: 2, apr: 3, april: 3,
    may: 4, jun: 5, june: 5, jul: 6, july: 6, aug: 7, august: 7,
    sep: 8, sept: 8, september: 8, oct: 9, october: 9, nov: 10, november: 10, dec: 11, december: 11
  };

  function parseFlexibleDate(raw) {
    if (!raw) return null;
    if (raw instanceof Date) {
      const dt = new Date(raw.getFullYear(), raw.getMonth(), raw.getDate());
      return isNaN(dt.getTime()) ? null : dt;
    }
    if (typeof raw === 'number' && isFinite(raw) && raw > 0) {
      const ms = raw > 1e12 ? raw : raw * 1000;
      const dt = new Date(ms);
      if (isNaN(dt.getTime())) return null;
      return new Date(dt.getFullYear(), dt.getMonth(), dt.getDate());
    }
    const clean = String(raw).trim();
    if (!clean) return null;

    let m = clean.match(/^(\d{4})-(\d{1,2})-(\d{1,2})(?:[T\s].*)?$/);
    if (m) return parseIsoDateLocal(`${m[1]}-${m[2]}-${m[3]}`);

    m = clean.match(/^(\d{1,2})[/-](\d{1,2})[/-](\d{4})$/);
    if (m) {
      const d = Number(m[1]);
      const mo = Number(m[2]) - 1;
      const y = Number(m[3]);
      const dt = new Date(y, mo, d);
      if (dt.getFullYear() === y && dt.getMonth() === mo && dt.getDate() === d) return dt;
    }

    m = clean.match(/^(\d{1,2})\s+([A-Za-z]+),?\s+(\d{4})$/);
    if (m) {
      const mo = MONTH_NAMES[m[2].toLowerCase()];
      if (mo !== undefined) {
        const dt = new Date(Number(m[3]), mo, Number(m[1]));
        if (!isNaN(dt.getTime())) return dt;
      }
    }

    m = clean.match(/^([A-Za-z]+)\s+(\d{1,2}),?\s+(\d{4})$/);
    if (m) {
      const mo = MONTH_NAMES[m[1].toLowerCase()];
      if (mo !== undefined) {
        const dt = new Date(Number(m[3]), mo, Number(m[2]));
        if (!isNaN(dt.getTime())) return dt;
      }
    }

    const fallback = new Date(clean);
    if (!isNaN(fallback.getTime())) {
      return new Date(fallback.getFullYear(), fallback.getMonth(), fallback.getDate());
    }
    return null;
  }

  function toIsoKey(date) {
    if (!date) return '';
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  function formatDisplayDate(input) {
    const dt = input instanceof Date ? input : parseFlexibleDate(input);
    if (!dt) return '';
    return dt.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  function formatShortDate(input) {
    const dt = input instanceof Date ? input : parseFlexibleDate(input);
    if (!dt) return '';
    return dt.toLocaleDateString('en-US', { day: 'numeric', month: 'short' });
  }

  function daysBetween(startDate, endDate) {
    if (!startDate || !endDate) return 0;
    const utc1 = Date.UTC(startDate.getFullYear(), startDate.getMonth(), startDate.getDate());
    const utc2 = Date.UTC(endDate.getFullYear(), endDate.getMonth(), endDate.getDate());
    return Math.round((utc2 - utc1) / 86400000);
  }

  function addDays(date, days) {
    const d = new Date(date.getFullYear(), date.getMonth(), date.getDate());
    d.setDate(d.getDate() + days);
    return d;
  }

  function currencySymbol(code) {
    switch (String(code || 'INR').trim().toUpperCase()) {
      case 'USD': return '$';
      case 'EUR': return '€';
      case 'GBP': return '£';
      case 'INR':
      default:
        return '₹';
    }
  }

  function extractNumericAmount(raw) {
    if (raw === null || raw === undefined) return null;
    if (typeof raw === 'number') return isFinite(raw) ? raw : null;
    const clean = String(raw).replace(/[^0-9.-]+/g, '');
    if (!clean) return null;
    const val = Number(clean);
    return isFinite(val) ? val : null;
  }

  function formatCurrencyAmount(raw, currencyCode) {
    const num = extractNumericAmount(raw);
    if (num === null) return '';
    const sym = currencySymbol(currencyCode);
    const absNum = Math.abs(num);
    const hasFraction = Math.abs(absNum - Math.round(absNum)) > 0.005;
    const locale = String(currencyCode || 'INR').toUpperCase() === 'INR' ? 'en-IN' : 'en-US';
    const formatted = absNum.toLocaleString(locale, {
      minimumFractionDigits: hasFraction ? 2 : 0,
      maximumFractionDigits: hasFraction ? 2 : 0
    });
    return num < 0 ? `-${sym}${formatted}` : `${sym}${formatted}`;
  }

  function resolveBranchDisplayName(member, branches) {
    const rawBranchId = String(member?.branchId || '').trim();
    const explicitBranchName = String(member?.branchName || '').trim();
    const list = Array.isArray(branches) ? branches : [];

    const matched = list.find((b) => {
      const bId = String(b.branchId || b.id || '').trim().toLowerCase();
      const target = rawBranchId.toLowerCase();
      return (target && bId === target) ||
        (explicitBranchName && String(b.name || '').trim().toLowerCase() === explicitBranchName.toLowerCase());
    });

    if (matched) {
      const name = String(matched.name || '').trim();
      const city = String(matched.city || '').trim();
      if (name && city && !name.toLowerCase().includes(city.toLowerCase())) {
        return `${name}, ${city}`;
      }
      if (name) return name;
    }
    if (explicitBranchName) return explicitBranchName;
    if (rawBranchId) {
      return rawBranchId.replace(/[_-]+/g, ' ').replace(/\b\w/g, (c) => c.toUpperCase());
    }
    return '';
  }

  function findMatchedPackage(member, packages, preferredName) {
    const list = Array.isArray(packages) ? packages : [];
    if (!list.length) return null;
    const memberBranch = String(member?.branchId || '').trim().toLowerCase();
    const scoped = memberBranch
      ? list.filter((p) => {
          const pb = String(p.branchId || '').trim().toLowerCase();
          return !pb || pb === 'all' || pb === 'all_branches' || pb === 'global' || pb === 'any' || pb === memberBranch;
        })
      : list;
    const pool = scoped.length ? scoped : list;

    const cleanPkgId = String(member?.packageId || '').trim().toLowerCase();
    if (cleanPkgId) {
      const byId = pool.find((p) => String(p.id || '').trim().toLowerCase() === cleanPkgId);
      if (byId) return byId;
    }

    const names = [preferredName, member?.plan]
      .map((s) => String(s || '').trim().toLowerCase())
      .filter(Boolean);

    for (const target of names) {
      const exact = pool.find((p) => String(p.name || '').trim().toLowerCase() === target);
      if (exact) return exact;
      const partial = pool.find((p) => {
        const pn = String(p.name || '').trim().toLowerCase();
        return pn && (pn.includes(target) || target.includes(pn));
      });
      if (partial) return partial;
    }
    return null;
  }

  function resolveMembershipPackageSummary(member, memberPayments, packages, settings) {
    const currencyCode = String(settings?.currency || 'INR').trim().toUpperCase();
    const payments = Array.isArray(memberPayments) ? memberPayments.slice() : [];

    payments.sort((a, b) => {
      const dA = parseFlexibleDate(a.paidDate || a.createdAtDate) || new Date(0);
      const dB = parseFlexibleDate(b.paidDate || b.createdAtDate) || new Date(0);
      if (dB.getTime() !== dA.getTime()) return dB.getTime() - dA.getTime();
      return (b.sortEpochMs || 0) - (a.sortEpochMs || 0);
    });

    const latestPayment = payments[0] || null;
    const pkgNameCandidate = (latestPayment?.packageName || member?.plan || '').trim();
    const matchedPkg = findMatchedPackage(member, packages, pkgNameCandidate);
    const packageName = pkgNameCandidate || matchedPkg?.name || 'Studio Membership';

    let rawFeesPaid = '';
    let isFromPackageRateFallback = false;

    const paymentAmt = extractNumericAmount(latestPayment?.amount);
    const memberPaidAmt = extractNumericAmount(member?.feesPaid);
    const memberOfferAmt = extractNumericAmount(member?.offerPrice);

    if (paymentAmt !== null && paymentAmt > 0) {
      rawFeesPaid = formatCurrencyAmount(paymentAmt, latestPayment?.currency || currencyCode);
    } else if (payments.length && latestPayment?.amount) {
      rawFeesPaid = formatCurrencyAmount(latestPayment.amount, currencyCode) || String(latestPayment.amount);
    } else if (memberPaidAmt !== null && memberPaidAmt > 0) {
      rawFeesPaid = formatCurrencyAmount(memberPaidAmt, currencyCode);
    } else if (memberOfferAmt !== null && memberOfferAmt > 0) {
      rawFeesPaid = formatCurrencyAmount(memberOfferAmt, currencyCode);
      isFromPackageRateFallback = true;
    } else if (matchedPkg) {
      const disc = extractNumericAmount(matchedPkg.discountedPrice);
      const baseP = extractNumericAmount(matchedPkg.price);
      const chosen = disc !== null && disc > 0 ? disc : baseP;
      if (chosen !== null && chosen > 0) {
        rawFeesPaid = formatCurrencyAmount(chosen, currencyCode);
        isFromPackageRateFallback = true;
      }
    }

    const feesPaidDisplay = rawFeesPaid || 'Pending sync';
    const rawPaidDate = latestPayment?.paidDate || member?.feesPaidDate || '';
    const parsedPaidDate = parseFlexibleDate(rawPaidDate);
    const feesPaidDateDisplay = parsedPaidDate ? formatDisplayDate(parsedPaidDate) : (rawPaidDate || 'Not recorded');

    const rawStart = latestPayment?.startDate || member?.startDate || '';
    const parsedStart = parseFlexibleDate(rawStart);
    const startDateDisplay = parsedStart ? formatDisplayDate(parsedStart) : (rawStart || 'Not set');

    let rawEnd = latestPayment?.endDate || member?.expires || '';
    let parsedEnd = parseFlexibleDate(rawEnd);
    if (!parsedEnd && parsedStart && matchedPkg?.durationDays > 0) {
      parsedEnd = addDays(parsedStart, matchedPkg.durationDays);
    }
    const endDateDisplay = parsedEnd ? formatDisplayDate(parsedEnd) : (rawEnd || 'Ongoing');

    const dueNum = extractNumericAmount(member?.dueAmount);
    let paymentStatusLabel = String(latestPayment?.status || member?.paymentStatus || '').trim();
    if (!paymentStatusLabel) {
      if (dueNum !== null && dueNum > 0) {
        paymentStatusLabel = `Due ${formatCurrencyAmount(dueNum, currencyCode)}`;
      } else if (paymentAmt > 0 || memberPaidAmt > 0) {
        paymentStatusLabel = 'Paid';
      } else if (isFromPackageRateFallback) {
        paymentStatusLabel = 'Package Rate';
      } else {
        paymentStatusLabel = 'Awaiting sync';
      }
    }

    const method = String(latestPayment?.method || member?.paymentMethod || '').trim();
    const notes = String(latestPayment?.notes || member?.paymentNotes || '').trim();
    const receipt = String(latestPayment?.receiptNumber || '').trim();
    const detailParts = [
      method,
      receipt ? `Ref: ${receipt}` : '',
      dueNum !== null && dueNum > 0 ? `Balance Due: ${formatCurrencyAmount(dueNum, currencyCode)}` : '',
      member?.dueDate ? `Due by ${formatDisplayDate(member.dueDate) || member.dueDate}` : '',
      notes
    ].filter(Boolean);

    const paymentDetailsDisplay = detailParts.join(' • ') ||
      (isFromPackageRateFallback
        ? 'Showing package rate until studio records a fee payment entry'
        : 'Synced with Studio Billing & Front Desk');

    return {
      packageName,
      feesPaidDisplay,
      feesPaidDateDisplay,
      startDateDisplay,
      endDateDisplay,
      parsedStartDate: parsedStart,
      parsedEndDate: parsedEnd,
      paymentStatusLabel,
      paymentDetailsDisplay,
      isFromPackageRateFallback,
      dueAmount: dueNum || 0,
      dueDate: member?.dueDate || '',
      recentPayments: payments.slice(0, 8)
    };
  }

  function computeMembershipStatus(member, packageSummary, todayDate) {
    const today = todayDate ? new Date(todayDate) : new Date();
    today.setHours(0, 0, 0, 0);
    const expiry = packageSummary?.parsedEndDate || parseFlexibleDate(member?.expires);
    const daysUntilExpiry = expiry ? daysBetween(today, expiry) : null;

    const rawStatus = String(member?.status || '').trim().toLowerCase();
    let statusLabel = 'Active';
    if (rawStatus === 'paused' || rawStatus === 'inactive' || rawStatus === 'hold') {
      statusLabel = 'Paused';
    } else if (daysUntilExpiry !== null && daysUntilExpiry < 0) {
      statusLabel = 'Expired';
    } else if (daysUntilExpiry !== null && daysUntilExpiry <= 7) {
      statusLabel = 'Expiring Soon';
    } else if (rawStatus) {
      statusLabel = member.status.trim().replace(/\b\w/g, (c) => c.toUpperCase());
    }

    const start = packageSummary?.parsedStartDate || parseFlexibleDate(member?.startDate);
    let cyclePercent = 0;
    if (start && expiry && expiry.getTime() > start.getTime()) {
      const totalDays = Math.max(1, daysBetween(start, expiry));
      const elapsedDays = Math.max(0, daysBetween(start, today));
      cyclePercent = Math.min(100, Math.max(0, Math.round((elapsedDays / totalDays) * 100)));
    }

    return { statusLabel, daysUntilExpiry, cyclePercent };
  }

  function normalizeAttendanceStatus(rawStatus) {
    const clean = String(rawStatus || '').trim().toLowerCase();
    if (clean === 'postponed' || clean === 'rescheduled') return 'POSTPONED';
    if (clean === 'cancelled' || clean === 'canceled' || clean === 'absent') return 'CANCELLED';
    return 'PRESENT';
  }

  function computeStreaks(presentDatesAsc, todayInput) {
    if (!presentDatesAsc.length) return { currentStreak: 0, longestStreak: 0 };
    const uniqueKeys = Array.from(new Set(presentDatesAsc.map((d) => toIsoKey(d)))).sort();
    const dates = uniqueKeys.map(parseIsoDateLocal).filter(Boolean);
    if (!dates.length) return { currentStreak: 0, longestStreak: 0 };

    let longest = 1;
    let run = 1;
    for (let i = 1; i < dates.length; i++) {
      const diff = daysBetween(dates[i - 1], dates[i]);
      if (diff === 1) {
        run++;
        if (run > longest) longest = run;
      } else if (diff > 1) {
        run = 1;
      }
    }

    const today = todayInput ? new Date(todayInput) : new Date();
    today.setHours(0, 0, 0, 0);
    const yesterday = addDays(today, -1);
    const keySet = new Set(uniqueKeys);

    let cursor = keySet.has(toIsoKey(today))
      ? today
      : (keySet.has(toIsoKey(yesterday)) ? yesterday : null);
    let currentStreak = 0;
    while (cursor && keySet.has(toIsoKey(cursor))) {
      currentStreak++;
      cursor = addDays(cursor, -1);
    }
    return { currentStreak, longestStreak: Math.max(longest, currentStreak) };
  }

  function longestStreakWithinRange(keySet, startDate, endDate) {
    let best = 0;
    let run = 0;
    const total = daysBetween(startDate, endDate);
    for (let i = 0; i <= total; i++) {
      const d = addDays(startDate, i);
      if (keySet.has(toIsoKey(d))) {
        run++;
        if (run > best) best = run;
      } else {
        run = 0;
      }
    }
    return best;
  }

  function buildPeriodAttendanceStats(presentDatesAsc, period, windowOffset, todayInput) {
    const today = todayInput ? new Date(todayInput) : new Date();
    today.setHours(0, 0, 0, 0);
    const keySet = new Set(presentDatesAsc.map((d) => toIsoKey(d)));
    const countMap = new Map();
    presentDatesAsc.forEach((d) => {
      const k = toIsoKey(d);
      countMap.set(k, (countMap.get(k) || 0) + 1);
    });

    const maxOffset = period === 'QUARTERLY' ? 7 : 11;
    const offset = Math.max(0, Math.min(maxOffset, Number(windowOffset) || 0));

    if (period === 'WEEKLY') {
      const dayOfWeekMon0 = (today.getDay() + 6) % 7;
      const currentWeekMonday = addDays(today, -dayOfWeekMon0);
      const start = addDays(currentWeekMonday, -offset * 7);
      const end = addDays(start, 6);
      const points = [];
      let attended = 0;
      const dayNames = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
      for (let i = 0; i < 7; i++) {
        const d = addDays(start, i);
        const k = toIsoKey(d);
        const c = countMap.get(k) || 0;
        attended += c > 0 ? 1 : 0;
        points.push({ label: dayNames[i], value: c > 0 ? c : 0, dateKey: k, isFuture: d > today });
      }
      const target = 5;
      const missed = Math.max(0, target - attended);
      const pct = Math.min(100, Math.round((attended / target) * 100));
      const longestInWindow = longestStreakWithinRange(keySet, start, end);
      return {
        period,
        windowOffset: offset,
        maxWindowOffset: maxOffset,
        windowRangeTitle: offset === 0 ? 'This Week' : `${offset} Week${offset === 1 ? '' : 's'} Ago`,
        windowDateRange: `${formatShortDate(start)} – ${formatShortDate(end)}`,
        periodSubtitle: offset === 0 ? 'Current week • Mon–Sun' : 'Past week • Daily rhythm',
        points,
        attendedSessions: attended,
        targetSessions: target,
        missedSessions: missed,
        attendancePercent: pct,
        longestStreakDays: longestInWindow,
        canSlideOlder: offset < maxOffset,
        canSlideNewer: offset > 0
      };
    }

    if (period === 'MONTHLY') {
      const targetDate = new Date(today.getFullYear(), today.getMonth() - offset, 1);
      const y = targetDate.getFullYear();
      const m = targetDate.getMonth();
      const daysInMonth = new Date(y, m + 1, 0).getDate();
      const buckets = [
        { label: 'W1', startDay: 1, endDay: 7 },
        { label: 'W2', startDay: 8, endDay: 14 },
        { label: 'W3', startDay: 15, endDay: 21 },
        { label: 'W4', startDay: 22, endDay: daysInMonth }
      ];
      let attended = 0;
      const points = buckets.map((b) => {
        let count = 0;
        for (let day = b.startDay; day <= b.endDay; day++) {
          const d = new Date(y, m, day);
          if (keySet.has(toIsoKey(d))) count++;
        }
        attended += count;
        return { label: b.label, value: count };
      });
      const target = 20;
      const monthName = targetDate.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
      const longestInWindow = longestStreakWithinRange(keySet, new Date(y, m, 1), new Date(y, m, daysInMonth));
      return {
        period,
        windowOffset: offset,
        maxWindowOffset: maxOffset,
        windowRangeTitle: offset === 0 ? 'This Month' : monthName,
        windowDateRange: monthName,
        periodSubtitle: 'Weekly breakdown across month',
        points,
        attendedSessions: attended,
        targetSessions: target,
        missedSessions: Math.max(0, target - attended),
        attendancePercent: Math.min(100, Math.round((attended / target) * 100)),
        longestStreakDays: longestInWindow,
        canSlideOlder: offset < maxOffset,
        canSlideNewer: offset > 0
      };
    }

    const anchorMonthIdx = today.getMonth() - offset * 3;
    const qStart = new Date(today.getFullYear(), anchorMonthIdx - 2, 1);
    const qEnd = new Date(today.getFullYear(), anchorMonthIdx + 1, 0);
    const points = [];
    let attended = 0;
    for (let i = 2; i >= 0; i--) {
      const mStart = new Date(today.getFullYear(), anchorMonthIdx - i, 1);
      const mEnd = new Date(today.getFullYear(), anchorMonthIdx - i + 1, 0);
      let count = 0;
      for (let day = 1; day <= mEnd.getDate(); day++) {
        const d = new Date(mStart.getFullYear(), mStart.getMonth(), day);
        if (keySet.has(toIsoKey(d))) count++;
      }
      attended += count;
      points.push({
        label: mStart.toLocaleDateString('en-US', { month: 'short' }),
        value: count
      });
    }
    const target = 60;
    const longestInWindow = longestStreakWithinRange(keySet, qStart, qEnd);
    return {
      period,
      windowOffset: offset,
      maxWindowOffset: maxOffset,
      windowRangeTitle: offset === 0 ? 'This Quarter' : `${offset} Quarter${offset === 1 ? '' : 's'} Ago`,
      windowDateRange: `${qStart.toLocaleDateString('en-US', { month: 'short', year: 'numeric' })} – ${qEnd.toLocaleDateString('en-US', { month: 'short', year: 'numeric' })}`,
      periodSubtitle: '3-month consistency trajectory',
      points,
      attendedSessions: attended,
      targetSessions: target,
      missedSessions: Math.max(0, target - attended),
      attendancePercent: Math.min(100, Math.round((attended / target) * 100)),
      longestStreakDays: longestInWindow,
      canSlideOlder: offset < maxOffset,
      canSlideNewer: offset > 0
    };
  }

  /* Milestone & Intensity Engine matching MilestoneSystem.kt */
  const MILESTONE_STAGES = [
    { id: 'beginner', title: 'Yoga Beginner', subtitle: '1 Session • Starting the Journey', targetCount: 1, badgeTitle: 'First Breath', description: 'Stepped onto the mat with openness, setting the foundation for mindful movement.' },
    { id: 'consistency', title: 'Consistency Builder', subtitle: '10 Sessions • Developing Routine', targetCount: 10, badgeTitle: 'Steady Rhythm', description: 'Cultivating a regular yoga cadence and anchoring daily breath awareness.' },
    { id: 'mindful', title: 'Mindful Practitioner', subtitle: '25 Sessions • Breath & Awareness', targetCount: 25, badgeTitle: 'Prana Flow', description: 'Deepening pranayama focus, transitions, and calm mental stillness.' },
    { id: 'balance', title: 'Balance & Flexibility', subtitle: '50 Sessions • Control & Poise', targetCount: 50, badgeTitle: 'Lotus Alignment', description: 'Building physical grace, core stability, and effortless range of motion.' },
    { id: 'dedicated', title: 'Dedicated Yogi', subtitle: '75 Sessions • Unwavering Discipline', targetCount: 75, badgeTitle: 'Sanctuary Pillar', description: 'Sustaining committed weekly discipline with resilience and serene focus.' },
    { id: 'advanced', title: 'Advanced Practitioner', subtitle: '100 Sessions • Deeper Mastery', targetCount: 100, badgeTitle: 'Century Sadhaka', description: 'Embodying deeper yogic discipline, meditative poise, and transformation.' },
    { id: 'pro_advanced', title: 'Pro Advanced Practitioner', subtitle: '200+ Sessions • Supreme Sadhana', targetCount: 200, badgeTitle: '200+ Guru Mandala', description: 'Sustaining 200+ dedicated sessions—radiating yogic mastery, breath stillness, and enduring transformation.' }
  ];

  const INTENSITY_ZONES = [
    { key: 'GENTLE', title: 'Gentle Practice', shortLabel: 'Gentle', rangeLabel: '0–24', color: '#8D9A5B', softBg: '#EEF2E2', interpretation: 'A calm, restorative pace focused on mindful breathwork, gentle joint opening, and easing back into rhythm.' },
    { key: 'BALANCED', title: 'Balanced Practice', shortLabel: 'Balanced', rangeLabel: '25–49', color: '#B45433', softBg: '#F6E3D7', interpretation: 'A harmonious weekly flow blending steady movement with recovery—building sustainable yogic habits.' },
    { key: 'ACTIVE', title: 'Active Practice', shortLabel: 'Active', rangeLabel: '50–74', color: '#8F3F24', softBg: '#F6E3D7', interpretation: 'Vibrant commitment on the mat—your regular cadence is cultivating noticeable strength, clarity, and poise.' },
    { key: 'DEEP', title: 'Deep Practice', shortLabel: 'Deep', rangeLabel: '75–100', color: '#2E381F', softBg: '#EEF2E2', interpretation: 'Devoted sadhana—exceptional consistency and disciplined practice reflecting true inner alignment.' }
  ];

  function evaluateMilestonesAndIntensity(presentDatesAsc, streakStats, todayInput) {
    const today = todayInput ? new Date(todayInput) : new Date();
    today.setHours(0, 0, 0, 0);
    const totalClasses = presentDatesAsc.length;

    const cutoff30 = addDays(today, -29);
    const cutoff28 = addDays(today, -27);
    const cutoff7 = addDays(today, -6);

    const last30 = presentDatesAsc.filter((d) => d >= cutoff30 && d <= today).length;
    const last28 = presentDatesAsc.filter((d) => d >= cutoff28 && d <= today).length;
    const last7 = presentDatesAsc.filter((d) => d >= cutoff7 && d <= today).length;

    const consistencyPercent = Math.min(100, Math.max(0, Math.round((last30 / 20) * 100)));
    const sessionsPerWeek = last28 / 4.0;
    let rawScore = 0;
    if (totalClasses > 0) {
      const cPart = consistencyPercent * 0.55;
      const sPart = ((Math.min(21, streakStats.currentStreak) / 21) * 100) * 0.25;
      const wPart = ((Math.min(6, last7) / 6) * 100) * 0.20;
      rawScore = Math.min(100, Math.max(5, Math.round(cPart + sPart + wPart)));
    }

    const zone = rawScore >= 75
      ? INTENSITY_ZONES[3]
      : (rawScore >= 50 ? INTENSITY_ZONES[2] : (rawScore >= 25 ? INTENSITY_ZONES[1] : INTENSITY_ZONES[0]));

    const firstUnreachedIdx = MILESTONE_STAGES.findIndex((s) => totalClasses < s.targetCount);
    const journey = MILESTONE_STAGES.map((stage, idx) => {
      const completed = totalClasses >= stage.targetCount;
      const isCurrent = firstUnreachedIdx === -1 ? idx === MILESTONE_STAGES.length - 1 : idx === firstUnreachedIdx;
      const status = completed ? 'COMPLETED' : (isCurrent ? 'CURRENT' : 'UPCOMING');
      const prevTarget = idx === 0 ? 0 : MILESTONE_STAGES[idx - 1].targetCount;
      const span = Math.max(1, stage.targetCount - prevTarget);
      const progressFraction = completed ? 1 : (totalClasses <= prevTarget ? 0 : Math.min(1, Math.max(0, (totalClasses - prevTarget) / span)));
      const achievementDate = completed && presentDatesAsc[stage.targetCount - 1]
        ? formatDisplayDate(presentDatesAsc[stage.targetCount - 1])
        : null;

      return {
        ...stage,
        stageNumber: idx + 1,
        status,
        achievementDate,
        progressFraction,
        classesRemaining: Math.max(0, stage.targetCount - totalClasses)
      };
    });

    return {
      intensityMetrics: {
        score: rawScore,
        zone,
        zones: INTENSITY_ZONES,
        consistencyPercent,
        sessionsPerWeek,
        activeStreakDays: streakStats.currentStreak,
        longestStreakDays: streakStats.longestStreak
      },
      milestoneJourney: journey
    };
  }

  /* Media URL Classification matching InAppMediaUrlUtils.kt */
  function extractYouTubeId(url) {
    try {
      const u = new URL(url.trim());
      const host = u.hostname.toLowerCase().replace(/^www\./, '');
      const segs = u.pathname.replace(/^\/+|\/+$/g, '').split('/').filter(Boolean);
      if (host === 'youtu.be' && segs[0]) return segs[0].replace(/[^A-Za-z0-9_-].*$/, '');
      const v = u.searchParams.get('v');
      if (v) return v.replace(/[^A-Za-z0-9_-].*$/, '');
      if (segs.length >= 2 && ['embed', 'shorts', 'live', 'v'].includes(segs[0].toLowerCase())) {
        return segs[1].replace(/[^A-Za-z0-9_-].*$/, '');
      }
    } catch (_) {}
    return null;
  }

  function extractGoogleDrivePreviewUrl(url) {
    try {
      const u = new URL(url.trim());
      const host = u.hostname.toLowerCase().replace(/^www\./, '');
      const segs = u.pathname.replace(/^\/+|\/+$/g, '').split('/').filter(Boolean);
      if (host === 'docs.google.com') {
        const dIdx = segs.indexOf('d');
        if (dIdx > 0 && dIdx + 1 < segs.length) {
          return `https://docs.google.com/${segs[dIdx - 1]}/d/${segs[dIdx + 1]}/preview`;
        }
      }
      if (host === 'drive.google.com' || host === 'drive.usercontent.google.com') {
        const fIdx = segs.indexOf('folders');
        if (fIdx >= 0 && fIdx + 1 < segs.length) {
          return `https://drive.google.com/embeddedfolderview?id=${segs[fIdx + 1]}#list`;
        }
        const dIdx = segs.indexOf('d');
        if (dIdx >= 0 && dIdx + 1 < segs.length) {
          return `https://drive.google.com/file/d/${segs[dIdx + 1]}/preview`;
        }
        const qId = u.searchParams.get('id');
        if (qId && qId.length >= 6) {
          return `https://drive.google.com/file/d/${qId}/preview`;
        }
      }
    } catch (_) {}
    return null;
  }

  function classifyMediaUrl(url, hintType) {
    const clean = String(url || '').trim();
    if (!clean) return 'EMPTY';
    const lower = clean.toLowerCase();
    const rawPath = lower.split('?')[0].split('#')[0];
    const hint = String(hintType || '').trim().toUpperCase();

    if (lower.startsWith('data:image/')) return 'IMAGE';
    if (lower.startsWith('data:application/pdf')) return 'PDF_DOCUMENT';
    if (lower.startsWith('data:audio/')) return 'DIRECT_AUDIO';
    if (lower.startsWith('data:video/')) return 'DIRECT_VIDEO';

    if (/\.(jpg|jpeg|png|webp|gif|bmp|heic|svg)$/.test(rawPath)) return 'IMAGE';
    if (/(^|\.)(youtu\.be|youtube\.com|youtube-nocookie\.com)$/.test((() => { try { return new URL(clean).hostname.toLowerCase().replace(/^www\./, ''); } catch (_) { return ''; } })())) return 'EMBED_YOUTUBE';
    if (/vimeo\.com/.test(lower)) return 'EMBED_VIMEO';
    if (/soundcloud\.com/.test(lower)) return 'EMBED_SOUNDCLOUD';
    if (/spotify\.com/.test(lower)) return 'EMBED_SPOTIFY';
    if (/drive\.google\.com|docs\.google\.com|drive\.usercontent\.google\.com/.test(lower)) return 'EMBED_GOOGLE_DRIVE';
    if (/\.pdf($|\?|#)/.test(lower)) return 'PDF_DOCUMENT';
    if (/\.(mp3|m4a|wav|ogg|aac|flac|opus|weba)$/.test(rawPath)) return 'DIRECT_AUDIO';
    if (/\.(mp4|webm|mkv|mov|m4v|3gp|m3u8)$/.test(rawPath)) return 'DIRECT_VIDEO';

    if (hint === 'AUDIO') return 'DIRECT_AUDIO';
    if (hint === 'VIDEO') return 'DIRECT_VIDEO';
    if (hint === 'IMAGE') return 'IMAGE';
    return 'WEB_ARTICLE';
  }

  function toEmbedUrl(rawUrl) {
    const clean = String(rawUrl || '').trim();
    if (!clean) return '';
    const kind = classifyMediaUrl(clean);
    if (kind === 'EMBED_YOUTUBE') {
      const id = extractYouTubeId(clean);
      if (id) return `https://www.youtube.com/embed/${id}?playsinline=1&rel=0&modestbranding=1`;
    }
    if (kind === 'EMBED_VIMEO') {
      try {
        const u = new URL(clean);
        const segs = u.pathname.replace(/^\/+|\/+$/g, '').split('/').filter(Boolean);
        const id = segs.reverse().find((s) => /^\d+$/.test(s));
        if (id) return `https://player.vimeo.com/video/${id}?dnt=1`;
      } catch (_) {}
    }
    if (kind === 'EMBED_SOUNDCLOUD') {
      if (clean.toLowerCase().includes('w.soundcloud.com/player')) return clean;
      return `https://w.soundcloud.com/player/?url=${encodeURIComponent(clean)}&color=%231B3B36&auto_play=false&hide_related=true&show_comments=false`;
    }
    if (kind === 'EMBED_SPOTIFY') {
      try {
        const u = new URL(clean);
        const segs = u.pathname.replace(/^\/+|\/+$/g, '').split('/').filter(Boolean).filter((s) => !s.startsWith('intl-'));
        if (segs[0] === 'embed') return clean;
        if (segs.length >= 2) return `https://open.spotify.com/embed/${segs[0]}/${segs[1]}?utm_source=generator`;
      } catch (_) {}
    }
    if (kind === 'EMBED_GOOGLE_DRIVE') {
      return extractGoogleDrivePreviewUrl(clean) || clean;
    }
    return clean;
  }

  /* Sadhana Progress Engine matching ProgressModels.kt */
  const YOGA_POSES = {
    mountain: { id: 'mountain', eng: 'Mountain Pose', skt: 'Tadasana', front: true, tl: -90, tu: -90, hd: -90, arms: [[78, 86], [102, 94]], legs: [[88, 90, 20], [92, 90, 160]], meaning: 'Steadfast presence, unshakeable equanimity in the heart.' },
    tree: { id: 'tree', eng: 'Tree Pose', skt: 'Vrikshasana', front: true, tl: -90, tu: -90, hd: -90, arms: [[-62, 200], [-118, 340]], legs: [[67, 157, 160], [90, 90, 160]], meaning: 'Rooted deep into the earth, reaching upward for the infinite.' },
    easy: { id: 'easy', eng: 'Easy Pose', skt: 'Sukhasana', front: true, tl: -90, tu: -90, hd: -90, arms: [[60, 40], [120, 140]], legs: [[-15, 165, 180], [195, 15, 0]], meaning: 'Effortless stillness, open chest, and tranquil breath.' },
    child: { id: 'child', eng: "Child's Pose", skt: 'Balasana', front: false, tl: 0, tu: 55, hd: 55, arms: [[35, 10], [38, 12]], legs: [[35, 180, 180], [38, 180, 180]], meaning: 'Sacred surrender and humble inward turning of the mind.' },
    fold: { id: 'fold', eng: 'Standing Forward Fold', skt: 'Uttanasana', front: false, tl: 62, tu: 95, hd: 95, arms: [[90, 80], [94, 84]], legs: [[90, 90, 0], [90, 90, 0]], meaning: 'Releasing worldly tension, softening into the present flow.' },
    downdog: { id: 'downdog', eng: 'Downward Dog', skt: 'Adho Mukha Svanasana', front: false, tl: 46, tu: 70, hd: 70, arms: [[46, 46], [46, 46]], legs: [[115, 115, 10], [115, 115, 10]], meaning: 'Whole-body rejuvenation, bridging earth and celestial sky.' },
    cobra: { id: 'cobra', eng: 'Cobra Pose', skt: 'Bhujangasana', front: false, tl: -55, tu: -40, hd: -40, arms: [[75, 110], [80, 112]], legs: [[180, 180, 180], [178, 178, 180]], meaning: 'Awakening primal vitality with courageous heart expansion.' },
    bridge: { id: 'bridge', eng: 'Bridge Pose', skt: 'Setu Bandhasana', front: false, tl: 122, tu: 170, hd: 170, arms: [[10, 5], [12, 6]], legs: [[18, 90, 0], [14, 90, 0]], meaning: 'Heart elevation, uniting conscious mind and prana.' },
    shava: { id: 'shava', eng: 'Corpse Pose', skt: 'Shavasana', front: false, tl: 180, tu: 180, hd: 180, arms: [[8, 5], [12, 8]], legs: [[2, 2, -75], [-4, -2, -70]], meaning: 'Total conscious stillness, integrating the sacred practice.' },
    warrior2: { id: 'warrior2', eng: 'Warrior II', skt: 'Virabhadrasana II', front: true, tl: -90, tu: -90, hd: -90, arms: [[0, 0], [180, 180]], legs: [[30, 90, 0], [133, 133, 180]], meaning: 'Fierce unwavering focus, resolute purpose, peaceful spirit.' },
    warrior1: { id: 'warrior1', eng: 'Warrior I', skt: 'Virabhadrasana I', front: false, tl: -90, tu: -85, hd: -85, arms: [[-88, -88], [-84, -84]], legs: [[15, 90, 0], [140, 140, 20]], meaning: 'Grounded power and devoted aspiration to higher wisdom.' },
    triangle: { id: 'triangle', eng: 'Triangle Pose', skt: 'Trikonasana', front: true, tl: -25, tu: -70, hd: -70, arms: [[90, 90], [-90, -90]], legs: [[55, 55, 0], [125, 125, 180]], meaning: 'Sacred triune alignment of physical form, breath, and spirit.' },
    chair: { id: 'chair', eng: 'Chair Pose', skt: 'Utkatasana', front: false, tl: -62, tu: -58, hd: -58, arms: [[-35, -35], [-30, -30]], legs: [[15, 100, 0], [12, 98, 0]], meaning: 'Igniting inner tapas, building enduring spiritual fortitude.' },
    boat: { id: 'boat', eng: 'Boat Pose', skt: 'Navasana', front: false, tl: -115, tu: -110, hd: -110, arms: [[0, 0], [8, 8]], legs: [[-40, -40, -40], [-37, -37, -37]], meaning: 'Core radiance and poise balanced on the edge of effort.' },
    lowlunge: { id: 'lowlunge', eng: 'Low Lunge', skt: 'Anjaneyasana', front: false, tl: -90, tu: -85, hd: -85, arms: [[-80, -90], [-75, -85]], legs: [[10, 90, 0], [100, 180, 180]], meaning: 'Opening the hip gates, bowing deeply in reverence.' },
    halfmoon: { id: 'halfmoon', eng: 'Half Moon', skt: 'Ardha Chandrasana', front: true, tl: 180, tu: -170, hd: -170, arms: [[-90, -90], [90, 90]], legs: [[0, 0, -80], [90, 90, 0]], meaning: 'Luminous equilibrium radiating outward like the full moon.' },
    sideangle: { id: 'sideangle', eng: 'Extended Side Angle', skt: 'Utthita Parsvakonasana', front: true, tl: -35, tu: -45, hd: -45, arms: [[80, 85], [-35, -35]], legs: [[30, 90, 0], [133, 133, 180]], meaning: 'Continuous diagonal stream of revitalizing life-force.' },
    warrior3: { id: 'warrior3', eng: 'Warrior III', skt: 'Virabhadrasana III', front: false, tl: 0, tu: 0, hd: 0, arms: [[0, 0], [4, 4]], legs: [[90, 90, 0], [180, 180, 90]], meaning: 'Poised flight of faith, absolute balance between sky and earth.' },
    dancer: { id: 'dancer', eng: 'Dancer Pose', skt: 'Natarajasana', front: false, tl: -75, tu: -70, hd: -70, arms: [[-10, -10], [165, 165]], legs: [[90, 90, 0], [160, -95, -95]], meaning: 'The cosmic dance of grace, balance, and creative flow.' },
    sideplank: { id: 'sideplank', eng: 'Side Plank', skt: 'Vasisthasana', front: false, tl: -22, tu: -45, hd: -45, arms: [[90, 90], [-90, -90]], legs: [[158, 158, 160], [158, 158, 160]], meaning: 'Unyielding inner core strength, uplifting radiant consciousness.' },
    camel: { id: 'camel', eng: 'Camel Pose', skt: 'Ustrasana', front: false, tl: -85, tu: -120, hd: -140, arms: [[150, 35], [155, 40]], legs: [[90, 180, 180], [90, 180, 180]], meaning: 'Fearless vulnerability, offering the open heart to heaven.' },
    lotus: { id: 'lotus', eng: 'Lotus Pose', skt: 'Padmasana', front: true, tl: -90, tu: -90, hd: -90, arms: [[60, 40], [120, 140]], legs: [[-10, 170, 180], [190, 10, 0]], meaning: 'Unfolding pristine beauty from the mud of worldly existence.' },
    crow: { id: 'crow', eng: 'Crow Pose', skt: 'Bakasana', front: false, tl: -30, tu: -10, hd: -10, arms: [[90, 90], [90, 90]], legs: [[20, 165, 190], [24, 168, 190]], meaning: 'Playful courage, floating weightlessly above all self-doubt.' },
    wheel: { id: 'wheel', eng: 'Wheel Pose', skt: 'Urdhva Dhanurasana', front: false, tl: -10, tu: 50, hd: 110, arms: [[90, 90], [90, 90]], legs: [[140.8, 90, 180], [138, 90, 180]], meaning: 'Boundless radiant vitality, backbending into joy.' },
    headstand: { id: 'headstand', eng: 'Headstand', skt: 'Sirsasana', front: true, tl: 90, tu: 90, hd: 90, arms: [[60, 155], [120, 25]], legs: [[-90, -90, -90], [-90, -90, -90]], meaning: 'The king of asanas, viewing creation with enlightened perspective.' },
    handstand: { id: 'handstand', eng: 'Handstand', skt: 'Adho Mukha Vrksasana', front: true, tl: 90, tu: 90, hd: 90, arms: [[90, 90], [90, 90]], legs: [[-93, -93, -90], [-87, -87, -90]], meaning: 'Defying gravity through concentrated prana and mastery.' },
    splits: { id: 'splits', eng: 'Full Splits', skt: 'Hanumanasana', front: false, tl: -90, tu: -90, hd: -90, arms: [[-90, -90], [-88, -88]], legs: [[0, 0, -60], [180, 180, 120]], meaning: "Hanuman's leap of selfless devotion and boundless love." }
  };

  const CARD_RARITIES = [
    { id: 'COMMON', label: 'Common', classesNeeded: 2, xp: 50, borderStart: '#D9A072', borderEnd: '#9A5B35' },
    { id: 'RARE', label: 'Rare', classesNeeded: 3, xp: 100, borderStart: '#6FE3D1', borderEnd: '#1F7F73' },
    { id: 'EPIC', label: 'Epic', classesNeeded: 4, xp: 200, borderStart: '#B9A3FF', borderEnd: '#5B3FC4' },
    { id: 'LEGENDARY', label: 'Legendary', classesNeeded: 5, xp: 400, borderStart: '#FFE394', borderEnd: '#C58A12' }
  ];

  const REWARD_PALETTES = {
    TERRACOTTA_ROSE: { primary: '#B45433', secondary: '#8F3F24', glow: '#F6E3D7', surface: '#FFF4EC', ink: '#3A1D12' },
    MIDNIGHT_INDIGO: { primary: '#4F46E5', secondary: '#312E81', glow: '#DDD6FE', surface: '#F1EFFE', ink: '#1E1B4B' },
    EMERALD_CROWN: { primary: '#2E6F56', secondary: '#1B3B2F', glow: '#CDE7DC', surface: '#EAF5F0', ink: '#122820' },
    SAFFRON_GOLD: { primary: '#C5A367', secondary: '#8C6B32', glow: '#E9D8B4', surface: '#F9F2E3', ink: '#3A1D12' },
    SANCTUARY_SAGE: { primary: '#5F6E3B', secondary: '#2E381F', glow: '#D9E3C8', surface: '#EEF2E2', ink: '#1E2914' }
  };

  const PROGRESS_THEMES = [
    { name: 'Warrior Week', tagline: 'Stand strong and hold the line.', palette: REWARD_PALETTES.TERRACOTTA_ROSE, poses: ['mountain', 'warrior2', 'warrior3', 'splits'] },
    { name: 'Moon Week', tagline: 'Soften, slow down, and glow.', palette: REWARD_PALETTES.MIDNIGHT_INDIGO, poses: ['child', 'halfmoon', 'dancer', 'wheel'] },
    { name: 'Lotus Week', tagline: 'Bloom through the mud.', palette: REWARD_PALETTES.EMERALD_CROWN, poses: ['easy', 'triangle', 'lotus', 'headstand'] },
    { name: 'Sun Week', tagline: 'Rise with the first light.', palette: REWARD_PALETTES.SAFFRON_GOLD, poses: ['downdog', 'warrior1', 'sideplank', 'handstand'] },
    { name: 'Forest Week', tagline: 'Root deep, reach high.', palette: REWARD_PALETTES.SANCTUARY_SAGE, poses: ['tree', 'chair', 'crow', 'handstand'] },
    { name: 'Ocean Week', tagline: 'Breathe like the tide.', palette: REWARD_PALETTES.EMERALD_CROWN, poses: ['cobra', 'boat', 'camel', 'wheel'] },
    { name: 'Mountain Week', tagline: 'Be steady. Be the summit.', palette: REWARD_PALETTES.MIDNIGHT_INDIGO, poses: ['bridge', 'lowlunge', 'warrior3', 'headstand'] },
    { name: 'Flow Week', tagline: 'Move like water.', palette: REWARD_PALETTES.TERRACOTTA_ROSE, poses: ['fold', 'sideangle', 'sideplank', 'splits'] },
    { name: 'Balance Week', tagline: 'Find your still point.', palette: REWARD_PALETTES.SAFFRON_GOLD, poses: ['tree', 'halfmoon', 'dancer', 'handstand'] },
    { name: 'Stillness Week', tagline: 'Silence is a practice too.', palette: REWARD_PALETTES.SANCTUARY_SAGE, poses: ['shava', 'bridge', 'lotus', 'headstand'] },
    { name: 'Fire Week', tagline: 'Ignite your inner heat.', palette: REWARD_PALETTES.TERRACOTTA_ROSE, poses: ['downdog', 'chair', 'boat', 'wheel'] },
    { name: 'Cosmos Week', tagline: 'Expand beyond the mat.', palette: REWARD_PALETTES.MIDNIGHT_INDIGO, poses: ['easy', 'triangle', 'crow', 'handstand'] }
  ];

  const SADHANA_RANKS = ['Seeker', 'Initiate', 'Sadhaka', 'Practitioner', 'Adept', 'Yogi', 'Guardian', 'Sage', 'Master', 'Luminary'];

  const PROGRESS_QUESTS = [
    { id: 'studio', title: 'Studio Regular', description: 'Attend 3 classes this week', target: 3, xp: 120 },
    { id: 'flame', title: 'Flame Keeper', description: 'Hold a 3-day practice streak', target: 3, xp: 100 },
    { id: 'breath', title: 'Breath Keeper', description: 'Finish 2 breathing sessions', target: 2, xp: 80 },
    { id: 'calm', title: 'Calm Mind', description: 'Log 1 mindfulness practice', target: 1, xp: 60 }
  ];

  const EPOCH_MONDAY = new Date(2024, 0, 1);

  const ProgressEngine = {
    weekIndex(dateObj) {
      const d = dateObj || new Date();
      return Math.floor(daysBetween(EPOCH_MONDAY, d) / 7);
    },
    weekStart(weekIdx) {
      return addDays(EPOCH_MONDAY, weekIdx * 7);
    },
    resolveJoinWeekIndex(joinDate, firstPresentDate, todayInput) {
      const today = todayInput || new Date();
      const anchorRaw = joinDate || firstPresentDate || today;
      const anchor = anchorRaw > today ? today : anchorRaw;
      return Math.min(this.weekIndex(anchor), this.weekIndex(today));
    },
    memberWeekNumber(weekIdx, joinWeekIdx) {
      return Math.max(1, weekIdx - joinWeekIdx + 1);
    },
    themeForWeek(weekIdx) {
      const mod = ((weekIdx % PROGRESS_THEMES.length) + PROGRESS_THEMES.length) % PROGRESS_THEMES.length;
      return PROGRESS_THEMES[mod];
    },
    buildWeek(presentDatesAsc, claimedMap, weekIdx) {
      const theme = this.themeForWeek(weekIdx);
      const start = this.weekStart(weekIdx);
      const end = addDays(start, 6);
      const startKey = toIsoKey(start);
      const endKey = toIsoKey(end);
      const count = presentDatesAsc.filter((d) => {
        const k = toIsoKey(d);
        return k >= startKey && k <= endKey;
      }).length;

      const cards = CARD_RARITIES.map((rarity, i) => {
        const id = `wkc_${weekIdx}_${rarity.id}`;
        const poseId = theme.poses[i];
        const poseDef = YOGA_POSES[poseId] || YOGA_POSES.mountain;
        const claimedOn = claimedMap[id] || null;
        const unlocked = count >= rarity.classesNeeded;
        const state = claimedOn ? 'CLAIMED' : (unlocked ? 'READY' : 'LOCKED');
        return {
          id,
          weekIndex: weekIdx,
          rarity,
          poseId,
          englishName: poseDef.eng,
          sanskritName: poseDef.skt,
          meaning: poseDef.meaning,
          flip: !poseDef.front && ((weekIdx + i) % 2 === 1),
          cardNumber: i + 1,
          unlocked,
          claimedOn,
          state,
          remaining: Math.max(0, rarity.classesNeeded - count)
        };
      });

      return {
        weekIndex: weekIdx,
        theme,
        startDate: start,
        endDate: end,
        dateRangeLabel: `${formatShortDate(start)} – ${formatShortDate(end)}`,
        classCount: count,
        cards,
        readyCount: cards.filter((c) => c.state === 'READY').length
      };
    },
    xpForClaimKey(key) {
      if (key.startsWith('wkc_')) {
        const r = CARD_RARITIES.find((x) => key.endsWith(`_${x.id}`));
        return r ? r.xp : 0;
      }
      if (key.startsWith('wkq_')) {
        const q = PROGRESS_QUESTS.find((x) => key.endsWith(`_${x.id}`));
        return q ? q.xp : 0;
      }
      return 150;
    },
    computeStats(claimedMap) {
      let xp = 0;
      let collected = 0;
      Object.keys(claimedMap || {}).forEach((k) => {
        xp += this.xpForClaimKey(k);
        if (k.startsWith('wkc_')) collected++;
      });
      const level = Math.min(50, Math.floor(Math.sqrt(xp / 150)) + 1);
      const floorXp = 150 * (level - 1) * (level - 1);
      const nextXp = 150 * level * level;
      const span = Math.max(1, nextXp - floorXp);
      const levelFraction = Math.min(1, Math.max(0, (xp - floorXp) / span));
      const rankIdx = Math.min(SADHANA_RANKS.length - 1, Math.max(0, Math.floor((level - 1) / 1.5)));
      return {
        xp,
        level,
        floorXp,
        nextXp,
        levelFraction,
        cardsCollected: collected,
        rankTitle: SADHANA_RANKS[rankIdx]
      };
    },
    evaluateQuests(currentWeek, currentStreak, breathCount, mindfulCount, claimedMap) {
      return PROGRESS_QUESTS.map((q) => {
        let raw = 0;
        if (q.id === 'studio') raw = currentWeek.classCount;
        else if (q.id === 'flame') raw = currentStreak;
        else if (q.id === 'breath') raw = breathCount;
        else if (q.id === 'calm') raw = mindfulCount;
        const current = Math.min(q.target, Math.max(0, raw));
        const claimKey = `wkq_${currentWeek.weekIndex}_${q.id}`;
        return {
          spec: q,
          claimKey,
          current,
          isDone: current >= q.target,
          isClaimed: !!(claimedMap && claimedMap[claimKey])
        };
      });
    },
    nextDropCountdownLabel(currentWeekIdx, nowDate) {
      const now = nowDate || new Date();
      const nextMon = this.weekStart(currentWeekIdx + 1);
      const diffMs = nextMon.getTime() - now.getTime();
      if (diffMs <= 0) return 'now';
      const totalMins = Math.floor(diffMs / 60000);
      const days = Math.floor(totalMins / 1440);
      const hours = Math.floor((totalMins % 1440) / 60);
      const mins = totalMins % 60;
      return days > 0 ? `${days}d ${hours}h` : `${hours}h ${mins}m`;
    }
  };

  /* Breathing Catalog & Themes matching BreathingModels.kt verbatim */
  const AMBIENCE_TRACKS = [
    { id: '432hz-tanpura', name: '432 Hz Tanpura Drone', subtitle: 'Warm meditative strings' },
    { id: 'ocean-waves', name: 'Gentle Ocean Tide', subtitle: 'Slow rolling surf' },
    { id: 'tibetan-bowls', name: 'Tibetan Singing Bowls', subtitle: 'Harmonic bronze resonance' },
    { id: 'alpha-calm', name: 'Alpha Flow (10 Hz)', subtitle: 'Calm alert clarity' },
    { id: 'celestial-harp', name: 'Celestial Shimmer', subtitle: 'Warm angelic fifths' }
  ];

  const VOICE_TRACKS = [
    { id: 'studio-multi-speaker', name: 'Studio Voice Cues', subtitle: 'Guided Inhale, Hold, Exhale & Rest voice cues' },
    { id: 'gentle-male-chime', name: 'Gentle Male (Chime)', subtitle: 'Mellow singing chime & steady cues' }
  ];

  const ALL_BREATH_EXERCISES = [
    {
      id: 'coherent-5-5',
      index: 0,
      name: '5-5 Breathing',
      subtitle: 'Coherent Resonance',
      benefit: 'Balances heart rate variability and steadies the nervous system at 6 breaths per minute.',
      cadence: { inhale: 5, holdIn: 0, exhale: 5, holdOut: 0 },
      defaultMinutes: 5,
      patternType: 'STANDARD',
      theme: {
        surfaceTop: '#26131D', surfaceMid: '#2F1723', surfaceBottom: '#1D0E17', surfaceGlow: 'rgba(218,114,78,0.18)',
        strokeBg: '#26131D', borderIdle: 'rgba(243,164,121,0.25)', borderActive: 'rgba(255,211,157,0.72)',
        waveBandFill: 'rgba(255,240,224,0.05)', wavePastStart: '#D9726C', wavePastMid: '#F1986D', wavePastEnd: '#FFD39D',
        waveFutureStroke: 'rgba(255,244,232,0.28)', orbHalo: '#F59E6C', orbMid: '#F7A974',
        lungTop: '#F9CF9B', lungMid: '#EE9387', lungBottom: '#D56782', lungOutline: '#F8E1E0',
        accentColor: '#FFB98A', buttonBg: '#C95C39', mutedText: '#E6CAC3'
      }
    },
    {
      id: 'relax-4-7-8',
      index: 1,
      name: '4-7-8 Breathing',
      subtitle: 'Deep Relaxation Pranayama',
      benefit: 'Extended hold and slow exhale gently quiet mental chatter and ease evening tension.',
      cadence: { inhale: 4, holdIn: 7, exhale: 8, holdOut: 0 },
      defaultMinutes: 5,
      patternType: 'STANDARD',
      theme: {
        surfaceTop: '#13182D', surfaceMid: '#19203C', surfaceBottom: '#0E1222', surfaceGlow: 'rgba(129,140,248,0.20)',
        strokeBg: '#151B32', borderIdle: 'rgba(147,197,253,0.25)', borderActive: 'rgba(186,230,253,0.72)',
        waveBandFill: 'rgba(224,231,255,0.05)', wavePastStart: '#6366F1', wavePastMid: '#818CF8', wavePastEnd: '#BAE6FD',
        waveFutureStroke: 'rgba(224,231,255,0.28)', orbHalo: '#7DD3FC', orbMid: '#93C5FD',
        lungTop: '#BAE6FD', lungMid: '#93C5FD', lungBottom: '#6366F1', lungOutline: '#E2E8FF',
        accentColor: '#A5D8FF', buttonBg: '#4F46E5', mutedText: '#CAD4FA'
      }
    },
    {
      id: 'box-4-4-4-4',
      index: 2,
      name: '4-4-4-4 Breathing',
      subtitle: 'Sama Vritti (Box Breath)',
      benefit: 'Equal four-part rhythm restores calm concentration and mental clarity.',
      cadence: { inhale: 4, holdIn: 4, exhale: 4, holdOut: 4 },
      defaultMinutes: 5,
      patternType: 'STANDARD',
      theme: {
        surfaceTop: '#10231E', surfaceMid: '#152D27', surfaceBottom: '#0B1815', surfaceGlow: 'rgba(52,211,153,0.16)',
        strokeBg: '#122621', borderIdle: 'rgba(110,231,183,0.25)', borderActive: 'rgba(167,243,208,0.72)',
        waveBandFill: 'rgba(209,250,229,0.05)', wavePastStart: '#0D9488', wavePastMid: '#34D399', wavePastEnd: '#A7F3D0',
        waveFutureStroke: 'rgba(220,252,231,0.28)', orbHalo: '#34D399', orbMid: '#6EE7B7',
        lungTop: '#BBF7D0', lungMid: '#5EEAD4', lungBottom: '#0F766E', lungOutline: '#DCFCE7',
        accentColor: '#86EFAC', buttonBg: '#0F766E', mutedText: '#BFE3D7'
      }
    },
    {
      id: 'harmony-7-7',
      index: 3,
      name: '7-7 Breathing',
      subtitle: 'Deep Rhythmic Coherence',
      benefit: 'Equal seven-second inhale and exhale settles breath rhythm and deepens calm presence.',
      cadence: { inhale: 7, holdIn: 0, exhale: 7, holdOut: 0 },
      defaultMinutes: 5,
      patternType: 'STANDARD',
      theme: {
        surfaceTop: '#1A2216', surfaceMid: '#232E1D', surfaceBottom: '#11170E', surfaceGlow: 'rgba(163,230,53,0.18)',
        strokeBg: '#1D2618', borderIdle: 'rgba(190,242,100,0.25)', borderActive: 'rgba(236,252,203,0.72)',
        waveBandFill: 'rgba(247,254,231,0.05)', wavePastStart: '#65A30D', wavePastMid: '#A3E635', wavePastEnd: '#FEF08A',
        waveFutureStroke: 'rgba(236,252,203,0.28)', orbHalo: '#A3E635', orbMid: '#BEF264',
        lungTop: '#FEF08A', lungMid: '#A3E635', lungBottom: '#4D7C0F', lungOutline: '#ECFCCB',
        accentColor: '#D9F99D', buttonBg: '#4D7C0F', mutedText: '#D7E6C4'
      }
    },
    {
      id: 'clear-mind-3-9',
      index: 4,
      name: '3-9 Breathing',
      subtitle: 'Extended Exhale Clarity',
      benefit: 'Short three-second intake into a slow nine-second release clears mental fog and restlessness.',
      cadence: { inhale: 3, holdIn: 0, exhale: 9, holdOut: 0 },
      defaultMinutes: 5,
      patternType: 'STANDARD',
      theme: {
        surfaceTop: '#0E2028', surfaceMid: '#142B36', surfaceBottom: '#09151B', surfaceGlow: 'rgba(34,211,238,0.19)',
        strokeBg: '#10242D', borderIdle: 'rgba(103,232,249,0.25)', borderActive: 'rgba(207,250,254,0.72)',
        waveBandFill: 'rgba(236,254,255,0.05)', wavePastStart: '#0891B2', wavePastMid: '#22D3EE', wavePastEnd: '#A5F3FC',
        waveFutureStroke: 'rgba(236,254,255,0.28)', orbHalo: '#22D3EE', orbMid: '#67E8F9',
        lungTop: '#CFFAFE', lungMid: '#67E8F9', lungBottom: '#0E7490', lungOutline: '#ECFEFF',
        accentColor: '#67E8F9', buttonBg: '#0E7490', mutedText: '#C2E8EF'
      }
    },
    {
      id: 'calming-6-9',
      index: 5,
      name: '6-9 Breathing',
      subtitle: 'Parasympathetic Softening',
      benefit: 'Measured six-second inhale and nine-second exhale quiet the stress response before rest.',
      cadence: { inhale: 6, holdIn: 0, exhale: 9, holdOut: 0 },
      defaultMinutes: 5,
      patternType: 'STANDARD',
      theme: {
        surfaceTop: '#1E162B', surfaceMid: '#281D3A', surfaceBottom: '#140F1E', surfaceGlow: 'rgba(192,132,252,0.19)',
        strokeBg: '#211830', borderIdle: 'rgba(216,180,254,0.25)', borderActive: 'rgba(243,232,255,0.72)',
        waveBandFill: 'rgba(245,243,255,0.05)', wavePastStart: '#9333EA', wavePastMid: '#C084FC', wavePastEnd: '#FDE68A',
        waveFutureStroke: 'rgba(243,232,255,0.28)', orbHalo: '#C084FC', orbMid: '#D8B4FE',
        lungTop: '#F3E8FF', lungMid: '#D8B4FE', lungBottom: '#7E22CE', lungOutline: '#FAF5FF',
        accentColor: '#E9D5FF', buttonBg: '#7E22CE', mutedText: '#DDD1EC'
      }
    },
    {
      id: 'anti-stress-9-2',
      index: 6,
      name: '9-2 Breathing',
      subtitle: 'Deep Expansion Reset',
      benefit: 'Full nine-second chest expansion with a brisk two-second release relieves sluggish tension.',
      cadence: { inhale: 9, holdIn: 0, exhale: 2, holdOut: 0 },
      defaultMinutes: 3,
      patternType: 'STANDARD',
      theme: {
        surfaceTop: '#2B1414', surfaceMid: '#391A1A', surfaceBottom: '#1D0D0D', surfaceGlow: 'rgba(251,113,133,0.20)',
        strokeBg: '#2F1616', borderIdle: 'rgba(253,164,175,0.25)', borderActive: 'rgba(255,228,230,0.72)',
        waveBandFill: 'rgba(255,241,242,0.05)', wavePastStart: '#E11D48', wavePastMid: '#FB7185', wavePastEnd: '#FED7AA',
        waveFutureStroke: 'rgba(255,228,230,0.28)', orbHalo: '#FB7185', orbMid: '#FDA4AF',
        lungTop: '#FED7AA', lungMid: '#FDA4AF', lungBottom: '#BE123C', lungOutline: '#FFE4E6',
        accentColor: '#FECDD3', buttonBg: '#BE123C', mutedText: '#EFCFD3'
      }
    },
    {
      id: 'triple-breath',
      index: 3,
      name: 'Triple Breathing',
      subtitle: 'Sip, sip, sip... release',
      benefit: 'Three little sips in, one long breath out to release tension and restore calm.',
      cadence: { inhale: 3, holdIn: 0, exhale: 6, holdOut: 0 },
      defaultMinutes: 3,
      patternType: 'TRIPLE_SIPS',
      theme: {
        surfaceTop: '#33230F', surfaceMid: '#422E13', surfaceBottom: '#211608', surfaceGlow: 'rgba(245,158,11,0.22)',
        strokeBg: '#33230F', borderIdle: 'rgba(251,191,36,0.30)', borderActive: 'rgba(253,230,138,0.80)',
        waveBandFill: 'rgba(254,243,199,0.08)', wavePastStart: '#D97706', wavePastMid: '#F59E0B', wavePastEnd: '#FDE68A',
        waveFutureStroke: 'rgba(254,243,199,0.28)', orbHalo: '#F59E0B', orbMid: '#FDE68A',
        lungTop: '#FEF08A', lungMid: '#FBBF24', lungBottom: '#D97706', lungOutline: '#FEF3C7',
        accentColor: '#FCD34D', buttonBg: '#D97706', mutedText: '#F3DEC0'
      }
    },
    {
      id: 'double-breath',
      index: 4,
      name: 'Double Breathing',
      subtitle: 'Breathe in... top up... sigh',
      benefit: 'Two breaths in through the nose, one long sigh out through the mouth to rapidly relieve stress.',
      cadence: { inhale: 3, holdIn: 1, exhale: 5, holdOut: 0 },
      defaultMinutes: 3,
      patternType: 'DOUBLE_BREATH',
      theme: {
        surfaceTop: '#0C1F2A', surfaceMid: '#112938', surfaceBottom: '#08141C', surfaceGlow: 'rgba(56,189,248,0.20)',
        strokeBg: '#0F2532', borderIdle: 'rgba(56,189,248,0.25)', borderActive: 'rgba(255,211,105,0.72)',
        waveBandFill: 'rgba(224,242,254,0.05)', wavePastStart: '#0284C7', wavePastMid: '#38BDF8', wavePastEnd: '#FFD369',
        waveFutureStroke: 'rgba(224,242,254,0.28)', orbHalo: '#FFD369', orbMid: '#FDE68A',
        lungTop: '#E0F2FE', lungMid: '#7DD3FC', lungBottom: '#0369A1', lungOutline: '#E0F2FE',
        accentColor: '#7DD3FC', buttonBg: '#0284C7', mutedText: '#BAE6FD'
      }
    },
    {
      id: 'custom',
      index: 5,
      name: 'Custom Breathing',
      subtitle: 'Your Personal Rhythm',
      benefit: 'Tailor inhale, hold, exhale, and rest intervals along with your session timer.',
      cadence: { inhale: 4, holdIn: 2, exhale: 6, holdOut: 2 },
      defaultMinutes: 5,
      patternType: 'STANDARD',
      isCustom: true,
      theme: {
        surfaceTop: '#251328', surfaceMid: '#301834', surfaceBottom: '#190C1C', surfaceGlow: 'rgba(236,72,153,0.16)',
        strokeBg: '#27142B', borderIdle: 'rgba(249,168,212,0.25)', borderActive: 'rgba(251,207,232,0.72)',
        waveBandFill: 'rgba(253,242,248,0.05)', wavePastStart: '#C026D3', wavePastMid: '#EC4899', wavePastEnd: '#FDE68A',
        waveFutureStroke: 'rgba(252,231,243,0.28)', orbHalo: '#F472B6', orbMid: '#F9A8D4',
        lungTop: '#FDE68A', lungMid: '#F9A8D4', lungBottom: '#BE185D', lungOutline: '#FCE7F3',
        accentColor: '#FBCFE8', buttonBg: '#BE185D', mutedText: '#E7CBE1'
      }
    },
    {
      id: 'combo-breathing',
      index: 6,
      name: 'Combo Breathing',
      subtitle: 'Sequential Guided Journey',
      benefit: 'Chain multiple breathing practices together with custom timings for a complete sequential session.',
      cadence: { inhale: 4, holdIn: 2, exhale: 6, holdOut: 2 },
      defaultMinutes: 7,
      patternType: 'STANDARD',
      isCombo: true,
      theme: {
        surfaceTop: '#191A33', surfaceMid: '#23254B', surfaceBottom: '#0F1022', surfaceGlow: 'rgba(139,92,246,0.22)',
        strokeBg: '#1C1E3C', borderIdle: 'rgba(167,139,250,0.25)', borderActive: 'rgba(253,230,138,0.72)',
        waveBandFill: 'rgba(245,243,255,0.05)', wavePastStart: '#7C3AED', wavePastMid: '#A78BFA', wavePastEnd: '#FFD369',
        waveFutureStroke: 'rgba(237,233,254,0.28)', orbHalo: '#FFD369', orbMid: '#FDE68A',
        lungTop: '#EDE9FE', lungMid: '#A78BFA', lungBottom: '#6D28D9', lungOutline: '#EDE9FE',
        accentColor: '#C4B5FD', buttonBg: '#7C3AED', mutedText: '#DDD6FE'
      }
    }
  ];

  const BREATH_PRESETS = ALL_BREATH_EXERCISES.filter((e) => !e.isCustom && !e.isCombo && e.patternType === 'STANDARD');
  const SPECIAL_BREATH_MODES = ALL_BREATH_EXERCISES.filter((e) => e.isCustom || e.isCombo || e.patternType !== 'STANDARD');

  const BREATH_PHASE_META = {
    INHALE: { phase: 'INHALE', label: 'Inhale', waveTag: 'in', promptTitle: 'Breathe in', voiceText: 'Inhale', cue: 'slowly through the nose', chimeFreqHz: 396 },
    HOLD_IN: { phase: 'HOLD_IN', label: 'Hold', waveTag: 'hold', promptTitle: 'Hold gently', voiceText: 'Hold', cue: 'keep your chest open and soft', chimeFreqHz: 432 },
    EXHALE: { phase: 'EXHALE', label: 'Exhale', waveTag: 'out', promptTitle: 'Breathe out', voiceText: 'Exhale', cue: 'slow and soft, all the way', chimeFreqHz: 320 },
    HOLD_OUT: { phase: 'HOLD_OUT', label: 'Rest', waveTag: 'rest', promptTitle: 'Rest empty', voiceText: 'Rest', cue: 'pause effortlessly before the next breath', chimeFreqHz: 288 }
  };

  const PROGRESSIVE_TARGETS = [
    { id: 'ALL', label: 'All Phases' },
    { id: 'INHALE_EXHALE', label: 'In & Out' },
    { id: 'EXHALE_ONLY', label: 'Exhale' },
    { id: 'HOLDS_ONLY', label: 'Holds' }
  ];

  const COMBO_STEP_GAP_MS = 10000;

  const BreathMath = {
    getActivePhases(cadence) {
      const c = cadence || { inhale: 4, holdIn: 0, exhale: 4, holdOut: 0 };
      const list = [];
      if (c.inhale > 0) list.push({ phase: 'INHALE', durationSec: c.inhale });
      if (c.holdIn > 0) list.push({ phase: 'HOLD_IN', durationSec: c.holdIn });
      if (c.exhale > 0) list.push({ phase: 'EXHALE', durationSec: c.exhale });
      if (c.holdOut > 0) list.push({ phase: 'HOLD_OUT', durationSec: c.holdOut });
      return list;
    },

    normalizeProgressive(progressive) {
      const p = progressive || {};
      return {
        enabled: !!p.enabled,
        growthPercentPerCycle: Math.min(50, Math.max(2, Number(p.growthPercentPerCycle) || 10)),
        maxScaleMultiplier: Math.min(5.0, Math.max(1.25, Number(p.maxScaleMultiplier) || 2.5)),
        target: p.target || 'ALL'
      };
    },

    scaleFactorForCycle(cycleIndex, progressive) {
      const p = this.normalizeProgressive(progressive);
      if (!p.enabled || cycleIndex <= 0) return 1.0;
      const rate = 1.0 + p.growthPercentPerCycle / 100.0;
      return Math.min(p.maxScaleMultiplier, Math.pow(rate, cycleIndex));
    },

    isPhaseTargeted(phase, target) {
      if (target === 'INHALE_EXHALE') return phase === 'INHALE' || phase === 'EXHALE';
      if (target === 'EXHALE_ONLY') return phase === 'EXHALE';
      if (target === 'HOLDS_ONLY') return phase === 'HOLD_IN' || phase === 'HOLD_OUT';
      return true;
    },

    getCyclePhases(cadence, cycleIndex, progressive) {
      const c = cadence || { inhale: 4, holdIn: 0, exhale: 4, holdOut: 0 };
      const p = this.normalizeProgressive(progressive);
      const factor = this.scaleFactorForCycle(cycleIndex, p);
      const out = [];
      if (c.inhale > 0) {
        const mult = (p.enabled && this.isPhaseTargeted('INHALE', p.target)) ? factor : 1.0;
        out.push({ phase: 'INHALE', durationSec: c.inhale * mult });
      }
      if (c.holdIn > 0) {
        const mult = (p.enabled && this.isPhaseTargeted('HOLD_IN', p.target)) ? factor : 1.0;
        out.push({ phase: 'HOLD_IN', durationSec: c.holdIn * mult });
      }
      if (c.exhale > 0) {
        const mult = (p.enabled && this.isPhaseTargeted('EXHALE', p.target)) ? factor : 1.0;
        out.push({ phase: 'EXHALE', durationSec: c.exhale * mult });
      }
      if (c.holdOut > 0) {
        const mult = (p.enabled && this.isPhaseTargeted('HOLD_OUT', p.target)) ? factor : 1.0;
        out.push({ phase: 'HOLD_OUT', durationSec: c.holdOut * mult });
      }
      return out;
    },

    resolveCycleAtTime(timeSec, cadence, progressive) {
      const basePhases = this.getCyclePhases(cadence, 0, { enabled: false });
      const baseDur = Math.max(2.0, basePhases.reduce((s, x) => s + x.durationSec, 0));
      const p = this.normalizeProgressive(progressive);
      if (!p.enabled || timeSec < 0) {
        const idx = Math.floor(timeSec / baseDur);
        const startSec = idx * baseDur;
        const pos = ((timeSec % baseDur) + baseDur) % baseDur;
        return {
          cycle: { cycleIndex: idx, startSec, durationSec: baseDur, scaleFactor: 1.0, phases: basePhases },
          pos
        };
      }

      const maxCap = p.maxScaleMultiplier;
      let idx = 0;
      let elapsedAcc = 0.0;
      while (idx < 1000) {
        const factor = this.scaleFactorForCycle(idx, p);
        const phases = this.getCyclePhases(cadence, idx, p);
        const dur = Math.max(2.0, phases.reduce((s, x) => s + x.durationSec, 0));
        if (factor >= maxCap - 1e-6) {
          const remaining = Math.max(0.0, timeSec - elapsedAcc);
          const extra = Math.floor(remaining / dur);
          const finalIdx = idx + extra;
          const startSec = elapsedAcc + extra * dur;
          const pos = Math.min(dur, Math.max(0.0, timeSec - startSec));
          return {
            cycle: { cycleIndex: finalIdx, startSec, durationSec: dur, scaleFactor: factor, phases },
            pos
          };
        }
        if (timeSec < elapsedAcc + dur) {
          return {
            cycle: { cycleIndex: idx, startSec: elapsedAcc, durationSec: dur, scaleFactor: factor, phases },
            pos: Math.min(dur, Math.max(0.0, timeSec - elapsedAcc))
          };
        }
        elapsedAcc += dur;
        idx++;
      }
      const fallbackFactor = this.scaleFactorForCycle(idx, p);
      const fallbackPhases = this.getCyclePhases(cadence, idx, p);
      const fallbackDur = Math.max(2.0, fallbackPhases.reduce((s, x) => s + x.durationSec, 0));
      return {
        cycle: { cycleIndex: idx, startSec: elapsedAcc, durationSec: fallbackDur, scaleFactor: fallbackFactor, phases: fallbackPhases },
        pos: 0.0
      };
    },

    getCyclesIntersectingWindow(startSec, endSec, cadence, progressive) {
      const result = [];
      const basePhases = this.getCyclePhases(cadence, 0, { enabled: false });
      const baseDur = Math.max(2.0, basePhases.reduce((s, x) => s + x.durationSec, 0));
      const p = this.normalizeProgressive(progressive);
      if (!p.enabled) {
        const firstIdx = Math.floor(startSec / baseDur) - 1;
        const lastIdx = Math.ceil(endSec / baseDur) + 1;
        for (let c = firstIdx; c <= lastIdx; c++) {
          result.push({ cycleIndex: c, startSec: c * baseDur, durationSec: baseDur, scaleFactor: 1.0, phases: basePhases });
        }
        return result;
      }

      if (startSec < 0) {
        const negStart = Math.floor(startSec / baseDur);
        for (let c = negStart; c < 0; c++) {
          const cStart = c * baseDur;
          if (cStart + baseDur >= startSec && cStart <= endSec) {
            result.push({ cycleIndex: c, startSec: cStart, durationSec: baseDur, scaleFactor: 1.0, phases: basePhases });
          }
        }
      }

      const maxCap = p.maxScaleMultiplier;
      let idx = 0;
      let cursor = 0.0;
      while (cursor <= endSec + baseDur && idx < 1000) {
        const factor = this.scaleFactorForCycle(idx, p);
        const phases = this.getCyclePhases(cadence, idx, p);
        const dur = Math.max(2.0, phases.reduce((s, x) => s + x.durationSec, 0));
        if (factor >= maxCap - 1e-6 && startSec > cursor + dur) {
          const skipCount = Math.floor((startSec - cursor) / dur);
          cursor += skipCount * dur;
          idx += skipCount;
          continue;
        }
        if (cursor + dur >= startSec && cursor <= endSec) {
          result.push({ cycleIndex: idx, startSec: cursor, durationSec: dur, scaleFactor: factor, phases });
        }
        cursor += dur;
        idx++;
      }
      return result;
    },

    formatSecondsTag(sec) {
      const rounded = Math.round(sec);
      return Math.abs(sec - rounded) < 0.05 ? String(rounded) : Number(sec).toFixed(1);
    },

    getStaircaseSipsWaveLevel(timeSec) {
      const cycleSec = 9.0;
      const pos = ((timeSec % cycleSec) + cycleSec) % cycleSec;
      if (pos < 0.45) return (pos / 0.45) * 0.3333;
      if (pos < 1.00) return 0.3333;
      if (pos < 1.45) return 0.3333 + ((pos - 1.00) / 0.45) * 0.3333;
      if (pos < 2.00) return 0.6667;
      if (pos < 2.45) return 0.6667 + ((pos - 2.00) / 0.45) * 0.3333;
      if (pos < 3.15) return 1.0;
      return Math.min(1, Math.max(0, 1.0 - (pos - 3.15) / 5.85));
    },

    getDoubleBreathWaveLevel(timeSec) {
      const cycleSec = 9.5;
      const pos = ((timeSec % cycleSec) + cycleSec) % cycleSec;
      if (pos < 3.0) {
        const u = Math.min(1, Math.max(0, pos / 3.0));
        return (0.5 - 0.5 * Math.cos(Math.PI * u)) * 0.70;
      }
      if (pos < 4.2) {
        const u = Math.min(1, Math.max(0, (pos - 3.0) / 1.2));
        return 0.70 + (0.5 - 0.5 * Math.cos(Math.PI * u)) * 0.30;
      }
      const u = Math.min(1, Math.max(0, (pos - 4.2) / 5.3));
      return Math.min(1, Math.max(0, 0.5 + 0.5 * Math.cos(Math.PI * u)));
    },

    getWaveLevelAtTime(timeSec, cadence, isStaircaseSips = false, isDoubleBreath = false, progressive = null) {
      if (isDoubleBreath) return this.getDoubleBreathWaveLevel(timeSec);
      if (isStaircaseSips) return this.getStaircaseSipsWaveLevel(timeSec);
      const { cycle, pos } = this.resolveCycleAtTime(timeSec, cadence, progressive);
      const phases = cycle.phases;
      if (!phases.length) return 0;
      let cursor = 0.0;
      for (let i = 0; i < phases.length; i++) {
        const item = phases[i];
        const dur = item.durationSec;
        if (pos <= cursor + dur || i === phases.length - 1) {
          const u = dur > 0 ? Math.min(1, Math.max(0, (pos - cursor) / dur)) : 0;
          if (item.phase === 'INHALE') return 0.5 - 0.5 * Math.cos(Math.PI * u);
          if (item.phase === 'HOLD_IN') return 1.0;
          if (item.phase === 'EXHALE') return 0.5 + 0.5 * Math.cos(Math.PI * u);
          return 0.0;
        }
        cursor += dur;
      }
      return 0;
    },

    formatWaveHeadline(c) {
      const parts = [`In for ${c.inhale}`];
      if (c.holdIn > 0) parts.push(`hold ${c.holdIn}`);
      parts.push(`out for ${c.exhale}`);
      if (c.holdOut > 0) parts.push(`rest ${c.holdOut}`);
      return parts.join(' · ');
    },

    formatClock(sec) {
      const clamped = Math.max(0, Math.ceil(sec));
      const m = Math.floor(clamped / 60);
      const s = clamped % 60;
      return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
    },

    computeSnapshot(elapsedMs, cadence, progressive, isStaircaseSips = false, isDoubleBreath = false) {
      const ms = Math.max(0, Number(elapsedMs) || 0);
      if (isDoubleBreath) {
        const cycleSec = 9.5;
        const elapsedSec = ms / 1000.0;
        const cycleCount = ms === 0 ? 0 : Math.floor(elapsedSec / cycleSec) + 1;
        const pos = elapsedSec % cycleSec;
        const phases = [{ phase: 'INHALE', durationSec: 3 }, { phase: 'HOLD_IN', durationSec: 1 }, { phase: 'EXHALE', durationSec: 5 }];
        if (pos < 3.0) {
          return { phase: 'INHALE', phaseProgress: Math.min(1, Math.max(0, pos / 3.0)), phaseRemainingSec: 3.0 - pos, cycleCount, cycleSec, phases, sipStep: 1, cueKey: 'double_in', activeCycleScale: 1, activeCyclePhases: phases };
        }
        if (pos < 4.2) {
          return { phase: 'HOLD_IN', phaseProgress: Math.min(1, Math.max(0, (pos - 3.0) / 1.2)), phaseRemainingSec: 4.2 - pos, cycleCount, cycleSec, phases, sipStep: 2, cueKey: 'double_topup', activeCycleScale: 1, activeCyclePhases: phases };
        }
        return { phase: 'EXHALE', phaseProgress: Math.min(1, Math.max(0, (pos - 4.2) / 5.3)), phaseRemainingSec: Math.max(0, 9.5 - pos), cycleCount, cycleSec, phases, sipStep: null, cueKey: 'double_sigh', activeCycleScale: 1, activeCyclePhases: phases };
      }

      if (isStaircaseSips) {
        const cycleSec = 9.0;
        const elapsedSec = ms / 1000.0;
        const cycleCount = ms === 0 ? 0 : Math.floor(elapsedSec / cycleSec) + 1;
        const pos = elapsedSec % cycleSec;
        const phases = this.getActivePhases(cadence);
        if (pos < 1.0) return { phase: 'INHALE', phaseProgress: pos, phaseRemainingSec: 1.0 - pos, cycleCount, cycleSec, phases, sipStep: 1, cueKey: 'prem_sip_1', activeCycleScale: 1, activeCyclePhases: phases };
        if (pos < 2.0) return { phase: 'INHALE', phaseProgress: pos - 1.0, phaseRemainingSec: 2.0 - pos, cycleCount, cycleSec, phases, sipStep: 2, cueKey: 'prem_sip_2', activeCycleScale: 1, activeCyclePhases: phases };
        if (pos < 3.0) return { phase: 'INHALE', phaseProgress: pos - 2.0, phaseRemainingSec: 3.0 - pos, cycleCount, cycleSec, phases, sipStep: 3, cueKey: 'prem_sip_3', activeCycleScale: 1, activeCyclePhases: phases };
        return { phase: 'EXHALE', phaseProgress: Math.min(1, Math.max(0, (pos - 3.0) / 6.0)), phaseRemainingSec: Math.max(0, 9.0 - pos), cycleCount, cycleSec, phases, sipStep: null, cueKey: 'prem_release', activeCycleScale: 1, activeCyclePhases: phases };
      }

      const elapsedSec = ms / 1000.0;
      const { cycle, pos } = this.resolveCycleAtTime(elapsedSec, cadence, progressive);
      const activePhases = cycle.phases;
      const legacyPhases = activePhases.map((x) => ({ phase: x.phase, durationSec: Math.max(1, Math.round(x.durationSec)) }));
      const cycleCount = ms === 0 ? 0 : cycle.cycleIndex + 1;
      let cursor = 0.0;
      for (const item of activePhases) {
        const dur = item.durationSec;
        if (pos < cursor + dur) {
          const within = pos - cursor;
          return {
            phase: item.phase,
            phaseProgress: dur > 0 ? Math.min(1, Math.max(0, within / dur)) : 0,
            phaseRemainingSec: Math.max(0, dur - within),
            cycleCount,
            cycleSec: cycle.durationSec,
            phases: legacyPhases,
            sipStep: null,
            cueKey: item.phase,
            activeCycleScale: cycle.scaleFactor,
            activeCyclePhases: activePhases
          };
        }
        cursor += dur;
      }
      const first = activePhases[0] || { phase: 'INHALE', durationSec: 4.0 };
      return {
        phase: first.phase,
        phaseProgress: 0,
        phaseRemainingSec: first.durationSec,
        cycleCount,
        cycleSec: cycle.durationSec,
        phases: legacyPhases,
        sipStep: null,
        cueKey: first.phase,
        activeCycleScale: cycle.scaleFactor,
        activeCyclePhases: activePhases
      };
    },

    totalComboDurationMs(comboSteps) {
      if (!Array.isArray(comboSteps) || !comboSteps.length) return 0;
      const stepsMs = comboSteps.reduce((acc, s) => acc + (Number(s.minutes) || 1) * 60000, 0);
      const gapsMs = Math.max(0, comboSteps.length - 1) * COMBO_STEP_GAP_MS;
      return stepsMs + gapsMs;
    },

    comboStepStartMs(comboSteps, stepIndex) {
      const list = Array.isArray(comboSteps) ? comboSteps : [];
      const clamped = Math.min(list.length, Math.max(0, stepIndex));
      let acc = 0;
      for (let i = 0; i < clamped; i++) {
        acc += (Number(list[i].minutes) || 1) * 60000;
        if (i < list.length - 1) acc += COMBO_STEP_GAP_MS;
      }
      return acc;
    },

    resolveComboState(comboSteps, totalElapsedMs) {
      const list = Array.isArray(comboSteps) ? comboSteps : [];
      if (!list.length) {
        const fallback = ALL_BREATH_EXERCISES[0];
        return {
          activeStepIndex: 0,
          activeStep: { stepId: 'fallback', exerciseId: fallback.id, minutes: 1 },
          activeExercise: fallback,
          stepElapsedMs: 0,
          stepTotalMs: 60000,
          stepRemainingMs: 60000,
          isAllFinished: true,
          isInTransitionGap: false,
          gapRemainingMs: 0,
          nextExercise: null
        };
      }
      let accumulatedMs = 0;
      const totalComboMs = this.totalComboDurationMs(list);
      for (let i = 0; i < list.length; i++) {
        const step = list[i];
        const stepDurMs = (Number(step.minutes) || 1) * 60000;
        if (totalElapsedMs < accumulatedMs + stepDurMs || i === list.length - 1) {
          const stepElapsed = Math.max(0, totalElapsedMs - accumulatedMs);
          const exercise = ALL_BREATH_EXERCISES.find((e) => e.id === step.exerciseId) || ALL_BREATH_EXERCISES[0];
          return {
            activeStepIndex: i,
            activeStep: step,
            activeExercise: exercise,
            stepElapsedMs: Math.min(stepElapsed, stepDurMs),
            stepTotalMs: stepDurMs,
            stepRemainingMs: Math.max(0, stepDurMs - stepElapsed),
            isAllFinished: totalElapsedMs >= totalComboMs,
            isInTransitionGap: false,
            gapRemainingMs: 0,
            nextExercise: null
          };
        }
        accumulatedMs += stepDurMs;
        if (totalElapsedMs < accumulatedMs + COMBO_STEP_GAP_MS) {
          const nextStep = list[i + 1];
          const nextEx = ALL_BREATH_EXERCISES.find((e) => e.id === nextStep.exerciseId) || ALL_BREATH_EXERCISES[0];
          const gapRemaining = Math.min(COMBO_STEP_GAP_MS, Math.max(0, accumulatedMs + COMBO_STEP_GAP_MS - totalElapsedMs));
          return {
            activeStepIndex: i,
            activeStep: step,
            activeExercise: nextEx,
            stepElapsedMs: 0,
            stepTotalMs: (Number(nextStep.minutes) || 1) * 60000,
            stepRemainingMs: (Number(nextStep.minutes) || 1) * 60000,
            isAllFinished: false,
            isInTransitionGap: true,
            gapRemainingMs: gapRemaining,
            nextExercise: nextEx
          };
        }
        accumulatedMs += COMBO_STEP_GAP_MS;
      }
      const lastStep = list[list.length - 1];
      const lastEx = ALL_BREATH_EXERCISES.find((e) => e.id === lastStep.exerciseId) || ALL_BREATH_EXERCISES[0];
      const lastDur = (Number(lastStep.minutes) || 1) * 60000;
      return {
        activeStepIndex: list.length - 1,
        activeStep: lastStep,
        activeExercise: lastEx,
        stepElapsedMs: lastDur,
        stepTotalMs: lastDur,
        stepRemainingMs: 0,
        isAllFinished: true,
        isInTransitionGap: false,
        gapRemainingMs: 0,
        nextExercise: null
      };
    }
  };

  const exported = {
    STUDIO_DEFAULT_ID,
    STORAGE_KEYS,
    normalizeMemberName,
    normalizeDigits,
    mobilesMatch,
    computeCredentialVerifier,
    parseFlexibleDate,
    toIsoKey,
    formatDisplayDate,
    formatShortDate,
    daysBetween,
    addDays,
    currencySymbol,
    extractNumericAmount,
    formatCurrencyAmount,
    resolveBranchDisplayName,
    resolveMembershipPackageSummary,
    computeMembershipStatus,
    normalizeAttendanceStatus,
    computeStreaks,
    buildPeriodAttendanceStats,
    evaluateMilestonesAndIntensity,
    extractYouTubeId,
    classifyMediaUrl,
    toEmbedUrl,
    YOGA_POSES,
    CARD_RARITIES,
    REWARD_PALETTES,
    PROGRESS_THEMES,
    PROGRESS_QUESTS,
    ProgressEngine,
    ALL_BREATH_EXERCISES,
    BREATH_PRESETS,
    SPECIAL_BREATH_MODES,
    BREATH_PHASE_META,
    PROGRESSIVE_TARGETS,
    COMBO_STEP_GAP_MS,
    BreathMath,
    AMBIENCE_TRACKS,
    VOICE_TRACKS
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = exported;
  } else {
    root.SamyukthaModels = exported;
  }
})(typeof window !== 'undefined' ? window : globalThis);
