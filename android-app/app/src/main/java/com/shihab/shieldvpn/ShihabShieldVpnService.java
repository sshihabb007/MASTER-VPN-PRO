package com.shihab.shieldvpn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.net.Ikev2VpnProfile;
import android.net.ProxyInfo;
import android.net.TrafficStats;
import android.net.VpnManager;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;

import com.shihab.shieldvpn.ShihabLocalAuthProxyServer.SocketProtector;
import com.shihab.shieldvpn.ShihabLocalAuthProxyServer.UpstreamEndpoint;

import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * Shihab Shield VPN — Android VpnService Engine (v1.4.0).
 * Establishes Android TUN interface with Secure DNS Shield, Local Loopback Authenticated
 * 3-Node Failover HTTP/HTTPS Proxy Relay (Android 10+), Live Throughput Foreground Notification,
 * Per-App Split-Tunneling, and Android 11+ VpnManager IKEv2/IPsec Provisioning.
 * Engineered by Mehedi Hasan Shihab (sshihabb007).
 */
public class ShihabShieldVpnService extends VpnService {

    public static final String ACTION_CONNECT = "com.shihab.shieldvpn.ACTION_CONNECT";
    public static final String ACTION_DISCONNECT = "com.shihab.shieldvpn.ACTION_DISCONNECT";

    public static final String EXTRA_HOST = "extra_host";
    public static final String EXTRA_PORT = "extra_port";
    public static final String EXTRA_COUNTRY = "extra_country";
    public static final String EXTRA_COUNTRY_LONG = "extra_country_long";
    public static final String EXTRA_PROTOCOL = "extra_protocol";
    public static final String EXTRA_DNS = "extra_dns";
    public static final String EXTRA_ATTACH_PROXY = "extra_attach_proxy";
    public static final String EXTRA_BYPASS_PKGS = "extra_bypass_pkgs";

    // v1.4.0 Loopback multi-node failover & authenticated proxy extras
    public static final String EXTRA_UPSTREAM_LIST_JSON = "extra_upstream_list_json";
    public static final String EXTRA_PROXY_HOST = "extra_proxy_host";
    public static final String EXTRA_PROXY_PORT = "extra_proxy_port";
    public static final String EXTRA_PROXY_USER = "extra_proxy_user";
    public static final String EXTRA_PROXY_PASS = "extra_proxy_pass";
    public static final String EXTRA_PROXY_TLS = "extra_proxy_tls";

    private static final String CHANNEL_ID = "shihab_shield_vpn_channel";
    private static final int NOTIFICATION_ID = 38195;

    private static volatile boolean sConnected = false;
    private static volatile long sConnectedSinceMs = 0L;
    private static volatile long sConnectedAtElapsedMs = 0L;
    private static volatile String sActiveEndpoint = "";
    private static volatile String sActiveCountryCode = "";
    private static volatile String sActiveCountryLong = "";
    private static volatile String sActiveModeSummary = "";

    private static volatile long sLiveRxBytes = 0L;
    private static volatile long sLiveTxBytes = 0L;
    private static volatile long sLiveDownBps = 0L;
    private static volatile long sLiveUpBps = 0L;
    private static volatile String sLiveActiveHost = "";
    private static volatile int sLiveLocalProxyPort = -1;

    private ParcelFileDescriptor mShihabTunInterface;
    private volatile ShihabLocalAuthProxyServer mLocalProxyServer;
    private ScheduledExecutorService mNotificationTicker;

    private long mBaseTrafficRx = 0L;
    private long mBaseTrafficTx = 0L;
    private long mPrevSampleRx = 0L;
    private long mPrevSampleTx = 0L;

    public static boolean isShihabTunnelConnected() {
        return sConnected;
    }

    public static boolean isServiceRunning() {
        return sConnected;
    }

    public static long getShihabConnectedSinceMs() {
        return sConnectedSinceMs;
    }

    public static long getLiveConnectedSinceMs() {
        return sConnectedAtElapsedMs;
    }

    public static long getLiveRxBytes() {
        return sLiveRxBytes;
    }

    public static long getLiveTxBytes() {
        return sLiveTxBytes;
    }

    public static long getLiveDownBps() {
        return sLiveDownBps;
    }

    public static long getLiveUpBps() {
        return sLiveUpBps;
    }

    public static String getLiveActiveHost() {
        return sLiveActiveHost;
    }

    public static int getLiveLocalProxyPort() {
        return sLiveLocalProxyPort;
    }

    public static String getShihabActiveEndpoint() {
        return sActiveEndpoint;
    }

    public static String getShihabActiveCountryCode() {
        return sActiveCountryCode;
    }

    public static String getShihabActiveCountryLong() {
        return sActiveCountryLong;
    }

    public static String getShihabActiveModeSummary() {
        return sActiveModeSummary;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || ACTION_DISCONNECT.equals(intent.getAction())) {
            stopShihabTunnel();
            return START_NOT_STICKY;
        }

        if (ACTION_CONNECT.equals(intent.getAction())) {
            String cc = intent.getStringExtra(EXTRA_COUNTRY);
            String cLong = intent.getStringExtra(EXTRA_COUNTRY_LONG);
            String dnsLabel = intent.getStringExtra(EXTRA_DNS);
            boolean attachProxy = intent.getBooleanExtra(EXTRA_ATTACH_PROXY, true);
            String bypassCsv = intent.getStringExtra(EXTRA_BYPASS_PKGS);
            List<UpstreamEndpoint> upstreams = resolveUpstreamsFromIntent(intent);

            startShihabTunnel(upstreams, cc, cLong, dnsLabel, attachProxy, bypassCsv);
            return START_STICKY;
        }
        return START_NOT_STICKY;
    }

    private List<UpstreamEndpoint> resolveUpstreamsFromIntent(Intent intent) {
        String listJson = intent.getStringExtra(EXTRA_UPSTREAM_LIST_JSON);
        List<UpstreamEndpoint> parsed = ShihabLocalAuthProxyServer.parseEndpoints(listJson);
        if (!parsed.isEmpty()) {
            return parsed;
        }

        List<UpstreamEndpoint> single = new ArrayList<UpstreamEndpoint>();
        String proxyHost = intent.getStringExtra(EXTRA_PROXY_HOST);
        int proxyPort = intent.getIntExtra(EXTRA_PROXY_PORT, 0);
        if (proxyHost == null || proxyHost.trim().isEmpty()) {
            proxyHost = intent.getStringExtra(EXTRA_HOST);
            proxyPort = intent.getIntExtra(EXTRA_PORT, 0);
        }
        if (proxyHost != null && !proxyHost.trim().isEmpty() && proxyPort > 0 && proxyPort <= 65535) {
            String user = intent.getStringExtra(EXTRA_PROXY_USER);
            String pass = intent.getStringExtra(EXTRA_PROXY_PASS);
            boolean useTls = intent.getBooleanExtra(EXTRA_PROXY_TLS, false);
            single.add(new UpstreamEndpoint(proxyHost.trim(), proxyPort, useTls, user, pass));
        }
        return single;
    }

    private synchronized void startShihabTunnel(
            List<UpstreamEndpoint> upstreams,
            String cc,
            String cLong,
            String dnsLabel,
            boolean attachProxy,
            String bypassCsv) {

        teardownActiveResourcesQuietly();

        final String safeCc = (cc == null || cc.trim().isEmpty()) ? "US" : cc.trim().toUpperCase(Locale.US);
        final String safeCountry = (cLong == null || cLong.trim().isEmpty()) ? "Protected Gateway" : cLong.trim();
        final String[] dnsPair = resolveDnsServers(dnsLabel);

        try {
            Builder builder = new Builder();
            builder.setSession("MASTER VPN PRO (" + safeCc + ")");
            builder.setMtu(1400);
            builder.addAddress("10.214.0.2", 30);

            for (String dnsIp : dnsPair) {
                builder.addDnsServer(dnsIp);
            }

            // Always exclude our own package so GeoIP, feed fetches & local proxy sockets never loop
            try {
                builder.addDisallowedApplication(getPackageName());
            } catch (Exception ignored) {}

            if (bypassCsv != null && !bypassCsv.trim().isEmpty()) {
                for (String pkg : bypassCsv.split(",")) {
                    String cleanPkg = pkg.trim();
                    if (!cleanPkg.isEmpty()) {
                        try {
                            builder.addDisallowedApplication(cleanPkg);
                        } catch (Exception ignored) {}
                    }
                }
            }

            boolean proxyApplied = false;
            int localProxyPort = -1;
            String initialHostDisplay = dnsPair[0];

            if (attachProxy && upstreams != null && !upstreams.isEmpty()
                    && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    ShihabLocalAuthProxyServer server = new ShihabLocalAuthProxyServer(
                            upstreams,
                            new SocketProtector() {
                                @Override
                                public boolean protect(Socket socket) {
                                    return ShihabShieldVpnService.this.protect(socket);
                                }
                            });
                    localProxyPort = server.start();
                    mLocalProxyServer = server;

                    List<String> bypassHosts = Arrays.asList("localhost", "127.0.0.1", "*.local");
                    ProxyInfo proxyInfo = ProxyInfo.buildDirectProxy("127.0.0.1", localProxyPort, bypassHosts);
                    builder.setHttpProxy(proxyInfo);
                    proxyApplied = true;
                    initialHostDisplay = server.getActiveUpstreamHost();
                } catch (Exception proxyEx) {
                    if (mLocalProxyServer != null) {
                        mLocalProxyServer.stop();
                        mLocalProxyServer = null;
                    }
                    new ShihabModels.ShihabPreferencesStore(this).appendLog(
                            "TUNNEL",
                            "Local auth relay start failed (falling back to DNS Shield): " + proxyEx.getMessage());
                }
            } else if (upstreams != null && !upstreams.isEmpty()) {
                initialHostDisplay = upstreams.get(0).hostPort();
            }

            Notification notification = buildShihabForegroundNotification(
                    "MASTER VPN PRO • Connected (" + safeCc + ")",
                    "00:00:00  |  Down: 0 B/s  |  Up: 0 B/s  •  " + initialHostDisplay);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }

            mShihabTunInterface = builder.establish();
            if (mShihabTunInterface == null) {
                stopVpnInternal(true);
                return;
            }

            long rawRx = TrafficStats.getTotalRxBytes();
            long rawTx = TrafficStats.getTotalTxBytes();
            mBaseTrafficRx = rawRx >= 0L ? rawRx : 0L;
            mBaseTrafficTx = rawTx >= 0L ? rawTx : 0L;
            mPrevSampleRx = 0L;
            mPrevSampleTx = 0L;

            sConnected = true;
            sConnectedSinceMs = System.currentTimeMillis();
            sConnectedAtElapsedMs = SystemClock.elapsedRealtime();
            sActiveCountryCode = safeCc;
            sActiveCountryLong = safeCountry;
            sActiveEndpoint = initialHostDisplay;
            sLiveActiveHost = initialHostDisplay;
            sLiveLocalProxyPort = localProxyPort;
            sLiveRxBytes = 0L;
            sLiveTxBytes = 0L;
            sLiveDownBps = 0L;
            sLiveUpBps = 0L;

            int failoverCount = upstreams != null ? upstreams.size() : 0;
            if (proxyApplied) {
                sActiveModeSummary = "Local Relay 127.0.0.1:" + localProxyPort
                        + " (" + failoverCount + "-node failover • DNS " + dnsPair[0] + ")";
            } else {
                sActiveModeSummary = "VpnService DNS Shield (" + dnsPair[0] + ")";
            }

            startLiveNotificationTicker(safeCc, dnsPair[0]);

            new ShihabModels.ShihabPreferencesStore(this).appendLog(
                    "TUNNEL",
                    "Connected " + safeCountry + " [" + sActiveModeSummary + "] -> " + sActiveEndpoint);
        } catch (Exception ex) {
            new ShihabModels.ShihabPreferencesStore(this).appendLog(
                    "TUNNEL",
                    "Failed to establish VpnService: " + ex.getMessage());
            stopVpnInternal(true);
        }
    }

    private void startLiveNotificationTicker(final String countryCode, final String fallbackHost) {
        stopNotificationTickerQuietly();
        mNotificationTicker = Executors.newSingleThreadScheduledExecutor(new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, "ShihabVpnNotifTicker");
                t.setDaemon(true);
                return t;
            }
        });

        mNotificationTicker.scheduleAtFixedRate(new Runnable() {
            @Override
            public void run() {
                if (!sConnected) return;
                try {
                    long curRx;
                    long curTx;
                    String activeHost;

                    ShihabLocalAuthProxyServer proxy = mLocalProxyServer;
                    if (proxy != null && proxy.isRunning()) {
                        curRx = proxy.getTotalRxBytes();
                        curTx = proxy.getTotalTxBytes();
                        String h = proxy.getActiveUpstreamHost();
                        activeHost = (h != null && !h.isEmpty()) ? h : fallbackHost;
                    } else {
                        long totalRx = TrafficStats.getTotalRxBytes();
                        long totalTx = TrafficStats.getTotalTxBytes();
                        curRx = (totalRx >= 0L && totalRx >= mBaseTrafficRx) ? (totalRx - mBaseTrafficRx) : mPrevSampleRx;
                        curTx = (totalTx >= 0L && totalTx >= mBaseTrafficTx) ? (totalTx - mBaseTrafficTx) : mPrevSampleTx;
                        activeHost = fallbackHost;
                    }

                    long downBps = Math.max(0L, curRx - mPrevSampleRx);
                    long upBps = Math.max(0L, curTx - mPrevSampleTx);
                    mPrevSampleRx = curRx;
                    mPrevSampleTx = curTx;

                    sLiveRxBytes = curRx;
                    sLiveTxBytes = curTx;
                    sLiveDownBps = downBps;
                    sLiveUpBps = upBps;
                    sLiveActiveHost = activeHost;
                    if (proxy != null && proxy.isRunning() && activeHost != null && !activeHost.isEmpty()) {
                        sActiveEndpoint = activeHost;
                    }

                    long elapsedSec = Math.max(0L, (SystemClock.elapsedRealtime() - sConnectedAtElapsedMs) / 1000L);
                    String durStr = formatDurationHms(elapsedSec);
                    String title = "MASTER VPN PRO • Connected (" + countryCode + ")";
                    String text = durStr + "  |  Down: " + formatRate(downBps)
                            + "  |  Up: " + formatRate(upBps) + "  •  " + activeHost;

                    NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null && sConnected) {
                        nm.notify(NOTIFICATION_ID, buildShihabForegroundNotification(title, text));
                    }
                } catch (Throwable ignored) {}
            }
        }, 1L, 1L, TimeUnit.SECONDS);
    }

    public synchronized void stopShihabTunnel() {
        stopVpnInternal(true);
    }

    private synchronized void stopVpnInternal(boolean callStopSelf) {
        boolean wasActive = sConnected || mShihabTunInterface != null || mLocalProxyServer != null;

        sConnected = false;
        sConnectedSinceMs = 0L;
        sConnectedAtElapsedMs = 0L;
        sActiveEndpoint = "";
        sActiveCountryCode = "";
        sActiveCountryLong = "";
        sActiveModeSummary = "";
        sLiveRxBytes = 0L;
        sLiveTxBytes = 0L;
        sLiveDownBps = 0L;
        sLiveUpBps = 0L;
        sLiveActiveHost = "";
        sLiveLocalProxyPort = -1;

        teardownActiveResourcesQuietly();

        try {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } catch (Exception ignored) {}

        if (callStopSelf) {
            stopSelf();
        }

        if (wasActive) {
            new ShihabModels.ShihabPreferencesStore(this).appendLog(
                    "TUNNEL",
                    "MASTER VPN PRO VpnService tunnel & local relay disconnected cleanly.");
        }
    }

    private void teardownActiveResourcesQuietly() {
        stopNotificationTickerQuietly();

        if (mLocalProxyServer != null) {
            try {
                mLocalProxyServer.stop();
            } catch (Exception ignored) {}
            mLocalProxyServer = null;
        }

        if (mShihabTunInterface != null) {
            try {
                mShihabTunInterface.close();
            } catch (Exception ignored) {}
            mShihabTunInterface = null;
        }
    }

    private void stopNotificationTickerQuietly() {
        if (mNotificationTicker != null) {
            try {
                mNotificationTicker.shutdownNow();
            } catch (Exception ignored) {}
            mNotificationTicker = null;
        }
    }

    @Override
    public void onRevoke() {
        stopVpnInternal(true);
        super.onRevoke();
    }

    @Override
    public void onDestroy() {
        stopVpnInternal(false);
        super.onDestroy();
    }

    private static String[] resolveDnsServers(String label) {
        if (label != null) {
            if (label.contains("AdGuard")) {
                return new String[]{"94.140.14.14", "94.140.15.15"};
            }
            if (label.contains("Quad9")) {
                return new String[]{"9.9.9.9", "149.112.112.112"};
            }
            if (label.contains("Google")) {
                return new String[]{"8.8.8.8", "8.8.4.4"};
            }
        }
        return new String[]{"1.1.1.1", "1.0.0.1"};
    }

    private Notification buildShihabForegroundNotification(String titleText, String detailText) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "MASTER VPN PRO Status",
                    NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Active VPN tunnel, throughput & DNS protection status");
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }

        Intent openUiIntent = new Intent(this, ShihabMainActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(
                this,
                1,
                openUiIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent discIntent = new Intent(this, ShihabShieldVpnService.class);
        discIntent.setAction(ACTION_DISCONNECT);
        PendingIntent discPending = PendingIntent.getService(
                this,
                2,
                discIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder nb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        nb.setSmallIcon(android.R.drawable.ic_lock_lock)
                .setContentTitle(titleText)
                .setContentText(detailText)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(openPending)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_close_clear_cancel,
                        "Disconnect",
                        discPending).build());

        return nb.build();
    }

    public static String formatDurationHms(long totalSeconds) {
        long sec = Math.max(0L, totalSeconds);
        long h = sec / 3600L;
        long m = (sec % 3600L) / 60L;
        long s = sec % 60L;
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
    }

    public static String formatRate(long bytesPerSecond) {
        if (bytesPerSecond < 1024L) {
            return bytesPerSecond + " B/s";
        }
        double kb = bytesPerSecond / 1024.0;
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.0f KB/s", kb);
        }
        double mb = kb / 1024.0;
        return String.format(Locale.US, "%.1f MB/s", mb);
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024.0) {
            return String.format(Locale.US, "%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024.0) {
            return String.format(Locale.US, "%.2f MB", mb);
        }
        double gb = mb / 1024.0;
        return String.format(Locale.US, "%.2f GB", gb);
    }

    /**
     * Provisions a native kernel IKEv2/IPsec PSK profile on Android 11+ (API 30+)
     * when the user adds a Private IKEv2 Gateway.
     */
    public static Intent provisionShihabPrivateIkev2(
            Context ctx,
            String serverAddr,
            String identity,
            String preSharedKey) throws Exception {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            throw new Exception("Native IKEv2/IPsec provisioning requires Android 11 (API 30) or newer.");
        }
        VpnManager vm = ctx.getSystemService(VpnManager.class);
        if (vm == null) {
            throw new Exception("Android VpnManager service unavailable.");
        }
        Ikev2VpnProfile profile = new Ikev2VpnProfile.Builder(serverAddr, identity)
                .setAuthPsk(preSharedKey.getBytes(StandardCharsets.UTF_8))
                .build();
        return vm.provisionVpnProfile(profile);
    }
}
