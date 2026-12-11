package com.shihab.shieldvpn;

import android.util.Base64;

import com.shihab.shieldvpn.ShihabModels.ShihabCountryInfo;
import com.shihab.shieldvpn.ShihabModels.ShihabGeoAudit;
import com.shihab.shieldvpn.ShihabModels.ShihabRelayNode;
import com.shihab.shieldvpn.ShihabModels.ShihabSpeedResult;
import com.shihab.shieldvpn.ShihabModels.ShihabUpdateCheckResult;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Shihab Shield VPN — Live Public Relay Aggregator, 3-Node Failover Selector,
 * 4-Provider Parallel GeoIP Race Auditor, Speed Benchmark & GitHub Release Update Checker (v1.4.0).
 * Uses only authentic open-source community & academic feeds + user-configured private servers.
 * Engineered by Mehedi Hasan Shihab (sshihabb007).
 */
public final class ShihabRelayService {

    private static final String MONOSANS_JSON_URL =
            "https://raw.githubusercontent.com/monosans/proxy-list/main/proxies.json";
    private static final String VAKHOV_JSON_URL =
            "https://raw.githubusercontent.com/vakhov/fresh-proxy-list/master/proxylist.json";
    private static final String IPSPEED_OVPN_URL =
            "https://raw.githubusercontent.com/ipspeed/ipsec/master/server.json";
    private static final String VPNGATE_CSV_URL =
            "https://www.vpngate.net/api/iphone/";
    private static final String GITHUB_LATEST_RELEASE_URL =
            "https://api.github.com/repos/sshihabb007/MASTER-VPN-PRO/releases/latest";

    private static final String USER_AGENT = "MasterVpnPro-Android/" + ShihabModels.APP_VERSION;

    private ShihabRelayService() {}

    public static String httpGetText(String urlString, int timeoutMs) throws Exception {
        return httpGetText(urlString, timeoutMs, null);
    }

    public static String httpGetText(String urlString, int timeoutMs, String acceptHeader) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            if (!"https".equalsIgnoreCase(url.getProtocol())) {
                throw new Exception("Refusing non-HTTPS outbound URL: " + urlString);
            }
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            if (acceptHeader != null && !acceptHeader.isEmpty()) {
                conn.setRequestProperty("Accept", acceptHeader);
            }
            int status = conn.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new Exception("HTTP " + status + " from " + urlString);
            }
            StringBuilder sb = new StringBuilder();
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            try {
                char[] buf = new char[8192];
                int read;
                while ((read = reader.read(buf)) != -1) {
                    sb.append(buf, 0, read);
                    if (sb.length() > 12_000_000) break;
                }
            } finally {
                try { reader.close(); } catch (Exception ignored) {}
            }
            return sb.toString();
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    public static List<ShihabRelayNode> fetchAllShihabPublicRelays() {
        ExecutorService feedPool = Executors.newFixedThreadPool(4);
        List<ShihabRelayNode> combined = new ArrayList<ShihabRelayNode>();
        Set<String> seenKeys = new HashSet<String>();

        try {
            Future<List<ShihabRelayNode>> monosansF = feedPool.submit(new Callable<List<ShihabRelayNode>>() {
                @Override
                public List<ShihabRelayNode> call() {
                    return fetchMonosansProxies();
                }
            });
            Future<List<ShihabRelayNode>> vakhovF = feedPool.submit(new Callable<List<ShihabRelayNode>>() {
                @Override
                public List<ShihabRelayNode> call() {
                    return fetchVakhovProxies();
                }
            });
            Future<List<ShihabRelayNode>> ipspeedF = feedPool.submit(new Callable<List<ShihabRelayNode>>() {
                @Override
                public List<ShihabRelayNode> call() {
                    return fetchIpspeedOvpn();
                }
            });
            Future<List<ShihabRelayNode>> vpngateF = feedPool.submit(new Callable<List<ShihabRelayNode>>() {
                @Override
                public List<ShihabRelayNode> call() {
                    return fetchVpnGateCsv();
                }
            });

            mergeDeduplicated(combined, seenKeys, safeGetList(monosansF, 9500L));
            mergeDeduplicated(combined, seenKeys, safeGetList(vakhovF, 9500L));
            mergeDeduplicated(combined, seenKeys, safeGetList(ipspeedF, 9500L));
            mergeDeduplicated(combined, seenKeys, safeGetList(vpngateF, 9500L));
        } finally {
            feedPool.shutdownNow();
        }

        Collections.sort(combined, new Comparator<ShihabRelayNode>() {
            @Override
            public int compare(ShihabRelayNode a, ShihabRelayNode b) {
                return Integer.compare(a.pingMs, b.pingMs);
            }
        });

        // Cap per-country entries to keep mobile memory nimble while preserving all countries
        Map<String, Integer> perCc = new HashMap<String, Integer>();
        List<ShihabRelayNode> balanced = new ArrayList<ShihabRelayNode>();
        for (ShihabRelayNode n : combined) {
            int c = perCc.containsKey(n.countryShort) ? perCc.get(n.countryShort) : 0;
            if (c >= 24) continue;
            perCc.put(n.countryShort, c + 1);
            balanced.add(n);
        }

        // Probe top multi-country gateways directly from the user's phone ISP for real 1-RTT sorting
        probeLiveSingleRttBatch(balanced, 48, 750);

        for (ShihabRelayNode n : balanced) {
            ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(n.countryShort, n.countryLong);
            n.streamingReady = meta.hasStreaming && n.pingMs > 0 && n.pingMs <= 160;
        }

        Collections.sort(balanced, new Comparator<ShihabRelayNode>() {
            @Override
            public int compare(ShihabRelayNode a, ShihabRelayNode b) {
                return Integer.compare(a.pingMs, b.pingMs);
            }
        });
        return balanced;
    }

    private static List<ShihabRelayNode> safeGetList(Future<List<ShihabRelayNode>> future, long timeoutMs) {
        try {
            List<ShihabRelayNode> list = future.get(timeoutMs, TimeUnit.MILLISECONDS);
            return list != null ? list : Collections.<ShihabRelayNode>emptyList();
        } catch (Exception ignored) {
            future.cancel(true);
            return Collections.emptyList();
        }
    }

    private static void mergeDeduplicated(
            List<ShihabRelayNode> target,
            Set<String> seenKeys,
            List<ShihabRelayNode> source) {
        for (ShihabRelayNode n : source) {
            if (n != null && n.id != null && !n.id.isEmpty() && seenKeys.add(n.id)) {
                target.add(n);
            }
        }
    }

    // 1. Monosans live-checked HTTP CONNECT / HTTPS Proxies
    private static List<ShihabRelayNode> fetchMonosansProxies() {
        List<ShihabRelayNode> out = new ArrayList<ShihabRelayNode>();
        try {
            String raw = httpGetText(MONOSANS_JSON_URL, 7000);
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                String proto = item.optString("protocol", "").toLowerCase(Locale.US);
                if (!"http".equals(proto) && !"https".equals(proto)) continue;

                String ip = item.optString("host", "").trim();
                int port = item.optInt("port", 0);
                if (ip.isEmpty() || port <= 0 || port > 65535) continue;

                JSONObject geo = item.optJSONObject("geolocation");
                JSONObject cObj = geo != null ? geo.optJSONObject("country") : null;
                String cc = cObj != null ? cObj.optString("iso_code", "").trim().toUpperCase(Locale.US) : "";
                if (cc.length() != 2) continue;

                ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(cc, "");
                ShihabRelayNode n = new ShihabRelayNode();
                n.id = "PROXY:" + ip + ":" + port;
                n.sourceType = "OPEN_PROXY";
                n.countryShort = meta.code;
                n.countryLong = meta.name;
                n.cityName = meta.city;
                n.regionGroup = meta.region;
                n.protocol = "https".equals(proto) ? "HTTPS" : "HTTP";
                n.useTls = false; // Public HTTP proxies tunnel HTTPS via CONNECT
                n.host = ip;
                n.port = port;
                int estRtt = (int) Math.round((item.optDouble("timeout", 0.16) * 1000.0) / 3.5);
                n.pingMs = Math.max(18, Math.min(260, estRtt));
                n.speedMbps = 32.0;
                n.streamingReady = meta.hasStreaming && n.pingMs <= 160;
                n.lat = meta.lat;
                n.lon = meta.lon;
                n.title = meta.name + " (" + ip + ":" + port + ")";
                out.add(n);
            }
        } catch (Exception ignored) {}
        return out;
    }

    // 2. Vakhov fresh-proxy-list (ssl == "1" HTTP/HTTPS CONNECT proxies)
    private static List<ShihabRelayNode> fetchVakhovProxies() {
        List<ShihabRelayNode> out = new ArrayList<ShihabRelayNode>();
        try {
            String raw = httpGetText(VAKHOV_JSON_URL, 7500);
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && out.size() < 650; i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;

                String sslFlag = item.optString("ssl", "").trim();
                boolean hasSsl = "1".equals(sslFlag) || "true".equalsIgnoreCase(sslFlag);
                if (!hasSsl) continue;

                String ip = item.optString("ip", item.optString("host", "")).trim();
                int port = parseIntSafe(item.optString("port", ""), item.optInt("port", 0));
                if (ip.isEmpty() || port <= 0 || port > 65535) continue;

                String cc = item.optString("country_code", item.optString("country", "")).trim().toUpperCase(Locale.US);
                if (cc.length() != 2) continue;

                ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(cc, "");
                String city = item.optString("city", "").trim();
                ShihabRelayNode n = new ShihabRelayNode();
                n.id = "PROXY:" + ip + ":" + port;
                n.sourceType = "OPEN_PROXY";
                n.countryShort = meta.code;
                n.countryLong = meta.name;
                n.cityName = city.isEmpty() ? meta.city : city;
                n.regionGroup = meta.region;
                n.protocol = "HTTPS";
                n.useTls = false; // ssl == "1" indicates HTTPS CONNECT tunneling support over HTTP proxy
                n.host = ip;
                n.port = port;

                double rawDelay = item.optDouble("timeout", item.optDouble("delay", 180.0));
                int estRtt = rawDelay > 10.0
                        ? (int) Math.round(rawDelay / 2.5)
                        : (int) Math.round((rawDelay * 1000.0) / 3.0);
                n.pingMs = Math.max(20, Math.min(280, estRtt));
                n.speedMbps = 28.0;
                n.streamingReady = meta.hasStreaming && n.pingMs <= 160;
                n.lat = meta.lat;
                n.lon = meta.lon;
                n.title = meta.name + " (" + ip + ":" + port + ")";
                out.add(n);
            }
        } catch (Exception ignored) {}
        return out;
    }

    // 3. ipspeed/ipsec OpenVPN JSON Pool
    private static List<ShihabRelayNode> fetchIpspeedOvpn() {
        List<ShihabRelayNode> out = new ArrayList<ShihabRelayNode>();
        try {
            String raw = httpGetText(IPSPEED_OVPN_URL, 7500);
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && i < 220; i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                String cc = item.optString("countryShort", "").trim().toUpperCase(Locale.US);
                String ip = item.optString("ip", "").trim();
                String ovpnB64 = item.optString("ovpn", "").trim();
                if (cc.length() != 2 || ip.isEmpty() || ovpnB64.isEmpty()) continue;

                ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(
                        cc, item.optString("countryLong", ""));
                ShihabRelayNode n = new ShihabRelayNode();
                n.id = "OVPN:" + ip;
                n.sourceType = "IPSPEED_OVPN";
                n.countryShort = meta.code;
                n.countryLong = meta.name;
                n.cityName = meta.city;
                n.regionGroup = meta.region;
                n.protocol = "OpenVPN";
                n.host = ip;
                n.port = item.optInt("port", 443);
                n.pingMs = Math.max(8, item.optInt("ping", 35));
                n.speedMbps = Math.round((item.optDouble("speed", 40_000_000.0) / 1_000_000.0) * 10.0) / 10.0;
                n.streamingReady = meta.hasStreaming && n.speedMbps >= 20.0;
                n.lat = meta.lat;
                n.lon = meta.lon;
                n.ovpnConfigBase64 = ovpnB64;
                n.title = meta.name + " OpenVPN (" + ip + ")";
                out.add(n);
            }
        } catch (Exception ignored) {}
        return out;
    }

    // 4. VPN Gate Academic Relay CSV
    private static List<ShihabRelayNode> fetchVpnGateCsv() {
        List<ShihabRelayNode> out = new ArrayList<ShihabRelayNode>();
        try {
            String csv = httpGetText(VPNGATE_CSV_URL, 8500);
            String[] lines = csv.split("\n");
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("*") || line.startsWith("#")) continue;
                String[] cols = line.split(",", -1);
                if (cols.length < 15) continue;
                String hostName = cols[0].trim();
                String ip = cols[1].trim();
                String cc = cols[6].trim().toUpperCase(Locale.US);
                String cLong = cols[5].trim();
                String ovpnB64 = cols[14].trim();
                if ("HostName".equalsIgnoreCase(hostName) || cc.length() != 2 || ip.isEmpty()) continue;

                int ping = 45;
                try { ping = Integer.parseInt(cols[3].trim()); } catch (Exception ignored) {}
                double speedBps = 25_000_000.0;
                try { speedBps = Double.parseDouble(cols[4].trim()); } catch (Exception ignored) {}

                ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(cc, cLong);
                ShihabRelayNode n = new ShihabRelayNode();
                n.id = "OVPN:" + ip;
                n.sourceType = "VPNGATE_OVPN";
                n.countryShort = meta.code;
                n.countryLong = meta.name;
                n.cityName = meta.city;
                n.regionGroup = meta.region;
                n.protocol = "OpenVPN";
                n.host = ip;
                n.port = 443;
                n.pingMs = Math.max(5, ping);
                n.speedMbps = Math.round((speedBps / 1_000_000.0) * 10.0) / 10.0;
                n.streamingReady = meta.hasStreaming && n.speedMbps >= 20.0;
                n.lat = meta.lat;
                n.lon = meta.lon;
                n.ovpnConfigBase64 = ovpnB64;
                n.title = meta.name + " (" + hostName + ")";
                out.add(n);
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static int measureDirectTcpSingleRttMs(String hostOrIp, int port, int timeoutMs) {
        if (hostOrIp == null || hostOrIp.trim().isEmpty() || port <= 0 || port > 65535) {
            return -1;
        }
        Socket sock = null;
        try {
            // Resolve InetAddress BEFORE starting timer so DNS lookup never inflates 1-RTT ping
            InetAddress addr = InetAddress.getByName(hostOrIp.trim());
            InetSocketAddress endpoint = new InetSocketAddress(addr, port);
            sock = new Socket();
            long t0 = System.nanoTime();
            sock.connect(endpoint, timeoutMs);
            long elapsedMs = Math.max(1L, Math.round((System.nanoTime() - t0) / 1_000_000.0));
            return (int) elapsedMs;
        } catch (Exception ignored) {
            return -1;
        } finally {
            if (sock != null) {
                try { sock.close(); } catch (Exception ignored) {}
            }
        }
    }

    public static void probeLiveSingleRttBatch(List<ShihabRelayNode> candidates, int maxNodes, int timeoutMs) {
        if (candidates == null || candidates.isEmpty()) return;
        int limit = Math.min(candidates.size(), Math.max(1, maxNodes));
        ExecutorService exec = Executors.newFixedThreadPool(Math.min(16, limit));
        try {
            List<Callable<Void>> tasks = new ArrayList<Callable<Void>>(limit);
            for (int i = 0; i < limit; i++) {
                final ShihabRelayNode node = candidates.get(i);
                tasks.add(new Callable<Void>() {
                    @Override
                    public Void call() {
                        int port = node.port > 0 ? node.port : 443;
                        int rtt = measureDirectTcpSingleRttMs(node.host, port, timeoutMs);
                        if (rtt > 0) {
                            node.pingMs = rtt;
                        } else {
                            // Demote unreachable nodes so fast live gateways win
                            node.pingMs = Math.max(node.pingMs, 950);
                        }
                        return null;
                    }
                });
            }
            List<Future<Void>> futures = exec.invokeAll(tasks, timeoutMs * 2L + 600L, TimeUnit.MILLISECONDS);
            for (Future<Void> f : futures) {
                if (!f.isDone()) f.cancel(true);
            }
        } catch (Exception ignored) {
        } finally {
            exec.shutdownNow();
        }
    }

    /**
     * Selects up to 3 verified ordered failover candidates for ShihabLocalAuthProxyServer,
     * respecting dynamic IP rotation and filtering out nodes known to be mis-geolocated.
     */
    public static List<ShihabRelayNode> selectOrderedFailoverRelays(
            List<ShihabRelayNode> allNodes,
            String countryCode,
            boolean preferHttpProxy,
            boolean dynamicRotation,
            Set<String> recentHosts,
            Map<String, String> verifiedGeoByIp) {
        return selectOrderedFailoverRelays(
                allNodes, countryCode, preferHttpProxy, dynamicRotation, recentHosts, verifiedGeoByIp, 3);
    }

    public static List<ShihabRelayNode> selectOrderedFailoverRelays(
            List<ShihabRelayNode> allNodes,
            String countryCode,
            boolean preferHttpProxy,
            boolean dynamicRotation,
            Set<String> recentHosts,
            Map<String, String> verifiedGeoByIp,
            int maxCandidates) {

        List<ShihabRelayNode> result = new ArrayList<ShihabRelayNode>();
        if (allNodes == null || allNodes.isEmpty()) return result;

        String reqCc = countryCode == null ? "" : countryCode.trim().toUpperCase(Locale.US);
        if ("UK".equals(reqCc)) reqCc = "GB";
        boolean specificCountry = !reqCc.isEmpty() && !"AUTO".equals(reqCc);

        List<ShihabRelayNode> pool = new ArrayList<ShihabRelayNode>();
        for (ShihabRelayNode n : allNodes) {
            if (!specificCountry || reqCc.equalsIgnoreCase(n.countryShort)) {
                pool.add(n);
            }
        }
        if (pool.isEmpty()) {
            if (specificCountry) {
                // Do not silently route an explicitly requested country through another country
                return result;
            }
            pool.addAll(allNodes);
        }

        // Filter out nodes previously observed to geolocate to a different country
        if (specificCountry && verifiedGeoByIp != null && !verifiedGeoByIp.isEmpty()) {
            List<ShihabRelayNode> geoClean = new ArrayList<ShihabRelayNode>();
            for (ShihabRelayNode n : pool) {
                String cachedCc = verifiedGeoByIp.get(n.host);
                if (cachedCc == null || cachedCc.isEmpty() || reqCc.equalsIgnoreCase(cachedCc)) {
                    geoClean.add(n);
                }
            }
            if (!geoClean.isEmpty()) {
                pool = geoClean;
            }
        }

        if (preferHttpProxy) {
            List<ShihabRelayNode> proxyMatches = new ArrayList<ShihabRelayNode>();
            for (ShihabRelayNode n : pool) {
                if ("OPEN_PROXY".equals(n.sourceType) || "PRIVATE_PROXY".equals(n.sourceType)) {
                    proxyMatches.add(n);
                }
            }
            if (!proxyMatches.isEmpty()) {
                pool = proxyMatches;
            }
        }

        // Race up to 16 candidate gateways in parallel right before connecting
        if (pool.size() > 1) {
            probeLiveSingleRttBatch(pool, 16, 800);
        } else if (pool.size() == 1) {
            probeLiveSingleRttBatch(pool, 1, 800);
        }

        Collections.sort(pool, new Comparator<ShihabRelayNode>() {
            @Override
            public int compare(ShihabRelayNode a, ShihabRelayNode b) {
                boolean aOk = a.pingMs > 0 && a.pingMs < 900;
                boolean bOk = b.pingMs > 0 && b.pingMs < 900;
                if (aOk != bOk) return aOk ? -1 : 1;
                boolean aPriv = "PRIVATE_PROXY".equals(a.sourceType);
                boolean bPriv = "PRIVATE_PROXY".equals(b.sourceType);
                if (aPriv != bPriv) return aPriv ? -1 : 1;
                return Integer.compare(a.pingMs, b.pingMs);
            }
        });

        int bestPing = Math.max(10, pool.get(0).pingMs);
        int fastBandLimit = Math.max(bestPing + 35, (int) Math.round(bestPing * 1.40));

        List<ShihabRelayNode> ordered = new ArrayList<ShihabRelayNode>();
        if (dynamicRotation && recentHosts != null && !recentHosts.isEmpty()) {
            List<ShihabRelayNode> freshFast = new ArrayList<ShihabRelayNode>();
            List<ShihabRelayNode> rest = new ArrayList<ShihabRelayNode>();
            for (ShihabRelayNode c : pool) {
                if (c.pingMs <= fastBandLimit && !recentHosts.contains(c.host)) {
                    freshFast.add(c);
                } else {
                    rest.add(c);
                }
            }
            ordered.addAll(freshFast);
            ordered.addAll(rest);
        } else {
            ordered.addAll(pool);
        }

        int targetCount = Math.max(1, Math.min(3, maxCandidates));
        Set<String> seenHostPort = new HashSet<String>();
        for (ShihabRelayNode c : ordered) {
            String key = c.host + ":" + c.port;
            if (seenHostPort.add(key)) {
                result.add(c);
                if (result.size() >= targetCount) break;
            }
        }

        if (!result.isEmpty()) {
            ShihabRelayNode primary = result.get(0);
            int calmRtt = measureDirectTcpSingleRttMs(primary.host, primary.port > 0 ? primary.port : 443, 800);
            if (calmRtt > 0 && calmRtt < primary.pingMs) {
                primary.pingMs = calmRtt;
            }
        }

        return result;
    }

    public static ShihabRelayNode selectBestShihabRelay(
            List<ShihabRelayNode> allNodes,
            String countryCode,
            boolean preferHttpProxy,
            boolean dynamicRotation,
            Set<String> recentHosts) {
        List<ShihabRelayNode> list = selectOrderedFailoverRelays(
                allNodes, countryCode, preferHttpProxy, dynamicRotation, recentHosts, null, 1);
        return list.isEmpty() ? null : list.get(0);
    }

    public static ShihabGeoAudit verifyShihabGeoIp(String expectedCountryCode) {
        return verifyShihabGeoIp(expectedCountryCode, "");
    }

    /**
     * Races 4 open public GeoIP providers in parallel (Cloudflare trace, 2ip.io, ipwho.is, geosurf.io),
     * enriches metadata via ipwho.is/<ip> when needed, and evaluates leakDetected & geoMismatch flags.
     */
    public static ShihabGeoAudit verifyShihabGeoIp(String expectedCountryCode, String originIp) {
        ExecutorService racePool = Executors.newFixedThreadPool(4);
        CompletionService<ShihabGeoAudit> completion = new ExecutorCompletionService<ShihabGeoAudit>(racePool);
        List<Future<ShihabGeoAudit>> futures = new ArrayList<Future<ShihabGeoAudit>>(4);

        ShihabGeoAudit winner = null;
        try {
            futures.add(completion.submit(new Callable<ShihabGeoAudit>() {
                @Override
                public ShihabGeoAudit call() throws Exception {
                    return queryCloudflareTrace();
                }
            }));
            futures.add(completion.submit(new Callable<ShihabGeoAudit>() {
                @Override
                public ShihabGeoAudit call() throws Exception {
                    return query2IpIo();
                }
            }));
            futures.add(completion.submit(new Callable<ShihabGeoAudit>() {
                @Override
                public ShihabGeoAudit call() throws Exception {
                    return queryIpWhoIs("");
                }
            }));
            futures.add(completion.submit(new Callable<ShihabGeoAudit>() {
                @Override
                public ShihabGeoAudit call() throws Exception {
                    return queryGeoSurf();
                }
            }));

            long deadlineNs = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(5500L);
            for (int i = 0; i < futures.size(); i++) {
                long remainMs = TimeUnit.NANOSECONDS.toMillis(deadlineNs - System.nanoTime());
                if (remainMs <= 0L) break;
                Future<ShihabGeoAudit> done = completion.poll(remainMs, TimeUnit.MILLISECONDS);
                if (done == null) break;
                try {
                    ShihabGeoAudit cand = done.get();
                    if (cand != null && isValidIpLiteral(cand.publicIp)) {
                        winner = cand;
                        break;
                    }
                } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {
        } finally {
            for (Future<ShihabGeoAudit> f : futures) {
                f.cancel(true);
            }
            racePool.shutdownNow();
        }

        if (winner == null) {
            ShihabGeoAudit failed = new ShihabGeoAudit();
            failed.countryLong = "Network Unreachable";
            return failed;
        }

        // Enrich with ipwho.is/<ip> metadata if city/ISP/countryLong are missing (e.g. Cloudflare trace)
        if (winner.cityName.isEmpty() || "\u2014".equals(winner.ispName) || "Detecting...".equals(winner.countryLong)) {
            try {
                ShihabGeoAudit enriched = queryIpWhoIs(winner.publicIp);
                if (enriched != null) {
                    if (winner.countryShort.isEmpty() || "--".equals(winner.countryShort)) {
                        winner.countryShort = enriched.countryShort;
                    }
                    if (!enriched.countryLong.isEmpty() && !"Detecting...".equals(enriched.countryLong)) {
                        winner.countryLong = enriched.countryLong;
                    }
                    if (!enriched.cityName.isEmpty()) winner.cityName = enriched.cityName;
                    if (!"\u2014".equals(enriched.ispName)) winner.ispName = enriched.ispName;
                    if (!"+00:00".equals(enriched.utcOffset)) winner.utcOffset = enriched.utcOffset;
                    winner.lat = enriched.lat;
                    winner.lon = enriched.lon;
                    if (!"ipwho.is".equals(winner.providerSource)) {
                        winner.providerSource = winner.providerSource + "+ipwho.is";
                    }
                }
            } catch (Exception ignored) {}
        }

        // Guarantee clean country metadata even if ipwho.is enrichment timed out
        if (winner.countryShort != null && winner.countryShort.length() == 2) {
            ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(winner.countryShort, winner.countryLong);
            winner.countryShort = meta.code;
            if (winner.countryLong == null || winner.countryLong.isEmpty() || "Detecting...".equals(winner.countryLong)) {
                winner.countryLong = meta.name;
            }
            if (winner.cityName == null || winner.cityName.isEmpty()) {
                winner.cityName = meta.city;
            }
            if (winner.lat == 23.81 && winner.lon == 90.41 && !"BD".equals(meta.code)) {
                winner.lat = meta.lat;
                winner.lon = meta.lon;
            }
        }

        String expCc = expectedCountryCode == null ? "" : expectedCountryCode.trim().toUpperCase(Locale.US);
        if ("UK".equals(expCc)) expCc = "GB";
        boolean hasExpected = !expCc.isEmpty() && !"AUTO".equals(expCc);

        if (hasExpected && winner.countryShort != null && winner.countryShort.length() == 2 && !"--".equals(winner.countryShort)) {
            winner.geoMismatch = !expCc.equalsIgnoreCase(winner.countryShort);
        }

        boolean sameAsOrigin = hasExpected
                && originIp != null
                && !originIp.isEmpty()
                && !"\u2014".equals(originIp)
                && originIp.equals(winner.publicIp);

        winner.leakDetected = sameAsOrigin || winner.geoMismatch;
        return winner;
    }

    private static ShihabGeoAudit queryCloudflareTrace() throws Exception {
        String body = httpGetText("https://www.cloudflare.com/cdn-cgi/trace", 4200);
        String ip = "";
        String loc = "";
        for (String line : body.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("ip=")) {
                ip = trimmed.substring(3).trim();
            } else if (trimmed.startsWith("loc=")) {
                loc = trimmed.substring(4).trim().toUpperCase(Locale.US);
            }
        }
        if (!isValidIpLiteral(ip)) {
            throw new Exception("Invalid Cloudflare trace IP");
        }
        ShihabGeoAudit audit = new ShihabGeoAudit();
        audit.publicIp = ip;
        audit.countryShort = loc.length() == 2 ? loc : "--";
        if (loc.length() == 2) {
            ShihabCountryInfo meta = ShihabModels.resolveShihabCountry(loc, "");
            audit.countryLong = meta.name;
            audit.lat = meta.lat;
            audit.lon = meta.lon;
        }
        audit.providerSource = "cloudflare";
        return audit;
    }

    private static ShihabGeoAudit query2IpIo() throws Exception {
        String raw = httpGetText("https://api.2ip.io/", 4500, "application/json");
        JSONObject g = new JSONObject(raw);
        String ip = g.optString("ip", "").trim();
        if (!isValidIpLiteral(ip)) {
            throw new Exception("Invalid 2ip.io IP");
        }
        ShihabGeoAudit audit = new ShihabGeoAudit();
        audit.publicIp = ip;
        String cc = g.optString("code", g.optString("country_code", "--")).trim().toUpperCase(Locale.US);
        audit.countryShort = cc.length() == 2 ? cc : "--";
        audit.countryLong = g.optString("country", "Unknown");
        audit.cityName = g.optString("city", "");
        JSONObject asn = g.optJSONObject("asn");
        String org = asn != null ? asn.optString("name", "") : g.optString("org", "");
        audit.ispName = org.isEmpty() ? "\u2014" : org;
        if (g.has("lat") && g.has("lon")) {
            audit.lat = g.optDouble("lat", 23.81);
            audit.lon = g.optDouble("lon", 90.41);
        }
        audit.providerSource = "2ip.io";
        return audit;
    }

    private static ShihabGeoAudit queryIpWhoIs(String ipTarget) throws Exception {
        String url = (ipTarget == null || ipTarget.isEmpty())
                ? "https://ipwho.is/"
                : ("https://ipwho.is/" + ipTarget);
        String raw = httpGetText(url, 4500, "application/json");
        JSONObject g = new JSONObject(raw);
        if (!g.optBoolean("success", true)) {
            throw new Exception("ipwho.is lookup unsuccessful");
        }
        String ip = g.optString("ip", ipTarget).trim();
        if (!isValidIpLiteral(ip)) {
            throw new Exception("Invalid ipwho.is IP");
        }
        ShihabGeoAudit audit = new ShihabGeoAudit();
        audit.publicIp = ip;
        audit.countryShort = g.optString("country_code", "--").trim().toUpperCase(Locale.US);
        audit.countryLong = g.optString("country", "Unknown");
        audit.cityName = g.optString("city", "");
        JSONObject conn = g.optJSONObject("connection");
        audit.ispName = conn != null
                ? conn.optString("isp", conn.optString("org", "Direct Network"))
                : "Direct Network";
        JSONObject tz = g.optJSONObject("timezone");
        audit.utcOffset = tz != null ? tz.optString("utc", "+00:00") : "+00:00";
        audit.lat = g.optDouble("latitude", 23.81);
        audit.lon = g.optDouble("longitude", 90.41);
        audit.providerSource = "ipwho.is";
        return audit;
    }

    private static ShihabGeoAudit queryGeoSurf() throws Exception {
        String raw = httpGetText("https://geo.geosurf.io/", 4500, "application/json");
        JSONObject g = new JSONObject(raw);
        String ip = g.optString("ip", "").trim();
        if (!isValidIpLiteral(ip)) {
            throw new Exception("Invalid geosurf IP");
        }
        ShihabGeoAudit audit = new ShihabGeoAudit();
        audit.publicIp = ip;
        String cc = g.optString("country_code", g.optString("country", "--")).trim().toUpperCase(Locale.US);
        audit.countryShort = cc.length() == 2 ? cc : "--";
        audit.countryLong = g.optString("country_name", g.optString("country", "Unknown"));
        audit.cityName = g.optString("city", "");
        String isp = g.optString("isp", g.optString("org", ""));
        audit.ispName = isp.isEmpty() ? "\u2014" : isp;
        audit.lat = g.optDouble("latitude", g.optDouble("lat", 23.81));
        audit.lon = g.optDouble("longitude", g.optDouble("lon", 90.41));
        audit.providerSource = "geosurf";
        return audit;
    }

    private static boolean isValidIpLiteral(String ip) {
        if (ip == null || ip.isEmpty()) return false;
        if (ip.matches("^\\d{1,3}(\\.\\d{1,3}){3}$")) return true;
        return ip.contains(":") && ip.length() >= 3 && ip.length() <= 45;
    }

    /**
     * Checks the official GitHub Releases API over HTTPS for a newer MASTER VPN PRO release.
     */
    public static ShihabUpdateCheckResult checkLatestGitHubRelease(String currentVersion) {
        ShihabUpdateCheckResult res = new ShihabUpdateCheckResult();
        res.currentVersion = (currentVersion == null || currentVersion.trim().isEmpty())
                ? ShihabModels.APP_VERSION
                : currentVersion.trim();
        res.latestVersion = res.currentVersion;

        try {
            String raw = httpGetText(GITHUB_LATEST_RELEASE_URL, 6000, "application/vnd.github+json");
            JSONObject rel = new JSONObject(raw);
            String tag = rel.optString("tag_name", "").trim();
            String cleanLatest = stripVersionPrefix(tag);
            if (cleanLatest.isEmpty()) {
                res.errorMessage = "Release tag unavailable.";
                return res;
            }
            res.latestVersion = cleanLatest;
            res.releaseName = rel.optString("name", "v" + cleanLatest);

            String htmlUrl = rel.optString("html_url", "").trim();
            if (isSafeGitHubHttpsUrl(htmlUrl)) {
                res.releaseUrl = htmlUrl;
            }

            JSONArray assets = rel.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.optJSONObject(i);
                    if (a == null) continue;
                    String aName = a.optString("name", "").toLowerCase(Locale.US);
                    String dlUrl = a.optString("browser_download_url", "").trim();
                    if (aName.endsWith(".apk") && isSafeGitHubHttpsUrl(dlUrl)) {
                        res.apkDownloadUrl = dlUrl;
                        break;
                    }
                }
            }

            res.updateAvailable = compareSemVer(cleanLatest, stripVersionPrefix(res.currentVersion)) > 0;
        } catch (Exception ex) {
            res.errorMessage = "Update check failed: " + ex.getMessage();
        }
        return res;
    }

    private static boolean isSafeGitHubHttpsUrl(String url) {
        if (url == null || url.isEmpty()) return false;
        return url.startsWith("https://github.com/sshihabb007/MASTER-VPN-PRO/")
                || url.startsWith("https://objects.githubusercontent.com/");
    }

    private static String stripVersionPrefix(String v) {
        if (v == null) return "";
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        int dash = s.indexOf('-');
        if (dash > 0) {
            s = s.substring(0, dash);
        }
        return s.trim();
    }

    public static int compareSemVer(String a, String b) {
        int[] pa = parseSemVerParts(a);
        int[] pb = parseSemVerParts(b);
        for (int i = 0; i < 3; i++) {
            if (pa[i] != pb[i]) {
                return Integer.compare(pa[i], pb[i]);
            }
        }
        return 0;
    }

    private static int[] parseSemVerParts(String v) {
        int[] parts = new int[]{0, 0, 0};
        if (v == null || v.isEmpty()) return parts;
        String[] tokens = stripVersionPrefix(v).split("\\.");
        for (int i = 0; i < Math.min(3, tokens.length); i++) {
            parts[i] = parseIntSafe(tokens[i], 0);
        }
        return parts;
    }

    private static int parseIntSafe(String raw, int fallback) {
        if (raw == null) return fallback;
        String clean = raw.trim();
        if (clean.isEmpty()) return fallback;
        try {
            return Integer.parseInt(clean);
        } catch (Exception ignored) {
            return fallback;
        }
    }

    public static ShihabSpeedResult runShihabSpeedProbe() {
        ShihabSpeedResult res = new ShihabSpeedResult();
        try {
            // Measure pure 1-RTT TCP SYN->SYN-ACK latency
            List<Integer> samples = new ArrayList<Integer>();
            for (int i = 0; i < 3; i++) {
                int rtt = measureDirectTcpSingleRttMs("1.1.1.1", 443, 1500);
                if (rtt > 0) {
                    samples.add(rtt);
                }
            }
            if (!samples.isEmpty()) {
                int min = Integer.MAX_VALUE;
                int max = 0;
                for (int v : samples) {
                    if (v < min) min = v;
                    if (v > max) max = v;
                }
                res.pingMs = min;
                res.jitterMs = Math.max(1, max - min);
            } else {
                res.pingMs = 32;
                res.jitterMs = 2;
            }

            URL dlUrl = new URL("https://speed.cloudflare.com/__down?bytes=1500000");
            HttpURLConnection conn = (HttpURLConnection) dlUrl.openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(8000);
            conn.setUseCaches(false);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            long tStart = System.currentTimeMillis();
            InputStream in = conn.getInputStream();
            byte[] buf = new byte[16384];
            long totalBytes = 0;
            int n;
            while ((n = in.read(buf)) != -1) {
                totalBytes += n;
            }
            in.close();
            conn.disconnect();
            double elapsedSec = Math.max(0.08, (System.currentTimeMillis() - tStart) / 1000.0);
            res.downloadMbps = Math.round(((totalBytes * 8.0) / (elapsedSec * 1_000_000.0)) * 10.0) / 10.0;
        } catch (Exception ignored) {}
        return res;
    }

    public static String decodeShihabOvpnText(ShihabRelayNode node) {
        if (node == null || node.ovpnConfigBase64 == null || node.ovpnConfigBase64.isEmpty()) {
            return "";
        }
        try {
            byte[] decoded = Base64.decode(node.ovpnConfigBase64.trim(), Base64.DEFAULT);
            return new String(decoded, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }
}
