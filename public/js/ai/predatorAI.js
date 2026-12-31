// NIGHTMARE PARTY — Multi-State Predator AI (PATROL, INVESTIGATE_SOUND, CHASE, SEARCH_CLOSET, GRAB_KILL)

window.PredatorAI = {
  alertAllBySound(killers, x, y, z, radius = 16) {
    for (const k of killers) {
      if (k.dead || k.stunTimer > 0) continue;
      if (Math.hypot(k.x - x, k.z - z) <= radius) {
        if (k.aiState !== 'CHASE') {
          k.aiState = 'INVESTIGATE_SOUND';
          k.investigatePos = { x, z };
          k.pathTimer = 0; // force fresh A* path
        }
      }
    }
  },

  updateAll(state, engine, audio, dt, nowSec, onGrabKill, callbacks = {}) {
    const p = state.player;
    let maxDanger = 0;
    let anyChasing = false;
    let flickerBoost = 0;

    const sd = window.SuspenseDirector;
    const ch = (window.NP_GAME && window.NP_GAME.currentChapter) || null;
    const allowDirectAttack = !!(ch && ch.immediateAttack) || !!(sd && sd.phase === 'FINAL_HUNT');

    for (const k of state.killers) {
      if (k.dead) continue;
      if (k.hitFlash > 0) k.hitFlash = Math.max(0, k.hitFlash - dt * 4.2);
      if (k.stunTimer > 0) {
        k.stunTimer = Math.max(0, k.stunTimer - dt);
        k.aiState = 'STUN';
        continue;
      }

      // While in Suspense "Peek & Vanish" apparition mode, killer stands motionless staring at you!
      if (k.peekMode) {
        const dP = Math.hypot(p.x - k.x, p.z - k.z);
        maxDanger = Math.max(maxDanger, Math.max(0.25, 1 - dP / 14));
        continue;
      }

      const dx = p.x - k.x, dz = p.z - k.z, dy = p.y - k.y;
      const dist = Math.hypot(dx, dz) || 0.001;
      const dist3D = Math.hypot(dist, dy);

      // Veiled Sister flickers flashlight & extinguishes nearby chapel candles!
      if (k.data.flickersLights && dist3D < 11.5) {
        flickerBoost = Math.max(flickerBoost, 1.0 - dist3D / 11.5);
        if (k.data.blowsCandles) {
          for (const L of engine.pointLights) {
            if (L.isCandle && Math.hypot(L.x - k.x, L.z - k.z) < 4.5) L.extinguished = true;
          }
        }
      }

      // Live Teleport / Blink ("ghost jo achanak se idhar udhar"!)
      if (k.data.canTeleport) {
        k.blinkTimer = (k.blinkTimer || (3.2 + Math.random() * 2.5)) - dt;
        if (k.blinkTimer <= 0 && !p.hiding) {
          k.blinkTimer = allowDirectAttack ? (2.8 + Math.random() * 2.2) : (4.5 + Math.random() * 3.8);
          const side = Math.random() < 0.5 ? -1 : 1;
          const bDist = allowDirectAttack ? (4.8 + Math.random() * 3.2) : (7.8 + Math.random() * 4.5);
          const ang = p.yaw + side * (0.75 + Math.random() * 0.95);
          const rawX = p.x - Math.sin(ang) * bDist;
          const rawZ = p.z - Math.cos(ang) * bDist;
          const clamped = engine.resolveCollision(rawX, p.y, rawZ, 0.5);
          k.x = clamped.x; k.z = clamped.z;
          k.y = engine.getFloorHeight(k.x, k.z, p.y);
          k.facingYaw = Math.atan2(p.x - k.x, p.z - k.z);
          k.pathTimer = 0;
          state.camShake = Math.max(state.camShake || 0, 0.16);
          if (k.data.rigType === 'abyssal' || engine.waterMode > 0) audio.playWaterSplash(true);
          else audio.playBlinkGlitch();
        }
      }

      // In Slow-Burn Suspense Phases (UNEASY / WATCHED), killer stalks at a chilling distance until FINAL_HUNT!
      if (!allowDirectAttack) {
        if (dist3D < 8.5 && !p.hiding) {
          const mv = engine.resolveCollision(k.x - (dx / dist) * 2.2 * dt, k.y, k.z - (dz / dist) * 2.2 * dt, 0.42);
          k.x = mv.x; k.z = mv.z; k.y = engine.getFloorHeight(k.x, k.z, k.y);
          k.facingYaw = Math.atan2(dx, dz);
        } else if (sd && sd.phase === 'WATCHED' && dist3D > 14.5) {
          const mv = engine.resolveCollision(k.x + (dx / dist) * 1.45 * dt, k.y, k.z + (dz / dist) * 1.45 * dt, 0.42);
          k.x = mv.x; k.z = mv.z; k.y = engine.getFloorHeight(k.x, k.z, k.y);
          k.facingYaw = Math.atan2(dx, dz);
        }
        const tensionDanger = (sd ? sd.tension / 128 : 0.15);
        maxDanger = Math.max(maxDanger, tensionDanger);
        continue;
      }

      // v11.0 Museum Night Guard: Exhibit freezes DEAD STILL when watched directly OR via CCTV!
      if (k.data.freezeWhenWatched) {
        let watched = false;
        if (!p.hiding && dist3D < 32) {
          const lx = -Math.sin(p.yaw), lz = -Math.cos(p.yaw);
          const dotLook = (-dx / dist) * lx + (-dz / dist) * lz;
          if (dotLook > 0.45 && engine.hasLineOfSight(p.x, p.y + 1.5, p.z, k.x, k.y + 1.6, k.z)) {
            watched = true;
          }
        }
        if (state.cctvView) {
          const cv = state.cctvView;
          const cdx = k.x - cv.x, cdz = k.z - cv.z;
          const cdist = Math.hypot(cdx, cdz) || 0.001;
          const clx = -Math.sin(cv.yaw), clz = -Math.cos(cv.yaw);
          const cdot = (cdx / cdist) * clx + (cdz / cdist) * clz;
          if (cdot > 0.35 && cdist < 28) watched = true;
        }
        k.isFrozen = watched;
        if (watched) {
          k.aiState = 'STUN';
          maxDanger = Math.max(maxDanger, Math.max(0.20, 1 - dist3D / 16));
          continue;
        }
      } else {
        k.isFrozen = false;
      }

      // v10.0 Don't-Look Rage Mechanic (like SCP-096!) for Nextbots with rageOnLook
      if (k.data.rageOnLook && !k.enraged && !p.hiding) {
        const lx = -Math.sin(p.yaw), lz = -Math.cos(p.yaw);
        const dotLook = (-dx / dist) * lx + (-dz / dist) * lz;
        const los = dist3D < 36 && engine.hasLineOfSight(p.x, p.y + 1.5, p.z, k.x, k.y + 1.8, k.z);
        if (dotLook > 0.72 && los) {
          k.enraged = true;
          k.aiState = 'CHASE';
          state.camShake = Math.max(state.camShake || 0, 0.58);
          audio.playRageAlarm(0);
          if (callbacks.onRage) callbacks.onRage(k);
        }
      }

      // Line-of-sight & sound detection (ALWAYS relentless for Nextbots once enraged or non-rageOnLook!)
      const isNextbot = k.data.rigType === 'nextbot';
      const nbChase = isNextbot && (!k.data.rageOnLook || k.enraged);
      const canSee = !p.hiding && dist3D < (p.breathHeld ? 8.5 : (p.crawling ? 10.5 : (isNextbot ? 48.0 : 16.5))) && Math.abs(dy) < 3.6 &&
                     engine.hasLineOfSight(k.x, k.y + k.data.height * 0.72, k.z, p.x, p.y + 1.25, p.z);
      const hearDist = p.breathHeld ? 1.5 : (p.sprinting ? 17.5 : (p.crawling ? 2.2 : (p.crouching ? 3.8 : 7.8)));

      // Remember if killer SAW the player enter a wardrobe!
      if (p.hiding && k.sawPlayerHide) {
        k.aiState = 'CHASE';
      } else if (p.hiding && dist3D > 2.2) {
        if (k.aiState === 'CHASE') {
          k.aiState = 'INVESTIGATE_SOUND';
          k.investigatePos = { x: p.x, z: p.z };
        }
      } else if (nbChase || canSee || (!p.hiding && dist3D < hearDist) || (sd && sd.phase === 'FINAL_HUNT')) {
        if (k.aiState !== 'CHASE') {
          k.aiState = 'CHASE';
          k.lostSightTimer = 0;
          if (k.data.rigType === 'poppet') audio.playKnifeScrape();
          if (dist3D < 20.0) {
            audio.playVoice(k.data.voiceClip, {
              priority: 2, cooldown: 9.0,
              pos: { x: k.x, y: k.y + 1.4, z: k.z },
              gain: 0.95
            });
          }
          if (callbacks.onSpotted) callbacks.onSpotted(k);
        } else {
          k.lostSightTimer = 0;
        }
      } else if (k.aiState === 'CHASE' && !nbChase) {
        k.lostSightTimer = (k.lostSightTimer || 0) + dt;
        if (k.lostSightTimer > 5.5) k.aiState = 'PATROL';
      }

      // Periodic 3D Spatial Audio (zero overlap via priority queue & cooldown!)
      k.voiceCooldown -= dt;
      if (k.voiceCooldown <= 0) {
        k.voiceCooldown = k.aiState === 'CHASE' ? 11 + Math.random() * 6 : 14 + Math.random() * 10;
        if (dist3D < 17) {
          audio.playVoice(k.data.voiceClip, {
            priority: 0, cooldown: 10.0,
            pos: { x: k.x, y: k.y + 1.4, z: k.z },
            gain: Math.max(0.28, 1 - dist3D / 19),
            showSub: dist3D < 10.5
          });
        }
      }

      // Pick navigation target & speed
      let goalX = k.patrolTarget.x, goalZ = k.patrolTarget.z;
      let moveSpd = k.data.patrolSpeed || 2.0;

      if (k.aiState === 'CHASE') {
        anyChasing = true;
        goalX = p.x; goalZ = p.z;
        moveSpd = k.speed;
      } else if (k.aiState === 'INVESTIGATE_SOUND' && k.investigatePos) {
        goalX = k.investigatePos.x; goalZ = k.investigatePos.z;
        moveSpd = k.speed * 0.78;
        if (Math.hypot(goalX - k.x, goalZ - k.z) < 1.3) k.aiState = 'PATROL';
      } else {
        if (Math.hypot(goalX - k.x, goalZ - k.z) < 1.6) {
          const wp = k.waypoints && k.waypoints.length ? k.waypoints[Math.floor(Math.random() * k.waypoints.length)] : { x: (Math.random()-0.5)*22, z: (Math.random()-0.5)*22 };
          k.patrolTarget = { x: wp.x, z: wp.z };
          k.pathTimer = 0;
        }
      }

      // Refresh A* path cleanly so killer walks smoothly around walls & through doorways!
      k.pathTimer = (k.pathTimer || 0) - dt;
      if (k.pathTimer <= 0 || !k.path || k.path.length === 0) {
        k.pathTimer = k.aiState === 'CHASE' ? 0.45 : 1.1;
        k.path = window.GridPathfinder.findPath(k.x, k.z, goalX, goalZ);
      }

      const nextPt = k.path[0] || { x: goalX, z: goalZ };
      if (Math.hypot(nextPt.x - k.x, nextPt.z - k.z) < 0.75 && k.path.length > 1) k.path.shift();

      const tdx = nextPt.x - k.x, tdz = nextPt.z - k.z;
      const tlen = Math.hypot(tdx, tdz) || 1;
      const vx = (tdx / tlen) * moveSpd;
      const vz = (tdz / tlen) * moveSpd;

      const resolved = engine.resolveCollision(k.x + vx * dt, k.y, k.z + vz * dt, 0.42);
      // Smooth facing rotation toward movement direction
      const targetYaw = Math.atan2(tdx, tdz);
      let dYaw = targetYaw - (k.facingYaw || 0);
      while (dYaw > Math.PI) dYaw -= Math.PI * 2;
      while (dYaw < -Math.PI) dYaw += Math.PI * 2;
      k.facingYaw = (k.facingYaw || 0) + dYaw * Math.min(1, dt * 7.5);

      k.x = resolved.x;
      k.z = resolved.z;
      // Strict floor/stair grounding — zero floating or sinking!
      k.y = engine.getFloorHeight(k.x, k.z, k.y);

      const danger = !p.hiding ? Math.max(0, 1 - dist3D / 13.5) : Math.max(0, 0.48 - dist3D / 11);
      if (danger > maxDanger) maxDanger = danger;

      // Grab Kill / Closet Rip-Open Attack Check!
      const grabRange = k.data.rigType === 'poppet' ? 1.15 : 1.28;
      if (dist < grabRange && Math.abs(dy) < 1.35) {
        if (!p.hiding || k.sawPlayerHide) {
          onGrabKill(k);
          break;
        }
      }
    }

    return { maxDanger, anyChasing, flickerBoost };
  }
};
