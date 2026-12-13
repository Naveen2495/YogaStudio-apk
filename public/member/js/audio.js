/* Samyuktha Yoga Members PWA — Web Audio Synthesizer & Bundled Studio Cue Engine */
(function (root) {
  'use strict';

  const VOICE_SLICES = {
    INHALE: { offset: 0.00, duration: 0.80 },
    HOLD_IN: { offset: 1.44, duration: 0.94 },
    EXHALE: { offset: 2.51, duration: 1.04 },
    HOLD_OUT: { offset: 3.96, duration: 1.00 }
  };

  const PHASE_FREQ = { INHALE: 396, HOLD_IN: 432, EXHALE: 320, HOLD_OUT: 288 };

  class WebAudioEngine {
    constructor() {
      this.ctx = null;
      this.voiceGain = null;
      this.ambienceGain = null;
      this.buffers = {};
      this.loadingPromises = {};
      this.activeAmbienceNodes = null;
      this.activeAmbienceTrack = null;
      this.activeLoopSource = null;
      this.voiceVolume = 0.85;
      this.ambienceVolume = 0.55;
    }

    ensureContext() {
      if (!this.ctx) {
        const AudioCtx = root.AudioContext || root.webkitAudioContext;
        if (!AudioCtx) return null;
        this.ctx = new AudioCtx();
        this.voiceGain = this.ctx.createGain();
        this.ambienceGain = this.ctx.createGain();
        this.voiceGain.gain.value = this.voiceVolume;
        this.ambienceGain.gain.value = this.ambienceVolume * 0.28;
        this.voiceGain.connect(this.ctx.destination);
        this.ambienceGain.connect(this.ctx.destination);
      }
      if (this.ctx.state === 'suspended') {
        this.ctx.resume().catch(() => {});
      }
      return this.ctx;
    }

    async loadBuffer(url) {
      if (this.buffers[url]) return this.buffers[url];
      if (this.loadingPromises[url]) return this.loadingPromises[url];
      const ctx = this.ensureContext();
      if (!ctx) return null;
      this.loadingPromises[url] = fetch(url)
        .then((r) => (r.ok ? r.arrayBuffer() : null))
        .then((ab) => (ab ? ctx.decodeAudioData(ab) : null))
        .then((buf) => {
          if (buf) this.buffers[url] = buf;
          return buf;
        })
        .catch(() => null);
      return this.loadingPromises[url];
    }

    preloadVoiceAssets() {
      this.loadBuffer('./assets/breathing_voice_cues.wav');
      this.loadBuffer('./assets/prem_breathing_cues.wav');
      this.loadBuffer('./assets/double_breath_cycle.mp3');
    }

    setVoiceVolume(v) {
      this.voiceVolume = Math.max(0, Math.min(1, Number(v)));
      if (this.voiceGain && this.ctx) {
        this.voiceGain.gain.setTargetAtTime(this.voiceVolume, this.ctx.currentTime, 0.03);
      }
    }

    setAmbienceVolume(v) {
      this.ambienceVolume = Math.max(0, Math.min(1, Number(v)));
      if (this.ambienceGain && this.ctx) {
        this.ambienceGain.gain.setTargetAtTime(this.ambienceVolume * 0.28, this.ctx.currentTime, 0.05);
      }
    }

    playChime(freqHz = 396, durationMs = 750, peak = 0.16) {
      const ctx = this.ensureContext();
      if (!ctx || this.voiceVolume <= 0.01) return;
      const now = ctx.currentTime;
      const osc = ctx.createOscillator();
      const osc2 = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc2.type = 'sine';
      osc.frequency.setValueAtTime(freqHz, now);
      osc2.frequency.setValueAtTime(freqHz * 2, now);
      const dur = durationMs / 1000;
      gain.gain.setValueAtTime(0.0001, now);
      gain.gain.linearRampToValueAtTime(peak, now + 0.05);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + dur);

      const g2 = ctx.createGain();
      g2.gain.value = 0.18;
      osc.connect(gain);
      osc2.connect(g2);
      g2.connect(gain);
      gain.connect(this.voiceGain);

      osc.start(now);
      osc2.start(now);
      osc.stop(now + dur + 0.05);
      osc2.stop(now + dur + 0.05);
    }

    async playPhaseCue(phase, voiceEnabled, trackId) {
      const ctx = this.ensureContext();
      if (!ctx || this.voiceVolume <= 0.01) return;
      const isGentleChime = trackId === 'gentle-male-chime';
      const baseFreq = (PHASE_FREQ[phase] || 396) * (isGentleChime ? 0.81 : 1.0);

      if (!voiceEnabled) {
        this.playChime(baseFreq, 760, 0.16);
        return;
      }

      if (isGentleChime) {
        this.playChime(baseFreq, 720, 0.12);
      }

      const buf = await this.loadBuffer('./assets/breathing_voice_cues.wav');
      const slice = VOICE_SLICES[phase];
      if (buf && slice) {
        try {
          const src = ctx.createBufferSource();
          src.buffer = buf;
          src.playbackRate.value = isGentleChime ? 0.92 : 1.0;
          const g = ctx.createGain();
          g.gain.value = 0.92;
          src.connect(g);
          g.connect(this.voiceGain);
          src.start(ctx.currentTime, slice.offset, slice.duration);
          return;
        } catch (_) {}
      }

      this.speakText(phase === 'INHALE' ? 'Inhale' : phase === 'HOLD_IN' ? 'Hold' : phase === 'EXHALE' ? 'Exhale' : 'Rest');
    }

    async startCycleLoop(pattern, voiceEnabled) {
      this.stopCycleLoop();
      if (!voiceEnabled || this.voiceVolume <= 0.01) return;
      const ctx = this.ensureContext();
      if (!ctx) return;
      const url = pattern === 'DOUBLE' ? './assets/double_breath_cycle.mp3' : './assets/prem_breathing_cues.wav';
      const buf = await this.loadBuffer(url);
      if (!buf) return;
      try {
        const src = ctx.createBufferSource();
        src.buffer = buf;
        src.loop = true;
        src.connect(this.voiceGain);
        src.start(ctx.currentTime);
        this.activeLoopSource = src;
      } catch (_) {}
    }

    stopCycleLoop() {
      if (this.activeLoopSource) {
        try { this.activeLoopSource.stop(); this.activeLoopSource.disconnect(); } catch (_) {}
        this.activeLoopSource = null;
      }
    }

    playCompleteCue() {
      const ctx = this.ensureContext();
      if (!ctx) return;
      [396, 495, 594].forEach((freq, i) => {
        setTimeout(() => this.playChime(freq, 900, 0.18), i * 180);
      });
    }

    playRewardChime() {
      const ctx = this.ensureContext();
      if (!ctx) return;
      [523.25, 659.25, 783.99, 1046.5].forEach((freq, i) => {
        setTimeout(() => this.playChime(freq, 620, 0.18), i * 85);
      });
    }

    syncAmbience(shouldPlay, trackId, volume) {
      this.setAmbienceVolume(volume);
      if (!shouldPlay || this.ambienceVolume <= 0.005) {
        this.stopAmbience();
        return;
      }
      if (this.activeAmbienceTrack === trackId && this.activeAmbienceNodes) return;
      this.stopAmbience();

      const ctx = this.ensureContext();
      if (!ctx) return;
      this.activeAmbienceTrack = trackId;
      const nodes = [];
      const dest = this.ambienceGain;

      const addOsc = (freq, type, gainVal) => {
        const o = ctx.createOscillator();
        const g = ctx.createGain();
        o.type = type;
        o.frequency.value = freq;
        g.gain.value = gainVal;
        o.connect(g);
        g.connect(dest);
        o.start();
        nodes.push(o, g);
      };

      if (trackId === 'ocean-waves') {
        const bufferSize = ctx.sampleRate * 4;
        const noiseBuffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate);
        const data = noiseBuffer.getChannelData(0);
        let lastOut = 0;
        for (let i = 0; i < bufferSize; i++) {
          const white = Math.random() * 2 - 1;
          lastOut = (lastOut + 0.02 * white) / 1.02;
          data[i] = lastOut * 2.8;
        }
        const src = ctx.createBufferSource();
        src.buffer = noiseBuffer;
        src.loop = true;
        const filter = ctx.createBiquadFilter();
        filter.type = 'lowpass';
        filter.frequency.value = 420;
        const lfo = ctx.createOscillator();
        lfo.frequency.value = 0.09;
        const lfoGain = ctx.createGain();
        lfoGain.gain.value = 260;
        lfo.connect(lfoGain);
        lfoGain.connect(filter.frequency);
        src.connect(filter);
        filter.connect(dest);
        src.start();
        lfo.start();
        nodes.push(src, filter, lfo, lfoGain);
      } else if (trackId === 'tibetan-bowls') {
        [174, 261, 396, 528].forEach((f, idx) => addOsc(f, 'sine', 0.25 / (idx + 1)));
      } else if (trackId === 'alpha-calm') {
        addOsc(210, 'sine', 0.28);
        addOsc(220, 'sine', 0.28);
        addOsc(315, 'sine', 0.09);
      } else if (trackId === 'celestial-harp') {
        [261.63, 392.0, 440.0, 659.25].forEach((f, idx) => addOsc(f, 'sine', 0.20 / (idx + 1)));
      } else {
        // 432hz-tanpura
        addOsc(73.42, 'sine', 0.34);
        addOsc(146.83, 'triangle', 0.16);
        addOsc(147.15, 'sine', 0.16);
        addOsc(220.0, 'sine', 0.12);
        addOsc(293.66, 'sine', 0.07);
      }
      this.activeAmbienceNodes = nodes;
    }

    stopAmbience() {
      this.activeAmbienceTrack = null;
      if (this.activeAmbienceNodes) {
        this.activeAmbienceNodes.forEach((n) => {
          try { if (typeof n.stop === 'function') n.stop(); } catch (_) {}
          try { n.disconnect(); } catch (_) {}
        });
        this.activeAmbienceNodes = null;
      }
    }

    speakText(text, rate = 0.9) {
      if (!root.speechSynthesis || !text) return;
      try {
        root.speechSynthesis.cancel();
        const u = new SpeechSynthesisUtterance(String(text));
        u.rate = rate;
        u.volume = this.voiceVolume;
        root.speechSynthesis.speak(u);
      } catch (_) {}
    }

    stopAll() {
      this.stopCycleLoop();
      this.stopAmbience();
      try { if (root.speechSynthesis) root.speechSynthesis.cancel(); } catch (_) {}
    }
  }

  root.SamyukthaAudio = new WebAudioEngine();
})(typeof window !== 'undefined' ? window : globalThis);
