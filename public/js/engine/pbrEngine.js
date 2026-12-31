// NIGHTMARE: THE FORGOTTEN PLACES (v6.0) — Upgraded WebGL2 PBR Horror Engine
// Features: Procedural PBR Textures + Sobel Normal Maps, 8 Point Lights, Wet Fresnel Specular,
// Rim-Light Silhouettes, Volumetric Flashlight/Dust/Rain, Swinging Doors, Moving Wheelchairs,
// Haunted Mirrors, Stick Totems, CCTV Cameras, Flickering Tubes & 1P/3P Camera Modes.

class HorrorPBREngine {
  constructor(canvas) {
    this.canvas = canvas;
    this.gl = canvas.getContext('webgl2', { antialias: true, alpha: false, powerPreference: 'high-performance' })
           || canvas.getContext('webgl', { antialias: true, alpha: false });
    this.isWebGL2 = (typeof WebGL2RenderingContext !== 'undefined') && (this.gl instanceof WebGL2RenderingContext);

    this.textures = {};
    this.staticBatches = [];
    this.walls = [];
    this.doors = [];         // Dynamic swinging doors { id, x, y, z, w, h, thickness, rotY, open, angle, targetAngle, locked, keyReq, colBox, isAuto }
    this.ramps = [];
    this.floorZones = [];
    this.pointLights = [];
    this.props = [];
    this.particles = [];
    this.atmoMotes = [];     // Rain streaks or floating dust motes
    this.meshCache = new Map();

    this.thirdPerson = false;
    this.fovDeg = 76;
    this.quality = 'HIGH';
    this.lightning = 0;
    this.strobeOverride = 0; // 0 = off, >0 = fluorescent strobe timer
    this.fogColor = [0.015, 0.02, 0.028];
    this.fogDensity = 0.055;
    this.ambientLevel = 0.18;
    this.isOutdoor = false;
    this.hasRain = false;
    this.waterMode = 0;      // 0 = none, 1 = Poolrooms crystal water, 2 = Dark Ocean Abyss waves
    this.waterLevel = 0.0;
    this.waterColor = [0.10, 0.56, 0.62];
    this.waterCaustics = 0.0;
    this.colorGrade = [0.94, 0.98, 1.02]; // Cinematic cold tint per level
    this.mirrorFlash = 0;

    this._initGL();
    this._initWaterGL();
  }

  _initGL() {
    const gl = this.gl;
    if (!gl) return;

    const vsSrc = `
      attribute vec3 a_pos;
      attribute vec3 a_norm;
      attribute vec2 a_uv;
      attribute vec4 a_col;

      uniform mat4 u_proj;
      uniform mat4 u_view;
      uniform mat4 u_model;

      varying vec3 v_worldPos;
      varying vec3 v_norm;
      varying vec2 v_uv;
      varying vec4 v_col;

      void main() {
        vec4 wp = u_model * vec4(a_pos, 1.0);
        v_worldPos = wp.xyz;
        v_norm = normalize(mat3(u_model[0].xyz, u_model[1].xyz, u_model[2].xyz) * a_norm);
        v_uv = a_uv;
        v_col = a_col;
        gl_Position = u_proj * u_view * wp;
      }
    `;

    // AAA-inspired Horror Fragment Shader:
    // Sobel Normal Relief + Blinn-Phong Wet Specular + Fresnel Rim + 8 Dynamic Lights + ACES Filmic Grade
    const fsSrc = `
      precision mediump float;

      varying vec3 v_worldPos;
      varying vec3 v_norm;
      varying vec2 v_uv;
      varying vec4 v_col;

      uniform sampler2D u_tex;
      uniform sampler2D u_normTex;
      uniform float u_useTex;
      uniform float u_unlit;
      uniform float u_roughness;
      uniform float u_emissive;
      uniform vec3 u_tint;

      uniform vec3 u_camPos;
      uniform vec3 u_flashPos;
      uniform vec3 u_flashDir;
      uniform float u_flashOn;
      uniform float u_ambient;
      uniform float u_lightning;

      uniform vec3 u_fogColor;
      uniform float u_fogDensity;
      uniform vec3 u_grade;
      uniform float u_time;
      uniform float u_waterCaustics;
      uniform float u_waterY;

      uniform vec3 u_ptPos[8];
      uniform vec3 u_ptCol[8];

      // Crisp procedural dual-layer animated water caustics
      float causticPattern(vec2 p, float t) {
        vec2 p1 = p * 1.45 + vec2(t * 0.42, -t * 0.31);
        vec2 p2 = p * 2.10 + vec2(-t * 0.35, t * 0.48);
        float w1 = sin(p1.x + sin(p1.y * 1.3 + t * 0.7)) * cos(p1.y + cos(p1.x * 1.1 - t * 0.6));
        float w2 = sin(p2.x - cos(p2.y * 1.4 - t * 0.5)) * cos(p2.y + sin(p2.x * 1.2 + t * 0.8));
        float c = pow(clamp(1.0 - abs(w1 + w2) * 0.85, 0.0, 1.0), 3.2);
        return c;
      }

      void main() {
        vec4 base = v_col;
        vec3 N = normalize(v_norm);
        float rough = u_roughness;

        if (u_useTex > 0.5) {
          vec4 tx = texture2D(u_tex, v_uv);
          base *= tx;
          vec3 nm = texture2D(u_normTex, v_uv).xyz * 2.0 - 1.0;
          N = normalize(N + vec3(nm.x * 0.44, nm.y * 0.34, nm.x * 0.18));
          rough = clamp(u_roughness + (nm.z - 0.5) * 0.28, 0.12, 0.96);
        }
        base.rgb *= u_tint;

        if (u_unlit > 0.5) {
          if (base.a < 0.22) discard;
          if (u_useTex > 0.5) {
            float df = length(v_worldPos - u_camPos);
            float fAmt = 1.0 - exp(-pow(df * u_fogDensity * 0.82, 2.0));
            base.rgb = mix(base.rgb, u_fogColor, clamp(fAmt, 0.0, 0.82));
          }
          gl_FragColor = base;
          return;
        }

        vec3 V = normalize(u_camPos - v_worldPos);
        float ndotv = max(dot(N, V), 0.0);
        float fresnel = pow(1.0 - ndotv, 3.2);

        vec3 lightAcc = vec3(u_ambient + u_lightning * 0.95);
        vec3 specAcc = vec3(0.0);

        // Tactical LED Flashlight Spotlight (sharp hotspot + soft spill + wet Fresnel!)
        if (u_flashOn > 0.04) {
          vec3 toFrag = v_worldPos - u_flashPos;
          float dist = length(toFrag);
          vec3 L = toFrag / max(dist, 0.001);
          float theta = dot(L, normalize(u_flashDir));
          float cone = smoothstep(0.60, 0.90, theta);
          float hotSpot = smoothstep(0.88, 0.985, theta);
          float closeSpill = smoothstep(6.2, 0.25, dist) * 0.48;
          float atten = 1.0 / (1.0 + 0.038 * dist + 0.010 * dist * dist);
          float ndotl = max(dot(N, -L), 0.18);
          vec3 beamCol = mix(vec3(1.0, 0.93, 0.80), vec3(0.92, 0.97, 1.08), hotSpot);
          float beamPow = (cone * 4.6 + hotSpot * 2.4 + closeSpill) * atten * u_flashOn;
          lightAcc += beamCol * beamPow * ndotl;

          vec3 H = normalize(-L + V);
          float shininess = mix(112.0, 9.0, rough);
          float spec = pow(max(dot(N, H), 0.0), shininess) * (1.0 - rough) * (0.85 + fresnel * 0.8);
          specAcc += beamCol * spec * beamPow;
        }

        // 8 Dynamic Horror Point Lights
        for (int i = 0; i < 8; i++) {
          vec3 d = u_ptPos[i] - v_worldPos;
          float dist2 = dot(d, d);
          if (dist2 > 220.0) continue;
          vec3 L = normalize(d);
          float att = 2.45 / (1.0 + 0.19 * dist2);
          float ndl = max(dot(N, L), 0.18);
          lightAcc += u_ptCol[i] * att * ndl;
          vec3 H = normalize(L + V);
          float spec = pow(max(dot(N, H), 0.0), mix(80.0, 10.0, rough)) * (1.0 - rough) * (0.45 + fresnel * 0.4);
          specAcc += u_ptCol[i] * spec * att;
        }

        // Live Dancing Water Caustics on submerged Poolrooms floors & lower wet walls!
        vec3 causticAdd = vec3(0.0);
        if (u_waterCaustics > 0.01 && v_worldPos.y < u_waterY + 1.85) {
          float hFade = clamp(1.0 - max(0.0, v_worldPos.y - u_waterY) / 1.85, 0.0, 1.0);
          float cVal = causticPattern(v_worldPos.xz + vec2(v_worldPos.y * 0.4), u_time);
          causticAdd = vec3(0.32, 0.88, 0.96) * cVal * u_waterCaustics * hFade * 0.72;
          if (v_worldPos.y < u_waterY) {
            base.rgb = mix(base.rgb, base.rgb * vec3(0.55, 0.95, 1.05), 0.55);
          }
        }

        // Subtle horror rim backlight (makes monsters & silhouettes pop out of mist!)
        vec3 rim = (u_fogColor * 3.8 + vec3(u_lightning * 0.45)) * fresnel * (1.0 - rough * 0.5);
        vec3 lit = base.rgb * lightAcc + specAcc + rim + causticAdd + base.rgb * u_emissive;

        // Exponential squared atmospheric fog
        float camDist = length(v_worldPos - u_camPos);
        float fogF = clamp(1.0 - exp(-pow(camDist * u_fogDensity, 1.42)), 0.0, 1.0);
        vec3 fogTarget = u_fogColor + vec3(u_lightning * 0.32, u_lightning * 0.34, u_lightning * 0.40);
        vec3 finalCol = mix(lit, fogTarget, fogF);

        // ACES-like filmic curve + cinematic grade
        finalCol = (finalCol * (2.51 * finalCol + 0.03)) / (finalCol * (2.43 * finalCol + 0.59) + 0.14);
        float lum = dot(finalCol, vec3(0.299, 0.587, 0.114));
        finalCol = mix(vec3(lum), finalCol, 0.92) * u_grade;
        gl_FragColor = vec4(clamp(finalCol, 0.0, 1.0), base.a);
      }
    `;

    const vs = this._compile(gl.VERTEX_SHADER, vsSrc);
    const fs = this._compile(gl.FRAGMENT_SHADER, fsSrc);
    const prog = gl.createProgram();
    gl.attachShader(prog, vs); gl.attachShader(prog, fs);
    gl.linkProgram(prog); gl.useProgram(prog);
    this.prog = prog;

    this.locs = {
      a_pos: gl.getAttribLocation(prog, 'a_pos'),
      a_norm: gl.getAttribLocation(prog, 'a_norm'),
      a_uv: gl.getAttribLocation(prog, 'a_uv'),
      a_col: gl.getAttribLocation(prog, 'a_col'),
      u_proj: gl.getUniformLocation(prog, 'u_proj'),
      u_view: gl.getUniformLocation(prog, 'u_view'),
      u_model: gl.getUniformLocation(prog, 'u_model'),
      u_tex: gl.getUniformLocation(prog, 'u_tex'),
      u_normTex: gl.getUniformLocation(prog, 'u_normTex'),
      u_useTex: gl.getUniformLocation(prog, 'u_useTex'),
      u_unlit: gl.getUniformLocation(prog, 'u_unlit'),
      u_roughness: gl.getUniformLocation(prog, 'u_roughness'),
      u_emissive: gl.getUniformLocation(prog, 'u_emissive'),
      u_tint: gl.getUniformLocation(prog, 'u_tint'),
      u_camPos: gl.getUniformLocation(prog, 'u_camPos'),
      u_flashPos: gl.getUniformLocation(prog, 'u_flashPos'),
      u_flashDir: gl.getUniformLocation(prog, 'u_flashDir'),
      u_flashOn: gl.getUniformLocation(prog, 'u_flashOn'),
      u_ambient: gl.getUniformLocation(prog, 'u_ambient'),
      u_lightning: gl.getUniformLocation(prog, 'u_lightning'),
      u_fogColor: gl.getUniformLocation(prog, 'u_fogColor'),
      u_fogDensity: gl.getUniformLocation(prog, 'u_fogDensity'),
      u_grade: gl.getUniformLocation(prog, 'u_grade'),
      u_time: gl.getUniformLocation(prog, 'u_time'),
      u_waterCaustics: gl.getUniformLocation(prog, 'u_waterCaustics'),
      u_waterY: gl.getUniformLocation(prog, 'u_waterY'),
      u_ptPos: gl.getUniformLocation(prog, 'u_ptPos[0]'),
      u_ptCol: gl.getUniformLocation(prog, 'u_ptCol[0]')
    };

    gl.enable(gl.DEPTH_TEST);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);

    this._createFallbackTextures();
    this._preloadTextures();
    this._buildProceduralTextures();

    const MB = window.MeshBuilder;
    this.volConeBuf = this.uploadMesh(MB.volumetricCone(0.05, 1.55, 8.6, 20));
    this.shadowBuf = this.uploadMesh(MB.shadowDisc(0.62, 16));
    this.unitCubeBuf = this.uploadMesh(MB.box(-0.5, -0.5, -0.5, 0.5, 0.5, 0.5, 1, 1));
    this.unitSphereBuf = this.uploadMesh(MB.ellipsoid(0.5, 0.5, 0.5, 12, 8));
    this.unitCylBuf = this.uploadMesh(MB.taperedCylinder(0.5, 0.5, 1.0, 10));
    this.skullBuf = this.uploadMesh(MB.merge(
      MB.ellipsoid(0.14, 0.16, 0.16, 10, 8, [0.85, 0.80, 0.70, 1], 0, 0.16, 0),
      MB.ellipsoid(0.09, 0.07, 0.10, 8, 6, [0.78, 0.72, 0.62, 1], 0, 0.06, 0.07),
      MB.ellipsoid(0.035, 0.035, 0.02, 6, 4, [0.05, 0.03, 0.03, 1], -0.05, 0.15, 0.14),
      MB.ellipsoid(0.035, 0.035, 0.02, 6, 4, [0.05, 0.03, 0.03, 1],  0.05, 0.15, 0.14)
    ));
    this.wheelBuf = this.uploadMesh(MB.taperedCylinder(0.28, 0.28, 0.045, 16, [0.18, 0.18, 0.2, 1]));
    this.pineCrownBuf = this.uploadMesh(MB.merge(
      MB.taperedCylinder(0.08, 2.35, 3.2, 10, [0.06, 0.13, 0.07, 1], 0, 1.6, 0),
      MB.taperedCylinder(0.06, 1.85, 2.8, 10, [0.05, 0.11, 0.06, 1], 0, 3.4, 0),
      MB.taperedCylinder(0.02, 1.30, 2.4, 10, [0.04, 0.10, 0.05, 1], 0, 5.0, 0)
    ));
  }

  // Dedicated Translucent Animated GLSL Water Wave Plane (Poolrooms Turquoise & Dark Ocean Abyss!)
  _initWaterGL() {
    const gl = this.gl;
    if (!gl) return;
    const vs = `
      attribute vec3 a_pos;
      uniform mat4 u_proj;
      uniform mat4 u_view;
      uniform float u_time;
      uniform float u_waterY;
      uniform float u_amp;
      varying vec3 v_wp;
      varying float v_h;
      void main() {
        vec3 p = a_pos;
        float w1 = sin(p.x * 0.85 + u_time * 1.9) * cos(p.z * 0.72 - u_time * 1.4);
        float w2 = sin(p.x * 1.75 - p.z * 1.35 + u_time * 2.8) * 0.45;
        float w3 = cos(p.z * 2.6 + p.x * 1.1 - u_time * 3.1) * 0.25;
        float dy = (w1 + w2 + w3) * u_amp;
        p.y = u_waterY + dy;
        v_wp = p;
        v_h = dy;
        gl_Position = u_proj * u_view * vec4(p, 1.0);
      }
    `;
    const fs = `
      precision mediump float;
      varying vec3 v_wp;
      varying float v_h;
      uniform float u_time;
      uniform vec3 u_camPos;
      uniform vec3 u_waterCol;
      uniform vec3 u_fogColor;
      uniform float u_fogDensity;
      uniform float u_lightning;
      uniform float u_alpha;
      uniform float u_mode; // 1.0 = Poolrooms, 2.0 = Deep Ocean Abyss
      void main() {
        vec3 V = normalize(u_camPos - v_wp);
        // Animated high-frequency ripple normal
        float nx = cos(v_wp.x * 1.9 + u_time * 2.3) * 0.16 + sin(v_wp.z * 3.4 - u_time * 3.2) * 0.08;
        float nz = sin(v_wp.z * 2.1 - u_time * 2.0) * 0.16 + cos(v_wp.x * 3.1 + u_time * 2.7) * 0.08;
        vec3 N = normalize(vec3(nx, 1.0, nz));
        float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.8);

        vec3 skyRef = u_mode > 1.5
          ? mix(vec3(0.06, 0.10, 0.15), vec3(0.28, 0.34, 0.42), clamp(N.y * 0.6 + 0.4, 0.0, 1.0)) + vec3(u_lightning * 0.55)
          : mix(vec3(0.28, 0.58, 0.66), vec3(0.82, 0.96, 1.0), fresnel);

        // Specular wave glints from overhead panels / moon
        vec3 L = normalize(vec3(0.25, 0.92, -0.25));
        vec3 H = normalize(L + V);
        float spec = pow(max(dot(N, H), 0.0), u_mode > 1.5 ? 54.0 : 38.0) * 0.85;
        float foam = smoothstep(0.08, 0.22, v_h) * (u_mode > 1.5 ? 0.32 : 0.18);

        vec3 col = mix(u_waterCol, skyRef, clamp(0.18 + fresnel * 0.68, 0.0, 0.92));
        col += vec3(0.85, 0.96, 1.0) * (spec + foam);

        float camDist = length(v_wp - u_camPos);
        float fogF = clamp(1.0 - exp(-pow(camDist * u_fogDensity, 1.42)), 0.0, 1.0);
        col = mix(col, u_fogColor + vec3(u_lightning * 0.30), fogF);
        float a = clamp(u_alpha + fresnel * 0.28 + foam * 0.2, 0.30, 0.96);
        gl_FragColor = vec4(col, a);
      }
    `;
    const p = gl.createProgram();
    gl.attachShader(p, this._compile(gl.VERTEX_SHADER, vs));
    gl.attachShader(p, this._compile(gl.FRAGMENT_SHADER, fs));
    gl.linkProgram(p);
    this.waterProg = p;
    this.wLocs = {
      a_pos: gl.getAttribLocation(p, 'a_pos'),
      u_proj: gl.getUniformLocation(p, 'u_proj'),
      u_view: gl.getUniformLocation(p, 'u_view'),
      u_time: gl.getUniformLocation(p, 'u_time'),
      u_waterY: gl.getUniformLocation(p, 'u_waterY'),
      u_amp: gl.getUniformLocation(p, 'u_amp'),
      u_camPos: gl.getUniformLocation(p, 'u_camPos'),
      u_waterCol: gl.getUniformLocation(p, 'u_waterCol'),
      u_fogColor: gl.getUniformLocation(p, 'u_fogColor'),
      u_fogDensity: gl.getUniformLocation(p, 'u_fogDensity'),
      u_lightning: gl.getUniformLocation(p, 'u_lightning'),
      u_alpha: gl.getUniformLocation(p, 'u_alpha'),
      u_mode: gl.getUniformLocation(p, 'u_mode')
    };

    // Subdivided 40x40 wave plane covering [-38..38] meters
    const verts = [];
    const N = 40, half = 38, step = (half * 2) / N;
    for (let z = 0; z < N; z++) {
      for (let x = 0; x < N; x++) {
        const x0 = -half + x * step, x1 = x0 + step;
        const z0 = -half + z * step, z1 = z0 + step;
        verts.push(x0,0,z1, x1,0,z1, x1,0,z0, x0,0,z1, x1,0,z0, x0,0,z0);
      }
    }
    this.waterBuf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, this.waterBuf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(verts), gl.STATIC_DRAW);
    this.waterCount = verts.length / 3;
  }

  _compile(type, src) {
    const gl = this.gl;
    const s = gl.createShader(type);
    gl.shaderSource(s, src); gl.compileShader(s);
    if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) console.error('Shader error:', gl.getShaderInfoLog(s));
    return s;
  }

  _createFallbackTextures() {
    const gl = this.gl;
    const mk = (rgba) => {
      const t = gl.createTexture();
      gl.bindTexture(gl.TEXTURE_2D, t);
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array(rgba));
      return t;
    };
    this.whiteTex = mk([255, 255, 255, 255]);
    this.flatNormTex = mk([128, 128, 255, 255]);
  }

  _uploadCanvasTex(cv, repeat = true) {
    const gl = this.gl;
    const t = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, t);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, cv);
    if (this.isWebGL2) {
      gl.generateMipmap(gl.TEXTURE_2D);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE);
    } else {
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
      gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    }
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    return t;
  }

  // Generate crisp Sobel height-to-normal map directly on client Canvas2D!
  _buildNormalMapFromImg(img, repeat, str = 2.8) {
    const sz = 128;
    const cv = document.createElement('canvas');
    cv.width = sz; cv.height = sz;
    const ctx = cv.getContext('2d');
    ctx.drawImage(img, 0, 0, sz, sz);
    const src = ctx.getImageData(0, 0, sz, sz).data;
    const out = ctx.createImageData(sz, sz);
    const lum = (x, y) => {
      x = (x + sz) % sz; y = (y + sz) % sz;
      const idx = (y * sz + x) * 4;
      return (src[idx] * 0.299 + src[idx + 1] * 0.587 + src[idx + 2] * 0.114) / 255.0;
    };
    for (let y = 0; y < sz; y++) {
      for (let x = 0; x < sz; x++) {
        const dx = (lum(x + 1, y) - lum(x - 1, y)) * str;
        const dy = (lum(x, y + 1) - lum(x, y - 1)) * str;
        const dz = 1.0;
        const l = Math.hypot(dx, dy, dz) || 1;
        const i = (y * sz + x) * 4;
        out.data[i]     = Math.round(((-dx / l) * 0.5 + 0.5) * 255);
        out.data[i + 1] = Math.round(((-dy / l) * 0.5 + 0.5) * 255);
        out.data[i + 2] = Math.round(((dz / l) * 0.5 + 0.5) * 255);
        out.data[i + 3] = 255;
      }
    }
    ctx.putImageData(out, 0, 0);
    return this._uploadCanvasTex(cv, repeat);
  }

  _regProcTex(key, size, rough, repeat, drawFn) {
    const cv = document.createElement('canvas');
    cv.width = size; cv.height = size;
    const ctx = cv.getContext('2d');
    drawFn(ctx, size);
    const diff = this._uploadCanvasTex(cv, repeat);
    let norm = this.flatNormTex;
    try { norm = this._buildNormalMapFromImg(cv, repeat, 3.2); } catch (e) {}
    this.textures[key] = { diff, norm, rough };
  }

  // Deterministic pseudo-random for rich weathered grime/blood/cracks
  _rand(seed) {
    let s = seed % 2147483647;
    if (s <= 0) s += 2147483646;
    return () => { s = (s * 16807) % 2147483647; return (s - 1) / 2147483646; };
  }

  // Rich procedural PBR textures for the 5 Forgotten Places levels!
  _buildProceduralTextures() {
    // 1. Hospital Wall — peeling sage-green ceramic tiles, grout grime, blood streaks
    this._regProcTex('wall_hospital', 256, 0.42, true, (ctx, S) => {
      const r = this._rand(101);
      ctx.fillStyle = '#3f4b46'; ctx.fillRect(0, 0, S, S);
      // Lower tiled half (darker institutional green)
      ctx.fillStyle = '#2d3a36'; ctx.fillRect(0, S * 0.48, S, S * 0.52);
      // Trim strip
      ctx.fillStyle = '#1b2321'; ctx.fillRect(0, S * 0.46, S, 10);
      // Grout lines
      ctx.strokeStyle = 'rgba(10,14,12,0.75)'; ctx.lineWidth = 2;
      for (let y = S * 0.48; y < S; y += 32) { ctx.beginPath(); ctx.moveTo(0, y); ctx.lineTo(S, y); ctx.stroke(); }
      for (let x = 0; x < S; x += 32) { ctx.beginPath(); ctx.moveTo(x, S * 0.48); ctx.lineTo(x, S); ctx.stroke(); }
      // Grime patches
      for (let i = 0; i < 65; i++) {
        ctx.fillStyle = `rgba(18,22,16,${0.08 + r() * 0.22})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 6 + r() * 28, 0, Math.PI * 2); ctx.fill();
      }
      // Subtle smeared blood drips on lower wall
      for (let i = 0; i < 6; i++) {
        const bx = 20 + r() * (S - 40), by = S * 0.35 + r() * 90;
        ctx.fillStyle = `rgba(92,8,8,${0.45 + r() * 0.3})`;
        ctx.beginPath(); ctx.arc(bx, by, 5 + r() * 14, 0, Math.PI * 2); ctx.fill();
        ctx.fillRect(bx - 2, by, 3 + r() * 3, 25 + r() * 65);
      }
      // Cracks
      ctx.strokeStyle = 'rgba(12,12,12,0.6)'; ctx.lineWidth = 1.5;
      for (let i = 0; i < 5; i++) {
        let cx = r() * S, cy = r() * S;
        ctx.beginPath(); ctx.moveTo(cx, cy);
        for (let k = 0; k < 5; k++) { cx += (r() - 0.5) * 32; cy += r() * 24; ctx.lineTo(cx, cy); }
        ctx.stroke();
      }
    });

    // 2. Hospital Floor — wet dirty institutional checkerboard with specular blood smears
    this._regProcTex('floor_hospital', 256, 0.24, true, (ctx, S) => {
      const r = this._rand(202);
      const t = 32;
      for (let y = 0; y < S; y += t) {
        for (let x = 0; x < S; x += t) {
          const alt = ((x / t) + (y / t)) % 2 === 0;
          ctx.fillStyle = alt ? '#4a504e' : '#262b2a';
          ctx.fillRect(x, y, t, t);
          ctx.strokeStyle = 'rgba(12,14,14,0.55)';
          ctx.strokeRect(x + 0.5, y + 0.5, t - 1, t - 1);
        }
      }
      for (let i = 0; i < 45; i++) {
        ctx.fillStyle = `rgba(14,16,14,${0.12 + r() * 0.24})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 8 + r() * 30, 0, Math.PI * 2); ctx.fill();
      }
      // Wet puddle sheen
      ctx.fillStyle = 'rgba(90,110,120,0.16)';
      ctx.beginPath(); ctx.ellipse(S * 0.4, S * 0.65, 52, 26, 0.2, 0, Math.PI * 2); ctx.fill();
      // Blood drag smear
      ctx.fillStyle = 'rgba(78,6,6,0.48)';
      ctx.beginPath(); ctx.ellipse(S * 0.62, S * 0.3, 38, 12, -0.4, 0, Math.PI * 2); ctx.fill();
    });

    // 3. Hospital Ceiling — stained acoustic drop-ceiling panels
    this._regProcTex('ceiling_hospital', 256, 0.88, true, (ctx, S) => {
      const r = this._rand(303);
      ctx.fillStyle = '#2a2e2c'; ctx.fillRect(0, 0, S, S);
      ctx.strokeStyle = '#141716'; ctx.lineWidth = 4;
      for (let i = 0; i <= S; i += 64) {
        ctx.beginPath(); ctx.moveTo(i, 0); ctx.lineTo(i, S); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(0, i); ctx.lineTo(S, i); ctx.stroke();
      }
      for (let i = 0; i < 90; i++) {
        ctx.fillStyle = `rgba(18,16,12,${0.08 + r() * 0.2})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 4 + r() * 18, 0, Math.PI * 2); ctx.fill();
      }
    });

    // 4. Bunker Wall — heavy riveted concrete/steel plates + yellow/black hazard stripe
    this._regProcTex('wall_bunker', 256, 0.38, true, (ctx, S) => {
      const r = this._rand(404);
      ctx.fillStyle = '#31363a'; ctx.fillRect(0, 0, S, S);
      ctx.strokeStyle = '#1a1d20'; ctx.lineWidth = 5;
      ctx.strokeRect(4, 4, S / 2 - 8, S - 8);
      ctx.strokeRect(S / 2 + 4, 4, S / 2 - 8, S - 8);
      // Rivets
      ctx.fillStyle = '#181a1d';
      for (let y = 16; y < S; y += 28) {
        [14, S / 2 - 14, S / 2 + 14, S - 14].forEach(x => { ctx.beginPath(); ctx.arc(x, y, 3, 0, Math.PI * 2); ctx.fill(); });
      }
      // Hazard stripe band
      ctx.save(); ctx.beginPath(); ctx.rect(0, S * 0.72, S, 26); ctx.clip();
      ctx.fillStyle = '#a17b12'; ctx.fillRect(0, S * 0.72, S, 26);
      ctx.fillStyle = '#141517';
      for (let x = -40; x < S + 40; x += 28) {
        ctx.beginPath(); ctx.moveTo(x, S * 0.72); ctx.lineTo(x + 14, S * 0.72); ctx.lineTo(x - 6, S * 0.72 + 26); ctx.lineTo(x - 20, S * 0.72 + 26); ctx.fill();
      }
      ctx.restore();
      // Rust streaks
      for (let i = 0; i < 18; i++) {
        const rx = r() * S;
        ctx.fillStyle = `rgba(92,42,16,${0.18 + r() * 0.25})`;
        ctx.fillRect(rx, r() * S * 0.5, 4 + r() * 8, 35 + r() * 90);
      }
    });

    // 5. Bunker Floor — industrial steel diamond plate / wet concrete
    this._regProcTex('floor_bunker', 256, 0.28, true, (ctx, S) => {
      const r = this._rand(505);
      ctx.fillStyle = '#25292d'; ctx.fillRect(0, 0, S, S);
      ctx.fillStyle = '#363c42';
      for (let y = 8; y < S; y += 16) {
        for (let x = 8; x < S; x += 16) {
          ctx.fillRect(x - 3, y - 1, 6, 2);
        }
      }
      for (let i = 0; i < 35; i++) {
        ctx.fillStyle = `rgba(12,14,16,${0.15 + r() * 0.25})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 8 + r() * 26, 0, Math.PI * 2); ctx.fill();
      }
      ctx.fillStyle = 'rgba(110,125,135,0.14)';
      ctx.fillRect(0, 0, S, 6);
    });

    // 6. Prison Wall — damp grey cinderblock with rust & scratch marks
    this._regProcTex('wall_prison', 256, 0.68, true, (ctx, S) => {
      const r = this._rand(606);
      ctx.fillStyle = '#393d40'; ctx.fillRect(0, 0, S, S);
      for (let row = 0; row < 8; row++) {
        const y = row * 32;
        const off = (row % 2) * 32;
        for (let x = -32; x < S + 32; x += 64) {
          const v = 50 + Math.floor(r() * 18);
          ctx.fillStyle = `rgb(${v},${v + 2},${v + 3})`;
          ctx.fillRect(x + off + 2, y + 2, 60, 28);
        }
      }
      for (let i = 0; i < 40; i++) {
        ctx.fillStyle = `rgba(20,16,12,${0.1 + r() * 0.22})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 6 + r() * 20, 0, Math.PI * 2); ctx.fill();
      }
      // Scratches ("tally marks")
      ctx.strokeStyle = 'rgba(200,190,175,0.28)'; ctx.lineWidth = 1.5;
      for (let i = 0; i < 5; i++) {
        ctx.beginPath(); ctx.moveTo(40 + i * 7, 110); ctx.lineTo(39 + i * 7, 138); ctx.stroke();
      }
    });

    // 7. Forest Bark — deep dark pine trunk furrows
    this._regProcTex('wall_forest_bark', 256, 0.88, true, (ctx, S) => {
      const r = this._rand(707);
      ctx.fillStyle = '#241c16'; ctx.fillRect(0, 0, S, S);
      for (let i = 0; i < 120; i++) {
        ctx.fillStyle = r() < 0.5 ? `rgba(12,8,6,${0.4 + r() * 0.4})` : `rgba(54,40,28,${0.25 + r() * 0.35})`;
        ctx.fillRect(r() * S, r() * S, 3 + r() * 7, 25 + r() * 75);
      }
      // Moss streaks
      for (let i = 0; i < 12; i++) {
        ctx.fillStyle = `rgba(28,44,24,${0.25 + r() * 0.25})`;
        ctx.beginPath(); ctx.ellipse(r() * S, r() * S, 8 + r() * 14, 18 + r() * 28, 0, 0, Math.PI * 2); ctx.fill();
      }
    });

    // 8. Forest Floor — wet dark mud, fallen needles, puddles & moss
    this._regProcTex('floor_forest', 256, 0.55, true, (ctx, S) => {
      const r = this._rand(808);
      ctx.fillStyle = '#1b1d16'; ctx.fillRect(0, 0, S, S);
      for (let i = 0; i < 160; i++) {
        const pick = r();
        ctx.fillStyle = pick < 0.4 ? 'rgba(34,26,18,0.45)' : (pick < 0.78 ? 'rgba(26,38,20,0.42)' : 'rgba(65,78,86,0.16)');
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 3 + r() * 20, 0, Math.PI * 2); ctx.fill();
      }
      ctx.strokeStyle = 'rgba(72,56,34,0.38)'; ctx.lineWidth = 1.2;
      for (let i = 0; i < 90; i++) {
        const px = r() * S, py = r() * S, ang = r() * Math.PI * 2;
        ctx.beginPath(); ctx.moveTo(px, py); ctx.lineTo(px + Math.cos(ang) * 14, py + Math.sin(ang) * 14); ctx.stroke();
      }
    });

    // 9. Creepy Wall Blood Writing ("DON'T TURN BACK" / "HELP ME")
    this._regProcTex('blood_writing', 256, 0.35, false, (ctx, S) => {
      ctx.clearRect(0, 0, S, S);
      ctx.fillStyle = 'rgba(38,44,41,0.92)'; ctx.fillRect(0, 0, S, S);
      ctx.fillStyle = 'rgba(135,10,10,0.92)';
      ctx.font = 'bold 34px Georgia, serif';
      ctx.textAlign = 'center';
      ctx.fillText("DON'T", S / 2, 78);
      ctx.fillText('LOOK', S / 2, 128);
      ctx.fillText('BACK', S / 2, 178);
      // Drips
      const r = this._rand(909);
      for (let i = 0; i < 18; i++) {
        ctx.fillRect(35 + r() * (S - 70), 75 + r() * 110, 2 + r() * 3, 18 + r() * 55);
      }
    });

    // 10. Steel Hazard / Elevator Door
    this._regProcTex('hazard_door', 256, 0.28, false, (ctx, S) => {
      ctx.fillStyle = '#363b40'; ctx.fillRect(0, 0, S, S);
      ctx.strokeStyle = '#15181b'; ctx.lineWidth = 8;
      ctx.strokeRect(6, 6, S - 12, S - 12);
      ctx.beginPath(); ctx.moveTo(S / 2, 0); ctx.lineTo(S / 2, S); ctx.stroke();
      // Small dirty window
      ctx.fillStyle = '#0e1417'; ctx.fillRect(S / 2 - 42, 42, 34, 60); ctx.fillRect(S / 2 + 8, 42, 34, 60);
      // Blood handprint smear
      ctx.fillStyle = 'rgba(128,10,10,0.72)';
      ctx.beginPath(); ctx.arc(S * 0.34, S * 0.56, 16, 0, Math.PI * 2); ctx.fill();
      ctx.fillRect(S * 0.34 - 12, S * 0.56, 6, 48);
      ctx.fillRect(S * 0.34, S * 0.58, 4, 38);
      ctx.fillRect(S * 0.34 + 9, S * 0.55, 5, 52);
    });

    // 11. Haunted Mirror Glass
    this._regProcTex('mirror_glass', 256, 0.08, false, (ctx, S) => {
      const g = ctx.createLinearGradient(0, 0, S, S);
      g.addColorStop(0, '#4d5d66'); g.addColorStop(0.5, '#1e282f'); g.addColorStop(1, '#3e4e57');
      ctx.fillStyle = g; ctx.fillRect(0, 0, S, S);
      ctx.strokeStyle = '#241a12'; ctx.lineWidth = 14; ctx.strokeRect(7, 7, S - 14, S - 14);
      // Diagonal crack
      ctx.strokeStyle = 'rgba(200,220,235,0.45)'; ctx.lineWidth = 1.8;
      ctx.beginPath(); ctx.moveTo(45, 25); ctx.lineTo(118, 122); ctx.lineTo(205, 160); ctx.stroke();
      ctx.beginPath(); ctx.moveTo(118, 122); ctx.lineTo(75, 210); ctx.stroke();
    });

    // 12. Prison Steel Bars (semi-transparent look rendered via dark contrast)
    this._regProcTex('iron_bars', 256, 0.30, true, (ctx, S) => {
      ctx.fillStyle = '#0c0e10'; ctx.fillRect(0, 0, S, S);
      ctx.fillStyle = '#43494f';
      for (let x = 14; x < S; x += 32) ctx.fillRect(x, 0, 8, S);
      ctx.fillRect(0, 48, S, 10); ctx.fillRect(0, S - 64, S, 10);
    });

    // 13. Poolrooms Crisp White Glazed Ceramic Tiles (512x512 photoreal liminal look!)
    this._regProcTex('pool_tile', 512, 0.14, true, (ctx, S) => {
      const r = this._rand(1313);
      ctx.fillStyle = '#dde5e8'; ctx.fillRect(0, 0, S, S);
      const t = 32;
      for (let y = 0; y < S; y += t) {
        for (let x = 0; x < S; x += t) {
          const v = 216 + Math.floor(r() * 20);
          ctx.fillStyle = `rgb(${v - 4},${v + 2},${v + 5})`;
          ctx.fillRect(x + 2, y + 2, t - 3, t - 3);
        }
      }
      // Sharp dark wet grout lines
      ctx.strokeStyle = 'rgba(42,58,64,0.85)'; ctx.lineWidth = 2.5;
      for (let i = 0; i <= S; i += t) {
        ctx.beginPath(); ctx.moveTo(i, 0); ctx.lineTo(i, S); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(0, i); ctx.lineTo(S, i); ctx.stroke();
      }
      // Subtle damp vertical mineral streaks
      for (let i = 0; i < 24; i++) {
        ctx.fillStyle = `rgba(92,126,136,${0.06 + r() * 0.10})`;
        ctx.fillRect(r() * S, r() * S * 0.5, 4 + r() * 14, 40 + r() * 120);
      }
    });

    // 14. Poolrooms Submerged Turquoise Floor Tiles (512x512)
    this._regProcTex('pool_floor', 512, 0.10, true, (ctx, S) => {
      const r = this._rand(1414);
      ctx.fillStyle = '#7ec4ce'; ctx.fillRect(0, 0, S, S);
      const t = 32;
      for (let y = 0; y < S; y += t) {
        for (let x = 0; x < S; x += t) {
          const g = 185 + Math.floor(r() * 28);
          ctx.fillStyle = `rgb(${Math.floor(g * 0.62)},${g},${Math.floor(g * 1.06)})`;
          ctx.fillRect(x + 2, y + 2, t - 3, t - 3);
        }
      }
      ctx.strokeStyle = 'rgba(22,62,74,0.85)'; ctx.lineWidth = 2.5;
      for (let i = 0; i <= S; i += t) {
        ctx.beginPath(); ctx.moveTo(i, 0); ctx.lineTo(i, S); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(0, i); ctx.lineTo(S, i); ctx.stroke();
      }
    });

    // 15. Backrooms Level 0 Damp Mustard-Yellow Wallpaper (512x512!)
    this._regProcTex('backrooms_wall', 512, 0.72, true, (ctx, S) => {
      const r = this._rand(1515);
      ctx.fillStyle = '#a89a4d'; ctx.fillRect(0, 0, S, S);
      // Iconic subtle repeating vertical diamond/arrow motif
      ctx.strokeStyle = 'rgba(116,102,42,0.52)'; ctx.lineWidth = 2;
      for (let y = 0; y < S; y += 64) {
        for (let x = 0; x < S; x += 64) {
          ctx.beginPath();
          ctx.moveTo(x + 32, y + 8); ctx.lineTo(x + 48, y + 32);
          ctx.lineTo(x + 32, y + 56); ctx.lineTo(x + 16, y + 32); ctx.closePath(); ctx.stroke();
          ctx.fillStyle = 'rgba(128,112,48,0.28)';
          ctx.fillRect(x + 30, y + 22, 4, 20);
        }
      }
      // Subtle vertical seam shading & damp lower grime
      const grad = ctx.createLinearGradient(0, S * 0.65, 0, S);
      grad.addColorStop(0, 'rgba(0,0,0,0)'); grad.addColorStop(1, 'rgba(42,36,14,0.55)');
      ctx.fillStyle = grad; ctx.fillRect(0, S * 0.65, S, S * 0.35);
      ctx.fillStyle = '#38311b'; ctx.fillRect(0, S - 22, S, 22); // dark baseboard
      for (let i = 0; i < 40; i++) {
        ctx.fillStyle = `rgba(62,54,22,${0.08 + r() * 0.14})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 10 + r() * 35, 0, Math.PI * 2); ctx.fill();
      }
    });

    // 16. Backrooms Soggy Speckled Mustard Carpet (512x512)
    this._regProcTex('backrooms_carpet', 512, 0.90, true, (ctx, S) => {
      const r = this._rand(1616);
      ctx.fillStyle = '#7e703a'; ctx.fillRect(0, 0, S, S);
      for (let i = 0; i < 900; i++) {
        const pick = r();
        ctx.fillStyle = pick < 0.45 ? 'rgba(92,80,38,0.45)' : (pick < 0.85 ? 'rgba(154,138,76,0.35)' : 'rgba(54,46,20,0.45)');
        ctx.fillRect(r() * S, r() * S, 3 + r() * 8, 3 + r() * 8);
      }
      for (let i = 0; i < 14; i++) {
        ctx.fillStyle = `rgba(48,40,16,${0.12 + r() * 0.18})`;
        ctx.beginPath(); ctx.ellipse(r() * S, r() * S, 18 + r() * 44, 14 + r() * 36, r(), 0, Math.PI * 2); ctx.fill();
      }
    });

    // 17. Backrooms Stained Acoustic Drop Ceiling (512x512)
    this._regProcTex('backrooms_ceil', 512, 0.86, true, (ctx, S) => {
      const r = this._rand(1717);
      ctx.fillStyle = '#8b8252'; ctx.fillRect(0, 0, S, S);
      ctx.strokeStyle = '#403a24'; ctx.lineWidth = 6;
      for (let i = 0; i <= S; i += 128) {
        ctx.beginPath(); ctx.moveTo(i, 0); ctx.lineTo(i, S); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(0, i); ctx.lineTo(S, i); ctx.stroke();
      }
      for (let i = 0; i < 160; i++) {
        ctx.fillStyle = `rgba(60,52,26,${0.08 + r() * 0.18})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 5 + r() * 20, 0, Math.PI * 2); ctx.fill();
      }
    });

    // 18. Granny RTX Gritty Peeling Blue-Grey Plaster Wall (512x512!)
    this._regProcTex('granny_plaster', 512, 0.62, true, (ctx, S) => {
      const r = this._rand(1818);
      ctx.fillStyle = '#53626a'; ctx.fillRect(0, 0, S, S);
      for (let i = 0; i < 95; i++) {
        ctx.fillStyle = r() < 0.55 ? `rgba(54,60,62,${0.25 + r() * 0.3})` : `rgba(116,126,128,${0.18 + r() * 0.25})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 10 + r() * 38, 0, Math.PI * 2); ctx.fill();
      }
      // Peeling plaster revealing brown concrete beneath
      for (let i = 0; i < 12; i++) {
        ctx.fillStyle = `rgba(62,52,42,${0.72 + r() * 0.2})`;
        ctx.beginPath(); ctx.ellipse(r() * S, r() * S, 12 + r() * 26, 10 + r() * 30, r(), 0, Math.PI * 2); ctx.fill();
      }
      for (let i = 0; i < 20; i++) {
        ctx.fillStyle = 'rgba(24,22,18,0.28)';
        ctx.fillRect(r() * S, r() * S * 0.4, 3 + r() * 10, 40 + r() * 140);
      }
    });

    // 19. Granny RTX Glossy Wet Worn Dark Wood Floorboards (512x512!)
    this._regProcTex('granny_wood', 512, 0.18, true, (ctx, S) => {
      const r = this._rand(1919);
      ctx.fillStyle = '#2d2219'; ctx.fillRect(0, 0, S, S);
      for (let x = 0; x < S; x += 64) {
        const shade = 36 + Math.floor(r() * 22);
        ctx.fillStyle = `rgb(${shade + 14},${shade + 4},${shade - 4})`;
        ctx.fillRect(x + 2, 0, 60, S);
        // Wood grain streaks
        for (let i = 0; i < 18; i++) {
          ctx.fillStyle = `rgba(18,12,8,${0.16 + r() * 0.24})`;
          ctx.fillRect(x + 4 + r() * 54, 0, 2 + r() * 3, S);
        }
        ctx.fillStyle = '#120d09'; ctx.fillRect(x, 0, 3, S);
      }
      // Subtle glossy wet patches
      for (let i = 0; i < 8; i++) {
        ctx.fillStyle = 'rgba(130,145,155,0.11)';
        ctx.beginPath(); ctx.ellipse(r() * S, r() * S, 24 + r() * 48, 45 + r() * 70, 0, 0, Math.PI * 2); ctx.fill();
      }
    });

    // 20. Deep Ocean Abyss Floor
    this._regProcTex('ocean_floor', 256, 0.65, true, (ctx, S) => {
      const r = this._rand(2020);
      ctx.fillStyle = '#08121a'; ctx.fillRect(0, 0, S, S);
      for (let i = 0; i < 120; i++) {
        ctx.fillStyle = `rgba(12,32,44,${0.25 + r() * 0.3})`;
        ctx.beginPath(); ctx.arc(r() * S, r() * S, 6 + r() * 24, 0, Math.PI * 2); ctx.fill();
      }
    });

    // 21. Uncanny Liminal Poolrooms Rainbow Arch Wall Mural
    this._regProcTex('rainbow_tile', 256, 0.18, false, (ctx, S) => {
      ctx.fillStyle = '#dce6ea'; ctx.fillRect(0, 0, S, S);
      const cols = ['#e53935', '#fb8c00', '#fdd835', '#43a047', '#1e88e5', '#8e24aa'];
      cols.forEach((c, idx) => {
        ctx.strokeStyle = c; ctx.lineWidth = 14;
        ctx.beginPath(); ctx.arc(S / 2, S * 0.92, 118 - idx * 14, Math.PI, 0); ctx.stroke();
      });
      ctx.strokeStyle = 'rgba(40,56,62,0.45)'; ctx.lineWidth = 1.5;
      for (let i = 0; i <= S; i += 16) {
        ctx.beginPath(); ctx.moveTo(i, 0); ctx.lineTo(i, S); ctx.stroke();
        ctx.beginPath(); ctx.moveTo(0, i); ctx.lineTo(S, i); ctx.stroke();
      }
    });

    // 22. USA / Mall Haunted House TICKETS Marquee Sign (512x512)
    this._regProcTex('scare_ticket_sign', 512, 0.25, false, (ctx, S) => {
      ctx.fillStyle = '#140608'; ctx.fillRect(0, 0, S, S);
      // Red/gold marquee border + bulbs
      ctx.strokeStyle = '#dc2626'; ctx.lineWidth = 14;
      ctx.strokeRect(16, 16, S - 32, S - 32);
      ctx.strokeStyle = '#fbbf24'; ctx.lineWidth = 4;
      ctx.strokeRect(32, 32, S - 64, S - 64);
      for (let i = 44; i <= S - 44; i += 44) {
        [[i, 24], [i, S - 24], [24, i], [S - 24, i]].forEach(([bx, by]) => {
          ctx.fillStyle = '#fde68a';
          ctx.beginPath(); ctx.arc(bx, by, 6, 0, Math.PI * 2); ctx.fill();
        });
      }
      ctx.textAlign = 'center';
      ctx.fillStyle = '#ef4444'; ctx.font = 'bold 68px sans-serif';
      ctx.fillText('TICKETS', S / 2, 165);
      ctx.fillStyle = '#fbbf24'; ctx.font = 'bold 42px sans-serif';
      ctx.fillText('SCARE HOUSE', S / 2, 245);
      ctx.fillStyle = '#f8fafc'; ctx.font = 'bold 30px sans-serif';
      ctx.fillText('ENTER IF YOU DARE', S / 2, 325);
      ctx.fillStyle = '#f87171'; ctx.font = 'bold 36px sans-serif';
      ctx.fillText('★ ADMIT ONE ★', S / 2, 405);
      // Gritty blood drip at bottom
      ctx.fillStyle = 'rgba(165, 10, 14, 0.72)';
      [90, 165, 290, 410].forEach((dx, idx) => {
        ctx.fillRect(dx, 32, 8 + idx * 2, 42 + (idx % 2) * 34);
      });
    });

    // 23. Pitch-Black Attraction Plywood Wall w/ Organic Blood Splatters & Scratches
    this._regProcTex('scare_black_wall', 512, 0.72, true, (ctx, S) => {
      const r = this._rand(2323);
      ctx.fillStyle = '#0e0c0d'; ctx.fillRect(0, 0, S, S);
      // Vertical plywood panel seams + subtle grain
      ctx.strokeStyle = '#050405'; ctx.lineWidth = 6;
      for (let x = 0; x <= S; x += 128) {
        ctx.beginPath(); ctx.moveTo(x, 0); ctx.lineTo(x, S); ctx.stroke();
      }
      for (let i = 0; i < 85; i++) {
        ctx.fillStyle = `rgba(${22 + Math.floor(r() * 20)},${18 + Math.floor(r() * 16)},${20 + Math.floor(r() * 18)},0.28)`;
        ctx.fillRect(r() * S, r() * S, 16 + r() * 68, 12 + r() * 96);
      }
      // Subtle scratched plywood gouges
      ctx.strokeStyle = 'rgba(92, 74, 66, 0.28)'; ctx.lineWidth = 1.6;
      for (let i = 0; i < 12; i++) {
        const sx = r() * S, sy = r() * S * 0.72;
        for (let k = 0; k < 3; k++) {
          ctx.beginPath(); ctx.moveTo(sx + k * 6, sy); ctx.lineTo(sx + k * 6 - 10 + r() * 4, sy + 52 + r() * 54); ctx.stroke();
        }
      }
      // Organic dried dark-crimson blood splatters + irregular fine drips
      for (let i = 0; i < 5; i++) {
        const hx = 48 + r() * (S - 96), hy = 90 + r() * (S - 210);
        for (let d = 0; d < 18; d++) {
          const ang = r() * Math.PI * 2, dist = r() * 34;
          ctx.fillStyle = `rgba(${78 + Math.floor(r() * 48)},${4 + Math.floor(r() * 8)},${6 + Math.floor(r() * 8)},${0.45 + r() * 0.42})`;
          ctx.beginPath(); ctx.ellipse(hx + Math.cos(ang) * dist, hy + Math.sin(ang) * dist, 2 + r() * 12, 2 + r() * 10, r(), 0, Math.PI * 2); ctx.fill();
        }
        for (let s = 0; s < 4; s++) {
          const dx = hx - 16 + r() * 32;
          ctx.fillStyle = `rgba(92,6,8,${0.48 + r() * 0.32})`;
          ctx.fillRect(dx, hy + 4, 1.5 + r() * 2.5, 28 + r() * 72);
        }
      }
      // Gritty weathered baseboard
      ctx.fillStyle = '#240709'; ctx.fillRect(0, S - 24, S, 24);
    });

    // 24. Heavy Pitch-Black Vinyl Strip Curtain w/ Subtle Wet Sheen
    this._regProcTex('scare_curtain', 256, 0.36, false, (ctx, S) => {
      ctx.fillStyle = '#040405'; ctx.fillRect(0, 0, S, S);
      for (let x = 0; x < S; x += 22) {
        ctx.fillStyle = x % 44 === 0 ? '#0c0a0c' : '#080708';
        ctx.fillRect(x + 2, 0, 18, S);
        ctx.fillStyle = 'rgba(255,255,255,0.03)';
        ctx.fillRect(x + 4, 0, 3, S);
        ctx.fillStyle = 'rgba(72,8,12,0.16)';
        ctx.fillRect(x + 3, S * 0.58, 16, S * 0.42);
      }
      // Top industrial steel curtain rail + rivets
      ctx.fillStyle = '#2f3136'; ctx.fillRect(0, 0, S, 18);
      ctx.fillStyle = '#52525b';
      for (let rx = 12; rx < S; rx += 28) ctx.fillRect(rx, 6, 4, 4);
    });

    // 25. Scuffed Attraction Walkway Floor w/ Subtle Hazard Arrows
    this._regProcTex('scare_floor', 512, 0.56, true, (ctx, S) => {
      const r = this._rand(2525);
      ctx.fillStyle = '#18181b'; ctx.fillRect(0, 0, S, S);
      for (let i = 0; i < 420; i++) {
        const g = 18 + Math.floor(r() * 26);
        ctx.fillStyle = `rgba(${g},${g},${g + 2},0.35)`;
        ctx.fillRect(r() * S, r() * S, 6 + r() * 22, 6 + r() * 22);
      }
      // Subtle floor tape borders
      ctx.fillStyle = 'rgba(180, 32, 32, 0.28)';
      ctx.fillRect(0, 0, 18, S); ctx.fillRect(S - 18, 0, 18, S);
      // Wet dark spots
      for (let i = 0; i < 12; i++) {
        ctx.fillStyle = 'rgba(92, 8, 12, 0.28)';
        ctx.beginPath(); ctx.ellipse(r() * S, r() * S, 14 + r() * 34, 18 + r() * 36, r(), 0, Math.PI * 2); ctx.fill();
      }
    });

    // 26. Neon Scare Zone Warning Sign ("DON'T STOP • RUN")
    this._regProcTex('scare_neon_sign', 256, 0.20, false, (ctx, S) => {
      ctx.fillStyle = '#090507'; ctx.fillRect(0, 0, S, S);
      ctx.strokeStyle = '#ef4444'; ctx.lineWidth = 10;
      ctx.strokeRect(10, 10, S - 20, S - 20);
      ctx.textAlign = 'center';
      ctx.fillStyle = '#ff3b3b'; ctx.font = 'bold 46px sans-serif';
      ctx.fillText('RUN!', S / 2, 105);
      ctx.fillStyle = '#fbbf24'; ctx.font = 'bold 28px sans-serif';
      ctx.fillText('NO TURNING', S / 2, 165);
      ctx.fillText('BACK →', S / 2, 205);
    });

    // 27. Glowing Green EXIT Sign
    this._regProcTex('scare_exit_sign', 256, 0.18, false, (ctx, S) => {
      ctx.fillStyle = '#05150c'; ctx.fillRect(0, 0, S, S);
      ctx.strokeStyle = '#22c55e'; ctx.lineWidth = 12;
      ctx.strokeRect(14, 28, S - 28, S - 56);
      ctx.textAlign = 'center';
      ctx.fillStyle = '#4ade80'; ctx.font = 'bold 74px sans-serif';
      ctx.fillText('EXIT', S / 2, 155);
    });
  }

  _preloadTextures() {
    const list = {
      wall_mansion:    ['assets/images/textures/wall_mansion.jpg', true, 0.70],
      floor_wood:      ['assets/images/textures/floor_wood.jpg', true, 0.56],
      wall_stone:      ['assets/images/textures/wall_stone.jpg', true, 0.78],
      ground_grave:    ['assets/images/textures/ground_grave.jpg', true, 0.80],
      ceiling_dark:    ['assets/images/textures/ceiling_dark.jpg', true, 0.90],
      door_horror:     ['assets/images/textures/door_horror.jpg', false, 0.65],
      painting_cursed: ['assets/images/textures/painting_cursed.jpg', false, 0.42],
      wall_nursery:    ['assets/images/textures/wall_nursery.jpg', true, 0.74],
      floor_attic:     ['assets/images/textures/floor_attic.jpg', true, 0.64],
      wall_sewer:      ['assets/images/textures/wall_sewer.jpg', true, 0.28],
      floor_sewer:     ['assets/images/textures/floor_sewer.jpg', true, 0.20],
      wall_chapel:     ['assets/images/textures/wall_chapel.jpg', true, 0.72],
      floor_chapel:    ['assets/images/textures/floor_chapel.jpg', true, 0.28],
      stained_glass:   ['assets/images/textures/stained_glass.jpg', false, 0.18],
      wall_slaughter:  ['assets/images/textures/wall_slaughter.jpg', true, 0.30],
      floor_slaughter: ['assets/images/textures/floor_slaughter.jpg', true, 0.22],
      wall_suburban:   ['assets/images/textures/wall_suburban.jpg', true, 0.66],
      urban_asphalt:   ['assets/images/textures/urban_asphalt.jpg', true, 0.42],
      urban_concrete:  ['assets/images/textures/urban_concrete.jpg', true, 0.78],
      museum_marble:   ['assets/images/textures/museum_marble.jpg', true, 0.16],
      museum_wall:     ['assets/images/textures/museum_wall.jpg', true, 0.58],
      vice_road:       ['assets/images/textures/vice_road.jpg', true, 0.18],
      vice_hotel:      ['assets/images/textures/vice_hotel.jpg', true, 0.42],
      nb_pale:         ['assets/images/nextbots/pale.png', false, 0.5, true],
      nb_red:          ['assets/images/nextbots/red.png', false, 0.5, true],
      nb_blue:         ['assets/images/nextbots/blue.png', false, 0.5, true],
      nb_yellow:       ['assets/images/nextbots/yellow.png', false, 0.5, true],
      nb_gold:         ['assets/images/nextbots/gold.png', false, 0.5, true],
      ex_pharaoh:      ['assets/images/nextbots/pharaoh.png', false, 0.5, true],
      ex_knight:       ['assets/images/nextbots/knight.png', false, 0.5, true],
      ex_statue:       ['assets/images/nextbots/statue.png', false, 0.5, true],
      vice_slasher:    ['assets/images/nextbots/vice_slasher.png', false, 0.5, true]
    };

    for (const [key, [url, repeat, rough, isSprite]] of Object.entries(list)) {
      this.textures[key] = { diff: this.whiteTex, norm: this.flatNormTex, rough };
      const img = new Image();
      img.onload = () => {
        const gl = this.gl;
        if (!gl) return;
        const dt = gl.createTexture();
        gl.bindTexture(gl.TEXTURE_2D, dt);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, img);
        if (this.isWebGL2 && !isSprite) {
          gl.generateMipmap(gl.TEXTURE_2D);
          gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
          gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE);
          gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE);
        } else {
          gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
          gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
          gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
        }
        gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
        let nt = this.flatNormTex;
        if (!isSprite) {
          try { nt = this._buildNormalMapFromImg(img, repeat); } catch (e) {}
        }
        this.textures[key] = { diff: dt, norm: nt, rough, loaded: true };
      };
      img.src = url;
    }
  }

  uploadMesh(floatArr) {
    const gl = this.gl;
    const data = floatArr instanceof Float32Array ? floatArr : new Float32Array(floatArr);
    const buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, data, gl.STATIC_DRAW);
    return { buf, count: data.length / 12 };
  }

  resize(w, h) {
    const scale = this.quality === 'LOW' ? 0.62 : (this.quality === 'MED' ? 0.85 : (this.quality === 'ULTRA' ? Math.min(window.devicePixelRatio || 1, 2.0) : Math.min(window.devicePixelRatio || 1, 1.45)));
    const cw = Math.max(320, Math.floor(w * scale));
    const ch = Math.max(240, Math.floor(h * scale));
    if (this.canvas.width !== cw || this.canvas.height !== ch) {
      this.canvas.width = cw; this.canvas.height = ch;
    }
    if (this.gl) this.gl.viewport(0, 0, this.canvas.width, this.canvas.height);
  }

  initAtmosphere(isRain = false) {
    this.hasRain = isRain;
    this.atmoMotes = [];
    const count = this.quality === 'LOW' ? 35 : (this.quality === 'ULTRA' ? 160 : (isRain ? 130 : 70));
    for (let i = 0; i < count; i++) {
      this.atmoMotes.push({
        ox: (Math.random() - 0.5) * 18,
        oy: Math.random() * 6.5,
        oz: (Math.random() - 0.5) * 18,
        sp: isRain ? (11 + Math.random() * 6) : (0.12 + Math.random() * 0.25),
        ph: Math.random() * Math.PI * 2
      });
    }
  }

  spawnParticles(x, y, z, col, count = 16) {
    for (let i = 0; i < count; i++) {
      this.particles.push({
        x, y, z,
        vx: (Math.random() - 0.5) * 4.2,
        vy: 0.9 + Math.random() * 3.1,
        vz: (Math.random() - 0.5) * 4.2,
        life: 0.4 + Math.random() * 0.35,
        col
      });
    }
  }

  getFloorHeight(x, z, currentY) {
    for (const r of this.ramps) {
      if (x >= r.minX && x <= r.maxX && z >= r.minZ && z <= r.maxZ) {
        const t = Math.max(0, Math.min(1, (z - r.zStart) / (r.zEnd - r.zStart)));
        const ry = r.yStart + t * (r.yEnd - r.yStart);
        if (Math.abs(ry - currentY) < 1.8) return ry;
      }
    }
    let bestY = null, bestDiff = 999;
    for (const f of this.floorZones) {
      if (x >= f.minX && x <= f.maxX && z >= f.minZ && z <= f.maxZ) {
        const diff = Math.abs(f.y - currentY);
        if (diff < 1.5 && diff < bestDiff) {
          bestDiff = diff; bestY = f.y;
        }
      }
    }
    return bestY !== null ? bestY : currentY;
  }

  resolveCollision(x, y, z, radius = 0.42) {
    let nx = x, nz = z;
    // Static walls
    for (const w of this.walls) {
      if (y + 1.55 <= w.minY + 0.1 || y >= w.maxY - 0.12) continue;
      const cx = Math.max(w.minX, Math.min(nx, w.maxX));
      const cz = Math.max(w.minZ, Math.min(nz, w.maxZ));
      const dx = nx - cx, dz = nz - cz;
      const d2 = dx * dx + dz * dz;
      if (d2 < radius * radius) {
        const d = Math.sqrt(d2) || 0.0001;
        nx += (dx / d) * (radius - d);
        nz += (dz / d) * (radius - d);
      }
    }
    // Closed interactive doors block player (open doors let player walk smoothly through!)
    for (const dr of this.doors) {
      if (dr.open || dr.angle > 0.75) continue;
      const w = dr.colBox;
      if (!w || y + 1.55 <= w.minY + 0.1 || y >= w.maxY - 0.12) continue;
      const cx = Math.max(w.minX, Math.min(nx, w.maxX));
      const cz = Math.max(w.minZ, Math.min(nz, w.maxZ));
      const dx = nx - cx, dz = nz - cz;
      const d2 = dx * dx + dz * dz;
      if (d2 < radius * radius) {
        const d = Math.sqrt(d2) || 0.0001;
        nx += (dx / d) * (radius - d);
        nz += (dz / d) * (radius - d);
      }
    }
    return { x: nx, z: nz };
  }

  hasLineOfSight(x0, y0, z0, x1, y1, z1) {
    const steps = 16;
    for (let i = 1; i < steps; i++) {
      const t = i / steps;
      const px = x0 + (x1 - x0) * t, py = y0 + (y1 - y0) * t, pz = z0 + (z1 - z0) * t;
      for (const w of this.walls) {
        if (px >= w.minX && px <= w.maxX && pz >= w.minZ && pz <= w.maxZ && py >= w.minY && py <= w.maxY) return false;
      }
      for (const dr of this.doors) {
        if (dr.open || dr.angle > 0.75) continue;
        const w = dr.colBox;
        if (w && px >= w.minX && px <= w.maxX && pz >= w.minZ && pz <= w.maxZ && py >= w.minY && py <= w.maxY) return false;
      }
    }
    return true;
  }

  // ==================== MAIN 3D PBR RENDER FRAME ====================
  render(state, nowSec, dt) {
    const gl = this.gl;
    if (!gl) return;
    this.resize(this.canvas.clientWidth, this.canvas.clientHeight);
    const aspect = this.canvas.width / Math.max(1, this.canvas.height);

    if (this.lightning > 0) this.lightning = Math.max(0, this.lightning - dt * 2.2);
    if (this.strobeOverride > 0) this.strobeOverride = Math.max(0, this.strobeOverride - dt);
    if (this.mirrorFlash > 0) this.mirrorFlash = Math.max(0, this.mirrorFlash - dt * 1.4);

    // Smoothly animate swinging interactive doors
    for (const dr of this.doors) {
      const target = dr.open ? 1.42 : 0.0;
      dr.angle += (target - dr.angle) * Math.min(1, dt * 6.5);
    }

    gl.clearColor(
      this.fogColor[0] + this.lightning * 0.28,
      this.fogColor[1] + this.lightning * 0.30,
      this.fogColor[2] + this.lightning * 0.36, 1.0
    );
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    gl.useProgram(this.prog);

    const p = state.player;
    const stanceH = p.crawling ? 0.56 : (p.crouching ? 1.05 : 1.66);
    const eyeH = stanceH + (p.jumpY || 0);
    const bobSpeed = p.crawling ? 5.5 : (p.sprinting ? 14.5 : 8.8);
    const bobAmp = p.moving ? (p.sprinting ? 0.068 : (p.crawling ? 0.042 : 0.032)) : 0.011;
    const bob = p.moving ? Math.sin(nowSec * bobSpeed) * bobAmp : Math.sin(nowSec * (p.breathHeld ? 0.6 : 2.1)) * bobAmp;
    const shake = state.camShake || 0;
    const fearShake = (state.danger01 || 0) > 0.5 ? (state.danger01 - 0.5) * 0.10 : 0;
    const totalShake = shake + fearShake;
    const sx = totalShake > 0 ? (Math.random() - 0.5) * totalShake * 0.20 : 0;
    const sy = totalShake > 0 ? (Math.random() - 0.5) * totalShake * 0.16 : 0;

    const lookDir = [
      -Math.sin(p.yaw) * Math.cos(p.pitch),
       Math.sin(p.pitch),
      -Math.cos(p.yaw) * Math.cos(p.pitch)
    ];

    let camX = p.x + sx, camY = p.y + eyeH + bob + sy, camZ = p.z;
    let view, proj;

    if (state.killAnim && state.killAnim.active) {
      const ka = state.killAnim;
      const k = ka.killer;
      camX = p.x + sx; camY = p.y + 1.56 + sy; camZ = p.z;
      const targetX = k.x + Math.sin(nowSec * 45) * 0.04;
      const targetY = k.y + k.data.height * 0.85 + Math.cos(nowSec * 38) * 0.03;
      const targetZ = k.z;
      view = this._mat4LookAt([camX, camY, camZ], [targetX, targetY, targetZ], [0, 1, 0]);
      proj = this._mat4Perspective(((58 - ka.progress * 14) * Math.PI) / 180, aspect, 0.08, 45.0);
    } else if (state.drivingCar) {
      const car = state.drivingCar;
      const fx = -Math.sin(car.yaw), fz = -Math.cos(car.yaw);
      let desiredX = car.x - fx * 6.2;
      let desiredY = car.y + 2.55;
      let desiredZ = car.z - fz * 6.2;
      for (let s = 0.2; s <= 1.01; s += 0.1) {
        const tx = car.x + (desiredX - car.x) * s;
        const tz = car.z + (desiredZ - car.z) * s;
        if (!this.hasLineOfSight(car.x, car.y + 1.2, car.z, tx, desiredY, tz)) {
          const safe = Math.max(0.28, s - 0.15);
          desiredX = car.x + (desiredX - car.x) * safe;
          desiredZ = car.z + (desiredZ - car.z) * safe;
          break;
        }
      }
      camX = desiredX + sx; camY = desiredY + sy; camZ = desiredZ;
      view = this._mat4LookAt([camX, camY, camZ], [car.x + fx * 3.5, car.y + 0.95, car.z + fz * 3.5], [0, 1, 0]);
      proj = this._mat4Perspective((78 * Math.PI) / 180, aspect, 0.15, 130.0);
    } else if (state.cctvView) {
      const cv = state.cctvView;
      camX = cv.x; camY = cv.y; camZ = cv.z;
      const pan = Math.sin(nowSec * 0.55) * 0.22;
      const cyaw = cv.yaw + pan;
      const tx = camX - Math.sin(cyaw) * Math.cos(cv.pitch);
      const ty = camY + Math.sin(cv.pitch);
      const tz = camZ - Math.cos(cyaw) * Math.cos(cv.pitch);
      view = this._mat4LookAt([camX, camY, camZ], [tx, ty, tz], [0, 1, 0]);
      proj = this._mat4Perspective((84 * Math.PI) / 180, aspect, 0.1, 75.0);
    } else if (this.thirdPerson && !p.hiding) {
      // Over-the-shoulder Third-Person Survival Horror Camera (wall-safe pullback!)
      const sideX = Math.cos(p.yaw) * 0.56;
      const sideZ = -Math.sin(p.yaw) * 0.56;
      let desiredX = p.x - lookDir[0] * 2.25 + sideX;
      let desiredY = Math.min(3.15, p.y + eyeH + 0.50 - lookDir[1] * 0.52);
      let desiredZ = p.z - lookDir[2] * 2.25 + sideZ;
      for (let s = 0.1; s <= 1.01; s += 0.08) {
        const tx = p.x + (desiredX - p.x) * s;
        const tz = p.z + (desiredZ - p.z) * s;
        const blocked = this.walls.some(w => tx >= w.minX - 0.35 && tx <= w.maxX + 0.35 && tz >= w.minZ - 0.35 && tz <= w.maxZ + 0.35 && desiredY >= w.minY && desiredY <= w.maxY);
        if (blocked || !this.hasLineOfSight(p.x, p.y + eyeH, p.z, tx, desiredY, tz)) {
          const safe = Math.max(0.22, s - 0.18);
          desiredX = p.x + (desiredX - p.x) * safe;
          desiredZ = p.z + (desiredZ - p.z) * safe;
          break;
        }
      }
      const clamped = this.resolveCollision(desiredX, p.y, desiredZ, 0.38);
      camX = clamped.x + sx; camY = Math.max(p.y + 0.55, desiredY + bob + sy); camZ = clamped.z;
      view = this._mat4LookAt([camX, camY, camZ], [p.x + lookDir[0] * 6.5, p.y + eyeH - 0.1 + lookDir[1] * 6.5, p.z + lookDir[2] * 6.5], [0, 1, 0]);
      proj = this._mat4Perspective((72 * Math.PI) / 180, aspect, 0.08, 64.0);
    } else {
      view = this._mat4LookAt([camX, camY, camZ], [camX + lookDir[0], camY + lookDir[1], camZ + lookDir[2]], [0, 1, 0]);
      const sprintFov = p.sprinting ? 4.5 : (p.breathHeld ? -3.0 : 0);
      proj = this._mat4Perspective(((this.fovDeg + sprintFov) * Math.PI) / 180, aspect, 0.08, 62.0);
    }

    gl.uniformMatrix4fv(this.locs.u_proj, false, proj);
    gl.uniformMatrix4fv(this.locs.u_view, false, view);
    gl.uniform3f(this.locs.u_camPos, camX, camY, camZ);

    // Tactical Flashlight + Strobe + Blackout + Low-battery sputter
    const isBlackout = !!state.blackoutActive;
    const isStrobe = this.strobeOverride > 0 && Math.sin(nowSec * 36) > 0.15;
    let flashPow = (p.flashlightOn && p.battery > 0 && !isBlackout) ? 1.0 : 0.0;
    if (flashPow > 0 && (p.battery < 22 || state.flickerBoost > 0 || isStrobe)) {
      if (Math.sin(nowSec * 47) * Math.cos(nowSec * 29) > (0.44 - (state.flickerBoost || 0) * 0.42)) flashPow *= 0.10;
    }
    const fMult = state.breakerOn === false ? 0.55 : 1.0;
    if (state.drivingCar) {
      const car = state.drivingCar;
      const cfx = -Math.sin(car.yaw), cfz = -Math.cos(car.yaw);
      gl.uniform3f(this.locs.u_flashPos, car.x + cfx * 1.9, car.y + 0.72, car.z + cfz * 1.9);
      gl.uniform3f(this.locs.u_flashDir, cfx, -0.08, cfz);
      gl.uniform1f(this.locs.u_flashOn, 2.15);
    } else {
      gl.uniform3f(this.locs.u_flashPos, p.x, p.y + eyeH - 0.14, p.z);
      gl.uniform3f(this.locs.u_flashDir, lookDir[0], lookDir[1], lookDir[2]);
      const waterFlashScale = this.waterMode === 1 ? 0.48 : 1.0;
      gl.uniform1f(this.locs.u_flashOn, flashPow * (p.flashHigh ? 1.32 : 1.0) * waterFlashScale);
    }
    gl.uniform1f(this.locs.u_ambient, isBlackout ? 0.025 : (isStrobe ? 0.04 : this.ambientLevel * fMult));
    gl.uniform1f(this.locs.u_lightning, this.lightning);
    gl.uniform3fv(this.locs.u_fogColor, this.fogColor);
    gl.uniform1f(this.locs.u_fogDensity, isBlackout ? this.fogDensity * 1.48 : this.fogDensity);
    gl.uniform3fv(this.locs.u_grade, this.colorGrade);
    gl.uniform1f(this.locs.u_time, nowSec);
    gl.uniform1f(this.locs.u_waterCaustics, this.waterCaustics || 0.0);
    gl.uniform1f(this.locs.u_waterY, this.waterLevel || 0.0);

    // Pack 8 dynamic point lights (nearest lights to player prioritized!)
    const ptPos = new Float32Array(24), ptCol = new Float32Array(24);
    let slot = 0;
    if (state.muzzleFlash > 0) {
      ptPos[0] = p.x + lookDir[0] * 0.85; ptPos[1] = p.y + eyeH; ptPos[2] = p.z + lookDir[2] * 0.85;
      const mc = state.muzzleColor || [1, 0.72, 0.3];
      ptCol[0] = mc[0] * 2.8; ptCol[1] = mc[1] * 2.8; ptCol[2] = mc[2] * 2.8;
      slot = 1;
    }
    const sortedLights = this.pointLights.slice().sort((a, b) => {
      const da = (a.x - p.x) ** 2 + (a.z - p.z) ** 2;
      const db = (b.x - p.x) ** 2 + (b.z - p.z) ** 2;
      return da - db;
    });
    for (let i = 0; i < sortedLights.length && slot < 8; i++, slot++) {
      const L = sortedLights[i];
      if (L.extinguished || isBlackout || (L.needsPower && state.breakerOn === false)) {
        ptCol[slot * 3] = 0; ptCol[slot * 3 + 1] = 0; ptCol[slot * 3 + 2] = 0;
        continue;
      }
      let flk = 1.0;
      if (L.flicker) {
        const w = Math.sin(nowSec * 19.0 + i * 3.1) * Math.cos(nowSec * 7.3 + i);
        flk = w > 0.62 ? 0.14 : (0.72 + 0.28 * Math.sin(nowSec * 11 + i));
      } else if (L.beacon) {
        flk = 0.25 + 0.95 * Math.pow(Math.max(0, Math.sin(nowSec * 3.4 + i * 1.4)), 2.2);
      }
      if (isStrobe && !L.beacon) flk *= 0.12;
      ptPos[slot * 3] = L.x; ptPos[slot * 3 + 1] = L.y; ptPos[slot * 3 + 2] = L.z;
      ptCol[slot * 3] = L.r * flk; ptCol[slot * 3 + 1] = L.g * flk; ptCol[slot * 3 + 2] = L.b * flk;
    }
    gl.uniform3fv(this.locs.u_ptPos, ptPos);
    gl.uniform3fv(this.locs.u_ptCol, ptCol);

    // 1. Static PBR Architectural Batches
    gl.uniformMatrix4fv(this.locs.u_model, false, this._id());
    gl.uniform1f(this.locs.u_useTex, 1.0);
    gl.uniform1f(this.locs.u_unlit, 0.0);
    gl.uniform1f(this.locs.u_emissive, 0.0);
    gl.uniform3f(this.locs.u_tint, 1, 1, 1);

    for (const b of this.staticBatches) {
      const tx = this.textures[b.texKey] || { diff: this.whiteTex, norm: this.flatNormTex, rough: 0.72 };
      gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, tx.diff); gl.uniform1i(this.locs.u_tex, 0);
      gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, tx.norm); gl.uniform1i(this.locs.u_normTex, 1);
      gl.uniform1f(this.locs.u_roughness, tx.rough);
      this._draw(b.buf, b.count);
    }

    // 1b. Dynamic Swinging Interactive Doors
    for (const dr of this.doors) {
      const tx = this.textures[dr.texKey || 'door_horror'] || { diff: this.whiteTex, norm: this.flatNormTex, rough: 0.6 };
      gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, tx.diff); gl.uniform1i(this.locs.u_tex, 0);
      gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, tx.norm); gl.uniform1i(this.locs.u_normTex, 1);
      gl.uniform1f(this.locs.u_useTex, 1.0);
      gl.uniform1f(this.locs.u_unlit, 0.0);
      gl.uniform1f(this.locs.u_roughness, tx.rough);
      gl.uniform1f(this.locs.u_emissive, dr.locked ? 0.06 : 0.02);
      gl.uniform3f(this.locs.u_tint, dr.locked ? 0.92 : 1.0, dr.locked ? 0.75 : 0.98, dr.locked ? 0.75 : 0.96);

      // Hinge pivot at left edge
      const m = this._mul(
        this._trs(dr.hingeX, dr.y + dr.h / 2, dr.hingeZ, (dr.rotY || 0) + dr.angle, 1, 1, 1),
        this._scale(this._trans(this._id(), dr.w / 2, 0, 0), dr.w, dr.h, dr.thickness || 0.12)
      );
      gl.uniformMatrix4fv(this.locs.u_model, false, m);
      this._draw(this.unitCubeBuf.buf, this.unitCubeBuf.count);
    }

    // 2. Dynamic 3D Props & Terrifying Animated Setpieces
    gl.uniform1f(this.locs.u_useTex, 0.0);
    for (const pr of this.props) {
      if (pr.collected) continue;

      if (pr.type === 'key') {
        const hy = pr.y + 0.22 + Math.sin(nowSec * 3.1 + pr.x) * 0.06;
        const c = pr.isCard ? [0.22, 0.88, 1.0] : [1.0, 0.80, 0.22];
        if (pr.isCard) {
          this.drawSolid(this.unitCubeBuf, this._trs(pr.x, hy, pr.z, nowSec * 1.8, 0.34, 0.20, 0.03), c, 0.25, 0.75);
          this.drawSolid(this.unitCubeBuf, this._trs(pr.x, hy + 0.04, pr.z, nowSec * 1.8, 0.34, 0.05, 0.035), [0.12, 0.18, 0.22], 0.3, 0.3);
        } else {
          this.drawSolid(this.unitCubeBuf, this._trs(pr.x, hy, pr.z, nowSec * 1.8, 0.36, 0.06, 0.06), c, 0.25, 0.72);
          this.drawSolid(this.unitSphereBuf, this._trs(pr.x, hy + 0.09, pr.z, nowSec * 1.8, 0.17, 0.17, 0.08), c, 0.25, 0.72);
        }

      } else if (pr.type === 'note') {
        const hy = pr.y + 0.14 + Math.sin(nowSec * 2.4 + pr.x) * 0.035;
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, hy, pr.z, nowSec * 0.7, 0.32, 0.025, 0.40), [0.92, 0.85, 0.72], 0.85, 0.38);
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, hy + 0.015, pr.z + 0.06, nowSec * 0.7, 0.12, 0.015, 0.10), [0.72, 0.05, 0.05], 0.3, 0.28);

      } else if (pr.type === 'supply') {
        const hy = pr.y + 0.16;
        const c = pr.kind === 'medkit' ? [0.92, 0.20, 0.20] : [0.95, 0.78, 0.18];
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, hy, pr.z, nowSec * 0.8, 0.30, 0.20, 0.22), c, 0.42, 0.40);
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, hy + 0.04, pr.z, nowSec * 0.8, 0.16, 0.16, 0.24), [0.95, 0.95, 0.95], 0.5, 0.35);

      } else if (pr.type === 'breaker') {
        // Interactive power breaker / light switch box
        const col = state.breakerOn ? [0.16, 0.92, 0.42] : [0.95, 0.18, 0.14];
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, pr.y + 1.35, pr.z, pr.rot || 0, 0.46, 0.62, 0.18), [0.26, 0.29, 0.32], 0.45, 0.08);
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, pr.y + 1.52, pr.z + (pr.rot === Math.PI ? -0.10 : 0.10), pr.rot || 0, 0.14, 0.09, 0.05), col, 0.2, 0.95);

      } else if (pr.type === 'tube_light') {
        const flk = isBlackout ? 0.04 : ((Math.sin(nowSec * 23 + pr.x * 2.3) * Math.cos(nowSec * 7.7 + pr.z) > 0.55) ? 0.18 : 1.0);
        const em = (this.strobeOverride > 0 && Math.sin(nowSec * 36) > 0.1) ? 0.08 : flk * 0.92;
        const c = pr.red ? [1.0, 0.18, 0.14] : [0.84, 0.96, 0.92];
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1.55, 0.06, 0.16), [0.18, 0.20, 0.20], 0.5, 0.04);
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, pr.y - 0.04, pr.z, pr.rot || 0, 1.42, 0.05, 0.10), c, 0.15, em);

      } else if (pr.type === 'wheelchair') {
        // Eerie Hospital Wheelchair (rolls forward on its own during wheelchair_roll horror event!)
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.48, 0), 0.52, 0.06, 0.48), [0.22, 0.24, 0.22], 0.6, 0.03);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.78, -0.22), 0.52, 0.58, 0.06), [0.25, 0.22, 0.22], 0.6, 0.03);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, -0.28, 0.62, 0), 0.05, 0.05, 0.48), [0.42, 0.44, 0.46], 0.35, 0.03);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m,  0.28, 0.62, 0), 0.05, 0.05, 0.48), [0.42, 0.44, 0.46], 0.35, 0.03);
        for (const s of [-0.30, 0.30]) {
          this.drawSolid(this.wheelBuf, this._rotX(this._trs(pr.x + s, pr.y + 0.30, pr.z - 0.05, (pr.rot || 0) + Math.PI / 2, 1, 1, 1), pr.wheelSpin || 0), [0.24, 0.25, 0.26], 0.32, 0.03);
        }

      } else if (pr.type === 'hospital_bed') {
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.52, 0), 1.0, 0.14, 2.05), [0.68, 0.70, 0.66], 0.78, 0.02);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.62, -0.78), 0.65, 0.12, 0.38), [0.76, 0.74, 0.70], 0.85, 0.02);
        // Blood stain across mattress
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0.1, 0.60, 0.08), 0.55, 0.03, 0.68), [0.48, 0.03, 0.03], 0.22, 0.04);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.90, -0.98), 1.02, 0.72, 0.06), [0.46, 0.48, 0.48], 0.36, 0.02);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.78,  0.98), 1.02, 0.48, 0.06), [0.46, 0.48, 0.48], 0.36, 0.02);
        for (const [lx, lz] of [[-0.45,-0.9],[-0.45,0.9],[0.45,-0.9],[0.45,0.9]]) {
          this.drawSolid(this.unitCylBuf, this._scale(this._trans(m, lx, 0.26, lz), 0.06, 0.52, 0.06), [0.35, 0.38, 0.38], 0.3, 0.02);
        }

      } else if (pr.type === 'cctv') {
        const pan = Math.sin(nowSec * 0.75 + pr.x) * 0.55;
        const m = this._trs(pr.x, pr.y, pr.z, (pr.rot || 0) + pan, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(m, 0.18, 0.16, 0.42), [0.22, 0.24, 0.26], 0.38, 0.05);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, 0.04, 0.02, 0.22), 0.05, 0.05, 0.05), [1.0, 0.1, 0.08], 0.1, 0.95);

      } else if (pr.type === 'mirror') {
        // Haunted Mirror — occasionally flashes an eerie ghost face!
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(m, 1.05, 1.48, 0.08), [0.26, 0.20, 0.16], 0.45, 0.02);
        const showGhost = this.mirrorFlash > 0.15;
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0, 0.05), 0.90, 1.32, 0.02), showGhost ? [0.46, 0.50, 0.56] : [0.24, 0.30, 0.34], 0.08, showGhost ? 0.35 : 0.05);
        if (showGhost) {
          this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, 0, 0.14, 0.08), 0.30, 0.38, 0.08), [0.85, 0.86, 0.90], 0.5, 0.65);
          this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, -0.07, 0.18, 0.12), 0.06, 0.06, 0.04), [0.02, 0.01, 0.01], 0.1, 0.0);
          this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m,  0.07, 0.18, 0.12), 0.06, 0.06, 0.04), [0.02, 0.01, 0.01], 0.1, 0.0);
        }

      } else if (pr.type === 'pine_tree') {
        const ts = pr.scale || 1.0;
        this.drawSolid(this.pineCrownBuf, this._trs(pr.x, pr.y, pr.z, pr.rot || 0, ts, ts, ts), [0.85, 0.92, 0.88], 0.92, 0.01);

      } else if (pr.type === 'totem') {
        // Blair Witch-inspired hanging wooden twig totem!
        const sw = Math.sin(nowSec * 1.6 + pr.x) * 0.12;
        const m = this._trsRoll(pr.x, pr.y, pr.z, pr.rot || 0, sw, 1, 1, 1);
        this.drawSolid(this.unitCylBuf, this._scale(m, 0.045, 0.72, 0.045), [0.36, 0.28, 0.18], 0.85, 0.03);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(m, 0, 0.1, 0), Math.PI * 0.5), 0.035, 0.56, 0.035), [0.38, 0.30, 0.19], 0.85, 0.03);
        this.drawSolid(this.unitCylBuf, this._scale(this._mul(m, this._trsRoll(0, -0.18, 0, 0, 0.62, 1, 1, 1)), 0.035, 0.52, 0.035), [0.32, 0.24, 0.16], 0.85, 0.02);

      } else if (pr.type === 'broken_car') {
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.58, 0), 1.9, 0.65, 4.1), [0.16, 0.18, 0.20], 0.32, 0.02);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 1.12, -0.3), 1.72, 0.58, 2.05), [0.14, 0.16, 0.18], 0.28, 0.02);
        const hOn = Math.sin(nowSec * 14) > -0.3 ? 1.0 : 0.15;
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, -0.65, 0.65, 2.08), 0.26, 0.18, 0.12), [1.0, 0.92, 0.72], 0.1, hOn);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m,  0.65, 0.65, 2.08), 0.26, 0.18, 0.12), [1.0, 0.92, 0.72], 0.1, hOn * 0.6);

      } else if (pr.type === 'balloon') {
        const sxB = pr.x + Math.sin(nowSec * 1.5 + pr.z) * 0.14;
        const syB = pr.y + Math.cos(nowSec * 2.0 + pr.x) * 0.11;
        this.drawSolid(this.unitSphereBuf, this._trs(sxB, syB, pr.z, 0, 0.38, 0.48, 0.38), [0.88, 0.04, 0.06], 0.16, 0.48);
        this.drawSolid(this.unitCylBuf, this._trs(sxB, syB - 0.85, pr.z, 0, 0.015, 1.35, 0.015), [0.8, 0.8, 0.8], 0.8, 0.1);

      } else if (pr.type === 'skull') {
        this.drawSolid(this.skullBuf, this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1), [1, 1, 1], 0.75, 0.04);

      } else if (pr.type === 'bodybag') {
        const sw = Math.sin(nowSec * 1.2 + pr.x) * 0.08;
        this.drawSolid(this.unitCylBuf, this._trsRoll(pr.x, pr.y - 0.95, pr.z, 0, sw, 0.52, 1.85, 0.38), [0.14, 0.15, 0.16], 0.32, 0.02);
        this.drawSolid(this.unitCylBuf, this._trs(pr.x, pr.y + 0.55, pr.z, 0, 0.03, 1.4, 0.03), [0.22, 0.16, 0.12], 0.7, 0.01);

      } else if (pr.type === 'swing_bulb') {
        const sw = Math.sin(nowSec * 1.8 + pr.x) * 0.18;
        const bx = pr.x + Math.sin(sw) * 0.65;
        this.drawSolid(this.unitCylBuf, this._trsRoll(pr.x + Math.sin(sw) * 0.3, pr.y - 0.35, pr.z, 0, sw, 0.025, 0.7, 0.025), [0.12, 0.12, 0.12], 0.6, 0);
        this.drawSolid(this.unitSphereBuf, this._trs(bx, pr.y - 0.72, pr.z, 0, 0.14, 0.16, 0.14), [1.0, 0.85, 0.55], 0.1, isBlackout ? 0.05 : 1.0);

      } else if (pr.type === 'rocking_horse') {
        const rock = Math.sin(nowSec * 2.5) * 0.22;
        this.drawSolid(this.unitCubeBuf, this._trsRoll(pr.x, pr.y + 0.45, pr.z, pr.rot || 0, rock, 0.92, 0.32, 0.26), [0.46, 0.28, 0.18], 0.72, 0.04);
        this.drawSolid(this.unitCubeBuf, this._trsRoll(pr.x + 0.36, pr.y + 0.78, pr.z, pr.rot || 0, rock, 0.26, 0.34, 0.20), [0.42, 0.25, 0.16], 0.72, 0.04);
        this.drawSolid(this.unitCubeBuf, this._trsRoll(pr.x, pr.y + 0.08, pr.z, pr.rot || 0, rock, 1.15, 0.08, 0.38), [0.32, 0.18, 0.11], 0.75, 0.02);

      } else if (pr.type === 'corpse') {
        const col = pr.tint || [0.32, 0.24, 0.24];
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCylBuf, this._scale(this._trans(m, 0, 0.015, 0), 0.95, 0.025, 1.35), [0.38, 0.02, 0.02], 0.16, 0.06);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(m, 0, 0.14, 0.12), Math.PI * 0.5), 0.36, 0.72, 0.20), col, 0.78, 0.02);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, 0, 0.14, 0.62), 0.22, 0.20, 0.25), [0.60, 0.54, 0.49], 0.65, 0.02);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(m, -0.22, 0.11, 0.18), Math.PI * 0.5), 0.11, 0.56, 0.11), col, 0.75, 0.01);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(m,  0.22, 0.11, 0.18), Math.PI * 0.5), 0.11, 0.56, 0.11), col, 0.75, 0.01);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(m, -0.10, 0.10, -0.58), Math.PI * 0.5), 0.13, 0.72, 0.13), [0.16, 0.14, 0.14], 0.82, 0.01);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(m,  0.10, 0.10, -0.58), Math.PI * 0.5), 0.13, 0.72, 0.13), [0.16, 0.14, 0.14], 0.82, 0.01);

      } else if (pr.type === 'feeding_pair') {
        const dP = Math.hypot(p.x - pr.x, p.z - pr.z);
        const alerted = dP < 7.5 && p.flashlightOn && !p.breathHeld;
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCylBuf, this._scale(this._trans(m, 0, 0.02, 0), 1.35, 0.028, 1.65), [0.46, 0.02, 0.02], 0.16, 0.08);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(m, 0, 0.14, 0.18), Math.PI * 0.5), 0.36, 0.72, 0.20), [0.28, 0.20, 0.20], 0.72, 0.03);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, 0, 0.15, 0.68), 0.22, 0.20, 0.24), [0.62, 0.56, 0.50], 0.65, 0.02);
        const chew = Math.sin(nowSec * 6.8 + (pr.phase || 0));
        const hunchPitch = alerted ? 0.22 : (0.95 + chew * 0.24);
        let hBody = this._rotX(this._trans(m, 0, 0.56, -0.32), hunchPitch);
        this.drawSolid(this.unitCylBuf, this._scale(hBody, 0.38, 0.76, 0.24), [0.15, 0.13, 0.13], 0.55, 0.04);
        let hHead = this._trans(hBody, 0, 0.48, 0.10);
        this.drawSolid(this.unitSphereBuf, this._scale(hHead, 0.28, 0.32, 0.30), [0.58, 0.48, 0.44], 0.48, 0.06);
        const eyeEm = alerted ? 1.0 : 0.72;
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(hHead, -0.06, 0.03, 0.13), 0.045, 0.045, 0.045), [1.0, 0.1, 0.08], 0.1, eyeEm);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(hHead,  0.06, 0.03, 0.13), 0.045, 0.045, 0.045), [1.0, 0.1, 0.08], 0.1, eyeEm);
        const armSwing = chew * 0.22;
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(hBody, -0.22, 0.14, 0.26), -0.65 + armSwing), 0.11, 0.62, 0.11), [0.46, 0.16, 0.14], 0.45, 0.04);
        this.drawSolid(this.unitCylBuf, this._scale(this._rotX(this._trans(hBody,  0.22, 0.14, 0.26), -0.65 - armSwing), 0.11, 0.62, 0.11), [0.46, 0.16, 0.14], 0.45, 0.04);

      } else if (pr.type === 'lighthouse_beacon') {
        const ang = nowSec * 1.15;
        this.drawSolid(this.unitSphereBuf, this._trs(pr.x, pr.y, pr.z, ang, 1.35, 1.1, 1.35), [1.0, 0.76, 0.32], 0.1, 1.0);
        gl.depthMask(false);
        gl.blendFunc(gl.SRC_ALPHA, gl.ONE);
        this.drawUnlit(this.volConeBuf, this._lookMatrix(pr.x, pr.y, pr.z, ang, -0.28));
        gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
        gl.depthMask(true);

      } else if (pr.type === 'exit') {
        const ready = state.keysCollected >= state.keysNeeded || state.effectiveMode === 'EXPLORE';
        const pulse = 0.55 + Math.sin(nowSec * 3.8) * 0.35;
        this.drawSolid(this.unitSphereBuf, this._trs(pr.x, pr.y + 2.65, pr.z, 0, 0.24, 0.24, 0.24), ready ? [0.16, 0.98, 0.45] : [0.95, 0.16, 0.14], 0.1, pulse);

      } else if (pr.type === 'electric_chair') {
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.48, 0), 0.85, 0.12, 0.80), [0.34, 0.24, 0.16], 0.6, 0.02);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.98, -0.34), 0.85, 0.96, 0.14), [0.32, 0.22, 0.14], 0.6, 0.02);
        this.drawSolid(this.unitCylBuf, this._scale(this._trans(m, 0, 1.56, -0.22), 0.36, 0.18, 0.36), [0.42, 0.38, 0.32], 0.3, 0.08);
        if (Math.sin(nowSec * 19) > 0.72) {
          this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, 0, 1.56, -0.22), 0.42, 0.26, 0.42), [0.45, 0.82, 1.0], 0.1, 1.0);
        }

      } else if (pr.type === 'plastic_chair') {
        // Iconic white plastic lawn chair bobbing eerily on Poolrooms / dark ocean water!
        const bobY = pr.floating ? Math.sin(nowSec * 1.8 + pr.x) * 0.14 : 0;
        const tilt = pr.floating ? Math.sin(nowSec * 1.5 + pr.z) * 0.22 : 0;
        const m = this._trsRoll(pr.x, pr.y + bobY, pr.z, pr.rot || 0, tilt, 1, 1, 1);
        const wc = [0.88, 0.90, 0.92];
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.44, 0), 0.56, 0.06, 0.54), wc, 0.28, 0.05);
        this.drawSolid(this.unitCubeBuf, this._scale(this._rotX(this._trans(m, 0, 0.78, -0.24), -0.14), 0.56, 0.62, 0.05), wc, 0.28, 0.05);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, -0.28, 0.60, 0.02), 0.06, 0.04, 0.52), wc, 0.28, 0.04);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m,  0.28, 0.60, 0.02), 0.06, 0.04, 0.52), wc, 0.28, 0.04);
        for (const [lx, lz] of [[-0.24,-0.22],[0.24,-0.22],[-0.24,0.22],[0.24,0.22]]) {
          this.drawSolid(this.unitCylBuf, this._scale(this._trans(m, lx, 0.22, lz), 0.045, 0.44, 0.045), wc, 0.30, 0.03);
        }

      } else if (pr.type === 'pool_ball') {
        const bobY = Math.sin(nowSec * 2.1 + pr.x * 1.3 + pr.z) * 0.06;
        const dx = Math.sin(nowSec * 0.55 + pr.z) * 0.12;
        const c = pr.col || [0.12, 0.85, 0.22];
        this.drawSolid(this.unitSphereBuf, this._trs(pr.x + dx, pr.y + bobY, pr.z, 0, pr.size || 0.36, pr.size || 0.36, pr.size || 0.36), c, 0.14, 0.24);

      } else if (pr.type === 'panel_light') {
        // Recessed glowing ceiling panel for Poolrooms (cyan-white) & Backrooms (warm fluorescent yellow)
        const flk = (pr.flicker && Math.sin(nowSec * 29 + pr.x * 2.1) * Math.cos(nowSec * 11.3 + pr.z) > 0.68) ? 0.28 : 1.0;
        const em = (isBlackout ? 0.06 : flk * 0.96);
        const c = pr.col || [0.92, 0.98, 1.0];
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, pr.y, pr.z, 0, pr.w || 1.75, 0.05, pr.d || 1.75), c, 0.12, em);

      } else if (pr.type === 'spiral_pillar') {
        // Iconic Poolrooms white-tiled spiral staircase wrap around central column!
        for (let i = 0; i < 12; i++) {
          const ang = i * 0.44 + (pr.rot || 0);
          const sy = pr.y + 0.18 + i * 0.28;
          const sx = pr.x + Math.cos(ang) * 1.55;
          const sz = pr.z + Math.sin(ang) * 1.55;
          this.drawSolid(this.unitCubeBuf, this._trs(sx, sy, sz, -ang, 1.15, 0.18, 0.62), [0.84, 0.88, 0.90], 0.18, 0.06);
        }

      } else if (pr.type === 'buoy_beacon') {
        const bobY = Math.sin(nowSec * 2.0 + pr.x) * 0.12;
        const m = this._trsRoll(pr.x, pr.y + bobY, pr.z, 0, Math.sin(nowSec * 1.4 + pr.z) * 0.12, 1, 1, 1);
        this.drawSolid(this.unitCylBuf, this._scale(this._trans(m, 0, 0.35, 0), 0.72, 0.7, 0.72), [0.76, 0.14, 0.10], 0.35, 0.08);
        this.drawSolid(this.unitCylBuf, this._scale(this._trans(m, 0, 1.35, 0), 0.14, 1.5, 0.14), [0.32, 0.34, 0.36], 0.4, 0.05);
        const blink = Math.sin(nowSec * 4.2 + pr.x) > 0.2 ? 1.0 : 0.12;
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, 0, 2.2, 0), 0.24, 0.24, 0.24), [1.0, 0.24, 0.14], 0.1, blink);

      } else if (pr.type === 'abyss_fin') {
        // Creepy deep-water predator fin circling beneath dark ocean waves!
        const ang = nowSec * (pr.spd || 0.45) + (pr.phase || 0);
        const fx = pr.x + Math.cos(ang) * (pr.rad || 8.5);
        const fz = pr.z + Math.sin(ang) * (pr.rad || 8.5);
        const yaw = -ang;
        const m = this._trs(fx, pr.y + Math.sin(nowSec * 2.5 + pr.phase) * 0.08, fz, yaw, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._rotX(this._trans(m, 0, 0.28, 0), 0.45), 0.12, 0.92, 0.58), [0.04, 0.05, 0.06], 0.20, 0.0);
        // Subtle glowing abyssal eyes just under surface
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, -0.18, 0.08, 0.95), 0.08, 0.06, 0.08), [0.18, 0.95, 1.0], 0.1, 0.85);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m,  0.18, 0.08, 0.95), 0.08, 0.06, 0.08), [0.18, 0.95, 1.0], 0.1, 0.85);

      } else if (pr.type === 'ticket_booth') {
        // Illuminated USA / Mall Haunted House Ticket Kiosk!
        const m = this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.52, 0), 1.8, 1.04, 1.25), [0.22, 0.06, 0.08], 0.42, 0.06);
        // Counter ledge
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 1.06, 0.18), 2.02, 0.09, 1.48), [0.46, 0.34, 0.22], 0.30, 0.04);
        // Glowing warm booth window glass + speaker grille
        const glow = Math.sin(nowSec * 6.5) > -0.75 ? 0.55 : 0.22;
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 1.62, 0.04), 1.42, 1.02, 0.96), [0.95, 0.72, 0.34], 0.12, glow * 0.45);
        // Corner pillars
        for (const [px, pz] of [[-0.82, -0.52], [0.82, -0.52], [-0.82, 0.52], [0.82, 0.52]]) {
          this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, px, 1.62, pz), 0.14, 1.18, 0.14), [0.16, 0.04, 0.05], 0.35, 0.05);
        }
        // Roof trim + glowing red/gold bulbs
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 2.28, 0.05), 2.15, 0.24, 1.65), [0.28, 0.04, 0.06], 0.35, 0.18);
        for (let bx = -0.8; bx <= 0.85; bx += 0.4) {
          const on = Math.floor(nowSec * 5 + bx * 3) % 2 === 0 ? 1.0 : 0.25;
          this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, bx, 2.28, 0.89), 0.09, 0.09, 0.09), [1.0, 0.82, 0.28], 0.1, on);
        }
        // Little glowing paper ticket stack on counter
        if (!pr.ticketTaken) {
          this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0.25, 1.13, 0.62), 0.34, 0.05, 0.18), [1.0, 0.78, 0.20], 0.35, 0.85);
        }

      } else if (pr.type === 'ticket_gate') {
        // Red steel turnstile gate that slides open when ticket is scanned!
        const slide = pr.openProgress || 0;
        const m = this._trs(pr.x + slide * 1.65, pr.y, pr.z, pr.rot || 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.88, 0), 2.55, 0.12, 0.10), [0.85, 0.12, 0.14], 0.25, pr.opened ? 0.08 : 0.65);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.44, 0), 2.55, 0.08, 0.08), [0.55, 0.08, 0.10], 0.35, 0.08);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, 0, 1.10, 0), 0.15, 0.15, 0.15), pr.opened ? [0.16, 1.0, 0.45] : [1.0, 0.16, 0.12], 0.1, 0.95);

      } else if (pr.type === 'scare_actor') {
        // Photorealistic Side-Wall Jump-Scare Cutout leaping out of dark curtains!
        const lunge = pr.lunge || 0;
        const dirX = pr.lungeDirX || 0;
        const dirZ = pr.lungeDirZ || 0;
        const jitter = lunge > 0.2 ? Math.sin(nowSec * 38 + pr.x) * 0.09 : 0;
        const ax = pr.x + dirX * lunge * 1.65 + (dirZ !== 0 ? jitter : 0);
        const az = pr.z + dirZ * lunge * 1.65 + (dirX !== 0 ? jitter : 0);
        const sway = Math.sin(nowSec * (lunge > 0.2 ? 22 : 2.2) + pr.z) * (lunge > 0.2 ? 0.12 : 0.03);
        const style = pr.style || 'ghost';
        const nbKey = style === 'butcher' ? 'nb_red' : (style === 'clown' ? 'nb_yellow' : (style === 'doll' ? 'nb_blue' : 'nb_pale'));
        const flashTint = lunge > 0.1 ? (0.95 + 0.35 * Math.abs(Math.sin(nowSec * 28))) : 0.65;
        this.drawNextbot(nbKey, ax, pr.y, az, 1.95, 2.55, camX, camZ, sway, [flashTint, flashTint, flashTint]);

      } else if (pr.type === 'strobe_light') {
        // Overhead flashing attraction strobe dome (white, red, uv purple, or green!)
        const spd = pr.spd || 16.0;
        const pulse = Math.sin(nowSec * spd + pr.x * 1.7 + pr.z) > 0.35 ? 1.0 : 0.06;
        const c = pr.col || [1.0, 0.12, 0.12];
        this.drawSolid(this.unitCylBuf, this._trs(pr.x, pr.y, pr.z, 0, 0.24, 0.14, 0.24), [0.14, 0.14, 0.16], 0.4, 0.02);
        this.drawSolid(this.unitSphereBuf, this._trs(pr.x, pr.y - 0.12, pr.z, 0, 0.18, 0.16, 0.18), c, 0.1, pulse);

      } else if (pr.type === 'neon_arrow') {
        // Glowing directional floor/wall bar guiding player through the dark scare maze!
        const pulse = 0.55 + Math.sin(nowSec * 4.5 + pr.z * 0.7) * 0.35;
        const c = pr.col || [1.0, 0.18, 0.18];
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, pr.y, pr.z, pr.rot || 0, 0.85, 0.12, 0.06), c, 0.12, pulse);

      } else if (pr.type === 'cctv_console') {
        // Guard Desk Dual CCTV Security Monitors + Green/Red Status LEDs!
        const m = this._trs(pr.x, pr.y, pr.z, 0, 1, 1, 1);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, -0.45, 0.34, 0), 0.75, 0.52, 0.10), [0.14, 0.16, 0.18], 0.4, 0.04);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m,  0.45, 0.34, 0), 0.75, 0.52, 0.10), [0.14, 0.16, 0.18], 0.4, 0.04);
        const scrGlow = 0.42 + 0.18 * Math.sin(nowSec * 8.0);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, -0.45, 0.34, -0.06), 0.64, 0.42, 0.02), [0.14, 0.62, 0.34], 0.1, scrGlow);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m,  0.45, 0.34, -0.06), 0.64, 0.42, 0.02), [0.18, 0.55, 0.68], 0.1, scrGlow);

      } else if (pr.type === 'drive_car') {
        // Sleek GTA-style Vice Night Muscle Coupe w/ Headlights, Red Tail Lights, Underglow & Wheels!
        const m = this._trs(pr.x, pr.y, pr.z, pr.yaw || 0, 1, 1, 1);
        const bodyCol = pr.col || [0.12, 0.14, 0.18];
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.52, 0), 1.98, 0.54, 4.35), bodyCol, 0.16, 0.04);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.96, 0.25), 1.72, 0.44, 2.05), [0.06, 0.08, 0.10], 0.12, 0.06);
        const ug = pr.underglow || [0.08, 0.92, 1.0];
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, 0, 0.18, 0), 1.82, 0.06, 3.8), ug, 0.1, 0.92);
        const hl = pr.occupied ? 1.0 : 0.45;
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m, -0.68, 0.56, -2.18), 0.22, 0.14, 0.10), [1.0, 0.96, 0.85], 0.1, hl);
        this.drawSolid(this.unitSphereBuf, this._scale(this._trans(m,  0.68, 0.56, -2.18), 0.22, 0.14, 0.10), [1.0, 0.96, 0.85], 0.1, hl);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m, -0.68, 0.58, 2.18), 0.36, 0.12, 0.06), [1.0, 0.10, 0.10], 0.1, 0.95);
        this.drawSolid(this.unitCubeBuf, this._scale(this._trans(m,  0.68, 0.58, 2.18), 0.36, 0.12, 0.06), [1.0, 0.10, 0.10], 0.1, 0.95);
        for (const [wx, wz] of [[-1.02, -1.35], [1.02, -1.35], [-1.02, 1.35], [1.02, 1.35]]) {
          this.drawSolid(this.wheelBuf, this._rotX(this._trans(m, wx, 0.32, wz), pr.wheelSpin || 0), [0.10, 0.11, 0.12], 0.45, 0.02);
        }

      } else if (pr.type === 'neon_lamp') {
        this.drawSolid(this.unitCylBuf, this._trs(pr.x, 3.2, pr.z, 0, 0.14, 6.4, 0.14), [0.16, 0.18, 0.20], 0.35, 0.02);
        const c = pr.col || [1.0, 0.22, 0.72];
        this.drawSolid(this.unitCubeBuf, this._trs(pr.x, 6.2, pr.z, 0, 0.95, 0.16, 0.32), c, 0.1, 0.98);

      } else if (pr.type === 'palm_tree') {
        this.drawSolid(this.unitCylBuf, this._trs(pr.x, 3.1, pr.z, 0, 0.26, 6.2, 0.26), [0.24, 0.18, 0.14], 0.85, 0.01);
        for (let f = 0; f < 5; f++) {
          const ang = f * (Math.PI * 2 / 5) + (pr.rot || 0);
          const m = this._trs(pr.x + Math.cos(ang) * 1.15, 6.0, pr.z + Math.sin(ang) * 1.15, -ang, 2.3, 0.14, 0.65);
          this.drawSolid(this.unitCubeBuf, m, [0.10, 0.26, 0.14], 0.78, 0.02);
        }
      }
    }

    // 3. Draw Photorealistic Nextbot Cutout Chasers OR 3D Articulated Monsters + Contact Shadows
    for (const k of state.killers) {
      if (k.dead) continue;
      if (k.data.nextbotTex) {
        const frozen = !!k.isFrozen;
        const enraged = !frozen && (k.aiState === 'CHASE' || k.enraged);
        const bob = frozen ? 0 : Math.abs(Math.sin(nowSec * (enraged ? 15.0 : 4.2) + (k.seed || 0))) * (enraged ? 0.14 : 0.04);
        const tilt = frozen ? 0 : Math.sin(nowSec * (enraged ? 18.0 : 2.8) + (k.seed || 0)) * (enraged ? 0.10 : 0.025);
        const h = k.data.height || 2.85;
        const w = h * 0.75;
        this.drawUnlit(this.shadowBuf, this._trs(k.x, k.y + 0.02, k.z, 0, w * 0.55, 1, w * 0.55));
        const pulse = frozen ? 0.78 : (enraged ? (1.0 + 0.18 * Math.sin(nowSec * 24)) : 0.86);
        const tint = k.hitFlash > 0 ? [1.8, 0.55, 0.55] : [pulse, pulse, pulse];
        this.drawNextbot(k.data.nextbotTex, k.x, k.y + bob, k.z, w, h, camX, camZ, tilt, tint);
      } else {
        const shScale = k.data.rigType === 'poppet' ? 0.65 : (k.data.rigType === 'hollow' ? 1.15 : 1.05);
        this.drawUnlit(this.shadowBuf, this._trs(k.x, k.y, k.z, 0, shScale, 1, shScale));
        window.Characters3D.drawKiller(this, k, nowSec);
      }
    }

    // 3b. Draw 3D Playable Human Survivor in Third-Person Mode!
    if (this.thirdPerson && !state.drivingCar && !p.hiding && !(state.killAnim && state.killAnim.active)) {
      this.drawUnlit(this.shadowBuf, this._trs(p.x, p.y, p.z, 0, 0.75, 1, 0.75));
      window.Characters3D.drawSurvivor3rd(this, p, state.survivorData, nowSec, state.danger01 || 0);
    }

    // 3c. Animated Translucent GLSL Water Wave Plane (Poolrooms Turquoise & Dark Ocean Abyss!)
    if (this.waterMode > 0 && this.waterProg && this.waterBuf) {
      gl.useProgram(this.waterProg);
      gl.depthMask(false);
      gl.uniformMatrix4fv(this.wLocs.u_proj, false, proj);
      gl.uniformMatrix4fv(this.wLocs.u_view, false, view);
      gl.uniform1f(this.wLocs.u_time, nowSec);
      gl.uniform1f(this.wLocs.u_waterY, this.waterLevel);
      gl.uniform1f(this.wLocs.u_amp, this.waterMode === 2 ? 0.22 : 0.065);
      gl.uniform3f(this.wLocs.u_camPos, camX, camY, camZ);
      gl.uniform3fv(this.wLocs.u_waterCol, this.waterColor);
      gl.uniform3fv(this.wLocs.u_fogColor, this.fogColor);
      gl.uniform1f(this.wLocs.u_fogDensity, this.fogDensity);
      gl.uniform1f(this.wLocs.u_lightning, this.lightning);
      gl.uniform1f(this.wLocs.u_alpha, this.waterMode === 2 ? 0.84 : 0.56);
      gl.uniform1f(this.wLocs.u_mode, this.waterMode);
      gl.bindBuffer(gl.ARRAY_BUFFER, this.waterBuf);
      gl.enableVertexAttribArray(this.wLocs.a_pos);
      gl.vertexAttribPointer(this.wLocs.a_pos, 3, gl.FLOAT, false, 12, 0);
      gl.drawArrays(gl.TRIANGLES, 0, this.waterCount);
      gl.depthMask(true);
      gl.useProgram(this.prog);
    }

    // 4. Particles (blood splatter, sparks)
    for (let i = this.particles.length - 1; i >= 0; i--) {
      const pt = this.particles[i];
      pt.life -= dt;
      if (pt.life <= 0) { this.particles.splice(i, 1); continue; }
      pt.vy -= 7.8 * dt;
      pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.z += pt.vz * dt;
      this.drawSolid(this.unitSphereBuf, this._trs(pt.x, pt.y, pt.z, 0, 0.075, 0.075, 0.075), pt.col, 0.25, 0.65);
    }

    // 4b. Atmospheric Rain Streaks or Floating Dust Motes around player
    if (this.atmoMotes.length > 0 && !p.hiding) {
      gl.uniform1f(this.locs.u_useTex, 0.0);
      gl.uniform1f(this.locs.u_unlit, 1.0);
      for (const m of this.atmoMotes) {
        if (this.hasRain) {
          m.oy -= m.sp * dt;
          if (m.oy < 0) m.oy = 6.5;
          const rx = p.x + m.ox, rz = p.z + m.oz;
          gl.uniformMatrix4fv(this.locs.u_model, false, this._trs(rx, p.y + m.oy, rz, 0, 0.008, 0.28, 0.008));
          gl.uniform3f(this.locs.u_tint, 0.55, 0.66, 0.78);
          this._draw(this.unitCubeBuf.buf, this.unitCubeBuf.count);
        } else {
          m.oy += Math.sin(nowSec * 0.7 + m.ph) * m.sp * dt;
          if (m.oy > 3.6) m.oy = 0.4;
          const dx = p.x + m.ox + Math.sin(nowSec * 0.4 + m.ph) * 0.4;
          const dz = p.z + m.oz + Math.cos(nowSec * 0.3 + m.ph) * 0.4;
          gl.uniformMatrix4fv(this.locs.u_model, false, this._trs(dx, p.y + m.oy, dz, 0, 0.025, 0.025, 0.025));
          gl.uniform3f(this.locs.u_tint, 0.62, 0.68, 0.72);
          this._draw(this.unitCubeBuf.buf, this.unitCubeBuf.count);
        }
      }
      gl.uniform1f(this.locs.u_unlit, 0.0);
    }

    // 5. Volumetric Flashlight Beam Cone
    if (flashPow > 0.2 && !p.hiding && !(state.killAnim && state.killAnim.active)) {
      gl.depthMask(false);
      gl.blendFunc(gl.SRC_ALPHA, gl.ONE);
      const coneM = this._lookMatrix(p.x, p.y + eyeH - 0.16, p.z, p.yaw, p.pitch);
      this.drawUnlit(this.volConeBuf, coneM);
      gl.blendFunc(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA);
      gl.depthMask(true);
    }

    // 6. 1st-Person Survivor Hands & Flashlight (only in 1st-person mode!)
    if (!this.thirdPerson && !state.cctvView && !state.drivingCar && !p.hiding && !(state.killAnim && state.killAnim.active)) {
      window.Characters3D.drawSurvivor1stHands(this, state, nowSec);
    }
  }

  drawSolid(mesh, modelMat, col = [1, 1, 1], rough = 0.65, em = 0.0) {
    const gl = this.gl;
    gl.uniformMatrix4fv(this.locs.u_model, false, modelMat);
    gl.uniform1f(this.locs.u_useTex, 0.0);
    gl.uniform1f(this.locs.u_unlit, 0.0);
    gl.uniform1f(this.locs.u_roughness, rough);
    gl.uniform1f(this.locs.u_emissive, em);
    gl.uniform3f(this.locs.u_tint, col[0], col[1], col[2]);
    this._draw(mesh.buf, mesh.count);
  }

  drawUnlit(mesh, modelMat) {
    const gl = this.gl;
    gl.uniformMatrix4fv(this.locs.u_model, false, modelMat);
    gl.uniform1f(this.locs.u_useTex, 0.0);
    gl.uniform1f(this.locs.u_unlit, 1.0);
    gl.uniform3f(this.locs.u_tint, 1, 1, 1);
    this._draw(mesh.buf, mesh.count);
  }

  drawNextbot(texKey, x, y, z, w, h, camX, camZ, tilt = 0, tint = [1, 1, 1]) {
    const gl = this.gl;
    if (!this.nbQuadBuf) {
      const MB = window.MeshBuilder;
      const a = [];
      MB.pushQuad(a, [-0.5, 0, 0], [0.5, 0, 0], [0.5, 1, 0], [-0.5, 1, 0], [0, 0, 1], 0, 0, 1, 1, [1, 1, 1, 1]);
      this.nbQuadBuf = this.uploadMesh(a);
    }
    const tx = this.textures[texKey];
    if (!tx || !tx.loaded) return;
    const yaw = Math.atan2(camX - x, camZ - z);
    const m = this._trsRoll(x, y, z, yaw, tilt, w, h, 1);
    gl.activeTexture(gl.TEXTURE0);
    gl.bindTexture(gl.TEXTURE_2D, tx.diff);
    gl.uniform1i(this.locs.u_tex, 0);
    gl.uniformMatrix4fv(this.locs.u_model, false, m);
    gl.uniform1f(this.locs.u_useTex, 1.0);
    gl.uniform1f(this.locs.u_unlit, 1.0);
    gl.uniform3f(this.locs.u_tint, tint[0], tint[1], tint[2]);
    this._draw(this.nbQuadBuf.buf, this.nbQuadBuf.count);
  }

  _draw(buf, count) {
    const gl = this.gl;
    const s = 48;
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.enableVertexAttribArray(this.locs.a_pos);  gl.vertexAttribPointer(this.locs.a_pos,  3, gl.FLOAT, false, s, 0);
    gl.enableVertexAttribArray(this.locs.a_norm); gl.vertexAttribPointer(this.locs.a_norm, 3, gl.FLOAT, false, s, 12);
    gl.enableVertexAttribArray(this.locs.a_uv);   gl.vertexAttribPointer(this.locs.a_uv,   2, gl.FLOAT, false, s, 24);
    gl.enableVertexAttribArray(this.locs.a_col);  gl.vertexAttribPointer(this.locs.a_col,  4, gl.FLOAT, false, s, 32);
    gl.drawArrays(gl.TRIANGLES, 0, count);
  }

  // ==================== MATRIX MATH HELPERS ====================
  _id() { return new Float32Array([1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1]); }

  _mul(a, b) {
    const o = new Float32Array(16);
    for (let i = 0; i < 4; i++) {
      for (let j = 0; j < 4; j++) {
        o[j*4+i] = a[i]*b[j*4] + a[4+i]*b[j*4+1] + a[8+i]*b[j*4+2] + a[12+i]*b[j*4+3];
      }
    }
    return o;
  }

  _trs(tx, ty, tz, ry, sx, sy, sz) {
    const c = Math.cos(ry), s = Math.sin(ry);
    return new Float32Array([c*sx,0,-s*sx,0, 0,sy,0,0, s*sz,0,c*sz,0, tx,ty,tz,1]);
  }

  _trsRoll(tx, ty, tz, ry, rz, sx, sy, sz) {
    const cy = Math.cos(ry), sy_ = Math.sin(ry), cz = Math.cos(rz), sz_ = Math.sin(rz);
    return new Float32Array([
      cy*cz*sx, sz_*sx, -sy_*cz*sx, 0,
      -cy*sz_*sy, cz*sy, sy_*sz_*sy, 0,
      sy_*sz, 0, cy*sz, 0,
      tx, ty, tz, 1
    ]);
  }

  _rotX(m, a) {
    const c = Math.cos(a), s = Math.sin(a);
    return this._mul(m, new Float32Array([1,0,0,0, 0,c,s,0, 0,-s,c,0, 0,0,0,1]));
  }

  _rotY(m, a) {
    const c = Math.cos(a), s = Math.sin(a);
    return this._mul(m, new Float32Array([c,0,-s,0, 0,1,0,0, s,0,c,0, 0,0,0,1]));
  }

  _trans(m, x, y, z) {
    return this._mul(m, new Float32Array([1,0,0,0, 0,1,0,0, 0,0,1,0, x,y,z,1]));
  }

  _scale(m, x, y, z) {
    return this._mul(m, new Float32Array([x,0,0,0, 0,y,0,0, 0,0,z,0, 0,0,0,1]));
  }

  _lookMatrix(x, y, z, yaw, pitch) {
    const cy = Math.cos(yaw), sy = Math.sin(yaw);
    const cp = Math.cos(pitch), sp = Math.sin(pitch);
    return new Float32Array([
      cy, 0, -sy, 0,
      sy*sp, cp, cy*sp, 0,
      sy*cp, -sp, cy*cp, 0,
      x, y, z, 1
    ]);
  }

  _mat4Perspective(fovy, aspect, near, far) {
    const f = 1 / Math.tan(fovy / 2), nf = 1 / (near - far);
    return new Float32Array([f/aspect,0,0,0, 0,f,0,0, 0,0,(far+near)*nf,-1, 0,0,2*far*near*nf,0]);
  }

  _mat4LookAt(eye, ctr, up) {
    let zx = eye[0]-ctr[0], zy = eye[1]-ctr[1], zz = eye[2]-ctr[2];
    let l = Math.hypot(zx, zy, zz) || 1; zx /= l; zy /= l; zz /= l;
    let xx = up[1]*zz - up[2]*zy, xy = up[2]*zx - up[0]*zz, xz = up[0]*zy - up[1]*zx;
    l = Math.hypot(xx, xy, xz) || 1; xx /= l; xy /= l; xz /= l;
    const yx = zy*xz - zz*xy, yy = zz*xx - zx*xz, yz = zx*xy - zy*xx;
    return new Float32Array([
      xx,yx,zx,0, xy,yy,zy,0, xz,yz,zz,0,
      -(xx*eye[0]+xy*eye[1]+xz*eye[2]),
      -(yx*eye[0]+yy*eye[1]+yz*eye[2]),
      -(zx*eye[0]+zy*eye[1]+zz*eye[2]), 1
    ]);
  }
}

window.HorrorPBREngine = HorrorPBREngine;
