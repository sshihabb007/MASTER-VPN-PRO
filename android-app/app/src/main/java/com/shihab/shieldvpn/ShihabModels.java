package com.shihab.shieldvpn;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/**
 * Shihab Shield VPN — Android Core Domain Models, 250-ISO Country Catalog & Preferences Store (v1.4.0).
 * Engineered by Mehedi Hasan Shihab (sshihabb007).
 */
public final class ShihabModels {

    public static final String APP_VERSION = "1.4.0";

    private ShihabModels() {}

    public static final class ShihabRelayNode {
        public String id = "";
        public String sourceType = "OPEN_PROXY"; // OPEN_PROXY | VPNGATE_OVPN | IPSPEED_OVPN | PRIVATE_PROXY | PRIVATE_IKEV2
        public String title = "";
        public String countryShort = "US";
        public String countryLong = "United States";
        public String cityName = "New York";
        public String regionGroup = "Americas";
        public String protocol = "HTTPS"; // HTTP | HTTPS | OpenVPN | IKEv2
        public String host = "";
        public int port = 443;
        public String username = "";
        public String password = "";
        public boolean useTls = false;
        public boolean streamingReady = false;
        public int pingMs = 45;
        public double speedMbps = 25.0;
        public double lat = 40.71;
        public double lon = -74.01;
        public String ovpnConfigBase64 = "";

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("id", id);
                o.put("sourceType", sourceType);
                o.put("title", title);
                o.put("countryShort", countryShort);
                o.put("countryLong", countryLong);
                o.put("cityName", cityName);
                o.put("regionGroup", regionGroup);
                o.put("protocol", protocol);
                o.put("host", host);
                o.put("port", port);
                o.put("username", username);
                o.put("password", password);
                o.put("useTls", useTls);
                o.put("streamingReady", streamingReady);
                o.put("pingMs", pingMs);
                o.put("speedMbps", speedMbps);
                o.put("lat", lat);
                o.put("lon", lon);
                o.put("ovpnConfigBase64", ovpnConfigBase64);
            } catch (Exception ignored) {}
            return o;
        }

        public static ShihabRelayNode fromJson(JSONObject o) {
            ShihabRelayNode n = new ShihabRelayNode();
            if (o == null) return n;
            n.id = o.optString("id", "");
            n.sourceType = o.optString("sourceType", "PRIVATE_PROXY");
            n.title = o.optString("title", "");
            n.countryShort = o.optString("countryShort", "US");
            n.countryLong = o.optString("countryLong", "United States");
            n.cityName = o.optString("cityName", "Gateway");
            n.regionGroup = o.optString("regionGroup", "Americas");
            n.protocol = o.optString("protocol", "HTTP");
            n.host = o.optString("host", "");
            n.port = o.optInt("port", 8080);
            n.username = o.optString("username", "");
            n.password = o.optString("password", "");
            n.useTls = o.optBoolean("useTls", "HTTPS".equalsIgnoreCase(n.protocol) && "PRIVATE_PROXY".equals(n.sourceType));
            n.streamingReady = o.optBoolean("streamingReady", false);
            n.pingMs = o.optInt("pingMs", 30);
            n.speedMbps = o.optDouble("speedMbps", 50.0);
            n.lat = o.optDouble("lat", 40.71);
            n.lon = o.optDouble("lon", -74.01);
            n.ovpnConfigBase64 = o.optString("ovpnConfigBase64", "");
            return n;
        }
    }

    public static final class ShihabCountryHub {
        public String countryShort;
        public String countryLong;
        public String cityName;
        public String regionGroup;
        public int proxyCount;
        public int ovpnCount;
        public int bestPingMs;
        public double maxSpeedMbps;
        public double lat;
        public double lon;
        public int utcMinutes;
        public boolean hasStreaming;
        public boolean official;

        public int totalCount() {
            return proxyCount + ovpnCount;
        }
    }

    public static final class ShihabGeoAudit {
        public String publicIp = "\u2014";
        public String countryShort = "--";
        public String countryLong = "Detecting...";
        public String cityName = "";
        public String ispName = "\u2014";
        public String utcOffset = "+00:00";
        public double lat = 23.81;
        public double lon = 90.41;
        public boolean leakDetected = false;
        public boolean geoMismatch = false;
        public String providerSource = "";
    }

    public static final class ShihabSpeedResult {
        public double downloadMbps = 0.0;
        public int pingMs = 0;
        public int jitterMs = 0;
    }

    public static final class ShihabUpdateCheckResult {
        public boolean updateAvailable = false;
        public String currentVersion = APP_VERSION;
        public String latestVersion = APP_VERSION;
        public String releaseUrl = "https://github.com/sshihabb007/MASTER-VPN-PRO/releases";
        public String apkDownloadUrl = "";
        public String releaseName = "";
        public String errorMessage = "";
    }

    public static final class ShihabCountryInfo {
        public final String code;
        public final String name;
        public final String city;
        public final String region;
        public final double lat;
        public final double lon;
        public final int utcMinutes;
        public final boolean hasStreaming;
        public final boolean official;

        public ShihabCountryInfo(
                String code,
                String name,
                String city,
                String region,
                double lat,
                double lon,
                int utcMinutes,
                boolean hasStreaming,
                boolean official) {
            this.code = code;
            this.name = name;
            this.city = city;
            this.region = region;
            this.lat = lat;
            this.lon = lon;
            this.utcMinutes = utcMinutes;
            this.hasStreaming = hasStreaming;
            this.official = official;
        }
    }

    private static final String REG_AM = "Americas";
    private static final String REG_EMEA = "EMEA";
    private static final String REG_APAC = "Asia & Oceania";

    private static final Map<String, ShihabCountryInfo> COUNTRY_MAP = new LinkedHashMap<String, ShihabCountryInfo>(320);

    static {
        registerOfficialAmericas();
        registerOfficialEurope();
        registerOfficialMenaAfrica();
        registerOfficialApac();
        registerExtendedAmericas();
        registerExtendedEmea();
        registerExtendedApac();
    }

    private static void putOfficial(String c, String name, String city, String reg,
                                    double lat, double lon, int utc, boolean stream) {
        COUNTRY_MAP.put(c, new ShihabCountryInfo(c, name, city, reg, lat, lon, utc, stream, true));
    }

    private static void putExtended(String c, String name, String city, String reg,
                                    double lat, double lon, int utc) {
        COUNTRY_MAP.put(c, new ShihabCountryInfo(c, name, city, reg, lat, lon, utc, false, false));
    }

    private static void registerOfficialAmericas() {
        putOfficial("US", "United States", "New York", REG_AM, 40.71, -74.01, -300, true);
        putOfficial("CA", "Canada", "Toronto", REG_AM, 43.65, -79.38, -300, true);
        putOfficial("MX", "Mexico", "Mexico City", REG_AM, 19.43, -99.13, -360, true);
        putOfficial("BR", "Brazil", "Sao Paulo", REG_AM, -23.55, -46.63, -180, true);
        putOfficial("AR", "Argentina", "Buenos Aires", REG_AM, -34.60, -58.38, -180, true);
        putOfficial("CL", "Chile", "Santiago", REG_AM, -33.45, -70.67, -240, true);
        putOfficial("CO", "Colombia", "Bogota", REG_AM, 4.71, -74.07, -300, true);
        putOfficial("PE", "Peru", "Lima", REG_AM, -12.05, -77.04, -300, false);
        putOfficial("EC", "Ecuador", "Quito", REG_AM, -0.18, -78.47, -300, false);
        putOfficial("UY", "Uruguay", "Montevideo", REG_AM, -34.90, -56.16, -180, false);
        putOfficial("PY", "Paraguay", "Asuncion", REG_AM, -25.26, -57.58, -240, false);
        putOfficial("BO", "Bolivia", "La Paz", REG_AM, -16.50, -68.15, -240, false);
        putOfficial("VE", "Venezuela", "Caracas", REG_AM, 10.48, -66.90, -240, false);
        putOfficial("PA", "Panama", "Panama City", REG_AM, 8.98, -79.52, -300, true);
        putOfficial("CR", "Costa Rica", "San Jose", REG_AM, 9.93, -84.09, -360, false);
        putOfficial("GT", "Guatemala", "Guatemala City", REG_AM, 14.63, -90.51, -360, false);
        putOfficial("HN", "Honduras", "Tegucigalpa", REG_AM, 14.07, -87.19, -360, false);
        putOfficial("SV", "El Salvador", "San Salvador", REG_AM, 13.69, -89.22, -360, false);
        putOfficial("NI", "Nicaragua", "Managua", REG_AM, 12.11, -86.24, -360, false);
        putOfficial("DO", "Dominican Republic", "Santo Domingo", REG_AM, 18.49, -69.93, -240, false);
        putOfficial("PR", "Puerto Rico", "San Juan", REG_AM, 18.47, -66.11, -240, true);
        putOfficial("JM", "Jamaica", "Kingston", REG_AM, 18.02, -76.81, -300, false);
        putOfficial("TT", "Trinidad and Tobago", "Port of Spain", REG_AM, 10.66, -61.51, -240, false);
        putOfficial("BS", "Bahamas", "Nassau", REG_AM, 25.04, -77.36, -300, false);
        putOfficial("BB", "Barbados", "Bridgetown", REG_AM, 13.10, -59.61, -240, false);
        putOfficial("BZ", "Belize", "Belmopan", REG_AM, 17.25, -88.77, -360, false);
        putOfficial("GY", "Guyana", "Georgetown", REG_AM, 6.80, -58.16, -240, false);
        putOfficial("SR", "Suriname", "Paramaribo", REG_AM, 5.85, -55.20, -180, false);
        putOfficial("HT", "Haiti", "Port-au-Prince", REG_AM, 18.54, -72.34, -300, false);
        putOfficial("CU", "Cuba", "Havana", REG_AM, 23.11, -82.37, -300, false);
    }

    private static void registerOfficialEurope() {
        putOfficial("GB", "United Kingdom", "London", REG_EMEA, 51.51, -0.13, 0, true);
        putOfficial("DE", "Germany", "Frankfurt", REG_EMEA, 50.11, 8.68, 60, true);
        putOfficial("FR", "France", "Paris", REG_EMEA, 48.86, 2.35, 60, true);
        putOfficial("NL", "Netherlands", "Amsterdam", REG_EMEA, 52.37, 4.90, 60, true);
        putOfficial("CH", "Switzerland", "Zurich", REG_EMEA, 47.37, 8.54, 60, true);
        putOfficial("SE", "Sweden", "Stockholm", REG_EMEA, 59.33, 18.07, 60, true);
        putOfficial("NO", "Norway", "Oslo", REG_EMEA, 59.91, 10.75, 60, true);
        putOfficial("DK", "Denmark", "Copenhagen", REG_EMEA, 55.68, 12.57, 60, true);
        putOfficial("FI", "Finland", "Helsinki", REG_EMEA, 60.17, 24.94, 120, true);
        putOfficial("IS", "Iceland", "Reykjavik", REG_EMEA, 64.15, -21.94, 0, true);
        putOfficial("IE", "Ireland", "Dublin", REG_EMEA, 53.35, -6.26, 0, true);
        putOfficial("ES", "Spain", "Madrid", REG_EMEA, 40.42, -3.70, 60, true);
        putOfficial("PT", "Portugal", "Lisbon", REG_EMEA, 38.72, -9.14, 0, true);
        putOfficial("IT", "Italy", "Milan", REG_EMEA, 45.46, 9.19, 60, true);
        putOfficial("AT", "Austria", "Vienna", REG_EMEA, 48.21, 16.37, 60, true);
        putOfficial("BE", "Belgium", "Brussels", REG_EMEA, 50.85, 4.35, 60, true);
        putOfficial("LU", "Luxembourg", "Luxembourg", REG_EMEA, 49.61, 6.13, 60, true);
        putOfficial("PL", "Poland", "Warsaw", REG_EMEA, 52.23, 21.01, 60, true);
        putOfficial("CZ", "Czechia", "Prague", REG_EMEA, 50.08, 14.44, 60, true);
        putOfficial("SK", "Slovakia", "Bratislava", REG_EMEA, 48.15, 17.11, 60, true);
        putOfficial("HU", "Hungary", "Budapest", REG_EMEA, 47.50, 19.04, 60, true);
        putOfficial("RO", "Romania", "Bucharest", REG_EMEA, 44.43, 26.10, 120, true);
        putOfficial("BG", "Bulgaria", "Sofia", REG_EMEA, 42.70, 23.32, 120, true);
        putOfficial("GR", "Greece", "Athens", REG_EMEA, 37.98, 23.73, 120, true);
        putOfficial("UA", "Ukraine", "Kyiv", REG_EMEA, 50.45, 30.52, 120, true);
        putOfficial("EE", "Estonia", "Tallinn", REG_EMEA, 59.44, 24.75, 120, true);
        putOfficial("LV", "Latvia", "Riga", REG_EMEA, 56.95, 24.11, 120, true);
        putOfficial("LT", "Lithuania", "Vilnius", REG_EMEA, 54.69, 25.28, 120, true);
        putOfficial("RS", "Serbia", "Belgrade", REG_EMEA, 44.79, 20.45, 60, false);
        putOfficial("HR", "Croatia", "Zagreb", REG_EMEA, 45.81, 15.98, 60, true);
        putOfficial("SI", "Slovenia", "Ljubljana", REG_EMEA, 46.06, 14.51, 60, false);
        putOfficial("BA", "Bosnia and Herzegovina", "Sarajevo", REG_EMEA, 43.86, 18.41, 60, false);
        putOfficial("ME", "Montenegro", "Podgorica", REG_EMEA, 42.44, 19.26, 60, false);
        putOfficial("MK", "North Macedonia", "Skopje", REG_EMEA, 42.00, 21.43, 60, false);
        putOfficial("AL", "Albania", "Tirana", REG_EMEA, 41.33, 19.82, 60, false);
        putOfficial("XK", "Kosovo", "Pristina", REG_EMEA, 42.66, 21.17, 60, false);
        putOfficial("MD", "Moldova", "Chisinau", REG_EMEA, 47.01, 28.86, 120, false);
        putOfficial("BY", "Belarus", "Minsk", REG_EMEA, 53.90, 27.57, 180, false);
        putOfficial("RU", "Russia", "Moscow", REG_EMEA, 55.76, 37.62, 180, false);
        putOfficial("MT", "Malta", "Valletta", REG_EMEA, 35.90, 14.51, 60, false);
        putOfficial("CY", "Cyprus", "Nicosia", REG_EMEA, 35.19, 33.38, 120, false);
        putOfficial("AD", "Andorra", "Andorra la Vella", REG_EMEA, 42.51, 1.52, 60, false);
        putOfficial("MC", "Monaco", "Monaco", REG_EMEA, 43.73, 7.42, 60, false);
        putOfficial("LI", "Liechtenstein", "Vaduz", REG_EMEA, 47.14, 9.52, 60, false);
        putOfficial("SM", "San Marino", "San Marino", REG_EMEA, 43.94, 12.46, 60, false);
    }

    private static void registerOfficialMenaAfrica() {
        putOfficial("TR", "Turkey", "Istanbul", REG_EMEA, 41.01, 28.98, 180, true);
        putOfficial("IL", "Israel", "Tel Aviv", REG_EMEA, 32.09, 34.78, 120, true);
        putOfficial("AE", "United Arab Emirates", "Dubai", REG_EMEA, 25.20, 55.27, 240, true);
        putOfficial("SA", "Saudi Arabia", "Riyadh", REG_EMEA, 24.71, 46.68, 180, false);
        putOfficial("QA", "Qatar", "Doha", REG_EMEA, 25.29, 51.53, 180, false);
        putOfficial("KW", "Kuwait", "Kuwait City", REG_EMEA, 29.38, 47.98, 180, false);
        putOfficial("BH", "Bahrain", "Manama", REG_EMEA, 26.23, 50.59, 180, false);
        putOfficial("OM", "Oman", "Muscat", REG_EMEA, 23.59, 58.41, 240, false);
        putOfficial("JO", "Jordan", "Amman", REG_EMEA, 31.95, 35.93, 180, false);
        putOfficial("LB", "Lebanon", "Beirut", REG_EMEA, 33.89, 35.50, 120, false);
        putOfficial("IQ", "Iraq", "Baghdad", REG_EMEA, 33.31, 44.37, 180, false);
        putOfficial("GE", "Georgia", "Tbilisi", REG_EMEA, 41.72, 44.83, 240, false);
        putOfficial("AM", "Armenia", "Yerevan", REG_EMEA, 40.18, 44.51, 240, false);
        putOfficial("AZ", "Azerbaijan", "Baku", REG_EMEA, 40.41, 49.87, 240, false);
        putOfficial("ZA", "South Africa", "Johannesburg", REG_EMEA, -26.20, 28.05, 120, true);
        putOfficial("EG", "Egypt", "Cairo", REG_EMEA, 30.04, 31.24, 120, false);
        putOfficial("MA", "Morocco", "Casablanca", REG_EMEA, 33.57, -7.59, 60, false);
        putOfficial("TN", "Tunisia", "Tunis", REG_EMEA, 36.81, 10.18, 60, false);
        putOfficial("DZ", "Algeria", "Algiers", REG_EMEA, 36.75, 3.06, 60, false);
        putOfficial("NG", "Nigeria", "Lagos", REG_EMEA, 6.52, 3.38, 60, false);
        putOfficial("KE", "Kenya", "Nairobi", REG_EMEA, -1.29, 36.82, 180, false);
        putOfficial("GH", "Ghana", "Accra", REG_EMEA, 5.60, -0.19, 0, false);
        putOfficial("ET", "Ethiopia", "Addis Ababa", REG_EMEA, 9.02, 38.75, 180, false);
        putOfficial("TZ", "Tanzania", "Dar es Salaam", REG_EMEA, -6.79, 39.21, 180, false);
        putOfficial("UG", "Uganda", "Kampala", REG_EMEA, 0.35, 32.58, 180, false);
        putOfficial("RW", "Rwanda", "Kigali", REG_EMEA, -1.94, 30.06, 120, false);
        putOfficial("SN", "Senegal", "Dakar", REG_EMEA, 14.72, -17.47, 0, false);
        putOfficial("CI", "Cote d'Ivoire", "Abidjan", REG_EMEA, 5.36, -4.01, 0, false);
        putOfficial("CM", "Cameroon", "Douala", REG_EMEA, 4.05, 9.77, 60, false);
        putOfficial("AO", "Angola", "Luanda", REG_EMEA, -8.84, 13.23, 60, false);
        putOfficial("MZ", "Mozambique", "Maputo", REG_EMEA, -25.97, 32.57, 120, false);
        putOfficial("ZW", "Zimbabwe", "Harare", REG_EMEA, -17.83, 31.05, 120, false);
        putOfficial("BW", "Botswana", "Gaborone", REG_EMEA, -24.63, 25.91, 120, false);
        putOfficial("NA", "Namibia", "Windhoek", REG_EMEA, -22.56, 17.07, 120, false);
        putOfficial("MU", "Mauritius", "Port Louis", REG_EMEA, -20.16, 57.50, 240, false);
        putOfficial("LY", "Libya", "Tripoli", REG_EMEA, 32.89, 13.19, 120, false);
        putOfficial("SD", "Sudan", "Khartoum", REG_EMEA, 15.50, 32.56, 120, false);
        putOfficial("ZM", "Zambia", "Lusaka", REG_EMEA, -15.39, 28.32, 120, false);
        putOfficial("MG", "Madagascar", "Antananarivo", REG_EMEA, -18.88, 47.51, 180, false);
    }

    private static void registerOfficialApac() {
        putOfficial("JP", "Japan", "Tokyo", REG_APAC, 35.68, 139.69, 540, true);
        putOfficial("KR", "South Korea", "Seoul", REG_APAC, 37.57, 126.98, 540, true);
        putOfficial("SG", "Singapore", "Singapore", REG_APAC, 1.35, 103.82, 480, true);
        putOfficial("HK", "Hong Kong", "Hong Kong", REG_APAC, 22.32, 114.17, 480, true);
        putOfficial("TW", "Taiwan", "Taipei", REG_APAC, 25.03, 121.57, 480, true);
        putOfficial("IN", "India", "Mumbai", REG_APAC, 19.08, 72.88, 330, true);
        putOfficial("BD", "Bangladesh", "Dhaka", REG_APAC, 23.81, 90.41, 360, false);
        putOfficial("PK", "Pakistan", "Karachi", REG_APAC, 24.86, 67.00, 300, false);
        putOfficial("LK", "Sri Lanka", "Colombo", REG_APAC, 6.93, 79.86, 330, false);
        putOfficial("NP", "Nepal", "Kathmandu", REG_APAC, 27.72, 85.32, 345, false);
        putOfficial("ID", "Indonesia", "Jakarta", REG_APAC, -6.21, 106.85, 420, true);
        putOfficial("MY", "Malaysia", "Kuala Lumpur", REG_APAC, 3.14, 101.69, 480, true);
        putOfficial("TH", "Thailand", "Bangkok", REG_APAC, 13.76, 100.50, 420, true);
        putOfficial("VN", "Vietnam", "Ho Chi Minh City", REG_APAC, 10.82, 106.63, 420, true);
        putOfficial("PH", "Philippines", "Manila", REG_APAC, 14.60, 120.98, 480, true);
        putOfficial("KH", "Cambodia", "Phnom Penh", REG_APAC, 11.56, 104.93, 420, false);
        putOfficial("LA", "Laos", "Vientiane", REG_APAC, 17.97, 102.63, 420, false);
        putOfficial("MM", "Myanmar", "Yangon", REG_APAC, 16.87, 96.20, 390, false);
        putOfficial("BN", "Brunei", "Bandar Seri Begawan", REG_APAC, 4.90, 114.94, 480, false);
        putOfficial("CN", "China", "Shanghai", REG_APAC, 31.23, 121.47, 480, false);
        putOfficial("MO", "Macao", "Macao", REG_APAC, 22.20, 113.54, 480, false);
        putOfficial("MN", "Mongolia", "Ulaanbaatar", REG_APAC, 47.89, 106.91, 480, false);
        putOfficial("KZ", "Kazakhstan", "Almaty", REG_APAC, 43.22, 76.85, 300, false);
        putOfficial("UZ", "Uzbekistan", "Tashkent", REG_APAC, 41.30, 69.24, 300, false);
        putOfficial("KG", "Kyrgyzstan", "Bishkek", REG_APAC, 42.87, 74.57, 360, false);
        putOfficial("TJ", "Tajikistan", "Dushanbe", REG_APAC, 38.56, 68.77, 300, false);
        putOfficial("TM", "Turkmenistan", "Ashgabat", REG_APAC, 37.96, 58.33, 300, false);
        putOfficial("AF", "Afghanistan", "Kabul", REG_APAC, 34.56, 69.21, 270, false);
        putOfficial("AU", "Australia", "Sydney", REG_APAC, -33.87, 151.21, 600, true);
        putOfficial("NZ", "New Zealand", "Auckland", REG_APAC, -36.85, 174.76, 720, true);
        putOfficial("FJ", "Fiji", "Suva", REG_APAC, -18.14, 178.44, 720, false);
        putOfficial("PG", "Papua New Guinea", "Port Moresby", REG_APAC, -9.44, 147.18, 600, false);
        putOfficial("MV", "Maldives", "Male", REG_APAC, 4.18, 73.51, 300, false);
    }

    private static void registerExtendedAmericas() {
        putExtended("AG", "Antigua and Barbuda", "Saint John's", REG_AM, 17.12, -61.85, -240);
        putExtended("AI", "Anguilla", "The Valley", REG_AM, 18.22, -63.06, -240);
        putExtended("AW", "Aruba", "Oranjestad", REG_AM, 12.52, -70.03, -240);
        putExtended("BL", "Saint Barthelemy", "Gustavia", REG_AM, 17.90, -62.85, -240);
        putExtended("BM", "Bermuda", "Hamilton", REG_AM, 32.29, -64.78, -240);
        putExtended("BQ", "Caribbean Netherlands", "Kralendijk", REG_AM, 12.15, -68.27, -240);
        putExtended("CW", "Curacao", "Willemstad", REG_AM, 12.11, -68.93, -240);
        putExtended("DM", "Dominica", "Roseau", REG_AM, 15.30, -61.39, -240);
        putExtended("FK", "Falkland Islands", "Stanley", REG_AM, -51.70, -57.85, -180);
        putExtended("GD", "Grenada", "Saint George's", REG_AM, 12.06, -61.75, -240);
        putExtended("GF", "French Guiana", "Cayenne", REG_AM, 4.92, -52.31, -180);
        putExtended("GL", "Greenland", "Nuuk", REG_AM, 64.18, -51.72, -120);
        putExtended("GP", "Guadeloupe", "Basse-Terre", REG_AM, 16.00, -61.73, -240);
        putExtended("KN", "Saint Kitts and Nevis", "Basseterre", REG_AM, 17.30, -62.72, -240);
        putExtended("KY", "Cayman Islands", "George Town", REG_AM, 19.30, -81.38, -300);
        putExtended("LC", "Saint Lucia", "Castries", REG_AM, 14.01, -60.99, -240);
        putExtended("MF", "Saint Martin", "Marigot", REG_AM, 18.07, -63.08, -240);
        putExtended("MQ", "Martinique", "Fort-de-France", REG_AM, 14.61, -61.06, -240);
        putExtended("MS", "Montserrat", "Brades", REG_AM, 16.79, -62.21, -240);
        putExtended("PM", "Saint Pierre and Miquelon", "Saint-Pierre", REG_AM, 46.78, -56.18, -180);
        putExtended("SX", "Sint Maarten", "Philipsburg", REG_AM, 18.03, -63.05, -240);
        putExtended("TC", "Turks and Caicos Islands", "Cockburn Town", REG_AM, 21.46, -71.14, -300);
        putExtended("VC", "Saint Vincent and Grenadines", "Kingstown", REG_AM, 13.16, -61.22, -240);
        putExtended("VG", "British Virgin Islands", "Road Town", REG_AM, 18.43, -64.62, -240);
        putExtended("VI", "U.S. Virgin Islands", "Charlotte Amalie", REG_AM, 18.34, -64.93, -240);
    }

    private static void registerExtendedEmea() {
        putExtended("AX", "Aland Islands", "Mariehamn", REG_EMEA, 60.10, 19.93, 120);
        putExtended("FO", "Faroe Islands", "Torshavn", REG_EMEA, 62.01, -6.77, 0);
        putExtended("GG", "Guernsey", "Saint Peter Port", REG_EMEA, 49.46, -2.54, 0);
        putExtended("GI", "Gibraltar", "Gibraltar", REG_EMEA, 36.14, -5.35, 60);
        putExtended("IM", "Isle of Man", "Douglas", REG_EMEA, 54.15, -4.48, 0);
        putExtended("JE", "Jersey", "Saint Helier", REG_EMEA, 49.19, -2.11, 0);
        putExtended("SJ", "Svalbard and Jan Mayen", "Longyearbyen", REG_EMEA, 78.22, 15.63, 60);
        putExtended("VA", "Vatican City", "Vatican City", REG_EMEA, 41.90, 12.45, 60);
        putExtended("IR", "Iran", "Tehran", REG_EMEA, 35.69, 51.39, 210);
        putExtended("PS", "Palestine", "Ramallah", REG_EMEA, 31.90, 35.20, 120);
        putExtended("SY", "Syria", "Damascus", REG_EMEA, 33.51, 36.28, 180);
        putExtended("YE", "Yemen", "Sanaa", REG_EMEA, 15.37, 44.19, 180);
        putExtended("BF", "Burkina Faso", "Ouagadougou", REG_EMEA, 12.37, -1.52, 0);
        putExtended("BI", "Burundi", "Gitega", REG_EMEA, -3.43, 29.93, 120);
        putExtended("BJ", "Benin", "Porto-Novo", REG_EMEA, 6.50, 2.63, 60);
        putExtended("CD", "DR Congo", "Kinshasa", REG_EMEA, -4.44, 15.27, 60);
        putExtended("CF", "Central African Republic", "Bangui", REG_EMEA, 4.39, 18.56, 60);
        putExtended("CG", "Republic of the Congo", "Brazzaville", REG_EMEA, -4.27, 15.24, 60);
        putExtended("CV", "Cabo Verde", "Praia", REG_EMEA, 14.93, -23.51, -60);
        putExtended("DJ", "Djibouti", "Djibouti", REG_EMEA, 11.57, 43.15, 180);
        putExtended("EH", "Western Sahara", "Laayoune", REG_EMEA, 27.15, -13.20, 60);
        putExtended("ER", "Eritrea", "Asmara", REG_EMEA, 15.33, 38.93, 180);
        putExtended("GA", "Gabon", "Libreville", REG_EMEA, 0.42, 9.47, 60);
        putExtended("GM", "Gambia", "Banjul", REG_EMEA, 13.45, -16.58, 0);
        putExtended("GN", "Guinea", "Conakry", REG_EMEA, 9.64, -13.58, 0);
        putExtended("GQ", "Equatorial Guinea", "Malabo", REG_EMEA, 3.75, 8.78, 60);
        putExtended("GW", "Guinea-Bissau", "Bissau", REG_EMEA, 11.86, -15.60, 0);
        putExtended("KM", "Comoros", "Moroni", REG_EMEA, -11.70, 43.26, 180);
        putExtended("LR", "Liberia", "Monrovia", REG_EMEA, 6.31, -10.80, 0);
        putExtended("LS", "Lesotho", "Maseru", REG_EMEA, -29.32, 27.48, 120);
        putExtended("ML", "Mali", "Bamako", REG_EMEA, 12.64, -8.00, 0);
        putExtended("MR", "Mauritania", "Nouakchott", REG_EMEA, 18.07, -15.96, 0);
        putExtended("MW", "Malawi", "Lilongwe", REG_EMEA, -13.96, 33.77, 120);
        putExtended("NE", "Niger", "Niamey", REG_EMEA, 13.51, 2.13, 60);
        putExtended("RE", "Reunion", "Saint-Denis", REG_EMEA, -20.88, 55.45, 240);
        putExtended("SC", "Seychelles", "Victoria", REG_EMEA, -4.62, 55.45, 240);
        putExtended("SH", "Saint Helena", "Jamestown", REG_EMEA, -15.93, -5.72, 0);
        putExtended("SL", "Sierra Leone", "Freetown", REG_EMEA, 8.46, -13.23, 0);
        putExtended("SO", "Somalia", "Mogadishu", REG_EMEA, 2.05, 45.32, 180);
        putExtended("SS", "South Sudan", "Juba", REG_EMEA, 4.86, 31.57, 120);
        putExtended("ST", "Sao Tome and Principe", "Sao Tome", REG_EMEA, 0.34, 6.73, 0);
        putExtended("SZ", "Eswatini", "Mbabane", REG_EMEA, -26.31, 31.14, 120);
        putExtended("TD", "Chad", "N'Djamena", REG_EMEA, 12.13, 15.06, 60);
        putExtended("TG", "Togo", "Lome", REG_EMEA, 6.13, 1.22, 0);
        putExtended("YT", "Mayotte", "Mamoudzou", REG_EMEA, -12.78, 45.23, 180);
        putExtended("AQ", "Antarctica", "McMurdo", REG_EMEA, -77.85, 166.67, 720);
        putExtended("BV", "Bouvet Island", "Bouvet", REG_EMEA, -54.42, 3.36, 60);
        putExtended("GS", "South Georgia", "King Edward Point", REG_EMEA, -54.28, -36.50, -120);
        putExtended("TF", "French Southern Territories", "Port-aux-Francais", REG_EMEA, -49.35, 70.22, 300);
    }

    private static void registerExtendedApac() {
        putExtended("BT", "Bhutan", "Thimphu", REG_APAC, 27.47, 89.64, 360);
        putExtended("IO", "British Indian Ocean Terr.", "Diego Garcia", REG_APAC, -7.31, 72.42, 360);
        putExtended("KP", "North Korea", "Pyongyang", REG_APAC, 39.04, 125.76, 540);
        putExtended("TL", "Timor-Leste", "Dili", REG_APAC, -8.56, 125.56, 540);
        putExtended("AS", "American Samoa", "Pago Pago", REG_APAC, -14.28, -170.70, -660);
        putExtended("CC", "Cocos Islands", "West Island", REG_APAC, -12.19, 96.83, 390);
        putExtended("CK", "Cook Islands", "Avarua", REG_APAC, -21.21, -159.78, -600);
        putExtended("CX", "Christmas Island", "Flying Fish Cove", REG_APAC, -10.42, 105.68, 420);
        putExtended("FM", "Micronesia", "Palikir", REG_APAC, 6.92, 158.16, 660);
        putExtended("GU", "Guam", "Hagatna", REG_APAC, 13.48, 144.75, 600);
        putExtended("HM", "Heard & McDonald Islands", "Atlas Cove", REG_APAC, -53.08, 73.50, 300);
        putExtended("KI", "Kiribati", "Tarawa", REG_APAC, 1.33, 172.98, 720);
        putExtended("MH", "Marshall Islands", "Majuro", REG_APAC, 7.09, 171.38, 720);
        putExtended("MP", "Northern Mariana Islands", "Saipan", REG_APAC, 15.18, 145.75, 600);
        putExtended("NC", "New Caledonia", "Noumea", REG_APAC, -22.27, 166.46, 660);
        putExtended("NF", "Norfolk Island", "Kingston", REG_APAC, -29.05, 167.95, 660);
        putExtended("NR", "Nauru", "Yaren", REG_APAC, -0.55, 166.92, 720);
        putExtended("NU", "Niue", "Alofi", REG_APAC, -19.06, -169.92, -660);
        putExtended("PF", "French Polynesia", "Papeete", REG_APAC, -17.55, -149.56, -600);
        putExtended("PN", "Pitcairn Islands", "Adamstown", REG_APAC, -25.07, -130.10, -480);
        putExtended("PW", "Palau", "Ngerulmud", REG_APAC, 7.50, 134.62, 540);
        putExtended("SB", "Solomon Islands", "Honiara", REG_APAC, -9.43, 159.95, 660);
        putExtended("TK", "Tokelau", "Fakaofo", REG_APAC, -9.38, -171.22, 780);
        putExtended("TO", "Tonga", "Nuku'alofa", REG_APAC, -21.14, -175.20, 780);
        putExtended("TV", "Tuvalu", "Funafuti", REG_APAC, -8.52, 179.20, 720);
        putExtended("UM", "U.S. Minor Outlying Islands", "Wake Island", REG_APAC, 19.28, 166.65, 720);
        putExtended("VU", "Vanuatu", "Port Vila", REG_APAC, -17.73, 168.32, 660);
        putExtended("WF", "Wallis and Futuna", "Mata-Utu", REG_APAC, -13.28, -176.17, 720);
        putExtended("WS", "Samoa", "Apia", REG_APAC, -13.83, -171.76, 780);
    }

    public static int getCatalogCountryCount(boolean includeExtended) {
        if (includeExtended) {
            return COUNTRY_MAP.size();
        }
        int count = 0;
        for (ShihabCountryInfo info : COUNTRY_MAP.values()) {
            if (info.official) count++;
        }
        return count;
    }

    public static List<ShihabCountryInfo> getAllCatalogCountries(boolean includeExtended) {
        List<ShihabCountryInfo> out = new ArrayList<ShihabCountryInfo>();
        for (ShihabCountryInfo info : COUNTRY_MAP.values()) {
            if (includeExtended || info.official) {
                out.add(info);
            }
        }
        return out;
    }

    public static ShihabCountryInfo resolveShihabCountry(String code, String fallbackName) {
        String key = code == null ? "" : code.trim().toUpperCase(Locale.US);
        if ("UK".equals(key)) key = "GB";
        ShihabCountryInfo info = COUNTRY_MAP.get(key);
        if (info != null) {
            return info;
        }
        String cleanName = (fallbackName != null && !fallbackName.trim().isEmpty())
                ? fallbackName.trim()
                : (key.isEmpty() ? "Global Gateway" : key);
        return new ShihabCountryInfo(
                key.isEmpty() ? "GL" : key,
                cleanName,
                cleanName + " Hub",
                REG_EMEA,
                20.0,
                0.0,
                0,
                false,
                false
        );
    }

    public static String formatCountryUtcClock(int utcMinutes) {
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        cal.add(Calendar.MINUTE, utcMinutes);
        int hh = cal.get(Calendar.HOUR_OF_DAY);
        int mm = cal.get(Calendar.MINUTE);
        String sign = utcMinutes >= 0 ? "+" : "-";
        int abs = Math.abs(utcMinutes);
        return String.format(Locale.US, "%02d:%02d (UTC%s%02d:%02d)",
                hh, mm, sign, abs / 60, abs % 60);
    }

    public static List<ShihabCountryHub> buildShihabCountryHubs(List<ShihabRelayNode> nodes) {
        return buildShihabCountryHubs(nodes, false, false, false);
    }

    public static List<ShihabCountryHub> buildShihabCountryHubs(
            List<ShihabRelayNode> nodes,
            boolean includeExtended,
            boolean streamingOnly,
            boolean includeZeroRelayCatalog) {

        Map<String, ShihabCountryHub> byCc = new HashMap<String, ShihabCountryHub>();

        if (includeZeroRelayCatalog) {
            for (ShihabCountryInfo meta : COUNTRY_MAP.values()) {
                if (!includeExtended && !meta.official) continue;
                if (streamingOnly && !meta.hasStreaming) continue;
                ShihabCountryHub hub = new ShihabCountryHub();
                hub.countryShort = meta.code;
                hub.countryLong = meta.name;
                hub.cityName = meta.city;
                hub.regionGroup = meta.region;
                hub.bestPingMs = 0;
                hub.maxSpeedMbps = 0.0;
                hub.lat = meta.lat;
                hub.lon = meta.lon;
                hub.utcMinutes = meta.utcMinutes;
                hub.hasStreaming = meta.hasStreaming;
                hub.official = meta.official;
                byCc.put(meta.code, hub);
            }
        }

        if (nodes != null) {
            for (ShihabRelayNode n : nodes) {
                if (n.countryShort == null || n.countryShort.isEmpty()) continue;
                ShihabCountryInfo meta = resolveShihabCountry(n.countryShort, n.countryLong);
                if (!includeExtended && !meta.official) continue;
                if (streamingOnly && !meta.hasStreaming && !n.streamingReady) continue;

                ShihabCountryHub hub = byCc.get(meta.code);
                if (hub == null) {
                    hub = new ShihabCountryHub();
                    hub.countryShort = meta.code;
                    hub.countryLong = meta.name;
                    hub.cityName = meta.city;
                    hub.regionGroup = meta.region;
                    hub.bestPingMs = n.pingMs > 0 ? n.pingMs : 60;
                    hub.maxSpeedMbps = n.speedMbps;
                    hub.lat = meta.lat;
                    hub.lon = meta.lon;
                    hub.utcMinutes = meta.utcMinutes;
                    hub.hasStreaming = meta.hasStreaming || n.streamingReady;
                    hub.official = meta.official;
                    byCc.put(meta.code, hub);
                }
                if ("OPEN_PROXY".equals(n.sourceType) || "PRIVATE_PROXY".equals(n.sourceType)) {
                    hub.proxyCount++;
                } else {
                    hub.ovpnCount++;
                }
                if (n.streamingReady) {
                    hub.hasStreaming = true;
                }
                if (n.pingMs > 0 && (hub.bestPingMs <= 0 || n.pingMs < hub.bestPingMs)) {
                    hub.bestPingMs = n.pingMs;
                }
                if (n.speedMbps > hub.maxSpeedMbps) {
                    hub.maxSpeedMbps = n.speedMbps;
                }
            }
        }

        List<ShihabCountryHub> list = new ArrayList<ShihabCountryHub>(byCc.values());
        Collections.sort(list, new Comparator<ShihabCountryHub>() {
            @Override
            public int compare(ShihabCountryHub a, ShihabCountryHub b) {
                if ("US".equals(a.countryShort) && !"US".equals(b.countryShort)) return -1;
                if ("US".equals(b.countryShort) && !"US".equals(a.countryShort)) return 1;
                boolean aLive = a.totalCount() > 0;
                boolean bLive = b.totalCount() > 0;
                if (aLive != bLive) return aLive ? -1 : 1;
                if (aLive) {
                    int cntCmp = Integer.compare(b.totalCount(), a.totalCount());
                    if (cntCmp != 0) return cntCmp;
                    return Integer.compare(a.bestPingMs, b.bestPingMs);
                }
                if (a.official != b.official) return a.official ? -1 : 1;
                return a.countryLong.compareToIgnoreCase(b.countryLong);
            }
        });
        return list;
    }

    public static final class ShihabPreferencesStore {
        private static final String PREF_NAME = "shihab_shield_prefs_v120";
        private static final int MAX_GEO_CACHE_ENTRIES = 200;
        private static final int MAX_LOG_LINES = 120;
        private final SharedPreferences prefs;

        public ShihabPreferencesStore(Context ctx) {
            this.prefs = ctx.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        }

        public String getSelectedCountry() {
            return prefs.getString("selected_country", "US");
        }

        public void setSelectedCountry(String cc) {
            prefs.edit().putString("selected_country", cc == null ? "US" : cc).apply();
        }

        public String getDnsProvider() {
            return prefs.getString("dns_provider", "Cloudflare (1.1.1.1)");
        }

        public void setDnsProvider(String dns) {
            prefs.edit().putString("dns_provider", dns).apply();
        }

        public boolean isDynamicRotationEnabled() {
            return prefs.getBoolean("dynamic_rotation", true);
        }

        public void setDynamicRotationEnabled(boolean enabled) {
            prefs.edit().putBoolean("dynamic_rotation", enabled).apply();
        }

        public boolean isProxyAttachmentEnabled() {
            return prefs.getBoolean("attach_http_proxy", true);
        }

        public void setProxyAttachmentEnabled(boolean enabled) {
            prefs.edit().putBoolean("attach_http_proxy", enabled).apply();
        }

        public String getBypassPackagesCsv() {
            return prefs.getString("bypass_packages", "");
        }

        public void setBypassPackagesCsv(String csv) {
            prefs.edit().putString("bypass_packages", csv == null ? "" : csv.trim()).apply();
        }

        public String getThemeMode() {
            String mode = prefs.getString("theme_mode", "dark");
            return "light".equalsIgnoreCase(mode) ? "light" : "dark";
        }

        public void setThemeMode(String mode) {
            String clean = "light".equalsIgnoreCase(mode) ? "light" : "dark";
            prefs.edit().putString("theme_mode", clean).apply();
        }

        public boolean isLightTheme() {
            return "light".equals(getThemeMode());
        }

        public boolean isShowExtendedCatalog() {
            return prefs.getBoolean("show_extended_catalog", false);
        }

        public void setShowExtendedCatalog(boolean show) {
            prefs.edit().putBoolean("show_extended_catalog", show).apply();
        }

        public boolean isStreamingOnly() {
            return prefs.getBoolean("streaming_only", false);
        }

        public void setStreamingOnly(boolean only) {
            prefs.edit().putBoolean("streaming_only", only).apply();
        }

        public String getVerifiedGeoByIpJson() {
            return prefs.getString("verified_geo_by_ip_json", "{}");
        }

        public void setVerifiedGeoByIpJson(String json) {
            prefs.edit().putString("verified_geo_by_ip_json", json == null ? "{}" : json).apply();
        }

        public Map<String, String> getVerifiedGeoByIp() {
            Map<String, String> out = new LinkedHashMap<String, String>();
            String raw = getVerifiedGeoByIpJson();
            try {
                JSONObject obj = new JSONObject(raw);
                Iterator<String> keys = obj.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    String v = obj.optString(k, "").trim().toUpperCase(Locale.US);
                    if (!k.trim().isEmpty() && v.length() == 2) {
                        out.put(k.trim(), v);
                    }
                }
            } catch (Exception ignored) {}
            return out;
        }

        public void recordVerifiedGeoForIp(String hostOrIp, String verifiedCountryCode) {
            if (hostOrIp == null || verifiedCountryCode == null) return;
            String key = hostOrIp.trim();
            String cc = verifiedCountryCode.trim().toUpperCase(Locale.US);
            if (key.isEmpty() || cc.length() != 2 || "--".equals(cc)) return;

            Map<String, String> map = getVerifiedGeoByIp();
            map.remove(key);
            map.put(key, cc);
            while (map.size() > MAX_GEO_CACHE_ENTRIES) {
                Iterator<String> it = map.keySet().iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                } else {
                    break;
                }
            }
            JSONObject obj = new JSONObject();
            try {
                for (Map.Entry<String, String> e : map.entrySet()) {
                    obj.put(e.getKey(), e.getValue());
                }
            } catch (Exception ignored) {}
            setVerifiedGeoByIpJson(obj.toString());
        }

        public Set<String> getRecentHosts() {
            String raw = prefs.getString("recent_hosts", "");
            Set<String> out = new LinkedHashSet<String>();
            if (raw != null && !raw.isEmpty()) {
                for (String p : raw.split(",")) {
                    if (!p.trim().isEmpty()) out.add(p.trim());
                }
            }
            return out;
        }

        public void recordRecentHost(String host) {
            if (host == null || host.isEmpty()) return;
            List<String> list = new ArrayList<String>(getRecentHosts());
            list.remove(host);
            list.add(host);
            while (list.size() > 16) list.remove(0);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(list.get(i));
            }
            prefs.edit().putString("recent_hosts", sb.toString()).apply();
        }

        public List<ShihabRelayNode> getPrivateRelays() {
            List<ShihabRelayNode> out = new ArrayList<ShihabRelayNode>();
            String raw = prefs.getString("private_relays_json", "[]");
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    out.add(ShihabRelayNode.fromJson(arr.getJSONObject(i)));
                }
            } catch (Exception ignored) {}
            return out;
        }

        public void savePrivateRelays(List<ShihabRelayNode> list) {
            JSONArray arr = new JSONArray();
            for (ShihabRelayNode n : list) {
                arr.put(n.toJson());
            }
            prefs.edit().putString("private_relays_json", arr.toString()).apply();
        }

        public void appendLog(String category, String message) {
            String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
            String line = "[" + ts + "] [" + category + "] " + message;
            String existing = prefs.getString("activity_logs", "");
            String combined = existing.isEmpty() ? line : (existing + "\n" + line);
            String[] lines = combined.split("\n");
            if (lines.length > MAX_LOG_LINES) {
                StringBuilder sb = new StringBuilder();
                for (int i = lines.length - MAX_LOG_LINES; i < lines.length; i++) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append(lines[i]);
                }
                combined = sb.toString();
            }
            prefs.edit().putString("activity_logs", combined).apply();
        }

        public String getLogsText() {
            return prefs.getString("activity_logs", "[SYSTEM] MASTER VPN PRO Android v" + APP_VERSION + " initialized.");
        }

        public void clearLogs() {
            prefs.edit().putString("activity_logs", "").apply();
        }
    }
}
