/* Samyuktha Yoga Members PWA — Live Firestore REST Integration (Exact Android Schema Parity) */
(function (root) {
  'use strict';

  const PROJECT_ID = 'project-c3fb9f1e-de4a-4e72-b60';
  const DATABASE_ID = 'ai-studio-android-samyukth-c57ebe12-85c2-43af-a5b1-fe3935da03cd';
  const STUDIO_ID = 'samyuktha_studio_default';
  const FIRESTORE_BASE = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/${DATABASE_ID}/documents`;
  const STORAGE_BUCKET = `${PROJECT_ID}.firebasestorage.app`;

  const M = root.SamyukthaModels || (typeof require === 'function' ? require('./models') : null);

  /* Decode Firestore REST Value Tree -> Plain JS Value */
  function decodeValue(v) {
    if (!v || typeof v !== 'object') return null;
    if ('stringValue' in v) return v.stringValue;
    if ('integerValue' in v) return Number(v.integerValue);
    if ('doubleValue' in v) return Number(v.doubleValue);
    if ('booleanValue' in v) return Boolean(v.booleanValue);
    if ('timestampValue' in v) return v.timestampValue;
    if ('nullValue' in v) return null;
    if ('referenceValue' in v) return v.referenceValue;
    if ('arrayValue' in v) {
      return (v.arrayValue.values || []).map(decodeValue);
    }
    if ('mapValue' in v) {
      const out = {};
      const fields = v.mapValue.fields || {};
      Object.keys(fields).forEach((k) => {
        out[k] = decodeValue(fields[k]);
      });
      return out;
    }
    return null;
  }

  function decodeDocument(doc) {
    if (!doc || !doc.name) return null;
    const id = doc.name.split('/').pop();
    const out = { _id: id, _path: doc.name, _createTime: doc.createTime, _updateTime: doc.updateTime };
    const fields = doc.fields || {};
    Object.keys(fields).forEach((k) => {
      out[k] = decodeValue(fields[k]);
    });
    return out;
  }

  function firstText(obj, keys) {
    if (!obj || typeof obj !== 'object') return '';
    for (const k of keys) {
      const val = obj[k];
      if (typeof val === 'string' && val.trim()) return val.trim();
      if (typeof val === 'number' && isFinite(val)) return String(val);
      if (val && typeof val === 'object' && !Array.isArray(val)) {
        const nestedKeys = ['url', 'downloadUrl', 'downloadURL', 'fileUrl', 'mediaUrl', 'uri', 'src', 'link', 'href', 'dataUri', 'path', 'text', 'summary', 'value', 'name'];
        for (const nk of nestedKeys) {
          if (typeof val[nk] === 'string' && val[nk].trim()) return val[nk].trim();
        }
      }
      if (Array.isArray(val) && val.length) {
        const joined = val.map((x) => (typeof x === 'string' ? x.trim() : firstText(x, ['text', 'title', 'goal', 'plan', 'description', 'summary', 'value', 'name']))).filter(Boolean).join('\n');
        if (joined) return joined;
      }
    }
    return '';
  }

  function firstFromContainers(rootObj, nestedKeys, fieldKeys) {
    const direct = firstText(rootObj, fieldKeys);
    if (direct) return direct;
    for (const cKey of nestedKeys) {
      const container = rootObj?.[cKey];
      if (container && typeof container === 'object' && !Array.isArray(container)) {
        const found = firstText(container, fieldKeys);
        if (found) return found;
      }
    }
    return '';
  }

  function normalizeStorageOrPhotoUrl(raw) {
    const clean = String(raw || '').trim();
    if (!clean) return '';
    if (clean.startsWith('content://') || clean.startsWith('file://') || clean.startsWith('/data/')) return '';
    if (clean.startsWith('gs://')) {
      const noScheme = clean.slice(5);
      const slash = noScheme.indexOf('/');
      if (slash > 0) {
        const bucket = noScheme.slice(0, slash);
        const objPath = encodeURIComponent(noScheme.slice(slash + 1));
        return `https://firebasestorage.googleapis.com/v0/b/${bucket}/o/${objPath}?alt=media`;
      }
    }
    if (!clean.includes('://') && !clean.startsWith('data:')) {
      if (/^(members|studio|study|mindfulness|uploads|images|avatars|media)\//i.test(clean)) {
        return `https://firebasestorage.googleapis.com/v0/b/${STORAGE_BUCKET}/o/${encodeURIComponent(clean)}?alt=media`;
      }
    }
    return clean;
  }

  async function firestoreGet(docPath, timeoutMs = 9000) {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), timeoutMs);
    try {
      const cleanPath = docPath.replace(/^\/+/, '');
      const res = await fetch(`${FIRESTORE_BASE}/${cleanPath}`, {
        method: 'GET',
        cache: 'no-store',
        signal: ctrl.signal
      });
      if (!res.ok) return null;
      const json = await res.json();
      return decodeDocument(json);
    } finally {
      clearTimeout(timer);
    }
  }

  async function firestoreRunQuery(parentPath, collectionId, options = {}) {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), options.timeoutMs || 10000);
    try {
      const cleanParent = parentPath ? `/${parentPath.replace(/^\/+|\/+$/g, '')}` : '';
      const structuredQuery = {
        from: [{ collectionId }],
        limit: options.limit || 300
      };
      if (options.whereField && options.whereValue !== undefined) {
        structuredQuery.where = {
          fieldFilter: {
            field: { fieldPath: options.whereField },
            op: options.op || 'EQUAL',
            value: { stringValue: String(options.whereValue) }
          }
        };
      }
      if (options.orderByField) {
        structuredQuery.orderBy = [{
          field: { fieldPath: options.orderByField },
          direction: options.direction || 'DESCENDING'
        }];
      }
      const res = await fetch(`${FIRESTORE_BASE}${cleanParent}:runQuery`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        cache: 'no-store',
        body: JSON.stringify({ structuredQuery }),
        signal: ctrl.signal
      });
      if (!res.ok) {
        const text = await res.text().catch(() => '');
        const err = new Error(`Firestore HTTP ${res.status}: ${text.slice(0, 160)}`);
        err.status = res.status;
        throw err;
      }
      const rows = await res.json();
      if (!Array.isArray(rows)) return [];
      return rows.map((r) => decodeDocument(r.document)).filter(Boolean);
    } finally {
      clearTimeout(timer);
    }
  }

  const NESTED_PAYMENT_MAPS = ['recentPackage', 'currentPackage', 'activePackage', 'packageDetails', 'packageInfo', 'membership', 'subscription', 'payment', 'latestPayment', 'recentPayment', 'lastPayment', 'feeDetails', 'fees', 'billing', 'invoice', 'receipt'];
  const NESTED_PAYMENT_ARRAYS = ['feeRecords', 'fee_records', 'payments', 'paymentHistory', 'feeHistory', 'feesHistory', 'transactions', 'invoices', 'receipts', 'packages', 'subscriptions', 'membershipHistory', 'renewals'];
  const NESTED_ASSESSMENT_MAPS = ['latestAssessment', 'recentAssessment', 'currentAssessment', 'trainerAssessmentDetails', 'assessmentDetails', 'assessmentSummary', 'fitnessProfile', 'trainerDetails'];
  const ASSESSMENT_HISTORY_KEYS = ['assessmentHistory', 'assessment_history', 'assessment History', 'assessments', 'assessmentRecords', 'assessment_records', 'trainerAssessments', 'evaluationHistory'];

  function mapPaymentRecord(rawObj, fallbackId, fallbackMemberId) {
    if (!rawObj || typeof rawObj !== 'object') return null;
    const amountRaw = firstFromContainers(rawObj, [], ['feesPaid', 'feePaid', 'paidFees', 'paidFee', 'fees_paid', 'fee_paid', 'paidAmount', 'amountPaid', 'paid_amount', 'amount_paid', 'totalPaid', 'totalFees', 'feesAmount', 'packageFee', 'membershipFee', 'netAmount', 'finalAmount', 'discountedPrice', 'fees', 'fee', 'amount', 'price']);
    const paidDate = firstFromContainers(rawObj, [], ['feesPaidDate', 'feePaidDate', 'fees_paid_date', 'paymentDate', 'payment_date', 'paidDate', 'paid_date', 'paidOn', 'paid_on', 'paidAt', 'datePaid', 'lastPaymentDate', 'feeDate', 'feesDate', 'transactionDate', 'receiptDate', 'invoiceDate', 'billingDate', 'renewalDate', 'renewedOn', 'subscribedAt', 'date']);
    const startDate = firstFromContainers(rawObj, [], ['startDate', 'start_date', 'membershipStartDate', 'packageStartDate', 'planStartDate', 'cycleStartDate', 'joiningDate', 'joinDate', 'effectiveFrom', 'validFrom', 'fromDate', 'start']);
    const endDate = firstFromContainers(rawObj, [], ['expires', 'expiryDate', 'expiry_date', 'expireDate', 'expiresAt', 'expiresOn', 'validUntil', 'validTill', 'validTo', 'endDate', 'end_date', 'membershipEndDate', 'packageEndDate', 'planEndDate', 'cycleEndDate', 'nextRenewalDate', 'dueDate', 'toDate', 'expiry']);
    const packageName = firstFromContainers(rawObj, [], ['plan', 'packageName', 'package_name', 'packageTitle', 'membershipPlan', 'planName', 'package', 'membership', 'tier']);
    const method = firstFromContainers(rawObj, [], ['paymentMethod', 'payment_method', 'paymentMode', 'payment_mode', 'mode', 'method', 'channel', 'paidVia']);
    const status = firstFromContainers(rawObj, [], ['paymentStatus', 'payment_status', 'feeStatus', 'fee_status', 'status', 'state']);
    const notes = firstFromContainers(rawObj, [], ['paymentNotes', 'payment_notes', 'notes']);
    const receiptNumber = firstFromContainers(rawObj, [], ['receiptNumber', 'receipt_number', 'receiptNo', 'invoiceNumber', 'invoiceNo', 'transactionId', 'referenceId', 'ref']);
    const currency = firstFromContainers(rawObj, [], ['currency', 'currencyCode']);

    if (!amountRaw && !paidDate && !startDate && !endDate && !packageName) return null;
    const parsedPaid = M.parseFlexibleDate(paidDate || rawObj.createdAt || rawObj._createTime);
    return {
      id: rawObj._id || rawObj.id || fallbackId,
      memberId: firstText(rawObj, ['memberId', 'member_id', 'studentId', 'clientId']) || fallbackMemberId,
      memberName: firstText(rawObj, ['memberName', 'member_name', 'name']),
      packageName,
      amount: amountRaw,
      currency,
      paidDate,
      startDate,
      endDate,
      method,
      status,
      notes,
      receiptNumber,
      createdAtDate: rawObj.createdAt || rawObj._createTime || '',
      sortEpochMs: parsedPaid ? parsedPaid.getTime() : 0
    };
  }

  function mapAssessmentItem(item, fallbackId) {
    if (!item || typeof item !== 'object') return null;
    const date = firstFromContainers(item, [], ['assessmentDate', 'assessment_date', 'evaluatedOn', 'assessedOn', 'recordedAt', 'date', 'createdAt']);
    const trainerName = firstFromContainers(item, [], ['trainerName', 'trainer_name', 'assignedTrainer', 'coachName', 'trainer', 'coach', 'instructorName', 'assessedBy']);
    const fitnessGoals = firstFromContainers(item, [], ['fitnessGoals', 'fitness_goals', 'fitnessGoal', 'goals', 'memberGoals', 'wellnessGoals', 'goal']);
    const trainerAssessment = firstFromContainers(item, [], ['trainerAssessment', 'trainer_assessment', 'assessmentNotes', 'assessmentSummary', 'trainerNotes', 'assessment', 'evaluation', 'observations', 'notes', 'summary']);
    const fitnessActionPlan = firstFromContainers(item, [], ['fitnessActionPlan', 'fitness_action_plan', 'actionPlan', 'fitnessPlan', 'recommendedPlan', 'yogaPlan', 'workoutPlan', 'carePlan', 'plan']);
    if (!date && !trainerName && !fitnessGoals && !trainerAssessment && !fitnessActionPlan) return null;
    return {
      id: item._id || item.id || fallbackId,
      date: M.formatDisplayDate(date) || date,
      trainerName,
      fitnessGoals,
      trainerAssessment,
      fitnessActionPlan,
      orderEpochMs: (M.parseFlexibleDate(date) || new Date(0)).getTime()
    };
  }

  function mapMemberEntity(raw) {
    if (!raw) return null;
    const id = raw._id || raw.id || '';
    const historyEntries = [];
    ASSESSMENT_HISTORY_KEYS.forEach((key) => {
      const val = raw[key];
      if (Array.isArray(val)) {
        val.forEach((it, i) => {
          const mapped = mapAssessmentItem(typeof it === 'string' ? { trainerAssessment: it } : it, `${id}_ah_${i}`);
          if (mapped) historyEntries.push(mapped);
        });
      } else if (val && typeof val === 'object') {
        Object.keys(val).forEach((k, i) => {
          const mapped = mapAssessmentItem(val[k], `${id}_ah_m_${i}`);
          if (mapped) historyEntries.push(mapped);
        });
      } else if (typeof val === 'string' && val.trim()) {
        historyEntries.push({ id: `${id}_ah_str`, date: '', trainerName: '', fitnessGoals: '', trainerAssessment: val.trim(), fitnessActionPlan: '', orderEpochMs: 0 });
      }
    });

    // Embedded feeRecords inside member document
    const embeddedPayments = [];
    NESTED_PAYMENT_ARRAYS.forEach((arrKey) => {
      const arr = raw[arrKey];
      if (Array.isArray(arr)) {
        arr.forEach((it, i) => {
          const p = mapPaymentRecord(it, `${id}_emb_${arrKey}_${i}`, id);
          if (p) embeddedPayments.push(p);
        });
      } else if (arr && typeof arr === 'object') {
        Object.keys(arr).forEach((k, i) => {
          const p = mapPaymentRecord(arr[k], `${id}_embm_${k}_${i}`, id);
          if (p) embeddedPayments.push(p);
        });
      }
    });
    NESTED_PAYMENT_MAPS.forEach((mKey) => {
      const mp = raw[mKey];
      if (mp && typeof mp === 'object' && !Array.isArray(mp)) {
        const p = mapPaymentRecord(mp, `${id}_map_${mKey}`, id);
        if (p) embeddedPayments.push(p);
      }
    });

    const latestEmbedded = embeddedPayments.slice().sort((a, b) => b.sortEpochMs - a.sortEpochMs)[0];

    return {
      id,
      userId: raw.userId || STUDIO_ID,
      name: firstText(raw, ['name', 'memberName', 'fullName']),
      mobile: firstText(raw, ['mobile', 'phone', 'phoneNumber']),
      plan: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['plan', 'packageName', 'package_name', 'packageTitle', 'membershipPlan', 'planName']) || latestEmbedded?.packageName || '',
      packageId: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['packageId', 'package_id', 'planId']),
      status: firstText(raw, ['status']) || 'Active',
      branchId: firstText(raw, ['branchId', 'branch_id']),
      branchName: firstText(raw, ['branchName', 'branch_name', 'branch']),
      startDate: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['startDate', 'start_date', 'membershipStartDate', 'packageStartDate', 'joiningDate', 'joinDate']) || latestEmbedded?.startDate || '',
      expires: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['expires', 'expiryDate', 'expiry_date', 'validUntil', 'validTo', 'endDate', 'end_date']) || latestEmbedded?.endDate || '',
      feesPaid: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['feesPaid', 'paidFees', 'fees_paid', 'paidAmount', 'amountPaid', 'totalPaid', 'feesAmount']) || latestEmbedded?.amount || '',
      feesPaidDate: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['feesPaidDate', 'feePaidDate', 'paymentDate', 'paidDate', 'paidOn']) || latestEmbedded?.paidDate || '',
      offerPrice: firstText(raw, ['offerPrice', 'discountedPrice']),
      dueAmount: firstText(raw, ['dueAmount', 'balanceDue', 'pendingAmount']),
      dueDate: firstText(raw, ['dueDate']),
      paymentStatus: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['paymentStatus', 'feeStatus']) || latestEmbedded?.status || '',
      paymentMethod: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['paymentMethod', 'paymentMode']) || latestEmbedded?.method || '',
      paymentNotes: firstFromContainers(raw, NESTED_PAYMENT_MAPS, ['paymentNotes', 'notes']) || latestEmbedded?.notes || '',
      preferredSlot: firstText(raw, ['preferredSlot', 'slot']),
      customMessage: firstText(raw, ['customMessage', 'announcement', 'studioMessage']),
      photoUri: normalizeStorageOrPhotoUrl(firstText(raw, ['photoUri', 'photoUrl', 'avatarUrl', 'imageUrl', 'profilePhoto'])),
      trainerName: firstFromContainers(raw, NESTED_ASSESSMENT_MAPS, ['trainerName', 'trainer_name', 'assignedTrainer', 'coachName', 'trainer', 'coach', 'assessedBy']),
      assessmentDate: firstFromContainers(raw, NESTED_ASSESSMENT_MAPS, ['assessmentDate', 'assessment_date', 'lastAssessmentDate', 'evaluatedOn', 'assessedOn']),
      fitnessGoals: firstFromContainers(raw, NESTED_ASSESSMENT_MAPS, ['fitnessGoals', 'fitness_goals', 'fitnessGoal', 'goals', 'memberGoals', 'wellnessGoals', 'goal']),
      trainerAssessment: firstFromContainers(raw, NESTED_ASSESSMENT_MAPS, ['trainerAssessment', 'trainer_assessment', 'assessmentNotes', 'assessmentSummary', 'trainerNotes', 'assessment', 'evaluation']),
      fitnessActionPlan: firstFromContainers(raw, NESTED_ASSESSMENT_MAPS, ['fitnessActionPlan', 'fitness_action_plan', 'actionPlan', 'fitnessPlan', 'recommendedPlan', 'yogaPlan', 'workoutPlan']),
      assessmentHistory: historyEntries,
      embeddedPayments,
      updatedAt: raw.updatedAt || raw._updateTime || ''
    };
  }

  function mapStudyOrMindfulnessDoc(raw, isMindfulness) {
    if (!raw || raw.published === false) return null;
    const rawTitle = firstText(raw, ['title', 'name', 'headline', 'sessionName', 'trackName', 'topic', 'subject']);
    const rawMediaUrl = normalizeStorageOrPhotoUrl(firstText(raw, ['mediaUrl', 'media_url', 'resourceUrl', 'resource_url', 'url', 'audioUrl', 'videoUrl', 'youtubeUrl', 'vimeoUrl', 'driveUrl', 'embedUrl', 'pdfUrl', 'link', 'downloadUrl', 'streamUrl', 'fileUrl', 'imageUrl']));
    const body = firstText(raw, ['guidanceScript', 'guidance_script', 'script', 'bodyContent', 'body_content', 'body', 'content', 'text', 'instructions', 'steps']);
    const description = firstText(raw, ['description', 'summary', 'benefit', 'benefits', 'notes', 'about', 'details', 'subtitle']);
    if (!rawTitle && !rawMediaUrl && !body && !description) return null;

    const rawType = firstText(raw, ['mediaType', 'media_type', 'contentType', 'content_type', 'type', 'format']).toUpperCase();
    const mime = firstText(raw, ['mimeType', 'fileType']).toLowerCase();
    let mediaType = 'ARTICLE';
    if (['AUDIO', 'SOUND', 'SOUNDSCAPE', 'TRACK', 'MP3', 'M4A', 'WAV', 'VOICE', 'PODCAST', 'CHANT', 'MUSIC', 'SOUNDCLOUD', 'SPOTIFY'].includes(rawType) || mime.startsWith('audio/')) {
      mediaType = 'AUDIO';
    } else if (['VIDEO', 'MP4', 'CLIP', 'YOUTUBE', 'VIMEO', 'REEL', 'WEBM', 'MOV'].includes(rawType) || mime.startsWith('video/')) {
      mediaType = 'VIDEO';
    } else if (['IMAGE', 'PHOTO', 'CHART', 'VISUAL', 'POSTER', 'INFOGRAPHIC', 'CARD'].includes(rawType) || mime.startsWith('image/')) {
      mediaType = 'IMAGE';
    } else if (['GUIDE', 'SCRIPT', 'TEXT', 'READ', 'READING', 'NOTE'].includes(rawType)) {
      mediaType = 'GUIDE';
    } else if (['ARTICLE', 'PDF', 'DOC', 'DOCUMENT', 'ESSAY', 'BLOG', 'HANDOUT'].includes(rawType) || mime.includes('pdf')) {
      mediaType = 'ARTICLE';
    } else {
      const classified = M.classifyMediaUrl(rawMediaUrl);
      if (classified === 'DIRECT_VIDEO' || classified === 'EMBED_YOUTUBE' || classified === 'EMBED_VIMEO') mediaType = 'VIDEO';
      else if (classified === 'DIRECT_AUDIO' || classified === 'EMBED_SOUNDCLOUD' || classified === 'EMBED_SPOTIFY') mediaType = 'AUDIO';
      else if (classified === 'IMAGE') mediaType = 'IMAGE';
      else if (!rawMediaUrl && body) mediaType = 'GUIDE';
      else mediaType = isMindfulness && !body && !description ? 'AUDIO' : 'ARTICLE';
    }

    let thumbUrl = normalizeStorageOrPhotoUrl(firstText(raw, ['coverImageUrl', 'cover_image_url', 'thumbnailUrl', 'thumbnail_url', 'thumbUrl', 'posterUrl', 'artworkUrl', 'cover', 'thumbnail', 'poster']));
    if (!thumbUrl && mediaType === 'IMAGE' && rawMediaUrl) thumbUrl = rawMediaUrl;
    if (!thumbUrl && mediaType === 'VIDEO') {
      const yt = M.extractYouTubeId(rawMediaUrl);
      if (yt) thumbUrl = `https://img.youtube.com/vi/${yt}/hqdefault.jpg`;
    }

    const minsRaw = firstText(raw, ['durationLabel', 'duration_label', 'duration', 'length']);
    const minsNum = Number(raw.durationMinutes || raw.duration_minutes || 0);
    const durationLabel = minsRaw ? (/^\d+$/.test(minsRaw) ? `${minsRaw} min` : minsRaw) : (minsNum > 0 ? `${minsNum} min` : '');

    const createdAtRaw = raw.createdAt || raw.updatedAt || raw._createTime || '';
    const dateDisplay = M.formatDisplayDate(createdAtRaw) || '';

    return {
      id: raw._id,
      title: rawTitle || (isMindfulness ? 'Mindfulness Session' : 'Study Material'),
      subtitle: firstText(raw, ['subtitle', 'tagline', 'subheading']),
      description,
      guidanceScript: body,
      category: firstText(raw, ['category', 'practiceType', 'section', 'topic', 'genre']) || (isMindfulness ? 'Guided Meditation' : 'Asana & Alignment'),
      mediaType,
      mediaUrl: rawMediaUrl,
      thumbnailUrl: thumbUrl,
      previewImageUrl: thumbUrl || (mediaType === 'IMAGE' ? rawMediaUrl : ''),
      durationLabel,
      instructor: firstText(raw, ['instructor', 'coach', 'teacher', 'author', 'guide', 'speaker']),
      postureCue: firstText(raw, ['postureCue', 'posture_cue', 'posture', 'pose']),
      sanskritTag: firstText(raw, ['sanskritTag', 'sanskrit_tag', 'sanskritName', 'sanskrit']),
      level: firstText(raw, ['level', 'difficulty', 'skillLevel']),
      branchId: firstText(raw, ['branchId', 'branch_id']),
      featured: raw.featured === true,
      sortOrder: Number(raw.sortOrder || raw.sort_order || 0),
      dateDisplay,
      createdAtMs: (M.parseFlexibleDate(createdAtRaw) || new Date(0)).getTime()
    };
  }

  async function safeQuery(parentPath, collId, options) {
    try {
      return await firestoreRunQuery(parentPath, collId, options);
    } catch (_) {
      return [];
    }
  }

  /* Login & Session Verification */
  async function verifyMemberCredentials(memberName, mobile) {
    const cleanName = M.normalizeMemberName(memberName);
    if (!cleanName || M.normalizeDigits(mobile).length < 8) {
      return { ok: false, error: 'Please enter both your full registered name and mobile number.' };
    }

    const [studioMembers, rootMembers] = await Promise.all([
      firestoreRunQuery(`/studios/${STUDIO_ID}`, 'members', { limit: 500 }),
      safeQuery('', 'members', { limit: 500 })
    ]);

    const combined = [];
    const seen = new Set();
    [...studioMembers, ...rootMembers].forEach((raw) => {
      const mapped = mapMemberEntity(raw);
      if (mapped && mapped.id && !seen.has(mapped.id)) {
        seen.add(mapped.id);
        combined.push(mapped);
      }
    });

    const match = combined.find(
      (m) => M.normalizeMemberName(m.name) === cleanName && M.mobilesMatch(mobile, m.mobile)
    );

    if (!match) {
      return {
        ok: false,
        error: 'Member record not found or credentials did not match. Please use the exact name and mobile registered at the studio.'
      };
    }
    return { ok: true, member: match };
  }

  function mergeMemberEntities(primary, secondary) {
    if (!primary) return secondary;
    if (!secondary) return primary;
    const out = { ...primary };
    Object.keys(secondary).forEach((k) => {
      if (Array.isArray(out[k])) {
        if (!out[k].length && Array.isArray(secondary[k])) out[k] = secondary[k];
      } else if (!out[k] && secondary[k]) {
        out[k] = secondary[k];
      }
    });
    const combinedHist = [...(primary.assessmentHistory || []), ...(secondary.assessmentHistory || [])];
    if (combinedHist.length) out.assessmentHistory = combinedHist;
    const combinedPay = [...(primary.embeddedPayments || []), ...(secondary.embeddedPayments || [])];
    if (combinedPay.length) out.embeddedPayments = combinedPay;
    return out;
  }

  async function fetchFullMemberRecord(memberId) {
    const [studioDoc, rootDoc] = await Promise.all([
      firestoreGet(`studios/${STUDIO_ID}/members/${memberId}`),
      firestoreGet(`members/${memberId}`)
    ]);
    const studioMapped = mapMemberEntity(studioDoc);
    const rootMapped = mapMemberEntity(rootDoc);
    let primary = null;
    if (studioMapped && rootMapped) {
      const sMs = (M.parseFlexibleDate(studioMapped.updatedAt) || new Date(0)).getTime();
      const rMs = (M.parseFlexibleDate(rootMapped.updatedAt) || new Date(0)).getTime();
      primary = rMs > sMs ? mergeMemberEntities(rootMapped, studioMapped) : mergeMemberEntities(studioMapped, rootMapped);
    } else {
      primary = studioMapped || rootMapped;
    }
    if (!primary) return { exists: false, member: null, subPayments: [], subAssessments: [] };

    // Also pull member subcollections (assessments + payments)
    const baseSubParents = [];
    if (studioDoc) baseSubParents.push(`studios/${STUDIO_ID}/members/${memberId}`);
    if (rootDoc) baseSubParents.push(`members/${memberId}`);
    const paymentSubNames = ['payments', 'fees', 'transactions', 'invoices', 'receipts', 'packages', 'subscriptions'];
    const assessSubNames = ['assessments', 'assessmentHistory', 'assessment_history', 'fitness_assessments', 'trainer_assessments'];

    const [paySubResults, assessSubResults, topAssessStudio, topAssessRoot] = await Promise.all([
      Promise.all(baseSubParents.flatMap((p) => paymentSubNames.map((c) => safeQuery(p, c, { limit: 100 })))),
      Promise.all(baseSubParents.flatMap((p) => assessSubNames.map((c) => safeQuery(p, c, { limit: 100 })))),
      Promise.all(['assessments', 'assessment_history', 'assessmentHistory', 'trainer_assessments'].map((c) => safeQuery(`/studios/${STUDIO_ID}`, c, { whereField: 'memberId', whereValue: memberId, limit: 100 }))),
      Promise.all(['assessments', 'assessment_history', 'assessmentHistory', 'trainer_assessments'].map((c) => safeQuery('', c, { whereField: 'memberId', whereValue: memberId, limit: 100 })))
    ]);

    const subPayments = [];
    paySubResults.flat().forEach((raw, idx) => {
      const p = mapPaymentRecord(raw, `subpay_${idx}`, memberId);
      if (p) subPayments.push(p);
    });

    const subAssessments = [];
    [...assessSubResults.flat(), ...topAssessStudio.flat(), ...topAssessRoot.flat()].forEach((raw, idx) => {
      const a = mapAssessmentItem(raw, `subass_${idx}`);
      if (a) subAssessments.push(a);
    });

    return { exists: true, member: primary, subPayments, subAssessments };
  }

  async function fetchMemberPortalBundle(memberId) {
    const [
      settingsDoc,
      studioBranches,
      rootBranches,
      memberResult,
      studioPackages,
      rootPackages,
      studioAttendance,
      rootAttendance,
      extPayStudio,
      extPayRoot
    ] = await Promise.all([
      firestoreGet(`studios/${STUDIO_ID}`),
      safeQuery(`/studios/${STUDIO_ID}`, 'branches', { limit: 100 }),
      safeQuery('', 'branches', { limit: 100 }),
      fetchFullMemberRecord(memberId),
      safeQuery(`/studios/${STUDIO_ID}`, 'packages', { limit: 200 }),
      safeQuery('', 'packages', { limit: 200 }),
      safeQuery(`/studios/${STUDIO_ID}`, 'attendance', { limit: 1000 }),
      safeQuery('', 'attendance', { limit: 1000 }),
      Promise.all(['payments', 'fees', 'fee_payments', 'member_payments', 'transactions', 'invoices', 'receipts', 'subscriptions', 'memberships'].map((c) => safeQuery(`/studios/${STUDIO_ID}`, c, { whereField: 'memberId', whereValue: memberId, limit: 100 }))),
      Promise.all(['payments', 'fees', 'fee_payments', 'member_payments', 'transactions', 'invoices', 'receipts', 'subscriptions', 'memberships'].map((c) => safeQuery('', c, { whereField: 'memberId', whereValue: memberId, limit: 100 })))
    ]);

    if (!memberResult.exists || !memberResult.member) {
      return { memberMissing: true };
    }

    const member = memberResult.member;
    const branchList = [];
    const seenBranches = new Set();
    [...studioBranches, ...rootBranches].forEach((b) => {
      const id = b.branchId || b._id;
      if (id && !seenBranches.has(id)) {
        seenBranches.add(id);
        branchList.push({
          id: b._id,
          branchId: b.branchId || b._id,
          name: b.name || b.branchId || b._id,
          city: b.city || '',
          phone: b.phone || '',
          address: b.address || ''
        });
      }
    });

    const pkgList = [];
    const seenPkgs = new Set();
    [...studioPackages, ...rootPackages].forEach((p) => {
      if (!seenPkgs.has(p._id)) {
        seenPkgs.add(p._id);
        pkgList.push({
          id: p._id,
          name: firstText(p, ['name', 'title']),
          price: p.price,
          discountedPrice: p.discountedPrice,
          durationDays: Number(p.duration || p.durationDays || 0),
          branchId: firstText(p, ['branchId', 'branch_id'])
        });
      }
    });

    // Combine payments: external collections + subcollections + member embedded feeRecords
    const allPayments = [];
    const seenPayIds = new Set();
    const pushPay = (p) => {
      if (!p) return;
      const key = `${p.id}_${p.amount}_${p.paidDate}`;
      if (!seenPayIds.has(key)) {
        seenPayIds.add(key);
        allPayments.push(p);
      }
    };
    [...extPayStudio.flat(), ...extPayRoot.flat()].forEach((raw, idx) => pushPay(mapPaymentRecord(raw, `ext_${idx}`, memberId)));
    memberResult.subPayments.forEach(pushPay);
    (member.embeddedPayments || []).forEach(pushPay);

    // Merge assessment history
    const mergedHistory = [...memberResult.subAssessments, ...(member.assessmentHistory || [])]
      .sort((a, b) => b.orderEpochMs - a.orderEpochMs);
    const dedupHistory = [];
    const seenHist = new Set();
    mergedHistory.forEach((h) => {
      const sig = `${h.date}|${h.trainerName}|${h.trainerAssessment}`.toLowerCase();
      if (!seenHist.has(sig)) {
        seenHist.add(sig);
        dedupHistory.push(h);
      }
    });
    member.assessmentHistory = dedupHistory;
    if (!member.trainerName && dedupHistory[0]?.trainerName) member.trainerName = dedupHistory[0].trainerName;
    if (!member.assessmentDate && dedupHistory[0]?.date) member.assessmentDate = dedupHistory[0].date;
    if (!member.fitnessGoals && dedupHistory[0]?.fitnessGoals) member.fitnessGoals = dedupHistory[0].fitnessGoals;
    if (!member.trainerAssessment && dedupHistory[0]?.trainerAssessment) member.trainerAssessment = dedupHistory[0].trainerAssessment;
    if (!member.fitnessActionPlan && dedupHistory[0]?.fitnessActionPlan) member.fitnessActionPlan = dedupHistory[0].fitnessActionPlan;

    // Filter attendance for this member (match normalized name + branch isolation when branch exists)
    const normMemberName = M.normalizeMemberName(member.name);
    const memberBranch = String(member.branchId || '').trim().toLowerCase();
    const attendanceMap = new Map();
    [...studioAttendance, ...rootAttendance].forEach((raw) => {
      const rowName = M.normalizeMemberName(raw.name || raw.memberName);
      if (rowName !== normMemberName) return;
      const rowBranch = String(raw.branchId || '').trim().toLowerCase();
      if (memberBranch && rowBranch && rowBranch !== memberBranch) return;
      const mapped = {
        id: raw._id,
        date: firstText(raw, ['date']),
        time: firstText(raw, ['time']),
        classType: firstText(raw, ['classType', 'type']),
        method: firstText(raw, ['method']),
        status: M.normalizeAttendanceStatus(raw.status),
        photoUri: normalizeStorageOrPhotoUrl(firstText(raw, ['photoUri', 'photoUrl'])),
        branchId: rowBranch
      };
      const dedupeKey = `${mapped.date}_${mapped.time}_${mapped.status}`;
      if (!attendanceMap.has(dedupeKey)) {
        attendanceMap.set(dedupeKey, mapped);
      }
    });

    const attendanceLogs = Array.from(attendanceMap.values()).sort((a, b) => {
      const da = M.parseFlexibleDate(a.date) || new Date(0);
      const db = M.parseFlexibleDate(b.date) || new Date(0);
      return db.getTime() - da.getTime();
    });

    // Attendance photo fallback matching MemberPortalViewModel.kt lines 210-221
    if (!member.photoUri) {
      const attPhoto = attendanceLogs.find((a) => a.photoUri)?.photoUri;
      if (attPhoto) member.photoUri = attPhoto;
    }

    const studioSettings = {
      centerName: settingsDoc?.centerName || 'Samyuktha Yoga',
      slogan: settingsDoc?.slogan || 'Realign, transform and thrive',
      currency: settingsDoc?.currency || 'INR',
      phone: settingsDoc?.phone || '',
      email: settingsDoc?.email || ''
    };

    const branchDisplay = M.resolveBranchDisplayName(member, branchList);
    const packageSummary = M.resolveMembershipPackageSummary(member, allPayments, pkgList, studioSettings);

    return {
      memberMissing: false,
      member,
      branches: branchList,
      branchDisplay,
      studioSettings,
      packageSummary,
      attendanceLogs,
      syncedAtMs: Date.now()
    };
  }

  function isBranchAccessible(memberBranchLower, itemBranchRaw) {
    const itemBranch = String(itemBranchRaw || '').trim().toLowerCase();
    if (!itemBranch || itemBranch === 'all' || itemBranch === 'all_branches' || itemBranch === 'global' || itemBranch === 'any') {
      return true;
    }
    if (!memberBranchLower) return true;
    return itemBranch === memberBranchLower;
  }

  async function fetchStudyMaterials(branchId) {
    const [studioDocs, rootDocs, studioAlt, rootAlt] = await Promise.all([
      safeQuery(`/studios/${STUDIO_ID}`, 'study_materials', { limit: 300 }),
      safeQuery('', 'study_materials', { limit: 300 }),
      safeQuery(`/studios/${STUDIO_ID}`, 'studymaterials', { limit: 300 }),
      safeQuery('', 'studymaterials', { limit: 300 })
    ]);
    const cleanBranch = String(branchId || '').trim().toLowerCase();
    const seen = new Set();
    const items = [];
    [...studioDocs, ...rootDocs, ...studioAlt, ...rootAlt].forEach((raw) => {
      if (seen.has(raw._id)) return;
      seen.add(raw._id);
      const item = mapStudyOrMindfulnessDoc(raw, false);
      if (!item) return;
      if (!isBranchAccessible(cleanBranch, item.branchId)) return;
      items.push(item);
    });
    items.sort((a, b) => {
      if (a.featured !== b.featured) return a.featured ? -1 : 1;
      const soA = a.sortOrder > 0 ? a.sortOrder : 999999;
      const soB = b.sortOrder > 0 ? b.sortOrder : 999999;
      if (soA !== soB) return soA - soB;
      return b.createdAtMs - a.createdAtMs;
    });
    return items;
  }

  async function fetchMindfulnessMaterials(branchId) {
    const names = ['mindfulness_materials', 'mindfulness', 'mindfulnessmaterials', 'mindfulness_sessions', 'mindfulness_content', 'mindfulness_library'];
    const queries = names.flatMap((c) => [
      safeQuery(`/studios/${STUDIO_ID}`, c, { limit: 200 }),
      safeQuery('', c, { limit: 200 })
    ]);
    const results = await Promise.all(queries);
    const cleanBranch = String(branchId || '').trim().toLowerCase();
    const seen = new Set();
    const items = [];
    results.flat().forEach((raw) => {
      if (seen.has(raw._id)) return;
      seen.add(raw._id);
      const item = mapStudyOrMindfulnessDoc(raw, true);
      if (!item) return;
      if (!isBranchAccessible(cleanBranch, item.branchId)) return;
      items.push(item);
    });
    items.sort((a, b) => {
      if (a.featured !== b.featured) return a.featured ? -1 : 1;
      const soA = a.sortOrder > 0 ? a.sortOrder : 999999;
      const soB = b.sortOrder > 0 ? b.sortOrder : 999999;
      if (soA !== soB) return soA - soB;
      return b.createdAtMs - a.createdAtMs;
    });
    return items;
  }

  const exported = {
    PROJECT_ID,
    DATABASE_ID,
    STUDIO_ID,
    FIRESTORE_BASE,
    firestoreGet,
    firestoreRunQuery,
    verifyMemberCredentials,
    fetchMemberPortalBundle,
    fetchStudyMaterials,
    fetchMindfulnessMaterials
  };

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = exported;
  } else {
    root.SamyukthaFirebase = exported;
  }
})(typeof window !== 'undefined' ? window : globalThis);
