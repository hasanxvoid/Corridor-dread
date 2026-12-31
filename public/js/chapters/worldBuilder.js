// NIGHTMARE: THE FORGOTTEN PLACES (v6.0) — World Builders for All 5 Campaign Levels + Classic Bonus Chapters
// Includes: Interactive Swinging Doors, Hospital Beds, Wheelchairs, Tube Lights, CCTV, Mirrors, Totems,
// Electric Chair, Broken Car, Breakers, Lockers, Blood Writings, Rain/Dust Atmosphere & A* Grid.

window.WorldBuilder = {
  build(engine, chapter, keysNeeded) {
    const gl = engine.gl;
    if (gl) engine.staticBatches.forEach(b => gl.deleteBuffer(b.buf));
    engine.staticBatches = [];
    engine.walls = [];
    engine.doors = [];
    engine.ramps = [];
    engine.floorZones = [];
    engine.pointLights = [];
    engine.props = [];
    engine.particles = [];
    engine.scareZones = [];
    engine.ticketTaken = false;
    engine.strobeWhite = 0;

    engine.fogColor = chapter.fogColor || [0.015, 0.02, 0.028];
    engine.fogDensity = chapter.fogDensity || 0.052;
    engine.ambientLevel = chapter.ambient || 0.16;
    engine.isOutdoor = !!chapter.isOutdoor;
    engine.colorGrade = chapter.grade || [0.94, 0.98, 1.02];
    engine.waterMode = chapter.waterMode || 0;
    engine.waterLevel = chapter.waterLevel !== undefined ? chapter.waterLevel : 0.0;
    engine.waterColor = chapter.waterColor || [0.10, 0.56, 0.62];
    engine.waterCaustics = chapter.waterCaustics || 0.0;
    engine.initAtmosphere(!!chapter.hasRain);

    const MB = window.MeshBuilder;
    const batches = {};
    const addG = (tex, verts) => {
      if (!batches[tex]) batches[tex] = [];
      for (let i = 0; i < verts.length; i++) batches[tex].push(verts[i]);
    };
    const addWall = (x0, y0, z0, x1, y1, z1, tex, uv = 0.35, col = [1,1,1,1], colOn = true) => {
      addG(tex, MB.box(x0, y0, z0, x1, y1, z1, uv, uv, col, true));
      if (colOn) engine.walls.push({ minX: x0, maxX: x1, minY: y0, maxY: y1, minZ: z0, maxZ: z1 });
    };
    const addFloor = (x0, z0, x1, z1, y, tex, uv = 0.38, col = [1,1,1,1]) => {
      const a = [];
      MB.pushQuad(a, [x0,y,z1],[x1,y,z1],[x1,y,z0],[x0,y,z0], [0,1,0], 0,0, Math.abs(x1-x0)*uv, Math.abs(z1-z0)*uv, col);
      addG(tex, a);
      engine.floorZones.push({ minX: x0, maxX: x1, minZ: z0, maxZ: z1, y });
    };
    const addCeil = (x0, z0, x1, z1, y, tex, uv = 0.35) => {
      const a = [];
      MB.pushQuad(a, [x0,y,z0],[x1,y,z0],[x1,y,z1],[x0,y,z1], [0,-1,0], 0,0, Math.abs(x1-x0)*uv, Math.abs(z1-z0)*uv, [0.76,0.78,0.80,1]);
      addG(tex, a);
    };
    const addPanel = (x, y, z, w, h, rotY, tex) => {
      const a = [], hw = w / 2, hh = h / 2;
      if (Math.abs(rotY) < 0.1) MB.pushQuad(a, [x-hw,y-hh,z],[x+hw,y-hh,z],[x+hw,y+hh,z],[x-hw,y+hh,z], [0,0,1], 0,0,1,1, [1,1,1,1]);
      else if (Math.abs(rotY - Math.PI) < 0.1) MB.pushQuad(a, [x+hw,y-hh,z],[x-hw,y-hh,z],[x-hw,y+hh,z],[x+hw,y+hh,z], [0,0,-1], 0,0,1,1, [1,1,1,1]);
      else if (rotY > 0) MB.pushQuad(a, [x,y-hh,z+hw],[x,y-hh,z-hw],[x,y+hh,z-hw],[x,y+hh,z+hw], [1,0,0], 0,0,1,1, [1,1,1,1]);
      else MB.pushQuad(a, [x,y-hh,z-hw],[x,y-hh,z+hw],[x,y+hh,z+hw],[x,y+hh,z-hw], [-1,0,0], 0,0,1,1, [1,1,1,1]);
      addG(tex, a);
    };
    const addDoor = (x, y, z, w = 2.0, h = 2.65, axis = 'x', texKey = 'door_horror', open = false) => {
      const isX = axis === 'x';
      const hingeX = isX ? x - w / 2 : x;
      const hingeZ = isX ? z : z + w / 2;
      const rotY = isX ? 0 : Math.PI / 2;
      const colBox = isX
        ? { minX: x - w / 2, maxX: x + w / 2, minY: y, maxY: y + h, minZ: z - 0.12, maxZ: z + 0.12 }
        : { minX: x - 0.12, maxX: x + 0.12, minY: y, maxY: y + h, minZ: z - w / 2, maxZ: z + w / 2 };
      engine.doors.push({
        id: `door_${engine.doors.length}`,
        x, y, z, w, h, thickness: 0.12,
        hingeX, hingeZ, rotY,
        open, angle: open ? 1.42 : 0.0,
        locked: false, texKey, colBox
      });
    };
    const addCloset = (x, y, z, tex = 'door_horror', col = [0.60,0.48,0.40,1]) => {
      addWall(x - 0.62, y, z - 0.52, x + 0.62, y + 2.35, z + 0.52, tex, 0.6, col, false);
      engine.props.push({ type: 'closet', x, y, z });
    };
    const addBloodTrail = (x0, z0, x1, z1, y = 0.016) => {
      const a = [];
      MB.pushQuad(a, [x0-0.28,y,z0],[x0+0.28,y,z0],[x1+0.42,y,z1],[x1-0.42,y,z1], [0,1,0], 0,0,1,1, [0.48,0.02,0.02,0.92]);
      addG('wall_slaughter', a);
    };
    const addTube = (x, z, y = 3.55, rot = 0, red = false) => {
      engine.props.push({ type: 'tube_light', x, y, z, rot, red });
    };

    const t = chapter.theme;
    let spawn = { x: 0, y: 0, z: 16.5, yaw: 0 };
    let exitPos = { x: 0, y: 0, z: 19.6 };
    let killerSpawns = [];
    let keySpots = [];
    let noteSpots = [];
    let waypoints = [];
    let bounds = { minX: -20, maxX: 20, minZ: -20, maxZ: 20 };

    if (t === 'vice_city') {
      // ==================== v12.0 VICE NIGHT: GTA-STYLE MIAMI NEON OPEN HORROR (110x110m!) ====================
      bounds = { minX: -54, maxX: 54, minZ: -54, maxZ: 54 };
      // Rain-slicked central 2-lane neon highway + concrete sidewalks
      addFloor(-54, -54, 54, 54, 0, 'urban_asphalt', 0.18);
      addFloor(-9.5, -54, 9.5, 54, 0.02, 'vice_road', 0.11);
      addFloor(-54, -9.5, 54, 9.5, 0.02, 'vice_road', 0.11);

      // Perimeter city skyline walls
      addWall(-54.8, 0, -54.8,  54.8, 20, -54.0, 'vice_hotel', 0.10);
      addWall(-54.8, 0,  54.0,  54.8, 20,  54.8, 'vice_hotel', 0.10);
      addWall(-54.8, 0, -54.0, -54.0, 20,  54.0, 'vice_hotel', 0.10);
      addWall( 54.0, 0, -54.0,  54.8, 20,  54.0, 'vice_hotel', 0.10);

      // 4 Art-Deco Neon Motels & Nightclub Blocks with wide looping alleys!
      [
        [-44, -44, -15, -15, 16.0],
        [ 15, -44,  44, -15, 20.0],
        [-44,  15, -15,  40, 14.0],
        [ 15,  15,  44,  40, 18.0]
      ].forEach(([x0, z0, x1, z1, h]) => {
        addWall(x0, 0, z0, x1, h, z1, 'vice_hotel', 0.12);
      });
      // Elevated motel sidewalks
      [[-46, -46, -13, -13], [13, -46, 46, -13], [-46, 13, -13, 42], [13, 13, 46, 42]].forEach(([x0, z0, x1, z1]) => {
        addFloor(x0, z0, x1, z1, 0.14, 'urban_concrete', 0.25);
      });

      // Neon Cyan & Hot-Pink Boulevard Streetlamps + Palm Trees!
      for (let z = -38; z <= 38; z += 19) {
        const isPink = ((z + 38) / 19) % 2 === 0;
        const nCol = isPink ? [1.0, 0.18, 0.72] : [0.10, 0.92, 1.0];
        engine.props.push({ type: 'neon_lamp', x: -11.0, z, col: nCol });
        engine.props.push({ type: 'neon_lamp', x:  11.0, z, col: isPink ? [0.10, 0.92, 1.0] : [1.0, 0.18, 0.72] });
        engine.props.push({ type: 'palm_tree', x: -12.8, z: z + 7, rot: z * 0.4 });
        engine.props.push({ type: 'palm_tree', x:  12.8, z: z - 7, rot: z * 0.7 });
      }

      // 2 DRIVABLE VICE MUSCLE COUPES! (One right in front of spawn!)
      engine.props.push({
        type: 'drive_car', x: 2.6, y: 0, z: 26.2, yaw: 0.0,
        col: [0.12, 0.12, 0.18], underglow: [0.10, 0.94, 1.0],
        wheelSpin: 0, speed: 0, occupied: false
      });
      engine.props.push({
        type: 'drive_car', x: -24.0, y: 0, z: -2.5, yaw: Math.PI / 2,
        col: [0.58, 0.06, 0.18], underglow: [1.0, 0.18, 0.72],
        wheelSpin: 0, speed: 0, occupied: false
      });

      // Dynamic Cyan / Magenta / Warm Sodium Neon Lights!
      engine.pointLights.push(
        { x:   0, y: 6.5, z:  26, r: 0.14, g: 0.92, b: 1.00, flicker: false },
        { x:   0, y: 6.5, z:   0, r: 1.00, g: 0.20, b: 0.75, flicker: true },
        { x:   0, y: 6.5, z: -26, r: 0.16, g: 0.94, b: 1.00, flicker: false },
        { x: -26, y: 6.5, z:   0, r: 1.00, g: 0.24, b: 0.68, flicker: true },
        { x:  26, y: 6.5, z:   0, r: 0.22, g: 0.88, b: 1.00, flicker: false },
        { x: -28, y: 6.5, z: -28, r: 1.00, g: 0.45, b: 0.18, flicker: true },
        { x:  28, y: 6.5, z:  28, r: 1.00, g: 0.22, b: 0.72, flicker: false },
        { x:   0, y: 4.5, z: -50, r: 0.16, g: 1.00, b: 0.46, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 30.0, yaw: 0 };
      exitPos = { x: 0, y: 0, z: -52.5 };
      keySpots = [
        { x: -32.0, y: 0.22, z:  3.0 },
        { x:  32.0, y: 0.22, z: -3.0 },
        { x:   0.0, y: 0.22, z: -36.0 }
      ];
      noteSpots = [{ x: -2.2, y: 0.18, z: 26.5, idx: 0 }];
      killerSpawns = [
        { x:  -2.5, y: 0, z:   4.0 },
        { x: -28.0, y: 0, z:  -4.0 },
        { x:  28.0, y: 0, z:   4.0 },
        { x:   0.0, y: 0, z: -30.0 },
        { x:  24.0, y: 0, z: -28.0 }
      ];
      waypoints = [
        { x: 0, z: 22 }, { x: 0, z: 0 }, { x: 0, z: -24 },
        { x: -28, z: 0 }, { x: 28, z: 0 }, { x: -46, z: -46 }, { x: 46, z: -46 }
      ];

    } else if (t === 'museum_night') {
      // ==================== v11.0 NIGHT GUARD MUSEUM (12:00 AM -> 6:00 AM) ====================
      bounds = { minX: -26, maxX: 26, minZ: -26, maxZ: 26 };
      addFloor(-26, -26, 26, 26, 0, 'museum_marble', 0.32);
      addCeil(-26, -26, 26, 26, 4.4, 'ceiling_dark', 0.28);

      // Outer luxury museum gallery walls
      addWall(-26.4, 0, -26.4,  26.4, 4.4, -26.0, 'museum_wall', 0.28);
      addWall(-26.4, 0,  26.0,  26.4, 4.4,  26.4, 'museum_wall', 0.28);
      addWall(-26.4, 0, -26.0, -26.0, 4.4,  26.0, 'museum_wall', 0.28);
      addWall( 26.0, 0, -26.0,  26.4, 4.4,  26.0, 'museum_wall', 0.28);

      // Security Guard Office (South Wing: X -5.5..5.5, Z 15.5..26.0) w/ wide doorway & swinging security door
      addWall(-5.8, 0, 15.2, -1.6, 4.4, 15.6, 'museum_wall', 0.32);
      addWall( 1.6, 0, 15.2,  5.8, 4.4, 15.6, 'museum_wall', 0.32);
      addWall(-5.8, 0, 15.6, -5.4, 4.4, 26.0, 'museum_wall', 0.32);
      addWall( 5.4, 0, 15.6,  5.8, 4.4, 26.0, 'museum_wall', 0.32);
      addDoor(0, 0, 15.4, 3.2, 2.8, 'x', 'hazard_door', true);

      // Security Desk & CCTV Monitor Console inside Office
      addWall(-2.2, 0, 21.8, 2.2, 0.92, 23.0, 'door_horror', 0.5, [0.28, 0.22, 0.18, 1], true);
      engine.props.push({ type: 'cctv_console', x: 0, y: 0.95, z: 22.3 });
      engine.props.push({ type: 'breaker', x: -5.0, y: 0, z: 20.0, rot: Math.PI / 2 });

      // Grand Rotunda marble pillars (wide sightlines so exhibits freeze when watched!)
      [[-8.5, -8.5], [8.5, -8.5], [-8.5, 6.5], [8.5, 6.5]].forEach(([px, pz]) => {
        addWall(px - 1.1, 0, pz - 1.1, px + 1.1, 4.4, pz + 1.1, 'urban_concrete', 0.35, [0.85, 0.85, 0.82, 1]);
      });

      // West Egyptian Wing & East Armory Wing partial dividers (with wide gallery arches)
      addWall(-16.5, 0, -2.5, -16.0, 4.4, -14.5, 'museum_wall', 0.32);
      addWall(-16.5, 0,  2.5, -16.0, 4.4,  12.5, 'museum_wall', 0.32);
      addWall( 16.0, 0, -2.5,  16.5, 4.4, -14.5, 'museum_wall', 0.32);
      addWall( 16.0, 0,  2.5,  16.5, 4.4,  12.5, 'museum_wall', 0.32);

      // Empty Exhibit Display Pedestals (from which the statues stepped down!)
      [[-20.5, -8.0], [20.5, -8.0], [0.0, -20.5], [-10.5, -19.5], [10.5, -19.5]].forEach(([px, pz]) => {
        addWall(px - 1.0, 0, pz - 1.0, px + 1.0, 0.72, pz + 1.0, 'urban_concrete', 0.5, [0.42, 0.14, 0.16, 1]);
      });

      // Museum Gallery Paintings & Overhead CCTV Cameras
      addPanel(-25.88, 2.2,  0.0, 2.8, 2.2,  Math.PI / 2, 'painting_cursed');
      addPanel( 25.88, 2.2,  0.0, 2.8, 2.2, -Math.PI / 2, 'painting_cursed');
      addPanel(  0.0,  2.2, -25.88, 3.2, 2.4, 0, 'painting_cursed');
      engine.props.push({ type: 'cctv', x:  0.0, y: 4.1, z:  12.5, rot: Math.PI });
      engine.props.push({ type: 'cctv', x: -18.0, y: 4.1, z:  0.0, rot: Math.PI / 2 });
      engine.props.push({ type: 'cctv', x:  18.0, y: 4.1, z:  0.0, rot: -Math.PI / 2 });

      addCloset(-4.5, 0, 17.5);
      addCloset( 4.5, 0, 17.5);

      // Warm Museum Spotlights + Security Office Cool Lamp
      engine.pointLights.push(
        { x:   0.0, y: 3.4, z:  20.5, r: 0.72, g: 0.90, b: 1.00, flicker: false },
        { x:   0.0, y: 3.8, z:  -1.0, r: 1.00, g: 0.84, b: 0.58, flicker: true, needsPower: true },
        { x: -20.5, y: 3.8, z:  -8.0, r: 1.00, g: 0.72, b: 0.30, flicker: true, needsPower: true },
        { x:  20.5, y: 3.8, z:  -8.0, r: 0.92, g: 0.32, b: 0.28, flicker: true, needsPower: true },
        { x:   0.0, y: 3.8, z: -20.5, r: 0.88, g: 0.92, b: 1.00, flicker: true, needsPower: true },
        { x: -12.0, y: 3.6, z:  10.0, r: 0.95, g: 0.78, b: 0.52, flicker: false, needsPower: true },
        { x:  12.0, y: 3.6, z:  10.0, r: 0.95, g: 0.78, b: 0.52, flicker: false, needsPower: true }
      );

      spawn = { x: 0, y: 0, z: 18.8, yaw: 0 };
      exitPos = { x: 0, y: 0, z: 25.4 };
      keySpots = [];
      noteSpots = [{ x: -1.8, y: 0.95, z: 22.0, idx: 0 }];
      killerSpawns = [
        { x:   0.0, y: 0, z: -12.5 },
        { x: -20.5, y: 0, z:  -8.0 },
        { x:  20.5, y: 0, z:  -8.0 },
        { x:  10.5, y: 0, z: -18.5 }
      ];
      waypoints = [
        { x: 0, z: 10 }, { x: 0, z: -2 }, { x: -13, z: 0 }, { x: 13, z: 0 },
        { x: -20, z: -12 }, { x: 20, z: -12 }, { x: 0, z: -19 }
      ];

    } else if (t === 'nextbot_city' || t === 'nextbot_garage') {
      // ==================== v10.0 GMOD-STYLE REALISTIC NEXTBOT CHASE SANDBOX (92x92m!) ====================
      const isNight = (t === 'nextbot_garage');
      bounds = { minX: -46, maxX: 46, minZ: -46, maxZ: 46 };
      addFloor(-46, -46, 46, 46, 0, 'urban_asphalt', 0.24);
      if (isNight) {
        addCeil(-46, -46, 46, 46, 6.2, 'urban_concrete', 0.14);
      }

      // Tall brutalist perimeter walls (looks like gm_bigcity / concrete urban arena!)
      const wallH = isNight ? 6.2 : 18.0;
      addWall(-46.8, 0, -46.8,  46.8, wallH, -46.0, 'urban_concrete', 0.12);
      addWall(-46.8, 0,  46.0,  46.8, wallH,  46.8, 'urban_concrete', 0.12);
      addWall(-46.8, 0, -46.0, -46.0, wallH,  46.0, 'urban_concrete', 0.12);
      addWall( 46.0, 0, -46.0,  46.8, wallH,  46.0, 'urban_concrete', 0.12);

      if (isNight) {
        // Underground parking garage brutalist support columns + fluorescent strip lights
        for (let px = -32; px <= 32; px += 16) {
          for (let pz = -32; pz <= 32; pz += 16) {
            if (Math.abs(px) < 4 && pz > 8) continue;
            addWall(px - 1.3, 0, pz - 1.3, px + 1.3, 6.2, pz + 1.3, 'urban_concrete', 0.25);
            engine.props.push({ type: 'tube_light', x: px, y: 6.08, z: pz + 5.5, rot: 0, red: (px === 0 && pz < 0) });
          }
        }
        // Concrete wheel-stop dividers for tight juking
        [[-10, 12], [11, 2], [-18, -14], [16, -22]].forEach(([vx, vz]) => {
          addWall(vx - 2.2, 0, vz - 0.55, vx + 2.2, 1.15, vz + 0.55, 'urban_concrete', 0.35);
        });
        engine.pointLights.push(
          { x:   0, y: 4.8, z:  16, r: 0.72, g: 0.76, b: 0.82, flicker: false },
          { x:   0, y: 4.8, z:  -4, r: 0.92, g: 0.18, b: 0.14, flicker: true },
          { x: -20, y: 4.8, z: -12, r: 0.74, g: 0.78, b: 0.84, flicker: true },
          { x:  20, y: 4.8, z: -12, r: 0.70, g: 0.74, b: 0.82, flicker: false },
          { x:   0, y: 4.8, z: -28, r: 0.92, g: 0.14, b: 0.12, beacon: true },
          { x: -22, y: 4.8, z:  22, r: 0.70, g: 0.74, b: 0.80, flicker: true },
          { x:  22, y: 4.8, z:  22, r: 0.70, g: 0.74, b: 0.80, flicker: false }
        );
      } else {
        // Open brutalist GMod city blocks with wide sprinting avenues & looping alleys!
        const blocks = [
          [-34, -34, -14, -14, 15.0],
          [ 14, -34,  34, -14, 19.0],
          [-34,  10, -14,  28, 12.5],
          [ 14,  10,  34,  28, 16.5],
          [ -9, -12,   9,  -4,  4.2], // central low concrete bunker block to loop around!
        ];
        blocks.forEach(([x0, z0, x1, z1, h]) => {
          addWall(x0, 0, z0, x1, h, z1, 'urban_concrete', 0.14);
        });
        // Subtle elevated concrete sidewalks around buildings
        [[-36, -36, -12, -12], [12, -36, 36, -12], [-36, 8, -12, 30], [12, 8, 36, 30]].forEach(([x0, z0, x1, z1]) => {
          addFloor(x0, z0, x1, z1, 0.14, 'urban_concrete', 0.25);
        });
        // Realistic textured brutalist concrete jersey barriers for dodging (zero boxy cartoon cars!)
        [[-22, 0], [22, -2], [-6, 16], [6, -24]].forEach(([vx, vz]) => {
          addWall(vx - 2.6, 0, vz - 0.45, vx + 2.6, 1.15, vz + 0.45, 'urban_concrete', 0.32);
        });
        engine.pointLights.push(
          { x:   0, y: 7.5, z:  16, r: 0.38, g: 0.40, b: 0.44, flicker: false },
          { x:   0, y: 7.5, z: -22, r: 0.38, g: 0.40, b: 0.44, flicker: false },
          { x: -24, y: 7.5, z:   0, r: 0.35, g: 0.37, b: 0.40, flicker: false },
          { x:  24, y: 7.5, z:   0, r: 0.35, g: 0.37, b: 0.40, flicker: false }
        );
      }

      spawn = { x: 0, y: 0, z: 26.0, yaw: 0 };
      exitPos = { x: 0, y: 0, z: -43.5 };
      keySpots = [];
      noteSpots = [];
      killerSpawns = [
        { x:   0.0, y: 0, z:   3.0 },  // Right down the wide avenue so you SEE it immediately!
        { x: -24.0, y: 0, z:  -4.0 },
        { x:  24.0, y: 0, z:  -4.0 },
        { x: -20.0, y: 0, z: -28.0 },
        { x:  20.0, y: 0, z: -28.0 }
      ];
      waypoints = [
        { x: 0, z: 18 }, { x: 0, z: -20 }, { x: -26, z: 0 }, { x: 26, z: 0 },
        { x: -38, z: -38 }, { x: 38, z: -38 }, { x: -38, z: 36 }, { x: 38, z: 36 }
      ];

    } else if (t === 'scare_mall') {
      // ==================== USA / MALL WALK-THROUGH SCARE HOUSE ATTRACTION ====================
      // Ticket Booth Lobby -> Blackout Rubber Curtain -> 6 Side-Wall Lunge Scare Zones -> Green EXIT!
      bounds = { minX: -16, maxX: 16, minZ: -22, maxZ: 24 };
      addFloor(-16, -22, 16, 24, 0, 'scare_floor', 0.42);
      addCeil(-16, -22, 16, 24, 3.65, 'ceiling_dark', 0.35);

      // Outer perimeter pitch-black attraction walls
      addWall(-16.4, 0, -22.4, 16.4, 3.65, -22.0, 'scare_black_wall', 0.35);
      addWall(-16.4, 0,  24.0, 16.4, 3.65,  24.4, 'scare_black_wall', 0.35);
      addWall(-16.4, 0, -22.0, -16.0, 3.65, 24.0, 'scare_black_wall', 0.35);
      addWall( 16.0, 0, -22.0,  16.4, 3.65, 24.0, 'scare_black_wall', 0.35);

      // 1. TICKET BOOTH LOBBY (X: -5.5..5.5, Z: 15.6..24.0)
      addWall(-5.8, 0, 15.6, -5.4, 3.65, 24.0, 'granny_plaster', 0.35);
      addWall( 5.4, 0, 15.6,  5.8, 3.65, 24.0, 'granny_plaster', 0.35);
      // Front entrance wall with center doorway opening (X: -1.8..1.8)
      addWall(-5.8, 0, 15.2, -1.8, 3.65, 15.6, 'scare_black_wall', 0.36);
      addWall( 1.8, 0, 15.2,  5.8, 3.65, 15.6, 'scare_black_wall', 0.36);
      // Big Glowing TICKETS / SCARE HOUSE Marquee right above entrance!
      addPanel(0, 2.72, 15.65, 4.9, 1.55, 0, 'scare_ticket_sign');
      // Hanging black rubber strip curtain across entrance (walk-through, colOn = false!)
      addPanel(0, 1.68, 15.18, 3.6, 3.3, 0, 'scare_curtain');
      // Queue rope barrier posts guiding straight to ticket booth
      addWall(-1.85, 0, 17.0, -1.70, 0.92, 21.0, 'hazard_door', 0.8, [0.52, 0.06, 0.08, 1], true);
      // Ticket Kiosk Booth + Sliding Turnstile Bar
      engine.props.push({ type: 'ticket_booth', x: 3.15, y: 0, z: 18.4, rot: -0.35, ticketTaken: false });
      engine.props.push({ type: 'ticket_gate', x: 0, y: 0, z: 16.0, rot: 0, opened: false, openProgress: 0 });

      // 2. CORRIDOR 1 — BLACKOUT ENTRY (X: -2.4..2.4, Z: 4.5..15.2)
      addWall(-2.8, 0, -1.8, -2.4, 3.65, 15.2, 'scare_black_wall', 0.38);
      addWall( 2.4, 0,  4.8,  2.8, 3.65, 15.2, 'scare_black_wall', 0.38);
      // Rubber curtain mid-corridor (walk-through scare transition!)
      addPanel(0, 1.68, 9.2, 4.6, 3.25, 0, 'scare_curtain');

      // 3. CORRIDOR 2 — STROBE CLOWN TURN (X: -2.4..13.5, Z: -1.8..4.8)
      addWall(-2.8, 0, -1.8,  8.5, 3.65, -1.4, 'scare_black_wall', 0.38); // north wall stops at X=8.5 so player turns LEFT/NORTH
      addWall( 2.4, 0,  4.4, 13.8, 3.65,  4.8, 'scare_black_wall', 0.38); // south wall of Corridor 2
      addPanel(5.4, 2.05, -1.32, 2.4, 1.85, 0, 'scare_neon_sign'); // RUN! NO TURNING BACK →
      addPanel(8.5, 1.68, 1.7, 3.4, 3.2, Math.PI / 2, 'scare_curtain');

      // 4. CORRIDOR 3 — UV MIRROR SCREAM HALL (X: 8.5..13.5, Z: -15.5..-1.8)
      addWall(13.5, 0, -15.8, 13.9, 3.65,  4.8, 'scare_black_wall', 0.38); // east outer wall
      addWall( 8.1, 0, -10.5,  8.5, 3.65, -1.4, 'scare_black_wall', 0.38); // west divider stops at Z=-10.5!
      engine.props.push({ type: 'mirror', x: 13.38, y: 1.7, z: -5.2, rot: -Math.PI / 2 });
      engine.props.push({ type: 'mirror', x: 13.38, y: 1.7, z: -10.6, rot: -Math.PI / 2 });
      addPanel(11.0, 2.05, -15.4, 2.4, 1.65, 0, 'blood_writing');

      // 5. CORRIDOR 4 — CHAINSAW & GHOST GAUNTLET (X: -13.5..13.5, Z: -15.5..-10.5)
      addWall(-13.9, 0, -10.5,  8.5, 3.65, -10.1, 'wall_slaughter', 0.38); // south wall of gauntlet
      addWall( -8.5, 0, -15.9, 13.9, 3.65, -15.5, 'scare_black_wall', 0.38); // north wall stops at X=-8.5 for EXIT hall!
      addPanel(-4.5, 1.68, -13.0, 4.9, 3.2, Math.PI / 2, 'scare_curtain');

      // 6. FINAL CHASE -> EXIT HALL (X: -13.5..-8.5, Z: -22.0..-10.5)
      addWall(-13.9, 0, -22.0, -13.5, 3.65, -10.1, 'scare_black_wall', 0.38);
      addWall( -8.5, 0, -22.0,  -8.1, 3.65, -15.5, 'scare_black_wall', 0.38);
      addPanel(-11.0, 2.48, -21.85, 2.8, 1.2, 0, 'scare_exit_sign');

      // Side-wall directional neon arrows guiding player clearly through the dark!
      [
        [0, 1.2, 13.0, 0, [1.0, 0.16, 0.14]],
        [3.6, 1.2, 4.3, 0, [1.0, 0.72, 0.12]],
        [10.9, 1.2, -2.5, Math.PI / 2, [0.78, 0.22, 1.0]],
        [4.0, 1.2, -10.6, 0, [1.0, 0.14, 0.14]],
        [-11.0, 1.4, -18.2, 0, [0.18, 1.0, 0.46]]
      ].forEach(([x, y, z, rot, col]) => engine.props.push({ type: 'neon_arrow', x, y, z, rot, col }));

      // Creepy horror props along the attraction route!
      engine.props.push({ type: 'bodybag', x: -1.6, y: 3.1, z: 7.4 });
      engine.props.push({ type: 'bodybag', x:  1.7, y: 3.1, z: 5.8 });
      engine.props.push({ type: 'balloon', x:  6.2, y: 2.1, z: 2.8 });
      engine.props.push({ type: 'balloon', x:  9.8, y: 2.2, z: 0.4 });
      engine.props.push({ type: 'balloon', x:  4.2, y: 2.0, z: -0.2 });
      engine.props.push({ type: 'skull', x: -1.5, y: 0, z: 10.6, rot: 0.8 });
      engine.props.push({ type: 'corpse', x: 11.4, y: 0, z: -13.2, rot: 1.2, tint: [0.46, 0.24, 0.24] });
      engine.props.push({ type: 'electric_chair', x: 12.2, y: 0, z: -1.6, rot: -1.4 });
      engine.props.push({ type: 'wheelchair', x: -10.8, y: 0, z: -13.5, rot: 0.4, wheelSpin: 0, isGhostWheelchair: true });

      // Strobe dome beacons down every scare zone!
      [
        [0, 3.55, 11.5, [1.0, 0.10, 0.10], 18],
        [0, 3.55,  6.5, [1.0, 0.96, 0.92], 24],
        [7.2, 3.55, 1.8, [1.0, 0.14, 0.14], 20],
        [11.0, 3.55, -7.8, [0.76, 0.18, 1.0], 16],
        [2.0, 3.55, -13.0, [1.0, 0.94, 0.90], 26],
        [-6.5, 3.55, -13.0, [1.0, 0.10, 0.10], 22],
        [-11.0, 3.55, -18.8, [0.16, 1.0, 0.44], 6]
      ].forEach(([x, y, z, col, spd]) => engine.props.push({ type: 'strobe_light', x, y, z, col, spd }));

      // 6 SPRING-LOADED SIDE-WALL LUNGE SCARE ACTORS + TRIPWIRE ZONES!
      const addScare = (id, tx, tz, rad, ax, az, ldx, ldz, rot, style, sound, side, label, msg) => {
        const actor = { type: 'scare_actor', x: ax, y: 0, z: az, rot, style, lungeDirX: ldx, lungeDirZ: ldz, lunge: 0, lungeTarget: 0, activeTimer: 0 };
        engine.props.push(actor);
        engine.scareZones.push({ id, x: tx, z: tz, rad, side, sound, label, msg, actor, triggered: false });
      };
      addScare('z1', 0.0, 11.8, 2.5,  -2.95, 11.4,  1,  0,  Math.PI / 2, 'ghost',   'scream_left',    -1, 'LEFT CURTAIN!', 'Ghost jumped straight out of the left wall!');
      addScare('z2', 0.0,  6.8, 2.5,   2.95,  6.6, -1,  0, -Math.PI / 2, 'butcher', 'chainsaw_right',  1, 'CHAINSAW RIGHT!', 'Butcher lunged from behind the right wall!');
      addScare('z3', 6.4,  1.6, 2.6,   7.2,  -1.9,  0,  1,  0,           'clown',   'laugh_left',     -1, 'CLOWN AMBUSH!', 'Clown leaped right out into the strobe tunnel!');
      addScare('z4', 11.0, -7.8, 2.7, 13.85, -7.8, -1,  0, -Math.PI / 2, 'doll',    'doll_right',      1, 'MIRROR SCARE!', 'Something burst out beside the cracked mirror!');
      addScare('z5', 2.2, -13.0, 2.7,  2.2, -10.0,  0, -1,  Math.PI,     'ghost',   'scream_left',    -1, 'GHOST GAUNTLET!', 'Screaming figure lunged straight at you!');
      addScare('z6', -6.2, -13.0, 2.8, -6.2, -15.9, 0,  1,  0,           'butcher', 'chainsaw_right',  1, 'RUN TO EXIT!', 'Final chainsaw ambush — RUN STRAIGHT OUT!');

      // Dynamic Lighting: Warm Lobby -> Pitch Black/Red/UV Strobing Scare Zones -> Green EXIT
      engine.pointLights.push(
        { x: 0,     y: 2.9, z: 18.8,  r: 1.00, g: 0.72, b: 0.32, flicker: false, lobbyLight: true },
        { x: 0,     y: 2.8, z: 11.2,  r: 0.96, g: 0.12, b: 0.12, flicker: true },
        { x: 0,     y: 2.8, z:  5.8,  r: 0.96, g: 0.85, b: 0.82, beacon: true },
        { x: 7.2,   y: 2.8, z:  1.6,  r: 1.00, g: 0.18, b: 0.12, flicker: true },
        { x: 11.0,  y: 2.8, z: -7.8,  r: 0.72, g: 0.22, b: 1.00, flicker: true },
        { x: 2.2,   y: 2.8, z: -13.0, r: 0.98, g: 0.14, b: 0.12, beacon: true },
        { x: -6.2,  y: 2.8, z: -13.0, r: 1.00, g: 0.10, b: 0.10, flicker: true },
        { x: -11.0, y: 2.8, z: -20.5, r: 0.16, g: 1.00, b: 0.44, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 21.8, yaw: 0 };
      exitPos = { x: -11.0, y: 0, z: -20.8 };
      keySpots = chapter.keysNeeded > 0 ? [
        { x:  7.8, y: 0.22, z:  2.2 },
        { x: 11.0, y: 0.22, z: -9.4 },
        { x: -3.2, y: 0.22, z: -13.0 }
      ] : [];
      noteSpots = [
        { x: -1.6, y: 0.18, z: 18.8, idx: 0 }
      ];
      // Live chasing killers patrol behind corners & gauntlet so the tension stays electric!
      killerSpawns = chapter.keysNeeded > 0 ? [
        { x: 11.0, y: 0, z: -3.0 },
        { x: -2.0, y: 0, z: -13.0 },
        { x: -11.0, y: 0, z: -17.5 }
      ] : [
        { x: 11.0, y: 0, z: -13.0 }
      ];
      waypoints = [
        { x: 0, z: 11 }, { x: 0, z: 2 }, { x: 9, z: 2 }, { x: 11, z: -8 }, { x: 3, z: -13 }, { x: -10, z: -13 }, { x: -11, z: -19 }
      ];

    } else if (t === 'cursed_house') {
      // ==================== FLAGSHIP: THE CURSED HOUSE (44x44m, MULTI-WING PURE HORROR!) ====================
      bounds = { minX: -22, maxX: 22, minZ: -22, maxZ: 22 };
      addFloor(-22, -22, 22, 22, 0, 'granny_wood', 0.44);
      addCeil(-22, -22, 22, 22, 3.65, 'ceiling_dark', 0.34);

      // Perimeter gritty peeling plaster walls
      addWall(-22.4, 0, -22.4, 22.4, 3.65, -22.0, 'granny_plaster', 0.34);
      addWall(-22.4, 0,  22.0, 22.4, 3.65,  22.4, 'granny_plaster', 0.34);
      addWall(-22.4, 0, -22.0, -22.0, 3.65, 22.0, 'granny_plaster', 0.34);
      addWall( 22.0, 0, -22.0,  22.4, 3.65, 22.0, 'granny_plaster', 0.34);

      // Central Grand Foyer Hallway separating Left (Kitchen/Slaughter) & Right (Nursery/Mirrors)
      addWall(-5.8, 0, -22, -5.2, 3.65, -12.5, 'granny_plaster');
      addWall(-5.8, 0, -9.5, -5.2, 3.65,  -1.8, 'granny_plaster');
      addWall(-5.8, 0,  1.2, -5.2, 3.65,   9.5, 'granny_plaster');
      addWall(-5.8, 0, 12.5, -5.2, 3.65,  22.0, 'granny_plaster');
      addDoor(-5.5, 0, -11.0, 3.0, 2.7, 'z', 'door_horror', false);
      addDoor(-5.5, 0,  -0.3, 3.0, 2.7, 'z', 'door_horror', false);
      addDoor(-5.5, 0,  11.0, 3.0, 2.7, 'z', 'door_horror', true);

      addWall( 5.2, 0, -22,  5.8, 3.65, -12.5, 'granny_plaster');
      addWall( 5.2, 0, -9.5,  5.8, 3.65,  -1.8, 'granny_plaster');
      addWall( 5.2, 0,  1.2,  5.8, 3.65,   9.5, 'granny_plaster');
      addWall( 5.2, 0, 12.5,  5.8, 3.65,  22.0, 'granny_plaster');
      addDoor( 5.5, 0, -11.0, 3.0, 2.7, 'z', 'door_horror', false);
      addDoor( 5.5, 0,  -0.3, 3.0, 2.7, 'z', 'door_horror', true);
      addDoor( 5.5, 0,  11.0, 3.0, 2.7, 'z', 'door_horror', false);

      // Wing dividers (creating tight ambush rooms & corners!)
      addWall(-22, 0, -6.5, -10.5, 3.65, -6.0, 'granny_plaster');
      addWall(-22, 0,  5.8, -10.5, 3.65,  6.3, 'granny_plaster');
      addWall(10.5, 0, -6.5,   22, 3.65, -6.0, 'wall_slaughter');
      addWall(10.5, 0,  5.8,   22, 3.65,  6.3, 'granny_plaster');

      // Heavy slammed entry door behind player!
      addDoor(0, 0, 18.6, 2.8, 2.7, 'x', 'door_horror', false);

      // Overturned kitchen counter / beds / bloody bathroom props
      addWall(-16.5, 0, -14.0, -11.5, 0.96, -12.8, 'door_horror', 0.6, [0.36, 0.28, 0.22, 1]);
      addWall( 13.5, 0, -15.0,  16.5, 0.90, -12.2, 'door_horror', 0.6, [0.46, 0.26, 0.22, 1]);
      addWall( 13.0, 0,   9.5,  17.5, 0.92,  10.8, 'door_horror', 0.6, [0.38, 0.34, 0.28, 1]);

      // Blood trails splitting into BOTH ambush wings!
      addBloodTrail(-0.2, 14.5, 0.2, -20.5);
      addBloodTrail(-2.5,  5.5, -14.5, -11.5);
      addBloodTrail( 2.5,  2.5,  15.5, -13.0);

      // Cursed paintings, wall blood writing & haunted cracked mirrors
      addPanel(-5.12, 1.9,  4.2, 1.9, 2.1, Math.PI / 2, 'painting_cursed');
      addPanel( 5.12, 1.85, -5.0, 2.1, 2.0, -Math.PI / 2, 'blood_writing');
      addPanel(-5.12, 1.85, -15.2, 2.0, 2.0, Math.PI / 2, 'blood_writing');
      engine.props.push({ type: 'mirror', x: 1.8, y: 1.7, z: -21.85, rot: 0 });
      engine.props.push({ type: 'mirror', x: 15.2, y: 1.7, z: -5.85, rot: 0 });
      engine.props.push({ type: 'swing_bulb', x: 0, y: 3.60, z: 10.5 });
      engine.props.push({ type: 'swing_bulb', x: 0, y: 3.60, z: -4.0 });
      engine.props.push({ type: 'swing_bulb', x: 0, y: 3.60, z: -15.5 });
      engine.props.push({ type: 'rocking_horse', x: 12.2, y: 0, z: 1.5, rot: 0.45 });
      engine.props.push({ type: 'bodybag', x: -13.5, y: 3.1, z: -10.5 });
      engine.props.push({ type: 'bodybag', x: -15.2, y: 3.1, z:  1.2 });
      engine.props.push({ type: 'wheelchair', x: 0.4, y: 0, z: -8.5, rot: 0, wheelSpin: 0, isGhostWheelchair: true });
      engine.props.push({ type: 'corpse', x: -12.5, y: 0, z: 11.5, rot: 0.8, tint: [0.46, 0.36, 0.34] });
      engine.props.push({ type: 'skull', x: 15.8, y: 0, z: -15.5, rot: 1.2 });
      engine.props.push({ type: 'breaker', x: -4.8, y: 0, z: 14.2, rot: Math.PI / 2 });

      // Plenty of hiding closets across every wing!
      addCloset(-20.6, 0,  0.5);
      addCloset( 20.6, 0,  0.5);
      addCloset(-20.6, 0, -14.5);
      addCloset( 20.6, 0, -14.5);
      addCloset(-4.2,  0,  15.5);

      engine.pointLights.push(
        { x: 0, y: 2.8, z: 10.5,  r: 0.95, g: 0.62, b: 0.28, flicker: true },
        { x: 0, y: 2.8, z: -4.0,  r: 0.98, g: 0.16, b: 0.12, flicker: true },
        { x: 0, y: 2.8, z: -16.5, r: 0.95, g: 0.14, b: 0.12, beacon: true },
        { x: -14, y: 2.8, z: -12, r: 0.92, g: 0.20, b: 0.14, flicker: true },
        { x:  14, y: 2.8, z: -12, r: 0.82, g: 0.22, b: 0.48, flicker: true },
        { x: -14, y: 2.8, z:  12, r: 0.85, g: 0.56, b: 0.22, flicker: true, needsPower: true },
        { x:  14, y: 2.8, z:  12, r: 0.42, g: 0.72, b: 0.92, flicker: true, needsPower: true },
        { x: 0, y: 2.8, z: -20.8, r: 0.16, g: 0.98, b: 0.46, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 15.8, yaw: 0 };
      exitPos = { x: 0, y: 0, z: -21.5 };
      keySpots = [
        { x: -17.5, y: 0.22, z: -16.8, isTrap: true },
        { x:  17.5, y: 0.22, z: -16.8 },
        { x:  17.2, y: 0.22, z:  14.8 },
        { x: -17.2, y: 0.22, z:  14.8 }
      ];
      noteSpots = [
        { x: -1.8, y: 0.18, z: 12.2, idx: 0 },
        { x:  13.5, y: 0.18, z: -1.5, idx: 1 },
        { x: -14.2, y: 0.18, z: -1.5, idx: 2 }
      ];
      // Spawn killers CLOSE on LEFT & RIGHT wings for immediate ambush dread!
      killerSpawns = [
        { x: -11.5, y: 0, z:  6.5 },
        { x:  11.5, y: 0, z:  4.5 },
        { x:   0.0, y: 0, z: -12.0 },
        { x: -13.5, y: 0, z: -13.5 }
      ];
      waypoints = [
        { x: 0, z: 8 }, { x: 0, z: -4 }, { x: 0, z: -16 },
        { x: -13, z: 12 }, { x: 13, z: 12 }, { x: -13, z: 0 }, { x: 13, z: 0 }, { x: -13, z: -13 }, { x: 13, z: -13 }
      ];

    } else if (t === 'poolrooms') {
      // ==================== PART 1: POOLROOMS — LIMINAL WATER HORROR (46x46m) ====================
      bounds = { minX: -23, maxX: 23, minZ: -23, maxZ: 23 };
      addFloor(-23, -23, 23, 23, 0, 'pool_floor', 0.42);
      addCeil(-23, -23, 23, 23, 4.4, 'pool_tile', 0.36);

      // Perimeter crisp white glazed ceramic tile walls
      addWall(-23.4, 0, -23.4, 23.4, 4.4, -23.0, 'pool_tile', 0.38);
      addWall(-23.4, 0,  23.0, 23.4, 4.4,  23.4, 'pool_tile', 0.38);
      addWall(-23.4, 0, -23.0, -23.0, 4.4, 23.0, 'pool_tile', 0.38);
      addWall( 23.0, 0, -23.0,  23.4, 4.4, 23.0, 'pool_tile', 0.38);

      // Iconic grid of massive white-tiled Poolrooms columns fading into mist!
      const cols = [-14, -7, 0, 7, 14];
      cols.forEach(cx => {
        [-14, -6, 2, 10].forEach(cz => {
          if (cx === 0 && cz === 2) return; // central spiral staircase pillar instead!
          addWall(cx - 1.15, 0, cz - 1.15, cx + 1.15, 4.4, cz + 1.15, 'pool_tile', 0.42);
        });
      });
      // Central iconic tiled column wrapped in spiral staircase!
      addWall(-1.25, 0, 0.75, 1.25, 4.4, 3.25, 'pool_tile', 0.42);
      engine.props.push({ type: 'spiral_pillar', x: 0, y: 0.35, z: 2.0, rot: 0.2 });

      // Uncanny liminal rainbow mural on back wall!
      addPanel(14, 2.2, -22.85, 6.2, 3.6, 0, 'rainbow_tile');

      // Bright square recessed cyan-white skylight panels across the entire ceiling!
      [-15, -7.5, 0, 7.5, 15].forEach(px => {
        [-16, -8, 0, 8, 16].forEach(pz => {
          engine.props.push({ type: 'panel_light', x: px, y: 4.35, z: pz, w: 1.85, d: 1.85, col: [0.88, 0.98, 1.0], flicker: (px === 0 && pz === -8) });
        });
      });

      // Bobbing white plastic patio chairs & colorful glossy pool balls!
      [[-4.2, 9.5, 0.6], [4.6, 5.2, -0.8], [-10.5, -2.5, 1.4], [11.2, -10.5, -0.4]].forEach(([x, z, r]) => {
        engine.props.push({ type: 'plastic_chair', x, y: 0.22, z, rot: r, floating: true });
      });
      [
        [-2.8, 12.2, [0.10, 0.88, 0.24], 0.38],
        [ 3.4,  8.8, [0.14, 0.48, 0.95], 0.36],
        [-9.2,  4.0, [0.95, 0.16, 0.18], 0.42],
        [ 9.8, -4.5, [0.12, 0.90, 0.32], 0.34],
        [ 2.2, -11.5, [0.96, 0.82, 0.12], 0.36]
      ].forEach(([x, z, col, size]) => {
        engine.props.push({ type: 'pool_ball', x, y: 0.44, z, col, size });
      });

      // Hiding alcoves/lockers along perimeter
      addCloset(-21.6, 0, 4.0, 'pool_tile', [0.78, 0.88, 0.90, 1]);
      addCloset( 21.6, 0, -4.0, 'pool_tile', [0.78, 0.88, 0.90, 1]);

      engine.pointLights.push(
        { x: 0, y: 3.8, z: 12, r: 0.72, g: 0.96, b: 1.0, flicker: false },
        { x: 0, y: 3.8, z: 0,  r: 0.68, g: 0.95, b: 1.0, flicker: true },
        { x: -12, y: 3.8, z: -12, r: 0.56, g: 0.88, b: 0.96, flicker: false },
        { x:  12, y: 3.8, z: -12, r: 0.72, g: 0.92, b: 0.98, flicker: false },
        { x: 0, y: 2.8, z: -21.2, r: 0.16, g: 0.98, b: 0.52, flicker: false }
      );

      spawn = { x: -3.4, y: 0, z: 16.8, yaw: -0.14 };
      exitPos = { x: 0, y: 0, z: -22.2 };
      keySpots = [
        { x: -16.8, y: 0.65, z: -17.0, isCard: false, isTrap: true },
        { x:  17.2, y: 0.65, z: -16.5 },
        { x: -17.5, y: 0.65, z:  12.0 }
      ];
      noteSpots = [
        { x: -3.2, y: 0.58, z: 13.5, idx: 0 },
        { x: 10.5, y: 0.58, z: -8.5, idx: 1 },
        { x: -10.5, y: 0.58, z: -10.0, idx: 2 }
      ];
      killerSpawns = [{ x: -14, y: 0, z: -18 }, { x: 14, y: 0, z: -18 }];
      waypoints = [
        { x: -10, z: 14 }, { x: 10, z: 14 }, { x: -10, z: -2 }, { x: 10, z: -2 }, { x: -10, z: -16 }, { x: 10, z: -16 }, { x: 0, z: -10 }
      ];

    } else if (t === 'backrooms') {
      // ==================== PART 2: BACKROOMS LEVEL 0 — YELLOW LIMINAL MAZE (44x44m) ====================
      bounds = { minX: -22, maxX: 22, minZ: -22, maxZ: 22 };
      addFloor(-22, -22, 22, 22, 0, 'backrooms_carpet', 0.40);
      addCeil(-22, -22, 22, 22, 3.6, 'backrooms_ceil', 0.34);

      addWall(-22.4, 0, -22.4, 22.4, 3.6, -22.0, 'backrooms_wall', 0.32);
      addWall(-22.4, 0,  22.0, 22.4, 3.6,  22.4, 'backrooms_wall', 0.32);
      addWall(-22.4, 0, -22.0, -22.0, 3.6, 22.0, 'backrooms_wall', 0.32);
      addWall( 22.0, 0, -22.0,  22.4, 3.6, 22.0, 'backrooms_wall', 0.32);

      // Long dead-straight iconic Backrooms yellow hallway framing the teleporting Blinker!
      addWall(-3.4, 0, -22, -2.9, 3.6, -10.5, 'backrooms_wall', 0.32);
      addWall(-3.4, 0,  -6.5, -2.9, 3.6,  8.5, 'backrooms_wall', 0.32);
      addWall(-3.4, 0,  12.5, -2.9, 3.6, 22.0, 'backrooms_wall', 0.32);

      addWall( 2.9, 0, -22,  3.4, 3.6, -10.5, 'backrooms_wall', 0.32);
      addWall( 2.9, 0,  -6.5,  3.4, 3.6,  8.5, 'backrooms_wall', 0.32);
      addWall( 2.9, 0,  12.5,  3.4, 3.6, 22.0, 'backrooms_wall', 0.32);

      // Asymmetric eerie liminal partition walls
      addWall(-14.5, 0, -14.0, -8.5, 3.6, -13.5, 'backrooms_wall', 0.32);
      addWall(-14.5, 0,   2.0, -7.8, 3.6,   2.5, 'backrooms_wall', 0.32);
      addWall(  8.5, 0, -12.0, 15.0, 3.6, -11.5, 'backrooms_wall', 0.32);
      addWall(  8.0, 0,   5.0, 15.5, 3.6,   5.5, 'backrooms_wall', 0.32);
      addWall(-11.0, 0,  11.5, -10.5, 3.6, 17.5, 'backrooms_wall', 0.32);
      addWall( 11.5, 0,  -6.5,  12.0, 3.6,  0.5, 'backrooms_wall', 0.32);

      // Endless row of buzzing fluorescent recessed ceiling panels!
      [0, -11, 11].forEach(px => {
        [-17, -11, -5, 1, 7, 13, 18].forEach((pz, i) => {
          engine.props.push({ type: 'panel_light', x: px, y: 3.56, z: pz, w: 1.5, d: 2.3, col: [1.0, 0.96, 0.72], flicker: (i % 3 === 1) });
        });
      });

      addCloset(-20.6, 0, -1.5, 'backrooms_wall', [0.72, 0.65, 0.35, 1]);
      addCloset( 20.6, 0,  1.5, 'backrooms_wall', [0.72, 0.65, 0.35, 1]);

      engine.pointLights.push(
        { x: 0, y: 3.1, z: 12, r: 0.98, g: 0.92, b: 0.56, flicker: true },
        { x: 0, y: 3.1, z: -2, r: 0.98, g: 0.92, b: 0.54, flicker: true },
        { x: 0, y: 3.1, z: -15, r: 0.96, g: 0.88, b: 0.48, flicker: true },
        { x: -12, y: 3.1, z: -8, r: 0.92, g: 0.86, b: 0.48, flicker: false },
        { x:  12, y: 3.1, z:  8, r: 0.92, g: 0.86, b: 0.48, flicker: false },
        { x: 0, y: 2.8, z: -20.8, r: 0.16, g: 0.98, b: 0.52, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 17.2, yaw: 0 };
      exitPos = { x: 0, y: 0, z: -21.5 };
      keySpots = [
        { x: -16.8, y: 0.22, z: -17.5, isCard: true, isTrap: true },
        { x:  16.8, y: 0.22, z: -17.0, isCard: true },
        { x:  16.5, y: 0.22, z:  14.5, isCard: true }
      ];
      noteSpots = [
        { x: 0.8, y: 0.20, z: 12.2, idx: 0 },
        { x: -12.5, y: 0.20, z: -5.5, idx: 1 },
        { x:  13.2, y: 0.20, z:  1.2, idx: 2 }
      ];
      killerSpawns = [{ x: 0, y: 0, z: -16 }];
      waypoints = [
        { x: 0, z: -12 }, { x: 0, z: 2 }, { x: -12, z: -16 }, { x: 12, z: -16 }, { x: -12, z: 8 }, { x: 12, z: 8 }, { x: -16, z: 15 }, { x: 16, z: -4 }
      ];

    } else if (t === 'ocean') {
      // ==================== PART 3: DEEP OCEAN ABYSS — THALASSOPHOBIA (64x64m) ====================
      bounds = { minX: -28, maxX: 28, minZ: -28, maxZ: 28 };
      addFloor(-32, -32, 32, 32, -0.55, 'ocean_floor', 0.25, [0.45, 0.55, 0.65, 1]);

      // Iconic half-submerged blue-tiled pool platform ledge meeting the dark choppy ocean!
      addFloor(-6.5, 8.5, 6.5, 22.5, 0.05, 'pool_floor', 0.45, [0.95, 1.0, 1.02, 1]);
      addWall(-6.5, -0.5, 8.0, 6.5, 0.14, 8.6, 'pool_tile', 0.45, [0.85, 0.96, 1.0, 1], false);
      // Secondary submerged islands for keys
      addFloor(-20.0, -18.0, -11.0, -9.0, 0.05, 'pool_floor', 0.45);
      addFloor( 11.0, -18.0,  20.0, -9.0, 0.05, 'pool_floor', 0.45);
      addFloor( -5.0, -24.0,   5.0, -15.0, 0.05, 'pool_floor', 0.45);

      // Subtle outer boundary walls (invisible low collision keeps player inside ocean arena)
      engine.walls.push(
        { minX: -29, maxX: 29, minY: -2, maxY: 4, minZ: -29, maxZ: -28 },
        { minX: -29, maxX: 29, minY: -2, maxY: 4, minZ:  28, maxZ:  29 },
        { minX: -29, maxX: -28, minY: -2, maxY: 4, minZ: -28, maxZ: 28 },
        { minX:  28, maxX:  29, minY: -2, maxY: 4, minZ: -28, maxZ: 28 }
      );

      // Bobbing white plastic lawn chairs drifting in dark storm waves!
      [[-3.2, 5.2, 0.4], [5.8, -1.5, -1.1], [-12.5, 2.0, 2.2], [9.5, 6.2, 0.8]].forEach(([x, z, r]) => {
        engine.props.push({ type: 'plastic_chair', x, y: 0.12, z, rot: r, floating: true });
      });
      // Flashing red ocean warning buoys marking deep abyss!
      [[-14, -7], [14, -7], [0, -13], [-8, 12], [8, 12]].forEach(([bx, bz]) => {
        engine.props.push({ type: 'buoy_beacon', x: bx, y: 0.18, z: bz });
      });
      // Circling dark sea predator fins + glowing cyan eyes just beneath the waves!
      engine.props.push({ type: 'abyss_fin', x: 0, y: 0.18, z: -2, rad: 9.5, spd: 0.42, phase: 0.0 });
      engine.props.push({ type: 'abyss_fin', x: 0, y: 0.18, z: -4, rad: 14.5, spd: -0.34, phase: 2.2 });

      engine.pointLights.push(
        { x: -14, y: 2.5, z: -7, r: 1.0, g: 0.24, b: 0.14, beacon: true },
        { x:  14, y: 2.5, z: -7, r: 1.0, g: 0.24, b: 0.14, beacon: true },
        { x: 0, y: 2.6, z: 21.0, r: 0.16, g: 0.98, b: 0.52, flicker: false },
        { x: 0, y: 3.5, z: -18,  r: 0.22, g: 0.78, b: 0.95, flicker: true }
      );

      spawn = { x: 0, y: 0.05, z: 16.5, yaw: 0 };
      exitPos = { x: 0, y: 0.05, z: 21.5 };
      keySpots = [
        { x: -15.5, y: 0.45, z: -13.5, isTrap: true },
        { x:  15.5, y: 0.45, z: -13.5 },
        { x:   0.0, y: 0.45, z: -19.5 }
      ];
      noteSpots = [
        { x: -3.2, y: 0.35, z: 12.2, idx: 0 },
        { x: 14.0, y: 0.35, z: -11.5, idx: 1 },
        { x: -14.0, y: 0.35, z: -11.5, idx: 2 }
      ];
      killerSpawns = [{ x: -12, y: 0, z: -20 }, { x: 12, y: 0, z: -20 }];
      waypoints = [
        { x: 0, z: 0 }, { x: -15, z: -13 }, { x: 15, z: -13 }, { x: 0, z: -19 }, { x: -10, z: 4 }, { x: 10, z: 4 }
      ];

    } else if (t === 'hospital') {
      // ==================== LEVEL 1: ST. MERCY ABANDONED HOSPITAL (HUGE 40x40m) ====================
      bounds = { minX: -20, maxX: 20, minZ: -20, maxZ: 20 };
      addFloor(-20, -20, 20, 20, 0, 'floor_hospital', 0.36);
      addCeil(-20, -20, 20, 20, 3.6, 'ceiling_hospital', 0.34);

      // Perimeter walls
      addWall(-20.4, 0, -20.4, 20.4, 3.6, -20.0, 'wall_hospital');
      addWall(-20.4, 0,  20.0, 20.4, 3.6,  20.4, 'wall_hospital');
      addWall(-20.4, 0, -20.0, -20.0, 3.6, 20.0, 'wall_hospital');
      addWall( 20.0, 0, -20.0,  20.4, 3.6, 20.0, 'wall_hospital');

      // Central main corridor separating Patient Wards (West) & Operating Theatre / Morgue (East)
      addWall(-5.2, 0, -20, -4.7, 3.6, -11.5, 'wall_hospital');
      addWall(-5.2, 0, -8.5, -4.7, 3.6,  -1.5, 'wall_hospital');
      addWall(-5.2, 0,  1.5, -4.7, 3.6,   9.5, 'wall_hospital');
      addWall(-5.2, 0, 12.5, -4.7, 3.6,  20.0, 'wall_hospital');
      addDoor(-4.95, 0, -10.0, 3.0, 2.7, 'z', 'hazard_door', false);
      addDoor(-4.95, 0,   0.0, 3.0, 2.7, 'z', 'hazard_door', true);
      addDoor(-4.95, 0,  11.0, 3.0, 2.7, 'z', 'door_horror', false);

      addWall( 4.7, 0, -20,  5.2, 3.6, -11.5, 'wall_hospital');
      addWall( 4.7, 0, -8.5,  5.2, 3.6,  -1.5, 'wall_hospital');
      addWall( 4.7, 0,  1.5,  5.2, 3.6,   9.5, 'wall_hospital');
      addWall( 4.7, 0, 12.5,  5.2, 3.6,  20.0, 'wall_hospital');
      addDoor( 4.95, 0, -10.0, 3.0, 2.7, 'z', 'hazard_door', false);
      addDoor( 4.95, 0,   0.0, 3.0, 2.7, 'z', 'hazard_door', false);
      addDoor( 4.95, 0,  11.0, 3.0, 2.7, 'z', 'door_horror', true);

      // Wing cross-walls (creating distinct Patient Rooms, Operating Theatre, Morgue)
      addWall(-20, 0, -5.0, -9.0, 3.6, -4.5, 'wall_hospital');
      addWall(-20, 0,  5.2, -9.0, 3.6,  5.7, 'wall_hospital');
      addWall( 9.0, 0, -5.0,  20, 3.6, -4.5, 'wall_hospital');
      addWall( 9.0, 0,  5.2,  20, 3.6,  5.7, 'wall_hospital');

      // Bloody Elevator Shaft at far north end of main corridor!
      addPanel(0, 1.55, -19.9, 2.6, 3.1, 0, 'hazard_door');
      // Wall blood writing ("DON'T LOOK BACK")
      addPanel(-4.62, 1.75, 4.8, 2.1, 2.0, Math.PI / 2, 'blood_writing');
      addPanel( 4.62, 1.75, -5.2, 2.1, 2.0, -Math.PI / 2, 'blood_writing');
      // Haunted Mirror inside reception/restroom corner
      engine.props.push({ type: 'mirror', x: 1.8, y: 1.7, z: 19.8, rot: Math.PI });

      // Flickering Overhead Fluorescent Tube Lights
      [[-10, 0], [0, -13], [0, -4], [0, 5], [0, 13], [12, -12], [12, 0], [-12, -12], [-12, 12], [12, 12]].forEach(([lx, lz], i) => {
        addTube(lx, lz, 3.56, 0, i === 1 || i === 5);
      });

      // Abandoned Hospital Beds & Wheeled Horror Props
      [[-15.2, -12.5, 0], [-15.2, -8.5, 0], [-15.2, 0.5, 0], [15.2, -13.0, 0.12], [15.2, 12.2, -0.08], [0.0, -14.2, Math.PI / 2]].forEach(([bx, bz, br]) => {
        engine.props.push({ type: 'hospital_bed', x: bx, y: 0, z: bz, rot: br });
      });
      // Ghost Wheelchair (moves down main corridor on its own during wheelchair_roll!)
      engine.props.push({ type: 'wheelchair', x: 0.4, y: 0, z: -2.5, rot: 0, wheelSpin: 0, isGhostWheelchair: true });
      engine.props.push({ type: 'wheelchair', x: -11.5, y: 0, z: 8.5, rot: 0.7, wheelSpin: 0 });
      engine.props.push({ type: 'corpse', x: 11.8, y: 0, z: -13.5, rot: 0.6, tint: [0.55, 0.58, 0.54] });
      engine.props.push({ type: 'corpse', x: -10.5, y: 0, z: -14.5, rot: -1.2, tint: [0.52, 0.52, 0.55] });
      engine.props.push({ type: 'skull', x: 14.5, y: 0, z: -1.2, rot: 0.8 });

      // Blood Drag Trails leading to Elevator, Morgue & Operating Theatre
      addBloodTrail(-0.4, 8.5, 0.2, -18.5);
      addBloodTrail( 5.5, -10.0, 14.2, -12.8);
      addBloodTrail(-5.5, -10.0, -13.5, -12.0);

      // Breaker / Power Switch near reception corridor
      engine.props.push({ type: 'breaker', x: -4.4, y: 0, z: 14.5, rot: Math.PI / 2 });

      // Steel hiding lockers
      addCloset(-18.6, 0, -1.5, 'hazard_door', [0.46, 0.50, 0.48, 1]);
      addCloset( 18.6, 0,  2.2, 'hazard_door', [0.46, 0.50, 0.48, 1]);
      addCloset(-3.8,  0,  7.6, 'hazard_door', [0.46, 0.50, 0.48, 1]);
      addCloset( 3.8,  0, -16.5, 'hazard_door', [0.46, 0.50, 0.48, 1]);

      engine.pointLights.push(
        { x: 0, y: 3.1, z: -14.5, r: 0.95, g: 0.14, b: 0.12, flicker: true, beacon: false },
        { x: 0, y: 3.1, z: -2.0,  r: 0.62, g: 0.92, b: 0.80, flicker: true, needsPower: true },
        { x: 0, y: 3.1, z: 8.5,   r: 0.66, g: 0.92, b: 0.84, flicker: true, needsPower: true },
        { x: -13, y: 2.9, z: -12, r: 0.72, g: 0.92, b: 0.86, flicker: true },
        { x:  13, y: 2.9, z: -12, r: 0.95, g: 0.22, b: 0.16, flicker: true },
        { x:  13, y: 2.9, z:  11, r: 0.68, g: 0.85, b: 0.95, flicker: true },
        { x: -13, y: 2.9, z:  11, r: 0.88, g: 0.72, b: 0.42, flicker: true },
        { x: 0, y: 2.8, z: 18.8,  r: 0.16, g: 0.96, b: 0.44, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 15.6, yaw: 0 };
      exitPos = { x: 0, y: 0, z: 19.6 };
      keySpots = [
        { x: 0, y: 0.18, z: -16.8, isCard: true, isTrap: true },
        { x: -15.8, y: 0.18, z: -16.5, isCard: true },
        { x:  16.2, y: 0.18, z: -1.8, isCard: true }
      ];
      noteSpots = [
        { x: -2.4, y: 0.18, z: 12.2, idx: 0 },
        { x: 12.8, y: 0.18, z: -10.5, idx: 1 },
        { x: -13.2, y: 0.18, z: 11.2, idx: 2 }
      ];
      killerSpawns = [
        { x: -14.0, y: 0, z: -15.5 },
        { x:  14.0, y: 0, z: -15.5 }
      ];
      waypoints = [
        { x: 0, z: -14 }, { x: 0, z: -2 }, { x: 0, z: 8 }, { x: -12, z: -12 }, { x: 12, z: -12 },
        { x: -12, z: 0 }, { x: 12, z: 0 }, { x: -12, z: 12 }, { x: 12, z: 12 }
      ];

    } else if (t === 'bunker') {
      // ==================== LEVEL 2: SECRET UNDERGROUND MILITARY BUNKER (40x40m) ====================
      bounds = { minX: -20, maxX: 20, minZ: -20, maxZ: 20 };
      addFloor(-20, -20, 20, 20, 0, 'floor_bunker', 0.36);
      addCeil(-20, -20, 20, 20, 3.5, 'wall_bunker', 0.32);

      addWall(-20.4, 0, -20.4, 20.4, 3.5, -20.0, 'wall_bunker');
      addWall(-20.4, 0,  20.0, 20.4, 3.5,  20.4, 'wall_bunker');
      addWall(-20.4, 0, -20.0, -20.0, 3.5, 20.0, 'wall_bunker');
      addWall( 20.0, 0, -20.0,  20.4, 3.5, 20.0, 'wall_bunker');

      // Concrete blast tunnels + Lab + Holding Prison bay
      addWall(-6.2, 0, -20, -5.6, 3.5, -10.5, 'wall_bunker');
      addWall(-6.2, 0, -7.5, -5.6, 3.5,  1.2, 'wall_bunker');
      addWall(-6.2, 0,  4.2, -5.6, 3.5, 11.5, 'wall_bunker');
      addWall(-6.2, 0, 14.5, -5.6, 3.5, 20.0, 'wall_bunker');
      addDoor(-5.9, 0, -9.0, 3.0, 2.7, 'z', 'hazard_door', false);
      addDoor(-5.9, 0,  2.7, 3.0, 2.7, 'z', 'hazard_door', false);
      addDoor(-5.9, 0, 13.0, 3.0, 2.7, 'z', 'hazard_door', true);

      addWall( 5.6, 0, -20,  6.2, 3.5, -10.5, 'wall_bunker');
      addWall( 5.6, 0, -7.5,  6.2, 3.5,  1.2, 'wall_bunker');
      addWall( 5.6, 0,  4.2,  6.2, 3.5, 11.5, 'wall_bunker');
      addWall( 5.6, 0, 14.5,  6.2, 3.5, 20.0, 'wall_bunker');
      addDoor( 5.9, 0, -9.0, 3.0, 2.7, 'z', 'hazard_door', false);
      addDoor( 5.9, 0,  2.7, 3.0, 2.7, 'z', 'hazard_door', true);

      // Military crates & broken armored transport prop
      [[-13, -12], [12, -13], [-14, 9], [14, 10]].forEach(([cx, cz]) => {
        addWall(cx - 1.3, 0, cz - 0.85, cx + 1.3, 1.35, cz + 0.85, 'wall_bunker', 0.65, [0.45, 0.48, 0.36, 1]);
      });
      engine.props.push({ type: 'broken_car', x: 0, y: 0, z: -12.0, rot: 0.28 });
      // Prison cell iron divider in east wing
      addWall(11.5, 0, -5.0, 19.8, 3.5, -4.6, 'iron_bars', 0.55);

      // CCTV cameras + rotating red emergency beacons
      [[-4.8, 3.0, -5.0, Math.PI / 2], [4.8, 3.0, 5.5, -Math.PI / 2], [0, 3.1, -18.5, 0]].forEach(([x, y, z, r]) => {
        engine.props.push({ type: 'cctv', x, y, z, rot: r });
      });
      [[0, -14], [0, -2], [0, 10], [-13, -3], [13, -12], [13, 6]].forEach(([lx, lz]) => {
        addTube(lx, lz, 3.45, 0, true);
      });

      addBloodTrail(0.2, -10.0, 0.8, 6.0);
      addBloodTrail(12.0, -14.0, 15.0, -7.0);

      engine.props.push({ type: 'breaker', x: -5.2, y: 0, z: 16.0, rot: Math.PI / 2 });
      addCloset(-18.6, 0, 0, 'hazard_door', [0.32, 0.36, 0.38, 1]);
      addCloset( 18.6, 0, 12, 'hazard_door', [0.32, 0.36, 0.38, 1]);
      addCloset( 4.6,  0, -15, 'hazard_door', [0.32, 0.36, 0.38, 1]);

      engine.pointLights.push(
        { x: 0, y: 2.9, z: -14, r: 1.0, g: 0.14, b: 0.12, beacon: true },
        { x: 0, y: 2.9, z:  0,  r: 1.0, g: 0.18, b: 0.12, beacon: true },
        { x: -13, y: 2.8, z: -11, r: 0.95, g: 0.55, b: 0.18, flicker: true, needsPower: true },
        { x:  13, y: 2.8, z: -11, r: 1.0, g: 0.12, b: 0.12, beacon: true },
        { x:  13, y: 2.8, z:  10, r: 0.35, g: 0.72, b: 0.92, flicker: true, needsPower: true },
        { x: 0, y: 2.8, z: 18.8,  r: 0.16, g: 0.96, b: 0.44, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 15.6, yaw: 0 };
      exitPos = { x: 0, y: 0, z: 19.6 };
      keySpots = [
        { x: -16.2, y: 0.18, z: -16.0, isCard: true, isTrap: true },
        { x:  16.5, y: 0.18, z: -15.5, isCard: true },
        { x:  16.0, y: 0.18, z:   5.5, isCard: true }
      ];
      noteSpots = [
        { x: -2.2, y: 0.18, z: 12.0, idx: 0 },
        { x: 11.2, y: 0.18, z: -14.2, idx: 1 },
        { x: -12.5, y: 0.18, z: 11.5, idx: 2 }
      ];
      killerSpawns = [{ x: -14, y: 0, z: -14 }, { x: 14, y: 0, z: -14 }];
      waypoints = [
        { x: 0, z: -15 }, { x: 0, z: 0 }, { x: 0, z: 10 }, { x: -13, z: -10 }, { x: 13, z: -10 },
        { x: -13, z: 10 }, { x: 13, z: 10 }
      ];

    } else if (t === 'house') {
      // ==================== PART 5: GRITTY DARK HOUSE (GRANNY RTX STYLE, 38x38m) ====================
      bounds = { minX: -19, maxX: 19, minZ: -19, maxZ: 19 };
      addFloor(-19, -19, 19, 19, 0, 'granny_wood', 0.42);
      addCeil(-19, -19, 19, 19, 3.6, 'ceiling_dark', 0.34);

      addWall(-19.4, 0, -19.4, 19.4, 3.6, -19.0, 'granny_plaster');
      addWall(-19.4, 0,  19.0, 19.4, 3.6,  19.4, 'granny_plaster');
      addWall(-19.4, 0, -19.0, -19.0, 3.6, 19.0, 'granny_plaster');
      addWall( 19.0, 0, -19.0,  19.4, 3.6, 19.0, 'granny_plaster');

      // Bedrooms, Kitchen, Bloody Bathroom & Dark Basement Wing
      addWall(-5.5, 0, -19, -5.0, 3.6, -10.0, 'granny_plaster');
      addWall(-5.5, 0, -7.2, -5.0, 3.6,  1.2, 'granny_plaster');
      addWall(-5.5, 0,  4.0, -5.0, 3.6, 12.2, 'granny_plaster');
      addWall(-5.5, 0, 15.0, -5.0, 3.6, 19.0, 'granny_plaster');
      addDoor(-5.25, 0, -8.6, 2.8, 2.65, 'z', 'door_horror', false);
      addDoor(-5.25, 0,  2.6, 2.8, 2.65, 'z', 'door_horror', false);
      addDoor(-5.25, 0, 13.6, 2.8, 2.65, 'z', 'door_horror', true);

      addWall( 5.0, 0, -19,  5.5, 3.6, -10.0, 'granny_plaster');
      addWall( 5.0, 0, -7.2,  5.5, 3.6,  1.2, 'granny_plaster');
      addWall( 5.0, 0,  4.0,  5.5, 3.6, 12.2, 'granny_plaster');
      addWall( 5.0, 0, 15.0,  5.5, 3.6, 19.0, 'granny_plaster');
      addDoor( 5.25, 0, -8.6, 2.8, 2.65, 'z', 'door_horror', false);
      addDoor( 5.25, 0,  2.6, 2.8, 2.65, 'z', 'door_horror', false);

      addWall(-19, 0, -4.0, -9.2, 3.6, -3.5, 'wall_mansion');
      addWall( 9.2, 0, -4.0,  19, 3.6, -3.5, 'wall_slaughter'); // Bloody bathroom wing!

      // Furniture / kitchen counter / dusty beds
      addWall(-15.5, 0, -13.0, -13.0, 0.9, -10.2, 'door_horror', 0.6, [0.46, 0.28, 0.22, 1]); // bed
      addWall( 11.5, 0,  10.0,  16.5, 0.95, 11.2, 'door_horror', 0.6, [0.38, 0.34, 0.30, 1]); // kitchen counter
      // Ghostly paintings & Haunted Mirrors!
      addPanel(0, 1.9, -18.9, 1.8, 2.1, 0, 'painting_cursed');
      addPanel(-4.92, 1.9, -2.5, 1.5, 1.9, Math.PI / 2, 'painting_cursed');
      addPanel( 4.92, 1.8, -12.0, 1.8, 1.9, -Math.PI / 2, 'blood_writing');
      engine.props.push({ type: 'mirror', x: 1.5, y: 1.7, z: -18.8, rot: 0 });
      engine.props.push({ type: 'mirror', x: 13.5, y: 1.7, z: -18.8, rot: 0 });
      engine.props.push({ type: 'swing_bulb', x: 0, y: 3.55, z: -9.0 });
      engine.props.push({ type: 'swing_bulb', x: 0, y: 3.55, z:  4.0 });
      engine.props.push({ type: 'rocking_horse', x: -11.5, y: 0, z: 7.5, rot: 0.5 });
      engine.props.push({ type: 'skull', x: 13.5, y: 0, z: -11.5, rot: 1.1 });

      addBloodTrail(12.2, -14.5, 7.0, -9.0);
      addBloodTrail(-1.2, 2.0, 0.2, -15.5);

      engine.props.push({ type: 'breaker', x: -4.6, y: 0, z: 10.5, rot: Math.PI / 2 });
      addCloset(-17.8, 0, 1.5);
      addCloset( 17.8, 0, -10.5);
      addCloset(-3.8,  0, 16.5);

      engine.pointLights.push(
        { x: 0, y: 2.8, z: -13.5, r: 0.95, g: 0.28, b: 0.42, flicker: true },
        { x: 0, y: 2.8, z:  2.0,  r: 0.92, g: 0.65, b: 0.30, flicker: true, needsPower: true },
        { x: -12, y: 2.7, z: -11, r: 0.72, g: 0.55, b: 0.85, flicker: true },
        { x:  12, y: 2.7, z: -11, r: 0.95, g: 0.16, b: 0.16, flicker: true },
        { x: 0, y: 2.6, z: 17.8,  r: 0.16, g: 0.96, b: 0.44, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 14.6, yaw: 0 };
      exitPos = { x: 0, y: 0, z: 18.6 };
      keySpots = [
        { x: 0, y: 0.18, z: -15.5, isTrap: true },
        { x: -15.2, y: 0.18, z: -15.2 },
        { x:  15.2, y: 0.18, z: -12.0 }
      ];
      noteSpots = [
        { x: 2.2, y: 0.18, z: 10.5, idx: 0 },
        { x: 13.5, y: 0.18, z: -15.0, idx: 1 },
        { x: -12.2, y: 0.18, z: 9.8, idx: 2 }
      ];
      killerSpawns = [{ x: -13, y: 0, z: -14 }, { x: 13, y: 0, z: -14 }];
      waypoints = [
        { x: 0, z: -14 }, { x: 0, z: 0 }, { x: -12, z: -12 }, { x: 12, z: -12 }, { x: -12, z: 10 }, { x: 12, z: 10 }
      ];

    } else if (t === 'forest') {
      // ==================== LEVEL 4: HAUNTED FOREST — BLAIR WITCH INSPIRED (56x56m) ====================
      bounds = { minX: -28, maxX: 28, minZ: -28, maxZ: 28 };
      addFloor(-28, -28, 28, 28, 0, 'floor_forest', 0.30);

      // Dark cliff/fence border
      addWall(-28.5, 0, -28.5, 28.5, 3.2, -28.0, 'wall_forest_bark', 0.4, [0.32, 0.28, 0.24, 1]);
      addWall(-28.5, 0,  28.0, 28.5, 3.2,  28.5, 'wall_forest_bark', 0.4, [0.32, 0.28, 0.24, 1]);
      addWall(-28.5, 0, -28.0, -28.0, 3.2, 28.0, 'wall_forest_bark', 0.4, [0.32, 0.28, 0.24, 1]);
      addWall( 28.0, 0, -28.0,  28.5, 3.2, 28.0, 'wall_forest_bark', 0.4, [0.32, 0.28, 0.24, 1]);

      // Abandoned Forest Cabin (NW corner)
      addWall(-18, 0, -18, -10, 3.4, -17.5, 'door_horror', 0.45);
      addWall(-18, 0, -10, -14.8, 3.4, -9.5, 'door_horror', 0.45);
      addWall(-12.2, 0, -10, -10, 3.4, -9.5, 'door_horror', 0.45);
      addWall(-18, 0, -17.5, -17.5, 3.4, -10, 'door_horror', 0.45);
      addWall(-10.5, 0, -17.5, -10, 3.4, -10, 'door_horror', 0.45);
      addCeil(-18, -18, -10, -10, 3.4, 'ceiling_dark', 0.4);
      addDoor(-13.5, 0, -9.75, 2.6, 2.55, 'x', 'door_horror', true);

      // Old Cemetery Tombstones (NE corner)
      [[12,-14],[16,-14],[20,-14],[12,-19],[16,-19],[20,-19],[14,-9],[18,-9]].forEach(([gx, gz], i) => {
        addWall(gx - 0.45, 0, gz - 0.18, gx + 0.45, 1.3 + (i % 3) * 0.35, gz + 0.18, 'wall_stone', 0.75, [0.64, 0.68, 0.72, 1]);
      });

      // Dark Lake reflective patch (East)
      addFloor(9.5, -1.5, 23.5, 14.5, 0.04, 'floor_sewer', 0.28, [0.22, 0.34, 0.42, 1]);

      // Broken Abandoned Car with flickering headlights (South-Central road)
      engine.props.push({ type: 'broken_car', x: -5.5, y: 0, z: 12.5, rot: 0.42 });

      // Dense Pine Forest Trunks + Hanging Blair Witch Stick-Totems!
      const trees = [
        [-22,-22],[-14,-23],[0,-23],[9,-23],[22,-22],[-23,-8],[-22,6],[-21,18],
        [-7,-12],[-3,-2],[4,-12],[7,-3],[-9,4],[3,5],[15,20],[-13,18],
        [24,-5],[24,18],[-2,16],[-14,-2],[5,-18],[-4,-19],[10,16],[-8,-21],[19,-2]
      ];
      trees.forEach(([tx, tz], i) => {
        addWall(tx - 0.44, 0, tz - 0.44, tx + 0.44, 5.0, tz + 0.44, 'wall_forest_bark', 0.5, [0.75, 0.72, 0.68, 1]);
        engine.props.push({ type: 'pine_tree', x: tx, y: 2.3, z: tz, rot: i * 0.7, scale: 0.92 + (i % 3) * 0.14 });
        if (i % 3 === 0) engine.props.push({ type: 'totem', x: tx + 0.92, y: 2.35, z: tz, rot: i * 0.8 });
      });

      // Scattered eerie bones / corpses near the cabin
      engine.props.push({ type: 'skull', x: -13.5, y: 0, z: -14.2, rot: 0.4 });
      engine.props.push({ type: 'corpse', x: 14.2, y: 0, z: -12.5, rot: 1.5, tint: [0.34, 0.30, 0.26] });
      addCloset(-16.8, 0, -14.2, 'door_horror', [0.42, 0.32, 0.24, 1]); // cabin hiding closet!
      addCloset( 22.5, 0, -12.5, 'door_horror', [0.42, 0.32, 0.24, 1]);

      engine.pointLights.push(
        { x: -13.8, y: 2.4, z: -13.8, r: 0.95, g: 0.56, b: 0.22, flicker: true }, // cabin lantern
        { x: -4.2, y: 1.3, z: 14.5,   r: 1.0, g: 0.92, b: 0.68, flicker: true }, // broken car headlights
        { x: 16.0, y: 2.5, z: -14.0,  r: 0.45, g: 0.65, b: 0.88, flicker: true }, // cemetery moonlight
        { x: 0, y: 2.8, z: 26.8,      r: 0.16, g: 0.96, b: 0.44, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 22.5, yaw: 0 };
      exitPos = { x: 0, y: 0, z: 27.2 };
      keySpots = [
        { x: -14.0, y: 0.22, z: -15.2, isTrap: true },
        { x:  16.0, y: 0.22, z: -16.8 },
        { x:  12.5, y: 0.22, z:   9.2 },
        { x: -19.5, y: 0.22, z:   4.2 }
      ];
      noteSpots = [
        { x: -3.2, y: 0.2, z: 16.0, idx: 0 },
        { x: -12.8, y: 0.2, z: -11.5, idx: 1 },
        { x: 14.2, y: 0.2, z: -10.8, idx: 2 }
      ];
      killerSpawns = [{ x: -18, y: 0, z: -20 }, { x: 18, y: 0, z: -20 }];
      waypoints = [
        { x: 0, z: -15 }, { x: -14, z: -12 }, { x: 14, z: -14 }, { x: -16, z: 6 }, { x: 10, z: 6 }, { x: 0, z: 8 }
      ];

    } else if (t === 'prison') {
      // ==================== LEVEL 5: ABANDONED MAXIMUM-SECURITY PRISON (42x42m) ====================
      bounds = { minX: -21, maxX: 21, minZ: -21, maxZ: 21 };
      addFloor(-21, -21, 21, 21, 0, 'floor_bunker', 0.36);
      addCeil(-21, -21, 21, 21, 3.8, 'wall_prison', 0.34);

      addWall(-21.4, 0, -21.4, 21.4, 3.8, -21.0, 'wall_prison');
      addWall(-21.4, 0,  21.0, 21.4, 3.8,  21.4, 'wall_prison');
      addWall(-21.4, 0, -21.0, -21.0, 3.8, 21.0, 'wall_prison');
      addWall( 21.0, 0, -21.0,  21.4, 3.8, 21.0, 'wall_prison');

      // Cellblock A (West) & Cellblock B (East) lined with iron bars!
      [-15, -7, 1, 9].forEach((cz) => {
        addWall(-21, 0, cz - 0.2, -9.5, 3.8, cz + 0.2, 'wall_prison');
        addWall( 9.5, 0, cz - 0.2,  21, 3.8, cz + 0.2, 'wall_prison');
      });
      // Front iron bar cell walls with gaps/doors
      addWall(-9.5, 0, -21, -9.1, 3.8, -12.0, 'iron_bars', 0.55);
      addWall(-9.5, 0,  -9.0, -9.1, 3.8,  -3.5, 'iron_bars', 0.55);
      addWall(-9.5, 0,  -0.5, -9.1, 3.8,   4.5, 'iron_bars', 0.55);
      addWall(-9.5, 0,   7.5, -9.1, 3.8,  15.0, 'iron_bars', 0.55);
      addDoor(-9.3, 0, -10.5, 3.0, 2.7, 'z', 'iron_bars', false);
      addDoor(-9.3, 0,  -2.0, 3.0, 2.7, 'z', 'iron_bars', true);
      addDoor(-9.3, 0,   6.0, 3.0, 2.7, 'z', 'iron_bars', false);

      addWall( 9.1, 0, -21,  9.5, 3.8, -12.0, 'iron_bars', 0.55);
      addWall( 9.1, 0,  -9.0,  9.5, 3.8,  -3.5, 'iron_bars', 0.55);
      addWall( 9.1, 0,  -0.5,  9.5, 3.8,   4.5, 'iron_bars', 0.55);
      addWall( 9.1, 0,   7.5,  9.5, 3.8,  15.0, 'iron_bars', 0.55);
      addDoor( 9.3, 0, -10.5, 3.0, 2.7, 'z', 'iron_bars', true);
      addDoor( 9.3, 0,  -2.0, 3.0, 2.7, 'z', 'iron_bars', false);
      addDoor( 9.3, 0,   6.0, 3.0, 2.7, 'z', 'iron_bars', false);

      // Execution Room (North Center) with sparking Electric Chair!
      engine.props.push({ type: 'electric_chair', x: 0, y: 0, z: -15.5, rot: 0 });
      addPanel(0, 2.0, -20.85, 2.2, 2.1, 0, 'blood_writing');
      addBloodTrail(0, -14.5, 0.4, 2.0);
      addBloodTrail(12.5, -10.5, 4.5, -6.0);

      // CCTV cameras + overhead harsh prison tubes
      [[-8.5, 3.2, -5.0, Math.PI / 2], [8.5, 3.2, 5.0, -Math.PI / 2], [0, 3.3, -19.5, 0]].forEach(([x, y, z, r]) => {
        engine.props.push({ type: 'cctv', x, y, z, rot: r });
      });
      [[0, -15], [0, -5], [0, 5], [0, 14], [-15, -10], [15, -10]].forEach(([lx, lz], i) => {
        addTube(lx, lz, 3.74, 0, i === 0);
      });

      engine.props.push({ type: 'corpse', x: -14.5, y: 0, z: -11.5, rot: 0.9, tint: [0.58, 0.30, 0.16] });
      engine.props.push({ type: 'corpse', x:  14.8, y: 0, z:  4.5, rot: -0.7, tint: [0.58, 0.30, 0.16] });
      engine.props.push({ type: 'breaker', x: -8.6, y: 0, z: 16.5, rot: Math.PI / 2 });

      addCloset(-19.6, 0, 13.0, 'hazard_door', [0.36, 0.38, 0.40, 1]);
      addCloset( 19.6, 0, 13.0, 'hazard_door', [0.36, 0.38, 0.40, 1]);
      addCloset(-19.6, 0, -18.0, 'hazard_door', [0.36, 0.38, 0.40, 1]);

      engine.pointLights.push(
        { x: 0, y: 3.1, z: -15.5, r: 0.95, g: 0.25, b: 0.14, beacon: true },
        { x: 0, y: 3.2, z:  -4.0, r: 0.95, g: 0.72, b: 0.38, flicker: true, needsPower: true },
        { x: 0, y: 3.2, z:   9.0, r: 0.85, g: 0.72, b: 0.48, flicker: true, needsPower: true },
        { x: -15, y: 2.9, z: -10, r: 0.95, g: 0.18, b: 0.12, flicker: true },
        { x:  15, y: 2.9, z: -10, r: 0.52, g: 0.82, b: 0.95, flicker: true },
        { x: 0, y: 2.8, z: 19.8,  r: 0.16, g: 0.96, b: 0.44, flicker: false }
      );

      spawn = { x: 0, y: 0, z: 16.0, yaw: 0 };
      exitPos = { x: 0, y: 0, z: 20.6 };
      keySpots = [
        { x: 0, y: 0.18, z: -17.5, isCard: true, isTrap: true },
        { x: -16.5, y: 0.18, z: -11.0, isCard: true },
        { x:  16.5, y: 0.18, z: -11.0, isCard: true },
        { x:  16.5, y: 0.18, z:   5.0, isCard: true }
      ];
      noteSpots = [
        { x: -2.8, y: 0.18, z: 13.5, idx: 0 },
        { x: 14.0, y: 0.18, z: -2.5, idx: 1 },
        { x: -14.0, y: 0.18, z: 4.0, idx: 2 }
      ];
      killerSpawns = [{ x: -15, y: 0, z: -17 }, { x: 15, y: 0, z: -17 }];
      waypoints = [
        { x: 0, z: -14 }, { x: 0, z: -2 }, { x: 0, z: 10 }, { x: -15, z: -11 }, { x: 15, z: -11 },
        { x: -15, z: 5 }, { x: 15, z: 5 }
      ];

    } else if (t === 'island') {
      // ==================== BONUS: DEAD TIDE ISLAND ====================
      bounds = { minX: -26, maxX: 26, minZ: -26, maxZ: 26 };
      addFloor(-26, -26, 26, 26, 0, 'ground_grave', 0.34, [0.76, 0.80, 0.84, 1]);
      addWall(-26.6, 0, -26.6, 26.6, 3.0, -26.0, 'wall_stone', 0.35, [0.35, 0.40, 0.46, 1]);
      addWall(-26.6, 0,  26.0, 26.6, 3.0,  26.6, 'wall_stone', 0.35, [0.35, 0.40, 0.46, 1]);
      addWall(-26.6, 0, -26.0, -26.0, 3.0, 26.0, 'wall_stone', 0.35, [0.35, 0.40, 0.46, 1]);
      addWall( 26.0, 0, -26.0,  26.6, 3.0, 26.0, 'wall_stone', 0.35, [0.35, 0.40, 0.46, 1]);
      addWall(-2.8, 0, -19.8, 2.8, 12.5, -14.2, 'wall_stone', 0.42, [0.78, 0.78, 0.82, 1]);
      engine.props.push({ type: 'lighthouse_beacon', x: 0, y: 14.0, z: -17.0 });
      addFloor(-3.5, 16.5, 3.5, 26.0, 0.08, 'floor_attic', 0.45, [0.68, 0.58, 0.46, 1]);
      [[-10, 6, 3.2, 1.4], [9, 3, 2.8, 1.5], [-13, -7, 3.0, 1.6], [12, -8, 2.6, 1.5]].forEach(([cx, cz, cw, ch]) => {
        addWall(cx - cw/2, 0, cz - 0.9, cx + cw/2, ch, cz + 0.9, 'door_horror', 0.55, [0.46, 0.36, 0.28, 1]);
      });
      [[-19,-18],[-14,-19],[14,-19],[20,-16],[-21,-4],[21,-2],[-18,12],[18,13]].forEach(([tx, tz]) => {
        addWall(tx - 0.42, 0, tz - 0.42, tx + 0.42, 5.2, tz + 0.42, 'door_horror', 0.5, [0.22, 0.18, 0.15, 1]);
      });
      addBloodTrail(-1.2, 12.0, -4.8, 2.5, 0.02);
      addBloodTrail( 2.2, 10.5,  6.5, -2.5, 0.02);
      [[-3.8, 9.2], [4.5, 11.4], [-11.8, 1.5], [13.2, 5.5], [-6.2, -14.5], [6.4, -15.0]].forEach(([cx, cz], i) => {
        engine.props.push({ type: 'corpse', x: cx, y: 0, z: cz, rot: i * 0.9 });
      });
      engine.props.push({ type: 'feeding_pair', x: -5.4, y: 0, z: -1.2, rot: 0.65, phase: 0.0 });
      engine.props.push({ type: 'feeding_pair', x:  6.8, y: 0, z: -4.2, rot: -2.2, phase: 1.8 });
      addCloset(-22.5, 0, 4.0); addCloset(22.5, 0, -5.0);
      engine.pointLights.push(
        { x: -5.4, y: 2.2, z: -1.2, r: 0.95, g: 0.14, b: 0.10, flicker: true },
        { x:  6.8, y: 2.2, z: -4.2, r: 0.95, g: 0.14, b: 0.10, flicker: true },
        { x:  0.0, y: 2.8, z: 24.2, r: 0.16, g: 0.96, b: 0.44, flicker: false }
      );
      spawn = { x: 0, y: 0, z: 20.5, yaw: 0 };
      exitPos = { x: 0, y: 0.08, z: 25.0 };
      keySpots = [{ x: -13.5, y: 0.25, z: -9.8, isTrap: true }, { x: 13.2, y: 0.25, z: -10.4 }, { x: 0, y: 0.25, z: -12.2 }];
      noteSpots = [{ x: -1.8, y: 0.2, z: 14.8, idx: 0 }, { x: -8.2, y: 0.2, z: -2.5, idx: 1 }, { x: 9.5, y: 0.2, z: -1.8, idx: 2 }];
      killerSpawns = [{ x: -18, y: 0, z: -16 }, { x: 18, y: 0, z: -16 }];
      waypoints = [{ x: 0, z: -8 }, { x: -12, z: -8 }, { x: 12, z: -8 }, { x: -14, z: 8 }, { x: 14, z: 8 }];

    } else {
      // ==================== CLASSIC BONUS ROOMS (nursery, sewer, chapel, slaughter) ====================
      const wallTex  = t === 'nursery' ? 'wall_nursery' : (t === 'sewer' ? 'wall_sewer' : (t === 'chapel' ? 'wall_chapel' : 'wall_slaughter'));
      const floorTex = t === 'nursery' ? 'floor_attic'  : (t === 'sewer' ? 'floor_sewer' : (t === 'chapel' ? 'floor_chapel' : 'floor_slaughter'));
      bounds = { minX: -16, maxX: 16, minZ: -16, maxZ: 16 };
      addFloor(-16, -16, 16, 16, 0, floorTex, 0.4);
      addCeil(-16, -16, 16, 16, 3.6, t === 'sewer' ? 'wall_sewer' : 'ceiling_dark', 0.35);
      addWall(-16.4, 0, -16.4, 16.4, 3.6, -16.0, wallTex);
      addWall(-16.4, 0,  16.0, 16.4, 3.6,  16.4, wallTex);
      addWall(-16.4, 0, -16.0, -16.0, 3.6, 16.0, wallTex);
      addWall( 16.0, 0, -16.0,  16.4, 3.6, 16.0, wallTex);
      addWall(-5.8, 0, -16, -5.3, 3.6, -9.2, wallTex);
      addWall(-5.8, 0, -6.2, -5.3, 3.6, -1.8, wallTex);
      addWall(-5.8, 0,  1.6, -5.3, 3.6,  8.2, wallTex);
      addWall(-5.8, 0, 11.4, -5.3, 3.6, 16.0, wallTex);
      addWall( 5.3, 0, -16,  5.8, 3.6, -9.8, wallTex);
      addWall( 5.3, 0, -6.6,  5.8, 3.6, -1.6, wallTex);
      addWall( 5.3, 0,  1.8,  5.8, 3.6,  8.0, wallTex);
      addWall( 5.3, 0, 11.2,  5.8, 3.6, 16.0, wallTex);
      addDoor(-5.55, 0, -7.7, 3.0, 2.65, 'z', 'door_horror', true);
      addDoor( 5.55, 0, -8.2, 3.2, 2.65, 'z', 'door_horror', false);
      if (t === 'nursery') {
        engine.props.push({ type: 'rocking_horse', x: -1.8, y: 0, z: -7.5, rot: 0.35 });
        engine.props.push({ type: 'swing_bulb', x: 0, y: 3.55, z: -8.5 });
      } else if (t === 'sewer') {
        [[-3.0, -9.5], [2.8, -2.5], [-11.5, -9.5], [11.8, 8.5]].forEach(([bx, bz]) => engine.props.push({ type: 'balloon', x: bx, y: 1.75, z: bz }));
      } else if (t === 'chapel') {
        addPanel(0, 2.0, -15.9, 3.6, 2.9, 0, 'stained_glass');
        engine.pointLights.push({ x: -1.2, y: 1.5, z: -12.0, r: 1.0, g: 0.65, b: 0.22, flicker: true, isCandle: true });
      } else if (t === 'slaughter') {
        [[-2.2, -9.5], [2.4, -3.5], [-11.5, -10.5]].forEach(([bx, bz]) => engine.props.push({ type: 'bodybag', x: bx, y: 3.1, z: bz }));
      }
      addCloset(-14.6, 0, -1.2); addCloset(14.6, 0, 1.8);
      engine.pointLights.push(
        { x: 0, y: 2.7, z: -12.8, r: 1.0, g: 0.25, b: 0.14, flicker: true },
        { x: 0, y: 2.6, z: 14.6, r: 0.18, g: 0.92, b: 0.38, flicker: false }
      );
      spawn = { x: 0, y: 0, z: 12.5, yaw: 0 };
      exitPos = { x: 0, y: 0, z: 15.6 };
      keySpots = [{ x: 0, y: 0.25, z: -13.0, isTrap: true }, { x: -12.8, y: 0.2, z: -9.8 }, { x: 12.8, y: 0.2, z: 11.6 }];
      noteSpots = [{ x: -3.2, y: 0.15, z: 4.5, idx: 0 }, { x: 11.4, y: 0.15, z: -8.8, idx: 1 }, { x: -11.4, y: 0.15, z: 1.5, idx: 2 }];
      killerSpawns = [{ x: -12, y: 0, z: -13 }, { x: 12, y: 0, z: -13 }];
      waypoints = [{ x: 0, z: -9 }, { x: 0, z: 0 }, { x: -11, z: -10 }, { x: 11, z: -10 }, { x: -11, z: 10 }, { x: 11, z: 10 }];
    }

    // Iron Exit Gate visual
    addWall(exitPos.x - 1.15, exitPos.y, exitPos.z - 0.18, exitPos.x + 1.15, exitPos.y + 2.75, exitPos.z + 0.18, 'hazard_door', 0.45, [0.85, 0.96, 0.85, 1], false);
    engine.props.push({ type: 'exit', x: exitPos.x, y: exitPos.y, z: exitPos.z });

    for (let i = 0; i < keysNeeded && i < keySpots.length; i++) {
      engine.props.push({ type: 'key', ...keySpots[i], collected: false });
    }
    for (const ns of noteSpots) {
      const noteData = (chapter.notes && chapter.notes[ns.idx]) || { title: 'TORN NOTE', text: 'Run toward the green exit gate once you have all keys.' };
      engine.props.push({ type: 'note', x: ns.x, y: ns.y, z: ns.z, collected: false, noteData });
    }
    noteSpots.slice(0, 2).forEach((ns, idx) => {
      engine.props.push({ type: 'supply', x: ns.x + 1.25, y: ns.y, z: ns.z - 0.8, collected: false, kind: idx === 0 ? 'battery' : 'medkit' });
    });

    // Build Static GPU Batches
    for (const [texKey, verts] of Object.entries(batches)) {
      if (verts.length > 0) {
        const b = engine.uploadMesh(verts);
        engine.staticBatches.push({ texKey, buf: b.buf, count: b.count });
      }
    }

    // Grid A* navigation mesh from static walls (killers route smoothly through doorways!)
    window.GridPathfinder.build(engine.walls, bounds, 1.5);

    return { spawn, killerSpawns, waypoints, exitPos };
  }
};
