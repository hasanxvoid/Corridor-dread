// NIGHTMARE: THE FORGOTTEN PLACES (v6.0) — Main Game Director
// Full 5-level campaign progression, checkpoints, multiple endings, 1P/3P camera toggle,
// Walk/Run/Crouch/Crawl/Jump, Interactive Swinging Doors, Power Breakers, Fear FX & Settings.

class NightmarePartyGame {
  constructor() {
    this.mode = 'STORY';
    this.pack = 'CAMPAIGN'; // CAMPAIGN | CLASSIC
    this.difficulty = 'NORMAL';
    this.selectedSurvivorId = localStorage.getItem('np_survivor') || 'ethan';
    this.rotMode = localStorage.getItem('np_rot_mode') || 'AUTO';
    this.activeRotDeg = 0;
    this.lookSens = parseFloat(localStorage.getItem('np_sens') || '1.0');
    this.invertY = localStorage.getItem('np_inverty') === '1';
    this.defaultThirdPerson = localStorage.getItem('np_cam_v8') === '3P';
    this.showSubtitles = localStorage.getItem('np_subs') === '1';
    this.ambVolume = parseFloat(localStorage.getItem('np_amb_vol') || '0.85');
    this.bestChase = parseFloat(localStorage.getItem('np_best_chase') || '0');
    this.dashTimer = 0;
    this.dashCd = 0;
    this.shortsMode = false;
    this.xp = parseInt(localStorage.getItem('np_xp') || '0', 10);
    this.cleared = JSON.parse(localStorage.getItem('np_cleared') || '[]');
    this.checkpoint = JSON.parse(localStorage.getItem('np_checkpoint') || 'null');

    this.isTouchDevice = ('ontouchstart' in window) || /Android|iPhone|iPad|iPod|Mobile/i.test(navigator.userAgent);

    this.engine = null;
    this.running = false;
    this.paused = false;
    this.currentChapter = null;
    this.sessionTime = 0;
    this.lastPantTime = 0;

    this.state = {
      survivorData: window.NP_getSurvivor(this.selectedSurvivorId),
      effectiveMode: 'STORY',
      player: {
        x: 0, y: 0, z: 16.5, yaw: 0, pitch: 0,
        hp: 100, stamina: 100, battery: 100,
        flashlightOn: true, sprinting: false, sprintLocked: false,
        crouching: false, crawling: false, hiding: false, moving: false,
        breathHeld: false, jumpY: 0, jumpVel: 0,
        weapon: 'none', ammo: { shotgun: 0, flare: 0, taserCd: 0 }
      },
      killers: [],
      keysCollected: 0, keysNeeded: 3,
      notesFound: 0, totalNotes: 3,
      breakerOn: false,
      danger01: 0, flickerBoost: 0,
      muzzleFlash: 0, recoil: 0,
      camShake: 0, turnAnim: 0,
      killAnim: null,
      stormTimer: 9,
      blackoutActive: false
    };

    this.keysDown = {};
    this.joy = { x: 0, y: 0 };
    this.joyTouchId = null;
    this.lookTouchId = null;
    this.lastLook = { x: 0, y: 0 };
    this._subTimer = null;
    this._introTimer = null;
    this._ambushTimer = null;
  }

  init() {
    window.NP_showSubtitle = (s, t) => this.showSubtitle(s, t);
    this.engine = new window.HorrorPBREngine(document.getElementById('gl-canvas'));
    this.engine.thirdPerson = this.defaultThirdPerson;
    this.engine.quality = localStorage.getItem('np_quality') || 'HIGH';

    this._applyRotation();
    window.addEventListener('resize', () => this._applyRotation());

    this._renderSurvivors();
    this._renderChapters();
    this._updateRankUI();
    this._updateContinueBtn();
    this._updateTextBtn();
    this._updateCamBtn();
    this._bindControls();

    const params = new URLSearchParams(window.location.search);
    if (params.get('survivor')) this.selectSurvivor(params.get('survivor'));
    if (params.get('rot')) this.setRotationMode(params.get('rot'));
    if (params.get('tp') === '1') { this.engine.thirdPerson = true; this._updateCamBtn(); }
    if (params.get('subs') === '1') { this.showSubtitles = true; this._updateTextBtn(); }
    if (params.get('skipIntro') === '1') this.finishIntro();
    if (params.get('chapter')) {
      setTimeout(() => this.launchChapter(params.get('chapter'), true), 180);
    }

    this._lastNow = performance.now();
    const loop = (now) => {
      const dt = Math.min(0.05, (now - this._lastNow) / 1000);
      this._lastNow = now;
      if (this.running && !this.paused) {
        this.update(dt, now / 1000);
        this.engine.render(this.state, now / 1000, dt);
      }
      requestAnimationFrame(loop);
    };
    requestAnimationFrame(loop);
  }

  // ==================== SCREEN ROTATOR ====================
  cycleRotation() {
    window.NP_AUDIO.playClick();
    const order = ['AUTO', 'LANDSCAPE_R', 'PORTRAIT', 'LANDSCAPE_L'];
    this.setRotationMode(order[(order.indexOf(this.rotMode) + 1) % order.length]);
  }

  setRotationMode(mode) {
    this.rotMode = mode;
    localStorage.setItem('np_rot_mode', mode);
    if (mode === 'LANDSCAPE_R' || mode === 'LANDSCAPE_L') {
      if (document.documentElement.requestFullscreen && !document.fullscreenElement) {
        document.documentElement.requestFullscreen().catch(() => {});
      }
      if (screen.orientation && screen.orientation.lock) {
        screen.orientation.lock(mode === 'LANDSCAPE_R' ? 'landscape-primary' : 'landscape-secondary').catch(() => {});
      }
    } else if (mode === 'PORTRAIT' && screen.orientation && screen.orientation.lock) {
      screen.orientation.lock('portrait-primary').catch(() => {});
    } else if (screen.orientation && screen.orientation.unlock) {
      try { screen.orientation.unlock(); } catch (e) {}
    }
    this._applyRotation();
  }

  _applyRotation() {
    document.body.classList.remove('rot-90', 'rot-270');
    this.activeRotDeg = 0;
    const isPort = window.innerHeight > window.innerWidth;
    if (this.rotMode === 'LANDSCAPE_R' && isPort) { document.body.classList.add('rot-90'); this.activeRotDeg = 90; }
    else if (this.rotMode === 'LANDSCAPE_L' && isPort) { document.body.classList.add('rot-270'); this.activeRotDeg = 270; }
    const lbl = { AUTO: 'AUTO', LANDSCAPE_R: 'LAND ↻', PORTRAIT: 'PORT ▯', LANDSCAPE_L: 'LAND ↺' }[this.rotMode] || 'ROT';
    document.querySelectorAll('.rot-label').forEach(el => { el.textContent = lbl; });
    if (this.engine) setTimeout(() => this.engine.resize(this.engine.canvas.clientWidth, this.engine.canvas.clientHeight), 60);
  }

  mapPt(cx, cy) {
    const W = window.innerWidth, H = window.innerHeight;
    if (this.activeRotDeg === 90) return { x: cy, y: W - cx };
    if (this.activeRotDeg === 270) return { x: H - cy, y: cx };
    return { x: cx, y: cy };
  }

  // ==================== PROLOGUE INTRO ====================
  playIntro() {
    window.NP_AUDIO.init();
    window.NP_AUDIO.playThunder();
    window.NP_AUDIO.playVoice('intro_vo', { priority: 2, cooldown: 1.0, showSub: false });
    document.getElementById('intro-cap').textContent = '“02:14 AM. The front door slams shut behind you. Something is breathing on both sides of the hall.”';
    clearTimeout(this._introTimer);
    this._introTimer = setTimeout(() => this.finishIntro(), 11000);
  }

  replayIntro() {
    document.getElementById('menu-screen').classList.add('hidden');
    document.getElementById('intro-overlay').classList.remove('hidden');
    this.playIntro();
  }

  finishIntro() {
    clearTimeout(this._introTimer);
    window.NP_AUDIO.stopAllVoices();
    document.getElementById('intro-overlay').classList.add('hidden');
    document.getElementById('menu-screen').classList.remove('hidden');
    this._renderChapters();
    this._updateContinueBtn();
  }

  // ==================== MAIN MENU: NEW GAME / CONTINUE / PACKS / EXIT ====================
  newGame() {
    this.checkpoint = null;
    localStorage.removeItem('np_checkpoint');
    this.launchChapter('vice_city');
  }

  continueGame() {
    if (this.checkpoint && this.checkpoint.chapterId) {
      this.launchChapter(this.checkpoint.chapterId, false, this.checkpoint);
      return;
    }
    // Otherwise launch the furthest unlocked campaign level
    const camp = window.NP_CHAPTERS.filter(c => c.pack === 'CAMPAIGN');
    let target = camp[0];
    for (const c of camp) {
      if (this._isUnlocked(c)) target = c;
    }
    this.launchChapter(target.id);
  }

  exitGame() {
    window.NP_AUDIO.playClick();
    if (document.fullscreenElement && document.exitFullscreen) {
      document.exitFullscreen().catch(() => {});
    }
    this.replayIntro();
    this.showSubtitle('EXIT', 'Session saved. Close tab or app to leave.');
  }

  setPack(pack) {
    window.NP_AUDIO.playClick();
    this.pack = pack;
    document.getElementById('tab-campaign').classList.toggle('active', pack === 'CAMPAIGN');
    document.getElementById('tab-classic').classList.toggle('active', pack === 'CLASSIC');
    this._renderChapters();
  }

  _isUnlocked(ch) {
    if (!ch.unlockReq) return true;
    return this.cleared.includes(ch.unlockReq);
  }

  _updateContinueBtn() {
    const btn = document.getElementById('btn-continue');
    if (!btn) return;
    if (this.checkpoint && this.checkpoint.chapterId) {
      const ch = window.NP_getChapter(this.checkpoint.chapterId);
      btn.textContent = `⏭ CONTINUE (${ch.title.split(' ')[0]})`;
    } else {
      btn.textContent = `⏭ CONTINUE`;
    }
  }

  _renderSurvivors() {
    const strip = document.getElementById('survivor-strip');
    strip.innerHTML = window.NP_SURVIVORS.map(sv => `
      <div class="sv-card ${sv.id === this.selectedSurvivorId ? 'selected' : ''}" onclick="NP_GAME.selectSurvivor('${sv.id}')">
        <img src="${sv.portrait}" alt="${sv.name}" />
        <div>
          <div class="sv-name">${sv.name}</div>
          <div class="sv-role">${sv.role}</div>
          <div class="sv-perk">${sv.perk}</div>
        </div>
      </div>
    `).join('');
    document.getElementById('sv-selected-label').textContent = window.NP_getSurvivor(this.selectedSurvivorId).name;
  }

  selectSurvivor(id) {
    window.NP_AUDIO.playClick();
    this.selectedSurvivorId = id;
    localStorage.setItem('np_survivor', id);
    this.state.survivorData = window.NP_getSurvivor(id);
    this._renderSurvivors();
  }

  _renderChapters() {
    const grid = document.getElementById('chapter-grid');
    const list = window.NP_CHAPTERS.filter(c => (c.pack || 'CLASSIC') === this.pack);
    grid.innerHTML = list.map(ch => {
      const unlocked = this._isUnlocked(ch);
      const isCleared = this.cleared.includes(ch.id);
      const tag = isCleared
        ? `<div class="ch-clear-tag">✓ CLEARED</div>`
        : (!unlocked ? `<div class="ch-lock-tag">🔒 CLEAR LEVEL ${(ch.levelNum || 2) - 1} FIRST</div>` : '');
      return `
        <div class="ch-card ${!unlocked ? 'locked' : ''} ${isCleared ? 'cleared' : ''}" style="border-color:${ch.accent}" onclick="NP_GAME.tryLaunchChapter('${ch.id}')">
          <img src="${ch.card}" alt="${ch.title}" />
          <div style="flex:1;">
            <div class="ch-badge">${ch.badge}</div>
            <div class="ch-title">${ch.title}</div>
            <div class="ch-sub">${ch.subtitle}</div>
            ${tag}
          </div>
        </div>
      `;
    }).join('');
  }

  tryLaunchChapter(chapterId) {
    const ch = window.NP_getChapter(chapterId);
    if (!this._isUnlocked(ch)) {
      window.NP_AUDIO.playClick();
      this.openLockedModal(ch);
      return;
    }
    this.launchChapter(chapterId);
  }

  openLockedModal(ch) {
    const req = window.NP_getChapter(ch.unlockReq);
    document.getElementById('modal-title').textContent = '🔒 LEVEL LOCKED';
    document.getElementById('modal-close').classList.remove('hidden');
    document.getElementById('modal-close').onclick = () => this.closeModal();
    document.getElementById('modal-body').innerHTML = `
      <div style="text-align:center;padding:12px;">
        <p style="font-size:14px;color:#e5e7eb;margin-bottom:14px;">Complete <b>${req.badge} — ${req.title}</b> first to unlock <b>${ch.title}</b>.</p>
        <div style="display:flex;gap:8px;justify-content:center;flex-wrap:wrap;">
          <button class="btn-red" onclick="NP_GAME.launchChapter('${req.id}')">▶ PLAY ${req.title}</button>
          <button class="btn-dark" onclick="NP_GAME.closeModal()">OK</button>
        </div>
      </div>
    `;
    document.getElementById('modal-root').classList.remove('hidden');
  }

  _updateRankUI() {
    const r = this.xp >= 1500 ? 'NIGHTMARE HUNTER' : (this.xp >= 600 ? 'INVESTIGATOR' : 'ROOKIE');
    const campList = window.NP_CHAPTERS.filter(c => c.pack === 'CAMPAIGN');
    const campCleared = campList.filter(c => this.cleared.includes(c.id)).length;
    document.getElementById('rank-label').textContent = `${r} • ${this.xp} XP • ${campCleared}/${campList.length} • v${window.NP_VERSION}`;
  }

  setMode(m) {
    window.NP_AUDIO.playClick();
    this.mode = m;
    document.querySelectorAll('#mode-grid .sel-btn').forEach(b => b.classList.toggle('active-amber', b.dataset.mode === m));
  }

  setDifficulty(d) {
    window.NP_AUDIO.playClick();
    this.difficulty = d;
    document.querySelectorAll('#diff-grid .sel-btn').forEach(b => b.classList.toggle('active-red', b.dataset.diff === d));
  }

  // ==================== LAUNCH 3D CHAPTER ====================
  launchChapter(chapterId, bypassLock = false, restoreCheckpoint = null) {
    const ch = window.NP_getChapter(chapterId);
    if (!bypassLock && !this._isUnlocked(ch)) {
      this.openLockedModal(ch);
      return;
    }

    clearTimeout(this._ambushTimer);
    window.NP_AUDIO.init();
    window.NP_AUDIO.setAmbienceVolume(this.ambVolume);
    window.NP_AUDIO.stopAllVoices();
    window.NP_AUDIO.playClick();
    this.closeModal();

    this.currentChapter = ch;
    this.state.effectiveMode = chapterId === 'cursed_house_explore' ? 'EXPLORE' : (this.mode || 'STORY');
    this.state.survivorData = window.NP_getSurvivor(this.selectedSurvivorId);
    this.sessionTime = 0;

    document.getElementById('intro-overlay').classList.add('hidden');
    document.getElementById('menu-screen').classList.add('hidden');
    document.getElementById('game-screen').classList.remove('hidden');
    document.getElementById('closet-overlay').classList.add('hidden');

    const keysNeeded = ch.keysNeeded !== undefined ? ch.keysNeeded : 3;
    const info = window.WorldBuilder.build(this.engine, ch, keysNeeded);
    this._enteredCurtain = false;
    this.state.scareCount = 0;
    this.state.scareTotal = (this.engine.scareZones || []).length;
    this.state.cctvView = null;
    this.cctvIdx = -1;
    const cbtn = document.getElementById('btn-cctv');
    if (cbtn) {
      cbtn.classList.toggle('hidden', !ch.isNightShift);
      cbtn.classList.add('off');
    }

    const sv = this.state.survivorData.stats;
    const p = this.state.player;
    p.x = restoreCheckpoint ? restoreCheckpoint.x : info.spawn.x;
    p.y = restoreCheckpoint ? restoreCheckpoint.y : info.spawn.y;
    p.z = restoreCheckpoint ? restoreCheckpoint.z : info.spawn.z;
    p.yaw = info.spawn.yaw || 0; p.pitch = 0;
    p.hp = restoreCheckpoint ? (restoreCheckpoint.hp || 100) : 100;
    p.stamina = sv.maxStamina; p.battery = 100;
    p.flashlightOn = !ch.isOutdoor; p.sprinting = false; p.sprintLocked = false;
    p.crouching = false; p.crawling = false; p.hiding = false; p.breathHeld = false;
    p.jumpY = 0; p.jumpVel = 0;
    document.getElementById('btn-sprint').classList.remove('on');
    this._updateStanceUI();
    this._updateCamBtn();
    this._updateTextBtn();

    let killerIds = this.state.effectiveMode === 'EXPLORE' ? [] : [...ch.killers];
    if (this.state.effectiveMode === 'NIGHTMARE' && killerIds.length < 2) killerIds.push('stalker');

    const diffMult = { EASY: 0.78, NORMAL: 0.96, HARD: 1.14, NIGHTMARE: 1.28 }[this.difficulty] || 1.0;
    this.state.killers = killerIds.map((kid, idx) => {
      const kData = window.NP_getKiller(kid);
      const sp = info.killerSpawns[idx % info.killerSpawns.length];
      return {
        data: kData, x: sp.x, y: sp.y, z: sp.z, facingYaw: 0,
        hp: kData.hp, speed: kData.speed * diffMult,
        aiState: (ch.immediateAttack && !ch.isAttraction && !kData.rageOnLook && this.state.effectiveMode !== 'EXPLORE') ? 'CHASE' : 'PATROL',
        enraged: !kData.rageOnLook && !!ch.isSandbox,
        stunTimer: 0, hitFlash: 0, dead: false, sawPlayerHide: false,
        patrolTarget: { x: sp.x, z: sp.z }, waypoints: info.waypoints,
        path: [], pathTimer: 0, voiceCooldown: 4 + idx * 4, seed: idx * 1.9
      };
    });

    this.state.keysCollected = restoreCheckpoint ? (restoreCheckpoint.keysCollected || 0) : 0;
    this.state.keysNeeded = keysNeeded;
    this.state.notesFound = 0;
    this.state.totalNotes = this.engine.props.filter(pr => pr.type === 'note').length;
    this.state.breakerOn = restoreCheckpoint ? !!restoreCheckpoint.breakerOn : !ch.hasBreaker;
    this.state.killAnim = null;
    this.state.camShake = 0;
    this.state.danger01 = 0;
    this.state.blackoutActive = false;

    // If restoring checkpoint, hide already collected keys
    if (restoreCheckpoint && this.state.keysCollected > 0) {
      let rem = this.state.keysCollected;
      for (const pr of this.engine.props) {
        if (pr.type === 'key' && rem > 0) { pr.collected = true; rem--; }
      }
    }

    if (window.SuspenseDirector) window.SuspenseDirector.reset();

    document.getElementById('hud-ch-title').textContent = `${ch.badge} • 🟡 UNEASY`;
    this._updateObjectiveHUD();

    window.NP_AUDIO.startChapterAmbience(ch.ambience);
    window.NP_AUDIO.playVoice(ch.introVo, { priority: 1, cooldown: 2.0, gain: 0.92, showSub: false });
    if (ch.hasBreaker && !this.state.breakerOn) {
      this.showSubtitle(ch.title, 'Power is OUT. Flip the wall Breaker Switch, grab the keys, and survive.');
    }

    // Immediate entry ambush scare for THE CURSED HOUSE!
    if (ch.theme === 'cursed_house' && ch.immediateAttack && this.state.effectiveMode !== 'EXPLORE') {
      this._ambushTimer = setTimeout(() => {
        if (!this.running || this.paused || !this.currentChapter || this.currentChapter.theme !== 'cursed_house') return;
        const side = Math.random() < 0.5 ? -1 : 1;
        window.NP_AUDIO.playDoorSlam({ x: p.x, y: p.y + 1.2, z: p.z + 2.5 });
        window.NP_AUDIO.playVoice(Math.random() < 0.5 ? 'scream_1' : 'laugh_martha', {
          priority: 2, cooldown: 0.5, stereoPan: side * 0.9, gain: 0.95, showSub: false
        });
        this.state.camShake = Math.max(this.state.camShake || 0, 0.45);
        this.engine.strobeOverride = 1.4;
        if (navigator.vibrate) navigator.vibrate([120, 50, 180]);
        this.showSubtitle(side < 0 ? 'LEFT HALL' : 'RIGHT HALL', 'DOOR SLAMMED! Something lunged from the side!');
      }, 1100);
    }

    this.running = true;
    this.paused = false;
  }

  _saveCheckpoint() {
    if (!this.currentChapter) return;
    const p = this.state.player;
    this.checkpoint = {
      chapterId: this.currentChapter.id,
      x: p.x, y: p.y, z: p.z, hp: p.hp,
      keysCollected: this.state.keysCollected,
      breakerOn: this.state.breakerOn
    };
    localStorage.setItem('np_checkpoint', JSON.stringify(this.checkpoint));
    this._updateContinueBtn();
  }

  // ==================== MAIN UPDATE LOOP ====================
  update(dt, nowSec) {
    const p = this.state.player;
    const sv = this.state.survivorData.stats;
    this.sessionTime += dt;

    // REC timer
    const mm = String(Math.floor(this.sessionTime / 60)).padStart(2, '0');
    const ss = String(Math.floor(this.sessionTime % 60)).padStart(2, '0');
    const recEl = document.getElementById('hud-rec-time');
    if (recEl) recEl.textContent = `${mm}:${ss}`;

    if (this.state.camShake > 0) this.state.camShake = Math.max(0, this.state.camShake - dt * 2.5);

    // Jump physics
    if (p.jumpY > 0 || p.jumpVel > 0) {
      p.jumpY += p.jumpVel * dt;
      p.jumpVel -= 14.5 * dt;
      if (p.jumpY <= 0) { p.jumpY = 0; p.jumpVel = 0; }
    }

    // Active 3D Kill / Jumpscare Camera-Lock
    if (this.state.killAnim && this.state.killAnim.active) {
      const ka = this.state.killAnim;
      ka.timer += dt;
      ka.progress = Math.min(1, ka.timer / ka.duration);
      this.state.camShake = 1.4;
      const k = ka.killer;
      const dist = k.data.rigType === 'poppet' ? 0.72 : (k.data.rigType === 'hollow' ? 1.05 : 0.88);
      k.x = p.x - Math.sin(p.yaw) * dist;
      k.z = p.z - Math.cos(p.yaw) * dist;
      k.y = k.data.rigType === 'poppet' ? p.y + 0.55 : p.y;
      k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);
      k.aiState = 'GRAB_KILL';

      document.getElementById('horror-vignette').style.boxShadow = `inset 0 0 135px rgba(200, 12, 12, ${(0.55 + ka.progress * 0.42).toFixed(2)})`;
      if (ka.timer >= ka.duration) {
        this.state.killAnim = null;
        this.running = false;
        this.openDeathScreen(k);
      }
      return;
    }

    if (this.state.turnAnim > 0) {
      const st = Math.min(this.state.turnAnim, dt * Math.PI * 5.0);
      p.yaw += st; this.state.turnAnim -= st;
    }

    if (this.currentChapter.hasStorm) {
      this.state.stormTimer -= dt;
      if (this.state.stormTimer <= 0) {
        this.state.stormTimer = 10 + Math.random() * 14;
        this.engine.lightning = 1.0;
        window.NP_AUDIO.playThunder();
      }
    }

    // Movement (Walk / Sprint / Crouch / Crawl)
    let fwd = -this.joy.y, strafe = this.joy.x;
    if (this.keysDown['KeyW'] || this.keysDown['ArrowUp']) fwd += 1;
    if (this.keysDown['KeyS'] || this.keysDown['ArrowDown']) fwd -= 1;
    if (this.keysDown['KeyD'] || this.keysDown['ArrowRight']) strafe += 1;
    if (this.keysDown['KeyA'] || this.keysDown['ArrowLeft']) strafe -= 1;
    const mag = Math.hypot(fwd, strafe);
    if (mag > 1) { fwd /= mag; strafe /= mag; }

    p.moving = !p.hiding && mag > 0.08;
    p.sprinting = (this.keysDown['ShiftLeft'] || this.keysDown['ShiftRight'] || p.sprintLocked) && p.moving && !p.crouching && !p.crawling && p.stamina > 3;

    if (p.sprinting) {
      p.stamina = Math.max(0, p.stamina - dt * 19);
      if (p.stamina <= 1) { p.sprintLocked = false; document.getElementById('btn-sprint').classList.remove('on'); }
    } else {
      p.stamina = Math.min(sv.maxStamina, p.stamina + dt * sv.staminaRegen);
    }

    // Realistic exhausted / scared panting
    if ((p.stamina < sv.maxStamina * 0.28 || this.state.danger01 > 0.62) && !p.breathHeld && (nowSec - this.lastPantTime > 1.35)) {
      this.lastPantTime = nowSec;
      window.NP_AUDIO.playPant(this.state.danger01);
    }

    p.battery = p.flashlightOn ? Math.max(0, p.battery - dt * sv.batteryDrain) : Math.min(100, p.battery + dt * 2.8);
    if (p.hp < 100 && this.state.danger01 < 0.25) p.hp = Math.min(100, p.hp + dt * 1.8);

    if (this.dashTimer > 0) this.dashTimer = Math.max(0, this.dashTimer - dt);
    if (this.dashCd > 0) {
      this.dashCd = Math.max(0, this.dashCd - dt);
      const db = document.getElementById('btn-dash');
      if (db) db.classList.toggle('cd', this.dashCd > 0);
    }

    if (this.state.drivingCar) {
      const car = this.state.drivingCar;
      const turbo = (this.keysDown['ShiftLeft'] || this.keysDown['ShiftRight'] || p.sprintLocked || this.dashTimer > 0) ? 1.45 : 1.0;
      const accel = fwd * 22.0 * turbo;
      car.speed = Math.max(-9.0, Math.min(20.5 * turbo, (car.speed || 0) + accel * dt));
      if (Math.abs(fwd) < 0.08) car.speed *= Math.max(0, 1 - dt * 2.6);
      const steerDir = car.speed >= -0.2 ? 1 : -1;
      if (Math.abs(car.speed) > 0.35) {
        car.yaw -= strafe * 2.35 * steerDir * dt * Math.min(1.0, Math.abs(car.speed) / 4.5);
      }
      const cfx = -Math.sin(car.yaw), cfz = -Math.cos(car.yaw);
      const nx = car.x + cfx * car.speed * dt;
      const nz = car.z + cfz * car.speed * dt;
      const res = this.engine.resolveCollision(nx, car.y, nz, 1.05);
      if (Math.hypot(res.x - nx, res.z - nz) > 0.08 && Math.abs(car.speed) > 5.0) {
        window.NP_AUDIO.playCarImpact();
        this.state.camShake = Math.max(this.state.camShake || 0, 0.28);
        car.speed *= 0.35;
      }
      car.x = res.x; car.z = res.z;
      car.wheelSpin = (car.wheelSpin || 0) + car.speed * dt * 2.4;
      p.x = car.x; p.y = car.y; p.z = car.z; p.yaw = car.yaw;
      p.moving = Math.abs(car.speed) > 0.5;
      p.sprinting = false;
      if (Math.abs(car.speed) > 1.5 && (!this._lastRev || nowSec - this._lastRev > 0.14)) {
        this._lastRev = nowSec;
        window.NP_AUDIO.playCarEngineRev(Math.abs(car.speed) / 20.0);
      }
      if (Math.abs(car.speed) > 6.5) {
        for (const k of this.state.killers) {
          if (k.dead || k.stunTimer > 0) continue;
          if (Math.hypot(k.x - car.x, k.z - car.z) < 2.2) {
            window.NP_AUDIO.playCarImpact();
            this.engine.spawnParticles(k.x, k.y + 1.0, k.z, [0.85, 0.04, 0.04], 18);
            this.state.camShake = Math.max(this.state.camShake || 0, 0.42);
            k.stunTimer = 5.5;
            k.hitFlash = 1.0;
            this.xp += 100;
            this.showSubtitle('💥 ROADKILL!', `${k.data.name} knocked out for 5s! +100 XP`);
          }
        }
      }
    } else if (p.moving) {
      const isSandbox = !!(this.currentChapter && this.currentChapter.isSandbox);
      const baseMul = isSandbox ? 1.48 : 1.0;
      const dashMul = this.dashTimer > 0 ? 1.95 : 1.0;
      const spd = (p.crawling ? 1.55 : (p.crouching ? 2.5 : (p.sprinting ? sv.sprint : sv.speed))) * baseMul * dashMul;
      const fx = -Math.sin(p.yaw), fz = -Math.cos(p.yaw);
      const rx = Math.cos(p.yaw), rz = -Math.sin(p.yaw);
      const res = this.engine.resolveCollision(p.x + (fx * fwd + rx * strafe) * spd * dt, p.y, p.z + (fz * fwd + rz * strafe) * spd * dt, 0.42);
      p.x = res.x; p.z = res.z;
      p.y = this.engine.getFloorHeight(p.x, p.z, p.y);
      if (p.jumpY <= 0.01) {
        if (this.engine.waterMode > 0) {
          if (!this._lastSplash || nowSec - this._lastSplash > (p.sprinting ? 0.30 : 0.48)) {
            this._lastSplash = nowSec;
            window.NP_AUDIO.playWaterSplash(p.sprinting);
          }
        } else {
          const surf = this.engine.isOutdoor ? 'grave' : (this.currentChapter.theme === 'sewer' ? 'sewer' : 'wood');
          window.NP_AUDIO.playFootstep(surf, p.sprinting);
        }
      }
      if (p.sprinting) window.PredatorAI.alertAllBySound(this.state.killers, p.x, p.y, p.z, 16.5);
    }

    // Live Handheld EMF Ghost Proximity Radar!
    let minEntDist = 999;
    for (const k of this.state.killers) {
      if (k.dead) continue;
      const dk = Math.hypot(k.x - p.x, k.z - p.z);
      if (dk < minEntDist) minEntDist = dk;
    }
    const emf01 = Math.max(0.08, Math.min(1.0, 1.0 - (minEntDist - 2.0) / 22.0));
    const emfEl = document.getElementById('bar-emf');
    if (emfEl) {
      emfEl.style.width = `${Math.round(emf01 * 100)}%`;
      emfEl.style.background = emf01 > 0.72 ? '#ef4444' : (emf01 > 0.42 ? '#facc15' : '#10b981');
    }
    if (emf01 > 0.38 && !p.hiding && this.state.effectiveMode !== 'EXPLORE') {
      const interval = Math.max(0.24, 1.35 - emf01 * 1.05);
      if (!this._lastEmf || nowSec - this._lastEmf > interval) {
        this._lastEmf = nowSec;
        window.NP_AUDIO.playEmfBeep(emf01);
      }
    }

    window.NP_AUDIO.updateListener(p.x, p.y + 1.6, p.z, p.yaw);

    if (p.breathHeld) {
      p.stamina = Math.max(0, p.stamina - dt * 11.5);
      if (p.stamina <= 1) {
        p.breathHeld = false;
        window.NP_AUDIO.playHoldBreath(false);
        const bb = document.getElementById('btn-breath');
        if (bb) bb.style.borderColor = '';
      }
    }

    // Dead Tide Island live feeding horrors
    for (const pr of this.engine.props) {
      if (pr.type !== 'feeding_pair') continue;
      const dF = Math.hypot(p.x - pr.x, p.z - pr.z);
      pr.nextFeedSfx = (pr.nextFeedSfx || 0) - dt;
      if (dF < 16 && pr.nextFeedSfx <= 0) {
        pr.nextFeedSfx = 1.6 + Math.random() * 1.4;
        this.engine.spawnParticles(pr.x, pr.y + 0.35, pr.z, [0.72, 0.04, 0.04], 7);
        window.NP_AUDIO.playCannibalFeed({ x: pr.x, y: pr.y + 0.5, z: pr.z }, Math.max(0.22, 1 - dF / 17));
      }
    }

    // ==================== v9.0 SCARE HOUSE ATTRACTION LIVE LOGIC ====================
    if (this.currentChapter && this.currentChapter.theme === 'scare_mall') {
      // Auto-punch ticket if player walks straight into the red turnstile!
      if (!this.engine.ticketTaken && p.z < 16.9) {
        this._punchTicket();
      }
      // Smoothly slide red turnstile bar aside + animate spring-loaded side-wall actors
      for (const pr of this.engine.props) {
        if (pr.type === 'ticket_gate' && pr.opened) {
          pr.openProgress = Math.min(1.0, (pr.openProgress || 0) + dt * 2.8);
        } else if (pr.type === 'scare_actor') {
          if (pr.activeTimer > 0) {
            pr.activeTimer -= dt;
            pr.lunge = Math.min(1.0, (pr.lunge || 0) + dt * 8.5); // Fast snap lunge!
          } else {
            pr.lunge = Math.max(0.0, (pr.lunge || 0) - dt * 1.6);
          }
        }
      }
      // Instant lobby blackout + door slam once player passes through the black rubber curtain!
      if (!this._enteredCurtain && p.z < 15.0) {
        this._enteredCurtain = true;
        this.engine.pointLights.forEach(L => { if (L.lobbyLight) L.extinguished = true; });
        window.NP_AUDIO.playDoorSlam({ x: p.x, y: p.y + 1.2, z: p.z + 2.0 });
        window.NP_AUDIO.playAirBlast(-1);
        window.NP_AUDIO.playVoice('scream_2', { priority: 2, cooldown: 1.0, stereoPan: 0.78, gain: 0.92, showSub: false });
        this.state.camShake = Math.max(this.state.camShake || 0, 0.42);
        this.engine.strobeOverride = 1.1;
        if (navigator.vibrate) navigator.vibrate([100, 40, 140]);
        this.showSubtitle('LIGHTS OUT!', 'Welcome inside... do not stop walking!');
      }
      // Check all 6 side-wall tripwire scare zones!
      if (this.engine.scareZones) {
        for (const sz of this.engine.scareZones) {
          if (sz.triggered) continue;
          if (Math.hypot(p.x - sz.x, p.z - sz.z) <= sz.rad) {
            sz.triggered = true;
            this.state.scareCount = (this.state.scareCount || 0) + 1;
            if (sz.actor) { sz.actor.activeTimer = 2.6; sz.actor.lungeTarget = 1.0; }
            window.NP_AUDIO.playAirBlast(sz.side);
            if (sz.sound === 'chainsaw_right') {
              window.NP_AUDIO.playChainsawRev(sz.side);
              window.NP_AUDIO.playVoice('sfx_butcher_roar', { priority: 2, cooldown: 1.0, stereoPan: sz.side * 0.92, gain: 0.95, showSub: false });
            } else if (sz.sound === 'laugh_left') {
              window.NP_AUDIO.playVoice('laugh_jester', { priority: 2, cooldown: 1.0, stereoPan: sz.side * 0.92, gain: 0.95, showSub: false });
              window.NP_AUDIO.playAttractionSiren(sz.side);
            } else if (sz.sound === 'doll_right') {
              window.NP_AUDIO.playVoice('sfx_poppet_giggle', { priority: 2, cooldown: 1.0, stereoPan: sz.side * 0.92, gain: 0.95, showSub: false });
              this.engine.mirrorFlash = 1.0;
            } else {
              window.NP_AUDIO.playVoice(Math.random() < 0.5 ? 'scream_1' : 'scream_2', { priority: 2, cooldown: 1.0, stereoPan: sz.side * 0.95, gain: 0.98, showSub: false });
            }
            this.state.camShake = Math.max(this.state.camShake || 0, 0.55);
            this.engine.strobeOverride = 1.5;
            if (navigator.vibrate) navigator.vibrate([160, 45, 220]);
            this._updateObjectiveHUD();
            this.showSubtitle(sz.label, sz.msg);
          }
        }
      }
    }

    this._updateInteractables();

    if (window.SuspenseDirector && this.state.effectiveMode !== 'EXPLORE') {
      const sInfo = window.SuspenseDirector.update(
        this.state, this.engine, window.NP_AUDIO, dt, nowSec,
        (spk, txt) => this.showSubtitle(spk, txt)
      );
      const badge = sInfo.phase === 'FINAL_HUNT' ? '🔴 FINAL HUNT' : (sInfo.phase === 'WATCHED' ? '🟠 WATCHED' : '🟡 UNEASY');
      const titleEl = document.getElementById('hud-ch-title');
      if (titleEl && this.currentChapter) {
        titleEl.textContent = `${this.currentChapter.badge} • ${badge}`;
      }
    }

    const aiInfo = window.PredatorAI.updateAll(this.state, this.engine, window.NP_AUDIO, dt, nowSec, (killer) => this._onKillerGrab(killer), {
      onSpotted: (k) => {
        if (k.data.rigType !== 'stalker' && k.data.rigType !== 'nextbot') window.NP_AUDIO.triggerSilenceDrop(0.75);
      },
      onRage: (k) => {
        if (navigator.vibrate) navigator.vibrate([180, 50, 220]);
        this.showSubtitle('⚠️ YOU LOOKED!', `${k.data.name} ENRAGED — RUN!`);
      }
    });
    this.state.danger01 = aiInfo.maxDanger;
    this.state.flickerBoost = aiInfo.flickerBoost;

    // Live Nextbot Sandbox survival timer, BEST record & nearest distance readout!
    if (this.currentChapter && this.currentChapter.isSandbox) {
      if (this.sessionTime > this.bestChase) {
        this.bestChase = this.sessionTime;
        localStorage.setItem('np_best_chase', String(this.bestChase.toFixed(1)));
      }
      const el = document.getElementById('hud-obj');
      if (el) {
        const alive = this.state.killers.filter(x => !x.dead).length;
        const nearTxt = minEntDist < 900 ? `${minEntDist.toFixed(1)}m` : '--';
        el.textContent = `BOTS ${alive} • ${nearTxt} • BEST ${Math.floor(this.bestChase)}s`;
      }
    }

    // v11.0 Museum Night Guard 12:00 AM -> 6:00 AM Shift Clock!
    if (this.currentChapter && this.currentChapter.isNightShift) {
      const dur = this.currentChapter.shiftDurationSec || 120;
      const frac = Math.min(1.0, this.sessionTime / dur);
      const totalMins = Math.floor(frac * 360);
      const hr24 = Math.floor(totalMins / 60);
      const hr12 = hr24 === 0 ? 12 : hr24;
      const mins = String(totalMins % 60).padStart(2, '0');
      const el = document.getElementById('hud-obj');
      if (el) {
        const camTxt = this.state.cctvView ? `📹 ${this.state.cctvView.name}` : '👁 GUARD';
        el.textContent = `🕛 ${hr12}:${mins} AM • ${camTxt}`;
      }
      if (frac >= 1.0) {
        this.state.cctvView = null;
        this.completeChapter();
        return;
      }
    }

    document.getElementById('bar-hp').style.width = `${Math.round(p.hp)}%`;
    document.getElementById('bar-stm').style.width = `${Math.round((p.stamina / sv.maxStamina) * 100)}%`;
    document.getElementById('bar-bat').style.width = `${Math.round(p.battery)}%`;

    const bpm = window.NP_AUDIO.updateTension(aiInfo.maxDanger, aiInfo.anyChasing, nowSec);
    document.getElementById('hud-bpm').textContent = `❤️ ${bpm}`;

    const redA = Math.max((100 - p.hp) / 140, aiInfo.maxDanger * 0.46);
    document.getElementById('horror-vignette').style.boxShadow = `inset 0 0 ${40 + redA * 95}px rgba(200, 14, 14, ${redA.toFixed(2)})`;
    const fg = document.getElementById('fear-glitch');
    if (fg) fg.style.opacity = aiInfo.maxDanger > 0.55 ? String(((aiInfo.maxDanger - 0.55) * 1.4).toFixed(2)) : (this.state.blackoutActive ? '0.28' : '0');
  }

  _updateInteractables() {
    const p = this.state.player;
    if (this.state.drivingCar) {
      this.nearest = { exitCar: true, label: '🚪 EXIT CAR' };
      const btn = document.getElementById('interact-btn');
      btn.textContent = '🚪 EXIT CAR';
      btn.classList.remove('hidden');
      return;
    }
    let best = null, bestD = 2.65;

    // 1. Swinging interactive doors
    for (const dr of this.engine.doors) {
      const d = Math.hypot(dr.x - p.x, dr.z - p.z);
      if (d < bestD && Math.abs(dr.y - p.y) < 1.8) {
        bestD = d;
        best = { door: dr, label: dr.open ? '🚪 CLOSE DOOR' : '🚪 OPEN DOOR' };
      }
    }

    // 2. Props (Keys, Cards, Notes, Supplies, Breaker, Lockers, Exit)
    for (const pr of this.engine.props) {
      if (pr.collected) continue;
      const d = Math.hypot(pr.x - p.x, pr.z - p.z);
      if (Math.abs(pr.y - p.y) > 1.8) continue;
      if (pr.type === 'supply' && d < 1.35) {
        pr.collected = true; window.NP_AUDIO.playPickup();
        p.battery = 100; p.hp = Math.min(100, p.hp + 30);
        this.showSubtitle(pr.kind === 'medkit' ? 'MEDKIT' : 'BATTERY PACK', 'Battery 100% • +30 HP');
        continue;
      }
      if (pr.type === 'drive_car' && d < 3.8) { bestD = Math.min(bestD, d); best = { pr, label: '🚗 DRIVE CAR' }; }
      if (d < bestD) {
        if (pr.type === 'cctv_console') { bestD = d; best = { pr, label: this.state.cctvView ? '📹 EXIT CCTV' : '📹 CHECK CCTV' }; }
        else if (pr.type === 'ticket_booth' && !this.engine.ticketTaken) { bestD = d; best = { pr, label: '🎟 BUY TICKET' }; }
        else if (pr.type === 'ticket_gate' && !this.engine.ticketTaken) { bestD = d; best = { pr, label: '🎟 SCAN & ENTER' }; }
        else if (pr.type === 'key') { bestD = d; best = { pr, label: pr.isCard ? '💳 GRAB KEYCARD' : '🔑 GRAB KEY' }; }
        else if (pr.type === 'note') { bestD = d; best = { pr, label: '📜 READ EVIDENCE' }; }
        else if (pr.type === 'breaker') { bestD = d; best = { pr, label: this.state.breakerOn ? '⚡ POWER OFF' : '⚡ RESTORE POWER' }; }
        else if (pr.type === 'closet') { bestD = d; best = { pr, label: p.hiding ? '🚪 STEP OUT' : '🚪 HIDE IN LOCKER' }; }
        else if (pr.type === 'exit') {
          bestD = d;
          const open = this.state.keysCollected >= this.state.keysNeeded || this.state.effectiveMode === 'EXPLORE';
          best = { pr, label: open ? '🔓 ESCAPE NOW!' : `🔒 LOCKED (${this.state.keysCollected}/${this.state.keysNeeded})` };
        }
      }
    }

    this.nearest = best;
    const btn = document.getElementById('interact-btn');
    if (p.hiding) { btn.textContent = '🚪 STEP OUT'; btn.classList.remove('hidden'); }
    else if (best) { btn.textContent = best.label; btn.classList.remove('hidden'); }
    else btn.classList.add('hidden');
  }

  _punchTicket() {
    if (this.engine.ticketTaken) return;
    this.engine.ticketTaken = true;
    for (const pr of this.engine.props) {
      if (pr.type === 'ticket_booth') pr.ticketTaken = true;
      if (pr.type === 'ticket_gate') pr.opened = true;
    }
    window.NP_AUDIO.playTicketChime();
    this.showSubtitle('🎟 ADMIT ONE', 'Gate open! Walk straight through the black curtain...');
  }

  doInteract() {
    if (!this.running || this.paused) return;
    const p = this.state.player;
    if (p.hiding) {
      p.hiding = false; window.NP_AUDIO.playDoorCreak();
      document.getElementById('closet-overlay').classList.add('hidden');
      window.PredatorAI.alertAllBySound(this.state.killers, p.x, p.y, p.z, 9.5);
      return;
    }
    if (!this.nearest) return;

    if (this.nearest.exitCar && this.state.drivingCar) {
      const car = this.state.drivingCar;
      car.occupied = false;
      car.speed = 0;
      const sideX = Math.cos(car.yaw) * 2.1, sideZ = -Math.sin(car.yaw) * 2.1;
      const safe = this.engine.resolveCollision(car.x - sideX, car.y, car.z - sideZ, 0.45);
      p.x = safe.x; p.z = safe.z; p.y = car.y;
      this.state.drivingCar = null;
      window.NP_AUDIO.playDoorSlam({ x: car.x, y: 1, z: car.z });
      this.showSubtitle('ON FOOT', 'Watch the alleys — grab 3 briefcases!');
      return;
    }

    // Interactive swinging door
    if (this.nearest.door) {
      const dr = this.nearest.door;
      dr.open = !dr.open;
      window.NP_AUDIO.playDoorCreak();
      window.PredatorAI.alertAllBySound(this.state.killers, dr.x, dr.y, dr.z, 10.0);
      return;
    }

    const pr = this.nearest.pr;
    if (pr.type === 'drive_car') {
      pr.occupied = true;
      this.state.drivingCar = pr;
      window.NP_AUDIO.playDoorSlam({ x: pr.x, y: 1, z: pr.z });
      window.NP_AUDIO.playCarEngineRev(0.7);
      this.showSubtitle('🚗 DRIVING', 'W/S Gas & Brake • A/D Steer • RUN = Turbo!');
    } else if (pr.type === 'cctv_console') {
      this.toggleCCTV();
    } else if (pr.type === 'ticket_booth' || pr.type === 'ticket_gate') {
      this._punchTicket();
    } else if (pr.type === 'key') {
      pr.collected = true; this.state.keysCollected++; window.NP_AUDIO.playPickup();
      this._updateObjectiveHUD();
      this._saveCheckpoint();
      if (window.SuspenseDirector && this.state.effectiveMode !== 'EXPLORE') {
        if (this.state.keysCollected >= this.state.keysNeeded) {
          window.SuspenseDirector.triggerFinalHunt(this.state, this.engine, window.NP_AUDIO, (s, t) => this.showSubtitle(s, t));
        } else {
          window.SuspenseDirector.addTension(26);
          window.NP_AUDIO.playVoice('key_whisper', { priority: 2, cooldown: 5.5, gain: 0.9 });
          window.NP_AUDIO.playDoorKnock({ x: p.x + Math.sin(p.yaw) * 4, y: p.y + 1.4, z: p.z + Math.cos(p.yaw) * 4 });
          this.showSubtitle('CHECKPOINT SAVED', 'Key secured... something just moved down the hall.');
        }
      }
    } else if (pr.type === 'breaker') {
      this.state.breakerOn = !this.state.breakerOn;
      window.NP_AUDIO.playSwitchClick(this.state.breakerOn);
      this._saveCheckpoint();
      this._updateObjectiveHUD();
      this.showSubtitle('POWER BREAKER', this.state.breakerOn ? 'Emergency lights restored! Stay alert.' : 'Lights cut — you are harder to spot.');
      if (this.state.breakerOn) window.PredatorAI.alertAllBySound(this.state.killers, pr.x, pr.y, pr.z, 14);
    } else if (pr.type === 'note') {
      pr.collected = true; this.state.notesFound++; window.NP_AUDIO.playPickup();
      if (window.SuspenseDirector) window.SuspenseDirector.addTension(14);
      this.xp += 50; localStorage.setItem('np_xp', String(this.xp));
      this._updateObjectiveHUD();
      this.openNoteModal(pr.noteData);
    } else if (pr.type === 'closet') {
      p.hiding = true; p.moving = false; window.NP_AUDIO.playDoorCreak();
      document.getElementById('closet-overlay').classList.remove('hidden');
      for (const k of this.state.killers) {
        k.sawPlayerHide = !k.dead && k.aiState === 'CHASE' && this.engine.hasLineOfSight(k.x, k.y + 1.2, k.z, p.x, p.y + 1.2, p.z) && Math.hypot(k.x - p.x, k.z - p.z) < 12;
      }
    } else if (pr.type === 'exit') {
      if (this.state.keysCollected >= this.state.keysNeeded || this.state.effectiveMode === 'EXPLORE') {
        this.completeChapter();
      } else {
        window.NP_AUDIO.playClick();
        this.showSubtitle('EXIT LOCKED', `Collect ${this.state.keysNeeded - this.state.keysCollected} more key(s) first.`);
      }
    }
  }

  _onKillerGrab(k) {
    if (this.state.drivingCar && Math.abs(this.state.drivingCar.speed || 0) > 4.5) {
      k.stunTimer = 2.0;
      return;
    }
    const p = this.state.player;
    const sv = this.state.survivorData.stats;
    const dmg = Math.round((this.difficulty === 'NIGHTMARE' ? 100 : (this.difficulty === 'HARD' ? 68 : 52)) * (sv.damageMult || 1.0));
    p.hp -= dmg;
    const isFemale = ['sister', 'martha', 'poppet', 'mourner'].includes(k.data.rigType);
    window.NP_AUDIO.playJumpScareStinger(isFemale);
    if (navigator.vibrate) navigator.vibrate([220, 60, 260]);

    if (p.hp <= 0) {
      p.hiding = false;
      document.getElementById('closet-overlay').classList.add('hidden');
      this.state.killAnim = { active: true, killer: k, timer: 0, duration: 1.55, progress: 0 };
    } else {
      k.stunTimer = 2.6;
      p.stamina = sv.maxStamina;
      this.state.camShake = 0.92;
      p.yaw = Math.atan2(p.x - k.x, p.z - k.z);
      this.showSubtitle('⚠️ HIT!', 'RUN! Break line of sight or hide inside a locker!');
    }
  }

  // ==================== PLAYER ACTIONS ====================
  toggleCamera() {
    if (!this.engine) return;
    window.NP_AUDIO.playClick();
    this.engine.thirdPerson = !this.engine.thirdPerson;
    this.defaultThirdPerson = this.engine.thirdPerson;
    localStorage.setItem('np_cam_v8', this.engine.thirdPerson ? '3P' : '1P');
    this._updateCamBtn();
    this.showSubtitle('CAMERA', this.engine.thirdPerson ? '3rd-Person View' : '1st-Person View');
  }

  _updateCamBtn() {
    const b = document.getElementById('btn-cam');
    if (b && this.engine) b.textContent = this.engine.thirdPerson ? '3P' : '1P';
  }

  toggleSubtitles() {
    window.NP_AUDIO.playClick();
    this.showSubtitles = !this.showSubtitles;
    localStorage.setItem('np_subs', this.showSubtitles ? '1' : '0');
    this._updateTextBtn();
    if (!this.showSubtitles) {
      clearTimeout(this._subTimer);
      const sb = document.getElementById('subtitle-box');
      if (sb) sb.classList.add('hidden');
    } else {
      this.showSubtitle('TEXT ON', 'Side-only hints enabled.');
    }
  }

  _updateTextBtn() {
    const b = document.getElementById('btn-text');
    if (b) {
      b.classList.toggle('off', !this.showSubtitles);
      b.title = this.showSubtitles ? 'Side Text: ON' : 'Side Text: OFF';
    }
  }

  doJump() {
    if (!this.running || this.paused || this.state.player.hiding) return;
    const p = this.state.player;
    if (p.jumpY <= 0.01 && p.stamina >= 10) {
      p.crawling = false; p.crouching = false;
      p.jumpVel = 5.4;
      p.stamina = Math.max(0, p.stamina - 8);
      window.NP_AUDIO.playJump();
      this._updateStanceUI();
      window.PredatorAI.alertAllBySound(this.state.killers, p.x, p.y, p.z, 11);
    }
  }

  cycleStance() {
    if (!this.running || this.paused) return;
    window.NP_AUDIO.playClick();
    const p = this.state.player;
    if (!p.crouching && !p.crawling) { p.crouching = true; p.crawling = false; }
    else if (p.crouching) { p.crouching = false; p.crawling = true; }
    else { p.crouching = false; p.crawling = false; }
    this._updateStanceUI();
  }

  _updateStanceUI() {
    const p = this.state.player;
    const lbl = document.getElementById('stance-lbl');
    const btn = document.getElementById('btn-crouch');
    if (lbl) lbl.textContent = p.crawling ? 'CRAWL' : (p.crouching ? 'STAND' : 'CROUCH');
    if (btn) btn.style.borderColor = (p.crouching || p.crawling) ? '#22d3ee' : '';
  }

  toggleBreath() {
    if (!this.running || this.paused) return;
    const p = this.state.player;
    if (!p.breathHeld && p.stamina < 10) return;
    p.breathHeld = !p.breathHeld;
    window.NP_AUDIO.playHoldBreath(p.breathHeld);
    const bb = document.getElementById('btn-breath');
    if (bb) bb.style.borderColor = p.breathHeld ? '#22d3ee' : '';
    if (p.breathHeld) this.showSubtitle('🤫 HOLDING BREATH', 'Quiet... stay still until it passes.');
  }

  _updateObjectiveHUD() {
    const el = document.getElementById('hud-obj');
    if (!el) return;
    if (this.currentChapter && this.currentChapter.isSandbox) {
      const alive = this.state.killers.filter(x => !x.dead).length;
      el.textContent = `BOTS ${alive} • BEST ${Math.floor(this.bestChase)}s`;
    } else if (this.currentChapter && this.currentChapter.isAttraction && this.state.keysNeeded === 0) {
      const sc = this.state.scareCount || 0, st = this.state.scareTotal || 6;
      el.textContent = sc >= st ? '🏃 EXIT →' : `🎟 SCARE ${sc}/${st}`;
    } else if (this.state.effectiveMode === 'EXPLORE') el.textContent = `🔦 EXPLORE • 📜 ${this.state.notesFound}/${this.state.totalNotes}`;
    else if (this.state.keysCollected >= this.state.keysNeeded) el.textContent = '🔓 EXIT OPEN!';
    else el.textContent = `🔑 ${this.state.keysCollected}/${this.state.keysNeeded}`;
  }

  // ==================== v10.0 NEXTBOT SANDBOX & SHORTS TOOLS ====================
  toggleCCTV() {
    window.NP_AUDIO.playClick();
    const cams = [
      { name: 'CAM 01', x:   0.0, y: 3.9, z:  12.5, yaw: 0.0,  pitch: -0.28 },
      { name: 'CAM 02', x: -18.0, y: 3.9, z:   0.0, yaw: 0.65, pitch: -0.26 },
      { name: 'CAM 03', x:  18.0, y: 3.9, z:   0.0, yaw: -0.65, pitch: -0.26 }
    ];
    this.cctvIdx = ((this.cctvIdx ?? -1) + 1) % (cams.length + 1);
    if (this.cctvIdx >= cams.length) {
      this.state.cctvView = null;
      this.cctvIdx = -1;
    } else {
      this.state.cctvView = cams[this.cctvIdx];
    }
    const cb = document.getElementById('btn-cctv');
    if (cb) cb.classList.toggle('off', !this.state.cctvView);
    if (this.state.cctvView) {
      this.showSubtitle(this.state.cctvView.name, 'Watching gallery feed — exhibits in view freeze!');
    }
  }

  toggleSpawner() {
    window.NP_AUDIO.playClick();
    const d = document.getElementById('nb-drawer');
    if (d) d.classList.toggle('hidden');
  }

  spawnBot(killerId) {
    if (!this.running || !this.engine) return;
    const kData = window.NP_getKiller(killerId);
    const p = this.state.player;
    const diffMult = { EASY: 0.72, NORMAL: 0.94, HARD: 1.15, NIGHTMARE: 1.32 }[this.difficulty] || 0.94;
    // Spawn 16–24m ahead or beside the player so they SEE the photorealistic entity appear!
    const ang = p.yaw + (Math.random() - 0.5) * 0.9;
    const dist = 16 + Math.random() * 8;
    const safe = this.engine.resolveCollision(p.x - Math.sin(ang) * dist, p.y, p.z - Math.cos(ang) * dist, 0.55);
    const idx = this.state.killers.length;
    this.state.killers.push({
      data: kData, x: safe.x, y: this.engine.getFloorHeight(safe.x, safe.z, p.y), z: safe.z, facingYaw: 0,
      hp: kData.hp, speed: kData.speed * diffMult,
      aiState: kData.rageOnLook ? 'PATROL' : 'CHASE', enraged: !kData.rageOnLook,
      stunTimer: 0, hitFlash: 0, dead: false, sawPlayerHide: false,
      patrolTarget: { x: safe.x, z: safe.z }, waypoints: (this.state.killers[0] && this.state.killers[0].waypoints) || [],
      path: [], pathTimer: 0, voiceCooldown: 1.5, seed: idx * 1.7
    });
    window.NP_AUDIO.playBlinkGlitch();
    window.NP_AUDIO.playVoice(kData.voiceClip, { priority: 2, cooldown: 0.4, gain: 0.9, showSub: false });
    this._updateObjectiveHUD();
    this.showSubtitle('SPAWNED', `${kData.name} entered the chase!`);
  }

  spawnAll5() {
    ['nb_pale', 'nb_red', 'nb_blue', 'nb_yellow', 'nb_gold'].forEach(id => this.spawnBot(id));
    const d = document.getElementById('nb-drawer');
    if (d) d.classList.add('hidden');
  }

  clearBots() {
    window.NP_AUDIO.playClick();
    this.state.killers = [];
    this._updateObjectiveHUD();
    this.showSubtitle('CLEARED', 'All chasers removed. Use +BOT to spawn.');
  }

  toggleShortsMode() {
    window.NP_AUDIO.playClick();
    this.shortsMode = !this.shortsMode;
    document.body.classList.toggle('shorts-clean', this.shortsMode);
    const ex = document.getElementById('rec-exit-btn');
    if (ex) ex.classList.toggle('hidden', !this.shortsMode);
    const rb = document.getElementById('btn-rec');
    if (rb) rb.classList.toggle('off', !this.shortsMode);
    if (this.shortsMode) {
      const d = document.getElementById('nb-drawer');
      if (d) d.classList.add('hidden');
    }
  }

  doDash() {
    if (!this.running || this.paused || this.dashCd > 0 || this.state.player.hiding) return;
    const p = this.state.player;
    this.dashTimer = 0.34;
    this.dashCd = 1.65;
    p.stamina = Math.max(0, p.stamina - 14);
    this.state.camShake = Math.max(this.state.camShake || 0, 0.14);
    window.NP_AUDIO.playAirBlast(0);
  }

  toggleFlash() { window.NP_AUDIO.playClick(); this.state.player.flashlightOn = !this.state.player.flashlightOn; }
  quickTurn180() { window.NP_AUDIO.playClick(); this.state.turnAnim = Math.PI; }
  toggleSprint() { window.NP_AUDIO.playClick(); this.state.player.sprintLocked = !this.state.player.sprintLocked; document.getElementById('btn-sprint').classList.toggle('on', this.state.player.sprintLocked); }

  showSubtitle(spk, txt) {
    if (!this.showSubtitles) return;
    document.getElementById('sub-spk').textContent = spk;
    document.getElementById('sub-txt').textContent = txt;
    document.getElementById('subtitle-box').classList.remove('hidden');
    clearTimeout(this._subTimer);
    this._subTimer = setTimeout(() => document.getElementById('subtitle-box').classList.add('hidden'), 3600);
  }

  // ==================== CONTROLS ====================
  _bindControls() {
    window.addEventListener('keydown', e => {
      this.keysDown[e.code] = true;
      if (!this.running || this.paused) return;
      if (e.code === 'KeyF') this.toggleFlash();
      if (e.code === 'KeyE') this.doInteract();
      if (e.code === 'KeyQ') this.quickTurn180();
      if (e.code === 'KeyC') this.cycleStance();
      if (e.code === 'KeyB') this.toggleBreath();
      if (e.code === 'KeyV') this.toggleCamera();
      if (e.code === 'Space') { e.preventDefault(); this.doJump(); }
      if (e.code === 'Escape') this.pauseGame();
    });
    window.addEventListener('keyup', e => { this.keysDown[e.code] = false; });

    const base = document.getElementById('joystick-base');
    const knob = document.getElementById('joystick-knob');
    const updJoy = (cx, cy) => {
      const r = base.getBoundingClientRect();
      const pt = this.mapPt(cx, cy);
      const ct = this.mapPt(r.left + r.width/2, r.top + r.height/2);
      let dx = pt.x - ct.x, dy = pt.y - ct.y;
      const d = Math.hypot(dx, dy); if (d > 40) { dx = dx/d*40; dy = dy/d*40; }
      knob.style.transform = `translate(calc(-50% + ${dx}px), calc(-50% + ${dy}px))`;
      this.joy.x = dx / 40; this.joy.y = dy / 40;
    };
    const rstJoy = () => { this.joyTouchId = null; this.joy.x = 0; this.joy.y = 0; knob.style.transform = 'translate(-50%,-50%)'; };
    base.addEventListener('touchstart', e => { e.preventDefault(); this.joyTouchId = e.changedTouches[0].identifier; updJoy(e.changedTouches[0].clientX, e.changedTouches[0].clientY); }, { passive: false });
    base.addEventListener('touchmove', e => { e.preventDefault(); for (const t of e.changedTouches) if (t.identifier === this.joyTouchId) updJoy(t.clientX, t.clientY); }, { passive: false });
    base.addEventListener('touchend', e => { for (const t of e.changedTouches) if (t.identifier === this.joyTouchId) rstJoy(); });
    base.addEventListener('touchcancel', rstJoy);

    const lz = document.getElementById('touch-look-zone');
    const ySign = () => this.invertY ? -1 : 1;
    lz.addEventListener('touchstart', e => {
      e.preventDefault();
      const t = e.changedTouches[0];
      if (this.lookTouchId === null) { this.lookTouchId = t.identifier; this.lastLook = this.mapPt(t.clientX, t.clientY); }
    }, { passive: false });
    lz.addEventListener('touchmove', e => {
      if (this.lookTouchId === null) return;
      e.preventDefault();
      for (const t of e.changedTouches) {
        if (t.identifier === this.lookTouchId) {
          const pt = this.mapPt(t.clientX, t.clientY);
          this.state.player.yaw -= (pt.x - this.lastLook.x) * 0.0052 * this.lookSens;
          this.state.player.pitch = Math.max(-1.1, Math.min(1.1, this.state.player.pitch - (pt.y - this.lastLook.y) * 0.0044 * this.lookSens * ySign()));
          this.lastLook = pt;
        }
      }
    }, { passive: false });
    const endL = e => { for (const t of e.changedTouches) if (t.identifier === this.lookTouchId) this.lookTouchId = null; };
    lz.addEventListener('touchend', endL); lz.addEventListener('touchcancel', endL);

    if (!this.isTouchDevice) {
      let drag = false;
      lz.addEventListener('mousedown', e => {
        drag = true; this.lastLook = this.mapPt(e.clientX, e.clientY);
        if (this.activeRotDeg === 0 && lz.requestPointerLock) lz.requestPointerLock();
      });
      window.addEventListener('mouseup', () => { drag = false; });
      window.addEventListener('mousemove', e => {
        if (!this.running || this.paused) return;
        if (document.pointerLockElement === lz) {
          this.state.player.yaw -= e.movementX * 0.0028 * this.lookSens;
          this.state.player.pitch = Math.max(-1.1, Math.min(1.1, this.state.player.pitch - e.movementY * 0.0025 * this.lookSens * ySign()));
        } else if (drag) {
          const pt = this.mapPt(e.clientX, e.clientY);
          this.state.player.yaw -= (pt.x - this.lastLook.x) * 0.0045 * this.lookSens;
          this.state.player.pitch = Math.max(-1.1, Math.min(1.1, this.state.player.pitch - (pt.y - this.lastLook.y) * 0.0038 * this.lookSens * ySign()));
          this.lastLook = pt;
        }
      });
    }
  }

  // ==================== MODALS: EVIDENCE, PAUSE, SETTINGS, DEATH, ENDINGS ====================
  openNoteModal(note) {
    this.paused = true;
    document.getElementById('modal-title').textContent = '📜 EVIDENCE FOUND';
    document.getElementById('modal-close').classList.remove('hidden');
    document.getElementById('modal-close').onclick = () => { this.paused = false; this.closeModal(); };
    document.getElementById('modal-body').innerHTML = `
      <div class="paper-note">
        <h3>${note.title}</h3>
        <p>“${note.text}”</p>
        <button class="btn-red" onclick="NP_GAME.paused=false;NP_GAME.closeModal()">PUT AWAY &amp; RESUME</button>
      </div>
    `;
    document.getElementById('modal-root').classList.remove('hidden');
  }

  pauseGame() {
    if (!this.running) return;
    this.paused = true;
    if (document.exitPointerLock) try { document.exitPointerLock(); } catch (e) {}
    this.openModal('pause');
  }

  resumeGame() { this.paused = false; this.closeModal(); }

  returnToMenu() {
    clearTimeout(this._ambushTimer);
    this.running = false; this.paused = false; this.state.killAnim = null;
    this.state.drivingCar = null;
    this.state.cctvView = null;
    this.shortsMode = false;
    document.body.classList.remove('shorts-clean');
    const rex = document.getElementById('rec-exit-btn'); if (rex) rex.classList.add('hidden');
    const nbd = document.getElementById('nb-drawer'); if (nbd) nbd.classList.add('hidden');
    window.NP_AUDIO.stopAmbience(); window.NP_AUDIO.stopAllVoices();
    this.closeModal();
    document.getElementById('game-screen').classList.add('hidden');
    document.getElementById('menu-screen').classList.remove('hidden');
    this._renderChapters();
    this._updateRankUI();
    this._updateContinueBtn();
  }

  completeChapter() {
    clearTimeout(this._ambushTimer);
    this.running = false;
    this.checkpoint = null;
    localStorage.removeItem('np_checkpoint');
    this.xp += 350 + this.state.notesFound * 60;
    if (!this.cleared.includes(this.currentChapter.id)) {
      this.cleared.push(this.currentChapter.id);
      localStorage.setItem('np_cleared', JSON.stringify(this.cleared));
    }
    localStorage.setItem('np_xp', String(this.xp));
    window.NP_AUDIO.playPickup();
    window.GameHooks.onChapterComplete(this.currentChapter.id, { xp: this.xp, survivor: this.selectedSurvivorId });

    // Multiple Endings based on evidence & breaker!
    const allNotes = this.state.notesFound >= this.state.totalNotes;
    const endingTitle = allNotes && this.state.breakerOn
      ? '🏆 TRUE ENDING — THE TRUTH REVEALED'
      : (this.state.notesFound > 0 ? '🔓 SURVIVOR ENDING — ESCAPED ALIVE' : '🌑 DARK ESCAPE — EMPTY-HANDED');
    const endingDesc = allNotes && this.state.breakerOn
      ? `${this.state.survivorData.name} restored the power and uncovered every secret file inside ${this.currentChapter.title}.`
      : (this.state.notesFound > 0
        ? `${this.state.survivorData.name} survived with ${this.state.notesFound}/${this.state.totalNotes} evidence pages.`
        : `You escaped ${this.currentChapter.title}, but the truth remains buried in the dark.`);

    // Check next unlocked campaign level
    const nextLvl = window.NP_CHAPTERS.find(c => c.unlockReq === this.currentChapter.id);
    const nextBtn = nextLvl
      ? `<button class="btn-red" onclick="NP_GAME.launchChapter('${nextLvl.id}')">▶ NEXT: ${nextLvl.title}</button>`
      : `<button class="btn-red" onclick="NP_GAME.returnToMenu()">🏠 MAIN MENU</button>`;

    document.getElementById('modal-title').textContent = endingTitle;
    document.getElementById('modal-close').classList.add('hidden');
    document.getElementById('modal-body').innerHTML = `
      <div style="text-align:center;padding:12px;">
        <div style="color:#22d3ee;font-size:12px;font-weight:900;">${this.currentChapter.badge} CLEARED</div>
        <h2 style="margin:8px 0;">${this.currentChapter.title}</h2>
        <p style="color:#d1d5db;font-size:13px;margin-bottom:16px;">${endingDesc}</p>
        <div style="display:flex;gap:10px;justify-content:center;flex-wrap:wrap;">
          ${nextBtn}
          <button class="btn-dark" onclick="NP_GAME.returnToMenu()">🏠 MENU</button>
          <button class="btn-dark" onclick="NP_GAME.launchChapter('${this.currentChapter.id}')">🔄 REPLAY</button>
        </div>
      </div>
    `;
    document.getElementById('modal-root').classList.remove('hidden');
  }

  openDeathScreen(killer) {
    window.GameHooks.onDeathScreen(killer.data.id, this.currentChapter.id);
    document.getElementById('modal-title').textContent = '🩸 YOU DIED';
    document.getElementById('modal-close').classList.add('hidden');
    document.getElementById('modal-body').innerHTML = `
      <div style="text-align:center;display:flex;flex-direction:column;align-items:center;gap:12px;">
        <img src="${killer.data.card}" style="width:108px;height:136px;object-fit:cover;border-radius:10px;border:2px solid #ef4444;" />
        <div>
          <div style="color:#f87171;font-size:11px;font-weight:900;">KILLED BY ${killer.data.name}</div>
          <p style="font-size:12px;color:#9ca3af;margin-top:6px;">Tip: Hide inside a <b>Locker</b> before it sees you, <b>Crouch/Crawl</b> to stay silent, and use <b>180° Quick Turn + Hold Breath</b>!</p>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap;justify-content:center;">
          ${this.checkpoint && this.checkpoint.chapterId === this.currentChapter.id ? `<button class="btn-amber" onclick="NP_GAME.continueGame()">⏭ CHECKPOINT</button>` : ''}
          <button class="btn-rot" onclick="NP_GAME.revivePlayer()">▶ REVIVE</button>
          <button class="btn-red" onclick="NP_GAME.launchChapter('${this.currentChapter.id}')">🔄 RETRY</button>
          <button class="btn-dark" onclick="NP_GAME.returnToMenu()">🏠 MENU</button>
        </div>
      </div>
    `;
    document.getElementById('modal-root').classList.remove('hidden');
  }

  revivePlayer() {
    window.GameHooks.onPlayerRevive((ok) => {
      if (!ok) return;
      this.closeModal();
      this.state.player.hp = 100;
      this.state.player.stamina = this.state.survivorData.stats.maxStamina;
      this.state.killers.forEach(k => { if (!k.dead) k.stunTimer = 4.5; });
      this.running = true;
      this.showSubtitle('REVIVED', 'Run while the entity is stunned!');
    });
  }

  openModal(type) {
    window.NP_AUDIO.playClick();
    document.getElementById('modal-title').textContent = type === 'pause' ? '⏸ PAUSED' : '⚙️ SETTINGS & GRAPHICS';
    document.getElementById('modal-close').classList.remove('hidden');
    document.getElementById('modal-close').onclick = () => type === 'pause' ? this.resumeGame() : this.closeModal();
    document.getElementById('modal-body').innerHTML = `
      ${type === 'pause' ? `<div style="display:flex;gap:8px;margin-bottom:12px;flex-wrap:wrap;"><button class="btn-red" onclick="NP_GAME.resumeGame()">▶ RESUME</button><button class="btn-dark" onclick="NP_GAME.returnToMenu()">🏠 MENU</button></div>` : ''}
      <div class="setting-row"><label>👁 Default Camera</label><div style="display:flex;gap:6px;">
        <button class="h-btn ${!this.engine.thirdPerson?'accent':''}" onclick="NP_GAME.engine.thirdPerson=false;NP_GAME.defaultThirdPerson=false;localStorage.setItem('np_cam_v8','1P');NP_GAME._updateCamBtn();NP_GAME.openModal('${type}')">1ST PERSON</button>
        <button class="h-btn ${this.engine.thirdPerson?'accent':''}" onclick="NP_GAME.engine.thirdPerson=true;NP_GAME.defaultThirdPerson=true;localStorage.setItem('np_cam_v8','3P');NP_GAME._updateCamBtn();NP_GAME.openModal('${type}')">3RD PERSON</button>
      </div></div>
      <div class="setting-row"><label>💬 Side Text / Hints</label><button class="h-btn ${this.showSubtitles?'accent':''}" onclick="NP_GAME.toggleSubtitles();NP_GAME.openModal('${type}')">${this.showSubtitles?'ON':'OFF'}</button></div>
      <div class="setting-row"><label>🖥️ Graphics Quality</label><div style="display:flex;gap:6px;flex-wrap:wrap;">
        ${['LOW','MED','HIGH','ULTRA'].map(q => `<button class="h-btn ${this.engine.quality===q?'accent':''}" onclick="NP_GAME.engine.quality='${q}';localStorage.setItem('np_quality','${q}');if(NP_GAME.currentChapter)NP_GAME.engine.initAtmosphere(!!NP_GAME.currentChapter.hasRain);NP_GAME.openModal('${type}')">${q}</button>`).join('')}
      </div></div>
      <div class="setting-row"><label>🔊 Master Audio</label><input type="range" min="0" max="1" step="0.05" value="${window.NP_AUDIO.volume}" oninput="NP_AUDIO.setVolume(parseFloat(this.value))" /></div>
      <div class="setting-row"><label>🌧 Ambience / Voices</label><input type="range" min="0" max="1" step="0.05" value="${this.ambVolume}" oninput="NP_GAME.ambVolume=parseFloat(this.value);localStorage.setItem('np_amb_vol',this.value);NP_AUDIO.setAmbienceVolume(parseFloat(this.value))" /></div>
      <div class="setting-row"><label>📱 Look Sensitivity</label><input type="range" min="0.4" max="2.2" step="0.1" value="${this.lookSens}" oninput="NP_GAME.lookSens=parseFloat(this.value);localStorage.setItem('np_sens',this.value)" /></div>
      <div class="setting-row"><label>↕ Invert Look Y</label><button class="h-btn ${this.invertY?'accent':''}" onclick="NP_GAME.invertY=!NP_GAME.invertY;localStorage.setItem('np_inverty',NP_GAME.invertY?'1':'0');NP_GAME.openModal('${type}')">${this.invertY?'ON':'OFF'}</button></div>
      <div class="setting-row"><label>🔄 Screen Rotation</label><div style="display:flex;gap:6px;flex-wrap:wrap;">
        ${['AUTO','LANDSCAPE_R','LANDSCAPE_L','PORTRAIT'].map(m => `<button class="h-btn ${this.rotMode===m?'accent':''}" onclick="NP_GAME.setRotationMode('${m}');NP_GAME.openModal('${type}')">${m.replace('_',' ')}</button>`).join('')}
      </div></div>
      <div class="setting-row"><label>🗑️ Reset Progress</label><button class="h-btn" onclick="localStorage.removeItem('np_cleared');localStorage.removeItem('np_checkpoint');NP_GAME.cleared=[];NP_GAME.checkpoint=null;NP_GAME._renderChapters();NP_GAME._updateRankUI();NP_GAME._updateContinueBtn();NP_GAME.openModal('${type}')">RESET</button></div>
    `;
    document.getElementById('modal-root').classList.remove('hidden');
  }

  closeModal() { document.getElementById('modal-root').classList.add('hidden'); }
}

window.addEventListener('DOMContentLoaded', () => {
  window.NP_GAME = new NightmarePartyGame();
  window.NP_GAME.init();
});
