// NIGHTMARE PARTY — Grid A* Pathfinding (Eliminates Stuck/Frozen Killers Around Doorways & Corners)

window.GridPathfinder = {
  grid: null,
  cellSize: 1.5,
  minX: -22,
  minZ: -22,
  cols: 30,
  rows: 30,

  build(walls, bounds = { minX: -22, maxX: 22, minZ: -22, maxZ: 22 }, cellSize = 1.5) {
    this.cellSize = cellSize;
    this.minX = bounds.minX;
    this.minZ = bounds.minZ;
    this.cols = Math.ceil((bounds.maxX - bounds.minX) / cellSize);
    this.rows = Math.ceil((bounds.maxZ - bounds.minZ) / cellSize);
    this.grid = new Uint8Array(this.cols * this.rows);

    const pad = 0.42;
    for (let r = 0; r < this.rows; r++) {
      for (let c = 0; c < this.cols; c++) {
        const wx = this.minX + (c + 0.5) * cellSize;
        const wz = this.minZ + (r + 0.5) * cellSize;
        let blocked = 0;
        for (const w of walls) {
          // Only treat tall vertical walls as blocked on main walking grid
          if (w.maxY > 0.65 && w.minY < 1.2) {
            if (wx >= w.minX - pad && wx <= w.maxX + pad && wz >= w.minZ - pad && wz <= w.maxZ + pad) {
              blocked = 1;
              break;
            }
          }
        }
        this.grid[r * this.cols + c] = blocked;
      }
    }
  },

  toCell(wx, wz) {
    const c = Math.max(0, Math.min(this.cols - 1, Math.floor((wx - this.minX) / this.cellSize)));
    const r = Math.max(0, Math.min(this.rows - 1, Math.floor((wz - this.minZ) / this.cellSize)));
    return { c, r };
  },

  toWorld(c, r) {
    return {
      x: this.minX + (c + 0.5) * this.cellSize,
      z: this.minZ + (r + 0.5) * this.cellSize
    };
  },

  findPath(startX, startZ, goalX, goalZ, maxIter = 220) {
    if (!this.grid) return [{ x: goalX, z: goalZ }];
    const s = this.toCell(startX, startZ);
    const g = this.toCell(goalX, goalZ);
    if (s.c === g.c && s.r === g.r) return [{ x: goalX, z: goalZ }];

    const key = (c, r) => r * this.cols + c;
    const gScore = new Map();
    const cameFrom = new Map();
    const open = [{ c: s.c, r: s.r, f: Math.abs(g.c - s.c) + Math.abs(g.r - s.r) }];
    gScore.set(key(s.c, s.r), 0);
    const closed = new Set();
    const dirs = [[1,0],[-1,0],[0,1],[0,-1]];

    let iter = 0;
    let bestNode = { c: s.c, r: s.r, h: 9999 };

    while (open.length > 0 && iter++ < maxIter) {
      let bi = 0;
      for (let i = 1; i < open.length; i++) if (open[i].f < open[bi].f) bi = i;
      const cur = open.splice(bi, 1)[0];
      const ck = key(cur.c, cur.r);
      if (closed.has(ck)) continue;
      closed.add(ck);

      const hCur = Math.abs(g.c - cur.c) + Math.abs(g.r - cur.r);
      if (hCur < bestNode.h) bestNode = { c: cur.c, r: cur.r, h: hCur };
      if (cur.c === g.c && cur.r === g.r) break;

      const curG = gScore.get(ck);
      for (const [dc, dr] of dirs) {
        const nc = cur.c + dc, nr = cur.r + dr;
        if (nc < 0 || nr < 0 || nc >= this.cols || nr >= this.rows) continue;
        const nk = key(nc, nr);
        if (closed.has(nk)) continue;
        if (this.grid[nk] === 1 && !(nc === g.c && nr === g.r)) continue;
        const ng = curG + 1;
        if (!gScore.has(nk) || ng < gScore.get(nk)) {
          gScore.set(nk, ng);
          cameFrom.set(nk, cur);
          open.push({ c: nc, r: nr, f: ng + Math.abs(g.c - nc) + Math.abs(g.r - nr) });
        }
      }
    }

    const path = [];
    let node = bestNode;
    while (node && !(node.c === s.c && node.r === s.r)) {
      path.push(this.toWorld(node.c, node.r));
      node = cameFrom.get(key(node.c, node.r));
    }
    path.reverse();
    return path.length > 0 ? path : [{ x: goalX, z: goalZ }];
  }
};
