package com.shihab.shieldvpn;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * Shihab Shield VPN — Local Loopback Authenticated Multi-Node HTTP/HTTPS Proxy Server.
 * Binds strictly to 127.0.0.1 on an ephemeral port, injects sanitized Basic Proxy-Authorization
 * headers, supports TLS-to-proxy upstreams, performs automatic 3-node failover with VpnService
 * socket protection, and tracks real bidirectional RX/TX byte counters.
 * Engineered by Mehedi Hasan Shihab (sshihabb007).
 */
public final class ShihabLocalAuthProxyServer {

    private static final int MAX_HEADER_BYTES = 16384;
    private static final int PUMP_BUFFER_BYTES = 16384;
    private static final int CLIENT_HEADER_READ_TIMEOUT_MS = 15000;
    private static final int UPSTREAM_CONNECT_TIMEOUT_MS = 4500;
    private static final int WORKER_POOL_SIZE = 32;

    public interface SocketProtector {
        boolean protect(Socket socket);
    }

    public static final class UpstreamEndpoint {
        public final String host;
        public final int port;
        public final boolean useTls;
        public final String username;
        public final String password;

        public UpstreamEndpoint(String host, int port, boolean useTls, String username, String password) {
            this.host = host == null ? "" : host.trim();
            this.port = port;
            this.useTls = useTls;
            this.username = username == null ? "" : username;
            this.password = password == null ? "" : password;
        }

        public String hostPort() {
            return host + ":" + port;
        }

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("host", host);
                o.put("port", port);
                o.put("useTls", useTls);
                o.put("username", username);
                o.put("password", password);
            } catch (Exception ignored) {}
            return o;
        }

        public static UpstreamEndpoint fromJson(JSONObject o) {
            if (o == null) return null;
            String h = o.optString("host", "").trim();
            int p = o.optInt("port", 0);
            if (h.isEmpty() || p <= 0 || p > 65535) return null;
            boolean tls = o.optBoolean("useTls", false);
            String u = o.optString("username", "");
            String pw = o.optString("password", "");
            return new UpstreamEndpoint(h, p, tls, u, pw);
        }
    }

    public static String serializeEndpoints(List<UpstreamEndpoint> endpoints) {
        JSONArray arr = new JSONArray();
        if (endpoints != null) {
            for (int i = 0; i < endpoints.size(); i++) {
                UpstreamEndpoint ep = endpoints.get(i);
                if (ep != null && !ep.host.isEmpty() && ep.port > 0 && ep.port <= 65535) {
                    arr.put(ep.toJson());
                }
            }
        }
        return arr.toString();
    }

    public static List<UpstreamEndpoint> parseEndpoints(String json) {
        List<UpstreamEndpoint> out = new ArrayList<UpstreamEndpoint>();
        if (json == null || json.trim().isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length() && out.size() < 3; i++) {
                UpstreamEndpoint ep = UpstreamEndpoint.fromJson(arr.optJSONObject(i));
                if (ep != null) {
                    out.add(ep);
                }
            }
        } catch (Exception ignored) {}
        return out;
    }

    private final List<UpstreamEndpoint> mUpstreams;
    private final SocketProtector mProtector;
    private final AtomicLong mTotalRxBytes = new AtomicLong(0L);
    private final AtomicLong mTotalTxBytes = new AtomicLong(0L);
    private final AtomicInteger mPreferredIndex = new AtomicInteger(0);
    private final Set<Socket> mOpenSockets =
            Collections.newSetFromMap(new ConcurrentHashMap<Socket, Boolean>());

    private ServerSocket mServerSocket;
    private ExecutorService mClientPool;
    private ExecutorService mPumpPool;
    private Thread mAcceptThread;

    private volatile boolean mRunning = false;
    private volatile int mLocalPort = -1;
    private volatile String mActiveUpstreamHost = "";

    public ShihabLocalAuthProxyServer(List<UpstreamEndpoint> upstreams, SocketProtector protector) {
        List<UpstreamEndpoint> valid = new ArrayList<UpstreamEndpoint>();
        if (upstreams != null) {
            for (int i = 0; i < upstreams.size() && valid.size() < 3; i++) {
                UpstreamEndpoint ep = upstreams.get(i);
                if (ep != null && !ep.host.isEmpty() && ep.port > 0 && ep.port <= 65535) {
                    valid.add(ep);
                }
            }
        }
        this.mUpstreams = Collections.unmodifiableList(valid);
        this.mProtector = protector;
        if (!this.mUpstreams.isEmpty()) {
            this.mActiveUpstreamHost = this.mUpstreams.get(0).hostPort();
        }
    }

    public synchronized int start() throws IOException {
        if (mRunning && mLocalPort > 0) {
            return mLocalPort;
        }
        if (mUpstreams.isEmpty()) {
            throw new IOException("No valid upstream proxy endpoints configured.");
        }

        InetAddress loopback = InetAddress.getByName("127.0.0.1");
        mServerSocket = new ServerSocket(0, 64, loopback);
        mLocalPort = mServerSocket.getLocalPort();
        mTotalRxBytes.set(0L);
        mTotalTxBytes.set(0L);
        mPreferredIndex.set(0);
        mActiveUpstreamHost = mUpstreams.get(0).hostPort();

        mClientPool = Executors.newFixedThreadPool(WORKER_POOL_SIZE, createDaemonFactory("ShihabProxyClient-"));
        mPumpPool = Executors.newFixedThreadPool(WORKER_POOL_SIZE, createDaemonFactory("ShihabProxyPump-"));
        mRunning = true;

        mAcceptThread = new Thread(new Runnable() {
            @Override
            public void run() {
                acceptLoop();
            }
        }, "ShihabLocalProxyAccept");
        mAcceptThread.setDaemon(true);
        mAcceptThread.start();

        return mLocalPort;
    }

    public int getLocalPort() {
        return mLocalPort;
    }

    public long getTotalRxBytes() {
        return mTotalRxBytes.get();
    }

    public long getTotalTxBytes() {
        return mTotalTxBytes.get();
    }

    public String getActiveUpstreamHost() {
        return mActiveUpstreamHost;
    }

    public boolean isRunning() {
        return mRunning;
    }

    public synchronized void stop() {
        mRunning = false;
        mLocalPort = -1;

        if (mServerSocket != null) {
            try {
                mServerSocket.close();
            } catch (Exception ignored) {}
            mServerSocket = null;
        }

        for (Socket s : mOpenSockets) {
            closeQuietly(s);
        }
        mOpenSockets.clear();

        if (mClientPool != null) {
            mClientPool.shutdownNow();
            mClientPool = null;
        }
        if (mPumpPool != null) {
            mPumpPool.shutdownNow();
            mPumpPool = null;
        }
        mAcceptThread = null;
    }

    private void acceptLoop() {
        while (mRunning) {
            final ServerSocket ss = mServerSocket;
            if (ss == null || ss.isClosed()) {
                break;
            }
            final Socket clientSocket;
            try {
                clientSocket = ss.accept();
            } catch (IOException e) {
                if (!mRunning) break;
                continue;
            }

            if (!mRunning) {
                closeQuietly(clientSocket);
                break;
            }

            ExecutorService pool = mClientPool;
            if (pool == null || pool.isShutdown()) {
                closeQuietly(clientSocket);
                break;
            }

            mOpenSockets.add(clientSocket);
            try {
                pool.execute(new Runnable() {
                    @Override
                    public void run() {
                        handleClientConnection(clientSocket);
                    }
                });
            } catch (Exception rejected) {
                mOpenSockets.remove(clientSocket);
                closeQuietly(clientSocket);
            }
        }
    }

    private void handleClientConnection(final Socket clientSocket) {
        Socket upstreamSocket = null;
        try {
            clientSocket.setTcpNoDelay(true);
            clientSocket.setSoTimeout(CLIENT_HEADER_READ_TIMEOUT_MS);

            final InputStream clientIn = clientSocket.getInputStream();
            final OutputStream clientOut = clientSocket.getOutputStream();

            byte[] headerBuf = new byte[MAX_HEADER_BYTES];
            int totalRead = 0;
            int headerEndExclusive = -1;

            while (totalRead < MAX_HEADER_BYTES) {
                int n = clientIn.read(headerBuf, totalRead, MAX_HEADER_BYTES - totalRead);
                if (n == -1) {
                    return;
                }
                totalRead += n;
                headerEndExclusive = findHeaderEndExclusive(headerBuf, totalRead);
                if (headerEndExclusive > 0) {
                    break;
                }
            }

            if (headerEndExclusive <= 0) {
                writeErrorResponseQuietly(clientOut,
                        "HTTP/1.1 431 Request Header Fields Too Large\r\nContent-Length: 0\r\nConnection: close\r\n\r\n");
                return;
            }

            int tailLen = totalRead - headerEndExclusive;
            int count = mUpstreams.size();
            int startIdx = mPreferredIndex.get();
            if (startIdx < 0 || startIdx >= count) {
                startIdx = 0;
            }

            OutputStream upstreamOut = null;
            for (int attempt = 0; attempt < count; attempt++) {
                if (!mRunning) return;
                int idx = (startIdx + attempt) % count;
                UpstreamEndpoint ep = mUpstreams.get(idx);
                Socket candidate = null;
                try {
                    candidate = connectUpstream(ep);
                    byte[] outboundHead = rewriteInitialRequestHeaders(headerBuf, headerEndExclusive, ep);
                    OutputStream candOut = candidate.getOutputStream();
                    candOut.write(outboundHead);
                    mTotalTxBytes.addAndGet(outboundHead.length);
                    if (tailLen > 0) {
                        candOut.write(headerBuf, headerEndExclusive, tailLen);
                        mTotalTxBytes.addAndGet(tailLen);
                    }
                    candOut.flush();

                    upstreamSocket = candidate;
                    upstreamOut = candOut;
                    mOpenSockets.add(upstreamSocket);
                    mPreferredIndex.set(idx);
                    mActiveUpstreamHost = ep.hostPort();
                    break;
                } catch (Exception failed) {
                    closeQuietly(candidate);
                }
            }

            if (upstreamSocket == null || upstreamOut == null) {
                writeErrorResponseQuietly(clientOut,
                        "HTTP/1.1 502 Bad Gateway\r\nContent-Length: 0\r\nConnection: close\r\n\r\n");
                return;
            }

            clientSocket.setSoTimeout(0);
            final Socket finalUpstream = upstreamSocket;
            final OutputStream finalUpstreamOut = upstreamOut;
            final InputStream upstreamIn = finalUpstream.getInputStream();

            ExecutorService pumpPool = mPumpPool;
            if (pumpPool == null || pumpPool.isShutdown()) {
                return;
            }

            Future<?> clientToUpTask = pumpPool.submit(new Runnable() {
                @Override
                public void run() {
                    pumpStream(clientIn, finalUpstreamOut, false);
                    shutdownOutputQuietly(finalUpstream);
                }
            });

            // Pump upstream -> client on current worker thread
            pumpStream(upstreamIn, clientOut, true);
            shutdownOutputQuietly(clientSocket);

            // Close sockets so the reverse pump unblocks promptly once response stream completes
            closeQuietly(clientSocket);
            closeQuietly(finalUpstream);

            try {
                clientToUpTask.cancel(true);
            } catch (Exception ignored) {}
        } catch (Exception ignored) {
        } finally {
            mOpenSockets.remove(clientSocket);
            closeQuietly(clientSocket);
            if (upstreamSocket != null) {
                mOpenSockets.remove(upstreamSocket);
                closeQuietly(upstreamSocket);
            }
        }
    }

    private Socket connectUpstream(UpstreamEndpoint ep) throws IOException {
        Socket rawSocket = new Socket();
        boolean handedOff = false;
        try {
            if (mProtector != null) {
                mProtector.protect(rawSocket);
            }
            rawSocket.connect(new InetSocketAddress(ep.host, ep.port), UPSTREAM_CONNECT_TIMEOUT_MS);
            rawSocket.setTcpNoDelay(true);

            if (ep.useTls) {
                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
                SSLSocket sslSocket = (SSLSocket) factory.createSocket(rawSocket, ep.host, ep.port, true);
                sslSocket.setSoTimeout(UPSTREAM_CONNECT_TIMEOUT_MS);
                sslSocket.startHandshake();
                sslSocket.setSoTimeout(0);
                handedOff = true;
                return sslSocket;
            }

            handedOff = true;
            return rawSocket;
        } finally {
            if (!handedOff) {
                closeQuietly(rawSocket);
            }
        }
    }

    private void pumpStream(InputStream in, OutputStream out, boolean isRx) {
        byte[] buf = new byte[PUMP_BUFFER_BYTES];
        try {
            while (mRunning) {
                int n = in.read(buf);
                if (n <= 0) {
                    break;
                }
                out.write(buf, 0, n);
                out.flush();
                if (isRx) {
                    mTotalRxBytes.addAndGet(n);
                } else {
                    mTotalTxBytes.addAndGet(n);
                }
            }
        } catch (Exception ignored) {}
    }

    static byte[] rewriteInitialRequestHeaders(byte[] rawBuf, int headerLen, UpstreamEndpoint ep) {
        boolean hasAuth = ep != null && ep.username != null && !ep.username.isEmpty();
        if (!hasAuth) {
            byte[] copy = new byte[headerLen];
            System.arraycopy(rawBuf, 0, copy, 0, headerLen);
            return copy;
        }

        String headerText = new String(rawBuf, 0, headerLen, StandardCharsets.ISO_8859_1);
        String[] lines = headerText.split("\r\n");
        if (lines.length == 0) {
            byte[] copy = new byte[headerLen];
            System.arraycopy(rawBuf, 0, copy, 0, headerLen);
            return copy;
        }

        String requestLine = lines[0];
        boolean isConnect = requestLine.toUpperCase(Locale.US).startsWith("CONNECT ");

        StringBuilder sb = new StringBuilder(headerLen + 128);
        sb.append(requestLine).append("\r\n");

        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.isEmpty()) continue;
            String lower = line.toLowerCase(Locale.US);
            // Strip any existing Proxy-Authorization header before injecting sanitized credentials
            if (lower.startsWith("proxy-authorization:")) {
                continue;
            }
            if (!isConnect && (lower.startsWith("proxy-connection:") || lower.startsWith("connection:"))) {
                continue;
            }
            sb.append(line).append("\r\n");
        }

        String cleanUser = sanitizeHeaderValue(ep.username);
        String cleanPass = sanitizeHeaderValue(ep.password);
        String cred = cleanUser + ":" + cleanPass;
        String encoded = Base64.encodeToString(cred.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        sb.append("Proxy-Authorization: Basic ").append(encoded).append("\r\n");

        if (!isConnect) {
            sb.append("Proxy-Connection: close\r\n");
            sb.append("Connection: close\r\n");
        }
        sb.append("\r\n");

        return sb.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static String sanitizeHeaderValue(String raw) {
        if (raw == null || raw.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c != '\r' && c != '\n' && c != '\0') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static int findHeaderEndExclusive(byte[] buf, int len) {
        for (int i = 0; i <= len - 4; i++) {
            if (buf[i] == '\r' && buf[i + 1] == '\n' && buf[i + 2] == '\r' && buf[i + 3] == '\n') {
                return i + 4;
            }
        }
        return -1;
    }

    private static void writeErrorResponseQuietly(OutputStream out, String httpResponse) {
        try {
            out.write(httpResponse.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();
        } catch (Exception ignored) {}
    }

    private static void shutdownOutputQuietly(Socket socket) {
        if (socket == null) return;
        try {
            if (!socket.isClosed() && !socket.isOutputShutdown()) {
                socket.shutdownOutput();
            }
        } catch (Exception ignored) {
            // SSLSocket does not support half-close shutdownOutput()
        }
    }

    private static void closeQuietly(Socket socket) {
        if (socket == null) return;
        try {
            socket.close();
        } catch (Exception ignored) {}
    }

    private static ThreadFactory createDaemonFactory(final String prefix) {
        final AtomicInteger seq = new AtomicInteger(1);
        return new ThreadFactory() {
            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, prefix + seq.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
        };
    }
}
