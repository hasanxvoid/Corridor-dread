// NIGHTMARE PARTY — Smooth Sculpted 3D Geometry Builder (Zero Blocky Cubes!)
// Vertex layout: [px, py, pz, nx, ny, nz, u, v, r, g, b, a] (12 floats)

window.MeshBuilder = {
  pushTri(arr, p0, n0, uv0, p1, n1, uv1, p2, n2, uv2, col) {
    arr.push(
      p0[0], p0[1], p0[2], n0[0], n0[1], n0[2], uv0[0], uv0[1], col[0], col[1], col[2], col[3],
      p1[0], p1[1], p1[2], n1[0], n1[1], n1[2], uv1[0], uv1[1], col[0], col[1], col[2], col[3],
      p2[0], p2[1], p2[2], n2[0], n2[1], n2[2], uv2[0], uv2[1], col[0], col[1], col[2], col[3]
    );
  },

  pushQuad(arr, p0, p1, p2, p3, n, u0, v0, u1, v1, col) {
    this.pushTri(arr, p0, n, [u0, v1], p1, n, [u1, v1], p2, n, [u1, v0], col);
    this.pushTri(arr, p0, n, [u0, v1], p2, n, [u1, v0], p3, n, [u0, v0], col);
  },

  // Smooth sculpted ellipsoid (heads, skulls, shoulders, knees, hands, balloons, masks)
  ellipsoid(rx, ry, rz, segU = 14, segV = 10, col = [1, 1, 1, 1], ox = 0, oy = 0, oz = 0) {
    const arr = [];
    const pt = (u, v) => {
      const th = u * Math.PI * 2;
      const ph = v * Math.PI;
      const sx = Math.sin(ph) * Math.cos(th);
      const sy = Math.cos(ph);
      const sz = Math.sin(ph) * Math.sin(th);
      const nx = sx / Math.max(rx, 0.001), ny = sy / Math.max(ry, 0.001), nz = sz / Math.max(rz, 0.001);
      const nl = Math.hypot(nx, ny, nz) || 1;
      return {
        p: [ox + sx * rx, oy + sy * ry, oz + sz * rz],
        n: [nx / nl, ny / nl, nz / nl],
        uv: [u, v]
      };
    };
    for (let j = 0; j < segV; j++) {
      const v0 = j / segV, v1 = (j + 1) / segV;
      for (let i = 0; i < segU; i++) {
        const u0 = i / segU, u1 = (i + 1) / segU;
        const a = pt(u0, v0), b = pt(u1, v0), c = pt(u1, v1), d = pt(u0, v1);
        if (j > 0) this.pushTri(arr, a.p, a.n, a.uv, b.p, b.n, b.uv, c.p, c.n, c.uv, col);
        if (j < segV - 1) this.pushTri(arr, a.p, a.n, a.uv, c.p, c.n, c.uv, d.p, d.n, d.uv, col);
      }
    }
    return arr;
  },

  // Tapered organic cylinder/limb with smooth radial normals (torsos, thighs, forearms, coats, habits, pipes, blades)
  taperedCylinder(rTop, rBot, h, seg = 12, col = [1, 1, 1, 1], ox = 0, oy = 0, oz = 0, zScale = 1.0, capEnds = true) {
    const arr = [];
    const halfH = h / 2;
    const slope = (rBot - rTop) / Math.max(h, 0.001);
    for (let i = 0; i < seg; i++) {
      const u0 = i / seg, u1 = (i + 1) / seg;
      const a0 = u0 * Math.PI * 2, a1 = u1 * Math.PI * 2;
      const c0 = Math.cos(a0), s0 = Math.sin(a0);
      const c1 = Math.cos(a1), s1 = Math.sin(a1);

      const n0l = Math.hypot(c0, slope, s0) || 1;
      const n1l = Math.hypot(c1, slope, s1) || 1;
      const n0 = [c0 / n0l, slope / n0l, s0 / n0l];
      const n1 = [c1 / n1l, slope / n1l, s1 / n1l];

      const pT0 = [ox + c0 * rTop, oy + halfH, oz + s0 * rTop * zScale];
      const pT1 = [ox + c1 * rTop, oy + halfH, oz + s1 * rTop * zScale];
      const pB0 = [ox + c0 * rBot, oy - halfH, oz + s0 * rBot * zScale];
      const pB1 = [ox + c1 * rBot, oy - halfH, oz + s1 * rBot * zScale];

      this.pushTri(arr, pT0, n0, [u0, 0], pB0, n0, [u0, 1], pB1, n1, [u1, 1], col);
      this.pushTri(arr, pT0, n0, [u0, 0], pB1, n1, [u1, 1], pT1, n1, [u1, 0], col);

      if (capEnds) {
        if (rTop > 0.001) {
          this.pushTri(arr, [ox, oy + halfH, oz], [0, 1, 0], [0.5, 0.5], pT1, [0, 1, 0], [u1, 0], pT0, [0, 1, 0], [u0, 0], col);
        }
        if (rBot > 0.001) {
          this.pushTri(arr, [ox, oy - halfH, oz], [0, -1, 0], [0.5, 0.5], pB0, [0, -1, 0], [u0, 1], pB1, [0, -1, 0], [u1, 1], col);
        }
      }
    }
    return arr;
  },

  // Capsule along Y centered at oy
  capsule(r, len, col = [1, 1, 1, 1], ox = 0, oy = 0, oz = 0, seg = 10) {
    return [
      ...this.taperedCylinder(r, r * 0.92, len, seg, col, ox, oy, oz, 1.0, false),
      ...this.ellipsoid(r, r, r, seg, 6, col, ox, oy + len / 2, oz),
      ...this.ellipsoid(r * 0.92, r * 0.92, r * 0.92, seg, 6, col, ox, oy - len / 2, oz)
    ];
  },

  // Architectural box (walls, doors, pews, cribs, tables, tombstones)
  box(x0, y0, z0, x1, y1, z1, uScale = 0.4, vScale = 0.4, col = [1, 1, 1, 1], skipBottom = false) {
    const arr = [];
    const dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0), dz = Math.abs(z1 - z0);
    this.pushQuad(arr, [x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1], [0,0,1], 0,0, dx*uScale, dy*vScale, col);
    this.pushQuad(arr, [x1,y0,z0],[x0,y0,z0],[x0,y1,z0],[x1,y1,z0], [0,0,-1], 0,0, dx*uScale, dy*vScale, col);
    this.pushQuad(arr, [x1,y0,z1],[x1,y0,z0],[x1,y1,z0],[x1,y1,z1], [1,0,0], 0,0, dz*uScale, dy*vScale, col);
    this.pushQuad(arr, [x0,y0,z0],[x0,y0,z1],[x0,y1,z1],[x0,y1,z0], [-1,0,0], 0,0, dz*uScale, dy*vScale, col);
    this.pushQuad(arr, [x0,y1,z1],[x1,y1,z1],[x1,y1,z0],[x0,y1,z0], [0,1,0], 0,0, dx*uScale, dz*vScale, col);
    if (!skipBottom) this.pushQuad(arr, [x0,y0,z0],[x1,y0,z0],[x1,y0,z1],[x0,y0,z1], [0,-1,0], 0,0, dx*uScale, dz*vScale, col);
    return arr;
  },

  // Tapered sharp blade (butcher knife, kitchen knife, shears blade, chainsaw bar)
  blade(width, length, thickness, col = [0.78, 0.8, 0.84, 1], bloodTip = true) {
    const arr = [];
    const hw = width / 2, ht = thickness / 2;
    const tipCol = bloodTip ? [0.68, 0.06, 0.06, 1] : col;
    // Lower spine to bloody tip
    this.pushTri(arr, [-hw, 0, ht], [0,0,1], [0,0], [hw, 0, ht], [0,0,1], [1,0], [0, length, 0], [0,0,1], [0.5,1], tipCol);
    this.pushTri(arr, [hw, 0, -ht], [0,0,-1], [1,0], [-hw, 0, -ht], [0,0,-1], [0,0], [0, length, 0], [0,0,-1], [0.5,1], tipCol);
    this.pushTri(arr, [-hw, 0, -ht], [-1,0,0], [0,0], [-hw, 0, ht], [-1,0,0], [1,0], [0, length, 0], [-1,0,0], [0.5,1], col);
    this.pushTri(arr, [hw, 0, ht], [1,0,0], [0,0], [hw, 0, -ht], [1,0,0], [1,0], [0, length, 0], [1,0,0], [0.5,1], tipCol);
    return arr;
  },

  // Volumetric Flashlight God-Ray Cone pointing along -Z
  volumetricCone(nearR, farR, length, seg = 18) {
    const arr = [];
    for (let i = 0; i < seg; i++) {
      const a0 = (i / seg) * Math.PI * 2;
      const a1 = ((i + 1) / seg) * Math.PI * 2;
      const c0 = Math.cos(a0), s0 = Math.sin(a0);
      const c1 = Math.cos(a1), s1 = Math.sin(a1);
      const pN0 = [c0 * nearR, s0 * nearR, 0];
      const pN1 = [c1 * nearR, s1 * nearR, 0];
      const pF0 = [c0 * farR, s0 * farR, -length];
      const pF1 = [c1 * farR, s1 * farR, -length];
      // Soft cinematic volumetric fog fade from near lens to far fog (zero harsh stripes!)
      const colNear = [1.0, 0.96, 0.86, 0.032];
      const colFar  = [0.85, 0.92, 1.0, 0.0];
      arr.push(
        pN0[0],pN0[1],pN0[2], 0,0,1, 0,0, ...colNear,
        pF0[0],pF0[1],pF0[2], 0,0,1, 0,1, ...colFar,
        pF1[0],pF1[1],pF1[2], 0,0,1, 1,1, ...colFar,
        pN0[0],pN0[1],pN0[2], 0,0,1, 0,0, ...colNear,
        pF1[0],pF1[1],pF1[2], 0,0,1, 1,1, ...colFar,
        pN1[0],pN1[1],pN1[2], 0,0,1, 1,0, ...colNear
      );
    }
    return arr;
  },

  // Ground contact shadow disc (eliminates floating illusion under every character!)
  shadowDisc(r = 0.55, seg = 16) {
    const arr = [];
    for (let i = 0; i < seg; i++) {
      const a0 = (i / seg) * Math.PI * 2;
      const a1 = ((i + 1) / seg) * Math.PI * 2;
      arr.push(
        0, 0.02, 0, 0,1,0, 0.5,0.5, 0,0,0,0.62,
        Math.cos(a0)*r, 0.02, Math.sin(a0)*r, 0,1,0, 0,0, 0,0,0,0.0,
        Math.cos(a1)*r, 0.02, Math.sin(a1)*r, 0,1,0, 1,0, 0,0,0,0.0
      );
    }
    return arr;
  },

  // Combine multiple geometry arrays cleanly
  merge(...parts) {
    const total = parts.reduce((s, p) => s + p.length, 0);
    const out = new Float32Array(total);
    let off = 0;
    for (const p of parts) {
      out.set(p, off);
      off += p.length;
    }
    return out;
  }
};
