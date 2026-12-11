// MASTER VPN PRO — Interactive 3D Fibonacci Globe, Cyber Shield & Country Gateway Engine (v1.4.0)
// Engineered by Mehedi Hasan Shihab (sshihabb007)

(function () {
  const CONTINENT_POLYS = [
    [[-165, 68], [-130, 70], [-95, 66], [-76, 48], [-80, 26], [-97, 19], [-83, 9], [-105, 20], [-123, 38], [-140, 58]],
    [[-52, 60], [-44, 60], [-22, 70], [-25, 81], [-55, 78]],
    [[-80, 10], [-62, 10], [-35, -6], [-42, -23], [-58, -38], [-70, -53], [-75, -42], [-71, -18], [-80, 0]],
    [[-10, 36], [10, 38], [28, 37], [42, 46], [58, 56], [55, 68], [28, 71], [8, 62], [-6, 56], [-9, 44]],
    [[-17, 15], [-6, 35], [12, 33], [33, 31], [49, 11], [41, -4], [35, -25], [20, -35], [12, -18], [8, 4], [-10, 6]],
    [[35, 36], [56, 24], [73, 19], [78, 8], [90, 22], [102, 13], [109, 21], [122, 31], [132, 42], [142, 53], [168, 65], [140, 72], [95, 74], [62, 68], [48, 45]],
    [[130, 31], [139, 35], [142, 43], [136, 38]],
    [[96, 5], [106, -6], [118, -8], [126, -5], [116, 3], [103, 4]],
    [[114, -22], [130, -12], [145, -15], [153, -27], [147, -38], [132, -33], [115, -34]]
  ];

  function pointInPoly(lon, lat, poly) {
    let inside = false;
    for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) {
      const xi = poly[i][0], yi = poly[i][1];
      const xj = poly[j][0], yj = poly[j][1];
      const intersect =
        (yi > lat) !== (yj > lat) &&
        lon < ((xj - xi) * (lat - yi)) / (yj - yi + 1e-9) + xi;
      if (intersect) inside = !inside;
    }
    return inside;
  }

  function isLand(lat, lon) {
    for (let i = 0; i < CONTINENT_POLYS.length; i++) {
      if (pointInPoly(lon, lat, CONTINENT_POLYS[i])) return true;
    }
    return false;
  }

  function buildShihabSphereDots(count) {
    const dots = [];
    const golden = Math.PI * (3 - Math.sqrt(5));
    for (let i = 0; i < count; i++) {
      const y = 1 - (i / (count - 1)) * 2;
      const r = Math.sqrt(Math.max(0, 1 - y * y));
      const th = golden * i;
      const x = Math.cos(th) * r;
      const z = Math.sin(th) * r;
      const lat = Math.asin(Math.max(-1, Math.min(1, y))) * (180 / Math.PI);
      const lon = Math.atan2(x, z) * (180 / Math.PI);
      dots.push({ x, y, z, land: isLand(lat, lon) });
    }
    return dots;
  }

  // Build geodesic icosahedral cage edges for Cyber Shield overlay
  function buildGeodesicCage() {
    const t = (1 + Math.sqrt(5)) / 2;
    const rawVerts = [
      [-1, t, 0], [1, t, 0], [-1, -t, 0], [1, -t, 0],
      [0, -1, t], [0, 1, t], [0, -1, -t], [0, 1, -t],
      [t, 0, -1], [t, 0, 1], [-t, 0, -1], [-t, 0, 1]
    ];
    const verts = rawVerts.map((v) => {
      const l = Math.hypot(v[0], v[1], v[2]) || 1;
      return { x: v[0] / l, y: v[1] / l, z: v[2] / l };
    });
    const edges = [];
    for (let i = 0; i < verts.length; i++) {
      for (let j = i + 1; j < verts.length; j++) {
        const d = Math.hypot(
          verts[i].x - verts[j].x,
          verts[i].y - verts[j].y,
          verts[i].z - verts[j].z
        );
        if (d < 1.15) {
          edges.push([verts[i], verts[j]]);
        }
      }
    }
    return { verts, edges };
  }

  const SPHERE_DOTS = buildShihabSphereDots(960);
  const GEODESIC_CAGE = buildGeodesicCage();

  const PALETTES = {
    dark: {
      sphereCore: "#1E2F4A",
      sphereMid: "#111B2E",
      sphereEdge: "rgba(12,18,32,0)",
      atmosIdle: "rgba(56,189,248,0.18)",
      atmosConn: "rgba(16,185,129,0.24)",
      rimIdle: "rgba(56,189,248,0.42)",
      rimConn: "rgba(16,185,129,0.65)",
      oceanDot: "rgba(96,125,165,0.20)",
      landFrontIdle: "rgba(125,211,252,0.82)",
      landBackIdle: "rgba(100,132,172,0.42)",
      landFrontConn: "rgba(52,211,153,0.90)",
      landBackConn: "rgba(56,189,248,0.48)",
      cageIdle: "rgba(56,189,248,0.16)",
      cageShieldIdle: "rgba(56,189,248,0.34)",
      cageConn: "rgba(52,211,153,0.38)",
      cageShieldConn: "rgba(16,185,129,0.56)",
      ringAIdle: "rgba(56,189,248,0.28)",
      ringBIdle: "rgba(99,102,241,0.24)",
      ringCIdle: "rgba(125,211,252,0.20)",
      ringAConn: "rgba(16,185,129,0.58)",
      ringBConn: "rgba(56,189,248,0.45)",
      ringCConn: "rgba(52,211,153,0.34)",
      arcIdle: "rgba(56,189,248,0.60)",
      arcConn: "rgba(52,211,153,0.92)",
      packetIdle: "#7DD3FC",
      packetConn: "#A7F3D0",
      nodeDot: "rgba(148,163,184,0.72)",
      nodeStream: "rgba(56,189,248,0.90)",
      nodeHover: "#FBBF24",
      nodeStroke: "#0B1120",
      mapLand: "#243044",
      mapStroke: "#334155",
      mapGrid: "rgba(56,189,248,0.10)"
    },
    light: {
      sphereCore: "#EFF6FF",
      sphereMid: "#CBD5E1",
      sphereEdge: "rgba(226,232,240,0)",
      atmosIdle: "rgba(2,132,199,0.14)",
      atmosConn: "rgba(5,150,105,0.18)",
      rimIdle: "rgba(2,132,199,0.45)",
      rimConn: "rgba(5,150,105,0.68)",
      oceanDot: "rgba(100,116,139,0.22)",
      landFrontIdle: "rgba(3,105,161,0.82)",
      landBackIdle: "rgba(71,85,105,0.44)",
      landFrontConn: "rgba(5,150,105,0.88)",
      landBackConn: "rgba(2,132,199,0.46)",
      cageIdle: "rgba(2,132,199,0.16)",
      cageShieldIdle: "rgba(2,132,199,0.34)",
      cageConn: "rgba(5,150,105,0.34)",
      cageShieldConn: "rgba(5,150,105,0.54)",
      ringAIdle: "rgba(2,132,199,0.30)",
      ringBIdle: "rgba(79,70,229,0.24)",
      ringCIdle: "rgba(14,165,233,0.20)",
      ringAConn: "rgba(5,150,105,0.55)",
      ringBConn: "rgba(2,132,199,0.42)",
      ringCConn: "rgba(16,185,129,0.34)",
      arcIdle: "rgba(2,132,199,0.72)",
      arcConn: "rgba(5,150,105,0.92)",
      packetIdle: "#0284C7",
      packetConn: "#059669",
      nodeDot: "rgba(71,85,105,0.72)",
      nodeStream: "rgba(2,132,199,0.92)",
      nodeHover: "#D97706",
      nodeStroke: "#FFFFFF",
      mapLand: "#CBD5E1",
      mapStroke: "#94A3B8",
      mapGrid: "rgba(2,132,199,0.12)"
    }
  };

  class ShihabGlobeRenderer {
    constructor(canvas, options) {
      this.canvas = canvas;
      this.ctx = canvas.getContext("2d");
      const opts = options || {};
      this.mode = opts.mode || "3D"; // "3D" | "Shield" | "Orbit" | "2D"
      this.theme = opts.theme === "light" ? "light" : "dark";
      this.camLat = 24;
      this.camLon = -40;
      this.goalLat = 35;
      this.goalLon = -77;
      this.targetLat = 38.9;
      this.targetLon = -77.04;
      this.originLat = 23.81;
      this.originLon = 90.41;
      this.hasOrigin = false;
      this.connected = false;
      this.selectedIso = opts.selectedIso || "";
      this.dragging = false;
      this.dragMovedPx = 0;
      this.downX = 0;
      this.downY = 0;
      this.lastX = 0;
      this.lastY = 0;
      this.manualPauseUntilMs = 0;
      this.phase = 0;
      this.ringDeg = 0;
      this.rafId = null;
      this.destroyed = false;

      this.onHoverCountry = typeof opts.onHoverCountry === "function" ? opts.onHoverCountry : null;
      this.onSelectCountry = typeof opts.onSelectCountry === "function" ? opts.onSelectCountry : null;
      this.onConnectCountry = typeof opts.onConnectCountry === "function" ? opts.onConnectCountry : null;

      this.nodes = [];
      this.projectedNodes = []; // sorted screen-space hit-test targets
      this.hoveredIso = null;

      this.reducedMotion = false;
      try {
        if (typeof window !== "undefined" && typeof window.matchMedia === "function") {
          const mq = window.matchMedia("(prefers-reduced-motion: reduce)");
          this.reducedMotion = !!mq.matches;
          const onMqChange = (ev) => {
            this.reducedMotion = !!ev.matches;
            this.render();
          };
          if (typeof mq.addEventListener === "function") mq.addEventListener("change", onMqChange);
        }
      } catch (_e) {}

      if (Array.isArray(opts.nodes) && opts.nodes.length > 0) {
        this.setNodes(opts.nodes);
      } else {
        this.loadDefaultCountryNodes();
      }

      this.bindEvents();
      this.startLoop();
    }

    loadDefaultCountryNodes() {
      if (typeof window !== "undefined" && window.SHIHAB_COUNTRY_TABLE) {
        const list = [];
        const keys = Object.keys(window.SHIHAB_COUNTRY_TABLE);
        for (let i = 0; i < keys.length; i++) {
          const m = window.SHIHAB_COUNTRY_TABLE[keys[i]];
          if (m && m.official) {
            list.push({
              code: m.code,
              name: m.name,
              city: m.city,
              region: m.region,
              lat: m.lat,
              lon: m.lon,
              hasStreaming: !!m.hasStreaming
            });
          }
        }
        this.setNodes(list);
      }
    }

    setNodes(nodeList) {
      if (!Array.isArray(nodeList)) return;
      this.nodes = nodeList.map((n) => {
        const lat = Number(n.lat != null ? n.lat : n.latitude || 0);
        const lon = Number(n.lon != null ? n.lon : n.longitude || 0);
        const u = this.latLonToUnit(lat, lon);
        return {
          code: String(n.code || n.countryShort || "").toUpperCase(),
          name: n.name || n.countryLong || n.code || "",
          city: n.city || n.cityName || "",
          region: n.region || n.regionGroup || "",
          lat,
          lon,
          hasStreaming: !!n.hasStreaming,
          pingMs: n.pingMs || n.bestPingMs || null,
          totalServers: n.totalServers || null,
          ux: u.x,
          uy: u.y,
          uz: u.z
        };
      });
    }

    setCallbacks(cbs) {
      if (!cbs) return;
      if (typeof cbs.onHoverCountry === "function") this.onHoverCountry = cbs.onHoverCountry;
      if (typeof cbs.onSelectCountry === "function") this.onSelectCountry = cbs.onSelectCountry;
      if (typeof cbs.onConnectCountry === "function") this.onConnectCountry = cbs.onConnectCountry;
    }

    setTheme(theme) {
      this.theme = theme === "light" ? "light" : "dark";
      this.render();
    }

    setSelectedCountry(iso) {
      this.selectedIso = String(iso || "").toUpperCase();
    }

    setMode(mode) {
      this.mode = mode || "3D";
      this.render();
    }

    setRoute(originLat, originLon, hasOrigin, targetLat, targetLon, connected, selectedIso) {
      const moved =
        Math.abs(this.targetLat - targetLat) > 0.3 ||
        Math.abs(this.targetLon - targetLon) > 0.3;
      this.originLat = originLat;
      this.originLon = originLon;
      this.hasOrigin = !!hasOrigin;
      this.targetLat = targetLat;
      this.targetLon = targetLon;
      this.connected = !!connected;
      if (typeof selectedIso === "string") {
        this.selectedIso = selectedIso.toUpperCase();
      }
      if (moved && !this.dragging) {
        this.goalLat = Math.max(-54, Math.min(58, targetLat * 0.78));
        this.goalLon = targetLon;
        this.manualPauseUntilMs = 0;
      }
      if (this.reducedMotion) {
        this.render();
      }
    }

    hitTestNode(localX, localY) {
      // Iterate in reverse order (topmost / closest to camera first)
      const hitRadius = this.canvas.clientWidth > 420 ? 11 : 8;
      let best = null;
      let bestDist = hitRadius;
      for (let i = this.projectedNodes.length - 1; i >= 0; i--) {
        const pn = this.projectedNodes[i];
        const d = Math.hypot(localX - pn.sx, localY - pn.sy);
        if (d <= bestDist) {
          bestDist = d;
          best = pn;
        }
      }
      return best;
    }

    bindEvents() {
      this._onMouseDown = (e) => {
        if (e.button !== 0) return;
        this.dragging = true;
        this.dragMovedPx = 0;
        this.downX = e.clientX;
        this.downY = e.clientY;
        this.lastX = e.clientX;
        this.lastY = e.clientY;
      };

      this._onMouseMove = (e) => {
        const rect = this.canvas.getBoundingClientRect();
        const lx = e.clientX - rect.left;
        const ly = e.clientY - rect.top;

        if (this.dragging) {
          const dx = e.clientX - this.lastX;
          const dy = e.clientY - this.lastY;
          this.dragMovedPx += Math.hypot(dx, dy);
          this.lastX = e.clientX;
          this.lastY = e.clientY;
          if (this.mode !== "2D" && this.dragMovedPx >= 3) {
            this.camLon -= dx * 0.48;
            this.camLat = Math.max(-68, Math.min(68, this.camLat + dy * 0.42));
            this.goalLon = this.camLon;
            this.goalLat = this.camLat;
            this.manualPauseUntilMs = Date.now() + 3600;
            this.canvas.style.cursor = "grabbing";
            if (this.reducedMotion) this.render();
          }
          return;
        }

        if (lx >= 0 && ly >= 0 && lx <= rect.width && ly <= rect.height) {
          const hit = this.hitTestNode(lx, ly);
          const nextIso = hit ? hit.node.code : null;
          this.canvas.style.cursor = hit ? "pointer" : this.mode === "2D" ? "default" : "grab";
          if (nextIso !== this.hoveredIso) {
            this.hoveredIso = nextIso;
            if (this.onHoverCountry) {
              this.onHoverCountry(hit ? hit.node : null, lx, ly);
            }
            if (this.reducedMotion) this.render();
          } else if (hit && this.onHoverCountry) {
            this.onHoverCountry(hit.node, lx, ly);
          }
        }
      };

      this._onMouseLeave = () => {
        if (this.hoveredIso !== null) {
          this.hoveredIso = null;
          if (this.onHoverCountry) this.onHoverCountry(null, 0, 0);
          if (this.reducedMotion) this.render();
        }
      };

      this._onMouseUp = (e) => {
        if (!this.dragging) return;
        const wasClick = this.dragMovedPx < 5;
        this.dragging = false;
        this.canvas.style.cursor = this.mode === "2D" ? "default" : "grab";
        if (wasClick) {
          const rect = this.canvas.getBoundingClientRect();
          const lx = e.clientX - rect.left;
          const ly = e.clientY - rect.top;
          if (lx >= 0 && ly >= 0 && lx <= rect.width && ly <= rect.height) {
            const hit = this.hitTestNode(lx, ly);
            if (hit && hit.node && hit.node.code) {
              this.selectedIso = hit.node.code;
              this.goalLat = Math.max(-54, Math.min(58, hit.node.lat * 0.78));
              this.goalLon = hit.node.lon;
              this.manualPauseUntilMs = 0;
              if (this.onSelectCountry) {
                this.onSelectCountry(hit.node.code, hit.node);
              }
              this.render();
            }
          }
        }
      };

      this._onDblClick = (e) => {
        const rect = this.canvas.getBoundingClientRect();
        const lx = e.clientX - rect.left;
        const ly = e.clientY - rect.top;
        const hit = this.hitTestNode(lx, ly);
        if (hit && hit.node && hit.node.code && this.onConnectCountry) {
          this.onConnectCountry(hit.node.code, hit.node);
        }
      };

      this._onVisChange = () => {
        if (!document.hidden && !this.destroyed && !this.rafId) {
          this.startLoop();
        }
      };

      this.canvas.addEventListener("mousedown", this._onMouseDown);
      this.canvas.addEventListener("mouseleave", this._onMouseLeave);
      this.canvas.addEventListener("dblclick", this._onDblClick);
      window.addEventListener("mousemove", this._onMouseMove);
      window.addEventListener("mouseup", this._onMouseUp);
      if (typeof document !== "undefined") {
        document.addEventListener("visibilitychange", this._onVisChange);
      }
    }

    destroy() {
      this.destroyed = true;
      if (this.rafId) {
        cancelAnimationFrame(this.rafId);
        this.rafId = null;
      }
      this.canvas.removeEventListener("mousedown", this._onMouseDown);
      this.canvas.removeEventListener("mouseleave", this._onMouseLeave);
      this.canvas.removeEventListener("dblclick", this._onDblClick);
      window.removeEventListener("mousemove", this._onMouseMove);
      window.removeEventListener("mouseup", this._onMouseUp);
      if (typeof document !== "undefined") {
        document.removeEventListener("visibilitychange", this._onVisChange);
      }
    }

    startLoop() {
      const step = () => {
        if (this.destroyed) {
          this.rafId = null;
          return;
        }
        // Power guard: stop burning GPU cycles when tab/popup is hidden
        if (typeof document !== "undefined" && document.hidden) {
          this.rafId = null;
          return;
        }

        if (!this.reducedMotion) {
          this.phase = (this.phase + (this.connected ? 0.018 : 0.012)) % 1.0;
          this.ringDeg = (this.ringDeg + (this.mode === "Shield" || this.connected ? 0.85 : 0.45)) % 360;
          if (!this.dragging) {
            if (this.mode === "Orbit") {
              this.camLon = ((this.camLon + 0.42 + 540) % 360) - 180;
              this.camLat += (18 - this.camLat) * 0.05;
            } else if (Date.now() > this.manualPauseUntilMs) {
              const dLon = ((this.goalLon - this.camLon + 540) % 360) - 180;
              this.camLon += dLon * 0.11;
              this.camLat += (this.goalLat - this.camLat) * 0.11;
            }
          }
        }
        this.render();
        this.rafId = requestAnimationFrame(step);
      };
      this.rafId = requestAnimationFrame(step);
    }

    project3D(x, y, z, cx, cy, R, cosYaw, sinYaw, cosPitch, sinPitch) {
      const x1 = x * cosYaw - z * sinYaw;
      const z1 = x * sinYaw + z * cosYaw;
      const y2 = y * cosPitch - z1 * sinPitch;
      const z2 = y * sinPitch + z1 * cosPitch;
      return { sx: cx + x1 * R, sy: cy - y2 * R, z: z2 };
    }

    latLonToUnit(lat, lon) {
      const la = (lat * Math.PI) / 180;
      const lo = (lon * Math.PI) / 180;
      const cl = Math.cos(la);
      return { x: cl * Math.sin(lo), y: Math.sin(la), z: cl * Math.cos(lo) };
    }

    drawOrbitalRing3D(ctx, cx, cy, R, radiusScale, tiltX, tiltZ, spinRad, color, lineWidth, frontOnly, cyaw, syaw, cpitch, spitch) {
      const segs = 72;
      const cTx = Math.cos(tiltX), sTx = Math.sin(tiltX);
      const cTz = Math.cos(tiltZ), sTz = Math.sin(tiltZ);
      ctx.strokeStyle = color;
      ctx.lineWidth = lineWidth;
      ctx.beginPath();
      let started = false;
      for (let i = 0; i <= segs; i++) {
        const a = (i / segs) * Math.PI * 2 + spinRad;
        const rx = Math.cos(a) * radiusScale;
        const rz = Math.sin(a) * radiusScale;
        // Tilt around X then Z
        const y1 = -rz * sTx;
        const z1 = rz * cTx;
        const x2 = rx * cTz - y1 * sTz;
        const y2 = rx * sTz + y1 * cTz;
        const pr = this.project3D(x2, y2, z1, cx, cy, R, cyaw, syaw, cpitch, spitch);
        const visible = frontOnly ? pr.z >= 0 : pr.z < 0;
        if (visible) {
          if (!started) {
            ctx.moveTo(pr.sx, pr.sy);
            started = true;
          } else {
            ctx.lineTo(pr.sx, pr.sy);
          }
        } else {
          started = false;
        }
      }
      ctx.stroke();
    }

    drawGeodesicShield(ctx, cx, cy, R, cyaw, syaw, cpitch, spitch, pal) {
      const isBold = this.mode === "Shield" || this.connected;
      const scale = this.mode === "Shield" ? 1.075 : 1.035;
      ctx.strokeStyle = this.connected
        ? (this.mode === "Shield" ? pal.cageShieldConn : pal.cageConn)
        : (this.mode === "Shield" ? pal.cageShieldIdle : pal.cageIdle);
      ctx.lineWidth = isBold ? 1.05 : 0.65;

      const spin = ((this.ringDeg * 0.4) * Math.PI) / 180;
      const cSp = Math.cos(spin), sSp = Math.sin(spin);

      ctx.beginPath();
      for (let i = 0; i < GEODESIC_CAGE.edges.length; i++) {
        const [a, b] = GEODESIC_CAGE.edges[i];
        const ax = a.x * cSp - a.z * sSp, az = a.x * sSp + a.z * cSp;
        const bx = b.x * cSp - b.z * sSp, bz = b.x * sSp + b.z * cSp;
        const pa = this.project3D(ax * scale, a.y * scale, az * scale, cx, cy, R, cyaw, syaw, cpitch, spitch);
        const pb = this.project3D(bx * scale, b.y * scale, bz * scale, cx, cy, R, cyaw, syaw, cpitch, spitch);
        if (pa.z > -0.15 && pb.z > -0.15) {
          ctx.moveTo(pa.sx, pa.sy);
          ctx.lineTo(pb.sx, pb.sy);
        }
      }
      ctx.stroke();

      // Geodesic vertices glow in Shield mode
      if (this.mode === "Shield") {
        ctx.fillStyle = this.connected ? pal.arcConn : pal.arcIdle;
        for (let i = 0; i < GEODESIC_CAGE.verts.length; i++) {
          const v = GEODESIC_CAGE.verts[i];
          const vx = v.x * cSp - v.z * sSp, vz = v.x * sSp + v.z * cSp;
          const pv = this.project3D(vx * scale, v.y * scale, vz * scale, cx, cy, R, cyaw, syaw, cpitch, spitch);
          if (pv.z > 0.05) {
            ctx.beginPath();
            ctx.arc(pv.sx, pv.sy, 1.8, 0, Math.PI * 2);
            ctx.fill();
          }
        }
      }
    }

    render() {
      const dpr = Math.min(2.5, window.devicePixelRatio || 1);
      const w = this.canvas.clientWidth || 300;
      const h = this.canvas.clientHeight || 128;
      const targetW = Math.round(w * dpr);
      const targetH = Math.round(h * dpr);
      if (this.canvas.width !== targetW || this.canvas.height !== targetH) {
        this.canvas.width = targetW;
        this.canvas.height = targetH;
      }

      const ctx = this.ctx;
      const pal = PALETTES[this.theme] || PALETTES.dark;
      this.projectedNodes = [];

      ctx.save();
      ctx.scale(dpr, dpr);
      ctx.clearRect(0, 0, w, h);

      if (this.mode === "2D") {
        this.renderFlat2D(ctx, w, h, pal);
        ctx.restore();
        return;
      }

      const cx = w * 0.5;
      const cy = h * 0.5;
      const R = Math.min(w * 0.37, h * 0.42);
      const isLarge = R >= 100;

      const yaw = (-this.camLon * Math.PI) / 180;
      const pitch = (this.camLat * Math.PI) / 180;
      const cyaw = Math.cos(yaw), syaw = Math.sin(yaw);
      const cpitch = Math.cos(pitch), spitch = Math.sin(pitch);

      const spinA = (this.ringDeg * Math.PI) / 180;
      const spinB = (-this.ringDeg * 1.25 * Math.PI) / 180;
      const spinC = (this.ringDeg * 0.7 * Math.PI) / 180;
      const ringStrong = this.mode === "Shield" || this.connected;
      const ringW = ringStrong ? (isLarge ? 1.65 : 1.15) : (isLarge ? 0.95 : 0.7);

      // 1. Back-hemisphere counter-rotating orbital rings (behind globe)
      this.drawOrbitalRing3D(ctx, cx, cy, R, 1.24, 0.55, 0.35, spinA, this.connected ? pal.ringAConn : pal.ringAIdle, ringW, false, cyaw, syaw, cpitch, spitch);
      this.drawOrbitalRing3D(ctx, cx, cy, R, 1.18, -0.68, -0.45, spinB, this.connected ? pal.ringBConn : pal.ringBIdle, ringW * 0.9, false, cyaw, syaw, cpitch, spitch);
      if (ringStrong || isLarge) {
        this.drawOrbitalRing3D(ctx, cx, cy, R, 1.30, 1.12, -0.22, spinC, this.connected ? pal.ringCConn : pal.ringCIdle, ringW * 0.75, false, cyaw, syaw, cpitch, spitch);
      }

      // 2. Atmospheric halo + radial sphere body
      const halo = ctx.createRadialGradient(cx, cy, R * 0.85, cx, cy, R * 1.28);
      halo.addColorStop(0, this.connected ? pal.atmosConn : pal.atmosIdle);
      halo.addColorStop(1, pal.sphereEdge);
      ctx.fillStyle = halo;
      ctx.beginPath();
      ctx.arc(cx, cy, R * 1.28, 0, Math.PI * 2);
      ctx.fill();

      const grad = ctx.createRadialGradient(cx - R * 0.28, cy - R * 0.28, R * 0.08, cx, cy, R * 1.06);
      grad.addColorStop(0, pal.sphereCore);
      grad.addColorStop(0.82, pal.sphereMid);
      grad.addColorStop(1, pal.sphereEdge);
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(cx, cy, R, 0, Math.PI * 2);
      ctx.fill();

      ctx.strokeStyle = this.connected ? pal.rimConn : pal.rimIdle;
      ctx.lineWidth = isLarge ? 1.45 : 1.1;
      ctx.beginPath();
      ctx.arc(cx, cy, R, 0, Math.PI * 2);
      ctx.stroke();

      // 3. Fibonacci continent point cloud
      const dotBase = isLarge ? 1.8 : 1.15;
      const dotFront = isLarge ? 2.35 : 1.5;
      for (let i = 0; i < SPHERE_DOTS.length; i++) {
        const d = SPHERE_DOTS[i];
        const p = this.project3D(d.x, d.y, d.z, cx, cy, R, cyaw, syaw, cpitch, spitch);
        if (p.z < -0.05) continue;
        if (!d.land) {
          if (p.z > 0.2 && i % 3 === 0) {
            ctx.fillStyle = pal.oceanDot;
            ctx.fillRect(p.sx, p.sy, isLarge ? 1.35 : 1.0, isLarge ? 1.35 : 1.0);
          }
          continue;
        }
        ctx.fillStyle = this.connected
          ? (p.z > 0.5 ? pal.landFrontConn : pal.landBackConn)
          : (p.z > 0.5 ? pal.landFrontIdle : pal.landBackIdle);
        ctx.beginPath();
        ctx.arc(p.sx, p.sy, p.z > 0.58 ? dotFront : dotBase, 0, Math.PI * 2);
        ctx.fill();
      }

      // 4. Geodesic Cyber Shield cage (subtle in 3D/Orbit, bold in Shield or Connected)
      if (this.mode === "Shield" || this.connected || isLarge) {
        this.drawGeodesicShield(ctx, cx, cy, R, cyaw, syaw, cpitch, spitch, pal);
      }

      // 5. Interactive country gateway dots (front hemisphere, depth-sorted)
      if (this.nodes.length > 0) {
        const visibleNodes = [];
        for (let i = 0; i < this.nodes.length; i++) {
          const n = this.nodes[i];
          const p = this.project3D(n.ux, n.uy, n.uz, cx, cy, R, cyaw, syaw, cpitch, spitch);
          if (p.z > 0.08) {
            visibleNodes.push({ node: n, sx: p.sx, sy: p.sy, z: p.z });
          }
        }
        visibleNodes.sort((a, b) => a.z - b.z);
        this.projectedNodes = visibleNodes;

        for (let i = 0; i < visibleNodes.length; i++) {
          const item = visibleNodes[i];
          const isHover = item.node.code === this.hoveredIso;
          const isSel = item.node.code === this.selectedIso;
          const baseR = isLarge ? (item.node.hasStreaming ? 3.2 : 2.3) : (item.node.hasStreaming ? 2.0 : 1.5);
          const rad = isHover ? baseR + 2.2 : isSel ? baseR + 1.4 : baseR;

          if (isHover) {
            ctx.fillStyle = "rgba(251,191,36,0.28)";
            ctx.beginPath();
            ctx.arc(item.sx, item.sy, rad + 5, 0, Math.PI * 2);
            ctx.fill();
          }

          ctx.fillStyle = isHover
            ? pal.nodeHover
            : isSel
            ? (this.connected ? "#10B981" : "#38BDF8")
            : item.node.hasStreaming
            ? pal.nodeStream
            : pal.nodeDot;
          ctx.beginPath();
          ctx.arc(item.sx, item.sy, rad, 0, Math.PI * 2);
          ctx.fill();

          if (isHover || isSel) {
            ctx.strokeStyle = pal.nodeStroke;
            ctx.lineWidth = 1.1;
            ctx.stroke();
          }
        }
      }

      // 6. 72-segment elevated great-circle route arc + 6 animated data packets
      if (this.hasOrigin) {
        const uO = this.latLonToUnit(this.originLat, this.originLon);
        const uT = this.latLonToUnit(this.targetLat, this.targetLon);
        const segs = 72;
        const pts = [];

        ctx.beginPath();
        let started = false;
        for (let s = 0; s <= segs; s++) {
          const t = s / segs;
          const ix = uO.x * (1 - t) + uT.x * t;
          const iy = uO.y * (1 - t) + uT.y * t;
          const iz = uO.z * (1 - t) + uT.z * t;
          const len = Math.hypot(ix, iy, iz) || 1;
          const lift = 1 + 0.16 * Math.sin(Math.PI * t);
          const pr = this.project3D((ix / len) * lift, (iy / len) * lift, (iz / len) * lift, cx, cy, R, cyaw, syaw, cpitch, spitch);
          pts.push(pr);
          if (pr.z > -0.14) {
            if (!started) {
              ctx.moveTo(pr.sx, pr.sy);
              started = true;
            } else {
              ctx.lineTo(pr.sx, pr.sy);
            }
          } else {
            started = false;
          }
        }
        ctx.strokeStyle = this.connected ? pal.arcConn : pal.arcIdle;
        ctx.lineWidth = isLarge ? 2.1 : 1.55;
        ctx.stroke();

        // Origin marker
        const pOrig = this.project3D(uO.x, uO.y, uO.z, cx, cy, R, cyaw, syaw, cpitch, spitch);
        if (pOrig.z >= -0.05) {
          ctx.fillStyle = "#F59E0B";
          ctx.strokeStyle = "#FFFFFF";
          ctx.lineWidth = 1.2;
          ctx.beginPath();
          ctx.arc(pOrig.sx, pOrig.sy, isLarge ? 3.8 : 2.8, 0, Math.PI * 2);
          ctx.fill();
          ctx.stroke();
        }

        // 6 animated data packets along the 72-segment great-circle arc
        const packetCount = this.connected ? 6 : 2;
        for (let k = 0; k < packetCount; k++) {
          const frac = (this.phase + k / packetCount) % 1.0;
          const idx = Math.min(pts.length - 1, Math.floor(frac * pts.length));
          const pt = pts[idx];
          if (pt && pt.z > -0.08) {
            ctx.fillStyle = this.connected ? pal.packetConn : pal.packetIdle;
            ctx.beginPath();
            ctx.arc(pt.sx, pt.sy, isLarge ? 3.2 : 2.3, 0, Math.PI * 2);
            ctx.fill();
          }
        }
      }

      // 7. Target beacon
      const uTarget = this.latLonToUnit(this.targetLat, this.targetLon);
      const pTarget = this.project3D(uTarget.x, uTarget.y, uTarget.z, cx, cy, R, cyaw, syaw, cpitch, spitch);
      if (pTarget.z >= -0.12) {
        this.drawBeacon(ctx, pTarget.sx, pTarget.sy, isLarge);
      }

      // 8. Front-hemisphere counter-rotating orbital rings (wrapping in front of globe!)
      this.drawOrbitalRing3D(ctx, cx, cy, R, 1.24, 0.55, 0.35, spinA, this.connected ? pal.ringAConn : pal.ringAIdle, ringW, true, cyaw, syaw, cpitch, spitch);
      this.drawOrbitalRing3D(ctx, cx, cy, R, 1.18, -0.68, -0.45, spinB, this.connected ? pal.ringBConn : pal.ringBIdle, ringW * 0.9, true, cyaw, syaw, cpitch, spitch);
      if (ringStrong || isLarge) {
        this.drawOrbitalRing3D(ctx, cx, cy, R, 1.30, 1.12, -0.22, spinC, this.connected ? pal.ringCConn : pal.ringCIdle, ringW * 0.75, true, cyaw, syaw, cpitch, spitch);
      }

      ctx.restore();
    }

    renderFlat2D(ctx, w, h, pal) {
      const padX = Math.max(10, w * 0.03);
      const padY = Math.max(8, h * 0.05);
      const mapX = (lon) => ((lon + 180) / 360) * (w - padX * 2) + padX;
      const mapY = (lat) => ((84 - lat) / 146) * (h - padY * 2) + padY;
      const isLarge = w > 420;

      // Subtle latitude/longitude grid
      ctx.strokeStyle = pal.mapGrid;
      ctx.lineWidth = 0.7;
      for (let lon = -120; lon <= 120; lon += 60) {
        const gx = mapX(lon);
        ctx.beginPath();
        ctx.moveTo(gx, padY);
        ctx.lineTo(gx, h - padY);
        ctx.stroke();
      }
      for (let lat = -30; lat <= 60; lat += 30) {
        const gy = mapY(lat);
        ctx.beginPath();
        ctx.moveTo(padX, gy);
        ctx.lineTo(w - padX, gy);
        ctx.stroke();
      }

      ctx.fillStyle = pal.mapLand;
      ctx.strokeStyle = pal.mapStroke;
      ctx.lineWidth = 0.9;
      for (let i = 0; i < CONTINENT_POLYS.length; i++) {
        const poly = CONTINENT_POLYS[i];
        ctx.beginPath();
        for (let k = 0; k < poly.length; k++) {
          const px = mapX(poly[k][0]);
          const py = mapY(poly[k][1]);
          if (k === 0) ctx.moveTo(px, py);
          else ctx.lineTo(px, py);
        }
        ctx.closePath();
        ctx.fill();
        ctx.stroke();
      }

      // Interactive 2D country dots
      for (let i = 0; i < this.nodes.length; i++) {
        const n = this.nodes[i];
        const sx = mapX(n.lon);
        const sy = mapY(n.lat);
        this.projectedNodes.push({ node: n, sx, sy, z: 1 });
        const isHover = n.code === this.hoveredIso;
        const isSel = n.code === this.selectedIso;
        const r = isHover ? (isLarge ? 5.2 : 3.6) : isSel ? (isLarge ? 4.2 : 3.0) : (isLarge ? 2.6 : 1.7);
        ctx.fillStyle = isHover ? pal.nodeHover : isSel ? "#10B981" : n.hasStreaming ? pal.nodeStream : pal.nodeDot;
        ctx.beginPath();
        ctx.arc(sx, sy, r, 0, Math.PI * 2);
        ctx.fill();
      }

      const tx = mapX(this.targetLon);
      const ty = mapY(this.targetLat);
      if (this.hasOrigin) {
        const ox = mapX(this.originLon);
        const oy = mapY(this.originLat);
        const ctrlX = (ox + tx) * 0.5;
        const ctrlY = Math.min(oy, ty) - Math.min(48, h * 0.16);
        ctx.strokeStyle = this.connected ? pal.arcConn : pal.arcIdle;
        ctx.lineWidth = isLarge ? 2.0 : 1.4;
        ctx.beginPath();
        ctx.moveTo(ox, oy);
        ctx.quadraticCurveTo(ctrlX, ctrlY, tx, ty);
        ctx.stroke();

        // 6 animated packets on quadratic Bézier in 2D mode
        const packetCount = this.connected ? 6 : 2;
        for (let k = 0; k < packetCount; k++) {
          const t = (this.phase + k / packetCount) % 1.0;
          const omt = 1 - t;
          const bx = omt * omt * ox + 2 * omt * t * ctrlX + t * t * tx;
          const by = omt * omt * oy + 2 * omt * t * ctrlY + t * t * ty;
          ctx.fillStyle = this.connected ? pal.packetConn : pal.packetIdle;
          ctx.beginPath();
          ctx.arc(bx, by, isLarge ? 3.0 : 2.2, 0, Math.PI * 2);
          ctx.fill();
        }

        ctx.fillStyle = "#F59E0B";
        ctx.strokeStyle = "#FFFFFF";
        ctx.lineWidth = 1.2;
        ctx.beginPath();
        ctx.arc(ox, oy, isLarge ? 3.8 : 2.8, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      }
      this.drawBeacon(ctx, tx, ty, isLarge);
    }

    drawBeacon(ctx, x, y, isLarge) {
      const basePulse = isLarge ? 10 : 7;
      const pulse = basePulse + Math.sin(this.phase * Math.PI * 2) * (isLarge ? 4.5 : 3);
      ctx.fillStyle = this.connected ? "rgba(16,185,129,0.28)" : "rgba(56,189,248,0.26)";
      ctx.beginPath();
      ctx.arc(x, y, pulse, 0, Math.PI * 2);
      ctx.fill();

      ctx.fillStyle = this.connected ? "#10B981" : "#38BDF8";
      ctx.strokeStyle = "#FFFFFF";
      ctx.lineWidth = isLarge ? 1.8 : 1.4;
      ctx.beginPath();
      ctx.arc(x, y, isLarge ? 5.2 : 4.0, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();
    }
  }

  window.ShihabGlobeRenderer = ShihabGlobeRenderer;
})();
