using System;
using System.Collections;
using System.Collections.Generic;
using System.Globalization;
using System.IO;
using System.Text;
using System.Text.RegularExpressions;
using System.Web.Script.Serialization;

namespace ShihabShieldVpn.Core
{
    public static class ShihabConfigParsers
    {
        private sealed class ShihabCountryMeta
        {
            public string Code;
            public string Name;
            public string City;
            public string Region;
            public double Lat;
            public double Lon;
            public double UtcOffset;
            public bool HasStreamingBadge;
        }

        private static readonly Dictionary<string, ShihabCountryMeta> ShihabCountryTable = BuildShihabCountryMetaTable();

        private static void AddMeta(
            Dictionary<string, ShihabCountryMeta> map,
            string code,
            string name,
            string city,
            string region,
            double lat,
            double lon,
            double utcOffset,
            bool hasStreamingBadge)
        {
            ShihabCountryMeta m = new ShihabCountryMeta();
            m.Code = code;
            m.Name = name;
            m.City = city;
            m.Region = region;
            m.Lat = lat;
            m.Lon = lon;
            m.UtcOffset = utcOffset;
            m.HasStreamingBadge = hasStreamingBadge;
            map[code] = m;
        }

        private static Dictionary<string, ShihabCountryMeta> BuildShihabCountryMetaTable()
        {
            Dictionary<string, ShihabCountryMeta> m = new Dictionary<string, ShihabCountryMeta>(StringComparer.OrdinalIgnoreCase);

            // =================================================================
            // 147 CURATED PRIMARY HUBS (Americas: 35, EMEA: 77, Asia & Oceania: 35)
            // =================================================================

            // Primary Hubs — Americas (35)
            AddMeta(m, "US", "United States", "Ashburn / New York", "Americas", 38.90, -97.00, -5.0, true);
            AddMeta(m, "CA", "Canada", "Toronto", "Americas", 56.13, -106.35, -5.0, true);
            AddMeta(m, "MX", "Mexico", "Mexico City", "Americas", 23.63, -102.55, -6.0, true);
            AddMeta(m, "BR", "Brazil", "Sao Paulo", "Americas", -14.24, -51.93, -3.0, true);
            AddMeta(m, "AR", "Argentina", "Buenos Aires", "Americas", -34.60, -58.38, -3.0, true);
            AddMeta(m, "CL", "Chile", "Santiago", "Americas", -33.45, -70.66, -3.0, true);
            AddMeta(m, "CO", "Colombia", "Bogota", "Americas", 4.71, -74.07, -5.0, true);
            AddMeta(m, "PE", "Peru", "Lima", "Americas", -12.05, -77.04, -5.0, false);
            AddMeta(m, "EC", "Ecuador", "Quito", "Americas", -0.18, -78.47, -5.0, false);
            AddMeta(m, "VE", "Venezuela", "Caracas", "Americas", 10.48, -66.90, -4.0, false);
            AddMeta(m, "UY", "Uruguay", "Montevideo", "Americas", -34.90, -56.16, -3.0, false);
            AddMeta(m, "PY", "Paraguay", "Asuncion", "Americas", -25.26, -57.58, -3.0, false);
            AddMeta(m, "BO", "Bolivia", "La Paz", "Americas", -16.50, -68.15, -4.0, false);
            AddMeta(m, "PA", "Panama", "Panama City", "Americas", 8.98, -79.52, -5.0, false);
            AddMeta(m, "CR", "Costa Rica", "San Jose", "Americas", 9.93, -84.09, -6.0, false);
            AddMeta(m, "GT", "Guatemala", "Guatemala City", "Americas", 14.63, -90.51, -6.0, false);
            AddMeta(m, "HN", "Honduras", "Tegucigalpa", "Americas", 14.07, -87.21, -6.0, false);
            AddMeta(m, "SV", "El Salvador", "San Salvador", "Americas", 13.69, -89.22, -6.0, false);
            AddMeta(m, "NI", "Nicaragua", "Managua", "Americas", 12.11, -86.24, -6.0, false);
            AddMeta(m, "BZ", "Belize", "Belmopan", "Americas", 17.19, -88.50, -6.0, false);
            AddMeta(m, "CU", "Cuba", "Havana", "Americas", 23.11, -82.37, -5.0, false);
            AddMeta(m, "DO", "Dominican Republic", "Santo Domingo", "Americas", 18.49, -69.93, -4.0, false);
            AddMeta(m, "HT", "Haiti", "Port-au-Prince", "Americas", 18.59, -72.31, -5.0, false);
            AddMeta(m, "JM", "Jamaica", "Kingston", "Americas", 18.00, -76.79, -5.0, false);
            AddMeta(m, "PR", "Puerto Rico", "San Juan", "Americas", 18.47, -66.11, -4.0, false);
            AddMeta(m, "BS", "Bahamas", "Nassau", "Americas", 25.05, -77.35, -5.0, false);
            AddMeta(m, "BB", "Barbados", "Bridgetown", "Americas", 13.10, -59.62, -4.0, false);
            AddMeta(m, "TT", "Trinidad and Tobago", "Port of Spain", "Americas", 10.65, -61.51, -4.0, false);
            AddMeta(m, "GD", "Grenada", "St. George's", "Americas", 12.05, -61.75, -4.0, false);
            AddMeta(m, "LC", "Saint Lucia", "Castries", "Americas", 13.91, -60.98, -4.0, false);
            AddMeta(m, "BQ", "Bonaire", "Kralendijk", "Americas", 12.17, -68.28, -4.0, false);
            AddMeta(m, "CW", "Curacao", "Willemstad", "Americas", 12.17, -68.99, -4.0, false);
            AddMeta(m, "AW", "Aruba", "Oranjestad", "Americas", 12.52, -69.97, -4.0, false);
            AddMeta(m, "GY", "Guyana", "Georgetown", "Americas", 6.80, -58.16, -4.0, false);
            AddMeta(m, "SR", "Suriname", "Paramaribo", "Americas", 5.85, -55.20, -3.0, false);

            // Primary Hubs — EMEA: Europe, Middle East & Africa (77 + UK alias)
            AddMeta(m, "GB", "United Kingdom", "London", "EMEA", 53.50, -2.20, 0.0, true);
            AddMeta(m, "UK", "United Kingdom", "London", "EMEA", 53.50, -2.20, 0.0, true);
            AddMeta(m, "IE", "Ireland", "Dublin", "EMEA", 53.35, -6.26, 0.0, true);
            AddMeta(m, "DE", "Germany", "Frankfurt", "EMEA", 51.16, 10.45, 1.0, true);
            AddMeta(m, "FR", "France", "Paris", "EMEA", 46.60, 2.21, 1.0, true);
            AddMeta(m, "NL", "Netherlands", "Amsterdam", "EMEA", 52.37, 4.90, 1.0, true);
            AddMeta(m, "BE", "Belgium", "Brussels", "EMEA", 50.85, 4.35, 1.0, true);
            AddMeta(m, "LU", "Luxembourg", "Luxembourg City", "EMEA", 49.61, 6.13, 1.0, false);
            AddMeta(m, "AT", "Austria", "Vienna", "EMEA", 47.52, 14.55, 1.0, true);
            AddMeta(m, "CH", "Switzerland", "Zurich", "EMEA", 46.82, 8.23, 1.0, true);
            AddMeta(m, "SE", "Sweden", "Stockholm", "EMEA", 60.13, 18.64, 1.0, true);
            AddMeta(m, "NO", "Norway", "Oslo", "EMEA", 60.47, 8.47, 1.0, true);
            AddMeta(m, "FI", "Finland", "Helsinki", "EMEA", 61.92, 25.75, 2.0, true);
            AddMeta(m, "DK", "Denmark", "Copenhagen", "EMEA", 56.26, 9.50, 1.0, true);
            AddMeta(m, "IS", "Iceland", "Reykjavik", "EMEA", 64.15, -21.94, 0.0, false);
            AddMeta(m, "ES", "Spain", "Madrid", "EMEA", 40.46, -3.75, 1.0, true);
            AddMeta(m, "PT", "Portugal", "Lisbon", "EMEA", 39.40, -8.22, 0.0, true);
            AddMeta(m, "IT", "Italy", "Milan", "EMEA", 41.87, 12.57, 1.0, true);
            AddMeta(m, "GR", "Greece", "Athens", "EMEA", 39.07, 21.82, 2.0, true);
            AddMeta(m, "MT", "Malta", "Valletta", "EMEA", 35.90, 14.51, 1.0, false);
            AddMeta(m, "CY", "Cyprus", "Nicosia", "EMEA", 35.19, 33.38, 2.0, false);
            AddMeta(m, "PL", "Poland", "Warsaw", "EMEA", 51.92, 19.15, 1.0, true);
            AddMeta(m, "CZ", "Czech Republic", "Prague", "EMEA", 49.82, 15.47, 1.0, true);
            AddMeta(m, "SK", "Slovakia", "Bratislava", "EMEA", 48.15, 17.11, 1.0, false);
            AddMeta(m, "HU", "Hungary", "Budapest", "EMEA", 47.16, 19.50, 1.0, true);
            AddMeta(m, "RO", "Romania", "Bucharest", "EMEA", 45.94, 24.97, 2.0, true);
            AddMeta(m, "BG", "Bulgaria", "Sofia", "EMEA", 42.73, 25.49, 2.0, false);
            AddMeta(m, "HR", "Croatia", "Zagreb", "EMEA", 45.10, 15.20, 1.0, false);
            AddMeta(m, "SI", "Slovenia", "Ljubljana", "EMEA", 46.15, 14.99, 1.0, false);
            AddMeta(m, "RS", "Serbia", "Belgrade", "EMEA", 44.79, 20.45, 1.0, false);
            AddMeta(m, "BA", "Bosnia and Herzegovina", "Sarajevo", "EMEA", 43.86, 18.41, 1.0, false);
            AddMeta(m, "AL", "Albania", "Tirana", "EMEA", 41.33, 19.82, 1.0, false);
            AddMeta(m, "MK", "North Macedonia", "Skopje", "EMEA", 42.00, 21.43, 1.0, false);
            AddMeta(m, "ME", "Montenegro", "Podgorica", "EMEA", 42.44, 19.26, 1.0, false);
            AddMeta(m, "XK", "Kosovo", "Pristina", "EMEA", 42.66, 21.17, 1.0, false);
            AddMeta(m, "EE", "Estonia", "Tallinn", "EMEA", 58.60, 25.01, 2.0, false);
            AddMeta(m, "LV", "Latvia", "Riga", "EMEA", 56.88, 24.60, 2.0, false);
            AddMeta(m, "LT", "Lithuania", "Vilnius", "EMEA", 55.17, 23.88, 2.0, false);
            AddMeta(m, "BY", "Belarus", "Minsk", "EMEA", 53.71, 27.95, 3.0, false);
            AddMeta(m, "MD", "Moldova", "Chisinau", "EMEA", 47.41, 28.37, 2.0, false);
            AddMeta(m, "UA", "Ukraine", "Kyiv", "EMEA", 48.38, 31.17, 2.0, true);
            AddMeta(m, "RU", "Russia", "Moscow", "EMEA", 55.75, 37.62, 3.0, false);
            AddMeta(m, "TR", "Turkey", "Istanbul", "EMEA", 38.96, 35.24, 3.0, true);
            AddMeta(m, "GE", "Georgia", "Tbilisi", "EMEA", 42.32, 43.36, 4.0, false);
            AddMeta(m, "AM", "Armenia", "Yerevan", "EMEA", 40.07, 45.04, 4.0, false);
            AddMeta(m, "AZ", "Azerbaijan", "Baku", "EMEA", 40.41, 49.87, 4.0, false);
            AddMeta(m, "AE", "United Arab Emirates", "Dubai", "EMEA", 25.20, 55.27, 4.0, true);
            AddMeta(m, "SA", "Saudi Arabia", "Riyadh", "EMEA", 23.89, 45.08, 3.0, true);
            AddMeta(m, "QA", "Qatar", "Doha", "EMEA", 25.29, 51.53, 3.0, false);
            AddMeta(m, "KW", "Kuwait", "Kuwait City", "EMEA", 29.38, 47.98, 3.0, false);
            AddMeta(m, "BH", "Bahrain", "Manama", "EMEA", 26.23, 50.59, 3.0, false);
            AddMeta(m, "OM", "Oman", "Muscat", "EMEA", 23.59, 58.38, 4.0, false);
            AddMeta(m, "IL", "Israel", "Tel Aviv", "EMEA", 32.09, 34.78, 2.0, true);
            AddMeta(m, "JO", "Jordan", "Amman", "EMEA", 30.59, 36.24, 3.0, false);
            AddMeta(m, "LB", "Lebanon", "Beirut", "EMEA", 33.89, 35.50, 2.0, false);
            AddMeta(m, "IQ", "Iraq", "Baghdad", "EMEA", 33.31, 44.37, 3.0, false);
            AddMeta(m, "IR", "Iran", "Tehran", "EMEA", 32.43, 53.69, 3.5, false);
            AddMeta(m, "YE", "Yemen", "Sanaa", "EMEA", 15.37, 44.19, 3.0, false);
            AddMeta(m, "SY", "Syria", "Damascus", "EMEA", 33.51, 36.29, 3.0, false);
            AddMeta(m, "PS", "Palestine", "Ramallah", "EMEA", 31.90, 35.20, 2.0, false);
            AddMeta(m, "EG", "Egypt", "Cairo", "EMEA", 26.82, 30.80, 2.0, true);
            AddMeta(m, "MA", "Morocco", "Casablanca", "EMEA", 33.57, -7.59, 1.0, false);
            AddMeta(m, "TN", "Tunisia", "Tunis", "EMEA", 36.81, 10.18, 1.0, false);
            AddMeta(m, "DZ", "Algeria", "Algiers", "EMEA", 36.75, 3.06, 1.0, false);
            AddMeta(m, "LY", "Libya", "Tripoli", "EMEA", 32.89, 13.19, 2.0, false);
            AddMeta(m, "NG", "Nigeria", "Lagos", "EMEA", 6.52, 3.38, 1.0, true);
            AddMeta(m, "KE", "Kenya", "Nairobi", "EMEA", -1.29, 36.82, 3.0, false);
            AddMeta(m, "ZA", "South Africa", "Johannesburg", "EMEA", -30.56, 22.94, 2.0, true);
            AddMeta(m, "GH", "Ghana", "Accra", "EMEA", 5.60, -0.19, 0.0, false);
            AddMeta(m, "ET", "Ethiopia", "Addis Ababa", "EMEA", 9.03, 38.74, 3.0, false);
            AddMeta(m, "TZ", "Tanzania", "Dar es Salaam", "EMEA", -6.79, 39.21, 3.0, false);
            AddMeta(m, "UG", "Uganda", "Kampala", "EMEA", 0.35, 32.58, 3.0, false);
            AddMeta(m, "SN", "Senegal", "Dakar", "EMEA", 14.72, -17.47, 0.0, false);
            AddMeta(m, "CI", "Cote d'Ivoire", "Abidjan", "EMEA", 5.36, -4.01, 0.0, false);
            AddMeta(m, "CM", "Cameroon", "Douala", "EMEA", 4.05, 9.77, 1.0, false);
            AddMeta(m, "AO", "Angola", "Luanda", "EMEA", -8.84, 13.23, 1.0, false);
            AddMeta(m, "MZ", "Mozambique", "Maputo", "EMEA", -25.97, 32.57, 2.0, false);
            AddMeta(m, "ZW", "Zimbabwe", "Harare", "EMEA", -17.83, 31.05, 2.0, false);

            // Primary Hubs — Asia & Oceania (35)
            AddMeta(m, "KZ", "Kazakhstan", "Almaty", "Asia & Oceania", 43.24, 76.95, 5.0, false);
            AddMeta(m, "UZ", "Uzbekistan", "Tashkent", "Asia & Oceania", 41.30, 69.24, 5.0, false);
            AddMeta(m, "KG", "Kyrgyzstan", "Bishkek", "Asia & Oceania", 42.87, 74.57, 6.0, false);
            AddMeta(m, "TJ", "Tajikistan", "Dushanbe", "Asia & Oceania", 38.56, 68.77, 5.0, false);
            AddMeta(m, "TM", "Turkmenistan", "Ashgabat", "Asia & Oceania", 37.96, 58.33, 5.0, false);
            AddMeta(m, "AF", "Afghanistan", "Kabul", "Asia & Oceania", 34.56, 69.21, 4.5, false);
            AddMeta(m, "IN", "India", "Mumbai", "Asia & Oceania", 20.59, 78.96, 5.5, true);
            AddMeta(m, "PK", "Pakistan", "Karachi", "Asia & Oceania", 24.86, 67.00, 5.0, false);
            AddMeta(m, "BD", "Bangladesh", "Dhaka", "Asia & Oceania", 23.68, 90.35, 6.0, false);
            AddMeta(m, "LK", "Sri Lanka", "Colombo", "Asia & Oceania", 6.93, 79.86, 5.5, false);
            AddMeta(m, "NP", "Nepal", "Kathmandu", "Asia & Oceania", 27.72, 85.32, 5.75, false);
            AddMeta(m, "BT", "Bhutan", "Thimphu", "Asia & Oceania", 27.47, 89.64, 6.0, false);
            AddMeta(m, "MV", "Maldives", "Male", "Asia & Oceania", 3.20, 73.22, 5.0, false);
            AddMeta(m, "SG", "Singapore", "Singapore", "Asia & Oceania", 1.35, 103.82, 8.0, true);
            AddMeta(m, "TH", "Thailand", "Bangkok", "Asia & Oceania", 15.87, 100.99, 7.0, true);
            AddMeta(m, "VN", "Vietnam", "Ho Chi Minh City", "Asia & Oceania", 14.06, 108.28, 7.0, true);
            AddMeta(m, "KH", "Cambodia", "Phnom Penh", "Asia & Oceania", 12.57, 104.99, 7.0, false);
            AddMeta(m, "LA", "Laos", "Vientiane", "Asia & Oceania", 19.86, 102.50, 7.0, false);
            AddMeta(m, "MM", "Myanmar", "Yangon", "Asia & Oceania", 21.91, 95.96, 6.5, false);
            AddMeta(m, "ID", "Indonesia", "Jakarta", "Asia & Oceania", -0.79, 113.92, 7.0, true);
            AddMeta(m, "MY", "Malaysia", "Kuala Lumpur", "Asia & Oceania", 4.21, 101.98, 8.0, true);
            AddMeta(m, "PH", "Philippines", "Manila", "Asia & Oceania", 12.88, 121.77, 8.0, true);
            AddMeta(m, "BN", "Brunei", "Bandar Seri Begawan", "Asia & Oceania", 4.90, 114.94, 8.0, false);
            AddMeta(m, "TL", "Timor-Leste", "Dili", "Asia & Oceania", -8.56, 125.56, 9.0, false);
            AddMeta(m, "HK", "Hong Kong", "Hong Kong", "Asia & Oceania", 22.32, 114.17, 8.0, true);
            AddMeta(m, "MO", "Macau", "Macau", "Asia & Oceania", 22.20, 113.54, 8.0, false);
            AddMeta(m, "TW", "Taiwan", "Taipei", "Asia & Oceania", 23.70, 120.96, 8.0, true);
            AddMeta(m, "CN", "China", "Shanghai", "Asia & Oceania", 35.86, 104.20, 8.0, false);
            AddMeta(m, "MN", "Mongolia", "Ulaanbaatar", "Asia & Oceania", 47.92, 106.92, 8.0, false);
            AddMeta(m, "KR", "South Korea", "Seoul", "Asia & Oceania", 36.50, 127.80, 9.0, true);
            AddMeta(m, "JP", "Japan", "Tokyo", "Asia & Oceania", 36.20, 138.25, 9.0, true);
            AddMeta(m, "AU", "Australia", "Sydney", "Asia & Oceania", -25.27, 133.78, 10.0, true);
            AddMeta(m, "NZ", "New Zealand", "Auckland", "Asia & Oceania", -40.90, 174.89, 12.0, true);
            AddMeta(m, "FJ", "Fiji", "Suva", "Asia & Oceania", -18.14, 178.44, 12.0, false);
            AddMeta(m, "VU", "Vanuatu", "Port Vila", "Asia & Oceania", -15.38, 166.96, 11.0, false);

            // =================================================================
            // REMAINING 103 ISO-3166-1 TERRITORIES & STATES (Total: 250 ISO)
            // =================================================================

            // Americas Territories & Caribbean (21)
            AddMeta(m, "AG", "Antigua and Barbuda", "St. John's", "Americas", 17.12, -61.85, -4.0, false);
            AddMeta(m, "AI", "Anguilla", "The Valley", "Americas", 18.22, -63.06, -4.0, false);
            AddMeta(m, "BL", "Saint Barthelemy", "Gustavia", "Americas", 17.90, -62.85, -4.0, false);
            AddMeta(m, "BM", "Bermuda", "Hamilton", "Americas", 32.30, -64.78, -4.0, false);
            AddMeta(m, "DM", "Dominica", "Roseau", "Americas", 15.30, -61.39, -4.0, false);
            AddMeta(m, "FK", "Falkland Islands", "Stanley", "Americas", -51.70, -57.85, -3.0, false);
            AddMeta(m, "GF", "French Guiana", "Cayenne", "Americas", 4.94, -52.33, -3.0, false);
            AddMeta(m, "GL", "Greenland", "Nuuk", "Americas", 64.18, -51.72, -3.0, false);
            AddMeta(m, "GP", "Guadeloupe", "Basse-Terre", "Americas", 16.00, -61.73, -4.0, false);
            AddMeta(m, "GS", "South Georgia and the South Sandwich Islands", "King Edward Point", "Americas", -54.28, -36.51, -2.0, false);
            AddMeta(m, "KN", "Saint Kitts and Nevis", "Basseterre", "Americas", 17.30, -62.72, -4.0, false);
            AddMeta(m, "KY", "Cayman Islands", "George Town", "Americas", 19.31, -81.25, -5.0, false);
            AddMeta(m, "MF", "Saint Martin", "Marigot", "Americas", 18.07, -63.08, -4.0, false);
            AddMeta(m, "MQ", "Martinique", "Fort-de-France", "Americas", 14.61, -61.06, -4.0, false);
            AddMeta(m, "MS", "Montserrat", "Brades", "Americas", 16.79, -62.21, -4.0, false);
            AddMeta(m, "PM", "Saint Pierre and Miquelon", "Saint-Pierre", "Americas", 46.78, -56.18, -3.0, false);
            AddMeta(m, "SX", "Sint Maarten", "Philipsburg", "Americas", 18.03, -63.05, -4.0, false);
            AddMeta(m, "TC", "Turks and Caicos Islands", "Cockburn Town", "Americas", 21.46, -71.14, -5.0, false);
            AddMeta(m, "VC", "Saint Vincent and the Grenadines", "Kingstown", "Americas", 13.16, -61.22, -4.0, false);
            AddMeta(m, "VG", "British Virgin Islands", "Road Town", "Americas", 18.43, -64.62, -4.0, false);
            AddMeta(m, "VI", "U.S. Virgin Islands", "Charlotte Amalie", "Americas", 18.34, -64.93, -4.0, false);

            // EMEA European Microstates & Atlantic Territories (13)
            AddMeta(m, "AD", "Andorra", "Andorra la Vella", "EMEA", 42.51, 1.52, 1.0, false);
            AddMeta(m, "AX", "Aland Islands", "Mariehamn", "EMEA", 60.10, 19.93, 2.0, false);
            AddMeta(m, "BV", "Bouvet Island", "Bouvet", "EMEA", -54.42, 3.36, 1.0, false);
            AddMeta(m, "FO", "Faroe Islands", "Torshavn", "EMEA", 62.01, -6.77, 0.0, false);
            AddMeta(m, "GG", "Guernsey", "St. Peter Port", "EMEA", 49.46, -2.54, 0.0, false);
            AddMeta(m, "GI", "Gibraltar", "Gibraltar", "EMEA", 36.14, -5.35, 1.0, false);
            AddMeta(m, "IM", "Isle of Man", "Douglas", "EMEA", 54.15, -4.48, 0.0, false);
            AddMeta(m, "JE", "Jersey", "Saint Helier", "EMEA", 49.19, -2.10, 0.0, false);
            AddMeta(m, "LI", "Liechtenstein", "Vaduz", "EMEA", 47.14, 9.52, 1.0, false);
            AddMeta(m, "MC", "Monaco", "Monaco", "EMEA", 43.73, 7.42, 1.0, false);
            AddMeta(m, "SJ", "Svalbard and Jan Mayen", "Longyearbyen", "EMEA", 78.22, 15.63, 1.0, false);
            AddMeta(m, "SM", "San Marino", "San Marino", "EMEA", 43.94, 12.46, 1.0, false);
            AddMeta(m, "VA", "Vatican City", "Vatican City", "EMEA", 41.90, 12.45, 1.0, false);

            // EMEA Africa, Indian Ocean & South Atlantic (41)
            AddMeta(m, "BF", "Burkina Faso", "Ouagadougou", "EMEA", 12.37, -1.52, 0.0, false);
            AddMeta(m, "BI", "Burundi", "Gitega", "EMEA", -3.43, 29.93, 2.0, false);
            AddMeta(m, "BJ", "Benin", "Porto-Novo", "EMEA", 6.50, 2.63, 1.0, false);
            AddMeta(m, "BW", "Botswana", "Gaborone", "EMEA", -24.63, 25.92, 2.0, false);
            AddMeta(m, "CD", "DR Congo", "Kinshasa", "EMEA", -4.32, 15.31, 1.0, false);
            AddMeta(m, "CF", "Central African Republic", "Bangui", "EMEA", 4.39, 18.56, 1.0, false);
            AddMeta(m, "CG", "Republic of the Congo", "Brazzaville", "EMEA", -4.27, 15.28, 1.0, false);
            AddMeta(m, "CV", "Cabo Verde", "Praia", "EMEA", 14.93, -23.51, -1.0, false);
            AddMeta(m, "DJ", "Djibouti", "Djibouti", "EMEA", 11.59, 43.15, 3.0, false);
            AddMeta(m, "EH", "Western Sahara", "Laayoune", "EMEA", 27.15, -13.20, 1.0, false);
            AddMeta(m, "ER", "Eritrea", "Asmara", "EMEA", 15.32, 38.93, 3.0, false);
            AddMeta(m, "GA", "Gabon", "Libreville", "EMEA", 0.42, 9.47, 1.0, false);
            AddMeta(m, "GM", "Gambia", "Banjul", "EMEA", 13.45, -16.58, 0.0, false);
            AddMeta(m, "GN", "Guinea", "Conakry", "EMEA", 9.64, -13.58, 0.0, false);
            AddMeta(m, "GQ", "Equatorial Guinea", "Malabo", "EMEA", 3.75, 8.78, 1.0, false);
            AddMeta(m, "GW", "Guinea-Bissau", "Bissau", "EMEA", 11.86, -15.60, 0.0, false);
            AddMeta(m, "KM", "Comoros", "Moroni", "EMEA", -11.70, 43.25, 3.0, false);
            AddMeta(m, "LR", "Liberia", "Monrovia", "EMEA", 6.30, -10.80, 0.0, false);
            AddMeta(m, "LS", "Lesotho", "Maseru", "EMEA", -29.32, 27.48, 2.0, false);
            AddMeta(m, "MG", "Madagascar", "Antananarivo", "EMEA", -18.88, 47.51, 3.0, false);
            AddMeta(m, "ML", "Mali", "Bamako", "EMEA", 12.64, -8.00, 0.0, false);
            AddMeta(m, "MR", "Mauritania", "Nouakchott", "EMEA", 18.07, -15.96, 0.0, false);
            AddMeta(m, "MU", "Mauritius", "Port Louis", "EMEA", -20.16, 57.50, 4.0, false);
            AddMeta(m, "MW", "Malawi", "Lilongwe", "EMEA", -13.96, 33.77, 2.0, false);
            AddMeta(m, "NA", "Namibia", "Windhoek", "EMEA", -22.56, 17.07, 2.0, false);
            AddMeta(m, "NE", "Niger", "Niamey", "EMEA", 13.51, 2.13, 1.0, false);
            AddMeta(m, "RE", "Reunion", "Saint-Denis", "EMEA", -20.88, 55.45, 4.0, false);
            AddMeta(m, "RW", "Rwanda", "Kigali", "EMEA", -1.94, 30.06, 2.0, false);
            AddMeta(m, "SC", "Seychelles", "Victoria", "EMEA", -4.62, 55.45, 4.0, false);
            AddMeta(m, "SD", "Sudan", "Khartoum", "EMEA", 15.50, 32.56, 2.0, false);
            AddMeta(m, "SH", "Saint Helena", "Jamestown", "EMEA", -15.93, -5.72, 0.0, false);
            AddMeta(m, "SL", "Sierra Leone", "Freetown", "EMEA", 8.48, -13.23, 0.0, false);
            AddMeta(m, "SO", "Somalia", "Mogadishu", "EMEA", 2.05, 45.32, 3.0, false);
            AddMeta(m, "SS", "South Sudan", "Juba", "EMEA", 4.86, 31.57, 2.0, false);
            AddMeta(m, "ST", "Sao Tome and Principe", "Sao Tome", "EMEA", 0.34, 6.73, 0.0, false);
            AddMeta(m, "SZ", "Eswatini", "Mbabane", "EMEA", -26.31, 31.14, 2.0, false);
            AddMeta(m, "TD", "Chad", "N'Djamena", "EMEA", 12.13, 15.05, 1.0, false);
            AddMeta(m, "TF", "French Southern Territories", "Port-aux-Francais", "EMEA", -49.35, 70.22, 5.0, false);
            AddMeta(m, "TG", "Togo", "Lome", "EMEA", 6.13, 1.22, 0.0, false);
            AddMeta(m, "YT", "Mayotte", "Mamoudzou", "EMEA", -12.78, 45.23, 3.0, false);
            AddMeta(m, "ZM", "Zambia", "Lusaka", "EMEA", -15.39, 28.32, 2.0, false);

            // Asia, Pacific Islands & Antarctica Territories (28)
            AddMeta(m, "AQ", "Antarctica", "McMurdo Station", "Asia & Oceania", -77.85, 166.67, 12.0, false);
            AddMeta(m, "AS", "American Samoa", "Pago Pago", "Asia & Oceania", -14.28, -170.70, -11.0, false);
            AddMeta(m, "CC", "Cocos Islands", "West Island", "Asia & Oceania", -12.19, 96.83, 6.5, false);
            AddMeta(m, "CK", "Cook Islands", "Avarua", "Asia & Oceania", -21.21, -159.78, -10.0, false);
            AddMeta(m, "CX", "Christmas Island", "Flying Fish Cove", "Asia & Oceania", -10.42, 105.68, 7.0, false);
            AddMeta(m, "FM", "Micronesia", "Palikir", "Asia & Oceania", 6.92, 158.16, 11.0, false);
            AddMeta(m, "GU", "Guam", "Hagatna", "Asia & Oceania", 13.48, 144.75, 10.0, false);
            AddMeta(m, "HM", "Heard Island and McDonald Islands", "Atlas Cove", "Asia & Oceania", -53.08, 73.50, 5.0, false);
            AddMeta(m, "IO", "British Indian Ocean Territory", "Diego Garcia", "Asia & Oceania", -7.32, 72.42, 6.0, false);
            AddMeta(m, "KI", "Kiribati", "South Tarawa", "Asia & Oceania", 1.33, 172.98, 12.0, false);
            AddMeta(m, "KP", "North Korea", "Pyongyang", "Asia & Oceania", 39.04, 125.76, 9.0, false);
            AddMeta(m, "MH", "Marshall Islands", "Majuro", "Asia & Oceania", 7.09, 171.38, 12.0, false);
            AddMeta(m, "MP", "Northern Mariana Islands", "Saipan", "Asia & Oceania", 15.18, 145.75, 10.0, false);
            AddMeta(m, "NC", "New Caledonia", "Noumea", "Asia & Oceania", -22.28, 166.46, 11.0, false);
            AddMeta(m, "NF", "Norfolk Island", "Kingston", "Asia & Oceania", -29.05, 167.96, 11.0, false);
            AddMeta(m, "NR", "Nauru", "Yaren", "Asia & Oceania", -0.55, 166.92, 12.0, false);
            AddMeta(m, "NU", "Niue", "Alofi", "Asia & Oceania", -19.06, -169.92, -11.0, false);
            AddMeta(m, "PF", "French Polynesia", "Papeete", "Asia & Oceania", -17.54, -149.57, -10.0, false);
            AddMeta(m, "PG", "Papua New Guinea", "Port Moresby", "Asia & Oceania", -9.44, 147.18, 10.0, false);
            AddMeta(m, "PN", "Pitcairn Islands", "Adamstown", "Asia & Oceania", -25.07, -130.10, -8.0, false);
            AddMeta(m, "PW", "Palau", "Ngerulmud", "Asia & Oceania", 7.50, 134.62, 9.0, false);
            AddMeta(m, "SB", "Solomon Islands", "Honiara", "Asia & Oceania", -9.43, 159.95, 11.0, false);
            AddMeta(m, "TK", "Tokelau", "Fakaofo", "Asia & Oceania", -9.38, -171.22, 13.0, false);
            AddMeta(m, "TO", "Tonga", "Nuku'alofa", "Asia & Oceania", -21.14, -175.20, 13.0, false);
            AddMeta(m, "TV", "Tuvalu", "Funafuti", "Asia & Oceania", -8.52, 179.20, 12.0, false);
            AddMeta(m, "UM", "U.S. Minor Outlying Islands", "Wake Island", "Asia & Oceania", 19.28, 166.65, 12.0, false);
            AddMeta(m, "WF", "Wallis and Futuna", "Mata-Utu", "Asia & Oceania", -13.28, -176.17, 12.0, false);
            AddMeta(m, "WS", "Samoa", "Apia", "Asia & Oceania", -13.83, -171.76, 13.0, false);

            return m;
        }

        public static int GetShihabCatalogCountryCount()
        {
            int count = 0;
            foreach (string key in ShihabCountryTable.Keys)
            {
                if (!string.Equals(key, "UK", StringComparison.OrdinalIgnoreCase))
                {
                    count++;
                }
            }
            return count;
        }

        public static bool IsKnownShihabCountryCode(string countryShort)
        {
            if (string.IsNullOrWhiteSpace(countryShort))
            {
                return false;
            }
            return ShihabCountryTable.ContainsKey(countryShort.Trim());
        }

        public static bool HasShihabStreamingBadge(string countryShort)
        {
            ShihabCountryMeta meta;
            if (!string.IsNullOrWhiteSpace(countryShort) && ShihabCountryTable.TryGetValue(countryShort.Trim(), out meta))
            {
                return meta.HasStreamingBadge;
            }
            return false;
        }

        public static void ResolveShihabCountryCoordinates(string countryShort, out double lat, out double lon)
        {
            ShihabCountryMeta meta;
            if (!string.IsNullOrWhiteSpace(countryShort) && ShihabCountryTable.TryGetValue(countryShort.Trim(), out meta))
            {
                lat = meta.Lat;
                lon = meta.Lon;
                return;
            }
            lat = 38.90;
            lon = -97.00;
        }

        public static string ResolveShihabCountryCity(string countryShort)
        {
            ShihabCountryMeta meta;
            if (!string.IsNullOrWhiteSpace(countryShort) && ShihabCountryTable.TryGetValue(countryShort.Trim(), out meta))
            {
                return meta.City;
            }
            return "Global Gateway";
        }

        public static string ResolveShihabCountryRegion(string countryShort)
        {
            ShihabCountryMeta meta;
            if (!string.IsNullOrWhiteSpace(countryShort) && ShihabCountryTable.TryGetValue(countryShort.Trim(), out meta))
            {
                return meta.Region;
            }
            return "Global";
        }

        public static double ResolveShihabCountryUtcOffsetHours(string countryShort)
        {
            ShihabCountryMeta meta;
            if (!string.IsNullOrWhiteSpace(countryShort) && ShihabCountryTable.TryGetValue(countryShort.Trim(), out meta))
            {
                return meta.UtcOffset;
            }
            return 0.0;
        }

        public static string FormatShihabCountryLocalClock(string countryShort, DateTime utcNow)
        {
            double offsetHours = ResolveShihabCountryUtcOffsetHours(countryShort);
            DateTime local = utcNow.AddMinutes(offsetHours * 60.0);
            int totalMins = (int)Math.Round(Math.Abs(offsetHours) * 60.0);
            int oh = totalMins / 60;
            int om = totalMins % 60;
            string sign = offsetHours >= 0.0 ? "+" : "-";
            return string.Format(
                CultureInfo.InvariantCulture,
                "{0:HH:mm} (UTC{1}{2:00}:{3:00})",
                local,
                sign,
                oh,
                om);
        }

        public static string NormalizeShihabCountryTitle(string rawTitle, string countryShort)
        {
            string cc = (countryShort ?? string.Empty).Trim().ToUpperInvariant();
            if (cc == "UK") cc = "GB";

            ShihabCountryMeta meta;
            if (!string.IsNullOrEmpty(cc) && ShihabCountryTable.TryGetValue(cc, out meta))
            {
                return meta.Name;
            }

            if (string.IsNullOrWhiteSpace(rawTitle))
            {
                return "Global Relay";
            }

            string t = rawTitle.Trim();
            int paren = t.IndexOf('(');
            if (paren > 1)
            {
                t = t.Substring(0, paren).Trim();
            }

            if (string.Equals(t, "Korea Republic of", StringComparison.OrdinalIgnoreCase)) return "South Korea";
            if (string.Equals(t, "Russian Federation", StringComparison.OrdinalIgnoreCase)) return "Russia";
            if (string.Equals(t, "Viet Nam", StringComparison.OrdinalIgnoreCase)) return "Vietnam";
            if (string.Equals(t, "Lao People's Democratic Republic", StringComparison.OrdinalIgnoreCase)) return "Laos";
            if (string.Equals(t, "Moldova Republic of", StringComparison.OrdinalIgnoreCase)) return "Moldova";
            if (string.Equals(t, "Iran", StringComparison.OrdinalIgnoreCase)) return "Iran";
            if (string.Equals(t, "Czechia", StringComparison.OrdinalIgnoreCase)) return "Czech Republic";
            if (string.Equals(t, "Turkiye", StringComparison.OrdinalIgnoreCase)) return "Turkey";
            return t;
        }

        public static string LookupShihabCountryCodeByName(string countryName)
        {
            if (string.IsNullOrWhiteSpace(countryName))
            {
                return "ZZ";
            }
            string rawTrim = countryName.Trim();
            string clean = NormalizeShihabCountryTitle(rawTrim, null);

            // Pass 1: exact country title match
            foreach (KeyValuePair<string, ShihabCountryMeta> kv in ShihabCountryTable)
            {
                if (string.Equals(kv.Key, "UK", StringComparison.OrdinalIgnoreCase)) continue;
                if (string.Equals(kv.Value.Name, clean, StringComparison.OrdinalIgnoreCase) ||
                    string.Equals(kv.Value.Name, rawTrim, StringComparison.OrdinalIgnoreCase))
                {
                    return kv.Key;
                }
            }

            // Pass 2: longest word-boundary substring match (prevents "Oman" matching "Romania" or "Niger" matching "Nigeria")
            string bestCode = "ZZ";
            int bestLen = 0;
            foreach (KeyValuePair<string, ShihabCountryMeta> kv in ShihabCountryTable)
            {
                if (string.Equals(kv.Key, "UK", StringComparison.OrdinalIgnoreCase)) continue;
                string name = kv.Value.Name;
                if (name.Length <= bestLen) continue;
                int idx = rawTrim.IndexOf(name, StringComparison.OrdinalIgnoreCase);
                if (idx >= 0)
                {
                    bool leftOk = idx == 0 || !char.IsLetter(rawTrim[idx - 1]);
                    int endIdx = idx + name.Length;
                    bool rightOk = endIdx >= rawTrim.Length || !char.IsLetter(rawTrim[endIdx]);
                    if (leftOk && rightOk)
                    {
                        bestCode = kv.Key;
                        bestLen = name.Length;
                    }
                }
            }
            return bestCode;
        }

        public static bool TryDecodeShihabOpenVpnConfig(ShihabVpnServerNode node, out string ovpnText)
        {
            ovpnText = string.Empty;
            if (node == null)
            {
                return false;
            }

            if (node.Protocol == ShihabVpnProtocol.OpenVpn && !string.IsNullOrWhiteSpace(node.RawConfigProfile))
            {
                ovpnText = node.RawConfigProfile;
                return true;
            }

            if (!string.IsNullOrWhiteSpace(node.OpenVpnConfigBase64))
            {
                try
                {
                    byte[] raw = Convert.FromBase64String(node.OpenVpnConfigBase64.Trim());
                    string decoded = Encoding.UTF8.GetString(raw);
                    if (!string.IsNullOrWhiteSpace(decoded) &&
                        decoded.IndexOf("remote ", StringComparison.OrdinalIgnoreCase) >= 0)
                    {
                        ovpnText = decoded;
                        return true;
                    }
                }
                catch
                {
                }
            }

            return false;
        }

        public static void TryExtractOpenVpnTransportFromBase64(
            string ovpnBase64,
            out bool isTcpTransport,
            out int remotePort)
        {
            isTcpTransport = false;
            remotePort = 0;
            if (string.IsNullOrWhiteSpace(ovpnBase64))
            {
                return;
            }

            try
            {
                byte[] bytes = Convert.FromBase64String(ovpnBase64.Trim());
                string text = Encoding.UTF8.GetString(bytes);
                using (StringReader sr = new StringReader(text))
                {
                    string line;
                    while ((line = sr.ReadLine()) != null)
                    {
                        string c = line.Trim();
                        if (string.IsNullOrEmpty(c) || c.StartsWith("#") || c.StartsWith(";"))
                        {
                            continue;
                        }
                        if (c.StartsWith("proto ", StringComparison.OrdinalIgnoreCase) ||
                            c.StartsWith("proto\t", StringComparison.OrdinalIgnoreCase))
                        {
                            isTcpTransport = c.IndexOf("tcp", StringComparison.OrdinalIgnoreCase) >= 0;
                        }
                        else if (c.StartsWith("remote ", StringComparison.OrdinalIgnoreCase) ||
                                 c.StartsWith("remote\t", StringComparison.OrdinalIgnoreCase))
                        {
                            string[] parts = c.Split(new char[] { ' ', '\t' }, StringSplitOptions.RemoveEmptyEntries);
                            if (parts.Length >= 3)
                            {
                                int p;
                                if (int.TryParse(parts[2], NumberStyles.Integer, CultureInfo.InvariantCulture, out p) && p > 0 && p <= 65535)
                                {
                                    remotePort = p;
                                }
                            }
                        }
                    }
                }
            }
            catch
            {
            }
        }

        public static List<ShihabVpnServerNode> ParseShihabVpnGateCsv(string rawCsv)
        {
            List<ShihabVpnServerNode> results = new List<ShihabVpnServerNode>();
            if (string.IsNullOrWhiteSpace(rawCsv))
            {
                return results;
            }

            using (StringReader reader = new StringReader(rawCsv))
            {
                string line;
                bool headerSeen = false;
                while ((line = reader.ReadLine()) != null)
                {
                    string trimmed = line.Trim();
                    if (string.IsNullOrEmpty(trimmed) || trimmed.StartsWith("*"))
                    {
                        continue;
                    }
                    if (!headerSeen && trimmed.StartsWith("#HostName", StringComparison.OrdinalIgnoreCase))
                    {
                        headerSeen = true;
                        continue;
                    }
                    if (trimmed.StartsWith("#"))
                    {
                        continue;
                    }

                    List<string> cols = SplitShihabCsvLine(line);
                    if (cols.Count < 14)
                    {
                        continue;
                    }

                    string hostShort = cols[0].Trim();
                    string ip = cols[1].Trim();
                    if (string.IsNullOrEmpty(hostShort) || string.IsNullOrEmpty(ip))
                    {
                        continue;
                    }

                    long score = ParseLongSafe(cols[2]);
                    int pingMs = ParseIntSafe(cols[3]);
                    long speedBps = ParseLongSafe(cols[4]);
                    string countryShort = cols[6].Trim().ToUpperInvariant();
                    if (countryShort == "UK") countryShort = "GB";
                    string countryLong = NormalizeShihabCountryTitle(cols[5], countryShort);
                    int sessions = ParseIntSafe(cols[7]);
                    string operatorName = cols[12].Trim();
                    string ovpnB64 = cols.Count > 14 ? cols[14].Trim() : string.Empty;

                    // Extract true SoftEther TLS/MS-SSTP TCP listener port from embedded OpenVPN config!
                    bool isTcpOvpn;
                    int extractedPort;
                    TryExtractOpenVpnTransportFromBase64(ovpnB64, out isTcpOvpn, out extractedPort);
                    int sstpPort = (isTcpOvpn && extractedPort > 0) ? extractedPort : 443;

                    double lat, lon;
                    ResolveShihabCountryCoordinates(countryShort, out lat, out lon);

                    int loadPct = 8;
                    if (sessions > 0)
                    {
                        loadPct = Math.Min(96, Math.Max(5, (int)Math.Round((sessions / 220.0) * 100.0)));
                    }

                    string bareHost;
                    int parsedInlinePort;
                    ParseHostAndPort(hostShort, sstpPort, out bareHost, out parsedInlinePort);
                    if (bareHost.IndexOf('.') < 0)
                    {
                        bareHost = bareHost + ".opengw.net";
                    }

                    string ccFinal = string.IsNullOrEmpty(countryShort) ? "ZZ" : countryShort;

                    ShihabVpnServerNode node = new ShihabVpnServerNode();
                    node.Id = "pub_" + bareHost.ToLowerInvariant() + "_" + parsedInlinePort;
                    node.SourceKind = ShihabServerSourceKind.PublicOpenRelay;
                    node.Protocol = ShihabVpnProtocol.AutoSstp;
                    node.HostName = hostShort;
                    node.SstpEndpoint = bareHost;
                    node.IpAddress = ip;
                    node.Port = parsedInlinePort;
                    node.CountryLong = countryLong;
                    node.CountryShort = ccFinal;
                    node.CityName = ResolveShihabCountryCity(ccFinal);
                    node.RegionGroup = ResolveShihabCountryRegion(ccFinal);
                    node.DisplayName = string.Format("{0} ({1})", node.CountryLong, hostShort);
                    node.PingMs = pingMs > 0 ? pingMs : 45;
                    node.SpeedBps = speedBps;
                    node.ActiveSessions = sessions;
                    node.LoadPercent = loadPct;
                    node.Score = score;
                    node.OperatorName = operatorName;
                    node.Latitude = lat;
                    node.Longitude = lon;
                    node.Username = "vpn";
                    node.OpenVpnConfigBase64 = ovpnB64;
                    node.IsTcp443Reachable = isTcpOvpn;
                    node.WasProbed = isTcpOvpn;

                    results.Add(node);
                }
            }

            return results;
        }

        public static List<ShihabVpnServerNode> ParseShihabVpnGateHtmlTable(string html)
        {
            List<ShihabVpnServerNode> list = new List<ShihabVpnServerNode>();
            if (string.IsNullOrWhiteSpace(html))
            {
                return list;
            }

            MatchCollection rows = Regex.Matches(html, @"(?s)<tr[^>]*>(.*?)</tr>");
            for (int i = 0; i < rows.Count; i++)
            {
                string r = rows[i].Groups[1].Value;
                if (r.IndexOf("SSTP Hostname", StringComparison.OrdinalIgnoreCase) < 0)
                {
                    continue;
                }

                Match flagM = Regex.Match(r, @"flags/([A-Za-z]{2})\.png[^>]*><br\s*/?>([^<]+)</td>", RegexOptions.IgnoreCase);
                Match sstpM = Regex.Match(r, @"SSTP Hostname\s*:<br\s*/?><b><span[^>]*>([^<]+)</span>", RegexOptions.IgnoreCase);
                if (!flagM.Success || !sstpM.Success)
                {
                    continue;
                }

                string cc = flagM.Groups[1].Value.Trim().ToUpperInvariant();
                if (cc == "UK") cc = "GB";
                string countryTitle = NormalizeShihabCountryTitle(flagM.Groups[2].Value, cc);
                string rawSstp = sstpM.Groups[1].Value.Trim();

                string bareHost;
                int sstpPort;
                ParseHostAndPort(rawSstp, 443, out bareHost, out sstpPort);
                if (string.IsNullOrEmpty(bareHost))
                {
                    continue;
                }

                Match ipM = Regex.Match(r, @"\b(\d{1,3}(?:\.\d{1,3}){3})\b");
                string ip = ipM.Success ? ipM.Groups[1].Value : bareHost;

                Match mbpsM = Regex.Match(r, @"([\d\.]+)\s*Mbps", RegexOptions.IgnoreCase);
                double mbps = 45.0;
                if (mbpsM.Success)
                {
                    double.TryParse(mbpsM.Groups[1].Value, NumberStyles.Float, CultureInfo.InvariantCulture, out mbps);
                }

                Match pingM = Regex.Match(r, @"Ping:\s*<b>(\d+)\s*ms</b>", RegexOptions.IgnoreCase);
                int ping = pingM.Success ? ParseIntSafe(pingM.Groups[1].Value) : 28;

                Match sessM = Regex.Match(r, @"(\d+)\s*sessions", RegexOptions.IgnoreCase);
                int sessions = sessM.Success ? ParseIntSafe(sessM.Groups[1].Value) : 12;

                bool hasL2tp = r.IndexOf("howto_l2tp.aspx", StringComparison.OrdinalIgnoreCase) >= 0;

                double lat, lon;
                ResolveShihabCountryCoordinates(cc, out lat, out lon);

                string shortLabel = bareHost.EndsWith(".opengw.net", StringComparison.OrdinalIgnoreCase)
                    ? bareHost.Substring(0, bareHost.Length - ".opengw.net".Length)
                    : bareHost;

                ShihabVpnServerNode node = new ShihabVpnServerNode();
                node.Id = "pub_" + bareHost.ToLowerInvariant() + "_" + sstpPort;
                node.SourceKind = ShihabServerSourceKind.PublicOpenRelay;
                node.Protocol = ShihabVpnProtocol.AutoSstp;
                node.HostName = shortLabel;
                node.SstpEndpoint = bareHost;
                node.IpAddress = ip;
                node.Port = sstpPort;
                node.CountryShort = cc;
                node.CountryLong = countryTitle;
                node.CityName = ResolveShihabCountryCity(cc);
                node.RegionGroup = ResolveShihabCountryRegion(cc);
                node.DisplayName = string.Format("{0} ({1})", countryTitle, shortLabel);
                node.PingMs = ping > 0 ? ping : 28;
                node.SpeedBps = (long)(mbps * 1000000.0);
                node.ActiveSessions = sessions;
                node.LoadPercent = Math.Min(95, Math.Max(5, (int)Math.Round((sessions / 220.0) * 100.0)));
                node.Latitude = lat;
                node.Longitude = lon;
                node.Username = "vpn";
                node.SupportsL2tpIpsec = hasL2tp;
                node.IsTcp443Reachable = true;
                node.WasProbed = true;
                node.IsLocallyProbed = false;
                node.IsSstpVerified = false;
                list.Add(node);
            }

            return list;
        }

        public static List<ShihabVpnServerNode> ParseShihabGlobalPoolJson(string poolJson)
        {
            List<ShihabVpnServerNode> list = new List<ShihabVpnServerNode>();
            if (string.IsNullOrWhiteSpace(poolJson))
            {
                return list;
            }

            try
            {
                JavaScriptSerializer ser = new JavaScriptSerializer();
                ser.MaxJsonLength = 36 * 1024 * 1024;
                Dictionary<string, object> root = ser.DeserializeObject(poolJson) as Dictionary<string, object>;
                if (root == null || !root.ContainsKey("servers"))
                {
                    return list;
                }

                IEnumerable serversEnum = root["servers"] as IEnumerable;
                if (serversEnum == null)
                {
                    return list;
                }

                foreach (object rawObj in serversEnum)
                {
                    Dictionary<string, object> s = rawObj as Dictionary<string, object>;
                    if (s == null) continue;

                    string hostShort = GetDictString(s, "hostname");
                    string ip = GetDictString(s, "ip");
                    string cc = GetDictString(s, "country_code").ToUpperInvariant();
                    if (cc == "UK") cc = "GB";
                    if (string.IsNullOrEmpty(hostShort) || string.IsNullOrEmpty(cc))
                    {
                        continue;
                    }

                    bool tcpReachable = false;
                    int resolvedPort = 443;
                    int probeConnectMs = 0;

                    if (s.ContainsKey("tcp_probe") && s["tcp_probe"] is Dictionary<string, object>)
                    {
                        Dictionary<string, object> tp = (Dictionary<string, object>)s["tcp_probe"];
                        string status = GetDictString(tp, "status");
                        if (string.Equals(status, "reachable", StringComparison.OrdinalIgnoreCase))
                        {
                            tcpReachable = true;
                            probeConnectMs = GetDictInt(tp, "connect_ms");
                            if (tp.ContainsKey("connected_endpoint") && tp["connected_endpoint"] is Dictionary<string, object>)
                            {
                                Dictionary<string, object> cep = (Dictionary<string, object>)tp["connected_endpoint"];
                                int cp = GetDictInt(cep, "port");
                                if (cp > 0 && cp <= 65535)
                                {
                                    resolvedPort = cp;
                                }
                                string cip = GetDictString(cep, "ip");
                                if (!string.IsNullOrEmpty(cip))
                                {
                                    ip = cip;
                                }
                            }
                        }
                    }

                    if (!tcpReachable && s.ContainsKey("probe_targets") && s["probe_targets"] is IEnumerable)
                    {
                        foreach (object ptObj in (IEnumerable)s["probe_targets"])
                        {
                            Dictionary<string, object> pt = ptObj as Dictionary<string, object>;
                            if (pt != null)
                            {
                                int p = GetDictInt(pt, "port");
                                if (p > 0 && p <= 65535)
                                {
                                    resolvedPort = p;
                                    break;
                                }
                            }
                        }
                    }

                    // For huge mega-hubs (JP / KR / RU / TH / VN), keep only verified TCP-reachable nodes so quality stays high.
                    // For underrepresented countries, also keep unprobed candidates so the engine can test SoftEther ports 443/995/5555 on demand.
                    if (!tcpReachable && (cc == "JP" || cc == "KR" || cc == "RU" || cc == "TH" || cc == "VN"))
                    {
                        continue;
                    }

                    string bareHost;
                    int finalPort;
                    ParseHostAndPort(hostShort, resolvedPort, out bareHost, out finalPort);
                    if (bareHost.IndexOf('.') < 0)
                    {
                        bareHost = bareHost + ".opengw.net";
                    }

                    string countryLong = NormalizeShihabCountryTitle(GetDictString(s, "country_name"), cc);
                    int pingMs = GetDictInt(s, "ping_ms");
                    if (pingMs <= 0 && probeConnectMs > 0) pingMs = probeConnectMs;
                    if (pingMs <= 0) pingMs = 35;

                    long speedBps = GetDictLong(s, "speed_bps");
                    int sessions = GetDictInt(s, "num_vpn_sessions");
                    long score = GetDictLong(s, "score");

                    double lat, lon;
                    ResolveShihabCountryCoordinates(cc, out lat, out lon);

                    ShihabVpnServerNode node = new ShihabVpnServerNode();
                    node.Id = "pub_" + bareHost.ToLowerInvariant() + "_" + finalPort;
                    node.SourceKind = ShihabServerSourceKind.PublicOpenRelay;
                    node.Protocol = ShihabVpnProtocol.AutoSstp;
                    node.HostName = hostShort;
                    node.SstpEndpoint = bareHost;
                    node.IpAddress = string.IsNullOrEmpty(ip) ? bareHost : ip;
                    node.Port = finalPort;
                    node.CountryShort = cc;
                    node.CountryLong = countryLong;
                    node.CityName = ResolveShihabCountryCity(cc);
                    node.RegionGroup = ResolveShihabCountryRegion(cc);
                    node.DisplayName = string.Format("{0} ({1})", countryLong, hostShort);
                    node.PingMs = pingMs;
                    node.SpeedBps = speedBps > 0 ? speedBps : 45000000L;
                    node.ActiveSessions = sessions;
                    node.LoadPercent = sessions > 0 ? Math.Min(95, Math.Max(5, (int)Math.Round((sessions / 220.0) * 100.0))) : 10;
                    node.Score = score;
                    node.Latitude = lat;
                    node.Longitude = lon;
                    node.Username = "vpn";
                    node.IsTcp443Reachable = tcpReachable;
                    node.WasProbed = tcpReachable;
                    node.IsLocallyProbed = false;
                    node.IsSstpVerified = false;

                    list.Add(node);
                }
            }
            catch
            {
            }

            return list;
        }

        public static List<ShihabVpnServerNode> ParseShihabSstpSubscriptionFeed(string feedText)
        {
            List<ShihabVpnServerNode> list = new List<ShihabVpnServerNode>();
            if (string.IsNullOrWhiteSpace(feedText))
            {
                return list;
            }

            using (StringReader sr = new StringReader(feedText))
            {
                string line;
                while ((line = sr.ReadLine()) != null)
                {
                    string t = line.Trim();
                    if (string.IsNullOrEmpty(t) || t.StartsWith("#"))
                    {
                        continue;
                    }

                    // Format A: sstp://vpn:vpn@vpn924983651.opengw.net:1442#US
                    if (t.StartsWith("sstp://", StringComparison.OrdinalIgnoreCase))
                    {
                        int atIdx = t.IndexOf('@');
                        int hashIdx = t.LastIndexOf('#');
                        if (atIdx > 0 && hashIdx > atIdx)
                        {
                            string hostPort = t.Substring(atIdx + 1, hashIdx - atIdx - 1).Trim();
                            string cc = t.Substring(hashIdx + 1).Trim().ToUpperInvariant();
                            if (cc == "UK") cc = "GB";
                            string bareHost;
                            int port;
                            ParseHostAndPort(hostPort, 443, out bareHost, out port);
                            if (!string.IsNullOrEmpty(bareHost) && bareHost.IndexOf(".opengw.net", StringComparison.OrdinalIgnoreCase) >= 0)
                            {
                                string countryTitle = NormalizeShihabCountryTitle(null, cc);
                                double lat, lon;
                                ResolveShihabCountryCoordinates(cc, out lat, out lon);
                                string shortH = bareHost.Substring(0, bareHost.Length - ".opengw.net".Length);

                                ShihabVpnServerNode n = new ShihabVpnServerNode();
                                n.Id = "pub_" + bareHost.ToLowerInvariant() + "_" + port;
                                n.SourceKind = ShihabServerSourceKind.PublicOpenRelay;
                                n.Protocol = ShihabVpnProtocol.AutoSstp;
                                n.HostName = shortH;
                                n.SstpEndpoint = bareHost;
                                n.IpAddress = bareHost;
                                n.Port = port;
                                n.CountryShort = cc;
                                n.CountryLong = countryTitle;
                                n.CityName = ResolveShihabCountryCity(cc);
                                n.RegionGroup = ResolveShihabCountryRegion(cc);
                                n.DisplayName = string.Format("{0} ({1})", countryTitle, shortH);
                                n.PingMs = 30;
                                n.SpeedBps = 65000000L;
                                n.LoadPercent = 12;
                                n.Latitude = lat;
                                n.Longitude = lon;
                                n.Username = "vpn";
                                n.IsTcp443Reachable = true;
                                n.WasProbed = true;
                                n.IsLocallyProbed = false;
                                n.IsSstpVerified = false;
                                list.Add(n);
                            }
                        }
                        continue;
                    }

                    // Format B: mehdihoore sstps.csv -> idx,country,ddns_ip,ping,sstp,server,port
                    if (t.IndexOf(".opengw.net", StringComparison.OrdinalIgnoreCase) >= 0 && t.IndexOf(',') >= 0)
                    {
                        List<string> cols = SplitShihabCsvLine(t);
                        if (cols.Count >= 6)
                        {
                            string rawCountry = cols[1].Trim();
                            string cc = LookupShihabCountryCodeByName(rawCountry);
                            if (cc == "ZZ") continue;
                            string sstpCol = cols[4].Trim();
                            string bareHost;
                            int port;
                            ParseHostAndPort(sstpCol, 443, out bareHost, out port);
                            if (!string.IsNullOrEmpty(bareHost) && bareHost.IndexOf('.') >= 0)
                            {
                                string countryTitle = NormalizeShihabCountryTitle(rawCountry, cc);
                                Match ipM = Regex.Match(cols[2], @"(\d{1,3}(?:\.\d{1,3}){3})");
                                double lat, lon;
                                ResolveShihabCountryCoordinates(cc, out lat, out lon);
                                string shortH = bareHost.EndsWith(".opengw.net", StringComparison.OrdinalIgnoreCase)
                                    ? bareHost.Substring(0, bareHost.Length - ".opengw.net".Length)
                                    : bareHost;

                                ShihabVpnServerNode n = new ShihabVpnServerNode();
                                n.Id = "pub_" + bareHost.ToLowerInvariant() + "_" + port;
                                n.SourceKind = ShihabServerSourceKind.PublicOpenRelay;
                                n.Protocol = ShihabVpnProtocol.AutoSstp;
                                n.HostName = shortH;
                                n.SstpEndpoint = bareHost;
                                n.IpAddress = ipM.Success ? ipM.Groups[1].Value : bareHost;
                                n.Port = port;
                                n.CountryShort = cc;
                                n.CountryLong = countryTitle;
                                n.CityName = ResolveShihabCountryCity(cc);
                                n.RegionGroup = ResolveShihabCountryRegion(cc);
                                n.DisplayName = string.Format("{0} ({1})", countryTitle, shortH);
                                n.PingMs = Math.Max(8, ParseIntSafe(cols[3]));
                                n.SpeedBps = 75000000L;
                                n.LoadPercent = 10;
                                n.Latitude = lat;
                                n.Longitude = lon;
                                n.Username = "vpn";
                                n.IsTcp443Reachable = true;
                                n.WasProbed = true;
                                n.IsLocallyProbed = false;
                                n.IsSstpVerified = false;
                                list.Add(n);
                            }
                        }
                    }
                }
            }

            return list;
        }

        public static ShihabResult<ShihabVpnServerNode> ParseShihabWireGuardConf(string confContent, string profileTitle)
        {
            if (string.IsNullOrWhiteSpace(confContent))
            {
                return ShihabResult<ShihabVpnServerNode>.Fail("EMPTY_CONF", "WireGuard configuration text is empty.", 0);
            }

            string endpointHost = string.Empty;
            int endpointPort = 51820;
            string publicKey = string.Empty;
            string privateKey = string.Empty;
            string address = string.Empty;

            string currentSection = string.Empty;
            using (StringReader sr = new StringReader(confContent))
            {
                string rawLine;
                while ((rawLine = sr.ReadLine()) != null)
                {
                    int hashIdx = rawLine.IndexOf('#');
                    string clean = (hashIdx >= 0 ? rawLine.Substring(0, hashIdx) : rawLine).Trim();
                    if (string.IsNullOrEmpty(clean))
                    {
                        continue;
                    }
                    if (clean.StartsWith("[") && clean.EndsWith("]"))
                    {
                        currentSection = clean.Substring(1, clean.Length - 2).Trim();
                        continue;
                    }

                    int eqIdx = clean.IndexOf('=');
                    if (eqIdx <= 0)
                    {
                        continue;
                    }

                    string key = clean.Substring(0, eqIdx).Trim();
                    string val = clean.Substring(eqIdx + 1).Trim();

                    if (string.Equals(currentSection, "Interface", StringComparison.OrdinalIgnoreCase))
                    {
                        if (string.Equals(key, "PrivateKey", StringComparison.OrdinalIgnoreCase))
                        {
                            privateKey = val;
                        }
                        else if (string.Equals(key, "Address", StringComparison.OrdinalIgnoreCase))
                        {
                            address = val;
                        }
                    }
                    else if (string.Equals(currentSection, "Peer", StringComparison.OrdinalIgnoreCase))
                    {
                        if (string.Equals(key, "PublicKey", StringComparison.OrdinalIgnoreCase))
                        {
                            publicKey = val;
                        }
                        else if (string.Equals(key, "Endpoint", StringComparison.OrdinalIgnoreCase))
                        {
                            ParseHostAndPort(val, 51820, out endpointHost, out endpointPort);
                        }
                    }
                }
            }

            if (string.IsNullOrEmpty(privateKey) || string.IsNullOrEmpty(publicKey) || string.IsNullOrEmpty(endpointHost))
            {
                return ShihabResult<ShihabVpnServerNode>.Fail(
                    "INVALID_WG_CONF",
                    "WireGuard .conf requires [Interface] PrivateKey and [Peer] PublicKey + Endpoint.",
                    0);
            }

            ShihabVpnServerNode node = new ShihabVpnServerNode();
            node.Id = "priv_wg_" + Guid.NewGuid().ToString("N").Substring(0, 10);
            node.SourceKind = ShihabServerSourceKind.PrivateCustomServer;
            node.Protocol = ShihabVpnProtocol.WireGuard;
            node.DisplayName = string.IsNullOrWhiteSpace(profileTitle) ? ("WireGuard - " + endpointHost) : profileTitle.Trim();
            node.HostName = endpointHost;
            node.SstpEndpoint = endpointHost;
            node.IpAddress = endpointHost;
            node.Port = endpointPort;
            node.CountryLong = "Private WireGuard";
            node.CountryShort = "WG";
            node.CityName = "Custom Endpoint";
            node.RegionGroup = "Private";
            node.LoadPercent = 5;
            node.Latitude = 46.82;
            node.Longitude = 8.23;
            node.OperatorName = string.IsNullOrEmpty(address) ? "Private Tunnel" : ("Interface " + address);
            node.RawConfigProfile = confContent;

            return ShihabResult<ShihabVpnServerNode>.Ok(node, 0);
        }

        public static ShihabResult<ShihabVpnServerNode> ParseShihabOpenVpnProfile(string ovpnContent, string profileTitle)
        {
            if (string.IsNullOrWhiteSpace(ovpnContent))
            {
                return ShihabResult<ShihabVpnServerNode>.Fail("EMPTY_OVPN", "OpenVPN .ovpn profile text is empty.", 0);
            }

            string remoteHost = string.Empty;
            int remotePort = 1194;

            using (StringReader sr = new StringReader(ovpnContent))
            {
                string rawLine;
                while ((rawLine = sr.ReadLine()) != null)
                {
                    string clean = rawLine.Trim();
                    if (string.IsNullOrEmpty(clean) || clean.StartsWith("#") || clean.StartsWith(";"))
                    {
                        continue;
                    }
                    if (clean.StartsWith("remote ", StringComparison.OrdinalIgnoreCase) ||
                        clean.StartsWith("remote\t", StringComparison.OrdinalIgnoreCase))
                    {
                        string[] parts = clean.Split(new char[] { ' ', '\t' }, StringSplitOptions.RemoveEmptyEntries);
                        if (parts.Length >= 2)
                        {
                            remoteHost = parts[1].Trim();
                            if (parts.Length >= 3)
                            {
                                int parsedP;
                                if (int.TryParse(parts[2], NumberStyles.Integer, CultureInfo.InvariantCulture, out parsedP) && parsedP > 0 && parsedP <= 65535)
                                {
                                    remotePort = parsedP;
                                }
                            }
                            break;
                        }
                    }
                }
            }

            if (string.IsNullOrEmpty(remoteHost))
            {
                return ShihabResult<ShihabVpnServerNode>.Fail(
                    "INVALID_OVPN",
                    "OpenVPN .ovpn profile does not contain a valid 'remote <host> [port]' directive.",
                    0);
            }

            ShihabVpnServerNode node = new ShihabVpnServerNode();
            node.Id = "priv_ovpn_" + Guid.NewGuid().ToString("N").Substring(0, 10);
            node.SourceKind = ShihabServerSourceKind.PrivateCustomServer;
            node.Protocol = ShihabVpnProtocol.OpenVpn;
            node.DisplayName = string.IsNullOrWhiteSpace(profileTitle) ? ("OpenVPN - " + remoteHost) : profileTitle.Trim();
            node.HostName = remoteHost;
            node.SstpEndpoint = remoteHost;
            node.IpAddress = remoteHost;
            node.Port = remotePort;
            node.CountryLong = "Private OpenVPN";
            node.CountryShort = "OV";
            node.CityName = "Custom Endpoint";
            node.RegionGroup = "Private";
            node.LoadPercent = 6;
            node.Latitude = 51.16;
            node.Longitude = 10.45;
            node.OperatorName = "OpenVPN Port " + remotePort;
            node.RawConfigProfile = ovpnContent;

            return ShihabResult<ShihabVpnServerNode>.Ok(node, 0);
        }

        public static ShihabResult<ShihabVpnServerNode> ParseShihabCustomProxyProfile(
            string rawEndpointOrUri,
            string profileTitle,
            string explicitUsername,
            string explicitPassword,
            out string resolvedPlainPassword)
        {
            resolvedPlainPassword = explicitPassword ?? string.Empty;
            if (string.IsNullOrWhiteSpace(rawEndpointOrUri))
            {
                return ShihabResult<ShihabVpnServerNode>.Fail("EMPTY_PROXY", "HTTP/HTTPS proxy endpoint cannot be empty.", 0);
            }

            string s = rawEndpointOrUri.Trim();
            string scheme = "http";
            int defaultPort = 8080;
            ShihabVpnProtocol proxyProto = ShihabVpnProtocol.HttpSystemProxy;

            if (s.StartsWith("socks5h://", StringComparison.OrdinalIgnoreCase))
            {
                scheme = "socks5";
                defaultPort = 1080;
                proxyProto = ShihabVpnProtocol.Socks5SystemProxy;
                s = s.Substring(10).Trim();
            }
            else if (s.StartsWith("socks5://", StringComparison.OrdinalIgnoreCase))
            {
                scheme = "socks5";
                defaultPort = 1080;
                proxyProto = ShihabVpnProtocol.Socks5SystemProxy;
                s = s.Substring(9).Trim();
            }
            else if (s.StartsWith("https://", StringComparison.OrdinalIgnoreCase))
            {
                scheme = "https";
                defaultPort = 443;
                proxyProto = ShihabVpnProtocol.HttpSystemProxy;
                s = s.Substring(8).Trim();
            }
            else if (s.StartsWith("http://", StringComparison.OrdinalIgnoreCase))
            {
                scheme = "http";
                defaultPort = 8080;
                proxyProto = ShihabVpnProtocol.HttpSystemProxy;
                s = s.Substring(7).Trim();
            }

            int slashIdx = s.IndexOf('/');
            if (slashIdx >= 0)
            {
                s = s.Substring(0, slashIdx).Trim();
            }

            string resolvedUser = (explicitUsername ?? string.Empty).Trim();
            int atIdx = s.LastIndexOf('@');
            if (atIdx > 0 && atIdx < s.Length - 1)
            {
                string userInfo = s.Substring(0, atIdx);
                s = s.Substring(atIdx + 1).Trim();
                int colonCred = userInfo.IndexOf(':');
                if (colonCred >= 0)
                {
                    if (string.IsNullOrEmpty(resolvedUser))
                    {
                        resolvedUser = Uri.UnescapeDataString(userInfo.Substring(0, colonCred));
                    }
                    if (string.IsNullOrEmpty(resolvedPlainPassword))
                    {
                        resolvedPlainPassword = Uri.UnescapeDataString(userInfo.Substring(colonCred + 1));
                    }
                }
                else if (string.IsNullOrEmpty(resolvedUser))
                {
                    resolvedUser = Uri.UnescapeDataString(userInfo);
                }
            }

            string host;
            int port;
            ParseHostAndPort(s, defaultPort, out host, out port);
            if (string.IsNullOrWhiteSpace(host) || port <= 0 || port > 65535)
            {
                return ShihabResult<ShihabVpnServerNode>.Fail(
                    "INVALID_PROXY_ENDPOINT",
                    "Proxy server requires a valid host:port (for example proxy.example.com:8080).",
                    0);
            }

            string title = string.IsNullOrWhiteSpace(profileTitle)
                ? ("Proxy - " + host + ":" + port)
                : profileTitle.Trim();

            string inferredCc = LookupShihabCountryCodeByName(title);
            if (inferredCc == "ZZ")
            {
                inferredCc = "PX";
            }

            double lat, lon;
            ResolveShihabCountryCoordinates(inferredCc == "PX" ? "US" : inferredCc, out lat, out lon);

            ShihabVpnServerNode node = new ShihabVpnServerNode();
            node.Id = "priv_proxy_" + Guid.NewGuid().ToString("N").Substring(0, 10);
            node.SourceKind = ShihabServerSourceKind.PrivateCustomServer;
            node.Protocol = proxyProto;
            node.DisplayName = title;
            node.HostName = host;
            node.SstpEndpoint = host;
            node.IpAddress = host;
            node.Port = port;
            node.CountryLong = inferredCc == "PX" ? title : NormalizeShihabCountryTitle(title, inferredCc);
            node.CountryShort = inferredCc;
            node.CityName = inferredCc == "PX" ? "Custom Proxy" : ResolveShihabCountryCity(inferredCc);
            node.RegionGroup = inferredCc == "PX" ? "Private" : ResolveShihabCountryRegion(inferredCc);
            node.Latitude = lat;
            node.Longitude = lon;
            node.LoadPercent = 5;
            node.PingMs = 22;
            node.Username = resolvedUser;
            node.OperatorName = scheme.ToUpperInvariant() + " System Proxy";
            node.RawConfigProfile = scheme;

            return ShihabResult<ShihabVpnServerNode>.Ok(node, 0);
        }

        public static List<ShihabVpnServerNode> ParseShihabMonosansProxiesJson(string json)
        {
            List<ShihabVpnServerNode> list = new List<ShihabVpnServerNode>();
            if (string.IsNullOrWhiteSpace(json))
            {
                return list;
            }

            try
            {
                JavaScriptSerializer ser = new JavaScriptSerializer();
                ser.MaxJsonLength = 36 * 1024 * 1024;
                object parsed = ser.DeserializeObject(json);
                IEnumerable items = parsed as IEnumerable;
                if (items == null)
                {
                    return list;
                }

                foreach (object rawObj in items)
                {
                    Dictionary<string, object> d = rawObj as Dictionary<string, object>;
                    if (d == null) continue;

                    string protoRaw = GetDictString(d, "protocol").ToLowerInvariant();
                    if (string.IsNullOrEmpty(protoRaw))
                    {
                        protoRaw = GetDictString(d, "type").ToLowerInvariant();
                    }

                    ShihabVpnProtocol proto;
                    string scheme;
                    if (protoRaw == "socks5" || protoRaw == "socks5h")
                    {
                        proto = ShihabVpnProtocol.Socks5SystemProxy;
                        scheme = "socks5";
                    }
                    else if (protoRaw == "http")
                    {
                        proto = ShihabVpnProtocol.HttpSystemProxy;
                        scheme = "http";
                    }
                    else if (protoRaw == "https")
                    {
                        proto = ShihabVpnProtocol.HttpSystemProxy;
                        scheme = "https";
                    }
                    else
                    {
                        continue;
                    }

                    string host = GetDictString(d, "host");
                    if (string.IsNullOrEmpty(host)) host = GetDictString(d, "ip");
                    int port = GetDictInt(d, "port");
                    if (string.IsNullOrEmpty(host) || port <= 0 || port > 65535)
                    {
                        continue;
                    }

                    string cc = string.Empty;
                    string city = string.Empty;
                    if (d.ContainsKey("geolocation") && d["geolocation"] is Dictionary<string, object>)
                    {
                        Dictionary<string, object> geo = (Dictionary<string, object>)d["geolocation"];
                        if (geo.ContainsKey("country") && geo["country"] is Dictionary<string, object>)
                        {
                            Dictionary<string, object> cObj = (Dictionary<string, object>)geo["country"];
                            cc = GetDictString(cObj, "iso_code").ToUpperInvariant();
                        }
                        if (geo.ContainsKey("city") && geo["city"] is Dictionary<string, object>)
                        {
                            Dictionary<string, object> cityObj = (Dictionary<string, object>)geo["city"];
                            if (cityObj.ContainsKey("names") && cityObj["names"] is Dictionary<string, object>)
                            {
                                city = GetDictString((Dictionary<string, object>)cityObj["names"], "en");
                            }
                        }
                    }

                    if (string.IsNullOrEmpty(cc)) cc = GetDictString(d, "country_code").ToUpperInvariant();
                    if (string.IsNullOrEmpty(cc)) cc = GetDictString(d, "country").ToUpperInvariant();
                    if (cc == "UK") cc = "GB";
                    if (cc.Length != 2 || !IsKnownShihabCountryCode(cc))
                    {
                        continue;
                    }

                    string operatorName = string.Empty;
                    if (d.ContainsKey("asn") && d["asn"] is Dictionary<string, object>)
                    {
                        Dictionary<string, object> asnObj = (Dictionary<string, object>)d["asn"];
                        string org = GetDictString(asnObj, "autonomous_system_organization");
                        string num = GetDictString(asnObj, "autonomous_system_number");
                        if (!string.IsNullOrEmpty(num) && !string.IsNullOrEmpty(org))
                        {
                            operatorName = "AS" + num + " " + org;
                        }
                        else
                        {
                            operatorName = !string.IsNullOrEmpty(org) ? org : num;
                        }
                    }
                    if (string.IsNullOrEmpty(operatorName))
                    {
                        operatorName = GetDictString(d, "isp");
                    }
                    if (string.IsNullOrEmpty(operatorName))
                    {
                        operatorName = "Monosans " + scheme.ToUpperInvariant() + " Relay";
                    }

                    int pingMs = 120;
                    object timeoutObj;
                    if (d.TryGetValue("timeout", out timeoutObj) && timeoutObj != null)
                    {
                        double secs;
                        if (double.TryParse(Convert.ToString(timeoutObj, CultureInfo.InvariantCulture), NumberStyles.Float, CultureInfo.InvariantCulture, out secs) && secs > 0.0)
                        {
                            int ms = secs <= 30.0 ? (int)Math.Round(secs * 1000.0) : (int)Math.Round(secs);
                            if (ms > 0 && ms < 15000) pingMs = ms;
                        }
                    }

                    string countryLong = NormalizeShihabCountryTitle(null, cc);
                    double lat, lon;
                    ResolveShihabCountryCoordinates(cc, out lat, out lon);

                    ShihabVpnServerNode node = new ShihabVpnServerNode();
                    node.Id = "pub_ms_" + scheme + "_" + host.ToLowerInvariant() + "_" + port;
                    node.SourceKind = ShihabServerSourceKind.PublicOpenRelay;
                    node.Protocol = proto;
                    node.HostName = host;
                    node.SstpEndpoint = host;
                    node.IpAddress = host;
                    node.Port = port;
                    node.CountryShort = cc;
                    node.CountryLong = countryLong;
                    node.CityName = !string.IsNullOrEmpty(city) ? city : ResolveShihabCountryCity(cc);
                    node.RegionGroup = ResolveShihabCountryRegion(cc);
                    node.DisplayName = string.Format("{0} ({1} {2}:{3})", countryLong, scheme.ToUpperInvariant(), host, port);
                    node.PingMs = pingMs;
                    node.SpeedBps = 0L;
                    node.LoadPercent = 20;
                    node.OperatorName = operatorName;
                    node.Latitude = lat;
                    node.Longitude = lon;
                    node.Username = string.Empty;
                    node.RawConfigProfile = scheme;
                    node.IsTcp443Reachable = true;
                    node.WasProbed = true;
                    node.IsLocallyProbed = false;
                    node.IsSstpVerified = false;

                    list.Add(node);
                }
            }
            catch
            {
            }

            return list;
        }

        public static List<ShihabVpnServerNode> ParseShihabVakhovProxiesJson(string json)
        {
            List<ShihabVpnServerNode> list = new List<ShihabVpnServerNode>();
            if (string.IsNullOrWhiteSpace(json))
            {
                return list;
            }

            try
            {
                JavaScriptSerializer ser = new JavaScriptSerializer();
                ser.MaxJsonLength = 36 * 1024 * 1024;
                object parsed = ser.DeserializeObject(json);
                IEnumerable items = parsed as IEnumerable;
                if (items == null)
                {
                    return list;
                }

                foreach (object rawObj in items)
                {
                    Dictionary<string, object> d = rawObj as Dictionary<string, object>;
                    if (d == null) continue;

                    bool isSocks5 = IsTruthyFlag(d, "socks5");
                    bool isSslHttp = IsTruthyFlag(d, "ssl");
                    if (!isSocks5 && !isSslHttp)
                    {
                        continue;
                    }

                    string host = GetDictString(d, "ip");
                    if (string.IsNullOrEmpty(host)) host = GetDictString(d, "host");
                    int port = GetDictInt(d, "port");
                    if (string.IsNullOrEmpty(host) || port <= 0 || port > 65535)
                    {
                        continue;
                    }

                    string cc = GetDictString(d, "country_code").ToUpperInvariant();
                    if (string.IsNullOrEmpty(cc)) cc = GetDictString(d, "country").ToUpperInvariant();
                    if (cc == "UK") cc = "GB";
                    if (cc.Length != 2 || !IsKnownShihabCountryCode(cc))
                    {
                        continue;
                    }

                    ShihabVpnProtocol proto = isSocks5 ? ShihabVpnProtocol.Socks5SystemProxy : ShihabVpnProtocol.HttpSystemProxy;
                    // In vakhov/fresh-proxy-list, ssl == "1" denotes an HTTP proxy supporting HTTPS CONNECT tunneling
                    string scheme = isSocks5 ? "socks5" : "http";

                    string city = GetDictString(d, "city");
                    string isp = GetDictString(d, "isp");
                    int delay = GetDictInt(d, "delay");
                    if (delay <= 0) delay = GetDictInt(d, "ping");
                    if (delay <= 0) delay = 135;

                    string countryLong = NormalizeShihabCountryTitle(GetDictString(d, "country_name"), cc);
                    double lat, lon;
                    ResolveShihabCountryCoordinates(cc, out lat, out lon);

                    ShihabVpnServerNode node = new ShihabVpnServerNode();
                    node.Id = "pub_vk_" + scheme + "_" + host.ToLowerInvariant() + "_" + port;
                    node.SourceKind = ShihabServerSourceKind.PublicOpenRelay;
                    node.Protocol = proto;
                    node.HostName = host;
                    node.SstpEndpoint = host;
                    node.IpAddress = host;
                    node.Port = port;
                    node.CountryShort = cc;
                    node.CountryLong = countryLong;
                    node.CityName = !string.IsNullOrEmpty(city) ? city : ResolveShihabCountryCity(cc);
                    node.RegionGroup = ResolveShihabCountryRegion(cc);
                    node.DisplayName = string.Format("{0} ({1} {2}:{3})", countryLong, scheme.ToUpperInvariant(), host, port);
                    node.PingMs = delay;
                    node.SpeedBps = 0L;
                    node.LoadPercent = 22;
                    node.OperatorName = !string.IsNullOrEmpty(isp) ? isp : ("Vakhov " + scheme.ToUpperInvariant() + " Relay");
                    node.Latitude = lat;
                    node.Longitude = lon;
                    node.Username = string.Empty;
                    node.RawConfigProfile = scheme;
                    node.IsTcp443Reachable = true;
                    node.WasProbed = true;
                    node.IsLocallyProbed = false;
                    node.IsSstpVerified = false;

                    list.Add(node);
                }
            }
            catch
            {
            }

            return list;
        }

        private static bool IsTruthyFlag(Dictionary<string, object> d, string key)
        {
            object v;
            if (d == null || !d.TryGetValue(key, out v) || v == null)
            {
                return false;
            }
            if (v is bool) return (bool)v;
            if (v is int) return (int)v == 1;
            string s = Convert.ToString(v, CultureInfo.InvariantCulture).Trim();
            return s == "1" || string.Equals(s, "true", StringComparison.OrdinalIgnoreCase);
        }

        public static void ParseHostAndPort(string input, int defaultPort, out string host, out int port)
        {
            host = string.Empty;
            port = defaultPort;
            if (string.IsNullOrWhiteSpace(input))
            {
                return;
            }
            string s = input.Trim();
            if (s.StartsWith("["))
            {
                int closeBracket = s.IndexOf(']');
                if (closeBracket > 1)
                {
                    host = s.Substring(1, closeBracket - 1);
                    if (closeBracket + 2 < s.Length && s[closeBracket + 1] == ':')
                    {
                        int p;
                        if (int.TryParse(s.Substring(closeBracket + 2), NumberStyles.Integer, CultureInfo.InvariantCulture, out p) && p > 0 && p <= 65535)
                        {
                            port = p;
                        }
                    }
                    return;
                }
            }

            int lastColon = s.LastIndexOf(':');
            if (lastColon > 0 && lastColon < s.Length - 1)
            {
                int p2;
                if (int.TryParse(s.Substring(lastColon + 1), NumberStyles.Integer, CultureInfo.InvariantCulture, out p2) && p2 > 0 && p2 <= 65535)
                {
                    host = s.Substring(0, lastColon).Trim();
                    port = p2;
                    return;
                }
            }
            host = s;
        }

        private static string GetDictString(Dictionary<string, object> d, string key)
        {
            object v;
            if (d != null && d.TryGetValue(key, out v) && v != null)
            {
                return Convert.ToString(v, CultureInfo.InvariantCulture).Trim();
            }
            return string.Empty;
        }

        private static int GetDictInt(Dictionary<string, object> d, string key)
        {
            object v;
            if (d != null && d.TryGetValue(key, out v) && v != null)
            {
                if (v is int) return (int)v;
                int parsed;
                if (int.TryParse(Convert.ToString(v, CultureInfo.InvariantCulture), NumberStyles.Integer, CultureInfo.InvariantCulture, out parsed))
                {
                    return parsed;
                }
            }
            return 0;
        }

        private static long GetDictLong(Dictionary<string, object> d, string key)
        {
            object v;
            if (d != null && d.TryGetValue(key, out v) && v != null)
            {
                if (v is long) return (long)v;
                if (v is int) return (int)v;
                long parsed;
                if (long.TryParse(Convert.ToString(v, CultureInfo.InvariantCulture), NumberStyles.Integer, CultureInfo.InvariantCulture, out parsed))
                {
                    return parsed;
                }
            }
            return 0L;
        }

        private static List<string> SplitShihabCsvLine(string line)
        {
            List<string> fields = new List<string>(16);
            StringBuilder sb = new StringBuilder();
            bool inQuotes = false;
            for (int i = 0; i < line.Length; i++)
            {
                char c = line[i];
                if (c == '"')
                {
                    if (inQuotes && i + 1 < line.Length && line[i + 1] == '"')
                    {
                        sb.Append('"');
                        i++;
                    }
                    else
                    {
                        inQuotes = !inQuotes;
                    }
                }
                else if (c == ',' && !inQuotes)
                {
                    fields.Add(sb.ToString());
                    sb.Length = 0;
                }
                else
                {
                    sb.Append(c);
                }
            }
            fields.Add(sb.ToString());
            return fields;
        }

        private static int ParseIntSafe(string s)
        {
            int v;
            if (int.TryParse((s ?? string.Empty).Trim(), NumberStyles.Integer, CultureInfo.InvariantCulture, out v))
            {
                return v;
            }
            return 0;
        }

        private static long ParseLongSafe(string s)
        {
            long v;
            if (long.TryParse((s ?? string.Empty).Trim(), NumberStyles.Integer, CultureInfo.InvariantCulture, out v))
            {
                return v;
            }
            return 0L;
        }
    }
}
