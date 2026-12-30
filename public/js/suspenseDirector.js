// NIGHTMARE: THE FORGOTTEN PLACES (v6.0) — Psychological Suspense Director
// Slow-burn escalating dread inspired by Blair Witch, P.T., Outlast & Fears to Fathom!
// Level-aware scares: Hospital wheelchair roll & tube strobe, Haunted mirror apparition,
// Forest branch snap, Bunker CCTV alarm, Prison cell rattle, auto-opening doors, name whispers!

window.SuspenseDirector = {
  tension: 0,
  phase: 'UNEASY',      // UNEASY | WATCHED | FINAL_HUNT
  eventTimer: 4.5,
  blackoutTimer: 0,
  peekActive: null,
  wheelchairAnim: null, // { prop, timer, vz }
  eventHistory: [],
  finalTriggered: false,

  reset() {
    this.tension = 0;
    this.phase = 'UNEASY';
    this.eventTimer = 5.2;
    this.blackoutTimer = 0;
    this.peekActive = null;
    this.wheelchairAnim = null;
    this.eventHistory = [];
    this.finalTriggered = false;
  },

  addTension(amount) {
    this.tension = Math.min(100, this.tension + amount);
    if (this.tension >= 30 && this.phase === 'UNEASY') {
      this.phase = 'WATCHED';
    }
  },

  triggerFinalHunt(state, engine, audio, showAlert) {
    if (this.finalTriggered) return;
    this.finalTriggered = true;
    this.phase = 'FINAL_HUNT';
    this.tension = 100;
    this.peekActive = null;

    audio.triggerSilenceDrop(1.0);
    audio.playDoorSlam({ x: state.player.x, y: state.player.y + 1, z: state.player.z + 3 });
    showAlert('⚠️ FINAL HUNT', 'Every door just slammed shut... RUN TO THE GREEN EXIT BEACON!');
    state.camShake = Math.max(state.camShake || 0, 0.55);

    const p = state.player;
    state.killers.forEach((k, idx) => {
      if (k.dead) return;
      const angle = p.yaw + Math.PI + (idx - 0.5) * 0.45;
      const safe = engine.resolveCollision(p.x - Math.sin(angle) * 9.5, p.y, p.z - Math.cos(angle) * 9.5, 0.5);
      k.x = safe.x; k.z = safe.z; k.y = engine.getFloorHeight(k.x, k.z, p.y);
      k.aiState = 'CHASE';
      k.peekMode = false;
      k.ceilingMode = false;
      k.voiceCooldown = 2.0 + idx * 4;
    });
  },

  update(state, engine, audio, dt, nowSec, showAlert) {
    const p = state.player;

    if (this.blackoutTimer > 0) {
      this.blackoutTimer -= dt;
      state.blackoutActive = true;
    } else {
      state.blackoutActive = false;
    }

    // Active haunted wheelchair roll down hospital corridor!
    if (this.wheelchairAnim) {
      const wa = this.wheelchairAnim;
      wa.timer -= dt;
      wa.prop.z += wa.vz * dt;
      wa.prop.wheelSpin = (wa.prop.wheelSpin || 0) + wa.vz * dt * 3.5;
      if (wa.timer <= 0 || Math.abs(wa.prop.z) > 16) this.wheelchairAnim = null;
    }

    // Active "Peek & Vanish" apparition sighting
    if (this.peekActive) {
      const pk = this.peekActive;
      pk.timer -= dt;
      const k = pk.killer;
      const dx = k.x - p.x, dz = k.z - p.z;
      const dist = Math.hypot(dx, dz) || 1;
      const lx = -Math.sin(p.yaw), lz = -Math.cos(p.yaw);
      const lookDot = (dx / dist) * lx + (dz / dist) * lz;

      k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);

      if ((lookDot > 0.86 && p.flashlightOn && dist < 15) || dist < 4.2 || pk.timer <= 0) {
        if (lookDot > 0.70) {
          audio.playPeekSting();
          state.camShake = Math.max(state.camShake || 0, 0.38);
          showAlert('👁️ SOMETHING WAS THERE', 'It stared directly at your flashlight... and vanished.');
        }
        const farAng = p.yaw + Math.PI;
        const hidden = engine.resolveCollision(p.x - Math.sin(farAng) * 16, p.y, p.z - Math.cos(farAng) * 16, 0.5);
        k.x = hidden.x; k.z = hidden.z; k.y = engine.getFloorHeight(k.x, k.z, p.y);
        k.peekMode = false;
        k.ceilingMode = false;
        k.aiState = 'PATROL';
        this.peekActive = null;
      }
    }

    if (this.phase !== 'FINAL_HUNT') {
      this.tension = Math.min(84, this.tension + dt * 0.85);
      if (this.tension >= 30 && this.phase === 'UNEASY') {
        this.phase = 'WATCHED';
        showAlert('⚠️ YOU ARE NOT ALONE', 'Something is moving closer... keep your flashlight steady.');
      }

      this.eventTimer -= dt;
      if (this.eventTimer <= 0) {
        const ch = (window.NP_GAME && window.NP_GAME.currentChapter) || null;
        const fast = !!(ch && ch.immediateAttack);
        this.eventTimer = fast ? (4.2 + Math.random() * 3.8) : (this.phase === 'WATCHED' ? (6.8 + Math.random() * 4.5) : (9.5 + Math.random() * 5.5));
        this._fireRandomSuspenseEvent(state, engine, audio, showAlert);
      }
    }

    return {
      tension: this.tension,
      phase: this.phase,
      blackout: state.blackoutActive,
      peeking: !!this.peekActive
    };
  },

  _fireRandomSuspenseEvent(state, engine, audio, showAlert) {
    const p = state.player;
    const theme = (window.NP_GAME && window.NP_GAME.currentChapter) ? window.NP_GAME.currentChapter.theme : 'cursed_house';

    const pool = [
      'door_knock', 'phantom_steps', 'blackout', 'door_slam',
      'shadow_peek', 'whisper_behind', 'face_behind',
      'fake_disappear', 'floor_creak', 'metallic_drag', 'scream_side',
      'door_auto_open'
    ];
    if (!engine.isOutdoor) pool.push('ceiling_crawler', 'tube_strobe');
    if (theme === 'cursed_house') pool.push('scream_side', 'scream_side', 'mirror_apparition', 'door_slam', 'blinker_teleport', 'face_behind', 'blackout');
    if (theme === 'hospital') pool.push('wheelchair_roll', 'wheelchair_roll', 'mirror_apparition', 'tube_strobe');
    if (theme === 'house') pool.push('mirror_apparition', 'mirror_apparition', 'door_auto_open');
    if (theme === 'forest') pool.push('branch_snap', 'branch_snap', 'shadow_peek');
    if (theme === 'bunker') pool.push('cctv_alarm', 'tube_strobe');
    if (theme === 'prison') pool.push('cell_rattle', 'cell_rattle', 'tube_strobe');
    if (theme === 'backrooms') pool.push('blinker_teleport', 'blinker_teleport', 'tube_strobe', 'face_behind');
    if (theme === 'poolrooms' || theme === 'ocean') pool.push('water_surge', 'water_surge', 'blinker_teleport');

    const last = this.eventHistory[this.eventHistory.length - 1];
    const choices = pool.filter(e => e !== last);
    const ev = choices[Math.floor(Math.random() * choices.length)];
    this.eventHistory.push(ev);

    const side = Math.random() < 0.5 ? -1 : 1;
    const rx = Math.cos(p.yaw) * side * 4.5, rz = -Math.sin(p.yaw) * side * 4.5;
    const bx = Math.sin(p.yaw) * 3.8, bz = Math.cos(p.yaw) * 3.8;
    const fx = -Math.sin(p.yaw), fz = -Math.cos(p.yaw);
    const k = state.killers.find(x => !x.dead);
    const svName = (state.survivorData && state.survivorData.name) ? state.survivorData.name.split(' ')[0] : 'HEY';

    const classicTaunt = (killer) => {
      if (!killer) return 'key_whisper';
      if (killer.data.rigType === 'jester') return Math.random() < 0.5 ? 'laugh_jester' : 'sfx_jester_laugh';
      if (killer.data.rigType === 'martha') return Math.random() < 0.5 ? 'laugh_martha' : 'sfx_martha_cackle';
      if (killer.data.rigType === 'poppet') return Math.random() < 0.5 ? 'taunt_doll' : 'sfx_poppet_giggle';
      if (killer.data.rigType === 'stalker' || killer.data.rigType === 'patient' || killer.data.rigType === 'hollow' || killer.data.rigType === 'blinker' || killer.data.rigType === 'abyssal') return Math.random() < 0.5 ? 'taunt_stalker' : 'sfx_stalker_breath';
      return killer.data.voiceClip;
    };

    if (ev === 'scream_side') {
      const clip = Math.random() < 0.5 ? 'scream_1' : 'scream_2';
      audio.playVoice(clip, {
        priority: 2, cooldown: 5.0,
        pos: { x: p.x + rx * 1.1, y: p.y + 1.5, z: p.z + rz * 1.1 },
        gain: 0.96, showSub: false
      });
      state.camShake = Math.max(state.camShake || 0, 0.36);
      if (navigator.vibrate) navigator.vibrate([80, 40, 120]);
      showAlert(side < 0 ? '🔊 SCREAM (LEFT)' : '🔊 SCREAM (RIGHT)', 'Something just screamed right beside you!');
      this.addTension(12);

    } else if (ev === 'blinker_teleport' && k) {
      const target = engine.resolveCollision(p.x + fx * 6.8 + rx * 0.65, p.y, p.z + fz * 6.8 + rz * 0.65, 0.5);
      k.x = target.x; k.z = target.z; k.y = engine.getFloorHeight(k.x, k.z, p.y);
      k.aiState = 'WATCH';
      k.peekMode = true;
      k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);
      this.peekActive = { killer: k, timer: 2.3 };
      audio.playBlinkGlitch();
      state.camShake = Math.max(state.camShake || 0, 0.34);
      showAlert('⚡ IT BLINKED', 'Something just teleported straight across your corridor!');
      this.addTension(12);

    } else if (ev === 'water_surge') {
      audio.playWaterSplash(true);
      state.camShake = Math.max(state.camShake || 0, 0.25);
      showAlert('🌊 SPLASH NEARBY', 'Something massive just broke the surface right behind the pillar!');
      this.addTension(10);

    } else if (ev === 'wheelchair_roll') {
      const wc = engine.props.find(pr => pr.type === 'wheelchair' && pr.isGhostWheelchair);
      if (wc) {
        const dir = p.z > wc.z ? 1 : -1;
        this.wheelchairAnim = { prop: wc, timer: 2.2, vz: dir * 4.2 };
        audio.playWheelchairSqueak({ x: wc.x, y: 0.6, z: wc.z });
        state.camShake = Math.max(state.camShake || 0, 0.22);
        showAlert('♿ WHEELCHAIR MOVING', 'An empty wheelchair just rolled down the corridor by itself...');
        this.addTension(11);
      }

    } else if (ev === 'mirror_apparition') {
      engine.mirrorFlash = 1.0;
      audio.playPeekSting();
      state.camShake = Math.max(state.camShake || 0, 0.26);
      showAlert('🪞 IN THE GLASS', 'A pale face flashed behind your shoulder inside the cracked mirror!');
      this.addTension(12);

    } else if (ev === 'tube_strobe') {
      engine.strobeOverride = 1.9;
      audio.playTubeStrobe();
      showAlert('⚡ LIGHTS FAILING', 'The fluorescent tubes overhead started violently strobing...');
      this.addTension(9);

    } else if (ev === 'door_auto_open' && engine.doors.length > 0) {
      const dr = engine.doors.slice().sort((a, b) => Math.hypot(a.x - p.x, a.z - p.z) - Math.hypot(b.x - p.x, b.z - p.z))[0];
      if (dr) {
        dr.open = !dr.open;
        if (dr.open) audio.playDoorCreak(); else audio.playDoorSlam({ x: dr.x, y: 1.2, z: dr.z });
        state.camShake = Math.max(state.camShake || 0, 0.18);
        showAlert(dr.open ? '🚪 DOOR OPENED ALONE' : '🚪 DOOR SLAMMED', 'A corridor door just moved without anyone touching it.');
        this.addTension(8);
      }

    } else if (ev === 'branch_snap') {
      audio.playTwigSnap(side);
      showAlert('🌲 SNAP IN THE FOG', 'A dry branch snapped just meters behind you in the trees...');
      this.addTension(10);

    } else if (ev === 'cell_rattle') {
      audio.playCellRattle({ x: p.x + rx, y: 1.4, z: p.z + rz });
      state.camShake = Math.max(state.camShake || 0, 0.24);
      showAlert('⛓️ CELL BARS RATTLED', 'Something violently slammed against the rusted iron bars!');
      this.addTension(10);

    } else if (ev === 'cctv_alarm') {
      audio.playAlarmBeep();
      showAlert('📹 CONTAINMENT ALERT', 'Security camera red LED locked onto your corridor...');
      this.addTension(9);

    } else if (ev === 'door_knock') {
      audio.playDoorKnock({ x: p.x + bx, y: p.y + 1.4, z: p.z + bz });
      showAlert('🚪 KNOCK... KNOCK... KNOCK...', 'Three loud knocks echoed directly behind you.');
      state.camShake = Math.max(state.camShake || 0, 0.18);
      if (navigator.vibrate) navigator.vibrate([45, 90, 45, 90, 45]);
      this.addTension(7);

    } else if (ev === 'phantom_steps') {
      audio.playPhantomFootsteps(side);
      showAlert('👣 FOOTSTEPS', 'Heavy wet footsteps paced just beyond the wall...');
      this.addTension(7);

    } else if (ev === 'floor_creak') {
      audio.playFloorCreak(side);
      showAlert('🪵 CREAKING FLOOR', 'Something heavy just shifted its weight nearby.');
      this.addTension(6);

    } else if (ev === 'metallic_drag') {
      audio.playMetallicDrag({ x: p.x + rx, y: p.y + 0.5, z: p.z + rz });
      showAlert('⚔️ METAL SCRAPING', 'A blade or IV hook dragged slowly across the wall...');
      this.addTension(8);

    } else if (ev === 'radio_static') {
      audio.playRadioStatic();
      audio.playVoice('dispatch_usa', { priority: 1, cooldown: 32.0, gain: 0.72 });
      this.addTension(6);

    } else if (ev === 'blackout') {
      audio.playBreakerBlackout();
      this.blackoutTimer = 2.0 + Math.random() * 1.4;
      showAlert('⚡ POWER CUT', 'Pitch black! Hold your breath and listen...');
      this.addTension(10);

    } else if (ev === 'door_slam') {
      audio.triggerSilenceDrop(0.5);
      audio.playDoorSlam({ x: p.x + rx, y: p.y + 1.3, z: p.z + rz });
      state.camShake = Math.max(state.camShake || 0, 0.30);
      showAlert('💥 DOOR SLAMMED', 'A steel door slammed violently somewhere down the hall!');
      this.addTension(9);

    } else if (ev === 'whisper_behind') {
      audio.playVoice(classicTaunt(k), {
        priority: 2, cooldown: 8.5,
        pos: { x: p.x + bx * 0.65, y: p.y + 1.5, z: p.z + bz * 0.65 },
        gain: 0.85
      });
      showAlert('👂 WHISPERED YOUR NAME', `“${svName}... don’t turn around...”`);
      this.addTension(11);

    } else if (ev === 'face_behind' && !this.peekActive && k) {
      const posB = engine.resolveCollision(p.x + bx * 0.65, p.y, p.z + bz * 0.65, 0.48);
      k.x = posB.x; k.z = posB.z; k.y = engine.getFloorHeight(k.x, k.z, p.y);
      k.aiState = 'WATCH';
      k.peekMode = true;
      k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);
      this.peekActive = { killer: k, timer: 4.5 };
      audio.triggerSilenceDrop(0.8);
      audio.playVoice('taunt_stalker', { priority: 2, cooldown: 12.0, pos: { x: k.x, y: k.y + 1.5, z: k.z }, gain: 0.80 });
      showAlert('⚠️ RIGHT BEHIND YOU', 'Footsteps just stopped inches behind your back...');
      this.addTension(12);

    } else if (ev === 'ceiling_crawler' && !this.peekActive && k && !engine.isOutdoor) {
      const target = engine.resolveCollision(p.x + fx * 6.8, p.y, p.z + fz * 6.8, 0.5);
      k.x = target.x; k.z = target.z; k.y = 2.85;
      k.aiState = 'CEILING_CRAWL';
      k.peekMode = true;
      k.ceilingMode = true;
      k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);
      this.peekActive = { killer: k, timer: 3.4 };
      audio.playCeilingScratch({ x: k.x, y: 3.2, z: k.z });
      showAlert('🕷️ LOOK UP', 'Something is crawling upside down across the ceiling...');
      this.addTension(12);

    } else if (ev === 'fake_disappear' && !this.peekActive && k) {
      const target = engine.resolveCollision(p.x + rx * 1.4, p.y, p.z + rz * 1.4, 0.5);
      k.x = target.x; k.z = target.z; k.y = engine.getFloorHeight(k.x, k.z, p.y);
      k.aiState = 'DISAPPEAR';
      k.peekMode = true;
      k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);
      this.peekActive = { killer: k, timer: 3.2 };
      audio.playVoice(classicTaunt(k), { priority: 1, cooldown: 10.0, pos: { x: k.x, y: k.y + 1.4, z: k.z }, gain: 0.72 });
      showAlert('👁️ SHADOW DARTED', 'A figure crossed your peripheral vision and vanished...');
      this.addTension(9);

    } else if (ev === 'shadow_peek' && !this.peekActive && k) {
      const target = engine.resolveCollision(p.x + fx * 10.5, p.y, p.z + fz * 10.5, 0.5);
      k.x = target.x; k.z = target.z; k.y = engine.getFloorHeight(k.x, k.z, p.y);
      k.aiState = 'WATCH';
      k.peekMode = true;
      k.ceilingMode = false;
      k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);
      this.peekActive = { killer: k, timer: 5.5 };
      audio.triggerSilenceDrop(0.9);
      this.addTension(10);
    }
  }
};
