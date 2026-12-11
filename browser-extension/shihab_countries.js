// MASTER VPN PRO — Full 250-ISO Country Catalog, Real IANA Timezones & Procedural SVG Flags
// Engineered by Mehedi Hasan Shihab (sshihabb007)
// 100% Original Procedural SVG Flag Engine (zero copied assets, zero external image requests)

(function (rootScope) {
  // Compact tuple helper: [name, city, region, lat, lon, tz, utcOffset, hasStreaming, official]
  const RAW_OFFICIAL_147 = {
    // ===== AMERICAS (33) =====
    US: ["United States", "Ashburn / New York", "Americas", 38.90, -77.04, "America/New_York", -5.0, true],
    CA: ["Canada", "Toronto", "Americas", 43.65, -79.38, "America/Toronto", -5.0, true],
    MX: ["Mexico", "Mexico City", "Americas", 19.43, -99.13, "America/Mexico_City", -6.0, true],
    BR: ["Brazil", "Sao Paulo", "Americas", -23.55, -46.63, "America/Sao_Paulo", -3.0, true],
    AR: ["Argentina", "Buenos Aires", "Americas", -34.60, -58.38, "America/Argentina/Buenos_Aires", -3.0, true],
    CL: ["Chile", "Santiago", "Americas", -33.45, -70.66, "America/Santiago", -3.0, true],
    CO: ["Colombia", "Bogota", "Americas", 4.71, -74.07, "America/Bogota", -5.0, true],
    PE: ["Peru", "Lima", "Americas", -12.05, -77.04, "America/Lima", -5.0, false],
    EC: ["Ecuador", "Quito", "Americas", -0.18, -78.47, "America/Guayaquil", -5.0, false],
    UY: ["Uruguay", "Montevideo", "Americas", -34.90, -56.16, "America/Montevideo", -3.0, false],
    PY: ["Paraguay", "Asuncion", "Americas", -25.26, -57.58, "America/Asuncion", -4.0, false],
    BO: ["Bolivia", "La Paz", "Americas", -16.49, -68.12, "America/La_Paz", -4.0, false],
    VE: ["Venezuela", "Caracas", "Americas", 10.48, -66.90, "America/Caracas", -4.0, false],
    PA: ["Panama", "Panama City", "Americas", 8.98, -79.52, "America/Panama", -5.0, false],
    CR: ["Costa Rica", "San Jose", "Americas", 9.93, -84.09, "America/Costa_Rica", -6.0, false],
    GT: ["Guatemala", "Guatemala City", "Americas", 14.63, -90.51, "America/Guatemala", -6.0, false],
    HN: ["Honduras", "Tegucigalpa", "Americas", 14.07, -87.19, "America/Tegucigalpa", -6.0, false],
    SV: ["El Salvador", "San Salvador", "Americas", 13.69, -89.22, "America/El_Salvador", -6.0, false],
    NI: ["Nicaragua", "Managua", "Americas", 12.11, -86.24, "America/Managua", -6.0, false],
    DO: ["Dominican Republic", "Santo Domingo", "Americas", 18.49, -69.93, "America/Santo_Domingo", -4.0, false],
    PR: ["Puerto Rico", "San Juan", "Americas", 18.47, -66.11, "America/Puerto_Rico", -4.0, false],
    JM: ["Jamaica", "Kingston", "Americas", 18.02, -76.81, "America/Jamaica", -5.0, false],
    TT: ["Trinidad and Tobago", "Port of Spain", "Americas", 10.66, -61.51, "America/Port_of_Spain", -4.0, false],
    BS: ["Bahamas", "Nassau", "Americas", 25.04, -77.35, "America/Nassau", -5.0, false],
    BB: ["Barbados", "Bridgetown", "Americas", 13.10, -59.61, "America/Barbados", -4.0, false],
    BZ: ["Belize", "Belize City", "Americas", 17.50, -88.20, "America/Belize", -6.0, false],
    GY: ["Guyana", "Georgetown", "Americas", 6.80, -58.16, "America/Guyana", -4.0, false],
    SR: ["Suriname", "Paramaribo", "Americas", 5.85, -55.20, "America/Paramaribo", -3.0, false],
    KY: ["Cayman Islands", "George Town", "Americas", 19.30, -81.38, "America/Cayman", -5.0, false],
    BM: ["Bermuda", "Hamilton", "Americas", 32.29, -64.78, "Atlantic/Bermuda", -4.0, false],
    CW: ["Curacao", "Willemstad", "Americas", 12.12, -68.93, "America/Curacao", -4.0, false],
    AW: ["Aruba", "Oranjestad", "Americas", 12.52, -70.04, "America/Aruba", -4.0, false],
    HT: ["Haiti", "Port-au-Prince", "Americas", 18.59, -72.31, "America/Port-au-Prince", -5.0, false],

    // ===== EMEA (76) =====
    GB: ["United Kingdom", "London", "EMEA", 51.51, -0.13, "Europe/London", 0.0, true],
    DE: ["Germany", "Frankfurt", "EMEA", 50.11, 8.68, "Europe/Berlin", 1.0, true],
    FR: ["France", "Paris", "EMEA", 48.86, 2.35, "Europe/Paris", 1.0, true],
    NL: ["Netherlands", "Amsterdam", "EMEA", 52.37, 4.90, "Europe/Amsterdam", 1.0, true],
    CH: ["Switzerland", "Zurich", "EMEA", 47.37, 8.54, "Europe/Zurich", 1.0, true],
    SE: ["Sweden", "Stockholm", "EMEA", 59.33, 18.07, "Europe/Stockholm", 1.0, true],
    NO: ["Norway", "Oslo", "EMEA", 59.91, 10.75, "Europe/Oslo", 1.0, true],
    DK: ["Denmark", "Copenhagen", "EMEA", 55.68, 12.57, "Europe/Copenhagen", 1.0, true],
    FI: ["Finland", "Helsinki", "EMEA", 60.17, 24.94, "Europe/Helsinki", 2.0, true],
    IS: ["Iceland", "Reykjavik", "EMEA", 64.15, -21.94, "Atlantic/Reykjavik", 0.0, false],
    IE: ["Ireland", "Dublin", "EMEA", 53.35, -6.26, "Europe/Dublin", 0.0, true],
    ES: ["Spain", "Madrid", "EMEA", 40.42, -3.70, "Europe/Madrid", 1.0, true],
    PT: ["Portugal", "Lisbon", "EMEA", 38.72, -9.14, "Europe/Lisbon", 0.0, true],
    IT: ["Italy", "Milan", "EMEA", 45.46, 9.19, "Europe/Rome", 1.0, true],
    AT: ["Austria", "Vienna", "EMEA", 48.21, 16.37, "Europe/Vienna", 1.0, true],
    BE: ["Belgium", "Brussels", "EMEA", 50.85, 4.35, "Europe/Brussels", 1.0, true],
    LU: ["Luxembourg", "Luxembourg City", "EMEA", 49.61, 6.13, "Europe/Luxembourg", 1.0, false],
    PL: ["Poland", "Warsaw", "EMEA", 52.23, 21.01, "Europe/Warsaw", 1.0, true],
    CZ: ["Czech Republic", "Prague", "EMEA", 50.08, 14.44, "Europe/Prague", 1.0, true],
    SK: ["Slovakia", "Bratislava", "EMEA", 48.15, 17.11, "Europe/Bratislava", 1.0, false],
    HU: ["Hungary", "Budapest", "EMEA", 47.50, 19.04, "Europe/Budapest", 1.0, false],
    RO: ["Romania", "Bucharest", "EMEA", 44.43, 26.10, "Europe/Bucharest", 2.0, true],
    BG: ["Bulgaria", "Sofia", "EMEA", 42.70, 23.32, "Europe/Sofia", 2.0, false],
    GR: ["Greece", "Athens", "EMEA", 37.98, 23.73, "Europe/Athens", 2.0, false],
    UA: ["Ukraine", "Kyiv", "EMEA", 50.45, 30.52, "Europe/Kyiv", 2.0, false],
    EE: ["Estonia", "Tallinn", "EMEA", 59.44, 24.75, "Europe/Tallinn", 2.0, false],
    LV: ["Latvia", "Riga", "EMEA", 56.95, 24.11, "Europe/Riga", 2.0, false],
    LT: ["Lithuania", "Vilnius", "EMEA", 54.69, 25.28, "Europe/Vilnius", 2.0, false],
    RS: ["Serbia", "Belgrade", "EMEA", 44.79, 20.45, "Europe/Belgrade", 1.0, false],
    HR: ["Croatia", "Zagreb", "EMEA", 45.81, 15.98, "Europe/Zagreb", 1.0, false],
    SI: ["Slovenia", "Ljubljana", "EMEA", 46.06, 14.51, "Europe/Ljubljana", 1.0, false],
    BA: ["Bosnia and Herzegovina", "Sarajevo", "EMEA", 43.86, 18.41, "Europe/Sarajevo", 1.0, false],
    ME: ["Montenegro", "Podgorica", "EMEA", 42.44, 19.26, "Europe/Podgorica", 1.0, false],
    MK: ["North Macedonia", "Skopje", "EMEA", 42.00, 21.43, "Europe/Skopje", 1.0, false],
    AL: ["Albania", "Tirana", "EMEA", 41.33, 19.82, "Europe/Tirane", 1.0, false],
    XK: ["Kosovo", "Pristina", "EMEA", 42.66, 21.17, "Europe/Belgrade", 1.0, false],
    MD: ["Moldova", "Chisinau", "EMEA", 47.01, 28.86, "Europe/Chisinau", 2.0, false],
    BY: ["Belarus", "Minsk", "EMEA", 53.90, 27.57, "Europe/Minsk", 3.0, false],
    CY: ["Cyprus", "Nicosia", "EMEA", 35.19, 33.38, "Asia/Nicosia", 2.0, false],
    MT: ["Malta", "Valletta", "EMEA", 35.90, 14.51, "Europe/Malta", 1.0, false],
    MC: ["Monaco", "Monaco", "EMEA", 43.74, 7.42, "Europe/Monaco", 1.0, false],
    AD: ["Andorra", "Andorra la Vella", "EMEA", 42.51, 1.52, "Europe/Andorra", 1.0, false],
    LI: ["Liechtenstein", "Vaduz", "EMEA", 47.14, 9.52, "Europe/Vaduz", 1.0, false],
    GI: ["Gibraltar", "Gibraltar", "EMEA", 36.14, -5.35, "Europe/Gibraltar", 1.0, false],
    IM: ["Isle of Man", "Douglas", "EMEA", 54.15, -4.48, "Europe/Isle_of_Man", 0.0, false],
    JE: ["Jersey", "Saint Helier", "EMEA", 49.19, -2.11, "Europe/Jersey", 0.0, false],
    GG: ["Guernsey", "Saint Peter Port", "EMEA", 49.46, -2.54, "Europe/Guernsey", 0.0, false],
    TR: ["Turkey", "Istanbul", "EMEA", 41.01, 28.98, "Europe/Istanbul", 3.0, true],
    RU: ["Russia", "Moscow", "EMEA", 55.76, 37.62, "Europe/Moscow", 3.0, false],
    GE: ["Georgia", "Tbilisi", "EMEA", 41.72, 44.83, "Asia/Tbilisi", 4.0, false],
    AM: ["Armenia", "Yerevan", "EMEA", 40.18, 44.51, "Asia/Yerevan", 4.0, false],
    AZ: ["Azerbaijan", "Baku", "EMEA", 40.41, 49.87, "Asia/Baku", 4.0, false],
    IL: ["Israel", "Tel Aviv", "EMEA", 32.09, 34.78, "Asia/Jerusalem", 2.0, true],
    AE: ["United Arab Emirates", "Dubai", "EMEA", 25.20, 55.27, "Asia/Dubai", 4.0, true],
    SA: ["Saudi Arabia", "Riyadh", "EMEA", 24.71, 46.68, "Asia/Riyadh", 3.0, false],
    QA: ["Qatar", "Doha", "EMEA", 25.29, 51.53, "Asia/Qatar", 3.0, false],
    KW: ["Kuwait", "Kuwait City", "EMEA", 29.38, 47.98, "Asia/Kuwait", 3.0, false],
    BH: ["Bahrain", "Manama", "EMEA", 26.23, 50.59, "Asia/Bahrain", 3.0, false],
    OM: ["Oman", "Muscat", "EMEA", 23.59, 58.41, "Asia/Muscat", 4.0, false],
    JO: ["Jordan", "Amman", "EMEA", 31.95, 35.93, "Asia/Amman", 3.0, false],
    LB: ["Lebanon", "Beirut", "EMEA", 33.89, 35.50, "Asia/Beirut", 2.0, false],
    IQ: ["Iraq", "Baghdad", "EMEA", 33.31, 44.37, "Asia/Baghdad", 3.0, false],
    ZA: ["South Africa", "Johannesburg", "EMEA", -26.20, 28.05, "Africa/Johannesburg", 2.0, true],
    EG: ["Egypt", "Cairo", "EMEA", 30.04, 31.24, "Africa/Cairo", 2.0, false],
    MA: ["Morocco", "Casablanca", "EMEA", 33.57, -7.59, "Africa/Casablanca", 1.0, false],
    TN: ["Tunisia", "Tunis", "EMEA", 36.81, 10.18, "Africa/Tunis", 1.0, false],
    DZ: ["Algeria", "Algiers", "EMEA", 36.75, 3.06, "Africa/Algiers", 1.0, false],
    NG: ["Nigeria", "Lagos", "EMEA", 6.52, 3.38, "Africa/Lagos", 1.0, false],
    KE: ["Kenya", "Nairobi", "EMEA", -1.29, 36.82, "Africa/Nairobi", 3.0, false],
    GH: ["Ghana", "Accra", "EMEA", 5.60, -0.19, "Africa/Accra", 0.0, false],
    TZ: ["Tanzania", "Dar es Salaam", "EMEA", -6.79, 39.21, "Africa/Dar_es_Salaam", 3.0, false],
    UG: ["Uganda", "Kampala", "EMEA", 0.35, 32.58, "Africa/Kampala", 3.0, false],
    ET: ["Ethiopia", "Addis Ababa", "EMEA", 9.03, 38.74, "Africa/Addis_Ababa", 3.0, false],
    SN: ["Senegal", "Dakar", "EMEA", 14.72, -17.47, "Africa/Dakar", 0.0, false],
    CI: ["Cote d'Ivoire", "Abidjan", "EMEA", 5.36, -4.01, "Africa/Abidjan", 0.0, false],
    MU: ["Mauritius", "Port Louis", "EMEA", -20.16, 57.50, "Indian/Mauritius", 4.0, false],

    // ===== ASIA & OCEANIA (38) =====
    JP: ["Japan", "Tokyo", "Asia & Oceania", 35.68, 139.69, "Asia/Tokyo", 9.0, true],
    KR: ["South Korea", "Seoul", "Asia & Oceania", 37.57, 126.98, "Asia/Seoul", 9.0, true],
    SG: ["Singapore", "Singapore", "Asia & Oceania", 1.35, 103.82, "Asia/Singapore", 8.0, true],
    HK: ["Hong Kong", "Hong Kong", "Asia & Oceania", 22.32, 114.17, "Asia/Hong_Kong", 8.0, true],
    TW: ["Taiwan", "Taipei", "Asia & Oceania", 25.03, 121.57, "Asia/Taipei", 8.0, true],
    CN: ["China", "Shanghai", "Asia & Oceania", 31.23, 121.47, "Asia/Shanghai", 8.0, false],
    MO: ["Macau", "Macau", "Asia & Oceania", 22.20, 113.54, "Asia/Macau", 8.0, false],
    IN: ["India", "Mumbai", "Asia & Oceania", 19.08, 72.88, "Asia/Kolkata", 5.5, true],
    BD: ["Bangladesh", "Dhaka", "Asia & Oceania", 23.81, 90.41, "Asia/Dhaka", 6.0, false],
    PK: ["Pakistan", "Karachi", "Asia & Oceania", 24.86, 67.00, "Asia/Karachi", 5.0, false],
    LK: ["Sri Lanka", "Colombo", "Asia & Oceania", 6.93, 79.86, "Asia/Colombo", 5.5, false],
    NP: ["Nepal", "Kathmandu", "Asia & Oceania", 27.72, 85.32, "Asia/Kathmandu", 5.75, false],
    ID: ["Indonesia", "Jakarta", "Asia & Oceania", -6.21, 106.85, "Asia/Jakarta", 7.0, true],
    MY: ["Malaysia", "Kuala Lumpur", "Asia & Oceania", 3.14, 101.69, "Asia/Kuala_Lumpur", 8.0, true],
    TH: ["Thailand", "Bangkok", "Asia & Oceania", 13.76, 100.50, "Asia/Bangkok", 7.0, true],
    VN: ["Vietnam", "Ho Chi Minh City", "Asia & Oceania", 10.82, 106.63, "Asia/Ho_Chi_Minh", 7.0, false],
    PH: ["Philippines", "Manila", "Asia & Oceania", 14.60, 120.98, "Asia/Manila", 8.0, true],
    KH: ["Cambodia", "Phnom Penh", "Asia & Oceania", 11.56, 104.93, "Asia/Phnom_Penh", 7.0, false],
    LA: ["Laos", "Vientiane", "Asia & Oceania", 17.97, 102.63, "Asia/Vientiane", 7.0, false],
    MM: ["Myanmar", "Yangon", "Asia & Oceania", 16.87, 96.20, "Asia/Yangon", 6.5, false],
    BN: ["Brunei", "Bandar Seri Begawan", "Asia & Oceania", 4.90, 114.94, "Asia/Brunei", 8.0, false],
    KZ: ["Kazakhstan", "Almaty", "Asia & Oceania", 43.22, 76.85, "Asia/Almaty", 5.0, false],
    UZ: ["Uzbekistan", "Tashkent", "Asia & Oceania", 41.30, 69.24, "Asia/Tashkent", 5.0, false],
    KG: ["Kyrgyzstan", "Bishkek", "Asia & Oceania", 42.87, 74.57, "Asia/Bishkek", 6.0, false],
    MN: ["Mongolia", "Ulaanbaatar", "Asia & Oceania", 47.89, 106.91, "Asia/Ulaanbaatar", 8.0, false],
    MV: ["Maldives", "Male", "Asia & Oceania", 4.18, 73.51, "Indian/Maldives", 5.0, false],
    BT: ["Bhutan", "Thimphu", "Asia & Oceania", 27.47, 89.64, "Asia/Thimphu", 6.0, false],
    AU: ["Australia", "Sydney", "Asia & Oceania", -33.87, 151.21, "Australia/Sydney", 10.0, true],
    NZ: ["New Zealand", "Auckland", "Asia & Oceania", -36.85, 174.76, "Pacific/Auckland", 12.0, true],
    FJ: ["Fiji", "Suva", "Asia & Oceania", -18.14, 178.44, "Pacific/Fiji", 12.0, false],
    PG: ["Papua New Guinea", "Port Moresby", "Asia & Oceania", -9.44, 147.18, "Pacific/Port_Moresby", 10.0, false],
    GU: ["Guam", "Hagatna", "Asia & Oceania", 13.48, 144.75, "Pacific/Guam", 10.0, false],
    NC: ["New Caledonia", "Noumea", "Asia & Oceania", -22.27, 166.46, "Pacific/Noumea", 11.0, false],
    PF: ["French Polynesia", "Papeete", "Asia & Oceania", -17.55, -149.56, "Pacific/Tahiti", -10.0, false],
    WS: ["Samoa", "Apia", "Asia & Oceania", -13.83, -171.76, "Pacific/Apia", 13.0, false],
    TO: ["Tonga", "Nuku'alofa", "Asia & Oceania", -21.14, -175.20, "Pacific/Tongatapu", 13.0, false],
    VU: ["Vanuatu", "Port Vila", "Asia & Oceania", -17.73, 168.32, "Pacific/Efate", 11.0, false],
    SB: ["Solomon Islands", "Honiara", "Asia & Oceania", -9.43, 159.96, "Pacific/Guadalcanal", 11.0, false]
  };

  const RAW_EXTENDED_103 = {
    // ===== AMERICAS EXTENDED (22) =====
    AG: ["Antigua and Barbuda", "Saint John's", "Americas", 17.13, -61.85, "America/Antigua", -4.0, false],
    AI: ["Anguilla", "The Valley", "Americas", 18.22, -63.06, "America/Anguilla", -4.0, false],
    BL: ["Saint Barthelemy", "Gustavia", "Americas", 17.90, -62.85, "America/St_Barthelemy", -4.0, false],
    BQ: ["Caribbean Netherlands", "Kralendijk", "Americas", 12.15, -68.27, "America/Kralendijk", -4.0, false],
    CU: ["Cuba", "Havana", "Americas", 23.11, -82.37, "America/Havana", -5.0, false],
    DM: ["Dominica", "Roseau", "Americas", 15.30, -61.39, "America/Dominica", -4.0, false],
    FK: ["Falkland Islands", "Stanley", "Americas", -51.70, -57.85, "Atlantic/Stanley", -3.0, false],
    GD: ["Grenada", "Saint George's", "Americas", 12.06, -61.75, "America/Grenada", -4.0, false],
    GF: ["French Guiana", "Cayenne", "Americas", 4.92, -52.31, "America/Cayenne", -3.0, false],
    GL: ["Greenland", "Nuuk", "Americas", 64.18, -51.72, "America/Nuuk", -2.0, false],
    GP: ["Guadeloupe", "Basse-Terre", "Americas", 16.00, -61.73, "America/Guadeloupe", -4.0, false],
    KN: ["Saint Kitts and Nevis", "Basseterre", "Americas", 17.30, -62.72, "America/St_Kitts", -4.0, false],
    LC: ["Saint Lucia", "Castries", "Americas", 14.01, -60.99, "America/St_Lucia", -4.0, false],
    MF: ["Saint Martin", "Marigot", "Americas", 18.07, -63.08, "America/Marigot", -4.0, false],
    MQ: ["Martinique", "Fort-de-France", "Americas", 14.62, -61.06, "America/Martinique", -4.0, false],
    MS: ["Montserrat", "Brades", "Americas", 16.79, -62.21, "America/Montserrat", -4.0, false],
    PM: ["Saint Pierre and Miquelon", "Saint-Pierre", "Americas", 46.78, -56.18, "America/Miquelon", -3.0, false],
    SX: ["Sint Maarten", "Philipsburg", "Americas", 18.03, -63.05, "America/Lower_Princes", -4.0, false],
    TC: ["Turks and Caicos Islands", "Cockburn Town", "Americas", 21.46, -71.14, "America/Grand_Turk", -5.0, false],
    VC: ["Saint Vincent and the Grenadines", "Kingstown", "Americas", 13.16, -61.23, "America/St_Vincent", -4.0, false],
    VG: ["British Virgin Islands", "Road Town", "Americas", 18.43, -64.62, "America/Tortola", -4.0, false],
    VI: ["U.S. Virgin Islands", "Charlotte Amalie", "Americas", 18.34, -64.93, "America/St_Thomas", -4.0, false],

    // ===== EMEA EXTENDED (54) =====
    AO: ["Angola", "Luanda", "EMEA", -8.84, 13.23, "Africa/Luanda", 1.0, false],
    AX: ["Aland Islands", "Mariehamn", "EMEA", 60.10, 19.93, "Europe/Mariehamn", 2.0, false],
    BF: ["Burkina Faso", "Ouagadougou", "EMEA", 12.37, -1.52, "Africa/Ouagadougou", 0.0, false],
    BI: ["Burundi", "Gitega", "EMEA", -3.43, 29.93, "Africa/Bujumbura", 2.0, false],
    BJ: ["Benin", "Porto-Novo", "EMEA", 6.50, 2.63, "Africa/Porto-Novo", 1.0, false],
    BV: ["Bouvet Island", "Bouvet Relay", "EMEA", -54.42, 3.36, "UTC", 0.0, false],
    BW: ["Botswana", "Gaborone", "EMEA", -24.63, 25.91, "Africa/Gaborone", 2.0, false],
    CD: ["DR Congo", "Kinshasa", "EMEA", -4.32, 15.31, "Africa/Kinshasa", 1.0, false],
    CF: ["Central African Republic", "Bangui", "EMEA", 4.39, 18.56, "Africa/Bangui", 1.0, false],
    CG: ["Republic of the Congo", "Brazzaville", "EMEA", -4.27, 15.24, "Africa/Brazzaville", 1.0, false],
    CM: ["Cameroon", "Douala", "EMEA", 4.05, 9.77, "Africa/Douala", 1.0, false],
    CV: ["Cabo Verde", "Praia", "EMEA", 14.93, -23.51, "Atlantic/Cape_Verde", -1.0, false],
    DJ: ["Djibouti", "Djibouti City", "EMEA", 11.59, 43.15, "Africa/Djibouti", 3.0, false],
    EH: ["Western Sahara", "El Aaiun", "EMEA", 27.15, -13.20, "Africa/El_Aaiun", 1.0, false],
    ER: ["Eritrea", "Asmara", "EMEA", 15.33, 38.93, "Africa/Asmara", 3.0, false],
    FO: ["Faroe Islands", "Torshavn", "EMEA", 62.01, -6.77, "Atlantic/Faroe", 0.0, false],
    GA: ["Gabon", "Libreville", "EMEA", 0.42, 9.47, "Africa/Libreville", 1.0, false],
    GM: ["Gambia", "Banjul", "EMEA", 13.45, -16.58, "Africa/Banjul", 0.0, false],
    GN: ["Guinea", "Conakry", "EMEA", 9.64, -13.58, "Africa/Conakry", 0.0, false],
    GQ: ["Equatorial Guinea", "Malabo", "EMEA", 3.75, 8.78, "Africa/Malabo", 1.0, false],
    GW: ["Guinea-Bissau", "Bissau", "EMEA", 11.86, -15.60, "Africa/Bissau", 0.0, false],
    IR: ["Iran", "Tehran", "EMEA", 35.69, 51.39, "Asia/Tehran", 3.5, false],
    KM: ["Comoros", "Moroni", "EMEA", -11.70, 43.26, "Indian/Comoro", 3.0, false],
    LR: ["Liberia", "Monrovia", "EMEA", 6.30, -10.80, "Africa/Monrovia", 0.0, false],
    LS: ["Lesotho", "Maseru", "EMEA", -29.32, 27.48, "Africa/Maseru", 2.0, false],
    LY: ["Libya", "Tripoli", "EMEA", 32.89, 13.19, "Africa/Tripoli", 2.0, false],
    MG: ["Madagascar", "Antananarivo", "EMEA", -18.88, 47.51, "Indian/Antananarivo", 3.0, false],
    ML: ["Mali", "Bamako", "EMEA", 12.64, -8.00, "Africa/Bamako", 0.0, false],
    MR: ["Mauritania", "Nouakchott", "EMEA", 18.07, -15.96, "Africa/Nouakchott", 0.0, false],
    MW: ["Malawi", "Lilongwe", "EMEA", -13.96, 33.77, "Africa/Blantyre", 2.0, false],
    MZ: ["Mozambique", "Maputo", "EMEA", -25.97, 32.57, "Africa/Maputo", 2.0, false],
    NA: ["Namibia", "Windhoek", "EMEA", -22.56, 17.08, "Africa/Windhoek", 2.0, false],
    NE: ["Niger", "Niamey", "EMEA", 13.51, 2.13, "Africa/Niamey", 1.0, false],
    PS: ["Palestine", "Ramallah", "EMEA", 31.90, 35.20, "Asia/Hebron", 2.0, false],
    RE: ["Reunion", "Saint-Denis", "EMEA", -20.88, 55.45, "Indian/Reunion", 4.0, false],
    RW: ["Rwanda", "Kigali", "EMEA", -1.94, 30.06, "Africa/Kigali", 2.0, false],
    SC: ["Seychelles", "Victoria", "EMEA", -4.62, 55.45, "Indian/Mahe", 4.0, false],
    SD: ["Sudan", "Khartoum", "EMEA", 15.50, 32.56, "Africa/Khartoum", 2.0, false],
    SH: ["Saint Helena", "Jamestown", "EMEA", -15.93, -5.72, "Atlantic/St_Helena", 0.0, false],
    SJ: ["Svalbard and Jan Mayen", "Longyearbyen", "EMEA", 78.22, 15.63, "Arctic/Longyearbyen", 1.0, false],
    SL: ["Sierra Leone", "Freetown", "EMEA", 8.48, -13.23, "Africa/Freetown", 0.0, false],
    SM: ["San Marino", "San Marino", "EMEA", 43.94, 12.46, "Europe/San_Marino", 1.0, false],
    SO: ["Somalia", "Mogadishu", "EMEA", 2.05, 45.32, "Africa/Mogadishu", 3.0, false],
    SS: ["South Sudan", "Juba", "EMEA", 4.86, 31.57, "Africa/Juba", 2.0, false],
    ST: ["Sao Tome and Principe", "Sao Tome", "EMEA", 0.34, 6.73, "Africa/Sao_Tome", 0.0, false],
    SY: ["Syria", "Damascus", "EMEA", 33.51, 36.28, "Asia/Damascus", 3.0, false],
    SZ: ["Eswatini", "Mbabane", "EMEA", -26.31, 31.14, "Africa/Mbabane", 2.0, false],
    TD: ["Chad", "N'Djamena", "EMEA", 12.13, 15.06, "Africa/Ndjamena", 1.0, false],
    TG: ["Togo", "Lome", "EMEA", 6.13, 1.22, "Africa/Lome", 0.0, false],
    VA: ["Vatican City", "Vatican City", "EMEA", 41.90, 12.45, "Europe/Vatican", 1.0, false],
    YE: ["Yemen", "Sanaa", "EMEA", 15.37, 44.19, "Asia/Aden", 3.0, false],
    YT: ["Mayotte", "Mamoudzou", "EMEA", -12.78, 45.23, "Indian/Mayotte", 3.0, false],
    ZM: ["Zambia", "Lusaka", "EMEA", -15.39, 28.32, "Africa/Lusaka", 2.0, false],
    ZW: ["Zimbabwe", "Harare", "EMEA", -17.83, 31.05, "Africa/Harare", 2.0, false],

    // ===== ASIA & OCEANIA EXTENDED (27) =====
    AF: ["Afghanistan", "Kabul", "Asia & Oceania", 34.56, 69.21, "Asia/Kabul", 4.5, false],
    AQ: ["Antarctica", "McMurdo Relay", "Asia & Oceania", -77.85, 166.67, "Antarctica/McMurdo", 12.0, false],
    AS: ["American Samoa", "Pago Pago", "Asia & Oceania", -14.28, -170.70, "Pacific/Pago_Pago", -11.0, false],
    CC: ["Cocos Islands", "West Island", "Asia & Oceania", -12.19, 96.83, "Indian/Cocos", 6.5, false],
    CK: ["Cook Islands", "Avarua", "Asia & Oceania", -21.21, -159.78, "Pacific/Rarotonga", -10.0, false],
    CX: ["Christmas Island", "Flying Fish Cove", "Asia & Oceania", -10.42, 105.68, "Indian/Christmas", 7.0, false],
    FM: ["Micronesia", "Palikir", "Asia & Oceania", 6.92, 158.16, "Pacific/Pohnpei", 11.0, false],
    GS: ["South Georgia", "King Edward Point", "Americas", -54.28, -36.51, "Atlantic/South_Georgia", -2.0, false],
    HM: ["Heard and McDonald Islands", "Atlas Relay", "Asia & Oceania", -53.10, 73.51, "Indian/Kerguelen", 5.0, false],
    IO: ["British Indian Ocean Territory", "Diego Garcia", "Asia & Oceania", -7.32, 72.42, "Indian/Chagos", 6.0, false],
    KI: ["Kiribati", "South Tarawa", "Asia & Oceania", 1.33, 172.98, "Pacific/Tarawa", 12.0, false],
    KP: ["North Korea", "Pyongyang", "Asia & Oceania", 39.04, 125.76, "Asia/Pyongyang", 9.0, false],
    MH: ["Marshall Islands", "Majuro", "Asia & Oceania", 7.09, 171.38, "Pacific/Majuro", 12.0, false],
    MP: ["Northern Mariana Islands", "Saipan", "Asia & Oceania", 15.18, 145.75, "Pacific/Saipan", 10.0, false],
    NF: ["Norfolk Island", "Kingston", "Asia & Oceania", -29.05, 167.95, "Pacific/Norfolk", 11.0, false],
    NR: ["Nauru", "Yaren", "Asia & Oceania", -0.55, 166.92, "Pacific/Nauru", 12.0, false],
    NU: ["Niue", "Alofi", "Asia & Oceania", -19.06, -169.92, "Pacific/Niue", -11.0, false],
    PN: ["Pitcairn Islands", "Adamstown", "Asia & Oceania", -25.07, -130.10, "Pacific/Pitcairn", -8.0, false],
    PW: ["Palau", "Ngerulmud", "Asia & Oceania", 7.50, 134.62, "Pacific/Palau", 9.0, false],
    TF: ["French Southern Territories", "Port-aux-Francais", "Asia & Oceania", -49.35, 70.22, "Indian/Kerguelen", 5.0, false],
    TJ: ["Tajikistan", "Dushanbe", "Asia & Oceania", 38.56, 68.79, "Asia/Dushanbe", 5.0, false],
    TK: ["Tokelau", "Fakaofo", "Asia & Oceania", -9.38, -171.22, "Pacific/Fakaofo", 13.0, false],
    TL: ["Timor-Leste", "Dili", "Asia & Oceania", -8.56, 125.57, "Asia/Dili", 9.0, false],
    TM: ["Turkmenistan", "Ashgabat", "Asia & Oceania", 37.96, 58.33, "Asia/Ashgabat", 5.0, false],
    TV: ["Tuvalu", "Funafuti", "Asia & Oceania", -8.52, 179.20, "Pacific/Funafuti", 12.0, false],
    UM: ["U.S. Outlying Islands", "Midway Gateway", "Asia & Oceania", 28.21, -177.38, "Pacific/Midway", -11.0, false],
    WF: ["Wallis and Futuna", "Mata-Utu", "Asia & Oceania", -13.28, -176.17, "Pacific/Wallis", 12.0, false]
  };

  const SHIHAB_COUNTRY_TABLE = {};
  function addEntries(sourceMap, isOfficial) {
    const keys = Object.keys(sourceMap);
    for (let i = 0; i < keys.length; i++) {
      const cc = keys[i];
      const row = sourceMap[cc];
      SHIHAB_COUNTRY_TABLE[cc] = {
        code: cc,
        name: row[0],
        city: row[1],
        region: row[2],
        lat: row[3],
        lon: row[4],
        tz: row[5],
        utcOffset: row[6],
        utc: row[6],
        hasStreaming: !!row[7],
        official: !!isOfficial
      };
    }
  }
  addEntries(RAW_OFFICIAL_147, true);
  addEntries(RAW_EXTENDED_103, false);

  function resolveShihabCountryMeta(code) {
    let cc = String(code || "").trim().toUpperCase();
    if (cc === "UK") cc = "GB";
    if (SHIHAB_COUNTRY_TABLE[cc]) {
      return Object.assign({}, SHIHAB_COUNTRY_TABLE[cc]);
    }
    return {
      code: cc || "GL",
      name: cc && cc.length === 2 ? ("Country " + cc) : "Global Relay",
      city: "Gateway Hub",
      region: "EMEA",
      lat: 38.90,
      lon: -77.04,
      tz: "UTC",
      utcOffset: 0.0,
      utc: 0.0,
      hasStreaming: false,
      official: false
    };
  }

  function getShihabCatalogStats() {
    const all = Object.keys(SHIHAB_COUNTRY_TABLE);
    let official = 0;
    let extended = 0;
    let streaming = 0;
    for (let i = 0; i < all.length; i++) {
      const item = SHIHAB_COUNTRY_TABLE[all[i]];
      if (item.official) official++;
      else extended++;
      if (item.hasStreaming) streaming++;
    }
    return { total: all.length, official, extended, streaming };
  }

  function getShihabCountryList(options) {
    const opts = options || {};
    const includeExtended = !!opts.includeExtended;
    const streamingOnly = !!opts.streamingOnly;
    const region = opts.region || "ALL";
    const out = [];
    const keys = Object.keys(SHIHAB_COUNTRY_TABLE);
    for (let i = 0; i < keys.length; i++) {
      const m = SHIHAB_COUNTRY_TABLE[keys[i]];
      if (!includeExtended && !m.official) continue;
      if (streamingOnly && !m.hasStreaming) continue;
      if (region !== "ALL" && m.region !== region) continue;
      out.push(Object.assign({}, m));
    }
    return out;
  }

  function formatShihabUtcOffset(offsetNum) {
    const num = Number(offsetNum || 0);
    const sign = num >= 0 ? "+" : "-";
    const absH = Math.floor(Math.abs(num));
    const absM = Math.round((Math.abs(num) - absH) * 60);
    return "UTC" + sign + String(absH).padStart(2, "0") + ":" + String(absM).padStart(2, "0");
  }

  function formatShihabCountryClock(code, dateObj) {
    const meta = resolveShihabCountryMeta(code);
    const now = dateObj instanceof Date ? dateObj : new Date();
    if (meta.tz && typeof Intl !== "undefined" && typeof Intl.DateTimeFormat === "function") {
      try {
        const parts = new Intl.DateTimeFormat("en-US", {
          timeZone: meta.tz,
          hour: "2-digit",
          minute: "2-digit",
          second: "2-digit",
          hour12: true
        }).formatToParts(now);
        let h = "12", m = "00", s = "00", dp = "AM";
        for (let i = 0; i < parts.length; i++) {
          if (parts[i].type === "hour") h = parts[i].value.padStart(2, "0");
          else if (parts[i].type === "minute") m = parts[i].value.padStart(2, "0");
          else if (parts[i].type === "second") s = parts[i].value.padStart(2, "0");
          else if (parts[i].type === "dayPeriod") dp = parts[i].value.toUpperCase();
        }
        return h + ":" + m + ":" + s + " " + dp;
      } catch (_e) {
        // Fallback to deterministic UTC offset formatting below
      }
    }
    const localMs = now.getTime() + Math.round((meta.utcOffset || 0) * 3600 * 1000);
    const d = new Date(localMs);
    const h24 = d.getUTCHours();
    const dp = h24 >= 12 ? "PM" : "AM";
    const h12 = h24 % 12 === 0 ? 12 : (h24 % 12);
    const hh = String(h12).padStart(2, "0");
    const mm = String(d.getUTCMinutes()).padStart(2, "0");
    const ss = String(d.getUTCSeconds()).padStart(2, "0");
    return hh + ":" + mm + ":" + ss + " " + dp;
  }

  // =========================================================================
  // 100% ORIGINAL PROCEDURAL SVG FLAG ENGINE (MEMOIZED IN MEMORY)
  // =========================================================================
  const SHIHAB_FLAG_CACHE = new Map();

  function svgWrap(inner) {
    const svg =
      '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 36 24" width="36" height="24">' +
      '<defs><clipPath id="fc"><rect width="36" height="24" rx="3.2"/></clipPath></defs>' +
      '<g clip-path="url(#fc)">' + inner + '</g>' +
      '<rect x="0.4" y="0.4" width="35.2" height="23.2" rx="3" fill="none" stroke="rgba(255,255,255,0.22)" stroke-width="0.8"/>' +
      "</svg>";
    return "data:image/svg+xml;charset=utf-8," + encodeURIComponent(svg);
  }

  const hTri = (c1, c2, c3, emblem) =>
    '<rect width="36" height="8" y="0" fill="' + c1 + '"/>' +
    '<rect width="36" height="8" y="8" fill="' + c2 + '"/>' +
    '<rect width="36" height="8" y="16" fill="' + c3 + '"/>' + (emblem || "");

  const vTri = (c1, c2, c3, emblem) =>
    '<rect width="12" height="24" x="0" fill="' + c1 + '"/>' +
    '<rect width="12" height="24" x="12" fill="' + c2 + '"/>' +
    '<rect width="12" height="24" x="24" fill="' + c3 + '"/>' + (emblem || "");

  const hBi = (c1, c2, emblem) =>
    '<rect width="36" height="12" y="0" fill="' + c1 + '"/>' +
    '<rect width="36" height="12" y="12" fill="' + c2 + '"/>' + (emblem || "");

  const nordic = (bg, cross, inner) =>
    '<rect width="36" height="24" fill="' + bg + '"/>' +
    '<rect x="10" y="0" width="5" height="24" fill="' + cross + '"/>' +
    '<rect x="0" y="9.5" width="36" height="5" fill="' + cross + '"/>' +
    (inner
      ? '<rect x="11.2" y="0" width="2.6" height="24" fill="' + inner + '"/>' +
        '<rect x="0" y="10.7" width="36" height="2.6" fill="' + inner + '"/>'
      : "");

  const cantonStars = (bg, stripe, canton, starColor) => {
    let s = '<rect width="36" height="24" fill="' + bg + '"/>';
    for (let i = 0; i < 13; i += 2) {
      s += '<rect y="' + ((i * 24) / 13).toFixed(2) + '" width="36" height="' + (24 / 13).toFixed(2) + '" fill="' + stripe + '"/>';
    }
    s += '<rect width="15" height="12.9" fill="' + canton + '"/>';
    for (let r = 0; r < 3; r++) {
      for (let c = 0; c < 4; c++) {
        s += '<circle cx="' + (2.5 + c * 3.3) + '" cy="' + (2.6 + r * 3.8) + '" r="0.85" fill="' + starColor + '"/>';
      }
    }
    return s;
  };

  const unionJack = () =>
    '<rect width="36" height="24" fill="#012169"/>' +
    '<path d="M0,0 L36,24 M36,0 L0,24" stroke="#FFF" stroke-width="4.4"/>' +
    '<path d="M0,0 L36,24 M36,0 L0,24" stroke="#C8102E" stroke-width="2.1"/>' +
    '<rect x="14.5" y="0" width="7" height="24" fill="#FFF"/>' +
    '<rect x="0" y="8.5" width="36" height="7" fill="#FFF"/>' +
    '<rect x="15.8" y="0" width="4.4" height="24" fill="#C8102E"/>' +
    '<rect x="0" y="9.8" width="36" height="4.4" fill="#C8102E"/>';

  const commonwealth = (bg, starColor, stars) =>
    '<rect width="36" height="24" fill="' + bg + '"/>' +
    '<g transform="scale(0.5,0.5)">' + unionJack() + "</g>" +
    stars.map((pt) => '<circle cx="' + pt[0] + '" cy="' + pt[1] + '" r="' + pt[2] + '" fill="' + starColor + '"/>').join("");

  const PATTERN_BUILDERS = {
    US: () => cantonStars("#FFFFFF", "#B22234", "#3C3B6E", "#FFFFFF"),
    GB: () => unionJack(),
    CA: () =>
      '<rect width="36" height="24" fill="#FFFFFF"/>' +
      '<rect width="9" height="24" x="0" fill="#D80621"/>' +
      '<rect width="9" height="24" x="27" fill="#D80621"/>' +
      '<path d="M18 5.2 L19.6 9.5 L23 8.5 L21.4 11.7 L23.8 13 L19 14.3 L18.6 18.8 L17.4 18.8 L17 14.3 L12.2 13 L14.6 11.7 L13 8.5 L16.4 9.5 Z" fill="#D80621"/>',
    MX: () => vTri("#006847", "#FFFFFF", "#CE1126", '<circle cx="18" cy="12" r="2.7" fill="#8B5A2B"/>'),
    BR: () =>
      '<rect width="36" height="24" fill="#009C3B"/>' +
      '<polygon points="18,3.2 32.5,12 18,20.8 3.5,12" fill="#FFDF00"/>' +
      '<circle cx="18" cy="12" r="4.8" fill="#002776"/>' +
      '<path d="M13.5 11.6 Q18 9.9 22.6 12.6" stroke="#FFFFFF" stroke-width="1.1" fill="none"/>',
    AR: () => hTri("#74ACDF", "#FFFFFF", "#74ACDF", '<circle cx="18" cy="12" r="2.3" fill="#F6B40E"/>'),
    CL: () =>
      '<rect width="36" height="12" y="0" fill="#FFFFFF"/>' +
      '<rect width="36" height="12" y="12" fill="#D52B1E"/>' +
      '<rect width="12" height="12" fill="#0039A6"/>' +
      '<circle cx="6" cy="6" r="2.2" fill="#FFFFFF"/>',
    CO: () =>
      '<rect width="36" height="12" y="0" fill="#FCD116"/>' +
      '<rect width="36" height="6" y="12" fill="#003893"/>' +
      '<rect width="36" height="6" y="18" fill="#CE1126"/>',
    PE: () => vTri("#D91023", "#FFFFFF", "#D91023"),
    EC: () =>
      '<rect width="36" height="12" y="0" fill="#FFD100"/>' +
      '<rect width="36" height="6" y="12" fill="#0033A0"/>' +
      '<rect width="36" height="6" y="18" fill="#EF3340"/>' +
      '<circle cx="18" cy="12" r="2.1" fill="#7A5230"/>',
    UY: () =>
      '<rect width="36" height="24" fill="#FFFFFF"/>' +
      '<rect y="3" width="36" height="2.6" fill="#0038A8"/><rect y="8.4" width="36" height="2.6" fill="#0038A8"/>' +
      '<rect y="13.8" width="36" height="2.6" fill="#0038A8"/><rect y="19.2" width="36" height="2.6" fill="#0038A8"/>' +
      '<rect width="12" height="11" fill="#FFFFFF"/><circle cx="6" cy="5.5" r="2.6" fill="#FCD116"/>',
    VE: () => hTri("#CF142B", "#00247D", "#F4C300", '<circle cx="18" cy="12" r="1.2" fill="#FFFFFF"/><circle cx="15" cy="12.5" r="0.9" fill="#FFFFFF"/><circle cx="21" cy="12.5" r="0.9" fill="#FFFFFF"/>'),
    PA: () =>
      '<rect width="18" height="12" x="0" y="0" fill="#FFFFFF"/><rect width="18" height="12" x="18" y="0" fill="#D21034"/>' +
      '<rect width="18" height="12" x="0" y="12" fill="#005293"/><rect width="18" height="12" x="18" y="12" fill="#FFFFFF"/>' +
      '<circle cx="9" cy="6" r="2" fill="#005293"/><circle cx="27" cy="18" r="2" fill="#D21034"/>',
    CR: () =>
      '<rect width="36" height="24" fill="#002B7F"/><rect y="4" width="36" height="16" fill="#FFFFFF"/>' +
      '<rect y="8" width="36" height="8" fill="#CE1126"/>',
    PR: () =>
      '<rect width="36" height="24" fill="#ED0000"/><rect y="4.8" width="36" height="4.8" fill="#FFFFFF"/><rect y="14.4" width="36" height="4.8" fill="#FFFFFF"/>' +
      '<polygon points="0,0 16,12 0,24" fill="#0050F0"/><circle cx="5.5" cy="12" r="2.2" fill="#FFFFFF"/>',
    DO: () =>
      '<rect width="18" height="12" fill="#002D62"/><rect x="18" width="18" height="12" fill="#CE1126"/>' +
      '<rect y="12" width="18" height="12" fill="#CE1126"/><rect x="18" y="12" width="18" height="12" fill="#002D62"/>' +
      '<rect x="15.5" width="5" height="24" fill="#FFFFFF"/><rect y="9.5" width="36" height="5" fill="#FFFFFF"/>',
    JM: () =>
      '<rect width="36" height="24" fill="#009B3A"/><polygon points="0,0 18,12 0,24" fill="#000"/><polygon points="36,0 18,12 36,24" fill="#000"/>' +
      '<path d="M0,0 L36,24 M36,0 L0,24" stroke="#FED100" stroke-width="3.4"/>',
    BO: () => hTri("#D52B1E", "#F9E300", "#007934"),
    PY: () => hTri("#D52B1E", "#FFFFFF", "#0038A8", '<circle cx="18" cy="12" r="1.8" fill="#FCD116"/>'),

    // EMEA
    DE: () => hTri("#000000", "#DD0000", "#FFCE00"),
    FR: () => vTri("#002395", "#FFFFFF", "#ED2939"),
    NL: () => hTri("#AE1C28", "#FFFFFF", "#21468B"),
    CH: () =>
      '<rect width="36" height="24" fill="#D52B1E"/>' +
      '<rect x="15.5" y="5" width="5" height="14" fill="#FFFFFF"/>' +
      '<rect x="11" y="9.5" width="14" height="5" fill="#FFFFFF"/>',
    SE: () => nordic("#006AA7", "#FECC00"),
    NO: () => nordic("#BA0C2F", "#FFFFFF", "#00205B"),
    DK: () => nordic("#C8102E", "#FFFFFF"),
    FI: () => nordic("#FFFFFF", "#003580"),
    IS: () => nordic("#02529C", "#FFFFFF", "#DC1E35"),
    IE: () => vTri("#169B62", "#FFFFFF", "#FF883E"),
    ES: () =>
      '<rect width="36" height="6" y="0" fill="#AA151B"/>' +
      '<rect width="36" height="12" y="6" fill="#F1BF00"/>' +
      '<rect width="36" height="6" y="18" fill="#AA151B"/>' +
      '<rect x="8.5" y="9" width="3.5" height="6" rx="1" fill="#AA151B"/>',
    PT: () =>
      '<rect width="14" height="24" fill="#006600"/>' +
      '<rect x="14" width="22" height="24" fill="#FF0000"/>' +
      '<circle cx="14" cy="12" r="3.6" fill="#FFCC00" stroke="#006600" stroke-width="0.6"/>',
    IT: () => vTri("#009246", "#FFFFFF", "#CE2B37"),
    AT: () => hTri("#ED2939", "#FFFFFF", "#ED2939"),
    BE: () => vTri("#000000", "#FAE042", "#ED2939"),
    LU: () => hTri("#EF3340", "#FFFFFF", "#00A3E0"),
    PL: () => hBi("#FFFFFF", "#DC143C"),
    CZ: () => hBi("#FFFFFF", "#D7141A", '<polygon points="0,0 16,12 0,24" fill="#11457E"/>'),
    SK: () => hTri("#FFFFFF", "#0B4EA2", "#EE1C25", '<rect x="8" y="8" width="4.4" height="6.2" rx="1.2" fill="#EE1C25" stroke="#FFF" stroke-width="0.6"/>'),
    HU: () => hTri("#CE2939", "#FFFFFF", "#477050"),
    RO: () => vTri("#002B7F", "#FCD116", "#CE1126"),
    BG: () => hTri("#FFFFFF", "#00966E", "#D62612"),
    GR: () =>
      '<rect width="36" height="24" fill="#0D5EAF"/>' +
      '<rect y="2.7" width="36" height="2.7" fill="#FFF"/><rect y="8" width="36" height="2.7" fill="#FFF"/>' +
      '<rect y="13.3" width="36" height="2.7" fill="#FFF"/><rect y="18.7" width="36" height="2.7" fill="#FFF"/>' +
      '<rect width="13.5" height="13.3" fill="#0D5EAF"/>' +
      '<rect x="5.4" y="0" width="2.7" height="13.3" fill="#FFF"/><rect x="0" y="5.3" width="13.5" height="2.7" fill="#FFF"/>',
    UA: () => hBi("#005BBB", "#FFD500"),
    EE: () => hTri("#0072CE", "#000000", "#FFFFFF"),
    LV: () => '<rect width="36" height="24" fill="#9E3039"/><rect y="9.5" width="36" height="5" fill="#FFFFFF"/>',
    LT: () => hTri("#FDB913", "#006A44", "#C1272D"),
    RS: () => hTri("#C6363C", "#0C4076", "#FFFFFF", '<circle cx="11.5" cy="11.5" r="2.2" fill="#F4C300"/>'),
    HR: () => hTri("#FF0000", "#FFFFFF", "#171796", '<rect x="15.5" y="9" width="5" height="5.5" fill="#FF0000"/>'),
    SI: () => hTri("#FFFFFF", "#005DA4", "#ED1C24", '<circle cx="10" cy="8.5" r="2" fill="#005DA4"/>'),
    TR: () =>
      '<rect width="36" height="24" fill="#E30A17"/>' +
      '<circle cx="15" cy="12" r="5.3" fill="#FFFFFF"/><circle cx="16.5" cy="12" r="4.2" fill="#E30A17"/>' +
      '<circle cx="22" cy="12" r="1.7" fill="#FFFFFF"/>',
    RU: () => hTri("#FFFFFF", "#0039A6", "#D52B1E"),
    GE: () =>
      '<rect width="36" height="24" fill="#FFFFFF"/>' +
      '<rect x="15.5" width="5" height="24" fill="#FF0000"/><rect y="9.5" width="36" height="5" fill="#FF0000"/>' +
      '<circle cx="7.5" cy="4.8" r="1.5" fill="#FF0000"/><circle cx="28.5" cy="4.8" r="1.5" fill="#FF0000"/>' +
      '<circle cx="7.5" cy="19.2" r="1.5" fill="#FF0000"/><circle cx="28.5" cy="19.2" r="1.5" fill="#FF0000"/>',
    AM: () => hTri("#D90012", "#0033A0", "#F2A800"),
    AZ: () => hTri("#00B5E2", "#EF3340", "#509E2F", '<circle cx="18" cy="12" r="2.3" fill="#FFFFFF"/><circle cx="19" cy="12" r="1.8" fill="#EF3340"/>'),
    IL: () =>
      '<rect width="36" height="24" fill="#FFFFFF"/><rect y="3" width="36" height="2.6" fill="#0038B8"/><rect y="18.4" width="36" height="2.6" fill="#0038B8"/>' +
      '<polygon points="18,7.4 21.8,14.2 14.2,14.2" fill="none" stroke="#0038B8" stroke-width="1.1"/>' +
      '<polygon points="18,16.6 21.8,9.8 14.2,9.8" fill="none" stroke="#0038B8" stroke-width="1.1"/>',
    AE: () => hTri("#00732F", "#FFFFFF", "#000000", '<rect width="9" height="24" fill="#FF0000"/>'),
    SA: () =>
      '<rect width="36" height="24" fill="#006C35"/>' +
      '<rect x="8" y="9" width="20" height="2.2" rx="1" fill="#FFFFFF"/>' +
      '<rect x="10" y="14.5" width="16" height="1.5" rx="0.7" fill="#FFFFFF"/>',
    QA: () => '<rect width="36" height="24" fill="#8A1538"/><polygon points="0,0 11,0 13,2 11,4 13,6 11,8 13,10 11,12 13,14 11,16 13,18 11,20 13,22 11,24 0,24" fill="#FFFFFF"/>',
    KW: () => hTri("#007A3D", "#FFFFFF", "#CE1126", '<polygon points="0,0 9,8 9,16 0,24" fill="#000000"/>'),
    BH: () => '<rect width="36" height="24" fill="#CE1126"/><polygon points="0,0 10,0 13,3 10,6 13,9 10,12 13,15 10,18 13,21 10,24 0,24" fill="#FFFFFF"/>',
    JO: () => hTri("#000000", "#FFFFFF", "#007A3D", '<polygon points="0,0 14,12 0,24" fill="#CE1126"/><circle cx="5" cy="12" r="1.4" fill="#FFFFFF"/>'),
    ZA: () =>
      '<rect width="36" height="12" fill="#DE3831"/><rect y="12" width="36" height="12" fill="#002395"/>' +
      '<path d="M0,0 L15,12 L0,24 M15,12 L36,12" stroke="#FFFFFF" stroke-width="6.5" fill="none"/>' +
      '<path d="M0,0 L15,12 L0,24 M15,12 L36,12" stroke="#007A4D" stroke-width="4.2" fill="none"/>' +
      '<polygon points="0,3.5 10.5,12 0,20.5" fill="#000000" stroke="#FFB612" stroke-width="1.3"/>',
    EG: () => hTri("#CE1126", "#FFFFFF", "#000000", '<circle cx="18" cy="12" r="1.9" fill="#C09300"/>'),
    MA: () => '<rect width="36" height="24" fill="#C1272D"/><circle cx="18" cy="12" r="4.2" fill="none" stroke="#006233" stroke-width="1.5"/>',
    TN: () => '<rect width="36" height="24" fill="#E70013"/><circle cx="18" cy="12" r="5.5" fill="#FFFFFF"/><circle cx="18" cy="12" r="3.4" fill="#E70013"/><circle cx="19.3" cy="12" r="2.7" fill="#FFFFFF"/>',
    DZ: () => '<rect width="18" height="24" fill="#006233"/><rect x="18" width="18" height="24" fill="#FFFFFF"/><circle cx="18" cy="12" r="4.4" fill="#D21034"/><circle cx="19.5" cy="12" r="3.4" fill="#FFFFFF"/>',
    NG: () => vTri("#008751", "#FFFFFF", "#008751"),
    KE: () =>
      '<rect width="36" height="7" y="0" fill="#000000"/><rect width="36" height="7" y="8.5" fill="#BB0000"/><rect width="36" height="7" y="17" fill="#006600"/>' +
      '<rect width="36" height="1.5" y="7" fill="#FFFFFF"/><rect width="36" height="1.5" y="15.5" fill="#FFFFFF"/>' +
      '<ellipse cx="18" cy="12" rx="2.7" ry="4.6" fill="#BB0000" stroke="#FFF" stroke-width="0.7"/>',
    GH: () => hTri("#CE1126", "#FCD116", "#006B3F", '<circle cx="18" cy="12" r="2.1" fill="#000000"/>'),

    // ASIA & OCEANIA
    JP: () => '<rect width="36" height="24" fill="#FFFFFF"/><circle cx="18" cy="12" r="6" fill="#BC002D"/>',
    KR: () =>
      '<rect width="36" height="24" fill="#FFFFFF"/>' +
      '<path d="M18,6 A6,6 0 0,1 18,18 A3,3 0 0,1 18,12 A3,3 0 0,0 18,6 Z" fill="#CD2E3A"/>' +
      '<path d="M18,18 A6,6 0 0,1 18,6 A3,3 0 0,1 18,12 A3,3 0 0,0 18,18 Z" fill="#0047A0"/>' +
      '<rect x="6" y="5" width="4.5" height="1.2" transform="rotate(-35 8 5.5)" fill="#111"/>' +
      '<rect x="25.5" y="5" width="4.5" height="1.2" transform="rotate(35 28 5.5)" fill="#111"/>' +
      '<rect x="6" y="17.5" width="4.5" height="1.2" transform="rotate(35 8 18)" fill="#111"/>' +
      '<rect x="25.5" y="17.5" width="4.5" height="1.2" transform="rotate(-35 28 18)" fill="#111"/>',
    SG: () =>
      hBi("#ED2939", "#FFFFFF", '<circle cx="10" cy="6" r="3.6" fill="#FFFFFF"/><circle cx="11.4" cy="6" r="3.1" fill="#ED2939"/><circle cx="14.5" cy="5.5" r="0.9" fill="#FFF"/><circle cx="15.5" cy="7.5" r="0.9" fill="#FFF"/>'),
    HK: () => '<rect width="36" height="24" fill="#DE2910"/><circle cx="18" cy="12" r="4.6" fill="#FFFFFF"/><circle cx="18" cy="12" r="1.8" fill="#DE2910"/>',
    TW: () =>
      '<rect width="36" height="24" fill="#FE0000"/><rect width="18" height="12" fill="#000095"/>' +
      '<circle cx="9" cy="6" r="3.3" fill="#FFFFFF"/>',
    CN: () =>
      '<rect width="36" height="24" fill="#DE2910"/>' +
      '<circle cx="8" cy="7.2" r="2.6" fill="#FFDE00"/>' +
      '<circle cx="13.4" cy="4.4" r="0.9" fill="#FFDE00"/><circle cx="14.6" cy="7.0" r="0.9" fill="#FFDE00"/><circle cx="13.5" cy="9.8" r="0.9" fill="#FFDE00"/>',
    IN: () => hTri("#FF9933", "#FFFFFF", "#138808", '<circle cx="18" cy="12" r="2.7" fill="none" stroke="#000080" stroke-width="1"/>'),
    BD: () => '<rect width="36" height="24" fill="#006A4E"/><circle cx="16.2" cy="12" r="6" fill="#F42A41"/>',
    PK: () =>
      '<rect width="36" height="24" fill="#01411C"/><rect width="9" height="24" fill="#FFFFFF"/>' +
      '<circle cx="22.5" cy="12" r="5" fill="#FFFFFF"/><circle cx="24" cy="11" r="4.2" fill="#01411C"/>' +
      '<circle cx="25.5" cy="9.5" r="1.1" fill="#FFFFFF"/>',
    ID: () => hBi("#CE1126", "#FFFFFF"),
    MY: () => cantonStars("#FFFFFF", "#CC0001", "#010066", "#FFCC00"),
    TH: () =>
      '<rect width="36" height="24" fill="#A51931"/><rect y="4" width="36" height="16" fill="#F4F5F8"/>' +
      '<rect y="8" width="36" height="8" fill="#2D2A4A"/>',
    VN: () => '<rect width="36" height="24" fill="#DA251D"/><polygon points="18,6 19.7,10.6 24.5,10.6 20.6,13.5 22,18 18,15.2 14,18 15.4,13.5 11.5,10.6 16.3,10.6" fill="#FFFF00"/>',
    PH: () =>
      hBi("#0038A8", "#CE1126", '<polygon points="0,0 15,12 0,24" fill="#FFFFFF"/><circle cx="5.4" cy="12" r="2.3" fill="#FCD116"/>'),
    KH: () =>
      '<rect width="36" height="24" fill="#032EA1"/><rect y="6" width="36" height="12" fill="#E00025"/>' +
      '<rect x="13" y="10" width="10" height="5" fill="#FFFFFF"/><polygon points="15,10 18,7 21,10" fill="#FFFFFF"/>',
    KZ: () => '<rect width="36" height="24" fill="#00AFCA"/><circle cx="18" cy="11" r="4.2" fill="#FEC50C"/>',
    AU: () => commonwealth("#00008B", "#FFFFFF", [[9, 18, 2.2], [27, 6, 1.3], [30, 11, 1.3], [27, 17, 1.4], [23, 12, 1.1]]),
    NZ: () => commonwealth("#00247D", "#CC142B", [[27, 6, 1.4], [30.5, 10.5, 1.3], [27, 17.5, 1.5], [23.5, 11.5, 1.2]]),
    LK: () => '<rect width="36" height="24" fill="#FFBE29"/><rect x="2" y="2" width="5" height="20" fill="#00534E"/><rect x="7" y="2" width="5" height="20" fill="#EB7400"/><rect x="14" y="2" width="20" height="20" fill="#8D153A"/>',
    NP: () => '<rect width="36" height="24" fill="#0F172A"/><polygon points="7,3 27,12 15,12 29,21 7,21" fill="#DC143C" stroke="#003893" stroke-width="1.6"/>',
    AUTO: () =>
      '<rect width="36" height="24" fill="#0B192C"/>' +
      '<circle cx="18" cy="12" r="8" fill="none" stroke="#38BDF8" stroke-width="1.4"/>' +
      '<ellipse cx="18" cy="12" rx="4" ry="8" fill="none" stroke="#10B981" stroke-width="1.2"/>' +
      '<line x1="10" y1="12" x2="26" y2="12" stroke="#38BDF8" stroke-width="1.2"/>',
    GL: () =>
      '<rect width="36" height="24" fill="#0B192C"/>' +
      '<circle cx="18" cy="12" r="8" fill="none" stroke="#38BDF8" stroke-width="1.4"/>' +
      '<ellipse cx="18" cy="12" rx="4" ry="8" fill="none" stroke="#10B981" stroke-width="1.2"/>' +
      '<line x1="10" y1="12" x2="26" y2="12" stroke="#38BDF8" stroke-width="1.2"/>',
    PV: () =>
      '<rect width="36" height="24" fill="#1E1B4B"/>' +
      '<path d="M18 4 L27 7.5 V13 C27 17.2 23 20 18 21.5 C13 20 9 17.2 9 13 V7.5 Z" fill="#4F46E5" stroke="#A5B4FC" stroke-width="1.2"/>' +
      '<circle cx="18" cy="12.2" r="2.2" fill="#E0E7FF"/>'
  };

  function buildMonogramFlagInner(cc) {
    const meta = SHIHAB_COUNTRY_TABLE[cc];
    const hash = ((cc.charCodeAt(0) || 65) * 31 + (cc.charCodeAt(1) || 66) * 17) % 360;
    const regionBase =
      meta && meta.region === "Americas"
        ? ["#0E4D92", "#1D4ED8", "#38BDF8"]
        : meta && meta.region === "Asia & Oceania"
        ? ["#065F46", "#0D9488", "#34D399"]
        : ["#312E81", "#4338CA", "#818CF8"];
    const accent = "hsl(" + hash + ", 72%, 52%)";
    return (
      '<rect width="36" height="24" fill="' + regionBase[0] + '"/>' +
      '<polygon points="0,24 22,0 36,0 36,24" fill="' + regionBase[1] + '" opacity="0.72"/>' +
      '<rect x="0" y="0" width="5" height="24" fill="' + accent + '"/>' +
      '<circle cx="29" cy="6" r="4.5" fill="' + regionBase[2] + '" opacity="0.22"/>' +
      '<text x="20" y="15.5" text-anchor="middle" font-family="Segoe UI,Arial,sans-serif" font-size="10.2" font-weight="800" fill="#FFFFFF" letter-spacing="0.6">' +
      cc.slice(0, 2) +
      "</text>"
    );
  }

  function getShihabFlagSvgDataUri(iso) {
    let cc = String(iso || "GL").trim().toUpperCase();
    if (cc === "UK") cc = "GB";
    if (!cc) cc = "GL";
    if (SHIHAB_FLAG_CACHE.has(cc)) {
      return SHIHAB_FLAG_CACHE.get(cc);
    }
    const builder = PATTERN_BUILDERS[cc];
    const inner = typeof builder === "function" ? builder() : buildMonogramFlagInner(cc);
    const uri = svgWrap(inner);
    SHIHAB_FLAG_CACHE.set(cc, uri);
    return uri;
  }

  // Export cleanly across Service Worker (`self`), Browser (`window`/`globalThis`), and Node (`module.exports`)
  const exportsObj = {
    SHIHAB_COUNTRY_TABLE,
    resolveShihabCountryMeta,
    getShihabCountryList,
    getShihabCatalogStats,
    formatShihabCountryClock,
    formatShihabUtcOffset,
    getShihabFlagSvgDataUri
  };

  if (rootScope) {
    Object.assign(rootScope, exportsObj);
  }
  if (typeof self !== "undefined") {
    Object.assign(self, exportsObj);
  }
  if (typeof window !== "undefined") {
    Object.assign(window, exportsObj);
  }
  if (typeof module !== "undefined" && module.exports) {
    module.exports = exportsObj;
  }
})(typeof globalThis !== "undefined" ? globalThis : this);
