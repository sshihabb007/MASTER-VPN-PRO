using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Globalization;
using System.IO;
using System.Net;
using System.Net.Security;
using System.Net.Sockets;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using ShihabShieldVpn.Core;

namespace ShihabShieldVpn.Services
{
    public sealed class ShihabLocalAuthProxyBridge : IDisposable
    {
        private readonly string _upstreamHost;
        private readonly int _upstreamPort;
        private readonly bool _upstreamUseTls;
        private readonly bool _isUpstreamSocks5;
        private readonly string _username;
        private readonly string _plainPassword;
        private readonly string _basicAuthHeaderLine;
        private readonly SemaphoreSlim _concurrencyGate = new SemaphoreSlim(64);
        private readonly object _clientsLock = new object();
        private readonly List<TcpClient> _activeClients = new List<TcpClient>();

        private TcpListener _listener;
        private volatile bool _running;
        private long _bytesReceived;
        private long _bytesSent;

        public int LocalListenPort { get; private set; }

        public bool IsUpstreamSocks5
        {
            get { return _isUpstreamSocks5; }
        }

        public bool IsRunning
        {
            get { return _running; }
        }

        public long TotalBytesReceived
        {
            get { return Interlocked.Read(ref _bytesReceived); }
        }

        public long TotalBytesSent
        {
            get { return Interlocked.Read(ref _bytesSent); }
        }

        public ShihabLocalAuthProxyBridge(
            string upstreamHost,
            int upstreamPort,
            bool upstreamUseTls,
            string username,
            string plainPassword)
            : this(upstreamHost, upstreamPort, upstreamUseTls, false, username, plainPassword)
        {
        }

        public ShihabLocalAuthProxyBridge(
            string upstreamHost,
            int upstreamPort,
            bool upstreamUseTls,
            bool isUpstreamSocks5,
            string username,
            string plainPassword)
        {
            _upstreamHost = (upstreamHost ?? string.Empty).Trim();
            _isUpstreamSocks5 = isUpstreamSocks5;
            _upstreamPort = upstreamPort > 0 ? upstreamPort : (isUpstreamSocks5 ? 1080 : 8080);
            _upstreamUseTls = !isUpstreamSocks5 && upstreamUseTls;
            _username = username ?? string.Empty;
            _plainPassword = plainPassword ?? string.Empty;

            if (!string.IsNullOrEmpty(_username) || !string.IsNullOrEmpty(_plainPassword))
            {
                string raw = _username + ":" + _plainPassword;
                string b64 = Convert.ToBase64String(Encoding.UTF8.GetBytes(raw));
                _basicAuthHeaderLine = "Proxy-Authorization: Basic " + b64 + "\r\n";
            }
            else
            {
                _basicAuthHeaderLine = string.Empty;
            }
        }

        public static bool ProbeSocks5Upstream(string host, int port, int timeoutMs, out int rttMs)
        {
            rttMs = 0;
            if (string.IsNullOrWhiteSpace(host) || port <= 0 || port > 65535)
            {
                return false;
            }

            IPAddress ipAddr;
            bool hasIp = ShihabPublicRelayService.TryResolveEndpointIpOutsideTimer(host, null, out ipAddr);
            TcpClient tcp = hasIp ? new TcpClient(ipAddr.AddressFamily) : new TcpClient();
            try
            {
                Stopwatch sw = Stopwatch.StartNew();
                IAsyncResult ar = hasIp
                    ? tcp.BeginConnect(ipAddr, port, null, null)
                    : tcp.BeginConnect(host.Trim(), port, null, null);
                if (!ar.AsyncWaitHandle.WaitOne(timeoutMs, false) || !tcp.Connected)
                {
                    return false;
                }
                tcp.EndConnect(ar);
                sw.Stop();
                int tcpMs = Math.Max(1, (int)sw.ElapsedMilliseconds);
                tcp.ReceiveTimeout = timeoutMs;
                tcp.SendTimeout = timeoutMs;

                NetworkStream ns = tcp.GetStream();
                byte[] greeting = new byte[] { 0x05, 0x02, 0x00, 0x02 };
                ns.Write(greeting, 0, greeting.Length);
                ns.Flush();

                byte[] reply = new byte[2];
                if (!ReadExact(ns, reply, 0, 2))
                {
                    return false;
                }
                if (reply[0] == 0x05 && (reply[1] == 0x00 || reply[1] == 0x02))
                {
                    rttMs = tcpMs;
                    return true;
                }
                return false;
            }
            catch
            {
                return false;
            }
            finally
            {
                try { tcp.Close(); } catch { }
            }
        }

        public void StartShihabBridge()
        {
            if (_running)
            {
                return;
            }

            _listener = new TcpListener(IPAddress.Loopback, 0);
            _listener.Start();
            IPEndPoint ep = (IPEndPoint)_listener.LocalEndpoint;
            LocalListenPort = ep.Port;
            _running = true;

            Task.Run(new Action(AcceptLoop));
        }

        private void AcceptLoop()
        {
            while (_running)
            {
                TcpClient client = null;
                try
                {
                    client = _listener.AcceptTcpClient();
                }
                catch
                {
                    if (client != null)
                    {
                        try { client.Close(); } catch { }
                    }
                    if (!_running) break;
                    continue;
                }

                if (!_concurrencyGate.Wait(2000))
                {
                    try { client.Close(); } catch { }
                    continue;
                }

                TrackClient(client);
                TcpClient captured = client;
                Task.Run(delegate
                {
                    try
                    {
                        HandleClientSession(captured);
                    }
                    finally
                    {
                        UntrackClient(captured);
                        try { captured.Close(); } catch { }
                        _concurrencyGate.Release();
                    }
                });
            }
        }

        private void HandleClientSession(TcpClient localClient)
        {
            localClient.NoDelay = true;
            localClient.ReceiveTimeout = 20000;
            localClient.SendTimeout = 20000;

            NetworkStream localStream = localClient.GetStream();

            // Read initial HTTP request headers up to \r\n\r\n (bounded to 16 KB)
            byte[] headerBuf = new byte[16384];
            int totalRead = 0;
            int headerEndIndex = -1;

            while (totalRead < headerBuf.Length)
            {
                int n = localStream.Read(headerBuf, totalRead, headerBuf.Length - totalRead);
                if (n <= 0)
                {
                    return;
                }
                totalRead += n;
                headerEndIndex = FindDoubleCrlf(headerBuf, totalRead);
                if (headerEndIndex >= 0)
                {
                    break;
                }
            }

            if (headerEndIndex < 0)
            {
                return;
            }

            Interlocked.Add(ref _bytesSent, totalRead);

            int headerByteLen = headerEndIndex + 4;
            int trailingBodyLen = totalRead - headerByteLen;

            string rawHeaders = Encoding.ASCII.GetString(headerBuf, 0, headerByteLen);

            if (_isUpstreamSocks5)
            {
                HandleSocks5UpstreamSession(localClient, localStream, rawHeaders, headerBuf, headerByteLen, trailingBodyLen);
                return;
            }

            string outboundHeaders = InjectAuthHeaderIfNeeded(rawHeaders);
            byte[] outboundHeaderBytes = Encoding.ASCII.GetBytes(outboundHeaders);

            TcpClient upstreamTcp = new TcpClient();
            try
            {
                IAsyncResult ar = upstreamTcp.BeginConnect(_upstreamHost, _upstreamPort, null, null);
                if (!ar.AsyncWaitHandle.WaitOne(8000, false) || !upstreamTcp.Connected)
                {
                    return;
                }
                upstreamTcp.EndConnect(ar);
                upstreamTcp.NoDelay = true;

                Stream upstreamStream = upstreamTcp.GetStream();
                SslStream ssl = null;
                try
                {
                    if (_upstreamUseTls)
                    {
                        ssl = new SslStream(upstreamStream, false);
                        ssl.AuthenticateAsClient(_upstreamHost);
                        upstreamStream = ssl;
                    }

                    upstreamStream.Write(outboundHeaderBytes, 0, outboundHeaderBytes.Length);
                    if (trailingBodyLen > 0)
                    {
                        upstreamStream.Write(headerBuf, headerByteLen, trailingBodyLen);
                    }
                    upstreamStream.Flush();

                    localClient.ReceiveTimeout = 0;
                    localClient.SendTimeout = 0;

                    Task upToLocal = Task.Run(delegate
                    {
                        PumpStreamBytes(upstreamStream, localStream, true);
                        try { localClient.Client.Shutdown(SocketShutdown.Send); } catch { }
                    });

                    Task localToUp = Task.Run(delegate
                    {
                        PumpStreamBytes(localStream, upstreamStream, false);
                        try { upstreamTcp.Client.Shutdown(SocketShutdown.Send); } catch { }
                    });

                    Task.WaitAll(new Task[] { upToLocal, localToUp });
                }
                finally
                {
                    if (ssl != null)
                    {
                        try { ssl.Dispose(); } catch { }
                    }
                }
            }
            catch
            {
            }
            finally
            {
                try { upstreamTcp.Close(); } catch { }
            }
        }

        private void HandleSocks5UpstreamSession(
            TcpClient localClient,
            NetworkStream localStream,
            string rawHeaders,
            byte[] headerBuf,
            int headerByteLen,
            int trailingBodyLen)
        {
            bool isConnectMethod;
            string targetHost;
            int targetPort;
            string rewrittenPlainHttp;

            if (!ParseClientProxyRequestForSocks5(rawHeaders, out isConnectMethod, out targetHost, out targetPort, out rewrittenPlainHttp))
            {
                WriteLocalHttpError(localStream, "400 Bad Request");
                return;
            }

            TcpClient upstreamTcp = new TcpClient();
            try
            {
                IAsyncResult ar = upstreamTcp.BeginConnect(_upstreamHost, _upstreamPort, null, null);
                if (!ar.AsyncWaitHandle.WaitOne(8000, false) || !upstreamTcp.Connected)
                {
                    WriteLocalHttpError(localStream, "502 Bad Gateway");
                    return;
                }
                upstreamTcp.EndConnect(ar);
                upstreamTcp.NoDelay = true;
                upstreamTcp.ReceiveTimeout = 15000;
                upstreamTcp.SendTimeout = 15000;

                NetworkStream upstreamStream = upstreamTcp.GetStream();

                if (!PerformRfc1928Socks5Handshake(upstreamStream, targetHost, targetPort))
                {
                    WriteLocalHttpError(localStream, "502 Bad Gateway");
                    return;
                }

                if (isConnectMethod)
                {
                    byte[] okResp = Encoding.ASCII.GetBytes("HTTP/1.1 200 Connection Established\r\n\r\n");
                    localStream.Write(okResp, 0, okResp.Length);
                    localStream.Flush();
                    Interlocked.Add(ref _bytesReceived, okResp.Length);

                    if (trailingBodyLen > 0)
                    {
                        upstreamStream.Write(headerBuf, headerByteLen, trailingBodyLen);
                        upstreamStream.Flush();
                    }
                }
                else
                {
                    byte[] reqBytes = Encoding.ASCII.GetBytes(rewrittenPlainHttp);
                    upstreamStream.Write(reqBytes, 0, reqBytes.Length);
                    if (trailingBodyLen > 0)
                    {
                        upstreamStream.Write(headerBuf, headerByteLen, trailingBodyLen);
                    }
                    upstreamStream.Flush();
                }

                localClient.ReceiveTimeout = 0;
                localClient.SendTimeout = 0;
                upstreamTcp.ReceiveTimeout = 0;
                upstreamTcp.SendTimeout = 0;

                Task upToLocal = Task.Run(delegate
                {
                    PumpStreamBytes(upstreamStream, localStream, true);
                    try { localClient.Client.Shutdown(SocketShutdown.Send); } catch { }
                });

                Task localToUp = Task.Run(delegate
                {
                    PumpStreamBytes(localStream, upstreamStream, false);
                    try { upstreamTcp.Client.Shutdown(SocketShutdown.Send); } catch { }
                });

                Task.WaitAll(new Task[] { upToLocal, localToUp });
            }
            catch
            {
            }
            finally
            {
                try { upstreamTcp.Close(); } catch { }
            }
        }

        private bool PerformRfc1928Socks5Handshake(Stream upstreamStream, string targetHost, int targetPort)
        {
            if (string.IsNullOrWhiteSpace(targetHost) || targetPort <= 0 || targetPort > 65535)
            {
                return false;
            }

            // 1. RFC 1928 Greeting
            bool hasAuth = !string.IsNullOrEmpty(_username) || !string.IsNullOrEmpty(_plainPassword);
            byte[] greeting = hasAuth
                ? new byte[] { 0x05, 0x02, 0x00, 0x02 }
                : new byte[] { 0x05, 0x01, 0x00 };
            upstreamStream.Write(greeting, 0, greeting.Length);
            upstreamStream.Flush();

            byte[] methodReply = new byte[2];
            if (!ReadExact(upstreamStream, methodReply, 0, 2) || methodReply[0] != 0x05)
            {
                return false;
            }

            // 2. RFC 1929 Username / Password Sub-Negotiation if server selects 0x02
            if (methodReply[1] == 0x02)
            {
                if (!hasAuth)
                {
                    return false;
                }
                byte[] uBytes = Encoding.UTF8.GetBytes(_username ?? string.Empty);
                byte[] pBytes = Encoding.UTF8.GetBytes(_plainPassword ?? string.Empty);
                if (uBytes.Length > 255 || pBytes.Length > 255)
                {
                    return false;
                }

                byte[] authReq = new byte[3 + uBytes.Length + pBytes.Length];
                authReq[0] = 0x01;
                authReq[1] = (byte)uBytes.Length;
                if (uBytes.Length > 0)
                {
                    Buffer.BlockCopy(uBytes, 0, authReq, 2, uBytes.Length);
                }
                authReq[2 + uBytes.Length] = (byte)pBytes.Length;
                if (pBytes.Length > 0)
                {
                    Buffer.BlockCopy(pBytes, 0, authReq, 3 + uBytes.Length, pBytes.Length);
                }

                upstreamStream.Write(authReq, 0, authReq.Length);
                upstreamStream.Flush();

                byte[] authReply = new byte[2];
                if (!ReadExact(upstreamStream, authReply, 0, 2) || authReply[0] != 0x01 || authReply[1] != 0x00)
                {
                    return false;
                }
            }
            else if (methodReply[1] != 0x00)
            {
                return false;
            }

            // 3. RFC 1928 CONNECT Command
            byte[] connectReq;
            IPAddress parsedIp;
            if (IPAddress.TryParse(targetHost, out parsedIp) && parsedIp.AddressFamily == AddressFamily.InterNetwork)
            {
                byte[] ip4 = parsedIp.GetAddressBytes();
                connectReq = new byte[10];
                connectReq[0] = 0x05;
                connectReq[1] = 0x01; // CONNECT
                connectReq[2] = 0x00; // RSV
                connectReq[3] = 0x01; // ATYP IPv4
                Buffer.BlockCopy(ip4, 0, connectReq, 4, 4);
                connectReq[8] = (byte)((targetPort >> 8) & 0xFF);
                connectReq[9] = (byte)(targetPort & 0xFF);
            }
            else if (parsedIp != null && parsedIp.AddressFamily == AddressFamily.InterNetworkV6)
            {
                byte[] ip6 = parsedIp.GetAddressBytes();
                connectReq = new byte[22];
                connectReq[0] = 0x05;
                connectReq[1] = 0x01;
                connectReq[2] = 0x00;
                connectReq[3] = 0x04; // ATYP IPv6
                Buffer.BlockCopy(ip6, 0, connectReq, 4, 16);
                connectReq[20] = (byte)((targetPort >> 8) & 0xFF);
                connectReq[21] = (byte)(targetPort & 0xFF);
            }
            else
            {
                byte[] domBytes = Encoding.ASCII.GetBytes(targetHost);
                if (domBytes.Length == 0 || domBytes.Length > 255)
                {
                    return false;
                }
                connectReq = new byte[7 + domBytes.Length];
                connectReq[0] = 0x05;
                connectReq[1] = 0x01;
                connectReq[2] = 0x00;
                connectReq[3] = 0x03; // ATYP Domain
                connectReq[4] = (byte)domBytes.Length;
                Buffer.BlockCopy(domBytes, 0, connectReq, 5, domBytes.Length);
                connectReq[5 + domBytes.Length] = (byte)((targetPort >> 8) & 0xFF);
                connectReq[6 + domBytes.Length] = (byte)(targetPort & 0xFF);
            }

            upstreamStream.Write(connectReq, 0, connectReq.Length);
            upstreamStream.Flush();

            // 4. Read RFC 1928 Reply Header (VER, REP, RSV, ATYP) + BND.ADDR + BND.PORT
            byte[] replyHdr = new byte[4];
            if (!ReadExact(upstreamStream, replyHdr, 0, 4))
            {
                return false;
            }
            if (replyHdr[0] != 0x05)
            {
                return false;
            }

            int atyp = replyHdr[3];
            if (atyp == 0x01)
            {
                byte[] drain4 = new byte[6];
                if (!ReadExact(upstreamStream, drain4, 0, 6)) return false;
            }
            else if (atyp == 0x04)
            {
                byte[] drain6 = new byte[18];
                if (!ReadExact(upstreamStream, drain6, 0, 18)) return false;
            }
            else if (atyp == 0x03)
            {
                byte[] lenBuf = new byte[1];
                if (!ReadExact(upstreamStream, lenBuf, 0, 1)) return false;
                int dLen = lenBuf[0] + 2;
                byte[] drainDom = new byte[dLen];
                if (!ReadExact(upstreamStream, drainDom, 0, dLen)) return false;
            }
            else
            {
                return false;
            }

            return replyHdr[1] == 0x00;
        }

        private static bool ParseClientProxyRequestForSocks5(
            string rawHeaders,
            out bool isConnectMethod,
            out string targetHost,
            out int targetPort,
            out string rewrittenPlainHttp)
        {
            isConnectMethod = false;
            targetHost = string.Empty;
            targetPort = 80;
            rewrittenPlainHttp = string.Empty;

            if (string.IsNullOrWhiteSpace(rawHeaders))
            {
                return false;
            }

            string[] lines = rawHeaders.Split(new string[] { "\r\n" }, StringSplitOptions.None);
            if (lines.Length == 0 || string.IsNullOrWhiteSpace(lines[0]))
            {
                return false;
            }

            string[] reqParts = lines[0].Trim().Split(new char[] { ' ' }, StringSplitOptions.RemoveEmptyEntries);
            if (reqParts.Length < 2)
            {
                return false;
            }

            string method = reqParts[0].Trim().ToUpperInvariant();
            string rawTarget = reqParts[1].Trim();
            string httpVersion = reqParts.Length >= 3 ? reqParts[2].Trim() : "HTTP/1.1";

            if (method == "CONNECT")
            {
                isConnectMethod = true;
                ShihabConfigParsers.ParseHostAndPort(rawTarget, 443, out targetHost, out targetPort);
                return !string.IsNullOrWhiteSpace(targetHost) && targetPort > 0 && targetPort <= 65535;
            }

            string pathAndQuery = "/";
            Uri parsedUri;
            if (rawTarget.StartsWith("http://", StringComparison.OrdinalIgnoreCase) &&
                Uri.TryCreate(rawTarget, UriKind.Absolute, out parsedUri))
            {
                targetHost = parsedUri.Host;
                targetPort = parsedUri.Port > 0 ? parsedUri.Port : 80;
                pathAndQuery = string.IsNullOrEmpty(parsedUri.PathAndQuery) ? "/" : parsedUri.PathAndQuery;
            }
            else
            {
                pathAndQuery = string.IsNullOrEmpty(rawTarget) ? "/" : rawTarget;
                for (int i = 1; i < lines.Length; i++)
                {
                    if (lines[i].StartsWith("Host:", StringComparison.OrdinalIgnoreCase))
                    {
                        string hostHeader = lines[i].Substring(5).Trim();
                        ShihabConfigParsers.ParseHostAndPort(hostHeader, 80, out targetHost, out targetPort);
                        break;
                    }
                }
            }

            if (string.IsNullOrWhiteSpace(targetHost) || targetPort <= 0 || targetPort > 65535)
            {
                return false;
            }

            StringBuilder sb = new StringBuilder();
            sb.Append(method).Append(' ').Append(pathAndQuery).Append(' ').Append(httpVersion).Append("\r\n");
            bool hasHostHeader = false;
            for (int i = 1; i < lines.Length; i++)
            {
                string line = lines[i];
                if (string.IsNullOrEmpty(line))
                {
                    break;
                }
                if (line.StartsWith("Proxy-Connection:", StringComparison.OrdinalIgnoreCase) ||
                    line.StartsWith("Proxy-Authorization:", StringComparison.OrdinalIgnoreCase))
                {
                    continue;
                }
                if (line.StartsWith("Host:", StringComparison.OrdinalIgnoreCase))
                {
                    hasHostHeader = true;
                }
                sb.Append(line).Append("\r\n");
            }
            if (!hasHostHeader)
            {
                string hostLine = targetPort == 80
                    ? targetHost
                    : (targetHost + ":" + targetPort.ToString(CultureInfo.InvariantCulture));
                sb.Append("Host: ").Append(hostLine).Append("\r\n");
            }
            sb.Append("\r\n");
            rewrittenPlainHttp = sb.ToString();
            return true;
        }

        private static bool ReadExact(Stream stream, byte[] buffer, int offset, int count)
        {
            int total = 0;
            while (total < count)
            {
                int n = stream.Read(buffer, offset + total, count - total);
                if (n <= 0)
                {
                    return false;
                }
                total += n;
            }
            return true;
        }

        private static void WriteLocalHttpError(Stream localStream, string statusLine)
        {
            try
            {
                byte[] resp = Encoding.ASCII.GetBytes("HTTP/1.1 " + statusLine + "\r\nContent-Length: 0\r\nConnection: close\r\n\r\n");
                localStream.Write(resp, 0, resp.Length);
                localStream.Flush();
            }
            catch
            {
            }
        }

        private string InjectAuthHeaderIfNeeded(string rawHeaders)
        {
            if (string.IsNullOrEmpty(_basicAuthHeaderLine) ||
                rawHeaders.IndexOf("\r\nProxy-Authorization:", StringComparison.OrdinalIgnoreCase) >= 0)
            {
                return rawHeaders;
            }

            int firstCrlf = rawHeaders.IndexOf("\r\n", StringComparison.Ordinal);
            if (firstCrlf <= 0)
            {
                return rawHeaders;
            }

            return rawHeaders.Substring(0, firstCrlf + 2) +
                   _basicAuthHeaderLine +
                   rawHeaders.Substring(firstCrlf + 2);
        }

        private void PumpStreamBytes(Stream src, Stream dst, bool countAsReceived)
        {
            byte[] buf = new byte[16384];
            try
            {
                while (_running)
                {
                    int n = src.Read(buf, 0, buf.Length);
                    if (n <= 0)
                    {
                        break;
                    }
                    dst.Write(buf, 0, n);
                    if (countAsReceived)
                    {
                        Interlocked.Add(ref _bytesReceived, n);
                    }
                    else
                    {
                        Interlocked.Add(ref _bytesSent, n);
                    }
                }
            }
            catch
            {
            }
        }

        private static int FindDoubleCrlf(byte[] buf, int length)
        {
            for (int i = 0; i <= length - 4; i++)
            {
                if (buf[i] == 13 && buf[i + 1] == 10 && buf[i + 2] == 13 && buf[i + 3] == 10)
                {
                    return i;
                }
            }
            return -1;
        }

        private void TrackClient(TcpClient c)
        {
            lock (_clientsLock)
            {
                _activeClients.Add(c);
            }
        }

        private void UntrackClient(TcpClient c)
        {
            lock (_clientsLock)
            {
                _activeClients.Remove(c);
            }
        }

        public void StopShihabBridge()
        {
            _running = false;
            if (_listener != null)
            {
                try { _listener.Stop(); } catch { }
                _listener = null;
            }

            List<TcpClient> snapshot;
            lock (_clientsLock)
            {
                snapshot = new List<TcpClient>(_activeClients);
                _activeClients.Clear();
            }

            for (int i = 0; i < snapshot.Count; i++)
            {
                try { snapshot[i].Close(); } catch { }
            }
        }

        public void Dispose()
        {
            StopShihabBridge();
            try { _concurrencyGate.Dispose(); } catch { }
        }
    }
}

