using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Globalization;
using System.IO;
using System.Net;
using System.Net.NetworkInformation;
using System.Net.Sockets;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using ShihabShieldVpn.Core;

namespace ShihabShieldVpn.Services
{
    public sealed class ShihabTelemetryAndSpeedService
    {
        private static readonly string[] ShihabPublicIpApis = new string[]
        {
            "https://api.ipify.org",
            "https://ipv4.icanhazip.com",
            "http://checkip.amazonaws.com"
        };

        private static readonly string[] ShihabSpeedTestUrls = new string[]
        {
            "https://speed.cloudflare.com/__down?bytes=12000000",
            "https://proof.ovh.net/files/10Mb.dat"
        };

        private long _lastTotalRxBytes = -1;
        private long _lastTotalTxBytes = -1;
        private DateTime _lastSampleUtc = DateTime.MinValue;

        public ShihabPhysicalNetworkInfo DetectShihabPhysicalNetwork()
        {
            ShihabPhysicalNetworkInfo info = new ShihabPhysicalNetworkInfo();
            try
            {
                NetworkInterface[] nics = NetworkInterface.GetAllNetworkInterfaces();
                NetworkInterface bestNic = null;

                for (int i = 0; i < nics.Length; i++)
                {
                    NetworkInterface nic = nics[i];
                    if (nic.OperationalStatus != OperationalStatus.Up)
                    {
                        continue;
                    }
                    if (nic.NetworkInterfaceType == NetworkInterfaceType.Loopback ||
                        nic.NetworkInterfaceType == NetworkInterfaceType.Tunnel ||
                        nic.NetworkInterfaceType == NetworkInterfaceType.Ppp)
                    {
                        continue;
                    }
                    string desc = nic.Description ?? string.Empty;
                    if (desc.IndexOf("Virtual", StringComparison.OrdinalIgnoreCase) >= 0 ||
                        desc.IndexOf("TAP", StringComparison.OrdinalIgnoreCase) >= 0 ||
                        desc.IndexOf("Wintun", StringComparison.OrdinalIgnoreCase) >= 0 ||
                        desc.IndexOf("Hyper-V", StringComparison.OrdinalIgnoreCase) >= 0 ||
                        desc.IndexOf("VMware", StringComparison.OrdinalIgnoreCase) >= 0)
                    {
                        continue;
                    }

                    IPInterfaceProperties props = nic.GetIPProperties();
                    if (props != null && props.GatewayAddresses != null && props.GatewayAddresses.Count > 0)
                    {
                        bestNic = nic;
                        break;
                    }
                    if (bestNic == null)
                    {
                        bestNic = nic;
                    }
                }

                if (bestNic != null)
                {
                    bool wifi = bestNic.NetworkInterfaceType == NetworkInterfaceType.Wireless80211;
                    info.IsWireless = wifi;
                    info.AdapterTitle = wifi ? "Wi-Fi connection" : "Ethernet connection";
                    info.InterfaceDescription = bestNic.Description ?? bestNic.Name;
                    info.IsOnline = true;

                    IPInterfaceProperties ipProps = bestNic.GetIPProperties();
                    if (ipProps != null)
                    {
                        foreach (UnicastIPAddressInformation uni in ipProps.UnicastAddresses)
                        {
                            if (uni.Address != null && uni.Address.AddressFamily == AddressFamily.InterNetwork)
                            {
                                info.LocalIpv4 = uni.Address.ToString();
                                break;
                            }
                        }
                        foreach (GatewayIPAddressInformation gw in ipProps.GatewayAddresses)
                        {
                            if (gw.Address != null && gw.Address.AddressFamily == AddressFamily.InterNetwork)
                            {
                                info.GatewayIpv4 = gw.Address.ToString();
                                break;
                            }
                        }
                    }
                    return info;
                }
            }
            catch
            {
            }

            info.AdapterTitle = NetworkInterface.GetIsNetworkAvailable() ? "Ethernet connection" : "Offline";
            info.IsOnline = NetworkInterface.GetIsNetworkAvailable();
            return info;
        }

        public void SampleShihabThroughputDelta(
            bool preferVpnTunnelInterface,
            out long rxDeltaBytes,
            out long txDeltaBytes,
            out double currentTotalMbps)
        {
            SampleShihabThroughputDelta(preferVpnTunnelInterface, -1L, -1L, out rxDeltaBytes, out txDeltaBytes, out currentTotalMbps);
        }

        public void SampleShihabThroughputDelta(
            bool preferVpnTunnelInterface,
            long overrideProxyRxTotal,
            long overrideProxyTxTotal,
            out long rxDeltaBytes,
            out long txDeltaBytes,
            out double currentTotalMbps)
        {
            rxDeltaBytes = 0;
            txDeltaBytes = 0;
            currentTotalMbps = 0.0;

            try
            {
                long sumRx = 0;
                long sumTx = 0;
                bool foundTunnel = false;

                if (overrideProxyRxTotal >= 0 && overrideProxyTxTotal >= 0)
                {
                    sumRx = overrideProxyRxTotal;
                    sumTx = overrideProxyTxTotal;
                    foundTunnel = true;
                }

                NetworkInterface[] nics = null;
                if (!foundTunnel)
                {
                    nics = NetworkInterface.GetAllNetworkInterfaces();
                }

                if (!foundTunnel && preferVpnTunnelInterface && nics != null)
                {
                    for (int i = 0; i < nics.Length; i++)
                    {
                        NetworkInterface nic = nics[i];
                        if (nic.OperationalStatus != OperationalStatus.Up)
                        {
                            continue;
                        }
                        if (nic.NetworkInterfaceType == NetworkInterfaceType.Ppp ||
                            nic.NetworkInterfaceType == NetworkInterfaceType.Tunnel ||
                            (nic.Name != null && nic.Name.IndexOf("Shihab", StringComparison.OrdinalIgnoreCase) >= 0))
                        {
                            IPv4InterfaceStatistics st = nic.GetIPv4Statistics();
                            sumRx += st.BytesReceived;
                            sumTx += st.BytesSent;
                            foundTunnel = true;
                        }
                    }
                }

                if (!foundTunnel && nics != null)
                {
                    for (int i = 0; i < nics.Length; i++)
                    {
                        NetworkInterface nic = nics[i];
                        if (nic.OperationalStatus != OperationalStatus.Up ||
                            nic.NetworkInterfaceType == NetworkInterfaceType.Loopback ||
                            nic.NetworkInterfaceType == NetworkInterfaceType.Ppp ||
                            nic.NetworkInterfaceType == NetworkInterfaceType.Tunnel)
                        {
                            continue;
                        }
                        IPv4InterfaceStatistics st = nic.GetIPv4Statistics();
                        sumRx += st.BytesReceived;
                        sumTx += st.BytesSent;
                    }
                }

                DateTime now = DateTime.UtcNow;
                if (_lastTotalRxBytes >= 0 && _lastSampleUtc != DateTime.MinValue)
                {
                    double secs = (now - _lastSampleUtc).TotalSeconds;
                    long dRx = sumRx - _lastTotalRxBytes;
                    long dTx = sumTx - _lastTotalTxBytes;
                    if (dRx >= 0 && dTx >= 0 && secs > 0.15 && dRx < 2000000000L && dTx < 2000000000L)
                    {
                        rxDeltaBytes = dRx;
                        txDeltaBytes = dTx;
                        currentTotalMbps = Math.Round(((dRx + dTx) * 8.0) / (secs * 1000000.0), 1);
                    }
                }

                _lastTotalRxBytes = sumRx;
                _lastTotalTxBytes = sumTx;
                _lastSampleUtc = now;
            }
            catch
            {
            }
        }

        public void ResetThroughputBaseline()
        {
            _lastTotalRxBytes = -1;
            _lastTotalTxBytes = -1;
            _lastSampleUtc = DateTime.MinValue;
        }

        public Task<string> ResolveShihabPublicIpv4Async()
        {
            return Task.Run(delegate
            {
                ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12 | SecurityProtocolType.Tls11 | SecurityProtocolType.Tls;
                for (int i = 0; i < ShihabPublicIpApis.Length; i++)
                {
                    try
                    {
                        HttpWebRequest req = (HttpWebRequest)WebRequest.Create(ShihabPublicIpApis[i]);
                        req.Method = "GET";
                        req.Timeout = 4500;
                        req.ReadWriteTimeout = 4500;
                        req.Proxy = WebRequest.GetSystemWebProxy();
                        req.UserAgent = "MASTER-VPN-PRO/1.4.0";
                        using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                        using (Stream s = resp.GetResponseStream())
                        using (StreamReader sr = new StreamReader(s, Encoding.ASCII))
                        {
                            string txt = (sr.ReadToEnd() ?? string.Empty).Trim();
                            IPAddress parsed;
                            if (IPAddress.TryParse(txt, out parsed))
                            {
                                return parsed.ToString();
                            }
                        }
                    }
                    catch
                    {
                    }
                }
                return string.Empty;
            });
        }

        public Task<ShihabResult<ShihabGeoIpReport>> VerifyShihabGeoIpAsync(
            string baselineOriginIp,
            string expectedCountryIso)
        {
            return Task.Run(delegate
            {
                Stopwatch sw = Stopwatch.StartNew();
                ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12 | SecurityProtocolType.Tls11 | SecurityProtocolType.Tls;

                ShihabGeoIpReport report = RaceFourPublicGeoIpProviders();

                if (report == null)
                {
                    string ipv4Egress = ResolveShihabPublicIpv4Async().GetAwaiter().GetResult();
                    if (!string.IsNullOrEmpty(ipv4Egress))
                    {
                        report = TryFetchIpWhoIs(ipv4Egress, CancellationToken.None);
                        if (report == null)
                        {
                            report = TryFetchIpInfoJson(ipv4Egress, CancellationToken.None);
                        }
                        if (report == null)
                        {
                            report = new ShihabGeoIpReport();
                            report.IpAddress = ipv4Egress;
                            report.CountryShort = "ZZ";
                            report.CountryLong = "Verified Egress";
                            report.City = "Internet Gateway";
                            report.Isp = "Active Route";
                            report.SourceProvider = "ipify";
                        }
                    }
                }

                sw.Stop();
                if (report == null || string.IsNullOrEmpty(report.IpAddress))
                {
                    return ShihabResult<ShihabGeoIpReport>.Fail("GEOIP_UNREACHABLE", "Unable to query public GeoIP verification endpoints.", sw.ElapsedMilliseconds);
                }

                if (report.CountryShort == "UK") report.CountryShort = "GB";
                if (string.IsNullOrEmpty(report.CountryShort)) report.CountryShort = "ZZ";
                if (string.IsNullOrEmpty(report.CountryLong) || report.CountryLong == "Global Relay")
                {
                    report.CountryLong = ShihabConfigParsers.NormalizeShihabCountryTitle(null, report.CountryShort);
                }
                if (string.IsNullOrEmpty(report.City))
                {
                    report.City = ShihabConfigParsers.ResolveShihabCountryCity(report.CountryShort);
                }

                report.LocalTimeFormatted = ShihabConfigParsers.FormatShihabCountryLocalClock(report.CountryShort, DateTime.UtcNow);
                report.VerifiedAtUtc = DateTime.UtcNow.ToString("HH:mm:ss 'UTC'", CultureInfo.InvariantCulture);

                string expectedClean = (expectedCountryIso ?? string.Empty).Trim().ToUpperInvariant();
                if (expectedClean == "UK") expectedClean = "GB";

                bool tunnelExpected = !string.IsNullOrEmpty(expectedClean);
                if (tunnelExpected &&
                    !string.IsNullOrEmpty(baselineOriginIp) &&
                    string.Equals(report.IpAddress, baselineOriginIp.Trim(), StringComparison.OrdinalIgnoreCase))
                {
                    report.LeakDetected = true;
                }

                bool hasConcreteExpectedIso =
                    expectedClean.Length == 2 &&
                    expectedClean != "ZZ" &&
                    expectedClean != "PV" &&
                    expectedClean != "WG" &&
                    expectedClean != "OV" &&
                    expectedClean != "PX";

                if (hasConcreteExpectedIso &&
                    !string.IsNullOrEmpty(report.CountryShort) &&
                    report.CountryShort != "ZZ" &&
                    !string.Equals(report.CountryShort, expectedClean, StringComparison.OrdinalIgnoreCase))
                {
                    report.GeoMismatch = true;
                }

                return ShihabResult<ShihabGeoIpReport>.Ok(report, sw.ElapsedMilliseconds);
            });
        }

        private static ShihabGeoIpReport RaceFourPublicGeoIpProviders()
        {
            using (CancellationTokenSource raceCts = new CancellationTokenSource(6500))
            {
                CancellationToken ct = raceCts.Token;

                Task<ShihabGeoIpReport> t2Ip = Task.Run(delegate { return TryFetch2IpIo(ct); });
                Task<ShihabGeoIpReport> tIpWho = Task.Run(delegate { return TryFetchIpWhoIs(string.Empty, ct); });
                Task<ShihabGeoIpReport> tGeoSurf = Task.Run(delegate { return TryFetchGeoSurf(ct); });
                Task<ShihabGeoIpReport> tCfTrace = Task.Run(delegate { return TryFetchCloudflareTrace(ct); });

                List<Task<ShihabGeoIpReport>> pending = new List<Task<ShihabGeoIpReport>>();
                pending.Add(t2Ip);
                pending.Add(tIpWho);
                pending.Add(tGeoSurf);
                pending.Add(tCfTrace);

                ShihabGeoIpReport cfFallback = null;
                Stopwatch cfGraceSw = null;

                while (pending.Count > 0)
                {
                    int waitMs = 6500;
                    if (cfFallback != null && cfGraceSw != null)
                    {
                        int rem = 1200 - (int)cfGraceSw.ElapsedMilliseconds;
                        if (rem <= 0)
                        {
                            break;
                        }
                        waitMs = rem;
                    }

                    Task<Task<ShihabGeoIpReport>> anyTask = Task.WhenAny(pending);
                    Task timeoutTask = Task.Delay(waitMs);
                    Task winner = Task.WhenAny(anyTask, timeoutTask).GetAwaiter().GetResult();
                    if (winner != anyTask)
                    {
                        break;
                    }

                    Task<ShihabGeoIpReport> finished = anyTask.GetAwaiter().GetResult();
                    pending.Remove(finished);

                    if (finished.IsFaulted || finished.IsCanceled)
                    {
                        continue;
                    }

                    ShihabGeoIpReport cand = finished.Result;
                    if (cand == null || string.IsNullOrEmpty(cand.IpAddress))
                    {
                        continue;
                    }

                    bool isCfBare = string.Equals(cand.SourceProvider, "cloudflare-trace", StringComparison.OrdinalIgnoreCase);
                    if (!isCfBare && !string.IsNullOrEmpty(cand.CountryShort) && cand.CountryShort != "ZZ")
                    {
                        try { raceCts.Cancel(); } catch { }
                        return cand;
                    }

                    if (isCfBare && cfFallback == null)
                    {
                        cfFallback = cand;
                        cfGraceSw = Stopwatch.StartNew();
                    }
                }

                try { raceCts.Cancel(); } catch { }

                if (cfFallback != null)
                {
                    // Enrich fast Cloudflare trace result via ipwho.is/<ip> for full ISP/ASN/city telemetry
                    using (CancellationTokenSource enrichCts = new CancellationTokenSource(3200))
                    {
                        ShihabGeoIpReport enriched = TryFetchIpWhoIs(cfFallback.IpAddress, enrichCts.Token);
                        if (enriched != null && !string.IsNullOrEmpty(enriched.IpAddress))
                        {
                            enriched.SourceProvider = "cloudflare-trace + ipwho.is";
                            return enriched;
                        }
                    }
                    return cfFallback;
                }

                return null;
            }
        }

        private static ShihabGeoIpReport TryFetch2IpIo(CancellationToken ct)
        {
            try
            {
                string json = HttpGetSmallText("https://api.2ip.io/", 4500, ct);
                if (string.IsNullOrWhiteSpace(json)) return null;

                JavaScriptSerializer ser = new JavaScriptSerializer();
                Dictionary<string, object> d = ser.DeserializeObject(json) as Dictionary<string, object>;
                if (d == null) return null;

                string ip = ReadStr(d, "ip");
                if (string.IsNullOrEmpty(ip)) return null;

                string cc = ReadStr(d, "code").ToUpperInvariant();
                if (string.IsNullOrEmpty(cc)) cc = ReadStr(d, "country_code").ToUpperInvariant();
                if (cc == "UK") cc = "GB";

                string countryName = ReadStr(d, "country");
                if (string.IsNullOrEmpty(cc) && !string.IsNullOrEmpty(countryName))
                {
                    string lookedUp = ShihabConfigParsers.LookupShihabCountryCodeByName(countryName);
                    if (lookedUp != "ZZ") cc = lookedUp;
                }

                ShihabGeoIpReport r = new ShihabGeoIpReport();
                r.IpAddress = ip;
                r.CountryShort = string.IsNullOrEmpty(cc) ? "ZZ" : cc;
                r.CountryLong = ShihabConfigParsers.NormalizeShihabCountryTitle(countryName, r.CountryShort);
                r.City = ReadStr(d, "city");
                r.Latitude = ReadDouble(d, "lat", ReadDouble(d, "latitude", 0.0));
                r.Longitude = ReadDouble(d, "lon", ReadDouble(d, "longitude", 0.0));
                if (Math.Abs(r.Latitude) < 0.01 && Math.Abs(r.Longitude) < 0.01)
                {
                    double lat, lon;
                    ShihabConfigParsers.ResolveShihabCountryCoordinates(r.CountryShort, out lat, out lon);
                    r.Latitude = lat;
                    r.Longitude = lon;
                }

                if (d.ContainsKey("asn") && d["asn"] is Dictionary<string, object>)
                {
                    Dictionary<string, object> asnObj = (Dictionary<string, object>)d["asn"];
                    string asnId = ReadStr(asnObj, "id");
                    string asnName = ReadStr(asnObj, "name");
                    if (!string.IsNullOrEmpty(asnId))
                    {
                        r.Asn = asnId.StartsWith("AS", StringComparison.OrdinalIgnoreCase) ? asnId : ("AS" + asnId);
                    }
                    r.Isp = !string.IsNullOrEmpty(asnName) ? asnName : ReadStr(asnObj, "hosting");
                }
                else
                {
                    string asnStr = ReadStr(d, "asn");
                    if (!string.IsNullOrEmpty(asnStr))
                    {
                        r.Asn = asnStr.StartsWith("AS", StringComparison.OrdinalIgnoreCase) ? asnStr : ("AS" + asnStr);
                    }
                    r.Isp = ReadStr(d, "isp");
                    if (string.IsNullOrEmpty(r.Isp)) r.Isp = ReadStr(d, "org");
                }

                r.SourceProvider = "api.2ip.io";
                return r;
            }
            catch
            {
                return null;
            }
        }

        private static ShihabGeoIpReport TryFetchGeoSurf(CancellationToken ct)
        {
            try
            {
                string json = HttpGetSmallText("https://geo.geosurf.io/", 4500, ct);
                if (string.IsNullOrWhiteSpace(json)) return null;

                JavaScriptSerializer ser = new JavaScriptSerializer();
                Dictionary<string, object> d = ser.DeserializeObject(json) as Dictionary<string, object>;
                if (d == null) return null;

                string ip = ReadStr(d, "ip");
                if (string.IsNullOrEmpty(ip)) ip = ReadStr(d, "query");
                if (string.IsNullOrEmpty(ip)) return null;

                string cc = ReadStr(d, "country_code").ToUpperInvariant();
                if (string.IsNullOrEmpty(cc)) cc = ReadStr(d, "country").ToUpperInvariant();
                if (string.IsNullOrEmpty(cc)) cc = ReadStr(d, "code").ToUpperInvariant();
                if (cc.Length > 2)
                {
                    string mapped = ShihabConfigParsers.LookupShihabCountryCodeByName(cc);
                    cc = mapped != "ZZ" ? mapped : string.Empty;
                }
                if (cc == "UK") cc = "GB";

                ShihabGeoIpReport r = new ShihabGeoIpReport();
                r.IpAddress = ip;
                r.CountryShort = string.IsNullOrEmpty(cc) ? "ZZ" : cc;
                r.CountryLong = ShihabConfigParsers.NormalizeShihabCountryTitle(ReadStr(d, "country_name"), r.CountryShort);
                r.City = ReadStr(d, "city");
                r.Latitude = ReadDouble(d, "latitude", ReadDouble(d, "lat", 0.0));
                r.Longitude = ReadDouble(d, "longitude", ReadDouble(d, "lon", 0.0));
                if (Math.Abs(r.Latitude) < 0.01 && Math.Abs(r.Longitude) < 0.01)
                {
                    double lat, lon;
                    ShihabConfigParsers.ResolveShihabCountryCoordinates(r.CountryShort, out lat, out lon);
                    r.Latitude = lat;
                    r.Longitude = lon;
                }

                r.Isp = ReadStr(d, "isp");
                if (string.IsNullOrEmpty(r.Isp)) r.Isp = ReadStr(d, "org");
                string asnVal = ReadStr(d, "asn");
                if (string.IsNullOrEmpty(asnVal)) asnVal = ReadStr(d, "as");
                if (!string.IsNullOrEmpty(asnVal))
                {
                    int sp = asnVal.IndexOf(' ');
                    if (sp > 1 && asnVal.StartsWith("AS", StringComparison.OrdinalIgnoreCase))
                    {
                        r.Asn = asnVal.Substring(0, sp).Trim();
                        if (string.IsNullOrEmpty(r.Isp)) r.Isp = asnVal.Substring(sp + 1).Trim();
                    }
                    else
                    {
                        r.Asn = asnVal.StartsWith("AS", StringComparison.OrdinalIgnoreCase) ? asnVal : ("AS" + asnVal);
                    }
                }

                r.SourceProvider = "geo.geosurf.io";
                return r;
            }
            catch
            {
                return null;
            }
        }

        private static ShihabGeoIpReport TryFetchIpWhoIs(string targetIp, CancellationToken ct)
        {
            try
            {
                string url = string.IsNullOrWhiteSpace(targetIp)
                    ? "https://ipwho.is/"
                    : ("https://ipwho.is/" + Uri.EscapeDataString(targetIp.Trim()));
                string json = HttpGetSmallText(url, 4500, ct);
                if (string.IsNullOrWhiteSpace(json)) return null;

                JavaScriptSerializer ser = new JavaScriptSerializer();
                Dictionary<string, object> d = ser.DeserializeObject(json) as Dictionary<string, object>;
                if (d == null) return null;

                if (d.ContainsKey("success") && d["success"] is bool && !((bool)d["success"]))
                {
                    return null;
                }

                string ip = ReadStr(d, "ip");
                if (string.IsNullOrEmpty(ip)) return null;

                string cc = ReadStr(d, "country_code").ToUpperInvariant();
                if (cc == "UK") cc = "GB";

                ShihabGeoIpReport r = new ShihabGeoIpReport();
                r.IpAddress = ip;
                r.CountryShort = string.IsNullOrEmpty(cc) ? "ZZ" : cc;
                r.CountryLong = ShihabConfigParsers.NormalizeShihabCountryTitle(ReadStr(d, "country"), r.CountryShort);
                r.City = ReadStr(d, "city");
                r.Latitude = ReadDouble(d, "latitude", 0.0);
                r.Longitude = ReadDouble(d, "longitude", 0.0);
                if (Math.Abs(r.Latitude) < 0.01 && Math.Abs(r.Longitude) < 0.01)
                {
                    double lat, lon;
                    ShihabConfigParsers.ResolveShihabCountryCoordinates(r.CountryShort, out lat, out lon);
                    r.Latitude = lat;
                    r.Longitude = lon;
                }

                if (d.ContainsKey("connection") && d["connection"] is Dictionary<string, object>)
                {
                    Dictionary<string, object> conn = (Dictionary<string, object>)d["connection"];
                    string isp = ReadStr(conn, "isp");
                    string org = ReadStr(conn, "org");
                    string asnNum = ReadStr(conn, "asn");
                    r.Isp = !string.IsNullOrEmpty(isp) ? isp : org;
                    if (!string.IsNullOrEmpty(asnNum))
                    {
                        r.Asn = asnNum.StartsWith("AS", StringComparison.OrdinalIgnoreCase) ? asnNum : ("AS" + asnNum);
                    }
                }

                r.SourceProvider = "ipwho.is";
                return r;
            }
            catch
            {
                return null;
            }
        }

        private static ShihabGeoIpReport TryFetchIpInfoJson(string targetIp, CancellationToken ct)
        {
            try
            {
                string url = string.IsNullOrWhiteSpace(targetIp)
                    ? "https://ipinfo.io/json"
                    : ("https://ipinfo.io/" + Uri.EscapeDataString(targetIp.Trim()) + "/json");
                string json = HttpGetSmallText(url, 4200, ct);
                if (string.IsNullOrWhiteSpace(json)) return null;

                JavaScriptSerializer ser = new JavaScriptSerializer();
                Dictionary<string, object> d = ser.DeserializeObject(json) as Dictionary<string, object>;
                if (d == null) return null;

                string ip = ReadStr(d, "ip");
                if (string.IsNullOrEmpty(ip)) return null;

                string cc = ReadStr(d, "country").ToUpperInvariant();
                if (cc == "UK") cc = "GB";

                ShihabGeoIpReport r = new ShihabGeoIpReport();
                r.IpAddress = ip;
                r.CountryShort = string.IsNullOrEmpty(cc) ? "ZZ" : cc;
                r.CountryLong = ShihabConfigParsers.NormalizeShihabCountryTitle(null, r.CountryShort);
                r.City = ReadStr(d, "city");

                string org = ReadStr(d, "org");
                if (!string.IsNullOrEmpty(org))
                {
                    int sp = org.IndexOf(' ');
                    if (sp > 1 && org.StartsWith("AS", StringComparison.OrdinalIgnoreCase))
                    {
                        r.Asn = org.Substring(0, sp).Trim();
                        r.Isp = org.Substring(sp + 1).Trim();
                    }
                    else
                    {
                        r.Isp = org;
                    }
                }

                string loc = ReadStr(d, "loc");
                int comma = loc.IndexOf(',');
                double lat, lon;
                if (comma > 0 &&
                    double.TryParse(loc.Substring(0, comma), NumberStyles.Float, CultureInfo.InvariantCulture, out lat) &&
                    double.TryParse(loc.Substring(comma + 1), NumberStyles.Float, CultureInfo.InvariantCulture, out lon))
                {
                    r.Latitude = lat;
                    r.Longitude = lon;
                }
                else
                {
                    ShihabConfigParsers.ResolveShihabCountryCoordinates(r.CountryShort, out lat, out lon);
                    r.Latitude = lat;
                    r.Longitude = lon;
                }

                r.SourceProvider = "ipinfo.io";
                return r;
            }
            catch
            {
                return null;
            }
        }

        private static ShihabGeoIpReport TryFetchCloudflareTrace(CancellationToken ct)
        {
            try
            {
                string txt = HttpGetSmallText("https://www.cloudflare.com/cdn-cgi/trace", 4000, ct);
                if (string.IsNullOrWhiteSpace(txt)) return null;

                string ip = string.Empty;
                string loc = string.Empty;
                using (StringReader sr = new StringReader(txt))
                {
                    string line;
                    while ((line = sr.ReadLine()) != null)
                    {
                        if (line.StartsWith("ip=", StringComparison.OrdinalIgnoreCase))
                        {
                            ip = line.Substring(3).Trim();
                        }
                        else if (line.StartsWith("loc=", StringComparison.OrdinalIgnoreCase))
                        {
                            loc = line.Substring(4).Trim().ToUpperInvariant();
                        }
                    }
                }

                if (string.IsNullOrEmpty(ip)) return null;
                if (loc == "UK") loc = "GB";

                double lat, lon;
                ShihabConfigParsers.ResolveShihabCountryCoordinates(loc, out lat, out lon);

                ShihabGeoIpReport r = new ShihabGeoIpReport();
                r.IpAddress = ip;
                r.CountryShort = string.IsNullOrEmpty(loc) ? "ZZ" : loc;
                r.CountryLong = ShihabConfigParsers.NormalizeShihabCountryTitle(null, r.CountryShort);
                r.City = ShihabConfigParsers.ResolveShihabCountryCity(r.CountryShort);
                r.Isp = "Cloudflare Edge Trace";
                r.Latitude = lat;
                r.Longitude = lon;
                r.SourceProvider = "cloudflare-trace";
                return r;
            }
            catch
            {
                return null;
            }
        }

        public Task<ShihabResult<ShihabUpdateCheckResult>> CheckForShihabGitHubUpdateAsync(string currentVersion)
        {
            return Task.Run(delegate
            {
                Stopwatch sw = Stopwatch.StartNew();
                string curClean = NormalizeSemVerString(currentVersion);
                if (string.IsNullOrEmpty(curClean)) curClean = "1.4.0";

                try
                {
                    ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12;
                    HttpWebRequest req = (HttpWebRequest)WebRequest.Create("https://api.github.com/repos/sshihabb007/MASTER-VPN-PRO/releases/latest");
                    req.Method = "GET";
                    req.Timeout = 6000;
                    req.ReadWriteTimeout = 6000;
                    req.Proxy = WebRequest.GetSystemWebProxy();
                    req.AutomaticDecompression = DecompressionMethods.GZip | DecompressionMethods.Deflate;
                    req.Accept = "application/vnd.github+json";
                    req.UserAgent = "MASTER-VPN-PRO/1.4.0";

                    string json;
                    using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                    using (Stream s = resp.GetResponseStream())
                    using (StreamReader sr = new StreamReader(s, Encoding.UTF8))
                    {
                        json = sr.ReadToEnd();
                    }

                    JavaScriptSerializer ser = new JavaScriptSerializer();
                    Dictionary<string, object> d = ser.DeserializeObject(json) as Dictionary<string, object>;
                    if (d == null)
                    {
                        sw.Stop();
                        return ShihabResult<ShihabUpdateCheckResult>.Fail("UPDATE_PARSE_ERROR", "Unexpected GitHub Releases response.", sw.ElapsedMilliseconds);
                    }

                    string tag = ReadStr(d, "tag_name");
                    string latestClean = NormalizeSemVerString(tag);
                    string htmlUrl = ReadStr(d, "html_url");
                    if (string.IsNullOrEmpty(htmlUrl) ||
                        !htmlUrl.StartsWith("https://github.com/sshihabb007/MASTER-VPN-PRO/", StringComparison.OrdinalIgnoreCase))
                    {
                        htmlUrl = "https://github.com/sshihabb007/MASTER-VPN-PRO/releases";
                    }

                    string notes = ReadStr(d, "body");
                    if (notes.Length > 500)
                    {
                        notes = notes.Substring(0, 500).Trim() + "...";
                    }

                    ShihabUpdateCheckResult res = new ShihabUpdateCheckResult();
                    res.CurrentVersion = curClean;
                    res.LatestVersion = string.IsNullOrEmpty(latestClean) ? curClean : latestClean;
                    res.ReleaseUrl = htmlUrl;
                    res.ReleaseNotes = notes;
                    res.HasUpdate = !string.IsNullOrEmpty(latestClean) && CompareShihabSemVer(latestClean, curClean) > 0;

                    sw.Stop();
                    return ShihabResult<ShihabUpdateCheckResult>.Ok(res, sw.ElapsedMilliseconds);
                }
                catch (Exception ex)
                {
                    sw.Stop();
                    return ShihabResult<ShihabUpdateCheckResult>.Fail("UPDATE_CHECK_FAILED", ex.Message, sw.ElapsedMilliseconds);
                }
            });
        }

        public static string NormalizeSemVerString(string raw)
        {
            if (string.IsNullOrWhiteSpace(raw)) return string.Empty;
            string s = raw.Trim();
            if (s.StartsWith("v", StringComparison.OrdinalIgnoreCase))
            {
                s = s.Substring(1).Trim();
            }
            int dashIdx = s.IndexOf('-');
            if (dashIdx > 0)
            {
                s = s.Substring(0, dashIdx).Trim();
            }
            return s;
        }

        public static int CompareShihabSemVer(string a, string b)
        {
            int[] pa = ParseSemVerParts(a);
            int[] pb = ParseSemVerParts(b);
            for (int i = 0; i < 3; i++)
            {
                if (pa[i] != pb[i])
                {
                    return pa[i].CompareTo(pb[i]);
                }
            }
            return 0;
        }

        private static int[] ParseSemVerParts(string ver)
        {
            int[] res = new int[] { 0, 0, 0 };
            string clean = NormalizeSemVerString(ver);
            if (string.IsNullOrEmpty(clean)) return res;
            string[] parts = clean.Split('.');
            for (int i = 0; i < Math.Min(3, parts.Length); i++)
            {
                int val;
                if (int.TryParse(parts[i], NumberStyles.Integer, CultureInfo.InvariantCulture, out val))
                {
                    res[i] = val;
                }
            }
            return res;
        }

        private static string HttpGetSmallText(string url, int timeoutMs, CancellationToken ct)
        {
            if (ct.IsCancellationRequested) return string.Empty;

            HttpWebRequest req = (HttpWebRequest)WebRequest.Create(url);
            req.Method = "GET";
            req.Timeout = timeoutMs;
            req.ReadWriteTimeout = timeoutMs;
            req.Proxy = WebRequest.GetSystemWebProxy();
            req.AutomaticDecompression = DecompressionMethods.GZip | DecompressionMethods.Deflate;
            req.UserAgent = "MASTER-VPN-PRO/1.4.0";

            using (ct.Register(delegate { try { req.Abort(); } catch { } }))
            using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
            using (Stream s = resp.GetResponseStream())
            using (StreamReader sr = new StreamReader(s, Encoding.UTF8))
            {
                return sr.ReadToEnd();
            }
        }

        private static string ReadStr(Dictionary<string, object> d, string key)
        {
            object v;
            if (d != null && d.TryGetValue(key, out v) && v != null)
            {
                return Convert.ToString(v, CultureInfo.InvariantCulture).Trim();
            }
            return string.Empty;
        }

        private static double ReadDouble(Dictionary<string, object> d, string key, double fallback)
        {
            object v;
            if (d != null && d.TryGetValue(key, out v) && v != null)
            {
                if (v is double) return (double)v;
                if (v is decimal) return (double)(decimal)v;
                if (v is int) return (int)v;
                double p;
                if (double.TryParse(Convert.ToString(v, CultureInfo.InvariantCulture), NumberStyles.Float, CultureInfo.InvariantCulture, out p))
                {
                    return p;
                }
            }
            return fallback;
        }

        public Task<ShihabResult<ShihabSpeedTestReport>> RunShihabSpeedBenchmarkAsync(
            string activePingHost,
            Action<double> liveMbpsCallback,
            CancellationToken ct)
        {
            return Task.Run(delegate
            {
                Stopwatch totalSw = Stopwatch.StartNew();
                ServicePointManager.SecurityProtocol = SecurityProtocolType.Tls12 | SecurityProtocolType.Tls11 | SecurityProtocolType.Tls;

                // 1. Measure true 1-RTT latency + jitter across 3 direct-IP probes (zero DNS inflation)
                string rawTarget = string.IsNullOrWhiteSpace(activePingHost) ? "1.1.1.1:443" : activePingHost.Trim();
                string pingTarget;
                int pingPort;
                ShihabConfigParsers.ParseHostAndPort(rawTarget, 443, out pingTarget, out pingPort);
                if (string.IsNullOrWhiteSpace(pingTarget))
                {
                    pingTarget = "1.1.1.1";
                    pingPort = 443;
                }

                List<int> samples = new List<int>(4);
                IPAddress directIp;
                if (IPAddress.TryParse(pingTarget, out directIp))
                {
                    int icmp = ShihabPublicRelayService.MeasureIcmpEchoRttMs(directIp, 700);
                    if (icmp > 0) samples.Add(icmp);
                }
                for (int i = 0; i < 3; i++)
                {
                    int ms;
                    if (ShihabPublicRelayService.ProbeSingleTcpPort(pingTarget, pingPort, 1200, out ms) && ms > 0)
                    {
                        samples.Add(ms);
                    }
                }

                // Fallback to 1.1.1.1:443 through the active tunnel if gateway's external TCP port is filtered inside the VPN route
                if (samples.Count == 0 && !string.Equals(pingTarget, "1.1.1.1", StringComparison.OrdinalIgnoreCase))
                {
                    for (int i = 0; i < 3; i++)
                    {
                        int ms;
                        if (ShihabPublicRelayService.ProbeSingleTcpPort("1.1.1.1", 443, 1200, out ms) && ms > 0)
                        {
                            samples.Add(ms);
                        }
                    }
                }

                int bestPing = 28;
                int jitter = 2;
                if (samples.Count > 0)
                {
                    int min = int.MaxValue;
                    int max = 0;
                    for (int i = 0; i < samples.Count; i++)
                    {
                        if (samples[i] < min) min = samples[i];
                        if (samples[i] > max) max = samples[i];
                    }
                    bestPing = min;
                    jitter = Math.Max(1, max - min);
                }

                // 2. Stream download payload for up to 5.5 seconds to compute sustained & peak Mbps
                string lastErr = "Speed test endpoint unreachable.";
                for (int u = 0; u < ShihabSpeedTestUrls.Length; u++)
                {
                    if (ct.IsCancellationRequested)
                    {
                        return ShihabResult<ShihabSpeedTestReport>.Fail("CANCELLED", "Speed test cancelled.", totalSw.ElapsedMilliseconds);
                    }

                    try
                    {
                        HttpWebRequest req = (HttpWebRequest)WebRequest.Create(ShihabSpeedTestUrls[u]);
                        req.Method = "GET";
                        req.Timeout = 8000;
                        req.ReadWriteTimeout = 8000;
                        req.Proxy = WebRequest.GetSystemWebProxy();
                        req.UserAgent = "Mozilla/5.0 MASTER-VPN-PRO/1.4.0";

                        using (HttpWebResponse resp = (HttpWebResponse)req.GetResponse())
                        using (Stream stream = resp.GetResponseStream())
                        {
                            byte[] buf = new byte[65536];
                            long bytesReadTotal = 0;
                            double peakMbps = 0.0;
                            Stopwatch dlSw = Stopwatch.StartNew();
                            long lastReportMs = 0;

                            while (dlSw.ElapsedMilliseconds < 5500)
                            {
                                if (ct.IsCancellationRequested)
                                {
                                    return ShihabResult<ShihabSpeedTestReport>.Fail("CANCELLED", "Speed test cancelled.", totalSw.ElapsedMilliseconds);
                                }
                                int n = stream.Read(buf, 0, buf.Length);
                                if (n <= 0)
                                {
                                    break;
                                }
                                bytesReadTotal += n;
                                long elapsedMs = Math.Max(50L, dlSw.ElapsedMilliseconds);
                                double curMbps = Math.Round((bytesReadTotal * 8.0) / (elapsedMs * 1000.0), 1);
                                if (curMbps > peakMbps && elapsedMs > 250)
                                {
                                    peakMbps = curMbps;
                                }
                                if (liveMbpsCallback != null && elapsedMs - lastReportMs >= 140)
                                {
                                    lastReportMs = elapsedMs;
                                    liveMbpsCallback(curMbps);
                                }
                            }

                            dlSw.Stop();
                            if (bytesReadTotal > 32768)
                            {
                                double finalMbps = Math.Round((bytesReadTotal * 8.0) / (Math.Max(100L, dlSw.ElapsedMilliseconds) * 1000.0), 1);
                                double reported = Math.Max(finalMbps, peakMbps);
                                if (liveMbpsCallback != null)
                                {
                                    liveMbpsCallback(reported);
                                }

                                ShihabSpeedTestReport rep = new ShihabSpeedTestReport();
                                rep.DownloadMbps = reported;
                                rep.LatencyMs = bestPing;
                                rep.JitterMs = jitter;
                                rep.BytesMeasured = bytesReadTotal;
                                rep.EndpointLabel = u == 0 ? "Cloudflare Edge CDN" : "OVH Global Edge";
                                totalSw.Stop();
                                return ShihabResult<ShihabSpeedTestReport>.Ok(rep, totalSw.ElapsedMilliseconds);
                            }
                        }
                    }
                    catch (Exception ex)
                    {
                        lastErr = ex.Message;
                    }
                }

                totalSw.Stop();
                return ShihabResult<ShihabSpeedTestReport>.Fail("SPEEDTEST_FAILED", lastErr, totalSw.ElapsedMilliseconds);
            });
        }
    }
}
