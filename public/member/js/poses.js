/* Samyuktha Yoga Members PWA — Catmull-Rom Yoga Posture Art + Exact Breathing Visualizer Canvas */
(function (root) {
  'use strict';

  const M = root.SamyukthaModels;

  function vec(deg, len) {
    const r = (deg * Math.PI) / 180;
    return { x: Math.cos(r) * len, y: Math.sin(r) * len };
  }

  function lerpV(a, b, t) {
    return { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t };
  }

  function extendV(a, b, d) {
    const dx = b.x - a.x;
    const dy = b.y - a.y;
    const l = Math.hypot(dx, dy) || 1;
    return { x: b.x + (dx / l) * d, y: b.y + (dy / l) * d };
  }

  const POSE_GEO_CACHE = {};
  function getPoseGeometry(poseId) {
    if (POSE_GEO_CACHE[poseId]) return POSE_GEO_CACHE[poseId];
    const p = M.YOGA_POSES[poseId] || M.YOGA_POSES.mountain;
    const half = 23.5 / 2;
    const pelvis = { x: 0, y: 0 };
    const vL = vec(p.tl, half);
    const mid = { x: pelvis.x + vL.x, y: pelvis.y + vL.y };
    const vU = vec(p.tu, half);
    const neck = { x: mid.x + vU.x, y: mid.y + vU.y };
    const dl = Math.hypot(neck.x, neck.y) || 1;
    const perp = { x: -neck.y / dl, y: neck.x / dl };
    const vH = vec(p.hd, 9.6);
    const head = { x: neck.x + vH.x, y: neck.y + vH.y };

    const arms = p.arms.map((a, i) => {
      const s = i === 0 ? 1 : -1;
      const off = p.front ? 7 : 0;
      const sh = { x: neck.x + perp.x * off * s, y: neck.y + perp.y * off * s };
      const vUA = vec(a[0], 12);
      const el = { x: sh.x + vUA.x, y: sh.y + vUA.y };
      const vFA = vec(a[1], 11);
      const wr = { x: el.x + vFA.x, y: el.y + vFA.y };
      return [sh, el, wr];
    });

    const legs = p.legs.map((l, i) => {
      const s = i === 0 ? 1 : -1;
      const off = p.front ? 4.5 : 0;
      const hip = { x: perp.x * off * s, y: perp.y * off * s };
      const vTh = vec(l[0], 19);
      const kn = { x: hip.x + vTh.x, y: hip.y + vTh.y };
      const vSh = vec(l[1], 18);
      const an = { x: kn.x + vSh.x, y: kn.y + vSh.y };
      const vFt = vec(l[2], 6);
      const toe = { x: an.x + vFt.x, y: an.y + vFt.y };
      return [hip, kn, an, toe];
    });

    let x0 = Infinity, x1 = -Infinity, y0 = Infinity, y1 = -Infinity;
    function inc(v) {
      if (v.x < x0) x0 = v.x;
      if (v.x > x1) x1 = v.x;
      if (v.y < y0) y0 = v.y;
      if (v.y > y1) y1 = v.y;
    }
    inc(head); inc(neck); inc(mid); inc(pelvis);
    arms.forEach((arr) => arr.forEach(inc));
    legs.forEach((arr) => arr.forEach(inc));
    y0 = Math.min(y0, head.y - 10.5);
    y1 += 3;
    x0 -= p.front ? 6 : 5;
    x1 += p.front ? 6 : 5;
    const res = { p, head, neck, mid, pelvis, arms, legs, x0, y0, x1, y1 };
    POSE_GEO_CACHE[poseId] = res;
    return res;
  }

  function drawRibbon(ctx, pts, radii, capStart = 1, capEnd = 1) {
    const n = pts.length;
    if (n < 2) return;
    const left = [];
    const right = [];
    let last = { x: 0, y: -1 };

    for (let i = 0; i < n; i++) {
      let a, b;
      if (i === 0) {
        const dx = pts[1].x - pts[0].x, dy = pts[1].y - pts[0].y, l = Math.hypot(dx, dy) || 1;
        a = { x: -dy / l, y: dx / l }; b = a;
      } else if (i === n - 1) {
        const dx = pts[n - 1].x - pts[n - 2].x, dy = pts[n - 1].y - pts[n - 2].y, l = Math.hypot(dx, dy) || 1;
        a = { x: -dy / l, y: dx / l }; b = a;
      } else {
        const dx1 = pts[i].x - pts[i - 1].x, dy1 = pts[i].y - pts[i - 1].y, l1 = Math.hypot(dx1, dy1) || 1;
        const dx2 = pts[i + 1].x - pts[i].x, dy2 = pts[i + 1].y - pts[i].y, l2 = Math.hypot(dx2, dy2) || 1;
        a = { x: -dy1 / l1, y: dx1 / l1 };
        b = { x: -dy2 / l2, y: dx2 / l2 };
      }
      const aa = a || last;
      const bb = b || aa;
      last = bb;
      const mx = aa.x + bb.x, my = aa.y + bb.y;
      const md = Math.hypot(mx, my);
      const m = md < 1e-5 ? aa : { x: mx / md, y: my / md };
      const cs = Math.max(0.62, m.x * aa.x + m.y * aa.y);
      const o = radii[i] / cs;
      left.push({ x: pts[i].x + m.x * o, y: pts[i].y + m.y * o });
      right.push({ x: pts[i].x - m.x * o, y: pts[i].y - m.y * o });
    }

    ctx.beginPath();
    ctx.moveTo(left[0].x, left[0].y);
    for (let i = 0; i < left.length - 1; i++) {
      const p0 = left[Math.max(0, i - 1)], p1 = left[i], p2 = left[i + 1], p3 = left[Math.min(left.length - 1, i + 2)];
      ctx.bezierCurveTo(p1.x + (p2.x - p0.x) / 6, p1.y + (p2.y - p0.y) / 6, p2.x - (p3.x - p1.x) / 6, p2.y - (p3.y - p1.y) / 6, p2.x, p2.y);
    }
    const dEnd = { x: pts[n - 1].x - pts[n - 2].x, y: pts[n - 1].y - pts[n - 2].y };
    const lEnd = Math.hypot(dEnd.x, dEnd.y) || 1;
    ctx.quadraticCurveTo(pts[n - 1].x + (dEnd.x / lEnd) * (2 * radii[n - 1] * capEnd), pts[n - 1].y + (dEnd.y / lEnd) * (2 * radii[n - 1] * capEnd), right[n - 1].x, right[n - 1].y);

    for (let i = right.length - 1; i > 0; i--) {
      const p0 = right[Math.min(right.length - 1, i + 1)], p1 = right[i], p2 = right[i - 1], p3 = right[Math.max(0, i - 2)];
      ctx.bezierCurveTo(p1.x + (p2.x - p0.x) / 6, p1.y + (p2.y - p0.y) / 6, p2.x - (p3.x - p1.x) / 6, p2.y - (p3.y - p1.y) / 6, p2.x, p2.y);
    }
    const dStart = { x: pts[0].x - pts[1].x, y: pts[0].y - pts[1].y };
    const lStart = Math.hypot(dStart.x, dStart.y) || 1;
    ctx.quadraticCurveTo(pts[0].x + (dStart.x / lStart) * (2 * radii[0] * capStart), pts[0].y + (dStart.y / lStart) * (2 * radii[0] * capStart), left[0].x, left[0].y);
    ctx.closePath();
    ctx.fill();
    ctx.stroke();
  }

  function drawSparkle(ctx, cx, cy, r, color) {
    ctx.save();
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.moveTo(cx, cy - r);
    ctx.quadraticCurveTo(cx, cy, cx + r, cy);
    ctx.quadraticCurveTo(cx, cy, cx, cy + r);
    ctx.quadraticCurveTo(cx, cy, cx - r, cy);
    ctx.quadraticCurveTo(cx, cy, cx, cy - r);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
  }

  function drawRarityExtras(ctx, rarityId, locked, u) {
    const rank = rarityId === 'LEGENDARY' ? 3 : (rarityId === 'EPIC' ? 2 : (rarityId === 'RARE' ? 1 : 0));
    const ring = locked ? 'rgba(255,255,255,0.18)' : 'rgba(255,248,234,0.70)';
    const star = locked ? 'rgba(255,255,255,0.18)' : '#FFF3C4';
    const cx = 60 * u;
    const cy = 54 * u;

    if (rank >= 1) {
      ctx.save();
      ctx.strokeStyle = ring;
      ctx.lineWidth = 0.7 * u;
      ctx.setLineDash([1.6 * u, 3.5 * u]);
      ctx.beginPath();
      ctx.arc(cx, cy, 52 * u, 0, Math.PI * 2);
      ctx.stroke();
      ctx.restore();
    }
    if (rank >= 2) {
      drawSparkle(ctx, 16 * u, 28 * u, 4.5 * u, star);
      drawSparkle(ctx, 104 * u, 76 * u, 3.4 * u, star);
      drawSparkle(ctx, 100 * u, 20 * u, 2.6 * u, star);
    }
    if (rank >= 3) {
      drawSparkle(ctx, 22 * u, 88 * u, 3.2 * u, star);
      drawSparkle(ctx, 60 * u, 6 * u, 3.6 * u, star);
      ctx.save();
      ctx.strokeStyle = ring;
      ctx.lineWidth = 0.95 * u;
      ctx.beginPath();
      ctx.arc(cx, cy, 56 * u, 0, Math.PI * 2);
      ctx.stroke();
      ctx.restore();
    }
  }

  function drawNamasteEmblem(ctx, cx, cy, scale, rgbTint, locked) {
    const s = scale;
    const fillAlpha = locked ? 0.22 : 0.28;
    const lineAlpha = locked ? 0.94 : 1.0;
    const strokeW = Math.max(1.1, 1.55 * s);
    const detailW = Math.max(0.8, 1.05 * s);
    const rayAlpha = locked ? 0.45 : 0.70;

    ctx.save();
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    // Three subtle radiance rays above the fingertips
    ctx.strokeStyle = `rgba(${rgbTint}, ${rayAlpha})`;
    ctx.lineWidth = detailW;
    ctx.beginPath();
    ctx.moveTo(cx, cy - 22.0 * s); ctx.lineTo(cx, cy - 25.8 * s);
    ctx.moveTo(cx - 5.2 * s, cy - 20.6 * s); ctx.lineTo(cx - 7.6 * s, cy - 23.8 * s);
    ctx.moveTo(cx + 5.2 * s, cy - 20.6 * s); ctx.lineTo(cx + 7.6 * s, cy - 23.8 * s);
    ctx.stroke();

    for (const sign of [-1, 1]) {
      ctx.beginPath();
      ctx.moveTo(cx, cy - 17.8 * s);
      ctx.bezierCurveTo(cx + sign * 2.6 * s, cy - 17.6 * s, cx + sign * 4.8 * s, cy - 12.2 * s, cx + sign * 7.2 * s, cy - 5.2 * s);
      ctx.bezierCurveTo(cx + sign * 10.2 * s, cy + 2.4 * s, cx + sign * 12.4 * s, cy + 7.4 * s, cx + sign * 11.4 * s, cy + 11.8 * s);
      ctx.bezierCurveTo(cx + sign * 10.6 * s, cy + 14.8 * s, cx + sign * 7.8 * s, cy + 16.0 * s, cx + sign * 4.6 * s, cy + 14.8 * s);
      ctx.quadraticCurveTo(cx + sign * 1.8 * s, cy + 13.6 * s, cx, cy + 11.6 * s);
      ctx.closePath();
      ctx.fillStyle = `rgba(${rgbTint}, ${fillAlpha})`;
      ctx.fill();
      ctx.strokeStyle = `rgba(${rgbTint}, ${lineAlpha})`;
      ctx.lineWidth = strokeW;
      ctx.stroke();

      // Inner thumb contour
      ctx.beginPath();
      ctx.moveTo(cx + sign * 1.1 * s, cy - 3.6 * s);
      ctx.bezierCurveTo(cx + sign * 3.8 * s, cy - 1.2 * s, cx + sign * 4.8 * s, cy + 3.8 * s, cx + sign * 3.2 * s, cy + 8.4 * s);
      ctx.strokeStyle = `rgba(${rgbTint}, ${(lineAlpha * 0.75).toFixed(2)})`;
      ctx.lineWidth = detailW;
      ctx.stroke();

      // Sleeve cuff
      ctx.beginPath();
      ctx.moveTo(cx + sign * 5.2 * s, cy + 15.0 * s);
      ctx.lineTo(cx + sign * 8.6 * s, cy + 20.6 * s);
      ctx.lineTo(cx + sign * 15.4 * s, cy + 16.2 * s);
      ctx.lineTo(cx + sign * 11.2 * s, cy + 11.6 * s);
      ctx.closePath();
      ctx.fillStyle = `rgba(${rgbTint}, ${(fillAlpha * 1.25).toFixed(2)})`;
      ctx.fill();
      ctx.strokeStyle = `rgba(${rgbTint}, ${lineAlpha})`;
      ctx.lineWidth = strokeW;
      ctx.stroke();
    }

    // Center seam
    ctx.beginPath();
    ctx.moveTo(cx, cy - 17.6 * s);
    ctx.lineTo(cx, cy + 11.6 * s);
    ctx.strokeStyle = `rgba(${rgbTint}, ${lineAlpha})`;
    ctx.lineWidth = detailW;
    ctx.stroke();
    ctx.restore();
  }

  function renderPoseOnCanvas(canvas, poseId, palette, flip, unlocked, isReady, rarityId) {
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    ctx.clearRect(0, 0, w, h);

    const u = Math.min(w / 120, h / 112);
    const cx = 60 * u;
    const cy = 54 * u;

    if (!unlocked) {
      const rgbTint = isReady ? '255, 232, 163' : '158, 149, 140';
      const glowRad = ctx.createRadialGradient(cx, 51 * u, 0, cx, 51 * u, 56 * u);
      glowRad.addColorStop(0, isReady ? 'rgba(197, 163, 103, 0.38)' : 'rgba(90, 82, 74, 0.45)');
      glowRad.addColorStop(1, 'transparent');
      ctx.fillStyle = glowRad;
      ctx.beginPath(); ctx.arc(cx, cy, 56 * u, 0, Math.PI * 2); ctx.fill();

      drawRarityExtras(ctx, rarityId || 'COMMON', true, u);

      const darkRad = ctx.createRadialGradient(cx, cy, 0, cx, cy, 46 * u);
      darkRad.addColorStop(0, isReady ? '#3A2E1E' : '#28221D');
      darkRad.addColorStop(1, '#14110E');
      ctx.fillStyle = darkRad;
      ctx.beginPath(); ctx.arc(cx, cy, 45 * u, 0, Math.PI * 2); ctx.fill();

      ctx.strokeStyle = `rgba(${rgbTint}, ${isReady ? 0.78 : 0.55})`;
      ctx.lineWidth = 1.45 * u;
      ctx.beginPath(); ctx.arc(cx, cy, 45 * u, 0, Math.PI * 2); ctx.stroke();

      drawNamasteEmblem(ctx, cx, cy + 1.2 * u, 1.04 * u, rgbTint, !isReady);
      return;
    }

    const glowRad = ctx.createRadialGradient(cx, 51 * u, 0, cx, 51 * u, 56 * u);
    glowRad.addColorStop(0, palette.glow);
    glowRad.addColorStop(0.55, 'rgba(233, 216, 180, 0.40)');
    glowRad.addColorStop(1, 'transparent');
    ctx.fillStyle = glowRad;
    ctx.beginPath(); ctx.arc(cx, cy, 56 * u, 0, Math.PI * 2); ctx.fill();

    drawRarityExtras(ctx, rarityId || 'COMMON', false, u);

    // 16 sacred geometry mandala rays
    ctx.save();
    ctx.strokeStyle = 'rgba(229, 200, 135, 0.55)';
    ctx.lineWidth = 0.75 * u;
    ctx.lineCap = 'round';
    for (let i = 0; i < 16; i++) {
      const ang = i * ((Math.PI * 2) / 16);
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(ang) * 44.5 * u, cy + Math.sin(ang) * 44.5 * u);
      ctx.lineTo(cx + Math.cos(ang) * 49 * u, cy + Math.sin(ang) * 49 * u);
      ctx.stroke();
    }
    ctx.restore();

    // Triple-tone warm parchment medallion
    const paperRad = ctx.createRadialGradient(52 * u, 40 * u, 0, cx, cy, 65 * u);
    paperRad.addColorStop(0, '#FFFDF8');
    paperRad.addColorStop(0.7, '#F3E7D0');
    paperRad.addColorStop(1, '#E8D5B5');
    ctx.fillStyle = paperRad;
    ctx.beginPath(); ctx.arc(cx, cy, 45 * u, 0, Math.PI * 2); ctx.fill();

    // 24k Gold Beveled Rim
    const goldGrad = ctx.createLinearGradient(cx - 45 * u, cy - 45 * u, cx + 45 * u, cy + 45 * u);
    goldGrad.addColorStop(0, '#FFF1C6');
    goldGrad.addColorStop(0.4, '#E5C887');
    goldGrad.addColorStop(0.7, '#9A7B3E');
    goldGrad.addColorStop(1, '#FFF1C6');
    ctx.strokeStyle = goldGrad;
    ctx.lineWidth = 1.5 * u;
    ctx.beginPath(); ctx.arc(cx, cy, 45 * u, 0, Math.PI * 2); ctx.stroke();

    // Inner dashed filigree ring
    ctx.save();
    ctx.strokeStyle = 'rgba(229, 200, 135, 0.75)';
    ctx.lineWidth = 0.65 * u;
    ctx.setLineDash([1.4 * u, 2.6 * u]);
    ctx.beginPath(); ctx.arc(cx, cy, 41.5 * u, 0, Math.PI * 2); ctx.stroke();
    ctx.restore();

    // Grounding baseline & diamond accent
    const baseGrad = ctx.createLinearGradient(34 * u, 85.5 * u, 86 * u, 85.5 * u);
    baseGrad.addColorStop(0, 'transparent');
    baseGrad.addColorStop(0.25, 'rgba(58, 29, 18, 0.35)');
    baseGrad.addColorStop(0.75, 'rgba(58, 29, 18, 0.35)');
    baseGrad.addColorStop(1, 'transparent');
    ctx.strokeStyle = baseGrad;
    ctx.lineWidth = 0.9 * u;
    ctx.beginPath();
    ctx.moveTo(34 * u, 85.5 * u);
    ctx.lineTo(86 * u, 85.5 * u);
    ctx.stroke();

    ctx.fillStyle = 'rgba(154, 123, 62, 0.70)';
    ctx.beginPath();
    ctx.moveTo(cx, 83.9 * u);
    ctx.lineTo(cx + 1.6 * u, 85.5 * u);
    ctx.lineTo(cx, 87.1 * u);
    ctx.lineTo(cx - 1.6 * u, 85.5 * u);
    ctx.closePath();
    ctx.fill();

    // Yoga Figure with leggings cuffs, sports top, profile nose & hairline
    const g = getPoseGeometry(poseId);
    const gw = g.x1 - g.x0;
    const gh = g.y1 - g.y0;
    const maxW = 68 * u, maxH = 68 * u;
    const sc = Math.min(Math.min(maxW / gw, maxH / gh), maxW / 26);
    const fx = flip ? -1 : 1;
    const tx = cx - ((g.x0 + g.x1) / 2) * sc * fx;
    const ty = 85 * u - g.y1 * sc;

    function tf(v) { return { x: v.x * sc * fx + tx, y: v.y * sc + ty }; }
    function ts(val) { return val * sc; }

    ctx.fillStyle = '#FFFDF8';
    ctx.strokeStyle = palette.ink;
    ctx.lineWidth = 1.15 * u;
    const detailW = 1.15 * u * 0.72;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    const fr = g.p.front;
    const legRad = fr ? [ts(4.2), ts(3.0), ts(1.95)] : [ts(4.5), ts(3.1), ts(1.95)];

    function drawLeg(lg) {
      const hip = tf(lg[0]), kn = tf(lg[1]), an = tf(lg[2]), toe = tf(lg[3]);
      const heel = extendV(toe, an, ts(1.1));
      ctx.lineWidth = 1.15 * u;
      drawRibbon(ctx, [heel, toe], [ts(1.9), ts(1.05)]);
      drawRibbon(ctx, [hip, kn, an], legRad);
      // Leggings cuff
      const cp = lerpV(kn, an, 0.8);
      const dx = an.x - kn.x, dy = an.y - kn.y, l = Math.hypot(dx, dy) || 1;
      const dir = { x: -dy / l, y: dx / l };
      const rr = ts(2.35);
      ctx.save();
      ctx.lineWidth = detailW;
      ctx.beginPath();
      ctx.moveTo(cp.x + dir.x * rr, cp.y + dir.y * rr);
      ctx.lineTo(cp.x - dir.x * rr, cp.y - dir.y * rr);
      ctx.stroke();
      ctx.restore();
    }

    function drawArm(ar) {
      const sh = tf(ar[0]), el = tf(ar[1]), wr = tf(ar[2]);
      const hand = extendV(el, wr, ts(3.3));
      ctx.lineWidth = 1.15 * u;
      drawRibbon(ctx, [sh, el, wr, hand], [ts(2.5), ts(2.0), ts(1.5), ts(1.1)]);
    }

    drawLeg(g.legs[1]);
    drawLeg(g.legs[0]);
    drawArm(g.arms[1]);

    // Neck & torso
    const neck = tf(g.neck);
    const pel = tf({ x: 0, y: 0 });
    const headCenter = tf(g.head);
    ctx.lineWidth = 1.15 * u;
    drawRibbon(ctx, [neck, headCenter], [ts(1.75), ts(1.55)]);

    const trRaw = fr ? [5.7, 3.9, 5.1] : [4.1, 3.3, 4.6];
    drawRibbon(ctx, [neck, lerpV(pel, neck, 0.5), pel], trRaw.map(ts), 0.3, 0.85);

    // Sports top & waistband lines
    const axDx = neck.x - pel.x, axDy = neck.y - pel.y;
    const axLen = Math.hypot(axDx, axDy) || 1;
    const axU = { x: axDx / axLen, y: axDy / axLen };
    const axN = { x: -axDy / axLen, y: axDx / axLen };
    const at = (t) => lerpV(pel, neck, t);
    const rAt = (t) => ts(t < 0.5 ? trRaw[2] + (trRaw[1] - trRaw[2]) * (t / 0.5) : trRaw[1] + (trRaw[0] - trRaw[1]) * ((t - 0.5) / 0.5));
    const drawAcross = (t, k, bow) => {
      const c = at(t);
      const r = rAt(t) * k;
      const a = { x: c.x + axN.x * r, y: c.y + axN.y * r };
      const b = { x: c.x - axN.x * r, y: c.y - axN.y * r };
      const ctl = { x: c.x - axU.x * ts(bow), y: c.y - axU.y * ts(bow) };
      ctx.save();
      ctx.lineWidth = detailW;
      ctx.beginPath();
      ctx.moveTo(a.x, a.y);
      ctx.quadraticCurveTo(ctl.x, ctl.y, b.x, b.y);
      ctx.stroke();
      ctx.restore();
    };
    drawAcross(0.31, 0.97, 1.3);
    drawAcross(0.62, 0.95, 1.5);
    if (fr) {
      const top = at(0.97), bot = at(0.64), rBot = rAt(0.64) * 0.6;
      ctx.save();
      ctx.lineWidth = detailW;
      for (const sign of [-1, 1]) {
        const a = { x: top.x + axN.x * ts(2.0) * sign, y: top.y + axN.y * ts(2.0) * sign };
        const b = { x: bot.x + axN.x * rBot * sign, y: bot.y + axN.y * rBot * sign };
        ctx.beginPath(); ctx.moveTo(a.x, a.y); ctx.lineTo(b.x, b.y); ctx.stroke();
      }
      const nv = at(0.2);
      ctx.fillStyle = palette.ink;
      ctx.beginPath(); ctx.arc(nv.x, nv.y, ts(0.38), 0, Math.PI * 2); ctx.fill();
      ctx.restore();
    }

    drawArm(g.arms[0]);

    // Head, bun, profile nose & hairline
    const cv = { x: headCenter.x - neck.x, y: headCenter.y - neck.y };
    const crownAng = Math.atan2(cv.y, cv.x);
    const rx = ts(3.7), ry = ts(4.7);
    const rotRad = crownAng + Math.PI / 2;
    const face = flip ? -1 : 1;
    const bunAng = fr ? crownAng : crownAng - face * (28 * Math.PI / 180);
    const bunX = headCenter.x + Math.cos(bunAng) * (ry + ts(0.5));
    const bunY = headCenter.y + Math.sin(bunAng) * (ry + ts(0.5));

    ctx.lineWidth = 1.15 * u;
    ctx.fillStyle = '#FFFDF8';
    ctx.beginPath(); ctx.arc(bunX, bunY, ts(2.15), 0, Math.PI * 2); ctx.fill(); ctx.stroke();

    ctx.save();
    ctx.translate(headCenter.x, headCenter.y);
    ctx.rotate(rotRad);
    if (!fr) {
      const noseX = face * rx * 0.98, noseY = -ry * 0.08;
      ctx.beginPath(); ctx.arc(noseX, noseY, ts(0.95), 0, Math.PI * 2); ctx.fill(); ctx.stroke();
    }
    ctx.beginPath();
    ctx.ellipse(0, 0, rx, ry, 0, 0, Math.PI * 2);
    ctx.fill(); ctx.stroke();

    ctx.lineWidth = detailW;
    ctx.beginPath();
    if (fr) {
      ctx.moveTo(-rx * 0.97, -ry * 0.02);
      ctx.quadraticCurveTo(0, -ry * 0.78, rx * 0.97, -ry * 0.02);
    } else {
      ctx.moveTo(face * rx * 0.72, -ry * 0.78);
      ctx.quadraticCurveTo(face * rx * 0.05, -ry * 0.3, -face * rx * 0.96, ry * 0.12);
    }
    ctx.stroke();
    ctx.restore();
  }

  /* ---------- Exact Breathing Visualizer Canvas (BreathingVisualizerCanvas.kt 560x500) ---------- */
  const VB_W = 560;
  const VB_H = 500;
  const LEFT_LUNG_SVG = 'M 266 204 C 265 177, 234 171, 207 183 C 172 201, 140 257, 136 326 C 133 362, 147 380, 176 382 C 213 384, 246 378, 263 372 C 271 368, 271 348, 267 312 C 264 277, 268 237, 266 204 Z';
  const RIGHT_LUNG_SVG = 'M 294 204 C 295 177, 326 171, 353 183 C 388 201, 420 257, 424 326 C 427 362, 413 380, 384 382 C 347 384, 314 378, 297 372 C 289 368, 289 348, 293 312 C 296 277, 292 237, 294 204 Z';
  const TRACHEA_SVG = 'M 270 124 L 270 176 Q 270 186 256 196 L 245 204 L 252 213 L 269 200 Q 280 191 291 200 L 308 213 L 315 204 L 304 196 Q 290 186 290 176 L 290 124 Z';
  const BRONCHI_SVG = [
    'M 248 208 Q 230 220 212 246',
    'M 234 218 Q 214 216 196 226',
    'M 230 226 Q 232 250 224 272',
    'M 312 208 Q 330 220 348 246',
    'M 326 218 Q 346 216 364 226',
    'M 330 226 Q 328 250 336 272'
  ];
  const TRACHEAL_RINGS_Y = [132, 140, 148, 156, 164, 172];

  let cachedPath2D = null;
  function getLungPath2D() {
    if (cachedPath2D) return cachedPath2D;
    if (typeof Path2D === 'function') {
      cachedPath2D = {
        left: new Path2D(LEFT_LUNG_SVG),
        right: new Path2D(RIGHT_LUNG_SVG),
        trachea: new Path2D(TRACHEA_SVG),
        bronchi: BRONCHI_SVG.map((d) => new Path2D(d))
      };
    }
    return cachedPath2D;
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
      if (hex.length === 8) {
        const a = (parseInt(hex.slice(0, 2), 16) / 255) * alpha;
        const r = parseInt(hex.slice(2, 4), 16);
        const g = parseInt(hex.slice(4, 6), 16);
        const b = parseInt(hex.slice(6, 8), 16);
        return `rgba(${r},${g},${b},${a.toFixed(3)})`;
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

  function renderBreathingVisualizer(canvas, opts) {
    if (!canvas) return;
    const cssW = canvas.clientWidth || 560;
    const dpr = Math.min(3, root.devicePixelRatio || 1);
    const targetW = Math.max(280, Math.round(cssW * dpr));
    const targetH = Math.round(targetW * (VB_H / VB_W));
    if (Math.abs(canvas.width - targetW) > 2 || Math.abs(canvas.height - targetH) > 2) {
      canvas.width = targetW;
      canvas.height = targetH;
    }

    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;
    if (w <= 0 || h <= 0) return;

    ctx.clearRect(0, 0, w, h);

    const {
      exercise,
      cadence,
      progressive = { enabled: false },
      theme = exercise.theme,
      elapsedMs = 0,
      isRunning = false,
      isCompleted = false,
      hideProgress = false
    } = opts;

    const sx = w / VB_W;
    const sy = h / VB_H;
    const elapsedSec = Math.max(0, elapsedMs) / 1000.0;
    const isSips = exercise.patternType === 'TRIPLE_SIPS';
    const isDouble = exercise.patternType === 'DOUBLE_BREATH';

    const basePhases = M.BreathMath.getActivePhases(cadence);
    const baseCycleSec = isDouble ? 9.5 : (isSips ? 9.0 : Math.max(2, basePhases.reduce((s, p) => s + p.durationSec, 0)));
    const windowSec = Math.max(12.0, Math.min(28.0, baseCycleSec * (progressive?.enabled ? 1.35 : 1.18)));
    const halfWin = windowSec / 2.0;
    const samples = (isSips || isDouble || progressive?.enabled) ? 84 : 56;
    const waveLeft = 32;
    const waveRight = 528;
    const cx = 280;
    const halfSpan = cx - waveLeft;
    const waveTop = 32;
    const waveBot = 142;
    const waveAmp = waveBot - waveTop;
    const lungTopY = 188;

    // 1. Translucent wave band + top dashed & bottom solid hairlines
    ctx.save();
    ctx.fillStyle = theme.waveBandFill;
    ctx.beginPath();
    if (ctx.roundRect) {
      ctx.roundRect(16 * sx, 12 * sy, 528 * sx, 148 * sy, 16 * sx);
    } else {
      ctx.rect(16 * sx, 12 * sy, 528 * sx, 148 * sy);
    }
    ctx.fill();

    ctx.strokeStyle = 'rgba(255,255,255,0.06)';
    ctx.lineWidth = 1.2 * sy;
    ctx.setLineDash([3 * sx, 6 * sx]);
    ctx.beginPath();
    ctx.moveTo(waveLeft * sx, waveTop * sy);
    ctx.lineTo(waveRight * sx, waveTop * sy);
    ctx.stroke();

    ctx.setLineDash([]);
    ctx.strokeStyle = 'rgba(255,255,255,0.08)';
    ctx.beginPath();
    ctx.moveTo(waveLeft * sx, waveBot * sy);
    ctx.lineTo(waveRight * sx, waveBot * sy);
    ctx.stroke();
    ctx.restore();

    // 2. Past & Future Wave Paths
    const pastPts = [];
    const futurePts = [];
    for (let i = 0; i <= samples; i++) {
      const r = i / samples;
      const xP = (waveLeft + r * halfSpan) * sx;
      const tP = elapsedSec - halfWin + r * halfWin;
      const yP = (waveBot - M.BreathMath.getWaveLevelAtTime(tP, cadence, isSips, isDouble, progressive) * waveAmp) * sy;
      pastPts.push([xP, yP]);

      const xF = (cx + r * halfSpan) * sx;
      const tF = elapsedSec + r * halfWin;
      const yF = (waveBot - M.BreathMath.getWaveLevelAtTime(tF, cadence, isSips, isDouble, progressive) * waveAmp) * sy;
      futurePts.push([xF, yF]);
    }

    // Future stroke
    ctx.save();
    ctx.strokeStyle = theme.waveFutureStroke;
    ctx.lineWidth = 2.0 * sx;
    ctx.lineCap = 'round';
    ctx.beginPath();
    futurePts.forEach((pt, idx) => (idx === 0 ? ctx.moveTo(pt[0], pt[1]) : ctx.lineTo(pt[0], pt[1])));
    ctx.stroke();

    // Past glow + main feathered horizontal gradient stroke (matches BreathingVisualizerCanvas.kt lines 299-305)
    const pastGrad = ctx.createLinearGradient(waveLeft * sx, 0, cx * sx, 0);
    pastGrad.addColorStop(0.0, hexToRgba(theme.wavePastStart, 0.25));
    pastGrad.addColorStop(0.45, hexToRgba(theme.wavePastMid, 0.78));
    pastGrad.addColorStop(1.0, theme.wavePastEnd);

    ctx.lineCap = 'round';
    ctx.strokeStyle = pastGrad;
    ctx.globalAlpha = 0.28;
    ctx.lineWidth = 8.0 * sx;
    ctx.beginPath();
    pastPts.forEach((pt, idx) => (idx === 0 ? ctx.moveTo(pt[0], pt[1]) : ctx.lineTo(pt[0], pt[1])));
    ctx.stroke();

    ctx.globalAlpha = 1.0;
    ctx.lineWidth = 3.5 * sx;
    ctx.stroke();
    ctx.restore();

    // 3. Crest / Trough Labels (100% Roboto sans-serif, hidden in Focus Mode)
    if (!hideProgress) {
      ctx.save();
      ctx.font = `600 ${(11.5 * sx).toFixed(2)}px Roboto, sans-serif`;
      ctx.textAlign = 'center';
      ctx.textBaseline = 'middle';

      const drawWaveLabel = (xPx, yPx, text, isPast, edgeFade, rotRad = 0, isSpecialPattern = false) => {
        const minOp = isSpecialPattern ? 0.22 : 0.18;
        const pastFactor = isSpecialPattern ? 0.96 : 0.94;
        const futFactor = isSpecialPattern ? 0.70 : 0.64;
        const opacity = Math.max(minOp, edgeFade * (isPast ? pastFactor : futFactor));
        ctx.save();
        ctx.translate(xPx, yPx);
        if (rotRad) ctx.rotate(rotRad);
        ctx.fillStyle = hexToRgba(theme.strokeBg || '#141118', 0.85);
        ctx.fillText(text, 1 * sx, 1 * sy);
        ctx.fillStyle = hexToRgba(isPast ? theme.wavePastEnd : theme.mutedText, opacity);
        ctx.fillText(text, 0, 0);
        ctx.restore();
      };

      const startC = Math.floor((elapsedSec - halfWin) / baseCycleSec) - 1;
      const endC = Math.ceil((elapsedSec + halfWin) / baseCycleSec) + 1;

      if (isDouble) {
        const slideAngle = Math.atan2(waveAmp * sy, (5.3 / halfWin) * halfSpan * sx);
        for (let c = startC; c <= endC; c++) {
          const cycleStart = c * 9.5;
          [[1.45, 'in'], [3.60, 'top up']].forEach(([off, txt], idx) => {
            const tMid = cycleStart + off;
            const xMidVb = cx + ((tMid - elapsedSec) / halfWin) * halfSpan;
            if (xMidVb >= 40 && xMidVb <= 520) {
              const yW = waveBot - M.BreathMath.getWaveLevelAtTime(tMid, cadence, false, true) * waveAmp;
              const yLbl = idx === 1 ? Math.max(20, yW - 17) : yW - 15;
              const edgeFade = Math.min(1, Math.min(xMidVb - 32, 528 - xMidVb) / 42);
              drawWaveLabel(xMidVb * sx, yLbl * sy, txt, tMid <= elapsedSec, edgeFade, 0, true);
            }
          });
          const tSigh = cycleStart + 6.95;
          const xSighVb = cx + ((tSigh - elapsedSec) / halfWin) * halfSpan;
          if (xSighVb >= 44 && xSighVb <= 516) {
            const yW = waveBot - M.BreathMath.getWaveLevelAtTime(tSigh, cadence, false, true) * waveAmp;
            const edgeFade = Math.min(1, Math.min(xSighVb - 32, 528 - xSighVb) / 42);
            drawWaveLabel(xSighVb * sx, (yW - 14) * sy, 'sigh out', tSigh <= elapsedSec, edgeFade, slideAngle, true);
          }
        }
      } else if (isSips) {
        const slideAngle = Math.atan2(waveAmp * sy, (5.85 / halfWin) * halfSpan * sx);
        for (let c = startC; c <= endC; c++) {
          const cycleStart = c * 9.0;
          [0.68, 1.68, 2.75].forEach((off, idx) => {
            const tMid = cycleStart + off;
            const xMidVb = cx + ((tMid - elapsedSec) / halfWin) * halfSpan;
            if (xMidVb >= 40 && xMidVb <= 520) {
              const yW = waveBot - M.BreathMath.getWaveLevelAtTime(tMid, cadence, true, false) * waveAmp;
              const yLbl = idx === 2 ? Math.max(21, yW - 11) : yW - 13;
              const edgeFade = Math.min(1, Math.min(xMidVb - 32, 528 - xMidVb) / 42);
              drawWaveLabel(xMidVb * sx, yLbl * sy, 'sip', tMid <= elapsedSec, edgeFade, 0, true);
            }
          });
          const tSlide = cycleStart + 5.95;
          const xSlideVb = cx + ((tSlide - elapsedSec) / halfWin) * halfSpan;
          if (xSlideVb >= 44 && xSlideVb <= 516) {
            const yW = waveBot - M.BreathMath.getWaveLevelAtTime(tSlide, cadence, true, false) * waveAmp;
            const edgeFade = Math.min(1, Math.min(xSlideVb - 32, 528 - xSlideVb) / 42);
            drawWaveLabel(xSlideVb * sx, (yW - 13) * sy, 'slide out', tSlide <= elapsedSec, edgeFade, slideAngle, true);
          }
        }
      } else {
        const visibleCycles = M.BreathMath.getCyclesIntersectingWindow(elapsedSec - halfWin, elapsedSec + halfWin, cadence, progressive);
        for (const cyc of visibleCycles) {
          let cur = 0;
          for (const item of cyc.phases) {
            const dur = item.durationSec;
            const tMid = cyc.startSec + cur + dur * 0.5;
            const xMidVb = cx + ((tMid - elapsedSec) / halfWin) * halfSpan;
            if (xMidVb >= 40 && xMidVb <= 520) {
              const yW = waveBot - M.BreathMath.getWaveLevelAtTime(tMid, cadence, false, false, progressive) * waveAmp;
              const yLbl = item.phase === 'HOLD_IN' ? yW + 19 : yW - 14;
              const edgeFade = Math.min(1, Math.min(xMidVb - 32, 528 - xMidVb) / 42);
              const tag = M.BREATH_PHASE_META[item.phase]?.waveTag || 'in';
              const text = `${tag} ${M.BreathMath.formatSecondsTag(dur)}`;
              drawWaveLabel(xMidVb * sx, yLbl * sy, text, tMid <= elapsedSec, edgeFade, 0, false);
            }
            cur += dur;
          }
        }
      }
      ctx.restore();
    }

    // 4. Center Breathing Orb & Dashed Breath Channel
    const levelNow = isCompleted
      ? 0.14
      : M.BreathMath.getWaveLevelAtTime(elapsedSec, cadence, isSips, isDouble, progressive);
    const orbYVb = waveBot - levelNow * waveAmp;
    const orbX = cx * sx;
    const orbY = orbYVb * sy;

    ctx.save();
    ctx.strokeStyle = hexToRgba(theme.wavePastEnd, 0.28);
    ctx.lineWidth = 1.5 * sx;
    ctx.setLineDash([2 * sy, 4 * sy]);
    ctx.beginPath();
    ctx.moveTo(orbX, (orbYVb + 7) * sy);
    ctx.lineTo(orbX, lungTopY * sy);
    ctx.stroke();
    ctx.restore();

    ctx.save();
    const orbHaloRad = ctx.createRadialGradient(orbX, orbY, 0, orbX, orbY, 24 * sx);
    orbHaloRad.addColorStop(0.0, 'rgba(255,255,255,0.95)');
    orbHaloRad.addColorStop(0.38, hexToRgba(theme.orbHalo, 0.48));
    orbHaloRad.addColorStop(1.0, hexToRgba(theme.orbHalo, 0.0));
    ctx.fillStyle = orbHaloRad;
    ctx.beginPath(); ctx.arc(orbX, orbY, 24 * sx, 0, Math.PI * 2); ctx.fill();

    ctx.fillStyle = hexToRgba(theme.orbMid, 0.64);
    ctx.beginPath(); ctx.arc(orbX, orbY, 8.5 * sx, 0, Math.PI * 2); ctx.fill();

    ctx.fillStyle = '#FFFFFF';
    ctx.beginPath(); ctx.arc(orbX, orbY, 4.8 * sx, 0, Math.PI * 2); ctx.fill();
    ctx.strokeStyle = theme.wavePastEnd;
    ctx.lineWidth = 1.3 * sx;
    ctx.stroke();
    ctx.restore();

    // 5. Anatomical Lungs & Trachea (BreathingVisualizerCanvas.kt lines 817-973)
    const active = isRunning && !isCompleted;
    const lungLevel = active ? levelNow : (isCompleted ? 0.14 : 0);
    const paths = getLungPath2D();
    if (!paths) return;

    ctx.save();
    ctx.scale(sx, sy);
    ctx.translate(280, lungTopY);
    ctx.scale(1.12, 1.12);
    ctx.translate(-280, -124);

    // Lung glow halo (exact 0.42 -> 0.10 -> 0 alpha at globalAlpha 1.0)
    const haloScale = (150 + lungLevel * 70) / 150;
    ctx.save();
    ctx.translate(280, 262);
    ctx.scale(haloScale, haloScale);
    const lungHalo = ctx.createRadialGradient(0, 0, 0, 0, 0, 150);
    lungHalo.addColorStop(0.0, hexToRgba(theme.orbHalo, 0.42));
    lungHalo.addColorStop(0.6, hexToRgba(theme.wavePastMid, 0.10));
    lungHalo.addColorStop(1.0, 'rgba(0,0,0,0)');
    ctx.globalAlpha = 1.0;
    ctx.fillStyle = lungHalo;
    ctx.beginPath(); ctx.arc(0, 0, 150, 0, Math.PI * 2); ctx.fill();
    ctx.restore();

    // Scaling lungs & trachea
    const lungScale = 0.95 + 0.07 * lungLevel;
    ctx.save();
    ctx.translate(280, 290);
    ctx.scale(lungScale, lungScale);
    ctx.translate(-280, -290);

    // Trachea fill & stroke (0xAA/255 = 0.667, 0x88/255 = 0.533)
    const trachGrad = ctx.createLinearGradient(0, 124, 0, 214);
    trachGrad.addColorStop(0, hexToRgba(theme.lungTop, 0xAA / 255));
    trachGrad.addColorStop(1, hexToRgba(theme.lungMid, 0x88 / 255));
    ctx.globalAlpha = 1.0;
    ctx.fillStyle = trachGrad;
    ctx.fill(paths.trachea);
    ctx.strokeStyle = 'rgba(255,255,255,0.35)';
    ctx.lineWidth = 1.6;
    ctx.lineJoin = 'round';
    ctx.stroke(paths.trachea);

    // 6 Tracheal rings
    ctx.strokeStyle = 'rgba(255,255,255,0.30)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    TRACHEAL_RINGS_Y.forEach((ry) => {
      ctx.moveTo(272, ry);
      ctx.lineTo(288, ry);
    });
    ctx.stroke();

    // 6 Bronchi branches
    ctx.strokeStyle = hexToRgba(theme.lungMid, 0.9);
    ctx.lineWidth = 3.4;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    paths.bronchi.forEach((bp) => ctx.stroke(bp));

    // Rippling lung air fill level
    const shown = 0.05 + 0.95 * lungLevel;
    const yTop = 386 - shown * (386 - 178);
    const amp = (active ? 4.5 : 1.8) * (0.4 + lungLevel);
    const phase = active ? elapsedSec * 2.4 : 0;

    const lungFillGrad = ctx.createLinearGradient(0, 176, 0, 386);
    lungFillGrad.addColorStop(0.0, theme.lungTop);
    lungFillGrad.addColorStop(0.5, theme.lungMid);
    lungFillGrad.addColorStop(1.0, theme.lungBottom);

    const drawLungHalf = (lungPath, hlX) => {
      ctx.save();
      ctx.globalAlpha = 0.9;
      ctx.fillStyle = theme.surfaceBottom;
      ctx.fill(lungPath);

      ctx.clip(lungPath);
      ctx.beginPath();
      ctx.moveTo(120, 420);
      ctx.lineTo(120, yTop);
      for (let x = 120; x <= 440; x += 8) {
        ctx.lineTo(x, yTop + Math.sin(x * 0.05 + phase) * amp);
      }
      ctx.lineTo(440, 420);
      ctx.closePath();
      ctx.fillStyle = lungFillGrad;
      ctx.fill();

      ctx.globalAlpha = 1.0;
      const hl = ctx.createRadialGradient(hlX, 250, 0, hlX, 250, 120);
      hl.addColorStop(0, 'rgba(255,255,255,0.20)');
      hl.addColorStop(1, 'rgba(255,255,255,0)');
      ctx.fillStyle = hl;
      ctx.fillRect(120, 170, 320, 220);
      ctx.restore();
    };

    drawLungHalf(paths.left, 200);
    drawLungHalf(paths.right, 360);

    // Glow & crisp outlines
    if (active) {
      const glowSpread = 8 + 14 * lungLevel;
      ctx.save();
      ctx.lineJoin = 'round';
      ctx.strokeStyle = theme.orbHalo;
      ctx.globalAlpha = 0.14 + 0.08 * lungLevel;
      ctx.lineWidth = 3.2 + glowSpread * 0.65;
      ctx.stroke(paths.left);
      ctx.stroke(paths.right);
      ctx.globalAlpha = 0.26 + 0.10 * lungLevel;
      ctx.lineWidth = 3.2 + glowSpread * 0.28;
      ctx.stroke(paths.left);
      ctx.stroke(paths.right);
      ctx.restore();
    }

    ctx.save();
    ctx.lineJoin = 'round';
    ctx.lineWidth = 3.2;
    ctx.strokeStyle = active ? theme.orbHalo : theme.lungTop;
    ctx.globalAlpha = active ? 0.78 : 0.32;
    ctx.stroke(paths.left);
    ctx.stroke(paths.right);
    ctx.restore();

    ctx.restore(); // lungScale
    ctx.restore(); // overall viewbox
  }

  root.SamyukthaPoses = { renderPoseOnCanvas, renderBreathingVisualizer };
})(typeof window !== 'undefined' ? window : globalThis);
