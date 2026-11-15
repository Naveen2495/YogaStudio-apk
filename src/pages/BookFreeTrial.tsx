import React, { useEffect, useState } from 'react';
import {
  CalendarDays, CheckCircle2, Clock3, Sparkles,
  UserRound, AlertCircle, MapPin, Youtube, Globe, Phone as PhoneIcon,
  Download, ShieldCheck, Flower2
} from 'lucide-react';
import QRCode from 'qrcode';
import { getLocalStorage, setLocalStorage, onFirebaseUpdate, syncToFirebase, saveBookingToSupabase } from '../lib/storageSync';
import './BookFreeTrial.css';

const HEALTH_OPTIONS = [
  'Back pain', 'No health issues', 'Joint issues', 'Allergies', 'Stress',
  'Difficulty in focusing', 'Obesity', 'High blood pressure', 'Low blood pressure',
  'Insomnia and sleep issues', 'Physical weakness', 'Flexibility issues',
  'PCOD', 'Thyroid', 'Hormonal imbalance', 'Heart problem', 'Digestion issues',
  'Gastric problem', 'Frequent migraines', 'Cervical spondylosis', 'Arthritis',
];

const EXPERIENCE_OPTIONS = [
  { value: 'Beginner ( No experience )', label: 'Beginner (No experience)' },
  { value: 'Intermediate (6 months to 1 year practiced )', label: 'Intermediate (6 months – 1 year practiced)' },
  { value: 'Advanced ( more than 2 years consistently practiced )', label: 'Advanced (more than 2 years consistently practiced)' },
];

const TIME_SLOTS = [
  { value: '7-8am', label: '7:00 AM – 8:00 AM' },
  { value: '8-9am', label: '8:00 AM – 9:00 AM' },
  { value: '9:15-10:15am', label: '9:15 AM – 10:15 AM' },
  { value: '5:30-6:30pm', label: '5:30 PM – 6:30 PM' },
];

const SESSION_TIMINGS = [
  '7:00 - 8:00 AM',
  '8:00 - 9:00 AM',
  '9:15 - 10:15 AM',
  '5:30 - 6:30 PM',
];

const STUDIO_LOCATION = 'Borewell Road, Whitefield';

interface FormState {
  firstName: string;
  lastName: string;
  age: string;
  gender: string;
  bodyWeight: string;
  mobile: string;
  yogaExperience: string;
  preferredSlot: string;
  healthConditions: string[];
  hasYogaMat: string;
  trialDate: string;
}

interface SubmittedLead extends FormState {
  id: number;
  bookingId: string;
  qrCode?: string;
  status?: string;
}

const today = new Date();
// skip to next weekday if today is weekend
const nextWeekday = new Date(today);
while (nextWeekday.getDay() === 0 || nextWeekday.getDay() === 6) {
  nextWeekday.setDate(nextWeekday.getDate() + 1);
}
const defaultDate = nextWeekday.toISOString().split('T')[0];

const initial: FormState = {
  firstName: '',
  lastName: '',
  age: '',
  gender: '',
  bodyWeight: '',
  mobile: '',
  yogaExperience: '',
  preferredSlot: '',
  healthConditions: [],
  hasYogaMat: '',
  trialDate: defaultDate,
};

function loadImage(src: string, timeoutMs = 5000): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const img = new Image();
    const timer = setTimeout(() => reject(new Error('Image load timeout')), timeoutMs);
    img.onload = () => { clearTimeout(timer); resolve(img); };
    img.onerror = () => { clearTimeout(timer); reject(new Error('Image load failed')); };
    img.src = src;
  });
}

function withTimeout<T>(promise: Promise<T>, ms: number): Promise<T> {
  return Promise.race([
    promise,
    new Promise<T>((_, reject) => setTimeout(() => reject(new Error('Operation timed out')), ms)),
  ]);
}

// Rounded rectangle helper for canvas
function roundRect(ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  const radius = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + radius, y);
  ctx.arcTo(x + w, y, x + w, y + h, radius);
  ctx.arcTo(x + w, y + h, x, y + h, radius);
  ctx.arcTo(x, y + h, x, y, radius);
  ctx.arcTo(x, y, x + w, y, radius);
  ctx.closePath();
}

// Draw the premium entry pass onto a canvas and return a PNG data URL
async function renderPassImage(data: {
  name: string;
  passNumber: string;
  date: string;
  slot: string;
  qrDataUrl: string;
  logoUrl: string;
}): Promise<string> {
  const W = 1100;
  const H = 920;
  const canvas = document.createElement('canvas');
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext('2d');
  if (!ctx) throw new Error('Canvas not supported');

  const pad = 36;
  const left = pad + 20; // left accent bar width
  const right = W - pad;
  const contentW = right - left;

  // ── Background ──
  const bg = ctx.createLinearGradient(0, 0, W, H);
  bg.addColorStop(0, '#FFFBF0');
  bg.addColorStop(0.5, '#FFF8E8');
  bg.addColorStop(1, '#FFF3DC');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, W, H);

  // ── Subtle decorative glows ──
  ctx.save();
  ctx.globalAlpha = 0.05;
  const glow1 = ctx.createRadialGradient(W - 60, 60, 10, W - 60, 60, 260);
  glow1.addColorStop(0, '#C4704A');
  glow1.addColorStop(1, 'rgba(196,112,74,0)');
  ctx.fillStyle = glow1;
  ctx.fillRect(0, 0, W, H);
  ctx.restore();

  ctx.save();
  ctx.globalAlpha = 0.035;
  const glow2 = ctx.createRadialGradient(80, H - 80, 10, 80, H - 80, 240);
  glow2.addColorStop(0, '#8D9A5B');
  glow2.addColorStop(1, 'rgba(141,154,91,0)');
  ctx.fillStyle = glow2;
  ctx.fillRect(0, 0, W, H);
  ctx.restore();

  // ── Card frame ──
  ctx.strokeStyle = 'rgba(196,112,74,0.12)';
  ctx.lineWidth = 1;
  roundRect(ctx, pad, pad, W - pad * 2, H - pad * 2, 18);
  ctx.stroke();

  // ── Left accent bar ──
  const barGrad = ctx.createLinearGradient(pad, pad, pad, H - pad);
  barGrad.addColorStop(0, '#C4704A');
  barGrad.addColorStop(0.5, '#A85A3A');
  barGrad.addColorStop(1, '#8D4A2E');
  ctx.fillStyle = barGrad;
  roundRect(ctx, pad, pad, 5, H - pad * 2, 2.5);
  ctx.fill();

  const contentX = left + 10;
  const qrZoneW = 280;
  const textZoneW = contentW - qrZoneW - 20;

  // ═══════════════════════════════════════════
  // LEFT SIDE — Text content
  // ═══════════════════════════════════════════

  // ── Logo ──
  let logoBottomY = pad + 10;
  try {
    const logo = await loadImage(data.logoUrl);
    const logoH = 52;
    const logoW = (logo.width / logo.height) * logoH;
    ctx.drawImage(logo, contentX, pad + 16, logoW, logoH);
    logoBottomY = pad + 16 + logoH;
  } catch {
    ctx.fillStyle = '#2D1810';
    ctx.font = '700 30px "Segoe UI", sans-serif';
    ctx.fillText('SAMYUKTHA YOGA', contentX, pad + 52);
    logoBottomY = pad + 60;
  }

  // ── Tagline ──
  ctx.fillStyle = '#8D7A6A';
  ctx.font = 'italic 14px Georgia, serif';
  ctx.fillText('Find your balance. Breathe. Belong.', contentX, logoBottomY + 16);

  // ── Divider ──
  const divY = logoBottomY + 36;
  ctx.strokeStyle = 'rgba(196,112,74,0.12)';
  ctx.lineWidth = 0.5;
  ctx.beginPath();
  ctx.moveTo(contentX, divY);
  ctx.lineTo(contentX + textZoneW, divY);
  ctx.stroke();

  // ── Title ──
  const titleY = divY + 32;
  ctx.fillStyle = '#C4704A';
  ctx.font = '600 12px "Segoe UI", sans-serif';
  ctx.fillText('YOUR ENTRY PASS', contentX, titleY);

  ctx.fillStyle = '#2D1810';
  ctx.font = '800 26px "Segoe UI", sans-serif';
  ctx.fillText('TRIAL YOGA SESSION', contentX, titleY + 34);

  // ── Details grid ──
  const gridTop = titleY + 60;
  const halfW = textZoneW / 2;
  const rowH = 58;

  const drawField = (x: number, y: number, label: string, value: string) => {
    ctx.fillStyle = '#B09888';
    ctx.font = '600 11px "Segoe UI", sans-serif';
    ctx.fillText(label, x, y);
    ctx.fillStyle = '#2D1810';
    ctx.font = '700 17px "Segoe UI", sans-serif';
    ctx.fillText(value, x, y + 20);
  };

  drawField(contentX, gridTop, 'PASS NUMBER', data.passNumber);
  drawField(contentX + halfW, gridTop, 'VALID FOR', 'ONE TRIAL');

  drawField(contentX, gridTop + rowH, 'DATE', data.date);
  drawField(contentX + halfW, gridTop + rowH, 'SESSION TIME', data.slot);

  drawField(contentX, gridTop + rowH * 2, 'LOCATION', STUDIO_LOCATION);
  drawField(contentX + halfW, gridTop + rowH * 2, 'MEMBER', data.name.toUpperCase());

  // ── Thank you message ──
  const msgY = gridTop + rowH * 3 + 24;
  const msgH = 190;
  const msgW = textZoneW + 10;

  // Background card
  ctx.save();
  ctx.fillStyle = 'rgba(196,112,74,0.04)';
  roundRect(ctx, contentX - 10, msgY - 10, msgW + 20, msgH, 10);
  ctx.fill();
  ctx.restore();

  // Title
  ctx.fillStyle = '#C4704A';
  ctx.font = '700 28px "Segoe UI", sans-serif';
  ctx.fillText('\u2728  Thank you for booking your session!', contentX, msgY + 30);

  // Body
  ctx.fillStyle = '#6B5A4E';
  ctx.font = '26px "Segoe UI", sans-serif';
  const msgLines = [
    'Please arrive at the location at least 5 minutes',
    'before your scheduled time.',
    '',
    'If you miss the session, a new pass must be',
    'purchased for \u20B9299.',
    '',
    'We provide only one complimentary (free) pass.',
    '',
    'Thank you for your understanding.',
    'We look forward to seeing you!'
  ];
  msgLines.forEach((line, i) => {
    if (line) ctx.fillText(line, contentX, msgY + 68 + i * 24);
  });

  // ═══════════════════════════════════════════
  // RIGHT SIDE — QR code (vertically centered)
  // ═══════════════════════════════════════════
  try {
    const qr = await loadImage(data.qrDataUrl);
    const qSize = 200;
    const qx = contentX + textZoneW + 20;
    const qy = (H - qSize - 40) / 2; // vertically centered

    // White card with shadow
    ctx.save();
    ctx.shadowColor = 'rgba(0,0,0,0.08)';
    ctx.shadowBlur = 24;
    ctx.shadowOffsetY = 4;
    ctx.fillStyle = '#ffffff';
    roundRect(ctx, qx - 14, qy - 14, qSize + 28, qSize + 28, 14);
    ctx.fill();
    ctx.restore();

    ctx.drawImage(qr, qx, qy, qSize, qSize);

    // QR label
    ctx.fillStyle = '#C4704A';
    ctx.font = '700 12px "Segoe UI", sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText('SCAN AT ENTRY', qx + qSize / 2, qy + qSize + 26);
    ctx.textAlign = 'left';
  } catch {
    // ignore QR failure
  }

  return canvas.toDataURL('image/png');
}

const BookFreeTrial: React.FC = () => {
  const [form, setForm] = useState<FormState>(initial);
  const [errors, setErrors] = useState<Partial<Record<keyof FormState, string>>>({});
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState<SubmittedLead | null>(null);
  const [passUrl, setPassUrl] = useState('');
  const [passNumber, setPassNumber] = useState('');
  const [centerName, setCenterName] = useState('Samyuktha Yoga');

  useEffect(() => {
    const settings = getLocalStorage('samyuktha_settings', null);
    if (settings) {
      const s = typeof settings === 'string' ? JSON.parse(settings) : settings;
      if (s?.centerName) setCenterName(s.centerName);
    }
  }, []);

  useEffect(() => {
    const unsubscribe = onFirebaseUpdate((event) => {
      if (event.key === 'samyuktha_settings' && event.data) {
        const s = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
        if (s?.centerName) setCenterName(s.centerName);
      }
    });
    return unsubscribe;
  }, []);

  const set = (field: keyof FormState, value: string) =>
    setForm(prev => ({ ...prev, [field]: value }));

  const toggleHealth = (option: string) => {
    setForm(prev => {
      const has = prev.healthConditions.includes(option);
      return { ...prev, healthConditions: has ? prev.healthConditions.filter(h => h !== option) : [...prev.healthConditions, option] };
    });
  };

  const validate = (): boolean => {
    const e: Partial<Record<keyof FormState, string>> = {};
    if (!form.firstName.trim()) e.firstName = 'First name is required';
    if (!form.age.trim()) e.age = 'Age is required';
    if (!form.gender) e.gender = 'Please select your gender';
    if (!form.bodyWeight.trim()) e.bodyWeight = 'Body weight is required';
    if (!form.mobile.trim()) e.mobile = 'Mobile number is required';
    if (!form.yogaExperience) e.yogaExperience = 'Please select your experience level';
    if (!form.preferredSlot) e.preferredSlot = 'Please select a time slot';
    if (!form.hasYogaMat) e.hasYogaMat = 'Please let us know about your yoga mat';
    if (!form.trialDate) e.trialDate = 'Please select a trial date';
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate()) return;
    setIsSubmitting(true);

    const bookingId = `TRIAL-${Date.now().toString(36).toUpperCase()}`;
    const generatedPass = `EX${Date.now().toString().slice(-9)}`;

    const fullName = `${form.firstName.trim()} ${form.lastName.trim()}`.trim();
    const slotLabel = TIME_SLOTS.find(s => s.value === form.preferredSlot)?.label || form.preferredSlot;
    const displayDate = form.trialDate
      ? new Date(form.trialDate).toLocaleDateString('en-GB', { day: '2-digit', month: 'short', year: 'numeric' })
      : '';

    const lead = {
      id: Date.now(),
      firstName: form.firstName.trim(),
      lastName: form.lastName.trim(),
      mobile: form.mobile.trim(),
      gender: form.gender,
      age: form.age.trim(),
      bodyWeight: form.bodyWeight.trim(),
      healthCondition0: form.healthConditions[0] || '',
      healthCondition1: form.healthConditions.slice(1).join(', '),
      trialTime: form.preferredSlot,
      yogaExperience: form.yogaExperience,
      trialDate: form.trialDate,
      status: '' as const,
      hasYogaMat: form.hasYogaMat,
      bookingId,
      passNumber: generatedPass,
    };

    try {
      // Build QR payload (verification-friendly)
      const qrPayload = JSON.stringify({
        passNumber: generatedPass,
        center: centerName,
        name: fullName,
        mobile: lead.mobile,
        trialDate: lead.trialDate,
        trialTime: lead.trialTime,
      });
      const qr = await withTimeout(QRCode.toDataURL(qrPayload, {
        width: 320, margin: 1,
        color: { dark: '#b45433', light: '#FFFFFF' },
      }), 5000);

      // Save lead to local storage and sync directly to Supabase database
      const existing = getLocalStorage('samyuktha_leads', []);
      const list = Array.isArray(existing) ? existing : [];
      const updatedList = [{ ...lead, qrCode: qr }, ...list];
      setLocalStorage('samyuktha_leads', updatedList);
      
      // Sync to cloud tables
      syncToFirebase('samyuktha_leads', { ...lead, qrCode: qr }).catch(err => {
        console.warn('Supabase collection sync warning:', err);
      });

      // Direct write to Supabase leads / bookings database
      saveBookingToSupabase({ ...lead, qrCode: qr }).then((res: { success: boolean; table?: string }) => {
        if (res.success) {
          console.log(`[Supabase] Booking successfully recorded in ${res.table}!`);
        }
      }).catch((err: unknown) => {
        console.warn('Direct Supabase save warning:', err);
      });

      window.dispatchEvent(new Event('storage'));

      // Render the premium pass image (includes QR) — failure here won't lose data
      let passImage = '';
      try {
        passImage = await withTimeout(renderPassImage({
          name: fullName,
          passNumber: generatedPass,
          date: displayDate,
          slot: slotLabel,
          qrDataUrl: qr,
          logoUrl: '/brand-logo.png',
        }), 10000);
      } catch (renderErr) {
        console.warn('Pass image render failed, data is still saved:', renderErr);
      }

      setSubmitted({ ...form, id: lead.id, bookingId, qrCode: qr, status: '' });
      setPassUrl(passImage);
      setPassNumber(generatedPass);

      // Smooth scroll to success card so the animation is immediately in view
      setTimeout(() => {
        const formElement = document.querySelector('.bft-form-wrap');
        if (formElement) {
          formElement.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }
      }, 50);

      // Auto-download the pass image
      if (passImage) {
        const a = document.createElement('a');
        a.href = passImage;
        a.download = `Samyuktha-Yoga-Trial-Pass-${generatedPass}.png`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
      }
    } catch (err) {
      console.error('Booking error', err);
    } finally {
      setIsSubmitting(false);
    }
  };

  const downloadPass = () => {
    if (!passUrl) return;
    const a = document.createElement('a');
    a.href = passUrl;
    a.download = `Samyuktha-Yoga-Trial-Pass-${passNumber}.png`;
    a.click();
  };


  return (
    <div className="bft-page">
      {/* ── Hero Banner ── */}
      <div className="bft-hero">
        <div className="bft-hero-glow" />
        <div className="bft-hero-left">
          <div className="bft-eyebrow">
            <Flower2 size={15} />
            Welcome to Samyuktha Yoga
          </div>
          <h1>Begin your journey with a <span className="bft-accent">Free Trial</span></h1>
          <p>
            Step onto the mat, breathe, and discover a calmer, stronger you. Your first
            session is on us — a peaceful introduction to our studio and instructors.
          </p>

          <div className="bft-offer-grid">
            <div className="bft-offer-card">
              <span className="bft-offer-icon">🎯</span>
              <div>
                <strong>Individual Focus</strong>
                <span>Small groups for personalised guidance</span>
              </div>
            </div>
            <div className="bft-offer-card">
              <span className="bft-offer-icon">💰</span>
              <div>
                <strong>Budget-Friendly</strong>
                <span>Affordable rates, no hidden fees</span>
              </div>
            </div>
            <div className="bft-offer-card">
              <span className="bft-offer-icon">🗓️</span>
              <div>
                <strong>Flexible Plans</strong>
                <span>Monthly, quarterly or annual</span>
              </div>
            </div>
          </div>

          <div className="bft-timings">
            <h3>Session Timings (Mon – Fri)</h3>
            {SESSION_TIMINGS.map(t => (
              <div className="bft-timing-row" key={t}>
                <Clock3 size={16} />
                <span>{t}</span>
              </div>
            ))}
          </div>

          <div className="bft-links">
            <a href="https://maps.app.goo.gl/q9KD4NxTDoCFR3Hy8" target="_blank" rel="noopener noreferrer">
              <MapPin size={15} /> Our Centre Location
            </a>
            <a href="https://Samyukthayoga.com" target="_blank" rel="noopener noreferrer">
              <Globe size={15} /> samyukthayoga.com
            </a>
            <a href="https://youtu.be/dRq-m2mmeZ8" target="_blank" rel="noopener noreferrer">
              <Youtube size={15} /> YouTube
            </a>
            <span className="bft-enquiry">
              <PhoneIcon size={15} /> Enquiry: 7 AM – 10:30 AM (Mon–Fri)
            </span>
          </div>
        </div>

        <div className="bft-hero-badge">
          <CalendarDays size={40} />
          <span>Try for <strong>FREE</strong> before purchasing membership</span>
        </div>
      </div>

      {/* ── Main Content ── */}
      <div className="bft-main">
        {/* Left: Form */}
        <div className="bft-form-wrap">
          <div className="bft-form-header">
            <h2>Free Trial Session Booking</h2>
            <p>Fill in your details below. Your entry pass downloads automatically after you submit.</p>
          </div>

          {submitted ? (
            <div className="bft-success" role="alert" aria-live="polite">
              <div className="bft-success-badge-wrap">
                <div className="bft-success-ripple" />
                <div className="bft-success-sparkles" aria-hidden="true">
                  <span className="sparkle s1">✨</span>
                  <span className="sparkle s2">✦</span>
                  <span className="sparkle s3">✨</span>
                  <span className="sparkle s4">✦</span>
                  <span className="sparkle s5">✨</span>
                  <span className="sparkle s6">✦</span>
                </div>
                <div className="bft-success-icon">
                  <svg className="bft-checkmark-svg" viewBox="0 0 52 52" aria-hidden="true">
                    <circle className="bft-checkmark-circle" cx="26" cy="26" r="24" fill="none" />
                    <path className="bft-checkmark-check" fill="none" d="M14.1 27.2l7.1 7.2 16.7-16.8" />
                  </svg>
                </div>
              </div>

              <h3 className="bft-success-title">You're all set, {submitted.firstName}! 🎉</h3>
              <p className="bft-success-desc">Your free trial is confirmed. Your entry pass has been downloaded — show it at the studio.</p>

              <div className="bft-pass-card">
                {passUrl && <img className="bft-pass-img" src={passUrl} alt="Trial Yoga Session Pass" />}
              </div>

              <div className="bft-success-actions">
                <button className="bft-btn-primary" onClick={downloadPass}>
                  <Download size={16} /> Download Pass Again
                </button>
              </div>

              <div className="bft-trust-note">
                <ShieldCheck size={14} />
                Pass No: <strong>{passNumber}</strong> · Saved to Trial Bookings
              </div>
            </div>
          ) : (
            <form className="bft-form" onSubmit={handleSubmit} noValidate>
              <div className="bft-section-label">Personal Information</div>
              <div className="bft-row">
                <div className={`bft-field ${errors.firstName ? 'has-error' : ''}`}>
                  <label>Enter your full name <span className="req-star">*</span></label>
                  <div className="bft-name-row">
                    <div className="bft-name-input">
                      <input
                        id="firstName"
                        type="text"
                        value={form.firstName}
                        onChange={e => set('firstName', e.target.value)}
                        placeholder="First name"
                        autoComplete="given-name"
                      />
                      <span className="bft-sub-label">First Name</span>
                    </div>
                    <div className="bft-name-input">
                      <input
                        id="lastName"
                        type="text"
                        value={form.lastName}
                        onChange={e => set('lastName', e.target.value)}
                        placeholder="Last name"
                        autoComplete="family-name"
                      />
                      <span className="bft-sub-label">Last Name</span>
                    </div>
                  </div>
                  {errors.firstName && <span className="bft-error"><AlertCircle size={13} />{errors.firstName}</span>}
                </div>
              </div>

              <div className="bft-row bft-row-3">
                <div className={`bft-field ${errors.age ? 'has-error' : ''}`}>
                  <label htmlFor="age">Your age <span className="req-star">*</span></label>
                  <input
                    id="age"
                    type="number"
                    min={5}
                    max={100}
                    value={form.age}
                    onChange={e => set('age', e.target.value)}
                    placeholder="e.g. 28"
                  />
                  {errors.age && <span className="bft-error"><AlertCircle size={13} />{errors.age}</span>}
                </div>

                <div className={`bft-field ${errors.bodyWeight ? 'has-error' : ''}`}>
                  <label htmlFor="bodyWeight">Body weight (kg) <span className="req-star">*</span></label>
                  <input
                    id="bodyWeight"
                    type="number"
                    min={20}
                    value={form.bodyWeight}
                    onChange={e => set('bodyWeight', e.target.value)}
                    placeholder="e.g. 65"
                  />
                  {errors.bodyWeight && <span className="bft-error"><AlertCircle size={13} />{errors.bodyWeight}</span>}
                </div>

                <div className={`bft-field ${errors.mobile ? 'has-error' : ''}`}>
                  <label htmlFor="mobile">Mobile Number <span className="req-star">*</span></label>
                  <input
                    id="mobile"
                    type="tel"
                    value={form.mobile}
                    onChange={e => set('mobile', e.target.value)}
                    placeholder="Your mobile number"
                    autoComplete="tel"
                  />
                  {errors.mobile && <span className="bft-error"><AlertCircle size={13} />{errors.mobile}</span>}
                </div>
              </div>

              <div className={`bft-field ${errors.gender ? 'has-error' : ''}`}>
                <label>Gender <span className="req-star">*</span></label>
                <div className="bft-radio-group" role="radiogroup">
                  {['Male', 'Female'].map(g => (
                    <label key={g} className={`bft-radio-card ${form.gender === g ? 'selected' : ''}`}>
                      <input
                        type="radio"
                        name="gender"
                        value={g}
                        checked={form.gender === g}
                        onChange={() => set('gender', g)}
                      />
                      <span>{g}</span>
                    </label>
                  ))}
                </div>
                {errors.gender && <span className="bft-error"><AlertCircle size={13} />{errors.gender}</span>}
              </div>

              <div className={`bft-field ${errors.yogaExperience ? 'has-error' : ''}`}>
                <label>Yoga experience level <span className="req-star">*</span></label>
                <div className="bft-radio-group bft-radio-col" role="radiogroup">
                  {EXPERIENCE_OPTIONS.map(opt => (
                    <label key={opt.value} className={`bft-radio-card ${form.yogaExperience === opt.value ? 'selected' : ''}`}>
                      <input
                        type="radio"
                        name="yogaExperience"
                        value={opt.value}
                        checked={form.yogaExperience === opt.value}
                        onChange={() => set('yogaExperience', opt.value)}
                      />
                      <span>{opt.label}</span>
                    </label>
                  ))}
                </div>
                {errors.yogaExperience && <span className="bft-error"><AlertCircle size={13} />{errors.yogaExperience}</span>}
              </div>

              <div className={`bft-field ${errors.preferredSlot ? 'has-error' : ''}`}>
                <label>Preferred trial session timing <span className="req-star">*</span></label>
                <div className="bft-radio-group bft-radio-col" role="radiogroup">
                  {TIME_SLOTS.map(slot => (
                    <label key={slot.value} className={`bft-radio-card ${form.preferredSlot === slot.value ? 'selected' : ''}`}>
                      <input
                        type="radio"
                        name="preferredSlot"
                        value={slot.value}
                        checked={form.preferredSlot === slot.value}
                        onChange={() => set('preferredSlot', slot.value)}
                      />
                      <span><Clock3 size={14} /> {slot.label}</span>
                    </label>
                  ))}
                </div>
                {errors.preferredSlot && <span className="bft-error"><AlertCircle size={13} />{errors.preferredSlot}</span>}
              </div>

              <div className="bft-field">
                <label>Health considerations or restrictions</label>
                <p className="bft-hint">Select all that apply (optional)</p>
                <div className="bft-checkbox-grid" role="group">
                  {HEALTH_OPTIONS.map(opt => (
                    <label key={opt} className={`bft-checkbox-card ${form.healthConditions.includes(opt) ? 'selected' : ''}`}>
                      <input
                        type="checkbox"
                        checked={form.healthConditions.includes(opt)}
                        onChange={() => toggleHealth(opt)}
                      />
                      <span>{opt}</span>
                    </label>
                  ))}
                </div>
              </div>

              <div className={`bft-field ${errors.hasYogaMat ? 'has-error' : ''}`}>
                <label>Do you have a Yoga Mat? <span className="req-star">*</span></label>
                <p className="bft-hint">If no, we will provide a mat for temporary use</p>
                <div className="bft-radio-group" role="radiogroup">
                  {[
                    { value: 'Yes I have yoga mat', label: 'Yes, I have a yoga mat' },
                    { value: 'No i dont have', label: "No, I don't have one" },
                  ].map(opt => (
                    <label key={opt.value} className={`bft-radio-card ${form.hasYogaMat === opt.value ? 'selected' : ''}`}>
                      <input
                        type="radio"
                        name="hasYogaMat"
                        value={opt.value}
                        checked={form.hasYogaMat === opt.value}
                        onChange={() => set('hasYogaMat', opt.value)}
                      />
                      <span>{opt.label}</span>
                    </label>
                  ))}
                </div>
                {errors.hasYogaMat && <span className="bft-error"><AlertCircle size={13} />{errors.hasYogaMat}</span>}
              </div>

              <div className={`bft-field ${errors.trialDate ? 'has-error' : ''}`}>
                <label htmlFor="trialDate">Preferred Trial Session date <span className="req-star">*</span></label>
                <p className="bft-hint">Weekdays only (Monday – Friday)</p>
                <input
                  id="trialDate"
                  type="date"
                  value={form.trialDate}
                  min={defaultDate}
                  onChange={e => {
                    const d = new Date(e.target.value);
                    const day = d.getDay();
                    if (day === 0 || day === 6) {
                      setErrors(prev => ({ ...prev, trialDate: 'Please select a weekday (Monday – Friday)' }));
                      return;
                    }
                    setErrors(prev => { const { trialDate: _, ...rest } = prev; return rest; });
                    set('trialDate', e.target.value);
                  }}
                />
                {errors.trialDate && <span className="bft-error"><AlertCircle size={13} />{errors.trialDate}</span>}
              </div>

              <button id="submit-booking-btn" className="bft-submit-btn" type="submit" disabled={isSubmitting}>
                {isSubmitting ? (
                  <><span className="bft-spinner" /> Securing your pass…</>
                ) : (
                  <><Sparkles size={18} /> Submit &amp; Get Free Trial Pass</>
                )}
              </button>
            </form>
          )}
        </div>

        {/* Right: Preview Panel */}
        <div className="bft-preview-panel">
          <div className="bft-preview-header">
            <UserRound size={24} />
            <div>
              <h3>Your booking preview</h3>
              <p>Live summary of your details</p>
            </div>
          </div>

          <div className="bft-preview-body">
            {form.firstName || form.lastName ? (
              <div className="bft-preview-name">
                {form.firstName} {form.lastName}
              </div>
            ) : (
              <div className="bft-preview-placeholder">Name will appear here</div>
            )}

            <div className="bft-preview-chips">
              {form.gender && <span className="chip chip-gender">{form.gender}</span>}
              {form.age && <span className="chip chip-age">Age {form.age}</span>}
              {form.bodyWeight && <span className="chip chip-weight">{form.bodyWeight} kg</span>}
              {form.mobile && <span className="chip chip-mobile">{form.mobile}</span>}
            </div>

            {form.yogaExperience && (
              <div className="bft-preview-row">
                <label>Experience</label>
                <span>{EXPERIENCE_OPTIONS.find(o => o.value === form.yogaExperience)?.label || form.yogaExperience}</span>
              </div>
            )}
            {form.preferredSlot && (
              <div className="bft-preview-row">
                <label>Time Slot</label>
                <span><Clock3 size={13} /> {TIME_SLOTS.find(s => s.value === form.preferredSlot)?.label}</span>
              </div>
            )}
            {form.trialDate && (
              <div className="bft-preview-row">
                <label>Trial Date</label>
                <span><CalendarDays size={13} /> {form.trialDate}</span>
              </div>
            )}
            {form.hasYogaMat && (
              <div className="bft-preview-row">
                <label>Yoga Mat</label>
                <span>{form.hasYogaMat === 'Yes I have yoga mat' ? '✅ Has mat' : '❌ Needs mat'}</span>
              </div>
            )}
            {form.healthConditions.length > 0 && (
              <div className="bft-preview-health">
                <label>Health Considerations</label>
                <div className="bft-preview-tags">
                  {form.healthConditions.map(h => <span key={h} className="health-tag">{h}</span>)}
                </div>
              </div>
            )}
          </div>

          <div className="bft-preview-footer">
            <div><CheckCircle2 size={15} /> Booking saved in Trial Bookings list</div>
            <div><Download size={15} /> Entry pass downloads automatically</div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default BookFreeTrial;
