// MASTER VPN PRO v1.4.0 — Full-Screen 3D Dashboard Controller
// Engineered by Mehedi Hasan Shihab (sshihabb007)

(function () {
  let dashboard = {
    state: null,
    desktopBridge: null,
    desktopCatalog: null,
    relayCache: { publicProxies: [], ovpnRelays: [] }
  };

  let activeView = "vpn";
  let srvMode = "countries";
  let regionFilter = "ALL";
  let logCatFilter = "ALL";
  let globe = null;
  let lastLiveClockIso = "US";

  function sendBg(type, extra) {
    if (typeof chrome !== "undefined" && chrome.runtime && typeof chrome.runtime.sendMessage === "function") {
      return new Promise((resolve) => {
        chrome.runtime.sendMessage(Object.assign({ type }, extra || {}), (resp) => {
          resolve(resp || { ok: false, error: chrome.runtime.lastError ? chrome.runtime.lastError.message : "No response" });
        });
      });
    }
    return Promise.resolve({ ok: false, error: "Extension runtime unavailable" });
  }

  function isEffectivelyConnected() {
    const st = dashboard.state;
    const db = dashboard.desktopBridge;
    return !!(db && db.connected) || !!(st && st.connected);
  }

  function formatDurationHMS(sec) {
    const s = Math.max(0, Math.floor(sec || 0));
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const r = s % 60;
    return [h, m, r].map((n) => String(n).padStart(2, "0")).join(":");
  }

  function applyTheme(themeMode) {
    const mode = themeMode === "light" ? "light" : "dark";
    document.documentElement.setAttribute("data-theme", mode);
    const btn = document.getElementById("btnDashTheme");
    if (btn) btn.textContent = mode === "dark" ? "☀" : "☾";
    if (globe) globe.setTheme(mode);
  }

  function switchView(viewName) {
    activeView = viewName;
    document.querySelectorAll(".rail-item").forEach((b) => {
      b.classList.toggle("active", b.dataset.view === viewName);
    });
    const map = { vpn: "viewVpn", audit: "viewAudit", settings: "viewSettings", about: "viewAbout" };
    Object.keys(map).forEach((k) => {
      const el = document.getElementById(map[k]);
      if (el) el.classList.toggle("active", k === viewName);
    });
    if (viewName === "audit") renderLogs();
  }

  // Safely render log text with cyan monospace IPv4 chips (zero innerHTML injection)
  function appendTextWithIpChips(container, text) {
    const str = String(text || "");
    const re = /\b(?:\d{1,3}\.){3}\d{1,3}\b/g;
    let last = 0;
    let m;
    while ((m = re.exec(str)) !== null) {
      if (m.index > last) {
        container.appendChild(document.createTextNode(str.slice(last, m.index)));
      }
      const chip = document.createElement("span");
      chip.className = "ip-chip";
      chip.textContent = m[0];
      container.appendChild(chip);
      last = m.index + m[0].length;
    }
    if (last < str.length) {
      container.appendChild(document.createTextNode(str.slice(last)));
    }
  }

  function buildCatalogEntries() {
    const st = dashboard.state || {};
    const includeExt = !!st.showExtendedCatalog;
    const streamingOnly = !!st.streamingModeOnly;

    // Index live relays (Desktop Bridge + Public Proxies) by country code
    const liveMap = new Map();
    const dbCat = dashboard.desktopCatalog;
    if (dbCat && Array.isArray(dbCat.countries)) {
      dbCat.countries.forEach((c) => {
        const cc = String(c.countryShort || "").toUpperCase();
        if (!cc) return;
        liveMap.set(cc, {
          totalServers: c.totalServers || 1,
          bestPingMs: c.bestPingMs || 26,
          sourceLabel: "Desktop MS-SSTP"
        });
      });
    }

    const proxies = (dashboard.relayCache && dashboard.relayCache.publicProxies) || [];
    for (let i = 0; i < proxies.length; i++) {
      const p = proxies[i];
      const cc = String(p.countryShort || "").toUpperCase();
      if (!cc) continue;
      if (!liveMap.has(cc)) {
        liveMap.set(cc, {
          totalServers: 0,
          bestPingMs: p.pingMs || 65,
          sourceLabel: p.protocol || "PAC Proxy"
        });
      }
      const g = liveMap.get(cc);
      if (g.sourceLabel !== "Desktop MS-SSTP") {
        g.totalServers++;
        if ((p.pingMs || 999) < g.bestPingMs) g.bestPingMs = p.pingMs;
      }
    }

    const baseCountries = getShihabCountryList({ includeExtended: includeExt, streamingOnly: streamingOnly, region: "ALL" });
    const merged = baseCountries.map((meta) => {
      const live = liveMap.get(meta.code);
      return {
        countryShort: meta.code,
        countryLong: meta.name,
        cityName: meta.city,
        regionGroup: meta.region,
        lat: meta.lat,
        lon: meta.lon,
        hasStreaming: !!meta.hasStreaming,
        official: !!meta.official,
        totalServers: live ? live.totalServers : 0,
        bestPingMs: live ? live.bestPingMs : null,
        sourceLabel: live ? live.sourceLabel : (meta.official ? "Catalog Hub" : "Extended ISO")
      };
    });

    // Live-relay countries first (lowest ping), then official hubs, then extended alphabetically
    merged.sort((a, b) => {
      const aLive = a.totalServers > 0 ? 0 : 1;
      const bLive = b.totalServers > 0 ? 0 : 1;
      if (aLive !== bLive) return aLive - bLive;
      if (aLive === 0 && (a.bestPingMs || 999) !== (b.bestPingMs || 999)) {
        return (a.bestPingMs || 999) - (b.bestPingMs || 999);
      }
      if (a.official !== b.official) return a.official ? -1 : 1;
      return a.countryLong.localeCompare(b.countryLong);
    });

    return merged;
  }

  function renderUpdateBanner() {
    const st = dashboard.state || {};
    const info = st.updateInfo || {};
    const banner = document.getElementById("dashUpdateBanner");
    if (info.updateAvailable && info.latestVersion) {
      banner.style.display = "flex";
      document.getElementById("dashUpdateMsg").textContent =
        "MASTER VPN PRO v" + info.latestVersion + " is available on GitHub Releases (currently v1.4.0).";
      document.getElementById("dashUpdateLink").href =
        info.releaseUrl || "https://github.com/sshihabb007/MASTER-VPN-PRO/releases/latest";
    } else {
      banner.style.display = "none";
    }

    document.getElementById("dUpdateVerTxt").textContent = info.latestVersion
      ? ("v" + info.latestVersion + (info.updateAvailable ? " (Update Available)" : " (Up to Date)"))
      : "Not checked yet";
    document.getElementById("dUpdateCheckedTxt").textContent = info.checkedAtMs
      ? new Date(info.checkedAtMs).toLocaleTimeString()
      : "—";
    document.getElementById("dUpdateRelLink").href =
      info.releaseUrl || "https://github.com/sshihabb007/MASTER-VPN-PRO/releases/latest";
  }

  function renderAll() {
    const st = dashboard.state || {};
    const db = dashboard.desktopBridge;
    const connected = isEffectivelyConnected();

    applyTheme(st.themeMode || "dark");
    renderUpdateBanner();

    // Determine target / active gateway info
    let cc = st.selectedCountryCode || "AUTO";
    let title = cc === "AUTO" ? "Auto — Fastest Gateway" : resolveShihabCountryMeta(cc).name;
    let sub = db ? "Desktop MS-SSTP Bridge Ready" : "Standalone Fail-Closed PAC Shield";
    let ipShown = (st.currentGeo && st.currentGeo.ipAddress) || "—";
    let protoShown = db ? "MS-SSTP TLS" : "FAIL-CLOSED PAC";
    let pingNum = st.lastPingMs || 24;
    let targetMeta = resolveShihabCountryMeta(cc === "AUTO" ? "US" : cc);
    let targetLat = targetMeta.lat;
    let targetLon = targetMeta.lon;

    if (db && (db.countryShort || db.connected)) {
      cc = db.countryShort || cc;
      title = db.countryLong || resolveShihabCountryMeta(cc).name;
      sub = (db.cityName ? db.cityName + " • " : "") + (db.endpoint || "MS-SSTP TLS");
      ipShown = db.ipAddress || ipShown;
      protoShown = db.protocol || "MS-SSTP TLS";
      pingNum = db.pingMs || pingNum;
      targetLat = Number(db.latitude || targetLat);
      targetLon = Number(db.longitude || targetLon);
      targetMeta = resolveShihabCountryMeta(cc);
    } else if (st.activeNode) {
      cc = st.activeNode.countryShort || cc;
      title = st.activeNode.countryLong || title;
      sub = (st.activeNode.cityName ? st.activeNode.cityName + " • " : "") + st.activeNode.host + ":" + st.activeNode.port;
      ipShown = connected && st.currentGeo && st.currentGeo.ipAddress ? st.currentGeo.ipAddress : st.activeNode.host;
      protoShown = st.activeNode.protocol || "PAC PROXY";
      pingNum = connected && st.lastPingMs ? st.lastPingMs : (st.activeNode.pingMs || pingNum);
      targetLat = Number(st.activeNode.lat || targetLat);
      targetLon = Number(st.activeNode.lon || targetLon);
      targetMeta = resolveShihabCountryMeta(cc === "PV" ? "US" : cc);
    }

    // Top Route Bar
    const orig = st.originGeo;
    const origCc = orig && orig.countryShort ? orig.countryShort : "GL";
    document.getElementById("routeOrigFlag").src = getShihabFlagSvgDataUri(origCc);
    document.getElementById("routeOrigIp").textContent = orig && orig.ipAddress
      ? (orig.ipAddress + " (" + origCc + ")")
      : "Detecting...";

    const exitCc = connected && st.currentGeo && st.currentGeo.countryShort ? st.currentGeo.countryShort : cc;
    document.getElementById("routeExitFlag").src = getShihabFlagSvgDataUri(exitCc);
    document.getElementById("routeExitLabel").textContent = connected ? "VERIFIED EXIT" : "SELECTED TARGET";
    document.getElementById("routeExitIp").textContent = connected
      ? (ipShown + " (" + exitCc + ")")
      : (title + " (" + (cc === "AUTO" ? "AUTO" : cc) + ")");
    const arrow = document.getElementById("routeArrowPill");
    arrow.classList.toggle("connected", connected);
    arrow.textContent = connected ? "══ SHIELDED ══▶" : "──▶";

    // Connect Console
    const orb = document.getElementById("dashPowerOrb");
    orb.classList.toggle("connected", connected);
    document.getElementById("dashOrbSvg").innerHTML = connected
      ? '<rect x="7" y="7" width="10" height="10" rx="2" fill="#FFFFFF" stroke="none"/>'
      : '<path d="M12 3v8M7.05 5.6a7.5 7.5 0 1 0 9.9 0"/>';

    const badge = document.getElementById("dashConnBadge");
    if (db && db.connected) {
      badge.textContent = "● Desktop Protected";
      badge.className = "status-chip protected";
      document.getElementById("dashHeadline").textContent = "Protected via Desktop Tunnel";
    } else if (st.connected) {
      badge.textContent = "● Browser Protected";
      badge.className = "status-chip protected";
      document.getElementById("dashHeadline").textContent = "Browser Shield Active";
    } else if (db) {
      badge.textContent = "● Desktop Bridge Ready";
      badge.className = "status-chip";
      document.getElementById("dashHeadline").textContent = "Ready • Desktop Bridge Online";
    } else {
      badge.textContent = "● Disconnected";
      badge.className = "status-chip";
      document.getElementById("dashHeadline").textContent = "Ready to Shield Browser";
    }
    document.getElementById("dashProtoChip").textContent = protoShown;
    document.getElementById("dashStatusSub").textContent = sub;

    let upSec = 0;
    if (db && db.connected) upSec = db.uptimeSeconds || 0;
    else if (st.connected && st.connectedSinceMs > 0) upSec = (Date.now() - st.connectedSinceMs) / 1000;
    document.getElementById("dashSessionTimer").textContent = formatDurationHMS(upSec);

    const liveSpeed = (db && db.currentMbps) || st.currentThroughputMbps || 0;
    const peakSpeed = (db && db.peakMbps) || st.peakSpeedMbps || 0;
    document.getElementById("dashSpeedMetric").textContent =
      liveSpeed > 0 ? (liveSpeed.toFixed(1) + " / " + peakSpeed.toFixed(1) + " Mbps") : (peakSpeed.toFixed(1) + " Mbps");
    document.getElementById("dashPingMetric").textContent = pingNum + " ms";

    document.getElementById("consoleFlag").src = getShihabFlagSvgDataUri(cc);
    document.getElementById("consoleCountryName").textContent = title;
    document.getElementById("consoleCountrySub").textContent = targetMeta.city + " • " + targetMeta.region;
    document.getElementById("console4kBadge").style.display = targetMeta.hasStreaming ? "inline-flex" : "none";

    // Camera mode pills
    document.querySelectorAll(".cam-pill").forEach((b) => {
      b.classList.toggle("active", b.dataset.cam === (st.globeCameraMode || "3D"));
    });

    // Update 3D Globe
    const entries = buildCatalogEntries();
    if (globe) {
      globe.setMode(st.globeCameraMode || "3D");
      globe.setNodes(entries);
      globe.setRoute(
        orig ? orig.lat : 23.81,
        orig ? orig.lon : 90.41,
        !!orig,
        targetLat,
        targetLon,
        connected,
        cc === "AUTO" ? "" : cc
      );
    }

    // Catalog scope & streaming filter controls
    const scopeBtn = document.getElementById("btnToggleCatalogScope");
    scopeBtn.textContent = st.showExtendedCatalog ? "250 ISO" : "147 Hubs";
    scopeBtn.classList.toggle("active", !!st.showExtendedCatalog);
    document.querySelectorAll("[data-stream]").forEach((b) => {
      const wantStream = b.dataset.stream === "streaming";
      b.classList.toggle("active", wantStream === !!st.streamingModeOnly);
    });

    renderCatalogList(entries);
    renderAuditView(connected, orig, st.currentGeo, protoShown, pingNum, peakSpeed);
    renderSettingsView();
    if (activeView === "audit") renderLogs();
  }

  function renderCatalogList(precomputedEntries) {
    const host = document.getElementById("catListHost");
    host.innerHTML = "";
    const st = dashboard.state || {};
    const q = (document.getElementById("catSearchInput").value || "").trim().toLowerCase();
    document.getElementById("btnClearSearch").style.display = q ? "block" : "none";

    const entries = precomputedEntries || buildCatalogEntries();
    const proxies = (dashboard.relayCache && dashboard.relayCache.publicProxies) || [];
    const ovpns = (dashboard.relayCache && dashboard.relayCache.ovpnRelays) || [];
    const privs = st.privateProxies || [];
    const stats = getShihabCatalogStats();

    document.getElementById("catCountSub").textContent =
      (st.showExtendedCatalog ? stats.total + " ISO Territories" : stats.official + " Official Hubs") +
      " • " + proxies.length + " Proxies • " + ovpns.length + " .ovpn • " + privs.length + " Private";

    if (srvMode === "countries") {
      if (!q && regionFilter === "ALL" && !st.streamingModeOnly) {
        host.appendChild(
          makeCatalogRow({
            iso: "AUTO",
            title: "Auto — Fastest Global Gateway",
            sub: "Dynamic IP Rotation across fastest verified hubs",
            metric: "AUTO",
            selected: st.selectedCountryCode === "AUTO" && !st.selectedNodeId,
            onAction: () => triggerConnect({ countryCode: "AUTO" })
          })
        );
      }
      entries.forEach((h) => {
        if (regionFilter !== "ALL" && h.regionGroup !== regionFilter) return;
        if (
          q &&
          !(
            h.countryLong.toLowerCase().includes(q) ||
            h.countryShort.toLowerCase().includes(q) ||
            h.cityName.toLowerCase().includes(q)
          )
        ) {
          return;
        }
        const sub =
          h.cityName +
          " (" + h.regionGroup + ") • " +
          (h.totalServers > 0 ? h.totalServers + " Live • " + h.sourceLabel : h.sourceLabel);
        host.appendChild(
          makeCatalogRow({
            iso: h.countryShort,
            title: h.countryLong,
            sub,
            metric: h.bestPingMs ? h.bestPingMs + " ms" : h.countryShort,
            has4k: h.hasStreaming,
            isExtended: !h.official,
            selected: st.selectedCountryCode === h.countryShort && !st.selectedNodeId,
            onRowClick: () => selectCountryOnGlobe(h.countryShort),
            onAction: () => triggerConnect({ countryCode: h.countryShort })
          })
        );
      });
    } else if (srvMode === "proxies") {
      proxies.slice(0, 220).forEach((p) => {
        const meta = resolveShihabCountryMeta(p.countryShort);
        if (st.streamingModeOnly && !meta.hasStreaming) return;
        if (regionFilter !== "ALL" && p.regionGroup !== regionFilter) return;
        if (
          q &&
          !(
            p.countryLong.toLowerCase().includes(q) ||
            p.countryShort.toLowerCase().includes(q) ||
            p.host.includes(q) ||
            p.protocol.toLowerCase().includes(q)
          )
        ) {
          return;
        }
        host.appendChild(
          makeCatalogRow({
            iso: p.countryShort,
            title: p.countryLong + " (" + p.protocol + ")",
            sub: p.host + ":" + p.port + " • " + p.cityName + " • " + (p.isp || "Open Relay"),
            metric: (p.pingMs || 45) + " ms",
            has4k: meta.hasStreaming,
            selected: st.selectedNodeId === p.id,
            onAction: () => triggerConnect({ nodeId: p.id })
          })
        );
      });
    } else if (srvMode === "ovpn") {
      ovpns.slice(0, 160).forEach((o) => {
        if (regionFilter !== "ALL" && o.regionGroup !== regionFilter) return;
        if (q && !(o.countryLong.toLowerCase().includes(q) || o.ipAddress.includes(q) || o.countryShort.toLowerCase().includes(q))) {
          return;
        }
        host.appendChild(
          makeCatalogRow({
            iso: o.countryShort,
            title: o.countryLong + " (" + o.hostName + ")",
            sub: o.cityName + " • " + o.ipAddress + " • " + o.speedMbps + " Mbps",
            metric: ".ovpn",
            btnLabel: "Export",
            onAction: () => downloadOvpnBase64(o)
          })
        );
      });
    } else if (srvMode === "private") {
      if (privs.length === 0) {
        const empty = document.createElement("div");
        empty.className = "glass-panel";
        empty.style.padding = "14px";
        empty.style.fontSize = "12px";
        empty.style.color = "var(--text-muted)";
        empty.textContent = "No Private Proxies saved yet. Click '+ Private' above to add your own HTTP, HTTPS, or SOCKS5 endpoint.";
        host.appendChild(empty);
      }
      privs.forEach((p) => {
        const row = makeCatalogRow({
          iso: p.countryShort || "PV",
          title: p.displayName,
          sub: "Private " + p.protocol + " • " + p.host + ":" + p.port + (p.username ? " • Auth" : ""),
          metric: p.protocol,
          selected: st.selectedNodeId === p.id,
          onAction: () => triggerConnect({ nodeId: p.id })
        });
        const del = document.createElement("button");
        del.className = "pill-btn";
        del.style.color = "var(--danger)";
        del.textContent = "✕";
        del.title = "Delete private proxy";
        del.addEventListener("click", async (e) => {
          e.stopPropagation();
          await sendBg("SHIHAB_DELETE_PRIVATE_PROXY", { id: p.id });
          await refreshData();
        });
        row.appendChild(del);
        host.appendChild(row);
      });
    }
  }

  function makeCatalogRow(cfg) {
    const row = document.createElement("div");
    row.className = "cat-row" + (cfg.selected ? " selected" : "");
    if (cfg.onRowClick) {
      row.addEventListener("click", cfg.onRowClick);
    }

    const img = document.createElement("img");
    img.className = "flag-img";
    img.src = getShihabFlagSvgDataUri(cfg.iso);
    img.alt = cfg.iso;

    const info = document.createElement("div");
    info.className = "cat-info";

    const nameLine = document.createElement("div");
    nameLine.className = "cat-name-line";
    const nameTxt = document.createElement("span");
    nameTxt.className = "cat-name-text";
    nameTxt.textContent = cfg.title;
    nameLine.appendChild(nameTxt);
    if (cfg.has4k) {
      const b4k = document.createElement("span");
      b4k.className = "badge-4k";
      b4k.textContent = "4K";
      nameLine.appendChild(b4k);
    }
    if (cfg.isExtended) {
      const bext = document.createElement("span");
      bext.className = "badge-ext";
      bext.textContent = "EXT";
      nameLine.appendChild(bext);
    }

    const subLine = document.createElement("div");
    subLine.className = "cat-sub-line";
    subLine.textContent = cfg.sub;

    info.appendChild(nameLine);
    info.appendChild(subLine);

    const ping = document.createElement("span");
    ping.className = "cat-ping";
    ping.textContent = cfg.metric;

    const btn = document.createElement("button");
    btn.className = "glass-btn sm cyan";
    btn.textContent = cfg.btnLabel || "Connect";
    btn.addEventListener("click", (e) => {
      e.stopPropagation();
      cfg.onAction();
    });

    row.appendChild(img);
    row.appendChild(info);
    row.appendChild(ping);
    row.appendChild(btn);
    return row;
  }

  function renderAuditView(connected, orig, geo, protoShown, pingNum, peakSpeed) {
    const st = dashboard.state || {};
    const exitIso = (geo && geo.countryShort) || (st.activeNode && st.activeNode.countryShort) || "US";
    lastLiveClockIso = exitIso;
    const meta = resolveShihabCountryMeta(exitIso === "GL" ? "US" : exitIso);

    document.getElementById("auditHeroFlag").src = getShihabFlagSvgDataUri(exitIso);
    document.getElementById("auditHeroIp").textContent = (geo && geo.ipAddress) || "Detecting...";
    document.getElementById("auditHeroLoc").textContent = geo
      ? (geo.city + ", " + geo.countryLong + " (" + geo.countryShort + ")")
      : "Click Verify IP Now to audit current egress.";

    const leakBadge = document.getElementById("auditLeakBadge");
    if (connected && geo && geo.leakDetected) {
      leakBadge.textContent = "IP LEAK WARNING";
      leakBadge.className = "status-chip warn";
    } else if (connected && geo) {
      leakBadge.textContent = "ZERO-LEAK VERIFIED";
      leakBadge.className = "status-chip protected";
    } else {
      leakBadge.textContent = "DIRECT ISP";
      leakBadge.className = "status-chip";
    }
    document.getElementById("auditMismatchBadge").style.display =
      connected && geo && geo.geoMismatch ? "inline-block" : "none";

    tickLiveClock();

    const origCc = orig && orig.countryShort ? orig.countryShort : "GL";
    document.getElementById("auditOrigFlag").src = getShihabFlagSvgDataUri(origCc);
    document.getElementById("auditOrigText").textContent = orig && orig.ipAddress
      ? (orig.ipAddress + " • " + orig.city + ", " + orig.countryShort)
      : "Unknown Origin";

    document.getElementById("auditExitFlag2").src = getShihabFlagSvgDataUri(exitIso);
    document.getElementById("auditExitText").textContent = geo && geo.ipAddress
      ? (geo.ipAddress + " • " + geo.city + ", " + geo.countryShort)
      : "—";

    document.getElementById("tileIsp").textContent = (geo && geo.isp) || "—";
    document.getElementById("tileProvider").textContent = geo && geo.provider ? ("Verified via " + geo.provider) : "4-Provider Race";
    document.getElementById("tileAsn").textContent = (geo && geo.asn) || "—";
    document.getElementById("tileRouting").textContent = protoShown;
    document.getElementById("tileSpeedSummary").textContent =
      peakSpeed.toFixed(1) + " Mbps Peak • " + pingNum + " ms / " + (st.lastJitterMs || 2) + " ms Jitter";

    const rtcEl = document.getElementById("tileWebRtc");
    const rtcActive = st.webRtcShield !== false;
    rtcEl.textContent = rtcActive ? (connected ? "SHIELDED" : "ARMED") : "DISABLED";
    rtcEl.style.color = rtcActive ? "var(--emerald)" : "var(--amber)";
    document.getElementById("auditTzLabel").textContent = meta.tz + " • " + formatShihabUtcOffset(meta.utcOffset);
  }

  function tickLiveClock() {
    const el = document.getElementById("auditLiveClock");
    if (el) {
      el.textContent = formatShihabCountryClock(lastLiveClockIso === "GL" ? "US" : lastLiveClockIso);
    }
  }

  function renderLogs() {
    const host = document.getElementById("dashLogsHost");
    host.innerHTML = "";
    const logs = ((dashboard.state && dashboard.state.logs) || []).slice().reverse();
    logs.forEach((l) => {
      if (logCatFilter !== "ALL" && l.cat !== logCatFilter) return;
      const row = document.createElement("div");
      row.className = "log-row";

      const tone = document.createElement("span");
      const tCls = l.tone === "warn" || l.tone === "error" ? "warn" : l.tone === "ok" ? "ok" : "info";
      tone.className = "log-tone " + tCls;
      tone.textContent = tCls.toUpperCase();

      const ts = document.createElement("span");
      ts.className = "log-time mono";
      ts.textContent = l.ts + (l.countryTs ? " (" + (l.iso || "LOC") + " " + l.countryTs + ")" : "");

      const cat = document.createElement("span");
      cat.className = "log-cat-pill";
      cat.textContent = "[" + l.cat + "]";

      const msgSpan = document.createElement("span");
      appendTextWithIpChips(msgSpan, l.msg);

      row.appendChild(tone);
      row.appendChild(ts);
      row.appendChild(cat);
      row.appendChild(msgSpan);
      host.appendChild(row);
    });
  }

  function renderSettingsView() {
    const st = dashboard.state || {};
    document.getElementById("dSelEngine").value = st.enginePreference || "auto";
    document.getElementById("dChkDynRot").checked = st.dynamicIpRotation !== false;
    document.getElementById("dChkWebRtc").checked = st.webRtcShield !== false;
    document.getElementById("dChkBypassLan").checked = st.bypassLan !== false;
    document.getElementById("dChkAutoStartup").checked = !!st.autoConnectOnStartup;
    document.getElementById("dChkTabCutoff").checked = !!st.autoCutoffOnTabClose;
    document.getElementById("dChkRestoreStartup").checked = st.restoreDirectOnStartup !== false;
    document.getElementById("dSelTheme").value = st.themeMode || "dark";
    document.getElementById("dSelCam").value = st.globeCameraMode || "3D";

    const bypassEl = document.getElementById("dTxtBypass");
    if (document.activeElement !== bypassEl) {
      bypassEl.value = (st.bypassDomains || []).join(", ");
    }

    const chips = document.getElementById("bypassChipsHost");
    chips.innerHTML = "";
    (st.bypassDomains || []).forEach((dom) => {
      const chip = document.createElement("span");
      chip.className = "domain-chip mono";
      chip.appendChild(document.createTextNode(dom));
      const rm = document.createElement("button");
      rm.textContent = "✕";
      rm.title = "Remove " + dom;
      rm.addEventListener("click", async () => {
        await sendBg("SHIHAB_TOGGLE_BYPASS_DOMAIN", { domain: dom });
        await refreshData();
      });
      chip.appendChild(rm);
      chips.appendChild(chip);
    });
  }

  function downloadOvpnBase64(item) {
    try {
      const bin = atob(item.ovpnBase64);
      const blob = new Blob([bin], { type: "application/x-openvpn-profile" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = "MasterVpnPro_" + item.countryShort + "_" + item.ipAddress + ".ovpn";
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1500);
    } catch (_e) {}
  }

  async function selectCountryOnGlobe(iso) {
    await sendBg("SHIHAB_UPDATE_SETTINGS", { patch: { selectedCountryCode: iso } });
    await refreshData();
  }

  async function triggerConnect(target) {
    document.getElementById("dashHeadline").textContent = "Negotiating Shield Route...";
    document.getElementById("dashStatusSub").textContent = "Probing verified low-latency gateway...";
    const res = await sendBg("SHIHAB_CONNECT", { target: target || {} });
    await refreshData();
    if (!res.ok) {
      document.getElementById("dashStatusSub").textContent = "Warning: " + res.error;
    }
  }

  async function refreshData() {
    const res = await sendBg("SHIHAB_GET_DASHBOARD");
    if (res && res.ok) {
      dashboard = res;
      renderAll();
    }
  }

  document.addEventListener("DOMContentLoaded", async () => {
    const tooltip = document.getElementById("globeTooltip");
    globe = new window.ShihabGlobeRenderer(document.getElementById("dashGlobeCanvas"), {
      onHoverCountry: (meta, x, y) => {
        if (!meta) {
          tooltip.style.display = "none";
          return;
        }
        document.getElementById("ttFlag").src = getShihabFlagSvgDataUri(meta.code);
        document.getElementById("ttTitle").textContent = meta.name + " (" + meta.code + ")" + (meta.hasStreaming ? " • 4K" : "");
        document.getElementById("ttSub").textContent = meta.city + " • Click to select • Double-click to connect";
        tooltip.style.left = Math.max(12, Math.min(x, tooltip.parentElement.clientWidth - 260)) + "px";
        tooltip.style.top = Math.max(32, y) + "px";
        tooltip.style.display = "flex";
      },
      onSelectCountry: (iso) => {
        selectCountryOnGlobe(iso);
      },
      onConnectCountry: (iso) => {
        triggerConnect({ countryCode: iso });
      }
    });

    await refreshData();

    document.querySelectorAll(".rail-item").forEach((b) => {
      b.addEventListener("click", () => switchView(b.dataset.view));
    });

    document.getElementById("btnDashTheme").addEventListener("click", async () => {
      const next = (dashboard.state && dashboard.state.themeMode === "light") ? "dark" : "light";
      await sendBg("SHIHAB_UPDATE_SETTINGS", { patch: { themeMode: next } });
      await refreshData();
    });

    document.getElementById("btnDashRefresh").addEventListener("click", async () => {
      document.getElementById("dashStatusSub").textContent = "Syncing global open proxies & Desktop Bridge...";
      await sendBg("SHIHAB_REFRESH_CATALOG");
      await refreshData();
    });

    document.querySelectorAll(".cam-pill").forEach((b) => {
      b.addEventListener("click", async () => {
        await sendBg("SHIHAB_UPDATE_SETTINGS", { patch: { globeCameraMode: b.dataset.cam } });
        await refreshData();
      });
    });

    document.getElementById("dashPowerOrb").addEventListener("click", async () => {
      if (isEffectivelyConnected()) {
        document.getElementById("dashHeadline").textContent = "Disconnecting...";
        await sendBg("SHIHAB_DISCONNECT");
        await refreshData();
      } else {
        await triggerConnect({});
      }
    });

    document.getElementById("btnDashRotateIp").addEventListener("click", async () => {
      document.getElementById("dashStatusSub").textContent = "Rotating gateway IP...";
      const r = await sendBg("SHIHAB_ROTATE_IP");
      await refreshData();
      if (!r.ok) document.getElementById("dashStatusSub").textContent = r.error;
    });

    document.getElementById("btnQuickVerifyIp").addEventListener("click", async () => {
      document.getElementById("routeExitIp").textContent = "Verifying...";
      await sendBg("SHIHAB_VERIFY_GEOIP");
      await refreshData();
    });

    // Catalog filters
    document.getElementById("btnToggleCatalogScope").addEventListener("click", async () => {
      const next = !(dashboard.state && dashboard.state.showExtendedCatalog);
      await sendBg("SHIHAB_UPDATE_SETTINGS", { patch: { showExtendedCatalog: next } });
      await refreshData();
    });

    document.querySelectorAll("[data-stream]").forEach((b) => {
      b.addEventListener("click", async () => {
        await sendBg("SHIHAB_UPDATE_SETTINGS", { patch: { streamingModeOnly: b.dataset.stream === "streaming" } });
        await refreshData();
      });
    });

    document.querySelectorAll("[data-srvmode]").forEach((b) => {
      b.addEventListener("click", () => {
        srvMode = b.dataset.srvmode;
        document.querySelectorAll("[data-srvmode]").forEach((x) => x.classList.toggle("active", x === b));
        renderCatalogList();
      });
    });

    document.querySelectorAll("[data-reg]").forEach((b) => {
      b.addEventListener("click", () => {
        regionFilter = b.dataset.reg;
        document.querySelectorAll("[data-reg]").forEach((x) => x.classList.toggle("active", x === b));
        renderCatalogList();
      });
    });

    document.getElementById("catSearchInput").addEventListener("input", () => renderCatalogList());
    document.getElementById("btnClearSearch").addEventListener("click", () => {
      document.getElementById("catSearchInput").value = "";
      renderCatalogList();
    });

    document.getElementById("btnDashAddPriv").addEventListener("click", () => {
      const d = document.getElementById("dashPrivDrawer");
      d.style.display = d.style.display === "none" ? "flex" : "none";
    });

    document.getElementById("btnDashSavePriv").addEventListener("click", async () => {
      const r = await sendBg("SHIHAB_SAVE_PRIVATE_PROXY", {
        proxy: {
          title: document.getElementById("dPrivTitle").value,
          scheme: document.getElementById("dPrivScheme").value,
          host: document.getElementById("dPrivHost").value,
          port: document.getElementById("dPrivPort").value,
          countryShort: document.getElementById("dPrivCc").value || "PV",
          username: document.getElementById("dPrivUser").value,
          password: document.getElementById("dPrivPass").value
        }
      });
      if (r.ok) {
        document.getElementById("dPrivPass").value = "";
        document.getElementById("dashPrivDrawer").style.display = "none";
        srvMode = "private";
        document.querySelectorAll("[data-srvmode]").forEach((x) => x.classList.toggle("active", x.dataset.srvmode === "private"));
        await refreshData();
      }
    });

    // Audit & Logs controls
    document.getElementById("btnCopyExitIp").addEventListener("click", async () => {
      const ip = document.getElementById("auditHeroIp").textContent;
      if (!ip || ip === "Detecting...") return;
      try {
        await navigator.clipboard.writeText(ip);
        const btn = document.getElementById("btnCopyExitIp");
        btn.textContent = "Copied!";
        setTimeout(() => { btn.textContent = "Copy IP"; }, 1400);
      } catch (_e) {}
    });

    document.getElementById("btnAuditSpeed").addEventListener("click", async () => {
      const btn = document.getElementById("btnAuditSpeed");
      btn.textContent = "Testing...";
      await sendBg("SHIHAB_SPEED_PROBE");
      btn.textContent = "Run Speed Test";
      await refreshData();
    });

    document.getElementById("btnAuditVerify").addEventListener("click", async () => {
      const btn = document.getElementById("btnAuditVerify");
      btn.textContent = "Verifying...";
      await sendBg("SHIHAB_VERIFY_GEOIP");
      btn.textContent = "Verify IP Now";
      await refreshData();
    });

    document.querySelectorAll("#dashLogFilters [data-logcat]").forEach((b) => {
      b.addEventListener("click", () => {
        logCatFilter = b.dataset.logcat;
        document.querySelectorAll("#dashLogFilters [data-logcat]").forEach((x) => x.classList.toggle("active", x === b));
        renderLogs();
      });
    });

    document.getElementById("btnDashClearLogs").addEventListener("click", async () => {
      await sendBg("SHIHAB_CLEAR_LOGS");
      await refreshData();
    });

    // Settings persistence
    const saveSettings = async () => {
      const domains = document.getElementById("dTxtBypass").value
        .split(",")
        .map((s) => s.trim().toLowerCase())
        .filter(Boolean);
      await sendBg("SHIHAB_UPDATE_SETTINGS", {
        patch: {
          enginePreference: document.getElementById("dSelEngine").value,
          dynamicIpRotation: document.getElementById("dChkDynRot").checked,
          webRtcShield: document.getElementById("dChkWebRtc").checked,
          bypassLan: document.getElementById("dChkBypassLan").checked,
          autoConnectOnStartup: document.getElementById("dChkAutoStartup").checked,
          autoCutoffOnTabClose: document.getElementById("dChkTabCutoff").checked,
          restoreDirectOnStartup: document.getElementById("dChkRestoreStartup").checked,
          themeMode: document.getElementById("dSelTheme").value,
          globeCameraMode: document.getElementById("dSelCam").value,
          bypassDomains: domains
        }
      });
      await refreshData();
    };

    ["dSelEngine", "dChkDynRot", "dChkWebRtc", "dChkBypassLan", "dChkAutoStartup", "dChkTabCutoff", "dChkRestoreStartup", "dSelTheme", "dSelCam"].forEach((id) => {
      document.getElementById(id).addEventListener("change", saveSettings);
    });
    document.getElementById("btnDashSaveBypass").addEventListener("click", saveSettings);

    document.getElementById("btnDashCheckUpdate").addEventListener("click", async () => {
      const btn = document.getElementById("btnDashCheckUpdate");
      btn.textContent = "Checking...";
      await sendBg("SHIHAB_CHECK_UPDATE");
      btn.textContent = "Check Update";
      await refreshData();
    });

    // Live 1s clock + session timer, plus 2.5s background sync
    setInterval(() => {
      tickLiveClock();
      const st = dashboard.state;
      const db = dashboard.desktopBridge;
      if (db && db.connected) {
        document.getElementById("dashSessionTimer").textContent = formatDurationHMS((db.uptimeSeconds || 0) + 1);
      } else if (st && st.connected && st.connectedSinceMs > 0) {
        document.getElementById("dashSessionTimer").textContent = formatDurationHMS((Date.now() - st.connectedSinceMs) / 1000);
      }
    }, 1000);
    setInterval(refreshData, 2500);
  });
})();
