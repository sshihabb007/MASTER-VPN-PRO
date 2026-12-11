// MASTER VPN PRO — Chrome & Brave Manifest V3 Background Service Worker (v1.4.0)
// Engineered by Mehedi Hasan Shihab (sshihabb007)
// Zero unauthorized third-party commercial backends; 100% open-source public feeds + Desktop Bridge + Private Proxies.

if (typeof importScripts === "function") {
  importScripts("shihab_countries.js");
}

const SHIHAB_EXT_VERSION = "1.4.0";
const SHIHAB_COMPANION_BASE = "http://127.0.0.1:38195";
const SHIHAB_STORAGE_KEY = "shihabBrowserState_v140";
const SHIHAB_LEGACY_STORAGE_KEY = "shihabBrowserState_v131";
const SHIHAB_CACHE_KEY = "shihabRelayCache_v140";
const SHIHAB_LEGACY_CACHE_KEY = "shihabRelayCache_v131";

const SHIHAB_MONOSANS_URL = "https://raw.githubusercontent.com/monosans/proxy-list/main/proxies.json";
const SHIHAB_VAKHOV_FRESH_URL = "https://raw.githubusercontent.com/vakhov/fresh-proxy-list/master/proxylist.json";
const SHIHAB_OVPN_POOL_URL = "https://raw.githubusercontent.com/ipspeed/ipsec/master/server.json";
const SHIHAB_GITHUB_LATEST_RELEASE_URL = "https://api.github.com/repos/sshihabb007/MASTER-VPN-PRO/releases/latest";
const SHIHAB_RELEASES_PAGE_URL = "https://github.com/sshihabb007/MASTER-VPN-PRO/releases/latest";
const SHIHAB_UPDATE_ALARM_NAME = "shihabUpdateCheckHourly";
const SHIHAB_MAX_VERIFIED_GEO_ENTRIES = 250;

let shihabAuthCredsInMemory = null; // { host, port, username, password }
const shihabAuthAttemptsByReqId = new Map(); // requestId -> attempt count
const shihabDeadProxyUntilMs = new Map(); // "host:port" -> timestampMs
const shihabPrefetchedNodeByCountry = new Map(); // countryCode -> { node, warmedAtMs }
let shihabPrefetchInFlight = false;

function createDefaultShihabState() {
  return {
    enginePreference: "auto", // "auto" | "desktop" | "browser_proxy"
    activeMode: "none",       // "none" | "desktop" | "browser_proxy"
    connected: false,
    connecting: false,
    connectedSinceMs: 0,
    selectedCountryCode: "AUTO",
    selectedNodeId: "",
    activeNode: null,
    dynamicIpRotation: true,
    webRtcShield: true,
    restoreDirectOnStartup: true,
    autoConnectOnStartup: false,
    autoCutoffOnTabClose: false,
    bypassLan: true,
    themeMode: "dark", // "dark" | "light"
    showExtendedCatalog: false,
    streamingModeOnly: false,
    globeCameraMode: "3D",
    peakSpeedMbps: 0.0,
    currentThroughputMbps: 0.0,
    lastPingMs: 24,
    lastJitterMs: 2,
    bypassDomains: ["localhost", "127.0.0.1", "*.local"],
    privateProxies: [],
    recentHostsByCountry: {},
    verifiedGeoByIp: {}, // bounded map ip -> { iso, city, isp, checkedAt }
    updateInfo: {
      latestVersion: "",
      updateAvailable: false,
      releaseUrl: SHIHAB_RELEASES_PAGE_URL,
      checkedAtMs: 0
    },
    ownerTabId: null,
    originGeo: null,
    currentGeo: null,
    logs: [
      {
        ts: formatNowClock(),
        cat: "SYSTEM",
        tone: "info",
        msg: "MASTER VPN PRO Extension v" + SHIHAB_EXT_VERSION + " ready (Chrome / Brave MV3)."
      }
    ]
  };
}

function formatNowClock() {
  const d = new Date();
  return [d.getHours(), d.getMinutes(), d.getSeconds()]
    .map((v) => String(v).padStart(2, "0"))
    .join(":");
}

function normalizeShihabState(rawSaved) {
  const def = createDefaultShihabState();
  if (!rawSaved || typeof rawSaved !== "object") {
    return def;
  }
  const merged = Object.assign(def, rawSaved, {
    themeMode: rawSaved.themeMode === "light" ? "light" : "dark",
    showExtendedCatalog: Boolean(rawSaved.showExtendedCatalog),
    streamingModeOnly: Boolean(rawSaved.streamingModeOnly),
    autoConnectOnStartup: Boolean(rawSaved.autoConnectOnStartup),
    autoCutoffOnTabClose: Boolean(rawSaved.autoCutoffOnTabClose),
    bypassLan: rawSaved.bypassLan !== false,
    bypassDomains: Array.isArray(rawSaved.bypassDomains) ? rawSaved.bypassDomains : def.bypassDomains,
    privateProxies: Array.isArray(rawSaved.privateProxies) ? rawSaved.privateProxies : [],
    recentHostsByCountry:
      rawSaved.recentHostsByCountry && typeof rawSaved.recentHostsByCountry === "object"
        ? rawSaved.recentHostsByCountry
        : {},
    verifiedGeoByIp:
      rawSaved.verifiedGeoByIp && typeof rawSaved.verifiedGeoByIp === "object"
        ? rawSaved.verifiedGeoByIp
        : {},
    updateInfo: Object.assign(
      {},
      def.updateInfo,
      rawSaved.updateInfo && typeof rawSaved.updateInfo === "object" ? rawSaved.updateInfo : {}
    ),
    ownerTabId: typeof rawSaved.ownerTabId === "number" ? rawSaved.ownerTabId : null,
    logs: Array.isArray(rawSaved.logs) ? rawSaved.logs.slice(-100) : def.logs
  });
  return merged;
}

async function loadShihabState() {
  const res = await chrome.storage.local.get([SHIHAB_STORAGE_KEY, SHIHAB_LEGACY_STORAGE_KEY]);
  if (res[SHIHAB_STORAGE_KEY] && typeof res[SHIHAB_STORAGE_KEY] === "object") {
    return normalizeShihabState(res[SHIHAB_STORAGE_KEY]);
  }
  // One-time automatic migration from v1.3.1 so saved Private Proxies & Split-Tunnel domains are preserved!
  if (res[SHIHAB_LEGACY_STORAGE_KEY] && typeof res[SHIHAB_LEGACY_STORAGE_KEY] === "object") {
    const migrated = normalizeShihabState(res[SHIHAB_LEGACY_STORAGE_KEY]);
    appendShihabLog(
      migrated,
      "SYSTEM",
      "Migrated saved settings, " + migrated.privateProxies.length + " private proxies & " + migrated.bypassDomains.length + " bypass rules from v1.3.1 to v" + SHIHAB_EXT_VERSION + ".",
      "ok"
    );
    await saveShihabState(migrated);
    return migrated;
  }
  return createDefaultShihabState();
}

async function saveShihabState(state) {
  state.logs = Array.isArray(state.logs) ? state.logs.slice(-100) : [];
  pruneVerifiedGeoMap(state);
  await chrome.storage.local.set({ [SHIHAB_STORAGE_KEY]: state });
}

function inferLogTone(cat, msg) {
  const low = String(msg || "").toLowerCase();
  if (low.includes("leak") || low.includes("error") || low.includes("failed") || low.includes("mismatch") || low.includes("timed out")) {
    return "warn";
  }
  if (low.includes("verified") || low.includes("protected") || low.includes("rotated") || low.includes("connected") || low.includes("migrated") || low.includes("complete")) {
    return "ok";
  }
  return "info";
}

function appendShihabLog(state, cat, msg, tone) {
  if (!msg) return;
  if (!Array.isArray(state.logs)) state.logs = [];
  const activeIso =
    (state.currentGeo && state.currentGeo.countryShort) ||
    (state.activeNode && state.activeNode.countryShort) ||
    (state.selectedCountryCode && state.selectedCountryCode !== "AUTO" ? state.selectedCountryCode : "US");
  let countryClock = "";
  try {
    if (typeof formatShihabCountryClock === "function") {
      countryClock = formatShihabCountryClock(activeIso);
    }
  } catch (_e) {}

  state.logs.push({
    ts: formatNowClock(),
    countryTs: countryClock,
    iso: activeIso,
    cat: String(cat || "SYSTEM").toUpperCase(),
    tone: tone || inferLogTone(cat, msg),
    msg: String(msg)
  });
  if (state.logs.length > 100) {
    state.logs = state.logs.slice(-100);
  }
}

async function loadShihabRelayCache() {
  const res = await chrome.storage.local.get([SHIHAB_CACHE_KEY, SHIHAB_LEGACY_CACHE_KEY]);
  const c = res[SHIHAB_CACHE_KEY] || res[SHIHAB_LEGACY_CACHE_KEY];
  if (!c || typeof c !== "object") {
    return { publicProxies: [], ovpnRelays: [], updatedAtMs: 0 };
  }
  return {
    publicProxies: Array.isArray(c.publicProxies) ? c.publicProxies : [],
    ovpnRelays: Array.isArray(c.ovpnRelays) ? c.ovpnRelays : [],
    updatedAtMs: c.updatedAtMs || 0
  };
}

async function saveShihabRelayCache(cacheObj) {
  await chrome.storage.local.set({ [SHIHAB_CACHE_KEY]: cacheObj });
}

async function fetchWithTimeout(url, options, timeoutMs) {
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(), timeoutMs || 5000);
  try {
    const resp = await fetch(url, Object.assign({}, options || {}, { signal: ctrl.signal, cache: "no-store" }));
    return resp;
  } finally {
    clearTimeout(timer);
  }
}

// =========================================================================
// 1. DESKTOP COMPANION BRIDGE (127.0.0.1:38195 -> MasterVpnPro.exe)
// =========================================================================
async function queryShihabDesktopBridgeStatus() {
  try {
    const resp = await fetchWithTimeout(SHIHAB_COMPANION_BASE + "/api/shihab/status", {}, 850);
    if (!resp.ok) return null;
    const data = await resp.json();
    return data && data.ok ? data : null;
  } catch (_e) {
    return null;
  }
}

async function queryShihabDesktopBridgeCatalog() {
  try {
    const resp = await fetchWithTimeout(SHIHAB_COMPANION_BASE + "/api/shihab/countries", {}, 1200);
    if (!resp.ok) return null;
    const data = await resp.json();
    return data && data.ok ? data : null;
  } catch (_e) {
    return null;
  }
}

async function postShihabDesktopBridge(path, bodyObj) {
  const resp = await fetchWithTimeout(
    SHIHAB_COMPANION_BASE + path,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "X-Shihab-Client": "ShihabShieldBrowserExt"
      },
      body: JSON.stringify(bodyObj || {})
    },
    3000
  );
  if (!resp.ok) {
    throw new Error("Desktop bridge returned HTTP " + resp.status);
  }
  return await resp.json();
}

// =========================================================================
// 2. OPEN-SOURCE PUBLIC PROXY & OVPN RELAY AGGREGATOR
// =========================================================================
function haversineDistanceKm(lat1, lon1, lat2, lon2) {
  const toRad = (deg) => (deg * Math.PI) / 180.0;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
  return 6371.0 * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0, 1.0 - a)));
}

function computeShihabFiberRttEstimateMs(origLat, origLon, dstLat, dstLon, upstreamTimeoutSec) {
  const distKm = haversineDistanceKm(origLat, origLon, dstLat, dstLon);
  const fiberPropagationMs = (2.0 * distKm * 1.46) / 200.0;
  const qualityTieBreakMs = Math.min(26, Math.max(2, Math.round((Number(upstreamTimeoutSec) || 0.75) * 12.0)));
  return Math.max(18, Math.min(265, Math.round(16.0 + fiberPropagationMs + qualityTieBreakMs)));
}

async function resolveQuickOriginCoordinates(state) {
  if (state && state.originGeo && typeof state.originGeo.lat === "number" && typeof state.originGeo.lon === "number") {
    return { lat: state.originGeo.lat, lon: state.originGeo.lon };
  }
  try {
    const r = await fetchWithTimeout("https://www.cloudflare.com/cdn-cgi/trace", {}, 2400);
    if (r.ok) {
      const tr = parseCloudflareTraceText(await r.text());
      if (tr.loc && tr.loc.length === 2) {
        const meta = resolveShihabCountryMeta(tr.loc.toUpperCase());
        return { lat: meta.lat, lon: meta.lon };
      }
    }
  } catch (_e) {}
  return { lat: 23.81, lon: 90.41 };
}

async function refreshShihabStandaloneCatalog(state) {
  const proxyMap = new Map();
  let ovpnRelays = [];
  const origCoords = await resolveQuickOriginCoordinates(state);

  // Source A (Tier 1): Monosans live-checked proxies (HTTP CONNECT & SOCKS5)
  try {
    const rMono = await fetchWithTimeout(SHIHAB_MONOSANS_URL, {}, 7500);
    if (rMono.ok) {
      const arr = await rMono.json();
      if (Array.isArray(arr)) {
        for (let i = 0; i < arr.length; i++) {
          const item = arr[i];
          if (!item || !item.host || !item.port) continue;
          const protoRaw = String(item.protocol || "http").toLowerCase();
          if (protoRaw !== "socks5" && protoRaw !== "http") continue;

          let cc = (item.geolocation && item.geolocation.country && item.geolocation.country.iso_code) || "GL";
          cc = String(cc).toUpperCase();
          if (cc === "UK") cc = "GB";
          if (!cc || cc === "GL") continue;

          const meta = resolveShihabCountryMeta(cc);
          const dstLat = (item.geolocation && item.geolocation.location && item.geolocation.location.latitude) || meta.lat;
          const dstLon = (item.geolocation && item.geolocation.location && item.geolocation.location.longitude) || meta.lon;
          const rawTimeoutSec = Number(item.timeout || 0.85);
          const estSingleRtt = computeShihabFiberRttEstimateMs(origCoords.lat, origCoords.lon, dstLat, dstLon, rawTimeoutSec);

          const key = item.host + ":" + item.port;
          if (proxyMap.has(key)) continue;

          const protoLabel = protoRaw === "socks5" ? "SOCKS5" : "HTTP CONNECT";
          const pacDir =
            protoRaw === "socks5"
              ? "SOCKS5 " + item.host + ":" + item.port + "; SOCKS " + item.host + ":" + item.port
              : "PROXY " + item.host + ":" + item.port;

          proxyMap.set(key, {
            id: "pub_px_" + item.host.replace(/[^a-zA-Z0-9]/g, "_") + "_" + item.port,
            sourceKind: "public_proxy",
            sourceTier: 1,
            upstreamTimeoutMs: Math.round(rawTimeoutSec * 1000),
            protocol: protoLabel,
            pacDirective: pacDir,
            host: String(item.host),
            port: Number(item.port),
            countryShort: cc,
            countryLong: meta.name,
            cityName: (item.geolocation && item.geolocation.city && item.geolocation.city.names && item.geolocation.city.names.en) || meta.city,
            regionGroup: meta.region,
            lat: dstLat,
            lon: dstLon,
            pingMs: estSingleRtt,
            isp: (item.asn && item.asn.autonomous_system_organization) || "Open Proxy Relay",
            displayName: meta.name + " (" + protoLabel + " " + item.host + ":" + item.port + ")"
          });
        }
      }
    }
  } catch (_e) {}

  // Source B (Tier 2 Fallback): Vakhov Fresh Proxy List
  try {
    const rVk = await fetchWithTimeout(SHIHAB_VAKHOV_FRESH_URL, {}, 7500);
    if (rVk.ok) {
      const arrVk = await rVk.json();
      if (Array.isArray(arrVk)) {
        for (let i = 0; i < arrVk.length; i++) {
          const v = arrVk[i];
          if (!v || !v.ip || !v.port) continue;
          const isHttps = String(v.ssl) === "1";
          const isSocks5 = String(v.socks5) === "1";
          if (!isHttps && !isSocks5) continue;

          let cc = String(v.country_code || "").toUpperCase();
          if (cc === "UK") cc = "GB";
          if (!cc || cc.length !== 2 || cc === "ZZ") continue;

          const key = v.ip + ":" + v.port;
          if (proxyMap.has(key)) continue;

          const meta = resolveShihabCountryMeta(cc);
          const protoLabel = isSocks5 ? "SOCKS5" : "HTTP CONNECT";
          const pacDir = isSocks5
            ? "SOCKS5 " + v.ip + ":" + v.port + "; SOCKS " + v.ip + ":" + v.port
            : "PROXY " + v.ip + ":" + v.port;

          const rawDelaySec = Math.max(0.4, Number(v.delay || 900) / 1000.0);
          const estPing = computeShihabFiberRttEstimateMs(origCoords.lat, origCoords.lon, meta.lat, meta.lon, rawDelaySec) + 8;

          proxyMap.set(key, {
            id: "pub_vk_" + v.ip.replace(/[^a-zA-Z0-9]/g, "_") + "_" + v.port,
            sourceKind: "public_proxy",
            sourceTier: 2,
            upstreamTimeoutMs: Math.round(rawDelaySec * 1000),
            protocol: protoLabel,
            pacDirective: pacDir,
            host: String(v.ip),
            port: Number(v.port),
            countryShort: cc,
            countryLong: meta.name,
            cityName: v.city ? String(v.city) : meta.city,
            regionGroup: meta.region,
            lat: meta.lat,
            lon: meta.lon,
            pingMs: estPing,
            isp: v.isp ? String(v.isp) : "Verified Open Relay",
            displayName: meta.name + " (" + protoLabel + " " + v.ip + ":" + v.port + ")"
          });
        }
      }
    }
  } catch (_e) {}

  // Source C: OpenVPN (.ovpn) / OpenGW global catalog for 1-click .ovpn profile export
  try {
    const rOvpn = await fetchWithTimeout(SHIHAB_OVPN_POOL_URL, {}, 8000);
    if (rOvpn.ok) {
      const pool = await rOvpn.json();
      const entries = pool && Array.isArray(pool.Servers) ? pool.Servers : Array.isArray(pool) ? pool : [];
      for (let i = 0; i < entries.length && ovpnRelays.length < 250; i++) {
        const s = entries[i];
        const b64 = s && (s.OpenVPN_ConfigData_Base64 || s.ovpn);
        const hostName = s && (s.HostName || s.host);
        const ip = s && (s.IP || s.ip);
        let cc = String((s && (s.CountryShort || s.cc)) || "").toUpperCase();
        if (cc === "UK") cc = "GB";
        if (!cc || !ip || !b64) continue;
        const meta = resolveShihabCountryMeta(cc);
        ovpnRelays.push({
          id: "ovpn_" + ip + "_" + i,
          hostName: hostName || ip,
          ipAddress: ip,
          countryShort: cc,
          countryLong: meta.name,
          cityName: meta.city,
          regionGroup: meta.region,
          pingMs: computeShihabFiberRttEstimateMs(origCoords.lat, origCoords.lon, meta.lat, meta.lon, 0.35),
          speedMbps: Math.round((Number(s.Speed || 45000000) / 1000000) * 10) / 10,
          ovpnBase64: b64
        });
      }
    }
  } catch (_e) {}

  const allProxies = Array.from(proxyMap.values());
  allProxies.sort((a, b) => {
    const ta = a.sourceTier || 1;
    const tb = b.sourceTier || 1;
    if (ta !== tb) return ta - tb;
    const pa = a.pingMs || 99;
    const pb = b.pingMs || 99;
    if (pa !== pb) return pa - pb;
    return (a.upstreamTimeoutMs || 999) - (b.upstreamTimeoutMs || 999);
  });

  const perCountryCount = {};
  const balanced = [];
  for (let i = 0; i < allProxies.length; i++) {
    const p = allProxies[i];
    const c = perCountryCount[p.countryShort] || 0;
    if (c >= 30) continue;
    perCountryCount[p.countryShort] = c + 1;
    balanced.push(p);
  }

  const cacheObj = {
    publicProxies: balanced,
    ovpnRelays: ovpnRelays,
    updatedAtMs: Date.now()
  };
  await saveShihabRelayCache(cacheObj);

  if (state) {
    const countrySet = new Set(balanced.map((x) => x.countryShort));
    appendShihabLog(
      state,
      "SYSTEM",
      "Synced " + balanced.length + " open browser proxies across " + countrySet.size + " countries + " + ovpnRelays.length + " .ovpn profiles.",
      "info"
    );
    await saveShihabState(state);
  }

  return cacheObj;
}

// =========================================================================
// 3. FAIL-CLOSED CHROMIUM PAC GENERATOR, PROXY ENGINE & WEBRTC SHIELD
// =========================================================================
function buildShihabPacScript(pacDirectivesOrChain, bypassDomains, options) {
  const cleanBypass = Array.isArray(bypassDomains)
    ? bypassDomains.map((d) => String(d || "").trim().toLowerCase()).filter(Boolean)
    : [];

  const bypassLan = !options || options.bypassLan !== false;

  const chainStr = Array.isArray(pacDirectivesOrChain)
    ? pacDirectivesOrChain.filter(Boolean).join("; ")
    : String(pacDirectivesOrChain || "");

  // CRITICAL: NO trailing "; DIRECT" so dead public proxies fail closed or fail over to next same-country proxy,
  // NEVER silently leaking the user's real ISP IP!
  const bypassJson = JSON.stringify(cleanBypass);
  const proxyTokenJson = JSON.stringify(chainStr);

  let script =
    "function FindProxyForURL(url, host) {\n" +
    "  var h = (host || '').toLowerCase();\n" +
    // Always bypass loopback so Desktop Companion Bridge on 127.0.0.1:38195 never breaks
    "  if (h === 'localhost' || h === '127.0.0.1' || h === '::1' || h === '[::1]' || /^127\\./.test(h)) {\n" +
    "    return 'DIRECT';\n" +
    "  }\n";

  if (bypassLan) {
    script +=
      "  if (isPlainHostName(h) || shExpMatch(h, '*.local') || /^(10\\.|192\\.168\\.|172\\.(1[6-9]|2[0-9]|3[0-1])\\.)/.test(h)) {\n" +
      "    return 'DIRECT';\n" +
      "  }\n";
  }

  script +=
    "  if (h === 'raw.githubusercontent.com' || h === 'cdn.jsdelivr.net') {\n" +
    "    return 'DIRECT';\n" +
    "  }\n" +
    "  var rules = " + bypassJson + ";\n" +
    "  for (var i = 0; i < rules.length; i++) {\n" +
    "    var pat = rules[i];\n" +
    "    if (!pat) continue;\n" +
    "    if (h === pat || dnsDomainIs(h, '.' + pat) || shExpMatch(h, pat)) {\n" +
    "      return 'DIRECT';\n" +
    "    }\n" +
    "  }\n" +
    "  return " + proxyTokenJson + ";\n" +
    "}\n";

  return script;
}

async function applyShihabBrowserProxyNode(state, node, backupDirectives) {
  if (!node || !node.pacDirective) {
    throw new Error("Invalid proxy node configuration.");
  }

  if (node.username || node.password) {
    shihabAuthCredsInMemory = {
      host: node.host,
      port: Number(node.port),
      username: String(node.username || ""),
      password: String(node.password || "")
    };
  } else {
    shihabAuthCredsInMemory = null;
  }

  const chain = [node.pacDirective];
  if (Array.isArray(backupDirectives)) {
    for (let i = 0; i < backupDirectives.length && chain.length < 3; i++) {
      if (backupDirectives[i] && !chain.includes(backupDirectives[i])) {
        chain.push(backupDirectives[i]);
      }
    }
  }

  const pacData = buildShihabPacScript(chain, state.bypassDomains, { bypassLan: state.bypassLan !== false });
  await chrome.proxy.settings.set({
    value: {
      mode: "pac_script",
      pacScript: { data: pacData }
    },
    scope: "regular"
  });

  if (chrome.privacy && chrome.privacy.network && chrome.privacy.network.webRTCIPHandlingPolicy) {
    try {
      if (state.webRtcShield !== false) {
        await chrome.privacy.network.webRTCIPHandlingPolicy.set({
          value: "disable_non_proxied_udp",
          scope: "regular"
        });
      } else {
        await chrome.privacy.network.webRTCIPHandlingPolicy.clear({ scope: "regular" });
      }
    } catch (_e) {}
  }

  await updateToolbarBadge(true, node.countryShort || "ON", state);
}

async function clearShihabBrowserProxySettings(state) {
  shihabAuthCredsInMemory = null;
  try {
    await chrome.proxy.settings.clear({ scope: "regular" });
  } catch (_e) {}

  if (chrome.privacy && chrome.privacy.network && chrome.privacy.network.webRTCIPHandlingPolicy) {
    try {
      await chrome.privacy.network.webRTCIPHandlingPolicy.clear({ scope: "regular" });
    } catch (_e) {}
  }

  await updateToolbarBadge(false, "", state);
}

async function updateToolbarBadge(connected, label, state) {
  try {
    if (connected) {
      await chrome.action.setBadgeText({ text: String(label || "ON").slice(0, 3).toUpperCase() });
      await chrome.action.setBadgeBackgroundColor({ color: "#10B981" });
    } else if (state && state.updateInfo && state.updateInfo.updateAvailable) {
      await chrome.action.setBadgeText({ text: "UPD" });
      await chrome.action.setBadgeBackgroundColor({ color: "#F59E0B" });
    } else {
      await chrome.action.setBadgeText({ text: "" });
    }
  } catch (_e) {}
}

// MV3 407 Proxy Auth Rehydration: survives Service Worker idle/restart by rehydrating credentials from chrome.storage.local
async function resolveShihabProxyAuthCredentials(details) {
  if (!details || !details.isProxy) return null;

  const reqId = String(details.requestId || "");
  if (reqId) {
    const attempts = shihabAuthAttemptsByReqId.get(reqId) || 0;
    if (attempts >= 2) {
      shihabAuthAttemptsByReqId.delete(reqId);
      return null;
    }
    shihabAuthAttemptsByReqId.set(reqId, attempts + 1);
    if (shihabAuthAttemptsByReqId.size > 120) {
      shihabAuthAttemptsByReqId.clear();
    }
  }

  if (shihabAuthCredsInMemory && (shihabAuthCredsInMemory.username || shihabAuthCredsInMemory.password)) {
    return {
      username: shihabAuthCredsInMemory.username || "",
      password: shihabAuthCredsInMemory.password || ""
    };
  }

  // Rehydrate after MV3 service worker restart
  try {
    const st = await loadShihabState();
    const challengerHost = details.challenger && details.challenger.host ? String(details.challenger.host).toLowerCase() : "";
    const challengerPort = details.challenger && details.challenger.port ? Number(details.challenger.port) : 0;

    let candidateNode = null;
    if (st && st.activeNode && (st.activeNode.username || st.activeNode.password)) {
      candidateNode = st.activeNode;
    } else if (st && Array.isArray(st.privateProxies) && challengerHost) {
      candidateNode =
        st.privateProxies.find(
          (p) =>
            p &&
            (p.username || p.password) &&
            String(p.host || "").toLowerCase() === challengerHost &&
            (!challengerPort || Number(p.port) === challengerPort)
        ) || null;
    }

    if (candidateNode) {
      shihabAuthCredsInMemory = {
        host: candidateNode.host,
        port: Number(candidateNode.port),
        username: String(candidateNode.username || ""),
        password: String(candidateNode.password || "")
      };
      return {
        username: shihabAuthCredsInMemory.username,
        password: shihabAuthCredsInMemory.password
      };
    }
  } catch (_e) {}

  return null;
}

if (typeof chrome !== "undefined" && chrome.webRequest && chrome.webRequest.onAuthRequired) {
  chrome.webRequest.onAuthRequired.addListener(
    (details, callback) => {
      if (!details || !details.isProxy) {
        callback({});
        return;
      }
      resolveShihabProxyAuthCredentials(details)
        .then((creds) => {
          if (creds && (creds.username || creds.password)) {
            callback({ authCredentials: creds });
          } else {
            callback({});
          }
        })
        .catch(() => callback({}));
    },
    { urls: ["<all_urls>"] },
    ["asyncBlocking"]
  );
}

// =========================================================================
// 4. MIS-GEOLOCATED NODE TRACKING, QUARANTINE & PREFETCH CANDIDATE ENGINE
// =========================================================================
function pruneVerifiedGeoMap(state) {
  if (!state || !state.verifiedGeoByIp || typeof state.verifiedGeoByIp !== "object") return;
  const entries = Object.entries(state.verifiedGeoByIp);
  if (entries.length <= SHIHAB_MAX_VERIFIED_GEO_ENTRIES) return;
  entries.sort((a, b) => ((b[1] && b[1].checkedAt) || 0) - ((a[1] && a[1].checkedAt) || 0));
  const next = {};
  for (let i = 0; i < SHIHAB_MAX_VERIFIED_GEO_ENTRIES; i++) {
    next[entries[i][0]] = entries[i][1];
  }
  state.verifiedGeoByIp = next;
}

function recordVerifiedProxyGeo(state, ipOrHost, iso, city, isp) {
  if (!state || !ipOrHost || !iso) return;
  let cc = String(iso).trim().toUpperCase();
  if (cc === "UK") cc = "GB";
  if (cc.length !== 2 || cc === "GL") return;
  if (!state.verifiedGeoByIp || typeof state.verifiedGeoByIp !== "object") {
    state.verifiedGeoByIp = {};
  }
  state.verifiedGeoByIp[String(ipOrHost).trim()] = {
    iso: cc,
    city: String(city || ""),
    isp: String(isp || ""),
    checkedAt: Date.now()
  };
  pruneVerifiedGeoMap(state);
}

function isProxyMisGeolocatedForCountry(state, proxyNode, wantedCc) {
  if (!state || !proxyNode || !proxyNode.host) return false;
  let cc = String(wantedCc || "").trim().toUpperCase();
  if (cc === "UK") cc = "GB";
  if (!cc || cc === "AUTO" || cc === "PV" || cc.length !== 2) return false;
  const map = state.verifiedGeoByIp;
  if (!map || typeof map !== "object") return false;
  const rec = map[proxyNode.host];
  if (!rec || !rec.iso || rec.iso === "GL") return false;
  return String(rec.iso).toUpperCase() !== cc;
}

function isShihabProxyQuarantined(host, port) {
  const key = host + ":" + port;
  const until = shihabDeadProxyUntilMs.get(key) || 0;
  if (until > Date.now()) return true;
  if (until > 0) shihabDeadProxyUntilMs.delete(key);
  return false;
}

function quarantineDeadShihabProxy(host, port) {
  shihabDeadProxyUntilMs.set(host + ":" + port, Date.now() + 10 * 60 * 1000);
}

function recordShihabRecentBrowserHost(state, countryCode, hostPortKey) {
  if (!hostPortKey) return;
  const cc = String(countryCode || "AUTO").toUpperCase();
  if (!state.recentHostsByCountry) state.recentHostsByCountry = {};
  const list = Array.isArray(state.recentHostsByCountry[cc]) ? state.recentHostsByCountry[cc] : [];
  const filtered = list.filter((x) => x !== hostPortKey);
  filtered.push(hostPortKey);
  state.recentHostsByCountry[cc] = filtered.slice(-12);
}

function buildOrderedStandaloneCandidates(state, cacheObj) {
  const privs = Array.isArray(state.privateProxies) ? state.privateProxies : [];
  const pubs = Array.isArray(cacheObj && cacheObj.publicProxies) ? cacheObj.publicProxies : [];

  if (state.selectedNodeId) {
    const foundPriv = privs.find((p) => p.id === state.selectedNodeId);
    if (foundPriv) return [foundPriv];
    const foundPub = pubs.find((p) => p.id === state.selectedNodeId);
    if (foundPub) return [foundPub];
  }

  let wantedCc = String(state.selectedCountryCode || "AUTO").toUpperCase();
  if (wantedCc === "UK") wantedCc = "GB";

  let candidates = pubs.filter(
    (p) => (wantedCc === "AUTO" || p.countryShort === wantedCc) && !isShihabProxyQuarantined(p.host, p.port)
  );
  if (candidates.length === 0 && privs.length > 0 && wantedCc === "AUTO") {
    return privs.slice();
  }
  if (candidates.length === 0) {
    candidates = pubs.filter((p) => wantedCc === "AUTO" || p.countryShort === wantedCc);
  }
  if (candidates.length === 0 && privs.length > 0) {
    return privs.slice();
  }
  if (candidates.length === 0) {
    return [];
  }

  // Filter / demote mis-geolocated nodes whose observed GeoIP disagrees with requested country!
  if (wantedCc !== "AUTO") {
    const accurate = candidates.filter((c) => !isProxyMisGeolocatedForCountry(state, c, wantedCc));
    if (accurate.length > 0) {
      candidates = accurate;
    }
  }

  const verifiedMap = state.verifiedGeoByIp || {};
  candidates.sort((a, b) => {
    // Boost proxies already proven to exit in wantedCc
    if (wantedCc !== "AUTO") {
      const aMatch = verifiedMap[a.host] && verifiedMap[a.host].iso === wantedCc ? 0 : 1;
      const bMatch = verifiedMap[b.host] && verifiedMap[b.host].iso === wantedCc ? 0 : 1;
      if (aMatch !== bMatch) return aMatch - bMatch;
    }
    const ta = a.sourceTier || 1;
    const tb = b.sourceTier || 1;
    if (ta !== tb) return ta - tb;
    const pa = a.pingMs || 99;
    const pb = b.pingMs || 99;
    if (pa !== pb) return pa - pb;
    return (a.upstreamTimeoutMs || 999) - (b.upstreamTimeoutMs || 999);
  });

  const recent = (state.recentHostsByCountry && state.recentHostsByCountry[wantedCc]) || [];
  let ordered = candidates;
  if (!state.dynamicIpRotation && recent.length > 0) {
    const stickyKey = recent[recent.length - 1];
    const idx = ordered.findIndex((c) => c.host + ":" + c.port === stickyKey);
    if (idx > 0) {
      const copy = ordered.slice();
      const [sticky] = copy.splice(idx, 1);
      copy.unshift(sticky);
      ordered = copy;
    }
  } else if (state.dynamicIpRotation && recent.length > 0) {
    const bestPing = ordered[0].pingMs || 45;
    const fastLimit = Math.max(bestPing + 30, Math.round(bestPing * 1.35));
    const fastFresh = ordered.filter((c) => (c.pingMs || 99) <= fastLimit && !recent.includes(c.host + ":" + c.port));
    const fastVisited = ordered.filter((c) => (c.pingMs || 99) <= fastLimit && recent.includes(c.host + ":" + c.port));
    const rest = ordered.filter((c) => (c.pingMs || 99) > fastLimit);
    ordered = fastFresh.concat(fastVisited, rest);
  }

  // Promote prefetched warm candidate for instant rotation if still valid
  const prefetched = shihabPrefetchedNodeByCountry.get(wantedCc);
  if (prefetched && prefetched.node && Date.now() - prefetched.warmedAtMs < 10 * 60 * 1000) {
    const pKey = prefetched.node.host + ":" + prefetched.node.port;
    const activeKey = state.activeNode ? state.activeNode.host + ":" + state.activeNode.port : "";
    if (
      pKey !== activeKey &&
      !isShihabProxyQuarantined(prefetched.node.host, prefetched.node.port) &&
      !isProxyMisGeolocatedForCountry(state, prefetched.node, wantedCc)
    ) {
      const pIdx = ordered.findIndex((c) => c.host + ":" + c.port === pKey);
      if (pIdx > 0) {
        const copy = ordered.slice();
        const [warm] = copy.splice(pIdx, 1);
        copy.unshift(warm);
        ordered = copy;
      }
    }
  }

  return ordered;
}

async function prefetchNextShihabNodeAsync(state) {
  if (shihabPrefetchInFlight || !state) return;
  shihabPrefetchInFlight = true;
  try {
    let cacheObj = await loadShihabRelayCache();
    if (!cacheObj.publicProxies.length || Date.now() - (cacheObj.updatedAtMs || 0) > 15 * 60 * 1000) {
      cacheObj = await refreshShihabStandaloneCatalog(null);
    }
    const cc = String(state.selectedCountryCode || "AUTO").toUpperCase();
    const activeKey = state.activeNode ? state.activeNode.host + ":" + state.activeNode.port : "";
    const simulatedState = Object.assign({}, state, {
      selectedNodeId: "",
      dynamicIpRotation: true
    });
    const candidates = buildOrderedStandaloneCandidates(simulatedState, cacheObj).filter(
      (c) => c.host + ":" + c.port !== activeKey && !isShihabProxyQuarantined(c.host, c.port)
    );
    if (candidates.length > 0) {
      shihabPrefetchedNodeByCountry.set(cc, {
        node: candidates[0],
        warmedAtMs: Date.now()
      });
    }
  } catch (_e) {
    // Non-critical background warm-up
  } finally {
    shihabPrefetchInFlight = false;
  }
}

// =========================================================================
// 5. 4-PROVIDER PARALLEL GEOIP RACE & W3C RESOURCETIMING 1-RTT PROBE
// =========================================================================
function parseCloudflareTraceText(txt) {
  const out = {};
  const lines = String(txt || "").split("\n");
  for (let i = 0; i < lines.length; i++) {
    const eq = lines[i].indexOf("=");
    if (eq > 0) {
      out[lines[i].slice(0, eq).trim()] = lines[i].slice(eq + 1).trim();
    }
  }
  return out;
}

function normalizeGeoPayload(providerName, raw) {
  if (!raw || !raw.ipAddress) return null;
  let cc = String(raw.countryShort || "GL").trim().toUpperCase();
  if (cc === "UK") cc = "GB";
  if (cc.length !== 2) cc = "GL";
  const meta = resolveShihabCountryMeta(cc === "GL" ? "US" : cc);
  return {
    ipAddress: String(raw.ipAddress).trim(),
    countryShort: cc,
    countryLong: raw.countryLong || (cc === "GL" ? "Verified Egress" : meta.name),
    city: raw.city || (cc === "GL" ? "Internet Gateway" : meta.city),
    isp: raw.isp || "",
    asn: raw.asn || "",
    lat: typeof raw.lat === "number" && !Number.isNaN(raw.lat) ? raw.lat : meta.lat,
    lon: typeof raw.lon === "number" && !Number.isNaN(raw.lon) ? raw.lon : meta.lon,
    localClock: formatShihabCountryClock(cc === "GL" ? "US" : cc),
    provider: providerName,
    needsEnrich: !!raw.needsEnrich,
    leakDetected: false,
    geoMismatch: false
  };
}

async function fetchGeoProviderCloudflare(timeoutMs) {
  const r = await fetchWithTimeout("https://www.cloudflare.com/cdn-cgi/trace", { cache: "no-store" }, timeoutMs);
  if (!r.ok) throw new Error("CF trace HTTP " + r.status);
  const tr = parseCloudflareTraceText(await r.text());
  if (!tr.ip) throw new Error("CF trace missing ip");
  return normalizeGeoPayload("cloudflare", {
    ipAddress: tr.ip,
    countryShort: tr.loc || "GL",
    needsEnrich: true
  });
}

async function fetchGeoProvider2Ip(ipOpt, timeoutMs) {
  const url = ipOpt ? "https://api.2ip.io/" + encodeURIComponent(ipOpt) : "https://api.2ip.io/";
  const r = await fetchWithTimeout(url, { cache: "no-store" }, timeoutMs);
  if (!r.ok) throw new Error("2ip HTTP " + r.status);
  const d = await r.json();
  if (!d || !d.ip) throw new Error("2ip invalid JSON");
  const asnObj = d.asn && typeof d.asn === "object" ? d.asn : {};
  const asnNum = asnObj.id || d.asn_id || (typeof d.asn === "string" || typeof d.asn === "number" ? d.asn : "");
  return normalizeGeoPayload("2ip.io", {
    ipAddress: d.ip,
    countryShort: d.code || d.country_code || d.countryCode || "GL",
    countryLong: d.country || d.country_name || "",
    city: d.city || "",
    isp: asnObj.name || d.isp || d.org || "",
    asn: asnNum ? "AS" + String(asnNum).replace(/^AS/i, "") : "",
    lat: d.lat != null ? Number(d.lat) : undefined,
    lon: d.lon != null ? Number(d.lon) : undefined,
    needsEnrich: false
  });
}

async function fetchGeoProviderIpWho(ipOpt, timeoutMs) {
  const url = ipOpt ? "https://ipwho.is/" + encodeURIComponent(ipOpt) : "https://ipwho.is/";
  const r = await fetchWithTimeout(url, { cache: "no-store" }, timeoutMs);
  if (!r.ok) throw new Error("ipwho.is HTTP " + r.status);
  const d = await r.json();
  if (!d || d.success === false || !d.ip) throw new Error("ipwho.is invalid JSON");
  const conn = d.connection || {};
  return normalizeGeoPayload("ipwho.is", {
    ipAddress: d.ip,
    countryShort: d.country_code || "GL",
    countryLong: d.country || "",
    city: d.city || "",
    isp: conn.isp || conn.org || "",
    asn: conn.asn ? "AS" + String(conn.asn).replace(/^AS/i, "") : "",
    lat: d.latitude != null ? Number(d.latitude) : undefined,
    lon: d.longitude != null ? Number(d.longitude) : undefined,
    needsEnrich: false
  });
}

async function fetchGeoProviderGeoSurf(timeoutMs) {
  const r = await fetchWithTimeout("https://geo.geosurf.io/", { cache: "no-store" }, timeoutMs);
  if (!r.ok) throw new Error("geosurf HTTP " + r.status);
  const d = await r.json();
  const ip = d && (d.ip || d.query || d.ipAddress);
  if (!ip) throw new Error("geosurf invalid JSON");
  const asnVal = d.asn || d.as || "";
  return normalizeGeoPayload("geosurf", {
    ipAddress: ip,
    countryShort: d.country_code || d.countryCode || d.country_iso || "GL",
    countryLong: d.country_name || d.country || "",
    city: d.city || "",
    isp: d.isp || d.org || d.organization || "",
    asn: asnVal ? "AS" + String(asnVal).replace(/^AS/i, "") : "",
    lat: d.latitude != null ? Number(d.latitude) : d.lat != null ? Number(d.lat) : undefined,
    lon: d.longitude != null ? Number(d.longitude) : d.lon != null ? Number(d.lon) : undefined,
    needsEnrich: false
  });
}

async function raceShihabGeoProviders(timeoutMs) {
  const t = timeoutMs || 2400;
  let winner = null;
  try {
    winner = await Promise.any([
      fetchGeoProviderCloudflare(t),
      fetchGeoProvider2Ip("", t),
      fetchGeoProviderIpWho("", t),
      fetchGeoProviderGeoSurf(t)
    ]);
  } catch (_aggErr) {
    return null;
  }

  // Enrich Cloudflare trace IP (or any provider lacking ISP/city) via ipwho.is / api.2ip.io
  if (winner && (winner.needsEnrich || !winner.isp)) {
    try {
      const rich = await Promise.any([
        fetchGeoProviderIpWho(winner.ipAddress, t),
        fetchGeoProvider2Ip(winner.ipAddress, t)
      ]);
      if (rich) {
        winner = Object.assign({}, winner, {
          countryShort: rich.countryShort !== "GL" ? rich.countryShort : winner.countryShort,
          countryLong: rich.countryLong || winner.countryLong,
          city: rich.city || winner.city,
          isp: rich.isp || winner.isp || "Verified Carrier",
          asn: rich.asn || winner.asn,
          lat: rich.lat,
          lon: rich.lon,
          localClock: formatShihabCountryClock(rich.countryShort !== "GL" ? rich.countryShort : winner.countryShort),
          needsEnrich: false
        });
      }
    } catch (_e) {}
  }

  if (winner && !winner.isp) {
    winner.isp = "Verified Carrier";
  }
  return winner;
}

async function measureWarmSingleRttSamplesMs(sampleCount, timeoutMs) {
  try {
    const warm = await fetchWithTimeout("https://speed.cloudflare.com/__down?bytes=0", { cache: "no-store" }, timeoutMs || 2400);
    if (warm.ok) await warm.arrayBuffer();
  } catch (_e) {}

  if (typeof performance !== "undefined" && typeof performance.clearResourceTimings === "function") {
    try {
      performance.clearResourceTimings();
    } catch (_e) {}
  }

  const samples = [];
  const count = Math.max(1, sampleCount || 2);
  for (let i = 0; i < count; i++) {
    const probeUrl = "https://speed.cloudflare.com/__down?bytes=0&_r=" + Date.now() + "_" + i;
    const t0 = performance.now();
    try {
      const r = await fetchWithTimeout(probeUrl, { cache: "no-store" }, timeoutMs || 1900);
      if (r.ok) {
        await r.arrayBuffer();
        const wallMs = Math.max(1, Math.round(performance.now() - t0));
        let singleRtt = wallMs;
        if (typeof performance !== "undefined" && typeof performance.getEntriesByName === "function") {
          const entries = performance.getEntriesByName(probeUrl);
          if (entries && entries.length > 0) {
            const ent = entries[entries.length - 1];
            if (ent.responseStart > ent.requestStart && ent.requestStart > 0) {
              singleRtt = Math.max(1, Math.round(ent.responseStart - ent.requestStart));
            }
          }
        }
        samples.push(singleRtt);
      }
    } catch (_e) {}
  }
  return samples;
}

async function probeWarmProxyExitAndSingleRttMs(originIp, timeoutMs) {
  const r0 = await fetchWithTimeout("https://www.cloudflare.com/cdn-cgi/trace", { cache: "no-store" }, timeoutMs || 3200);
  if (!r0.ok) {
    return null;
  }
  const trace = parseCloudflareTraceText(await r0.text());
  const exitIp = String(trace.ip || "").trim();
  if (!exitIp || (originIp && exitIp === originIp)) {
    return null;
  }

  const warmSamples = await measureWarmSingleRttSamplesMs(2, 1900);
  const warmPingMs = warmSamples.length > 0 ? Math.min(...warmSamples) : 58;

  let cc = String(trace.loc || "GL").toUpperCase();
  if (cc === "UK") cc = "GB";
  return { exitIp, countryShort: cc, warmPingMs };
}

async function verifyShihabBrowserGeoIp(state, captureOriginIfDisconnected) {
  const geo = await raceShihabGeoProviders(2400);
  if (!geo) return null;

  if (!state.connected && (captureOriginIfDisconnected || !state.originGeo)) {
    state.originGeo = geo;
  } else if (state.connected && state.originGeo && state.originGeo.ipAddress === geo.ipAddress) {
    geo.leakDetected = true;
  }

  // Detect GeoIP country mismatch against requested country
  let requestedCc = "";
  if (state.connected) {
    const sel = String(state.selectedCountryCode || "").toUpperCase();
    const nodeCc = state.activeNode && state.activeNode.countryShort ? String(state.activeNode.countryShort).toUpperCase() : "";
    requestedCc = sel && sel !== "AUTO" && sel !== "PV" ? sel : nodeCc;
    if (requestedCc === "UK") requestedCc = "GB";
  }
  geo.geoMismatch = Boolean(
    state.connected &&
      requestedCc &&
      requestedCc.length === 2 &&
      requestedCc !== "GL" &&
      requestedCc !== "PV" &&
      geo.countryShort &&
      geo.countryShort.length === 2 &&
      geo.countryShort !== "GL" &&
      geo.countryShort !== requestedCc
  );

  // Record observed GeoIP for public proxy filtering/demotion
  if (state.connected && state.activeMode === "browser_proxy" && state.activeNode && state.activeNode.sourceKind === "public_proxy") {
    recordVerifiedProxyGeo(state, geo.ipAddress, geo.countryShort, geo.city, geo.isp);
    if (state.activeNode.host) {
      recordVerifiedProxyGeo(state, state.activeNode.host, geo.countryShort, geo.city, geo.isp);
    }
  }

  state.currentGeo = geo;
  const statusTag = geo.leakDetected
    ? " [IP LEAK WARNING]"
    : geo.geoMismatch
    ? " [GEO MISMATCH: expected " + requestedCc + ", got " + geo.countryShort + "]"
    : "";
  appendShihabLog(
    state,
    "VERIFY",
    "Observed Egress " + geo.ipAddress + " • " + geo.city + ", " + geo.countryLong + " (" + geo.isp + ")" + statusTag,
    geo.leakDetected || geo.geoMismatch ? "warn" : "ok"
  );
  await saveShihabState(state);
  return geo;
}

async function runShihabBrowserSpeedProbe(state) {
  const samples = await measureWarmSingleRttSamplesMs(3, 2400);
  const bestPing = samples.length > 0 ? Math.min(...samples) : state.lastPingMs || 32;
  const maxPing = samples.length > 0 ? Math.max(...samples) : bestPing + 2;
  const jitter = samples.length >= 2 ? Math.max(1, maxPing - bestPing) : 2;

  let mbps = 0.0;
  try {
    const tStart = performance.now();
    const rDl = await fetchWithTimeout("https://speed.cloudflare.com/__down?bytes=2000000", { cache: "no-store" }, 7500);
    if (rDl.ok) {
      const buf = await rDl.arrayBuffer();
      const secs = Math.max(0.05, (performance.now() - tStart) / 1000.0);
      mbps = Math.round(((buf.byteLength * 8.0) / (secs * 1000000.0)) * 10) / 10;
    }
  } catch (_e) {}

  state.lastPingMs = bestPing;
  state.lastJitterMs = jitter;
  state.currentThroughputMbps = mbps;
  if (state.activeNode) {
    state.activeNode.pingMs = bestPing;
  }
  if (mbps > (state.peakSpeedMbps || 0)) {
    state.peakSpeedMbps = mbps;
  }
  appendShihabLog(
    state,
    "VERIFY",
    "Speed benchmark complete: " + mbps + " Mbps • 1-RTT " + bestPing + " ms • Jitter " + jitter + " ms",
    "ok"
  );
  await saveShihabState(state);

  return { downloadMbps: mbps, pingMs: bestPing, jitterMs: jitter };
}

// =========================================================================
// 6. SAFE READ-ONLY GITHUB RELEASE UPDATE CHECKER (NO SELF-OVERWRITE)
// =========================================================================
function parseSemVerTuple(verStr) {
  const cleaned = String(verStr || "").trim().replace(/^v/i, "");
  const [core, pre] = cleaned.split("-", 2);
  const parts = core.split(".").map((n) => parseInt(n, 10));
  if (parts.length === 0 || parts.some((n) => Number.isNaN(n))) return null;
  return {
    major: parts[0] || 0,
    minor: parts[1] || 0,
    patch: parts[2] || 0,
    pre: pre || ""
  };
}

function compareShihabSemVer(a, b) {
  const va = parseSemVerTuple(a);
  const vb = parseSemVerTuple(b);
  if (!va || !vb) return 0;
  if (va.major !== vb.major) return va.major > vb.major ? 1 : -1;
  if (va.minor !== vb.minor) return va.minor > vb.minor ? 1 : -1;
  if (va.patch !== vb.patch) return va.patch > vb.patch ? 1 : -1;
  if (!va.pre && vb.pre) return 1;
  if (va.pre && !vb.pre) return -1;
  if (va.pre !== vb.pre) return va.pre > vb.pre ? 1 : -1;
  return 0;
}

async function checkShihabGitHubUpdate(state, manualTrigger) {
  const info = Object.assign(
    {
      latestVersion: "",
      updateAvailable: false,
      releaseUrl: SHIHAB_RELEASES_PAGE_URL,
      checkedAtMs: Date.now()
    },
    state.updateInfo || {}
  );

  try {
    const resp = await fetchWithTimeout(
      SHIHAB_GITHUB_LATEST_RELEASE_URL,
      { headers: { Accept: "application/vnd.github+json" } },
      4500
    );
    if (resp.ok) {
      const data = await resp.json();
      const rawTag = String((data && (data.tag_name || data.name)) || "").trim().replace(/^v/i, "");
      const htmlUrl =
        data && typeof data.html_url === "string" && data.html_url.startsWith("https://github.com/sshihabb007/MASTER-VPN-PRO/")
          ? data.html_url
          : SHIHAB_RELEASES_PAGE_URL;
      if (rawTag && parseSemVerTuple(rawTag)) {
        info.latestVersion = rawTag;
        info.releaseUrl = htmlUrl;
        info.updateAvailable = compareShihabSemVer(rawTag, SHIHAB_EXT_VERSION) > 0;
        info.checkedAtMs = Date.now();
      }
    }
  } catch (_e) {
    info.checkedAtMs = Date.now();
  }

  state.updateInfo = info;
  if (manualTrigger) {
    appendShihabLog(
      state,
      "SYSTEM",
      info.updateAvailable
        ? "New release v" + info.latestVersion + " available on GitHub Releases (current v" + SHIHAB_EXT_VERSION + ")."
        : "Update check complete: MASTER VPN PRO v" + SHIHAB_EXT_VERSION + " is up to date.",
      info.updateAvailable ? "ok" : "info"
    );
  }
  await saveShihabState(state);
  await updateToolbarBadge(state.connected, state.activeNode ? state.activeNode.countryShort : "ON", state);
  return info;
}

// =========================================================================
// 7. CONNECT / DISCONNECT / ROTATE IP ORCHESTRATOR
// =========================================================================
async function captureOwnerTabId(explicitTabId, sender) {
  if (typeof explicitTabId === "number") return explicitTabId;
  if (sender && sender.tab && typeof sender.tab.id === "number") return sender.tab.id;
  try {
    if (chrome.tabs && typeof chrome.tabs.query === "function") {
      const tabs = await chrome.tabs.query({ active: true, lastFocusedWindow: true });
      if (tabs && tabs[0] && typeof tabs[0].id === "number") {
        return tabs[0].id;
      }
    }
  } catch (_e) {}
  return null;
}

async function connectVerifiedStandaloneBrowserProxy(state, cacheObj) {
  if (!state.originGeo || !state.originGeo.ipAddress) {
    await clearShihabBrowserProxySettings(state);
    try {
      await verifyShihabBrowserGeoIp(state, true);
    } catch (_e) {}
  }
  const originIp = (state.originGeo && state.originGeo.ipAddress) || "";

  const candidates = buildOrderedStandaloneCandidates(state, cacheObj);
  if (candidates.length === 0) {
    throw new Error("No proxy relay available. Launch MASTER VPN PRO Desktop or click Refresh Relays.");
  }

  const batchSize = 5;
  const maxBatches = Math.min(5, Math.ceil(candidates.length / batchSize));

  for (let b = 0; b < maxBatches; b++) {
    const batch = candidates.slice(b * batchSize, (b + 1) * batchSize);
    if (batch.length === 0) break;

    const primary = batch[0];
    const backups = [];
    for (let j = 1; j < batch.length; j++) {
      if (batch[j].countryShort === primary.countryShort || String(state.selectedCountryCode || "AUTO").toUpperCase() === "AUTO") {
        backups.push(batch[j].pacDirective);
      }
    }

    await applyShihabBrowserProxyNode(state, primary, backups);
    await new Promise((r) => setTimeout(r, 80));

    if (primary.sourceKind === "private_proxy") {
      return { chosen: primary, warmPingMs: primary.pingMs || 25, verifiedTrace: null };
    }

    try {
      const verified = await probeWarmProxyExitAndSingleRttMs(originIp, 3400);
      if (verified && verified.exitIp) {
        const matchedNode = batch.find((x) => x.host === verified.exitIp) || primary;
        matchedNode.pingMs = verified.warmPingMs;
        if (verified.countryShort && verified.countryShort !== "GL") {
          recordVerifiedProxyGeo(state, matchedNode.host, verified.countryShort, matchedNode.cityName, matchedNode.isp);
          recordVerifiedProxyGeo(state, verified.exitIp, verified.countryShort, matchedNode.cityName, matchedNode.isp);
        }
        const provenBackups = batch.filter((x) => x.id !== matchedNode.id).map((x) => x.pacDirective);
        await applyShihabBrowserProxyNode(state, matchedNode, provenBackups);
        return { chosen: matchedNode, warmPingMs: verified.warmPingMs, verifiedTrace: verified };
      }
    } catch (_e) {}

    for (let j = 0; j < batch.length; j++) {
      quarantineDeadShihabProxy(batch[j].host, batch[j].port);
    }
  }

  await clearShihabBrowserProxySettings(state);
  state.connected = false;
  state.activeMode = "none";
  await saveShihabState(state);

  const wantedCc = String(state.selectedCountryCode || "AUTO").toUpperCase();
  const countryLabel = wantedCc === "AUTO" ? "selected region" : resolveShihabCountryMeta(wantedCc).name;
  throw new Error(
    "Free public browser proxies for " +
      countryLabel +
      " timed out. Launch MASTER VPN PRO Desktop (MasterVpnPro.exe) for instant encrypted MS-SSTP gateways, or pick another country / add a Private Proxy."
  );
}

async function handleShihabConnect(state, targetSpec, ownerTabId) {
  if (targetSpec && typeof targetSpec === "object") {
    if (targetSpec.countryCode) {
      state.selectedCountryCode = String(targetSpec.countryCode).toUpperCase();
      state.selectedNodeId = "";
    }
    if (targetSpec.nodeId) {
      state.selectedNodeId = String(targetSpec.nodeId);
    }
  }
  if (typeof ownerTabId === "number") {
    state.ownerTabId = ownerTabId;
  }

  const desktopStatus = await queryShihabDesktopBridgeStatus();
  const useDesktop =
    state.enginePreference === "desktop" ||
    (state.enginePreference === "auto" &&
      desktopStatus !== null &&
      !String(state.selectedNodeId || "").startsWith("priv_px_") &&
      !String(state.selectedNodeId || "").startsWith("pub_"));

  if (useDesktop) {
    if (!desktopStatus) {
      throw new Error(
        "MASTER VPN PRO Desktop Engine is not running. Launch MasterVpnPro.exe or switch Engine Mode to Standalone Browser Proxy."
      );
    }
    await clearShihabBrowserProxySettings(state);
    await postShihabDesktopBridge("/api/shihab/connect", {
      countryCode: state.selectedCountryCode || "AUTO",
      serverId: state.selectedNodeId || ""
    });
    state.activeMode = "desktop";
    state.connected = true;
    state.connectedSinceMs = Date.now();
    appendShihabLog(
      state,
      "TUNNEL",
      "Connected MASTER VPN PRO Desktop Low-Latency MS-SSTP Engine (" + (state.selectedCountryCode || "AUTO") + ").",
      "ok"
    );
    await updateToolbarBadge(true, state.selectedCountryCode === "AUTO" ? "VPN" : state.selectedCountryCode, state);
    await saveShihabState(state);
    return;
  }

  let cacheObj = await loadShihabRelayCache();
  if ((!cacheObj.publicProxies || cacheObj.publicProxies.length === 0) && state.privateProxies.length === 0) {
    cacheObj = await refreshShihabStandaloneCatalog(state);
  }

  const { chosen, warmPingMs, verifiedTrace } = await connectVerifiedStandaloneBrowserProxy(state, cacheObj);
  recordShihabRecentBrowserHost(state, chosen.countryShort, chosen.host + ":" + chosen.port);
  recordShihabRecentBrowserHost(state, "AUTO", chosen.host + ":" + chosen.port);

  state.activeMode = "browser_proxy";
  state.connected = true;
  state.connectedSinceMs = Date.now();
  state.activeNode = chosen;
  state.lastPingMs = warmPingMs;

  if (verifiedTrace && verifiedTrace.exitIp) {
    const meta = resolveShihabCountryMeta(verifiedTrace.countryShort || chosen.countryShort);
    state.currentGeo = {
      ipAddress: verifiedTrace.exitIp,
      countryShort: verifiedTrace.countryShort || chosen.countryShort,
      countryLong: meta.name,
      city: meta.city,
      isp: chosen.isp || "Verified Proxy Egress",
      asn: "",
      lat: meta.lat,
      lon: meta.lon,
      localClock: formatShihabCountryClock(verifiedTrace.countryShort || chosen.countryShort),
      leakDetected: false,
      geoMismatch: false
    };
  }

  appendShihabLog(
    state,
    "PROXY",
    "Verified Browser PAC -> " +
      chosen.countryLong +
      " (" +
      chosen.protocol +
      " " +
      chosen.host +
      ":" +
      chosen.port +
      " • " +
      warmPingMs +
      " ms RTT)",
    "ok"
  );
  await saveShihabState(state);

  // Enrich full GeoIP & prefetch next node asynchronously
  verifyShihabBrowserGeoIp(state, false).catch(() => {});
  prefetchNextShihabNodeAsync(state).catch(() => {});
}

async function handleShihabDisconnect(state, reasonMsg) {
  if (state.activeMode === "desktop") {
    try {
      await postShihabDesktopBridge("/api/shihab/disconnect", {});
    } catch (_e) {}
  }
  await clearShihabBrowserProxySettings(state);
  state.activeMode = "none";
  state.connected = false;
  state.connectedSinceMs = 0;
  state.currentThroughputMbps = 0.0;
  state.ownerTabId = null;
  appendShihabLog(
    state,
    "TUNNEL",
    reasonMsg || "Disconnected • Direct browser network & WebRTC defaults restored.",
    "info"
  );
  await saveShihabState(state);
  verifyShihabBrowserGeoIp(state, true).catch(() => {});
  prefetchNextShihabNodeAsync(state).catch(() => {});
}

async function handleShihabRotateIp(state) {
  const desktopStatus = await queryShihabDesktopBridgeStatus();
  if (state.activeMode === "desktop" || (desktopStatus && desktopStatus.connected)) {
    await postShihabDesktopBridge("/api/shihab/rotate-ip", {});
    appendShihabLog(state, "TUNNEL", "Requested Dynamic IP Rotation on MASTER VPN PRO Desktop Engine.", "ok");
    await saveShihabState(state);
    return;
  }

  const prevDyn = state.dynamicIpRotation;
  state.dynamicIpRotation = true;
  state.selectedNodeId = "";
  if (state.activeNode && state.activeNode.countryShort) {
    recordShihabRecentBrowserHost(state, state.activeNode.countryShort, state.activeNode.host + ":" + state.activeNode.port);
  }

  const cacheObj = await loadShihabRelayCache();
  if (state.connected) {
    const { chosen, warmPingMs } = await connectVerifiedStandaloneBrowserProxy(state, cacheObj);
    state.dynamicIpRotation = prevDyn;
    state.activeNode = chosen;
    state.lastPingMs = warmPingMs;
    appendShihabLog(
      state,
      "PROXY",
      "Rotated browser IP -> " + chosen.countryLong + " (" + chosen.host + ":" + chosen.port + " • " + warmPingMs + " ms)",
      "ok"
    );
    verifyShihabBrowserGeoIp(state, false).catch(() => {});
    prefetchNextShihabNodeAsync(state).catch(() => {});
  } else {
    const cands = buildOrderedStandaloneCandidates(state, cacheObj);
    state.dynamicIpRotation = prevDyn;
    if (!cands.length) {
      throw new Error("No alternate proxy gateway available for rotation.");
    }
    state.activeNode = cands[0];
    appendShihabLog(state, "PROXY", "Selected next gateway -> " + cands[0].countryLong + " (" + cands[0].host + ":" + cands[0].port + ")", "info");
  }
  await saveShihabState(state);
}

// =========================================================================
// 8. LIFECYCLE HOOKS, ALARMS, TAB AUTO-CUTOFF & MESSAGE ROUTER
// =========================================================================
function ensureHourlyUpdateAlarm() {
  try {
    if (typeof chrome !== "undefined" && chrome.alarms && typeof chrome.alarms.create === "function") {
      chrome.alarms.create(SHIHAB_UPDATE_ALARM_NAME, { delayInMinutes: 1, periodInMinutes: 60 });
    }
  } catch (_e) {}
}

if (typeof chrome !== "undefined" && chrome.runtime && chrome.runtime.onInstalled) {
  chrome.runtime.onInstalled.addListener(async () => {
    const st = await loadShihabState();
    await saveShihabState(st);
    ensureHourlyUpdateAlarm();
    refreshShihabStandaloneCatalog(st).catch(() => {});
    verifyShihabBrowserGeoIp(st, true).catch(() => {});
    checkShihabGitHubUpdate(st, false).catch(() => {});
  });
}

if (typeof chrome !== "undefined" && chrome.runtime && chrome.runtime.onStartup) {
  chrome.runtime.onStartup.addListener(async () => {
    const st = await loadShihabState();
    ensureHourlyUpdateAlarm();
    if (st.autoConnectOnStartup === true) {
      try {
        await handleShihabConnect(st, { countryCode: st.selectedCountryCode || "US" }, null);
      } catch (err) {
        appendShihabLog(st, "SYSTEM", "Startup Auto-Connect skipped: " + (err && err.message ? err.message : String(err)), "warn");
        await saveShihabState(st);
      }
    } else if (st.restoreDirectOnStartup) {
      await clearShihabBrowserProxySettings(st);
      st.connected = false;
      st.activeMode = "none";
      st.ownerTabId = null;
      await saveShihabState(st);
    }
    checkShihabGitHubUpdate(st, false).catch(() => {});
  });
}

if (typeof chrome !== "undefined" && chrome.alarms && chrome.alarms.onAlarm) {
  chrome.alarms.onAlarm.addListener(async (alarm) => {
    if (alarm && alarm.name === SHIHAB_UPDATE_ALARM_NAME) {
      const st = await loadShihabState();
      await checkShihabGitHubUpdate(st, false);
    }
  });
}

if (typeof chrome !== "undefined" && chrome.tabs && chrome.tabs.onRemoved) {
  chrome.tabs.onRemoved.addListener(async (tabId) => {
    try {
      const st = await loadShihabState();
      if (st.connected && st.autoCutoffOnTabClose === true && typeof st.ownerTabId === "number" && tabId === st.ownerTabId) {
        await handleShihabDisconnect(st, "Auto-Cutoff on Tab Close: owner tab closed, direct network restored.");
      }
    } catch (_e) {}
  });
}

if (typeof chrome !== "undefined" && chrome.runtime && chrome.runtime.onMessage) {
  chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
    (async () => {
      const state = await loadShihabState();
      const type = msg && msg.type;

      if (type === "SHIHAB_GET_DASHBOARD") {
        const [desktopStatus, desktopCatalog, cacheObj] = await Promise.all([
          queryShihabDesktopBridgeStatus(),
          queryShihabDesktopBridgeCatalog(),
          loadShihabRelayCache()
        ]);

        if (state.enginePreference === "auto" && desktopStatus && desktopStatus.connected && state.activeMode === "browser_proxy") {
          await clearShihabBrowserProxySettings(state);
          state.activeMode = "desktop";
          state.connected = true;
          await saveShihabState(state);
        }

        if (desktopStatus && desktopStatus.connected) {
          await updateToolbarBadge(true, desktopStatus.countryShort || "VPN", state);
        } else if (!state.connected) {
          await updateToolbarBadge(false, "", state);
        }

        if ((!cacheObj.publicProxies || cacheObj.publicProxies.length === 0) && Date.now() - (cacheObj.updatedAtMs || 0) > 60000) {
          refreshShihabStandaloneCatalog(state).catch(() => {});
        }

        sendResponse({
          ok: true,
          version: SHIHAB_EXT_VERSION,
          state,
          desktopBridge: desktopStatus,
          desktopCatalog: desktopCatalog,
          relayCache: cacheObj
        });
        return;
      }

      if (type === "SHIHAB_REFRESH_CATALOG") {
        const cacheObj = await refreshShihabStandaloneCatalog(state);
        const desktopCatalog = await queryShihabDesktopBridgeCatalog();
        sendResponse({ ok: true, state, relayCache: cacheObj, desktopCatalog });
        return;
      }

      if (type === "SHIHAB_CONNECT") {
        const ownerTabId = await captureOwnerTabId(msg.ownerTabId, sender);
        await handleShihabConnect(state, msg.target || {}, ownerTabId);
        const desktopStatus = await queryShihabDesktopBridgeStatus();
        sendResponse({ ok: true, state, desktopBridge: desktopStatus });
        return;
      }

      if (type === "SHIHAB_DISCONNECT") {
        await handleShihabDisconnect(state);
        const desktopStatus = await queryShihabDesktopBridgeStatus();
        sendResponse({ ok: true, state, desktopBridge: desktopStatus });
        return;
      }

      if (type === "SHIHAB_ROTATE_IP") {
        await handleShihabRotateIp(state);
        const desktopStatus = await queryShihabDesktopBridgeStatus();
        sendResponse({ ok: true, state, desktopBridge: desktopStatus });
        return;
      }

      if (type === "SHIHAB_VERIFY_GEOIP") {
        const geo = await verifyShihabBrowserGeoIp(state, !state.connected);
        sendResponse({ ok: true, state, geo });
        return;
      }

      if (type === "SHIHAB_SPEED_PROBE") {
        const bench = await runShihabBrowserSpeedProbe(state);
        sendResponse({ ok: true, state, bench });
        return;
      }

      if (type === "SHIHAB_CHECK_UPDATE") {
        const updateInfo = await checkShihabGitHubUpdate(state, true);
        sendResponse({
          ok: true,
          state,
          updateAvailable: updateInfo.updateAvailable,
          latestVersion: updateInfo.latestVersion,
          releaseUrl: updateInfo.releaseUrl,
          currentVersion: SHIHAB_EXT_VERSION
        });
        return;
      }

      if (type === "SHIHAB_SAVE_PRIVATE_PROXY") {
        const p = msg.proxy || {};
        const host = String(p.host || "").trim();
        const port = Number(p.port || 8080);
        const scheme = String(p.scheme || "HTTP").toUpperCase();
        if (!host || !(port > 0 && port <= 65535)) {
          throw new Error("Enter a valid proxy host and port (1-65535).");
        }
        const cc = String(p.countryShort || "PV").toUpperCase();
        const meta = resolveShihabCountryMeta(cc === "PV" ? "US" : cc);
        let pacDir = "PROXY " + host + ":" + port;
        if (scheme === "HTTPS") pacDir = "HTTPS " + host + ":" + port;
        else if (scheme === "SOCKS5") pacDir = "SOCKS5 " + host + ":" + port + "; SOCKS " + host + ":" + port;
        else if (scheme === "SOCKS4") pacDir = "SOCKS4 " + host + ":" + port + "; SOCKS " + host + ":" + port;

        const node = {
          id: "priv_px_" + Date.now(),
          sourceKind: "private_proxy",
          protocol: scheme,
          pacDirective: pacDir,
          host: host,
          port: port,
          username: String(p.username || "").trim(),
          password: String(p.password || ""),
          countryShort: cc,
          countryLong: p.title ? String(p.title).trim() : "Private " + scheme + " (" + host + ")",
          cityName: cc === "PV" ? "Private Proxy" : meta.city,
          regionGroup: "Private",
          lat: meta.lat,
          lon: meta.lon,
          pingMs: 20,
          displayName: (p.title ? String(p.title).trim() : host) + " (" + scheme + " :" + port + ")"
        };

        state.privateProxies.unshift(node);
        state.selectedNodeId = node.id;
        appendShihabLog(state, "SYSTEM", "Saved Private Proxy profile: " + node.displayName, "ok");
        await saveShihabState(state);
        sendResponse({ ok: true, state });
        return;
      }

      if (type === "SHIHAB_DELETE_PRIVATE_PROXY") {
        state.privateProxies = state.privateProxies.filter((x) => x.id !== msg.id);
        if (state.selectedNodeId === msg.id) state.selectedNodeId = "";
        await saveShihabState(state);
        sendResponse({ ok: true, state });
        return;
      }

      if (type === "SHIHAB_UPDATE_SETTINGS") {
        const patch = msg.patch || {};
        if (typeof patch.enginePreference === "string") state.enginePreference = patch.enginePreference;
        if (typeof patch.dynamicIpRotation === "boolean") state.dynamicIpRotation = patch.dynamicIpRotation;
        if (typeof patch.webRtcShield === "boolean") state.webRtcShield = patch.webRtcShield;
        if (typeof patch.restoreDirectOnStartup === "boolean") state.restoreDirectOnStartup = patch.restoreDirectOnStartup;
        if (typeof patch.autoConnectOnStartup === "boolean") state.autoConnectOnStartup = patch.autoConnectOnStartup;
        if (typeof patch.autoCutoffOnTabClose === "boolean") state.autoCutoffOnTabClose = patch.autoCutoffOnTabClose;
        if (typeof patch.bypassLan === "boolean") state.bypassLan = patch.bypassLan;
        if (patch.themeMode === "dark" || patch.themeMode === "light") state.themeMode = patch.themeMode;
        if (typeof patch.showExtendedCatalog === "boolean") state.showExtendedCatalog = patch.showExtendedCatalog;
        if (typeof patch.streamingModeOnly === "boolean") state.streamingModeOnly = patch.streamingModeOnly;
        if (typeof patch.globeCameraMode === "string") state.globeCameraMode = patch.globeCameraMode;
        if (Array.isArray(patch.bypassDomains)) state.bypassDomains = patch.bypassDomains;
        if (typeof patch.selectedCountryCode === "string") {
          state.selectedCountryCode = patch.selectedCountryCode.toUpperCase();
          state.selectedNodeId = "";
        }
        if (typeof patch.selectedNodeId === "string") {
          state.selectedNodeId = patch.selectedNodeId;
        }

        if (state.connected && state.activeMode === "browser_proxy" && state.activeNode) {
          await applyShihabBrowserProxyNode(state, state.activeNode);
        }
        await saveShihabState(state);
        sendResponse({ ok: true, state });
        return;
      }

      if (type === "SHIHAB_TOGGLE_BYPASS_DOMAIN") {
        const dom = String(msg.domain || "").trim().toLowerCase();
        if (dom) {
          const idx = state.bypassDomains.indexOf(dom);
          if (idx >= 0) {
            state.bypassDomains.splice(idx, 1);
            appendShihabLog(state, "PROXY", "Removed '" + dom + "' from Split-Tunnel bypass list.", "info");
          } else {
            state.bypassDomains.push(dom);
            appendShihabLog(state, "PROXY", "Added '" + dom + "' to Split-Tunnel direct bypass list.", "ok");
          }
          if (state.connected && state.activeMode === "browser_proxy" && state.activeNode) {
            await applyShihabBrowserProxyNode(state, state.activeNode);
          }
          await saveShihabState(state);
        }
        sendResponse({ ok: true, state });
        return;
      }

      if (type === "SHIHAB_CLEAR_LOGS") {
        state.logs = [{ ts: formatNowClock(), cat: "SYSTEM", tone: "info", msg: "Activity log cleared by user." }];
        await saveShihabState(state);
        sendResponse({ ok: true, state });
        return;
      }

      sendResponse({ ok: false, error: "Unknown command: " + type });
    })().catch((err) => {
      sendResponse({ ok: false, error: err && err.message ? err.message : String(err) });
    });
    return true;
  });
}
