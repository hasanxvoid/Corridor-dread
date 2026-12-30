// NIGHTMARE: THE FORGOTTEN PLACES (v6.0) — High-Detail Articulated 3D Human & Monster Rigs
// Zero blocky cubes, zero 2D sprites — sculpted anatomy, layered faces, weapons, antlers & twitch animations!

window.Characters3D = {
  _meshes: null,

  ensure(engine) {
    if (this._meshes) return this._meshes;
    const MB = window.MeshBuilder;
    const up = (arr) => engine.uploadMesh(arr);

    this._meshes = {
      head:      up(MB.ellipsoid(0.115, 0.138, 0.126, 16, 12)),
      jaw:       up(MB.ellipsoid(0.088, 0.068, 0.095, 12, 8, [1,1,1,1], 0,-0.065,0.032)),
      nose:      up(MB.taperedCylinder(0.012, 0.022, 0.056, 8, [1,1,1,1], 0,0.005,0.12)),
      brow:      up(MB.ellipsoid(0.095, 0.022, 0.042, 10, 6, [1,1,1,1], 0,0.048,0.098)),
      neck:      up(MB.taperedCylinder(0.052, 0.064, 0.13, 12)),
      torsoSlim: up(MB.taperedCylinder(0.185, 0.142, 0.45, 16, [1,1,1,1], 0,0,0, 0.72)),
      torsoBulk: up(MB.taperedCylinder(0.265, 0.215, 0.58, 16, [1,1,1,1], 0,0,0, 0.78)),
      torsoThin: up(MB.taperedCylinder(0.115, 0.085, 0.62, 12, [1,1,1,1], 0,0,0, 0.65)),
      shoulders: up(MB.ellipsoid(0.23, 0.075, 0.12, 12, 8)),
      pelvis:    up(MB.ellipsoid(0.165, 0.105, 0.125, 12, 8)),
      coatSkirt: up(MB.taperedCylinder(0.168, 0.285, 0.50, 16, [1,1,1,1], 0,0,0, 0.88, false)),
      nunHabit:  up(MB.taperedCylinder(0.175, 0.36, 1.08, 16, [1,1,1,1], 0,0,0, 0.90, false)),
      armSeg:    up(MB.capsule(0.050, 0.26, [1,1,1,1], 0,-0.13,0, 12)),
      foreSeg:   up(MB.capsule(0.042, 0.24, [1,1,1,1], 0,-0.12,0, 12)),
      thinArm:   up(MB.capsule(0.026, 0.44, [1,1,1,1], 0,-0.22,0, 10)),
      hand:      up(MB.ellipsoid(0.045, 0.056, 0.033, 10, 8)),
      legUpper:  up(MB.capsule(0.074, 0.35, [1,1,1,1], 0,-0.175,0, 12)),
      legLower:  up(MB.capsule(0.058, 0.35, [1,1,1,1], 0,-0.175,0, 12)),
      thinLeg:   up(MB.capsule(0.036, 0.56, [1,1,1,1], 0,-0.28,0, 10)),
      boot:      up(MB.ellipsoid(0.064, 0.050, 0.120, 12, 8, [1,1,1,1], 0,0.03,0.04)),
      eye:       up(MB.ellipsoid(0.022, 0.017, 0.018, 10, 8)),
      pupil:     up(MB.ellipsoid(0.011, 0.011, 0.012, 8, 6)),

      // Hair / Hoods / Masks / Helmets / Antlers
      hairCap:   up(MB.ellipsoid(0.126, 0.108, 0.136, 14, 10, [1,1,1,1], 0,0.05,-0.01)),
      ponytail:  up(MB.taperedCylinder(0.042, 0.020, 0.28, 10)),
      clownRuff: up(MB.taperedCylinder(0.24, 0.13, 0.09, 16)),
      clownHair: up(MB.ellipsoid(0.09, 0.10, 0.095, 10, 8)),
      dollHair:  up(MB.ellipsoid(0.145, 0.12, 0.135, 12, 8, [1,1,1,1], 0,0.04,-0.02)),
      nunVeil:   up(MB.taperedCylinder(0.138, 0.26, 0.48, 14, [1,1,1,1], 0,0,-0.02, 0.95, false)),
      maskFace:  up(MB.ellipsoid(0.114, 0.148, 0.082, 14, 10)),
      riotHelm:  up(MB.ellipsoid(0.155, 0.155, 0.165, 14, 10, [1,1,1,1], 0,0.02,-0.01)),
      visor:     up(MB.box(-0.12, -0.032, 0.09, 0.12, 0.036, 0.16, 1, 1)),
      bodycam:   up(MB.box(-0.042, -0.032, -0.02, 0.042, 0.032, 0.02, 1, 1)),
      backpack:  up(MB.box(-0.14, -0.18, -0.11, 0.14, 0.18, 0.04, 1, 1)),
      twigBranch: up(MB.taperedCylinder(0.012, 0.028, 0.56, 8)),
      anvilHead: up(MB.merge(
        MB.ellipsoid(0.11, 0.13, 0.10, 12, 8),
        MB.box(-0.46, 0.05, -0.05, 0.46, 0.13, 0.06, 1, 1),
        MB.taperedCylinder(0.46, 0.10, 0.18, 4, [1,1,1,1], 0, 0.02, 0, 0.25)
      )),
      dorsalFin: up(MB.blade(0.09, 0.48, 0.04, [0.06, 0.12, 0.15, 1], false)),

      // Signature 3D Horror Weapons
      knife: up(MB.merge(
        MB.taperedCylinder(0.022, 0.020, 0.14, 8, [0.16,0.10,0.07,1], 0,-0.06,0),
        MB.box(-0.035, 0.0, -0.012, 0.035, 0.02, 0.012, 1, 1, [0.22,0.22,0.24,1]),
        MB.blade(0.058, 0.38, 0.014, [0.80,0.82,0.86,1], true)
      )),
      ivHook: up(MB.merge(
        MB.taperedCylinder(0.016, 0.016, 0.96, 8, [0.58,0.62,0.64,1], 0,0.38,0),
        MB.blade(0.04, 0.24, 0.012, [0.68,0.10,0.10,1], true)
      )),
      baton: up(MB.merge(
        MB.taperedCylinder(0.030, 0.024, 0.62, 10, [0.18,0.19,0.21,1], 0,0.24,0),
        MB.box(-0.055, 0.44, -0.055, 0.055, 0.56, 0.055, 1, 1, [0.35,0.20,0.14,1])
      )),
      chainsaw: up(MB.merge(
        MB.box(-0.09, -0.08, -0.14, 0.09, 0.10, 0.14, 1, 1, [0.72,0.16,0.10,1]),
        MB.box(-0.018, -0.03, 0.12, 0.018, 0.05, 0.88, 1, 1, [0.64,0.66,0.70,1]),
        MB.box(-0.024, -0.04, 0.18, 0.024, 0.06, 0.84, 1, 1, [0.55,0.05,0.05,1])
      )),
      shears: up(MB.merge(
        MB.blade(0.038, 0.38, 0.012, [0.46,0.40,0.36,1], true),
        MB.taperedCylinder(0.016, 0.016, 0.20, 8, [0.25,0.16,0.10,1], -0.02,-0.10,0)
      )),
      ironCross: up(MB.merge(
        MB.box(-0.022, -0.14, -0.022, 0.022, 0.34, 0.022, 1, 1, [0.24,0.22,0.20,1]),
        MB.box(-0.14, 0.14, -0.022, 0.14, 0.185, 0.022, 1, 1, [0.24,0.22,0.20,1])
      )),
      claws: up(MB.merge(
        MB.blade(0.016, 0.28, 0.010, [0.85,0.88,0.92,1], true),
        MB.box(-0.042, 0.02, -0.008, -0.026, 0.25, 0.008, 1, 1, [0.75,0.1,0.1,1]),
        MB.box( 0.026, 0.02, -0.008,  0.042, 0.25, 0.008, 1, 1, [0.75,0.1,0.1,1])
      )),
      flashlight: up(MB.merge(
        MB.taperedCylinder(0.034, 0.024, 0.26, 12, [0.11,0.12,0.14,1]),
        MB.taperedCylinder(0.038, 0.034, 0.045, 12, [0.24,0.26,0.28,1], 0,-0.14,0)
      ))
    };
    return this._meshes;
  },

  // ==================== TRUE 3D ARTICULATED MONSTERS ====================
  drawKiller(engine, k, nowSec) {
    const M = this.ensure(engine);
    const rig = k.data.rigType;
    const isBlinker = rig === 'blinker';
    const isAbyssal = rig === 'abyssal';
    const isHollow = rig === 'hollow' || isBlinker;
    const isPoppet = rig === 'poppet';
    const isBulk = rig === 'butcher' || rig === 'subjectx' || rig === 'warden';
    const isFloat = rig === 'sister' || rig === 'mourner';

    const s = isPoppet ? 0.58 : (isHollow ? (isBlinker ? 1.18 : 1.32) : (rig === 'butcher' || rig === 'subjectx' || rig === 'warden' || isAbyssal ? 1.14 : (rig === 'martha' ? 0.90 : 1.02)));

    const aiState = k.aiState || 'PATROL';
    const isChasing = aiState === 'CHASE';
    const isGrab = aiState === 'GRAB_KILL';
    const isWatch = aiState === 'WATCH' || aiState === 'IDLE';
    const isStalk = aiState === 'STALK' || aiState === 'AMBUSH';
    const isCeiling = !!k.ceilingMode || aiState === 'CEILING_CRAWL';
    const isStun = k.stunTimer > 0;
    const freq = isGrab ? 28 : (isChasing ? 13.8 : (aiState === 'INVESTIGATE_SOUND' || aiState === 'INVESTIGATE' ? 8.6 : (isCeiling ? 11.2 : 4.8)));
    const phase = nowSec * freq + k.seed;
    const stride = isStun ? 0 : (isChasing ? 0.74 : (isWatch ? 0.04 : (isStalk ? 0.30 : 0.42)));
    const bob = isStun ? 0 : (isFloat ? Math.sin(nowSec * 2.2) * 0.08 : Math.abs(Math.sin(phase)) * (isChasing ? 0.095 : (isWatch ? 0.012 : 0.036)) * s);

    // Palettes per horror archetype
    let skin = [0.76, 0.72, 0.68], cloth = [0.12, 0.13, 0.16], accent = [0.35, 0.08, 0.08];
    if (isBlinker) {
      skin = [0.012, 0.012, 0.015]; cloth = [0.012, 0.012, 0.015]; accent = [0.01, 0.01, 0.012];
    } else if (isAbyssal) {
      skin = [0.08, 0.16, 0.18]; cloth = [0.04, 0.09, 0.12]; accent = [0.12, 0.72, 0.80];
    } else if (rig === 'patient') {
      skin = [0.68, 0.72, 0.66]; cloth = [0.58, 0.62, 0.58]; accent = [0.56, 0.07, 0.07];
    } else if (rig === 'subjectx') {
      skin = [0.56, 0.40, 0.36]; cloth = [0.18, 0.17, 0.16]; accent = [0.72, 0.08, 0.08];
    } else if (rig === 'mourner') {
      skin = [0.80, 0.82, 0.86]; cloth = [0.07, 0.07, 0.09]; accent = [0.42, 0.44, 0.48];
    } else if (rig === 'hollow') {
      skin = [0.08, 0.07, 0.06]; cloth = [0.07, 0.06, 0.05]; accent = [0.22, 0.16, 0.11];
    } else if (rig === 'warden') {
      skin = [0.32, 0.30, 0.28]; cloth = [0.14, 0.15, 0.17]; accent = [0.55, 0.28, 0.10];
    } else if (rig === 'poppet') {
      skin = [0.88, 0.80, 0.72]; cloth = [0.18, 0.25, 0.38]; accent = [0.72, 0.18, 0.08];
    } else if (rig === 'jester') {
      skin = [0.92, 0.90, 0.88]; cloth = [0.76, 0.72, 0.66]; accent = [0.78, 0.08, 0.08];
    } else if (rig === 'stalker') {
      skin = [0.88, 0.87, 0.85]; cloth = [0.11, 0.13, 0.17]; accent = [0.22, 0.24, 0.28];
    } else if (rig === 'sister') {
      skin = [0.78, 0.79, 0.82]; cloth = [0.06, 0.06, 0.08]; accent = [0.86, 0.84, 0.80];
    } else if (rig === 'butcher') {
      skin = [0.64, 0.50, 0.40]; cloth = [0.44, 0.12, 0.10]; accent = [0.22, 0.18, 0.14];
    } else if (rig === 'martha') {
      skin = [0.68, 0.66, 0.62]; cloth = [0.24, 0.20, 0.18]; accent = [0.42, 0.40, 0.38];
    }

    const hitTint = (v) => k.hitFlash > 0 ? [1.0, 0.25, 0.25] : (isStun ? [0.45, 0.82, 1.0] : v);
    const leanX = isGrab ? 0.38 : (isChasing ? 0.25 : (isStalk ? 0.19 : (rig === 'martha' || rig === 'patient' || isAbyssal ? 0.22 : 0.05)));
    const em = k.hitFlash > 0 ? 0.65 : (isBlinker ? 0.0 : (isChasing ? 0.12 : (isCeiling ? 0.12 : 0.03)));
    const twitch = (rig === 'patient' || rig === 'subjectx' || rig === 'hollow' || isBlinker) && Math.sin(nowSec * 19 + k.seed) > 0.74 ? (Math.sin(nowSec * 57) * 0.26) : 0;
    const headTilt = (isWatch ? Math.sin(nowSec * 1.4 + k.seed) * 0.32 : (isCeiling ? Math.sin(nowSec * 5) * 0.18 : 0.0)) + twitch;
    const disScale = aiState === 'DISAPPEAR' ? (0.86 + Math.sin(nowSec * 18) * 0.08) : 1.0;
    const roughBody = isAbyssal ? 0.14 : (isBlinker ? 0.96 : 0.74);

    let root = isCeiling
      ? engine._trsRoll(k.x, k.y + 0.55, k.z, k.facingYaw || 0, Math.PI, s * disScale, s * disScale, s * disScale)
      : engine._trsRoll(k.x, k.y + bob, k.z, k.facingYaw || 0, headTilt * 0.22, s * disScale, s * disScale, s * disScale);
    if (isStun) root = engine._rotX(root, -0.18 + Math.sin(nowSec * 36) * 0.06);
    if (isStalk) root = engine._rotX(root, 0.18);

    // Legs (Hollow Stalker & Blinker have ultra-long slender limbs)
    if (!isFloat) {
      const legM = isHollow ? M.thinLeg : M.legUpper;
      for (const side of [-1, 1]) {
        const legAng = Math.sin(phase) * stride * side;
        let hip = engine._rotX(engine._trans(root, side * (isHollow ? 0.09 : 0.105), isHollow ? 0.92 : 0.72, 0), legAng);
        engine.drawSolid(legM, hip, hitTint(cloth), roughBody, em);
        const kneeAng = Math.max(0, -legAng * 0.85);
        let knee = engine._rotX(engine._trans(hip, 0, isHollow ? -0.45 : -0.34, 0), kneeAng);
        engine.drawSolid(isHollow ? M.thinLeg : M.legLower, knee, hitTint(cloth), roughBody, em);
        engine.drawSolid(M.boot, engine._trans(knee, 0, isHollow ? -0.42 : -0.36, 0), hitTint(isBlinker ? cloth : [0.07, 0.06, 0.06]), roughBody, em);
      }
    } else {
      engine.drawSolid(M.nunHabit, engine._trans(root, 0, 0.56, 0), hitTint(cloth), 0.88, em);
    }

    // Pelvis & Torso
    let spine = engine._rotX(engine._trans(root, 0, isHollow ? 1.02 : 0.76, 0), leanX);
    engine.drawSolid(M.pelvis, spine, hitTint(cloth), roughBody, em);
    engine.drawSolid(isHollow ? M.torsoThin : (isBulk ? M.torsoBulk : M.torsoSlim), engine._trans(spine, 0, 0.28, 0), hitTint(cloth), roughBody, em);
    if (!isHollow) engine.drawSolid(M.shoulders, engine._trans(spine, 0, 0.48, 0), hitTint(cloth), roughBody, em);

    if (isAbyssal) {
      // Slick glossy dorsal spine fin rising behind shoulders
      engine.drawSolid(M.dorsalFin, engine._rotX(engine._trans(spine, 0, 0.42, -0.16), -0.45), hitTint(cloth), 0.14, 0.04);
    } else if (rig === 'patient') {
      engine.drawSolid(M.coatSkirt, engine._trans(spine, 0, 0.04, 0.01), hitTint([0.52, 0.50, 0.48]), 0.78, em);
      engine.drawSolid(M.coatSkirt, engine._scale(engine._trans(spine, 0, 0.22, 0.14), 0.58, 0.42, 0.22), hitTint(accent), 0.30, em);
    } else if (rig === 'subjectx') {
      engine.drawSolid(M.bodycam, engine._scale(engine._trans(spine, 0, 0.36, 0.16), 2.2, 1.4, 1.2), hitTint(accent), 0.35, 0.25);
    } else if (rig === 'warden') {
      engine.drawSolid(M.backpack, engine._scale(engine._trans(spine, 0, 0.30, -0.02), 1.35, 1.0, 1.2), hitTint([0.18,0.19,0.21]), 0.35, em);
    } else if (rig === 'jester') {
      engine.drawSolid(M.clownRuff, engine._trans(spine, 0, 0.52, 0), hitTint(accent), 0.68, em);
    } else if (rig === 'sister' || rig === 'mourner') {
      engine.drawSolid(M.clownRuff, engine._trans(spine, 0, 0.51, 0), hitTint(accent), 0.82, em);
    } else if (rig === 'butcher') {
      engine.drawSolid(M.coatSkirt, engine._trans(spine, 0, 0.04, 0.02), hitTint([0.52, 0.09, 0.09]), 0.42, em);
    }

    // Neck & Layered Sculpted Head
    let headM = engine._rotX(engine._trans(spine, 0, isHollow ? 0.74 : 0.64, 0.02), -leanX * 0.4 + Math.sin(nowSec * 3.1 + k.seed) * 0.06);
    headM = engine._mul(headM, engine._trsRoll(0, 0, 0, 0, headTilt * 0.75, 1, 1, 1));
    engine.drawSolid(M.neck, engine._trans(spine, 0, isHollow ? 0.60 : 0.53, 0), hitTint(skin), roughBody, em);
    if (isBlinker) {
      // Iconic viral "bro really turned around" wide flat triangular shadow head!
      engine.drawSolid(M.anvilHead, headM, hitTint(skin), 0.96, 0.0);
    } else {
      engine.drawSolid(M.head, headM, hitTint(skin), rig === 'poppet' ? 0.26 : roughBody, em);
    }
    if (!isHollow && rig !== 'warden' && !isAbyssal) {
      engine.drawSolid(M.jaw, headM, hitTint(skin), 0.62, em);
      engine.drawSolid(M.nose, headM, hitTint(skin), 0.58, em);
      engine.drawSolid(M.brow, headM, hitTint(skin), 0.66, em);
    }

    // Silhouettes / Antlers / Masks
    if (rig === 'hollow') {
      engine.drawSolid(M.twigBranch, engine._mul(headM, engine._trsRoll(-0.10, 0.26, -0.02, 0,  0.48, 1, 1, 1)), hitTint(accent), 0.85, em);
      engine.drawSolid(M.twigBranch, engine._mul(headM, engine._trsRoll( 0.10, 0.26, -0.02, 0, -0.48, 1, 1, 1)), hitTint(accent), 0.85, em);
      engine.drawSolid(M.twigBranch, engine._mul(headM, engine._trsRoll(-0.22, 0.44, -0.04, 0,  0.15, 0.6, 0.7, 0.6)), hitTint(accent), 0.85, em);
      engine.drawSolid(M.twigBranch, engine._mul(headM, engine._trsRoll( 0.22, 0.44, -0.04, 0, -0.15, 0.6, 0.7, 0.6)), hitTint(accent), 0.85, em);
    } else if (isAbyssal) {
      engine.drawSolid(M.dorsalFin, engine._scale(engine._rotX(engine._trans(headM, 0, 0.12, -0.09), -0.7), 0.65, 0.65, 0.65), hitTint(cloth), 0.14, 0.05);
    } else if (rig === 'warden') {
      engine.drawSolid(M.riotHelm, headM, hitTint([0.16, 0.17, 0.19]), 0.30, em);
      engine.drawSolid(M.visor, headM, hitTint([0.08, 0.08, 0.10]), 0.12, 0.12);
    } else if (rig === 'subjectx') {
      engine.drawSolid(M.visor, headM, hitTint([0.92, 0.12, 0.10]), 0.15, 0.85);
    } else if (rig === 'patient') {
      engine.drawSolid(M.hairCap, headM, hitTint([0.14, 0.13, 0.11]), 0.88, em);
    } else if (rig === 'mourner' || rig === 'sister') {
      engine.drawSolid(M.nunVeil, engine._trans(headM, 0, -0.04, -0.03), hitTint(cloth), 0.9, em);
    } else if (rig === 'poppet') {
      engine.drawSolid(M.dollHair, headM, hitTint(accent), 0.78, em);
    } else if (rig === 'jester') {
      engine.drawSolid(M.clownHair, engine._trans(headM, -0.13, 0.05, -0.02), hitTint(accent), 0.82, em);
      engine.drawSolid(M.clownHair, engine._trans(headM,  0.13, 0.05, -0.02), hitTint(accent), 0.82, em);
      engine.drawSolid(M.eye, engine._trans(headM, 0, -0.01, 0.13), hitTint([0.85, 0.04, 0.06]), 0.25, 0.25);
    } else if (rig === 'stalker' || rig === 'butcher') {
      engine.drawSolid(M.maskFace, engine._trans(headM, 0, 0, 0.06), hitTint(rig === 'stalker' ? [0.90,0.89,0.86] : [0.58,0.44,0.34]), 0.38, em);
      engine.drawSolid(M.hairCap, headM, hitTint([0.10, 0.08, 0.07]), 0.85, em);
    } else if (rig === 'martha') {
      engine.drawSolid(M.hairCap, headM, hitTint([0.55, 0.54, 0.52]), 0.9, em);
    }

    // Piercing Horror Eyes (tiny gleaming white pinpoint eyes on The Blinker!)
    const ec = k.data.eyeColor || [1, 0.2, 0.1];
    const eyeEm = isBlinker || isChasing || isGrab ? 1.0 : 0.80;
    const eScale = isBlinker ? 0.52 : (isHollow ? 0.65 : 1.0);
    for (const side of [-1, 1]) {
      engine.drawSolid(M.eye, engine._scale(engine._trans(headM, side * (isBlinker ? 0.055 : 0.042), isBlinker ? 0.072 : 0.024, isBlinker ? 0.105 : 0.125), eScale, eScale, eScale), ec, 0.10, eyeEm);
    }

    // Articulated Arms + Weapons
    const uArm = isHollow ? M.thinArm : M.armSeg;
    const fArm = isHollow ? M.thinArm : M.foreSeg;
    for (const side of [-1, 1]) {
      const isWeaponArm = (side === 1);
      let shAng = -Math.sin(phase) * stride * side;
      let elAng = -0.35;
      if (isGrab) {
        shAng = -1.72 + Math.sin(nowSec * 34 + side) * 0.32;
        elAng = -0.22;
      } else if (isChasing && isWeaponArm) {
        shAng = -1.35 + Math.sin(phase * 1.4) * 0.38;
        elAng = -0.52;
      } else if (isChasing && !isWeaponArm) {
        shAng = -0.88 + Math.sin(phase) * 0.48;
      } else if ((rig === 'butcher' || rig === 'warden' || rig === 'patient') && isWeaponArm) {
        shAng = -0.52; elAng = -0.62;
      }

      let shoulder = engine._rotX(engine._trans(spine, side * (isBulk ? 0.28 : (isHollow ? 0.18 : 0.22)), 0.49, 0), shAng);
      engine.drawSolid(uArm, shoulder, hitTint(cloth), 0.72, em);
      let elbow = engine._rotX(engine._trans(shoulder, 0, isHollow ? -0.40 : -0.25, 0), elAng);
      engine.drawSolid(fArm, elbow, hitTint(isFloat ? cloth : skin), 0.62, em);
      let handM = engine._trans(elbow, 0, isHollow ? -0.38 : -0.25, 0.02);
      engine.drawSolid(M.hand, handM, hitTint(skin), 0.55, em);

      if (isWeaponArm) {
        const wMat = engine._rotX(handM, Math.PI * 0.5);
        if (rig === 'patient')      engine.drawSolid(M.ivHook, wMat, [1,1,1], 0.25, 0.08);
        else if (rig === 'subjectx') engine.drawSolid(M.claws, wMat, [1,1,1], 0.22, 0.12);
        else if (rig === 'warden')  engine.drawSolid(M.baton, wMat, [1,1,1], 0.28, 0.08);
        else if (rig === 'hollow')   engine.drawSolid(M.claws, engine._scale(wMat, 1.3, 1.5, 1.2), [0.18,0.14,0.10], 0.75, 0.04);
        else if (rig === 'blinker')  engine.drawSolid(M.claws, engine._scale(wMat, 1.4, 1.65, 1.2), [0.02,0.02,0.025], 0.96, 0.0);
        else if (rig === 'abyssal')  engine.drawSolid(M.claws, engine._scale(wMat, 1.25, 1.4, 1.15), [0.12,0.68,0.78], 0.14, 0.12);
        else if (rig === 'mourner') engine.drawSolid(M.claws, wMat, [0.85,0.86,0.90], 0.35, 0.08);
        else if (rig === 'poppet')  engine.drawSolid(M.knife, wMat, [1,1,1], 0.2, 0.08);
        else if (rig === 'jester')  engine.drawSolid(M.claws, wMat, [1,1,1], 0.2, 0.08);
        else if (rig === 'stalker') engine.drawSolid(M.knife, wMat, [1,1,1], 0.18, 0.08);
        else if (rig === 'sister')  engine.drawSolid(M.ironCross, wMat, [1,1,1], 0.38, 0.12);
        else if (rig === 'butcher') engine.drawSolid(M.chainsaw, wMat, [1,1,1], 0.28, 0.12);
        else                        engine.drawSolid(M.shears, wMat, [1,1,1], 0.28, 0.08);
      }
    }
  },

  // ==================== REALISTIC 3RD-PERSON HUMAN SURVIVOR ====================
  drawSurvivor3rd(engine, p, sv, nowSec, danger01 = 0) {
    const M = this.ensure(engine);
    const freq = p.crawling ? 5.5 : (p.sprinting ? 14 : 9);
    const phase = nowSec * freq;
    const stride = p.moving ? (p.sprinting ? 0.68 : (p.crouching || p.crawling ? 0.26 : 0.40)) : 0.0;
    const stanceY = (p.crawling ? -0.78 : (p.crouching ? -0.34 : 0)) + (p.jumpY || 0);
    const bob = p.moving ? Math.abs(Math.sin(phase)) * 0.048 : Math.sin(nowSec * 2) * 0.012;

    let root = engine._trs(p.x, p.y + stanceY + bob, p.z, p.yaw + Math.PI, 0.99, 0.99, 0.99);
    if (p.crawling) root = engine._rotX(root, 1.08);

    // Legs & boots
    for (const side of [-1, 1]) {
      const ang = Math.sin(phase) * stride * side;
      let hip = engine._rotX(engine._trans(root, side * 0.105, 0.72, 0), ang);
      engine.drawSolid(M.legUpper, hip, sv.pantsCol, 0.76, 0.04);
      let knee = engine._rotX(engine._trans(hip, 0, -0.34, 0), Math.max(0, -ang * 0.85));
      engine.drawSolid(M.legLower, knee, sv.pantsCol, 0.76, 0.04);
      engine.drawSolid(M.boot, engine._trans(knee, 0, -0.36, 0), [0.09, 0.08, 0.07], 0.42, 0.04);
    }

    // Torso, sculpted shoulders, coat & tactical backpack
    let spine = engine._rotX(engine._trans(root, 0, 0.76, 0), p.crouching ? 0.30 : (p.sprinting ? 0.16 : 0.05));
    engine.drawSolid(M.pelvis, spine, sv.pantsCol, 0.76, 0.04);
    engine.drawSolid(M.torsoSlim, engine._trans(spine, 0, 0.26, 0), sv.coatCol, 0.70, 0.05);
    engine.drawSolid(M.shoulders, engine._trans(spine, 0, 0.47, 0), sv.coatCol, 0.70, 0.05);
    if (sv.id === 'ethan') engine.drawSolid(M.coatSkirt, engine._trans(spine, 0, 0.04, 0), sv.coatCol, 0.74, 0.04);
    engine.drawSolid(M.backpack, engine._trans(spine, 0, 0.28, -0.13), [0.16, 0.15, 0.13], 0.82, 0.03);
    engine.drawSolid(M.bodycam, engine._trans(spine, -0.08, 0.36, 0.14), sv.accentCol, 0.28, 0.28);

    // Realistic layered human head (jaw, nose, brow, glossy eyes + scared glance!)
    const glance = danger01 > 0.38 ? Math.sin(nowSec * 3.8) * 0.22 : 0;
    let headM = engine._mul(engine._trans(spine, 0, 0.63, 0), engine._trs(0, 0, 0, glance, 1, 1, 1));
    engine.drawSolid(M.neck, engine._trans(spine, 0, 0.52, 0), sv.skinCol, 0.62, 0.05);
    engine.drawSolid(M.head, headM, sv.skinCol, 0.54, 0.05);
    engine.drawSolid(M.jaw, headM, sv.skinCol, 0.56, 0.05);
    engine.drawSolid(M.nose, headM, sv.skinCol, 0.54, 0.05);
    engine.drawSolid(M.brow, headM, sv.hairCol, 0.78, 0.04);
    engine.drawSolid(M.hairCap, headM, sv.hairCol, 0.80, 0.04);
    if (sv.id === 'maya' || sv.id === 'elena') {
      engine.drawSolid(M.ponytail, engine._rotX(engine._trans(headM, 0, -0.02, -0.15), -0.4), sv.hairCol, 0.8, 0.04);
    }
    for (const side of [-1, 1]) {
      engine.drawSolid(M.eye, engine._trans(headM, side * 0.040, 0.022, 0.118), [0.95, 0.96, 0.98], 0.12, 0.15);
      engine.drawSolid(M.pupil, engine._trans(headM, side * 0.040, 0.022, 0.132), [0.10, 0.12, 0.14], 0.08, 0.05);
    }

    // Left arm holding flashlight, right arm trembling/swinging naturally
    let shL = engine._rotX(engine._trans(spine, -0.22, 0.46, 0), -1.18 + (p.pitch || 0) * 0.65);
    engine.drawSolid(M.armSeg, shL, sv.coatCol, 0.70, 0.05);
    let elL = engine._rotX(engine._trans(shL, 0, -0.25, 0), -0.32);
    engine.drawSolid(M.foreSeg, elL, sv.coatCol, 0.70, 0.05);
    engine.drawSolid(M.hand, engine._trans(elL, 0, -0.25, 0.02), sv.skinCol, 0.54, 0.05);
    engine.drawSolid(M.flashlight, engine._rotX(engine._trans(elL, 0, -0.29, 0.08), Math.PI * 0.5), [1,1,1], 0.25, 0.12);
    if (p.flashlightOn && p.battery > 0) {
      engine.drawSolid(engine.unitSphereBuf, engine._scale(engine._trans(elL, 0, -0.29, 0.22), 0.06, 0.06, 0.03), [1.0, 0.96, 0.85], 0.1, 1.0);
    }

    let shR = engine._rotX(engine._trans(spine, 0.22, 0.46, 0), -Math.sin(phase) * stride * 0.7 - 0.18);
    engine.drawSolid(M.armSeg, shR, sv.coatCol, 0.70, 0.05);
    let elR = engine._rotX(engine._trans(shR, 0, -0.25, 0), -0.38);
    engine.drawSolid(M.foreSeg, elR, sv.coatCol, 0.70, 0.05);
    engine.drawSolid(M.hand, engine._trans(elR, 0, -0.25, 0.02), sv.skinCol, 0.54, 0.05);
  },

  // ==================== 1ST-PERSON BODYCAM HANDS & TACTICAL FLASHLIGHT ====================
  drawSurvivor1stHands(engine, state, nowSec) {
    const M = this.ensure(engine);
    const gl = engine.gl;
    const p = state.player;
    const sv = state.survivorData;
    gl.clear(gl.DEPTH_BUFFER_BIT);

    const aspect = engine.canvas.width / Math.max(1, engine.canvas.height);
    gl.uniformMatrix4fv(engine.locs.u_proj, false, engine._mat4Perspective((60 * Math.PI) / 180, aspect, 0.04, 10));
    gl.uniformMatrix4fv(engine.locs.u_view, false, engine._mat4LookAt([0,0,0],[0,0,-1],[0,1,0]));
    gl.uniform3f(engine.locs.u_camPos, 0, 0, 0);

    const fRate = p.crawling ? 5.5 : (p.sprinting ? 13.5 : 8.5);
    const swayX = p.moving ? Math.cos(nowSec * fRate) * (p.sprinting ? 0.032 : 0.020) : Math.sin(nowSec * 1.8) * 0.006;
    const swayY = p.moving ? Math.abs(Math.sin(nowSec * fRate)) * -(p.sprinting ? 0.032 : 0.022) : Math.cos(nowSec * 2.0) * 0.005;
    const tremble = (state.danger01 || 0) * 0.015;
    const tx = tremble > 0.002 ? Math.sin(nowSec * 36) * tremble : 0;

    // LEFT ARM: Tactical xenon flashlight
    let leftArm = engine._rotX(engine._trs(-0.34 + swayX + tx * 0.4, -0.32 + swayY, -0.34, 0.16, 0.92, 0.92, 0.92), Math.PI * 0.5 + 0.08);
    engine.drawSolid(M.foreSeg, leftArm, sv.coatCol, 0.72, 0.22);
    engine.drawSolid(M.hand, engine._trans(leftArm, 0, -0.25, 0), sv.skinCol, 0.55, 0.24);
    engine.drawSolid(M.flashlight, engine._trans(leftArm, 0, -0.32, 0.03), [1,1,1], 0.24, 0.22);
    if (p.flashlightOn && p.battery > 0 && !state.blackoutActive) {
      engine.drawSolid(engine.unitSphereBuf, engine._scale(engine._trans(leftArm, 0, -0.47, 0.03), 0.062, 0.024, 0.062), [1.0, 0.98, 0.88], 0.1, 1.0);
    }

    // RIGHT ARM: trembling survivor hand (steady/raised when holding breath!)
    const breathOff = p.breathHeld ? 0.08 : 0.0;
    let rightArm = engine._rotX(engine._trs(0.36 - swayX + tx, -0.35 + swayY + breathOff, -0.30, -0.16, 0.90, 0.90, 0.90), Math.PI * 0.5 + 0.06);
    engine.drawSolid(M.foreSeg, rightArm, sv.coatCol, 0.72, 0.22);
    engine.drawSolid(M.hand, engine._trans(rightArm, 0, -0.25, 0), sv.skinCol, 0.55, 0.24);
  }
};
