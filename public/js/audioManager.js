// NIGHTMARE PARTY — Strict Priority Audio Manager (Zero Overlap, Cooldowns, 3D Spatial PannerNode, Tension Drops)

class HorrorAudioManager {
  constructor() {
    this.ctx = null;
    this.masterGain = null;
    this.ambienceGain = null;
    this.chaseGain = null;
    this.volume = 0.9;
    this.muted = false;
    this.buffers = {};
    this.rawEls = {};

    // Priority Queue & Cooldown State (Prevents overlapping voices!)
    this.activeVoice = null;       // { src, priority, endTime, key }
    this.lastPlayed = {};          // key -> timestampSec
    this.ambienceNodes = [];
    this.ambienceTimers = [];
    this.chaseOscs = [];
    this.lastHeartbeat = 0;
    this.lastFootstep = 0;
    this.silenceDropUntil = 0;

    this.clips = {
      intro_vo: 'assets/audio/intro_vo.mp3',
      vo_poppet_intro: 'assets/audio/vo_poppet_intro.mp3',
      vo_stalker_intro: 'assets/audio/vo_stalker_intro.mp3',
      vo_jester_intro: 'assets/audio/vo_jester_intro.mp3',
      vo_sister_intro: 'assets/audio/vo_sister_intro.mp3',
      vo_butcher_intro: 'assets/audio/vo_butcher_intro.mp3',
      vo_martha_intro: 'assets/audio/vo_martha_intro.mp3',
      vo_graveyard_intro: 'assets/audio/vo_graveyard_intro.mp3',
      sfx_poppet_giggle: 'assets/audio/sfx_poppet_giggle.mp3',
      sfx_stalker_breath: 'assets/audio/sfx_stalker_breath.mp3',
      sfx_sister_chant: 'assets/audio/sfx_sister_chant.mp3',
      sfx_butcher_roar: 'assets/audio/sfx_butcher_roar.mp3',
      sfx_jester_laugh: 'assets/audio/sfx_jester_laugh.mp3',
      sfx_martha_cackle: 'assets/audio/sfx_martha_cackle.mp3',
      sfx_spotted_panic: 'assets/audio/sfx_spotted_panic.mp3',
      scream_1: 'assets/audio/scream_1.mp3',
      scream_2: 'assets/audio/scream_2.mp3',
      // Classic original scary audio files restored!
      laugh_jester: 'assets/audio/laugh_jester.mp3',
      laugh_martha: 'assets/audio/laugh_martha.mp3',
      taunt_stalker: 'assets/audio/taunt_stalker.mp3',
      taunt_doll: 'assets/audio/taunt_doll.mp3',
      key_whisper: 'assets/audio/key_whisper.mp3',
      dispatch_usa: 'assets/audio/dispatch_usa.mp3',
      ethan_spotted: 'assets/audio/ethan_spotted.mp3'
    };

    this.subtitles = {
      intro_vo: ['PROLOGUE • BLACKWOOD COAST', '“October 31st. Twelve people walked into this estate... and something in the dark just started laughing.”'],
      vo_poppet_intro: ['ATTIC & NURSERY', '“I can hear a broken music box winding itself up... Something small just ran past the crib holding a knife.”'],
      vo_stalker_intro: ['412 ELM STREET', '“Front door is cracked open, storm rolling in. Keep your light low—he makes no sound until he’s behind you.”'],
      vo_jester_intro: ['STORM SEWERS', '“Why are there red balloons floating down here? Listen... that laughter is echoing off the brick walls.”'],
      vo_sister_intro: ['ST. JUDE CHAPEL', '“The altar candles just flickered out on their own. She’s hiding somewhere between the pews.”'],
      vo_butcher_intro: ['MEATPACKING PLANT', '“The floor drains are still wet. I can hear heavy metal scraping down in the basement.”'],
      vo_martha_intro: ['MANNEQUIN HALL', '“Old Martha’s east wing is filled with cracked mannequins. Every time I blink, one turns toward me.”'],
      vo_graveyard_intro: ['BLACKWOOD CEMETERY', '“Fog is too thick past the tombstones. Keys are hidden in the dark—don’t make a sound.”'],
      sfx_poppet_giggle: ['STITCHED POPPET', '“Hehehehe! Wanna play? Ready or not... I found you!”'],
      sfx_stalker_breath: ['PALE STALKER', '*Heavy rhythmic breathing behind a pale mask...*'],
      sfx_sister_chant: ['VEILED SISTER', '“Miserere... tenebrae... in umbra mortis...”'],
      sfx_butcher_roar: ['BUTCHER SAW', '*Chainsaw sputters — guttural roar echoes!*'],
      sfx_jester_laugh: ['GUTTER JESTER', '“Ahahahaha! Float with me down here!”'],
      sfx_martha_cackle: ['OLD MARTHA', '“Hehehe... I hear your footsteps on my stairs, dearie!”'],
      sfx_spotted_panic: ['SURVIVOR', '“Oh god—RUN!”'],
      laugh_jester: ['ECHOING LAUGH', '“AHAHAHAHA... Down here, nobody hears you!”'],
      laugh_martha: ['CREEPY CACKLE', '“Hehehehe... Come out, come out, wherever you are...”'],
      taunt_stalker: ['SHADOW BREATH', '*Slow heavy footsteps stop right behind you...*'],
      taunt_doll: ['TOY-BOX WHISPER', '“Wanna play hide and seek?”'],
      key_whisper: ['DARK WHISPER', '“Every key you take wakes something up...”'],
      dispatch_usa: ['911 BLACKWOOD DISPATCH', '“Open 911 line inside the estate... stay out of the dark.”'],
      ethan_spotted: ['SURVIVOR', '“Wait—it’s right behind me!”']
    };
  }

  init() {
    if (!this.ctx) {
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return;
      this.ctx = new AC();
      this.masterGain = this.ctx.createGain();
      this.masterGain.gain.value = this.muted ? 0 : this.volume;
      this.masterGain.connect(this.ctx.destination);

      this.ambienceGain = this.ctx.createGain();
      this.ambienceGain.gain.value = 0.22;
      this.ambienceGain.connect(this.masterGain);

      this.chaseGain = this.ctx.createGain();
      this.chaseGain.gain.value = 0.0;
      this.chaseGain.connect(this.masterGain);

      this.preloadAll();
    }
    if (this.ctx && this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
  }

  setVolume(v) {
    this.volume = Math.max(0, Math.min(1, v));
    if (this.masterGain && this.ctx) {
      this.masterGain.gain.setTargetAtTime(this.muted ? 0 : this.volume, this.ctx.currentTime, 0.04);
    }
  }

  async preloadAll() {
    const entries = Object.entries(this.clips);
    for (let i = 0; i < entries.length; i += 3) {
      const batch = entries.slice(i, i + 3);
      await Promise.all(batch.map(([key, url]) => {
        if (this.buffers[key]) return Promise.resolve();
        return fetch(url)
          .then(r => { if (!r.ok) throw new Error('HTTP ' + r.status); return r.arrayBuffer(); })
          .then(ab => this.ctx.decodeAudioData(ab))
          .then(buf => { this.buffers[key] = buf; })
          .catch(() => {
            const el = new Audio(url);
            el.preload = 'none';
            this.rawEls[key] = el;
          });
      }));
    }
  }

  // Strict Priority Voice Queue (0=ambient taunt, 1=chapter VO, 2=spotted alert, 3=kill scream)
  playVoice(key, opts = {}) {
    this.init();
    if (this.muted || !this.clips[key]) return false;

    const {
      priority = 1,
      cooldown = 4.0,
      pos = null,          // { x, y, z } relative to listener OR null for 2D
      stereoPan = null,    // optional -1 (left) to +1 (right)
      gain = 1.0,
      showSub = true
    } = opts;

    const nowSec = performance.now() / 1000;
    if (this.lastPlayed[key] && (nowSec - this.lastPlayed[key]) < cooldown) {
      return false; // On cooldown — zero repetition!
    }

    // Check active voice priority — never overlap equal or lower priority!
    if (this.activeVoice && nowSec < this.activeVoice.endTime) {
      if (priority <= this.activeVoice.priority) {
        return false; // Busy playing higher/equal priority voice
      }
      // Higher priority interrupts cleanly
      try { this.activeVoice.src.stop(); } catch (e) {}
      this.activeVoice = null;
    }

    this.lastPlayed[key] = nowSec;
    if (showSub && this.subtitles[key] && window.NP_showSubtitle) {
      window.NP_showSubtitle(this.subtitles[key][0], this.subtitles[key][1]);
    }

    const buf = this.buffers[key];
    if (this.ctx && buf) {
      const src = this.ctx.createBufferSource();
      src.buffer = buf;

      const g = this.ctx.createGain();
      g.gain.value = gain;

      if (pos && this.ctx.createPanner) {
        const panner = this.ctx.createPanner();
        panner.panningModel = 'HRTF';
        panner.distanceModel = 'inverse';
        panner.refDistance = 2.0;
        panner.maxDistance = 26.0;
        panner.rolloffFactor = 1.15;
        panner.positionX.value = pos.x;
        panner.positionY.value = pos.y;
        panner.positionZ.value = pos.z;
        src.connect(panner);
        panner.connect(g);
      } else if (stereoPan !== null && this.ctx.createStereoPanner) {
        const sp = this.ctx.createStereoPanner();
        sp.pan.value = Math.max(-1, Math.min(1, stereoPan));
        src.connect(sp);
        sp.connect(g);
      } else {
        src.connect(g);
      }
      g.connect(this.masterGain);
      src.start(0);
      this.activeVoice = { src, priority, endTime: nowSec + buf.duration, key };
      return true;
    }

    const el = this.rawEls[key] || new Audio(this.clips[key]);
    el.volume = Math.min(1, gain * this.volume);
    el.currentTime = 0;
    el.play().catch(() => {});
    this.activeVoice = { src: { stop: () => el.pause() }, priority, endTime: nowSec + 4.5, key };
    return true;
  }

  stopAllVoices() {
    if (this.activeVoice) {
      try { this.activeVoice.src.stop(); } catch (e) {}
      this.activeVoice = null;
    }
  }

  updateListener(x, y, z, yaw) {
    if (!this.ctx || !this.ctx.listener) return;
    const L = this.ctx.listener;
    const fx = -Math.sin(yaw), fz = -Math.cos(yaw);
    if (L.positionX) {
      L.positionX.value = x; L.positionY.value = y; L.positionZ.value = z;
      L.forwardX.value = fx; L.forwardY.value = 0; L.forwardZ.value = fz;
      L.upX.value = 0; L.upY.value = 1; L.upZ.value = 0;
    }
  }

  // Silence-Before-Scare tension drop (cuts ambience briefly for dread!)
  triggerSilenceDrop(durationSec = 1.6) {
    this.silenceDropUntil = (performance.now() / 1000) + durationSec;
    if (this.ambienceGain && this.ctx) {
      this.ambienceGain.gain.setTargetAtTime(0.015, this.ctx.currentTime, 0.08);
    }
  }

  // Distinct Theme-Specific Ambient Soundscapes (Attic music box, Sewer drips, Chapel wind, Slaughter hum, Rain, Graveyard!)
  startChapterAmbience(theme = 'rain_house') {
    this.stopAmbience();
    this.init();
    if (!this.ctx) return;

    const now = this.ctx.currentTime;
    // Low tension drone tuned per theme
    const baseFreq = theme === 'slaughter' ? 52 : (theme === 'chapel_wind' ? 46 : (theme === 'sewer_drip' ? 38 : 41));
    const o1 = this.ctx.createOscillator();
    const o2 = this.ctx.createOscillator();
    o1.type = 'sawtooth'; o2.type = 'triangle';
    o1.frequency.value = baseFreq;
    o2.frequency.value = baseFreq + 1.4;
    const lp = this.ctx.createBiquadFilter();
    lp.type = 'lowpass'; lp.frequency.value = theme === 'slaughter' ? 165 : 105;
    const dg = this.ctx.createGain();
    dg.gain.value = 0.25;
    o1.connect(lp); o2.connect(lp); lp.connect(dg); dg.connect(this.ambienceGain);
    o1.start(now); o2.start(now);
    this.ambienceNodes.push(o1, o2);

    // Filtered noise wind / rain bed
    const nLen = this.ctx.sampleRate * 3;
    const nBuf = this.ctx.createBuffer(1, nLen, this.ctx.sampleRate);
    const ch = nBuf.getChannelData(0);
    let last = 0;
    for (let i = 0; i < nLen; i++) {
      const w = Math.random() * 2 - 1;
      last = (last + 0.03 * w) / 1.03;
      ch[i] = last * 2.5;
    }
    const wind = this.ctx.createBufferSource();
    wind.buffer = nBuf; wind.loop = true;
    const bp = this.ctx.createBiquadFilter();
    bp.type = 'bandpass';
    bp.frequency.value = theme === 'rain_house' ? 780 : (theme === 'island_storm' ? 320 : (theme === 'graveyard_wind' ? 410 : 280));
    bp.Q.value = theme === 'rain_house' ? 0.65 : (theme === 'island_storm' ? 0.9 : 1.7);
    const wg = this.ctx.createGain();
    wg.gain.value = (theme === 'rain_house' || theme === 'graveyard_wind' || theme === 'island_storm') ? 0.46 : 0.18;
    wind.connect(bp); bp.connect(wg); wg.connect(this.ambienceGain);
    wind.start(now);
    this.ambienceNodes.push(wind);

    // Theme-specific periodic procedural horror cues
    if (theme === 'vice_synth_night') {
      this.startViceSynthBed();
    } else if (theme === 'nextbot_street') {
      this.startNextbotStreetBed();
    } else if (theme === 'mall_scarehouse_bed') {
      this.startMallScareBed();
    } else if (theme === 'cursed_house_hell') {
      this.startCursedHouseBed();
    } else if (theme === 'island_storm') {
      const tmr = setInterval(() => {
        if (!this.ctx || this.muted || (performance.now() / 1000) < this.silenceDropUntil) return;
        this.playFoghorn();
      }, 17000);
      this.ambienceTimers.push(tmr);
    } else if (theme === 'attic_musicbox') {
      const notes = [659.25, 622.25, 587.33, 493.88, 523.25, 440.0];
      let step = 0;
      const tmr = setInterval(() => {
        if (!this.ctx || this.muted || (performance.now() / 1000) < this.silenceDropUntil) return;
        const t = this.ctx.currentTime;
        const f = notes[step % notes.length]; step++;
        const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
        o.type = 'sine'; o.frequency.value = f;
        g.gain.setValueAtTime(0.055, t);
        g.gain.exponentialRampToValueAtTime(0.0008, t + 1.2);
        o.connect(g); g.connect(this.ambienceGain);
        o.start(t); o.stop(t + 1.25);
      }, 1550);
      this.ambienceTimers.push(tmr);
    } else if (theme === 'sewer_drip') {
      const tmr = setInterval(() => {
        if (!this.ctx || this.muted) return;
        const t = this.ctx.currentTime;
        const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
        o.type = 'sine';
        o.frequency.setValueAtTime(1100 + Math.random() * 600, t);
        o.frequency.exponentialRampToValueAtTime(420, t + 0.08);
        g.gain.setValueAtTime(0.075, t);
        g.gain.exponentialRampToValueAtTime(0.001, t + 0.14);
        o.connect(g); g.connect(this.ambienceGain);
        o.start(t); o.stop(t + 0.15);
      }, 1300);
      this.ambienceTimers.push(tmr);
    } else if (theme === 'chapel_wind') {
      const tmr = setInterval(() => {
        if (!this.ctx || this.muted) return;
        const t = this.ctx.currentTime;
        const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
        o.type = 'triangle'; o.frequency.value = 196.0;
        g.gain.setValueAtTime(0.09, t);
        g.gain.exponentialRampToValueAtTime(0.0008, t + 3.2);
        o.connect(g); g.connect(this.ambienceGain);
        o.start(t); o.stop(t + 3.3);
      }, 9200);
      this.ambienceTimers.push(tmr);
    }

    // Dynamic Chase Music pulse bus (fades in smoothly when a killer spots you!)
    const co1 = this.ctx.createOscillator();
    co1.type = 'sawtooth'; co1.frequency.value = 55;
    const clp = this.ctx.createBiquadFilter();
    clp.type = 'lowpass'; clp.frequency.value = 260;
    const cg = this.ctx.createGain(); cg.gain.value = 0.65;
    co1.connect(clp); clp.connect(cg); cg.connect(this.chaseGain);
    co1.start(now);
    this.chaseOscs.push({ o: co1, lp: clp });
  }

  stopAmbience() {
    this.ambienceNodes.forEach(n => { try { n.stop(); } catch (e) {} });
    this.ambienceNodes = [];
    this.chaseOscs.forEach(c => { try { c.o.stop(); } catch (e) {} });
    this.chaseOscs = [];
    this.ambienceTimers.forEach(t => clearInterval(t));
    this.ambienceTimers = [];
  }

  // Update dynamic tension, chase pulse, & rising BPM heartbeat (68 -> 185 BPM!)
  updateTension(danger01, isChasing, nowSec) {
    if (!this.ctx || this.muted) return 68;

    const inSilence = (performance.now() / 1000) < this.silenceDropUntil;
    if (!inSilence && this.ambienceGain) {
      this.ambienceGain.gain.setTargetAtTime(isChasing ? 0.14 : 0.24, this.ctx.currentTime, 0.25);
    }
    if (this.chaseGain) {
      const targetChase = isChasing ? (0.28 + danger01 * 0.26) : 0.0;
      this.chaseGain.gain.setTargetAtTime(targetChase, this.ctx.currentTime, 0.2);
    }
    if (this.chaseOscs.length && isChasing) {
      const pulse = 180 + Math.abs(Math.sin(nowSec * 9.5)) * 420;
      this.chaseOscs[0].lp.frequency.setTargetAtTime(pulse, this.ctx.currentTime, 0.05);
    }

    if (danger01 < 0.12 && !isChasing) return 68;
    const bpm = Math.round(isChasing ? (138 + danger01 * 47) : (72 + danger01 * 68));
    const interval = 60 / bpm;
    if (nowSec - this.lastHeartbeat >= interval) {
      this.lastHeartbeat = nowSec;
      const vol = isChasing ? 0.42 + danger01 * 0.45 : 0.22 + danger01 * 0.3;
      this._thump(0, vol);
      this._thump(0.12, vol * 0.72);
    }
    return bpm;
  }

  _thump(delay, vol) {
    const t = this.ctx.currentTime + delay;
    const o = this.ctx.createOscillator();
    const g = this.ctx.createGain();
    o.type = 'sine';
    o.frequency.setValueAtTime(76, t);
    o.frequency.exponentialRampToValueAtTime(30, t + 0.11);
    g.gain.setValueAtTime(vol, t);
    g.gain.exponentialRampToValueAtTime(0.001, t + 0.13);
    o.connect(g); g.connect(this.masterGain);
    o.start(t); o.stop(t + 0.14);
  }

  playFootstep(surface = 'wood', sprinting = false) {
    this.init();
    if (!this.ctx || this.muted) return;
    const now = this.ctx.currentTime;
    const iv = sprinting ? 0.28 : 0.48;
    if (now - this.lastFootstep < iv) return;
    this.lastFootstep = now;

    const dur = 0.075;
    const buf = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = buf.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.exp(-i / (d.length * 0.28));
    const src = this.ctx.createBufferSource(); src.buffer = buf;
    const f = this.ctx.createBiquadFilter(); f.type = 'bandpass';
    f.frequency.value = surface === 'sewer' ? 1100 : (surface === 'grave' ? 620 : (surface === 'stone' ? 880 : 320));
    f.Q.value = 1.4;
    const g = this.ctx.createGain(); g.gain.value = sprinting ? 0.34 : 0.18;
    src.connect(f); f.connect(g); g.connect(this.masterGain);
    src.start(now);

    if (surface === 'wood' && Math.random() < 0.28) {
      const cr = this.ctx.createOscillator(); const cg = this.ctx.createGain();
      cr.type = 'sawtooth';
      cr.frequency.setValueAtTime(200 + Math.random() * 90, now);
      cr.frequency.linearRampToValueAtTime(125, now + 0.14);
      cg.gain.setValueAtTime(0.032, now);
      cg.gain.exponentialRampToValueAtTime(0.001, now + 0.15);
      cr.connect(cg); cg.connect(this.masterGain);
      cr.start(now); cr.stop(now + 0.16);
    }
  }

  playJumpScareStinger(isFemaleKiller = false) {
    this.init();
    if (!this.ctx || this.muted) return;
    this.playVoice(isFemaleKiller ? 'scream_2' : 'scream_1', { priority: 3, cooldown: 0.5, gain: 1.0, showSub: false });
    const t = this.ctx.currentTime;
    [55, 110, 466.16, 493.88, 987.77].forEach((f, i) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = i < 2 ? 'sawtooth' : 'square';
      o.frequency.setValueAtTime(f, t);
      o.frequency.exponentialRampToValueAtTime(f * (i < 2 ? 0.65 : 1.22), t + 0.85);
      g.gain.setValueAtTime(i < 2 ? 0.34 : 0.12, t);
      g.gain.exponentialRampToValueAtTime(0.001, t + 0.9);
      o.connect(g); g.connect(this.masterGain);
      o.start(t); o.stop(t + 0.92);
    });
  }

  playKnifeScrape() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'sawtooth';
    o.frequency.setValueAtTime(1400, t);
    o.frequency.exponentialRampToValueAtTime(2800, t + 0.25);
    const f = this.ctx.createBiquadFilter(); f.type = 'bandpass'; f.frequency.value = 2100; f.Q.value = 6.0;
    g.gain.setValueAtTime(0.08, t); g.gain.exponentialRampToValueAtTime(0.001, t + 0.32);
    o.connect(f); f.connect(g); g.connect(this.masterGain);
    o.start(t); o.stop(t + 0.35);
  }

  playShotgun() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dur = 0.48;
    const buf = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = buf.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / d.length, 2.0);
    const s = this.ctx.createBufferSource(); s.buffer = buf;
    const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass';
    lp.frequency.setValueAtTime(2300, t); lp.frequency.exponentialRampToValueAtTime(180, t + dur);
    const g = this.ctx.createGain(); g.gain.setValueAtTime(0.85, t); g.gain.exponentialRampToValueAtTime(0.01, t + dur);
    s.connect(lp); lp.connect(g); g.connect(this.masterGain); s.start(t);
    this._thump(0, 0.85);
  }

  playTaser() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    for (let i = 0; i < 6; i++) {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'sawtooth'; o.frequency.setValueAtTime(1500 + Math.random() * 1400, t + i * 0.036);
      g.gain.setValueAtTime(0.2, t + i * 0.036); g.gain.exponentialRampToValueAtTime(0.005, t + i * 0.036 + 0.032);
      o.connect(g); g.connect(this.masterGain); o.start(t + i * 0.036); o.stop(t + i * 0.036 + 0.034);
    }
  }

  playFlare() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'triangle'; o.frequency.setValueAtTime(520, t); o.frequency.exponentialRampToValueAtTime(1700, t + 0.36);
    g.gain.setValueAtTime(0.3, t); g.gain.exponentialRampToValueAtTime(0.005, t + 0.42);
    o.connect(g); g.connect(this.masterGain); o.start(t); o.stop(t + 0.44);
  }

  playThunder() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime; const dur = 1.6;
    const buf = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = buf.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / d.length, 1.4);
    const s = this.ctx.createBufferSource(); s.buffer = buf;
    const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 195;
    const g = this.ctx.createGain(); g.gain.setValueAtTime(0.55, t); g.gain.exponentialRampToValueAtTime(0.005, t + dur);
    s.connect(lp); lp.connect(g); g.connect(this.masterGain); s.start(t);
  }

  playClick() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'square'; o.frequency.setValueAtTime(1180, t);
    g.gain.setValueAtTime(0.11, t); g.gain.exponentialRampToValueAtTime(0.001, t + 0.032);
    o.connect(g); g.connect(this.masterGain); o.start(t); o.stop(t + 0.036);
  }

  playPickup() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    [587.33, 880].forEach((f, i) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'sine'; o.frequency.setValueAtTime(f, t + i * 0.08);
      g.gain.setValueAtTime(0.18, t + i * 0.08); g.gain.exponentialRampToValueAtTime(0.001, t + i * 0.08 + 0.22);
      o.connect(g); g.connect(this.masterGain); o.start(t + i * 0.08); o.stop(t + i * 0.08 + 0.24);
    });
  }

  playDoorCreak() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'sawtooth';
    o.frequency.setValueAtTime(160, t); o.frequency.linearRampToValueAtTime(240, t + 0.25); o.frequency.linearRampToValueAtTime(125, t + 0.55);
    const lp = this.ctx.createBiquadFilter(); lp.type = 'bandpass'; lp.frequency.value = 380;
    g.gain.setValueAtTime(0.16, t); g.gain.exponentialRampToValueAtTime(0.002, t + 0.58);
    o.connect(lp); lp.connect(g); g.connect(this.masterGain); o.start(t); o.stop(t + 0.6);
  }

  // Viral USA Horror 3-KNOCK Rule ("KNOCK... KNOCK... KNOCK..." on hollow wooden door in 3D!)
  playDoorKnock(pos = null) {
    this.init();
    if (!this.ctx || this.muted) return;
    const dest = (pos && this.ctx.createPanner) ? (() => {
      const p = this.ctx.createPanner();
      p.panningModel = 'HRTF'; p.refDistance = 1.8; p.maxDistance = 20;
      p.positionX.value = pos.x; p.positionY.value = pos.y; p.positionZ.value = pos.z;
      p.connect(this.masterGain);
      return p;
    })() : this.masterGain;

    [0.0, 0.36, 0.72].forEach((offset, idx) => {
      const t = this.ctx.currentTime + offset;
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'triangle';
      o.frequency.setValueAtTime(145 - idx * 8, t);
      o.frequency.exponentialRampToValueAtTime(52, t + 0.11);
      g.gain.setValueAtTime(0.85, t);
      g.gain.exponentialRampToValueAtTime(0.002, t + 0.14);
      o.connect(g); g.connect(dest);
      o.start(t); o.stop(t + 0.16);
      // Wood knuckle transient click
      const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * 0.04), this.ctx.sampleRate);
      const d = b.getChannelData(0);
      for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.exp(-i / (d.length * 0.22));
      const s = this.ctx.createBufferSource(); s.buffer = b;
      const f = this.ctx.createBiquadFilter(); f.type = 'bandpass'; f.frequency.value = 620;
      const sg = this.ctx.createGain(); sg.gain.value = 0.55;
      s.connect(f); f.connect(sg); sg.connect(dest); s.start(t);
    });
  }

  playDoorSlam(pos = null) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dur = 0.65;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / d.length, 2.2);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 340;
    const g = this.ctx.createGain(); g.gain.setValueAtTime(0.95, t); g.gain.exponentialRampToValueAtTime(0.005, t + dur);
    s.connect(lp); lp.connect(g); g.connect(this.masterGain); s.start(t);
    this._thump(0, 0.9);
  }

  playBreakerBlackout() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    // Breaker snap
    const snap = this.ctx.createOscillator(); const sg = this.ctx.createGain();
    snap.type = 'square'; snap.frequency.setValueAtTime(900, t); snap.frequency.exponentialRampToValueAtTime(140, t + 0.06);
    sg.gain.setValueAtTime(0.35, t); sg.gain.exponentialRampToValueAtTime(0.001, t + 0.08);
    snap.connect(sg); sg.connect(this.masterGain); snap.start(t); snap.stop(t + 0.09);
    // Power-down whine
    const hum = this.ctx.createOscillator(); const hg = this.ctx.createGain();
    hum.type = 'sine'; hum.frequency.setValueAtTime(220, t); hum.frequency.exponentialRampToValueAtTime(42, t + 0.75);
    hg.gain.setValueAtTime(0.22, t); hg.gain.exponentialRampToValueAtTime(0.001, t + 0.8);
    hum.connect(hg); hg.connect(this.masterGain); hum.start(t); hum.stop(t + 0.82);
  }

  playPeekSting() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    // Dissonant sub-bass horror BOOM when killer vanishes under your beam!
    [55, 77.78, 110, 233.08].forEach((f, i) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = i < 2 ? 'sawtooth' : 'sine';
      o.frequency.setValueAtTime(f, t);
      o.frequency.exponentialRampToValueAtTime(f * 0.72, t + 1.15);
      const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 520;
      g.gain.setValueAtTime(i < 2 ? 0.28 : 0.14, t);
      g.gain.exponentialRampToValueAtTime(0.001, t + 1.2);
      o.connect(lp); lp.connect(g); g.connect(this.masterGain);
      o.start(t); o.stop(t + 1.25);
    });
  }

  playPhantomFootsteps(side = 1) {
    this.init();
    if (!this.ctx || this.muted) return;
    const dest = this.ctx.createStereoPanner ? (() => {
      const p = this.ctx.createStereoPanner(); p.pan.value = side * 0.85; p.connect(this.masterGain); return p;
    })() : this.masterGain;
    [0, 0.42, 0.86, 1.32].forEach((off) => {
      const t = this.ctx.currentTime + off;
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'triangle'; o.frequency.setValueAtTime(98, t); o.frequency.exponentialRampToValueAtTime(42, t + 0.09);
      g.gain.setValueAtTime(0.45, t); g.gain.exponentialRampToValueAtTime(0.001, t + 0.12);
      o.connect(g); g.connect(dest); o.start(t); o.stop(t + 0.14);
    });
  }

  playFoghorn() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    // Haunting Maine coastal foghorn (dissonant low brass fifth)
    [65.41, 69.30, 130.81].forEach((f, i) => {
      const o = this.ctx.createOscillator();
      const lp = this.ctx.createBiquadFilter();
      const g = this.ctx.createGain();
      o.type = 'sawtooth';
      o.frequency.setValueAtTime(f, t);
      o.frequency.exponentialRampToValueAtTime(f * 0.96, t + 3.4);
      lp.type = 'lowpass'; lp.frequency.value = 260;
      g.gain.setValueAtTime(0.001, t);
      g.gain.linearRampToValueAtTime(i === 0 ? 0.18 : 0.08, t + 0.65);
      g.gain.exponentialRampToValueAtTime(0.001, t + 3.6);
      o.connect(lp); lp.connect(g); g.connect(this.masterGain);
      o.start(t); o.stop(t + 3.7);
    });
  }

  playCannibalFeed(pos = null, gainMul = 1.0) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    let dest = this.masterGain;
    if (pos && this.ctx.createPanner) {
      const pn = this.ctx.createPanner();
      pn.panningModel = 'HRTF'; pn.refDistance = 2.0; pn.maxDistance = 18;
      pn.positionX.value = pos.x; pn.positionY.value = pos.y; pn.positionZ.value = pos.z;
      pn.connect(this.masterGain); dest = pn;
    }
    // Wet crunching noise burst
    const dur = 0.24;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.sin((i / d.length) * Math.PI);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 420 + Math.random() * 380; bp.Q.value = 2.2;
    const sg = this.ctx.createGain(); sg.gain.value = 0.35 * gainMul;
    s.connect(bp); bp.connect(sg); sg.connect(dest); s.start(t);
    // Low guttural snarl
    const o = this.ctx.createOscillator(); const og = this.ctx.createGain();
    o.type = 'sawtooth'; o.frequency.setValueAtTime(78, t); o.frequency.exponentialRampToValueAtTime(52, t + 0.32);
    const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 240;
    og.gain.setValueAtTime(0.18 * gainMul, t); og.gain.exponentialRampToValueAtTime(0.001, t + 0.34);
    o.connect(lp); lp.connect(og); og.connect(dest); o.start(t); o.stop(t + 0.36);
  }

  playHoldBreath(holding) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dur = holding ? 0.32 : 0.45;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.sin((i / d.length) * Math.PI);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = holding ? 900 : 520; bp.Q.value = 1.4;
    const g = this.ctx.createGain(); g.gain.value = holding ? 0.10 : 0.16;
    s.connect(bp); bp.connect(g); g.connect(this.masterGain); s.start(t);
  }

  playCeilingScratch(pos = null) {
    this.init();
    if (!this.ctx || this.muted) return;
    let dest = this.masterGain;
    if (pos && this.ctx.createPanner) {
      const pn = this.ctx.createPanner();
      pn.panningModel = 'HRTF'; pn.refDistance = 1.6; pn.maxDistance = 16;
      pn.positionX.value = pos.x; pn.positionY.value = pos.y; pn.positionZ.value = pos.z;
      pn.connect(this.masterGain); dest = pn;
    }
    [0, 0.22, 0.51].forEach((off) => {
      const t = this.ctx.currentTime + off;
      const dur = 0.16;
      const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
      const d = b.getChannelData(0);
      for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.sin((i / d.length) * Math.PI);
      const s = this.ctx.createBufferSource(); s.buffer = b;
      const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass';
      bp.frequency.setValueAtTime(1600, t); bp.frequency.exponentialRampToValueAtTime(2800, t + dur); bp.Q.value = 3.2;
      const g = this.ctx.createGain(); g.gain.value = 0.28;
      s.connect(bp); bp.connect(g); g.connect(dest); s.start(t);
    });
  }

  playDoorBang(pos = null) {
    this.init();
    if (!this.ctx || this.muted) return;
    let dest = this.masterGain;
    if (pos && this.ctx.createPanner) {
      const pn = this.ctx.createPanner();
      pn.panningModel = 'HRTF'; pn.refDistance = 2.0; pn.maxDistance = 18;
      pn.positionX.value = pos.x; pn.positionY.value = pos.y; pn.positionZ.value = pos.z;
      pn.connect(this.masterGain); dest = pn;
    }
    [0, 0.28, 0.58, 0.85].forEach((off) => {
      const t = this.ctx.currentTime + off;
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'triangle'; o.frequency.setValueAtTime(125, t); o.frequency.exponentialRampToValueAtTime(38, t + 0.15);
      g.gain.setValueAtTime(0.95, t); g.gain.exponentialRampToValueAtTime(0.002, t + 0.18);
      o.connect(g); g.connect(dest); o.start(t); o.stop(t + 0.2);
    });
  }

  playFloorCreak(side = 0) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dest = this.ctx.createStereoPanner ? (() => {
      const p = this.ctx.createStereoPanner(); p.pan.value = side * 0.7; p.connect(this.masterGain); return p;
    })() : this.masterGain;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'sawtooth'; o.frequency.setValueAtTime(92, t);
    o.frequency.linearRampToValueAtTime(64, t + 0.35); o.frequency.linearRampToValueAtTime(84, t + 0.62);
    const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 340;
    g.gain.setValueAtTime(0.001, t); g.gain.linearRampToValueAtTime(0.14, t + 0.12); g.gain.exponentialRampToValueAtTime(0.001, t + 0.68);
    o.connect(lp); lp.connect(g); g.connect(dest); o.start(t); o.stop(t + 0.7);
  }

  playMetallicDrag(pos = null) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    let dest = this.masterGain;
    if (pos && this.ctx.createPanner) {
      const pn = this.ctx.createPanner();
      pn.panningModel = 'HRTF'; pn.refDistance = 2.0; pn.maxDistance = 20;
      pn.positionX.value = pos.x; pn.positionY.value = pos.y; pn.positionZ.value = pos.z;
      pn.connect(this.masterGain); dest = pn;
    }
    const dur = 1.05;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.sin((i / d.length) * Math.PI);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass';
    bp.frequency.setValueAtTime(1100, t); bp.frequency.linearRampToValueAtTime(640, t + dur); bp.Q.value = 4.5;
    const g = this.ctx.createGain(); g.gain.value = 0.24;
    s.connect(bp); bp.connect(g); g.connect(dest); s.start(t);
  }

  playRadioStatic() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dur = 0.75;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * 0.45 * (Math.random() > 0.08 ? 1 : 0.1);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 1850; bp.Q.value = 1.1;
    const g = this.ctx.createGain(); g.gain.setValueAtTime(0.18, t); g.gain.exponentialRampToValueAtTime(0.002, t + dur);
    s.connect(bp); bp.connect(g); g.connect(this.masterGain); s.start(t);
  }

  // ==================== v6.0 NEW PROCEDURAL HORROR FOLEY ====================
  setAmbienceVolume(v) {
    this.ambVolume = Math.max(0, Math.min(1, v));
    if (this.ambienceGain && this.ctx) {
      this.ambienceGain.gain.setTargetAtTime(this.ambVolume * 0.34, this.ctx.currentTime, 0.05);
    }
  }

  playSwitchClick(on = true) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'square';
    o.frequency.setValueAtTime(on ? 520 : 280, t);
    o.frequency.exponentialRampToValueAtTime(on ? 980 : 120, t + 0.06);
    g.gain.setValueAtTime(0.22, t); g.gain.exponentialRampToValueAtTime(0.001, t + 0.09);
    o.connect(g); g.connect(this.masterGain); o.start(t); o.stop(t + 0.1);
  }

  playWheelchairSqueak(pos = null) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    let dest = this.masterGain;
    if (pos && this.ctx.createPanner) {
      const pn = this.ctx.createPanner();
      pn.panningModel = 'HRTF'; pn.refDistance = 2.0; pn.maxDistance = 22;
      pn.positionX.value = pos.x; pn.positionY.value = pos.y; pn.positionZ.value = pos.z;
      pn.connect(this.masterGain); dest = pn;
    }
    [0, 0.42, 0.88, 1.32].forEach((off, idx) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'sine';
      const base = 1350 + (idx % 2) * 260;
      o.frequency.setValueAtTime(base, t + off);
      o.frequency.linearRampToValueAtTime(base * 0.78, t + off + 0.24);
      g.gain.setValueAtTime(0.001, t + off);
      g.gain.linearRampToValueAtTime(0.09, t + off + 0.05);
      g.gain.exponentialRampToValueAtTime(0.001, t + off + 0.28);
      o.connect(g); g.connect(dest); o.start(t + off); o.stop(t + off + 0.30);
    });
  }

  playTwigSnap(side = 0) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dest = this.ctx.createStereoPanner ? (() => {
      const p = this.ctx.createStereoPanner(); p.pan.value = side * 0.75; p.connect(this.masterGain); return p;
    })() : this.masterGain;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * 0.08), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.exp(-i / (d.length * 0.18));
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 1850; bp.Q.value = 2.0;
    const g = this.ctx.createGain(); g.gain.value = 0.55;
    s.connect(bp); bp.connect(g); g.connect(dest); s.start(t);
  }

  playCellRattle(pos = null) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    let dest = this.masterGain;
    if (pos && this.ctx.createPanner) {
      const pn = this.ctx.createPanner();
      pn.panningModel = 'HRTF'; pn.refDistance = 2.5; pn.maxDistance = 26;
      pn.positionX.value = pos.x; pn.positionY.value = pos.y; pn.positionZ.value = pos.z;
      pn.connect(this.masterGain); dest = pn;
    }
    [0, 0.14, 0.30].forEach(off => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'square';
      o.frequency.setValueAtTime(195 + Math.random() * 60, t + off);
      o.frequency.exponentialRampToValueAtTime(72, t + off + 0.18);
      const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 680; bp.Q.value = 3.2;
      g.gain.setValueAtTime(0.32, t + off); g.gain.exponentialRampToValueAtTime(0.002, t + off + 0.22);
      o.connect(bp); bp.connect(g); g.connect(dest); o.start(t + off); o.stop(t + off + 0.24);
    });
  }

  playAlarmBeep() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    [0, 0.36].forEach(off => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'sawtooth'; o.frequency.setValueAtTime(840, t + off); o.frequency.linearRampToValueAtTime(620, t + off + 0.22);
      const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 1600;
      g.gain.setValueAtTime(0.001, t + off); g.gain.linearRampToValueAtTime(0.14, t + off + 0.03);
      g.gain.exponentialRampToValueAtTime(0.001, t + off + 0.26);
      o.connect(lp); lp.connect(g); g.connect(this.masterGain); o.start(t + off); o.stop(t + off + 0.28);
    });
  }

  playTubeStrobe() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'sawtooth'; o.frequency.value = 120;
    const lfo = this.ctx.createOscillator(); const lg = this.ctx.createGain();
    lfo.frequency.value = 18; lg.gain.value = 0.08;
    lfo.connect(lg); lg.connect(g.gain);
    g.gain.setValueAtTime(0.09, t); g.gain.exponentialRampToValueAtTime(0.001, t + 1.5);
    o.connect(g); g.connect(this.masterGain);
    o.start(t); lfo.start(t); o.stop(t + 1.55); lfo.stop(t + 1.55);
  }

  playPant(intensity = 0.5) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dur = 0.34;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.sin((i / d.length) * Math.PI);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 540; bp.Q.value = 1.6;
    const g = this.ctx.createGain(); g.gain.value = Math.min(0.24, 0.08 + intensity * 0.16);
    s.connect(bp); bp.connect(g); g.connect(this.masterGain); s.start(t);
  }

  playJump() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'sine'; o.frequency.setValueAtTime(110, t); o.frequency.exponentialRampToValueAtTime(48, t + 0.14);
    g.gain.setValueAtTime(0.20, t); g.gain.exponentialRampToValueAtTime(0.001, t + 0.16);
    o.connect(g); g.connect(this.masterGain); o.start(t); o.stop(t + 0.18);
  }

  // ==================== v7.0 WATER & TELEPORT HORROR AUDIO ====================
  playWaterSplash(big = false) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dur = big ? 0.55 : 0.22;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) {
      const env = Math.sin((i / d.length) * Math.PI) * Math.exp(-i / (d.length * (big ? 0.55 : 0.35)));
      d[i] = (Math.random() * 2 - 1) * env;
    }
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass';
    bp.frequency.setValueAtTime(big ? 420 : 820, t);
    bp.frequency.exponentialRampToValueAtTime(big ? 160 : 320, t + dur);
    bp.Q.value = big ? 1.0 : 1.8;
    const g = this.ctx.createGain(); g.gain.value = big ? 0.52 : 0.22;
    s.connect(bp); bp.connect(g); g.connect(this.masterGain); s.start(t);
  }

  playBlinkGlitch() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    // Sudden sub-bass punch
    const o = this.ctx.createOscillator(); const og = this.ctx.createGain();
    o.type = 'sawtooth'; o.frequency.setValueAtTime(92, t); o.frequency.exponentialRampToValueAtTime(28, t + 0.24);
    og.gain.setValueAtTime(0.42, t); og.gain.exponentialRampToValueAtTime(0.001, t + 0.28);
    o.connect(og); og.connect(this.masterGain); o.start(t); o.stop(t + 0.3);
    // High VHS static teleport tear
    const dur = 0.16;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * (1 - i / d.length);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const hp = this.ctx.createBiquadFilter(); hp.type = 'highpass'; hp.frequency.value = 1400;
    const sg = this.ctx.createGain(); sg.gain.value = 0.24;
    s.connect(hp); hp.connect(sg); sg.connect(this.masterGain); s.start(t);
  }

  playEmfBeep(level01 = 0.5) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'triangle';
    o.frequency.setValueAtTime(680 + level01 * 920, t);
    g.gain.setValueAtTime(0.04 + level01 * 0.06, t);
    g.gain.exponentialRampToValueAtTime(0.001, t + 0.055);
    o.connect(g); g.connect(this.masterGain); o.start(t); o.stop(t + 0.06);
  }

  // Terrifying continuous Haunted House drone + eerie detuned violin swell + random left/right whispers/screams!
  startCursedHouseBed() {
    this.init();
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    // Deep beating sub-bass horror pad (36 Hz + 54.5 Hz dissonant fifth!)
    [36, 54.5, 73.2].forEach((freq, idx) => {
      const o = this.ctx.createOscillator();
      const g = this.ctx.createGain();
      const lp = this.ctx.createBiquadFilter();
      o.type = idx === 2 ? 'sawtooth' : 'triangle';
      o.frequency.value = freq;
      lp.type = 'lowpass'; lp.frequency.value = idx === 2 ? 220 : 140;
      g.gain.value = idx === 0 ? 0.36 : (idx === 1 ? 0.18 : 0.08);
      o.connect(lp); lp.connect(g); g.connect(this.ambienceGain);
      o.start(now);
      this.ambienceNodes.push(o);
    });
    // Eerie random background voice/screech loop panning LEFT & RIGHT!
    const scaryPool = ['sfx_sister_chant', 'key_whisper', 'taunt_stalker', 'sfx_stalker_breath', 'laugh_martha', 'scream_1', 'scream_2', 'sfx_poppet_giggle'];
    const tm = setInterval(() => {
      if (!this.ctx || this.muted || !this.ambienceNodes.length) return;
      const side = Math.random() < 0.5 ? -1 : 1;
      const r = Math.random();
      if (r < 0.48) {
        // Distant haunting voice / chant / whisper from left or right!
        const clip = scaryPool[Math.floor(Math.random() * scaryPool.length)];
        this.playVoice(clip, { priority: 0, cooldown: 5.5, stereoPan: side * 0.85, gain: 0.62, showSub: false });
      } else if (r < 0.78) {
        // Eerie bowed metal screech swell
        const t = this.ctx.currentTime;
        const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
        const pan = this.ctx.createStereoPanner ? this.ctx.createStereoPanner() : null;
        o.type = 'sawtooth';
        const f0 = 380 + Math.random() * 440;
        o.frequency.setValueAtTime(f0, t);
        o.frequency.exponentialRampToValueAtTime(f0 * (Math.random() < 0.5 ? 0.62 : 1.38), t + 2.4);
        const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = f0 * 1.2; bp.Q.value = 6.0;
        g.gain.setValueAtTime(0.001, t); g.gain.linearRampToValueAtTime(0.11, t + 0.9); g.gain.exponentialRampToValueAtTime(0.001, t + 2.6);
        o.connect(bp); bp.connect(g);
        if (pan) { pan.pan.value = side * 0.85; g.connect(pan); pan.connect(this.masterGain); } else g.connect(this.masterGain);
        o.start(t); o.stop(t + 2.7);
      } else {
        this.playFloorCreak(side);
      }
    }, 4400);
    this.ambienceTimers.push(tm);
  }

  // ==================== v9.0 USA / MALL HAUNTED HOUSE ATTRACTION AUDIO ====================
  playTicketChime() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    // Vintage metallic ticket-booth bell + turnstile clack
    [1318.5, 1760.0].forEach((f, idx) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = 'sine'; o.frequency.value = f;
      g.gain.setValueAtTime(0.24, t + idx * 0.08);
      g.gain.exponentialRampToValueAtTime(0.001, t + idx * 0.08 + 0.45);
      o.connect(g); g.connect(this.masterGain); o.start(t + idx * 0.08); o.stop(t + idx * 0.08 + 0.48);
    });
  }

  playAirBlast(side = 0) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dur = 0.42;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / d.length, 1.3);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const hp = this.ctx.createBiquadFilter(); hp.type = 'highpass'; hp.frequency.value = 1800;
    const g = this.ctx.createGain(); g.gain.setValueAtTime(0.65, t); g.gain.exponentialRampToValueAtTime(0.005, t + dur);
    const pan = this.ctx.createStereoPanner ? this.ctx.createStereoPanner() : null;
    s.connect(hp); hp.connect(g);
    if (pan) { pan.pan.value = Math.max(-1, Math.min(1, side * 0.92)); g.connect(pan); pan.connect(this.masterGain); }
    else g.connect(this.masterGain);
    s.start(t);
  }

  playChainsawRev(side = 0) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dest = this.ctx.createStereoPanner ? (() => {
      const p = this.ctx.createStereoPanner(); p.pan.value = Math.max(-1, Math.min(1, side * 0.9)); p.connect(this.masterGain); return p;
    })() : this.masterGain;
    // Sputtering distorted saw engine rev!
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    const lfo = this.ctx.createOscillator(); const lg = this.ctx.createGain();
    o.type = 'sawtooth';
    o.frequency.setValueAtTime(68, t);
    o.frequency.exponentialRampToValueAtTime(175, t + 0.35);
    o.frequency.exponentialRampToValueAtTime(92, t + 0.65);
    o.frequency.exponentialRampToValueAtTime(215, t + 1.05);
    o.frequency.exponentialRampToValueAtTime(62, t + 1.45);
    lfo.type = 'square'; lfo.frequency.value = 26; lg.gain.value = 28;
    lfo.connect(lg); lg.connect(o.frequency);
    const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 880;
    g.gain.setValueAtTime(0.001, t);
    g.gain.linearRampToValueAtTime(0.42, t + 0.08);
    g.gain.exponentialRampToValueAtTime(0.005, t + 1.5);
    o.connect(lp); lp.connect(g); g.connect(dest);
    o.start(t); lfo.start(t); o.stop(t + 1.52); lfo.stop(t + 1.52);
  }

  playAttractionSiren(side = 0) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dest = this.ctx.createStereoPanner ? (() => {
      const p = this.ctx.createStereoPanner(); p.pan.value = Math.max(-1, Math.min(1, side * 0.7)); p.connect(this.masterGain); return p;
    })() : this.masterGain;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    o.type = 'sawtooth';
    o.frequency.setValueAtTime(520, t);
    o.frequency.linearRampToValueAtTime(920, t + 0.32);
    o.frequency.linearRampToValueAtTime(480, t + 0.68);
    const bp = this.ctx.createBiquadFilter(); bp.type = 'bandpass'; bp.frequency.value = 720; bp.Q.value = 2.0;
    g.gain.setValueAtTime(0.22, t); g.gain.exponentialRampToValueAtTime(0.002, t + 0.75);
    o.connect(bp); bp.connect(g); g.connect(dest); o.start(t); o.stop(t + 0.78);
  }

  // Nonstop USA / Mall Haunted House attraction soundscape!
  // Booming club-horror sub-bass + echoing distant screams/laughs + chainsaw revs + air blasts!
  startMallScareBed() {
    this.init();
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    // Heavy booming sub-bass attraction rumble
    [34, 51, 68.5].forEach((freq, idx) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      const lp = this.ctx.createBiquadFilter();
      o.type = idx === 2 ? 'sawtooth' : 'sine';
      o.frequency.value = freq;
      lp.type = 'lowpass'; lp.frequency.value = idx === 2 ? 190 : 120;
      g.gain.value = idx === 0 ? 0.40 : (idx === 1 ? 0.22 : 0.10);
      o.connect(lp); lp.connect(g); g.connect(this.ambienceGain);
      o.start(now);
      this.ambienceNodes.push(o);
    });
    // Nonstop layered distant attraction screams, maniacal laughs, chainsaws & air-blasts panning L/R!
    const crowdPool = ['scream_1', 'scream_2', 'laugh_jester', 'laugh_martha', 'sfx_jester_laugh', 'sfx_martha_cackle', 'sfx_poppet_giggle', 'sfx_butcher_roar', 'sfx_sister_chant', 'taunt_stalker'];
    const tm = setInterval(() => {
      if (!this.ctx || this.muted || !this.ambienceNodes.length) return;
      const side = Math.random() < 0.5 ? -1 : 1;
      const r = Math.random();
      if (r < 0.56) {
        const clip = crowdPool[Math.floor(Math.random() * crowdPool.length)];
        this.playVoice(clip, { priority: 0, cooldown: 3.4, stereoPan: side * 0.88, gain: 0.58, showSub: false });
      } else if (r < 0.74) {
        this.playChainsawRev(side * 0.65);
      } else if (r < 0.88) {
        this.playAirBlast(side);
      } else {
        this.playAttractionSiren(side);
      }
    }, 3100);
    this.ambienceTimers.push(tm);
  }

  // ==================== v10.0 NEXTBOT CHASE SANDBOX AUDIO ====================
  playRageAlarm(side = 0) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const dest = this.ctx.createStereoPanner ? (() => {
      const p = this.ctx.createStereoPanner(); p.pan.value = Math.max(-1, Math.min(1, side * 0.6)); p.connect(this.masterGain); return p;
    })() : this.masterGain;
    [110, 233.08, 466.16, 932.33].forEach((f, idx) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      o.type = idx < 2 ? 'sawtooth' : 'square';
      o.frequency.setValueAtTime(f, t);
      o.frequency.exponentialRampToValueAtTime(f * (idx % 2 === 0 ? 1.48 : 0.72), t + 0.85);
      g.gain.setValueAtTime(idx < 2 ? 0.28 : 0.10, t);
      g.gain.exponentialRampToValueAtTime(0.001, t + 0.9);
      o.connect(g); g.connect(dest); o.start(t); o.stop(t + 0.94);
    });
    this.playVoice('scream_1', { priority: 3, cooldown: 0.6, stereoPan: side * 0.7, gain: 0.96, showSub: false });
  }

  startNextbotStreetBed() {
    this.init();
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    // Gritty outdoor city wind + tense low pulse
    [40, 60.2].forEach((freq, idx) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      const lp = this.ctx.createBiquadFilter();
      o.type = 'sawtooth'; o.frequency.value = freq;
      lp.type = 'lowpass'; lp.frequency.value = idx === 0 ? 115 : 185;
      g.gain.value = idx === 0 ? 0.22 : 0.08;
      o.connect(lp); lp.connect(g); g.connect(this.ambienceGain);
      o.start(now); this.ambienceNodes.push(o);
    });
    const chasePool = ['scream_1', 'scream_2', 'sfx_stalker_breath', 'sfx_butcher_roar'];
    const tm = setInterval(() => {
      if (!this.ctx || this.muted || !this.ambienceNodes.length) return;
      const side = Math.random() < 0.5 ? -1 : 1;
      const clip = chasePool[Math.floor(Math.random() * chasePool.length)];
      this.playVoice(clip, { priority: 0, cooldown: 5.5, stereoPan: side * 0.82, gain: 0.45, showSub: false });
    }, 6200);
    this.ambienceTimers.push(tm);
  }

  // ==================== v12.0 VICE NIGHT: SYNTH HORROR + V8 MUSCLE CAR ====================
  playCarEngineRev(speedRatio = 0.5) {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
    const lp = this.ctx.createBiquadFilter();
    o.type = 'sawtooth';
    const f = 54 + Math.min(1.0, Math.abs(speedRatio)) * 88;
    o.frequency.setValueAtTime(f, t);
    o.frequency.linearRampToValueAtTime(f * 1.18, t + 0.14);
    lp.type = 'lowpass'; lp.frequency.value = 260 + Math.abs(speedRatio) * 420;
    g.gain.setValueAtTime(0.08, t); g.gain.exponentialRampToValueAtTime(0.002, t + 0.18);
    o.connect(lp); lp.connect(g); g.connect(this.masterGain);
    o.start(t); o.stop(t + 0.20);
  }

  playCarImpact() {
    this.init();
    if (!this.ctx || this.muted) return;
    const t = this.ctx.currentTime;
    this._thump(0, 0.95);
    const dur = 0.35;
    const b = this.ctx.createBuffer(1, Math.floor(this.ctx.sampleRate * dur), this.ctx.sampleRate);
    const d = b.getChannelData(0);
    for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / d.length, 1.8);
    const s = this.ctx.createBufferSource(); s.buffer = b;
    const lp = this.ctx.createBiquadFilter(); lp.type = 'lowpass'; lp.frequency.value = 620;
    const g = this.ctx.createGain(); g.gain.setValueAtTime(0.65, t); g.gain.exponentialRampToValueAtTime(0.01, t + dur);
    s.connect(lp); lp.connect(g); g.connect(this.masterGain); s.start(t);
  }

  startViceSynthBed() {
    this.init();
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    // Dark 80s Miami Vice synth-bass drone (D1 + A1 + minor F2)
    [36.71, 55.0, 87.31].forEach((freq, idx) => {
      const o = this.ctx.createOscillator(); const g = this.ctx.createGain();
      const lp = this.ctx.createBiquadFilter();
      o.type = 'sawtooth'; o.frequency.value = freq;
      lp.type = 'lowpass'; lp.frequency.value = idx === 2 ? 240 : 145;
      g.gain.value = idx === 0 ? 0.28 : (idx === 1 ? 0.14 : 0.06);
      o.connect(lp); lp.connect(g); g.connect(this.ambienceGain);
      o.start(now); this.ambienceNodes.push(o);
    });
    // Rain + occasional distant Miami police siren & street scream
    const tm = setInterval(() => {
      if (!this.ctx || this.muted || !this.ambienceNodes.length) return;
      const side = Math.random() < 0.5 ? -1 : 1;
      const r = Math.random();
      if (r < 0.45) {
        this.playAttractionSiren(side * 0.75);
      } else {
        const clip = Math.random() < 0.5 ? 'scream_1' : 'sfx_butcher_roar';
        this.playVoice(clip, { priority: 0, cooldown: 5.0, stereoPan: side * 0.85, gain: 0.48, showSub: false });
      }
    }, 5200);
    this.ambienceTimers.push(tm);
  }
}

window.NP_AUDIO = new HorrorAudioManager();
