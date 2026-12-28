/*
 * This file is part of codloader, a compatibility layer for running
 * BlackBerry OS 7 .cod applications on the JVM.
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details: <https://www.gnu.org/licenses/>.
 */

package net.rim.device.api.i18n;

public class Locale {
    // values match the documented RIM constants (apps inline them);
    // a locale code packs the language chars in the top two bytes and the
    // country chars in the low two bytes (e.g. LOCALE_en_GB = 'e','n','G','B')
    public static final int LOCALE_ROOT = 0;
    public static final int LOCALE_SET_DECLINED = 0;
    public static final int LOCALE_SET_OK = 1;
    public static final int LOCALE_af = 1634074624;
    public static final int LOCALE_ar = 1634861056;
    public static final int LOCALE_ca = 1667301376;
    public static final int LOCALE_cs = 1668481024;
    public static final int LOCALE_da = 1684078592;
    public static final int LOCALE_de = 1684340736;
    public static final int LOCALE_el = 1701576704;
    public static final int LOCALE_en = 1701707776;
    public static final int LOCALE_en_GB = 1701726018;
    public static final int LOCALE_en_US = 1701729619;
    public static final int LOCALE_es = 1702035456;
    public static final int LOCALE_es_MX = 1702055256;
    public static final int LOCALE_fa = 1717633024;
    public static final int LOCALE_fr = 1718747136;
    public static final int LOCALE_fr_CA = 1718764353;
    public static final int LOCALE_he = 1751449600;
    public static final int LOCALE_hi = 1751711744;
    public static final int LOCALE_hr = 1752301568;
    public static final int LOCALE_hu = 1752498176;
    public static final int LOCALE_it = 1769209856;
    public static final int LOCALE_ja = 1784741888;
    public static final int LOCALE_ko = 1802436608;
    public static final int LOCALE_nl = 1852571648;
    public static final int LOCALE_no = 1852768256;
    public static final int LOCALE_pl = 1886126080;
    public static final int LOCALE_pt = 1886650368;
    public static final int LOCALE_pt_BR = 1886667346;
    public static final int LOCALE_ro = 1919877120;
    public static final int LOCALE_ru = 1920270336;
    public static final int LOCALE_sv = 1937113088;
    public static final int LOCALE_th = 1952972800;
    public static final int LOCALE_tr = 1953628160;
    public static final int LOCALE_vi = 1986592768;
    public static final int LOCALE_zh = 2053636096;
    public static final int LOCALE_zh_CN = 2053653326;
    public static final int LOCALE_zh_HK = 2053654603;
    public static final int LOCALE_zh_TW = 2053657687;

    /** Interned instances ("lang" or "lang_COUNTRY" -> Locale). */
    private static final java.util.Hashtable INSTANCES = new java.util.Hashtable();
    private static Locale defaultLocale = get("en");

    private final String language;
    private final String country;

    private Locale(String language, String country) {
        this.language = language;
        this.country = country;
    }

    public static Locale getDefault() { return defaultLocale; }

    public static void setDefault(Locale defaultLocale) {
        if (defaultLocale != null) Locale.defaultLocale = defaultLocale;
    }

    public static Locale getDefaultForSystem() { return defaultLocale; }

    public static Locale getDefaultInputForSystem() { return defaultLocale; }

    public static Locale[] getAvailableLocales() { return new Locale[] { defaultLocale }; }

    public static Locale[] getAvailableInputLocales() { return new Locale[] { defaultLocale }; }

    public static Locale get(String language) { return get(language, ""); }

    public static synchronized Locale get(String language, String country) {
        String lang = language != null ? language : "";
        String ctry = country != null ? country : "";
        String key = ctry.length() > 0 ? lang + "_" + ctry : lang;
        Locale l = (Locale) INSTANCES.get(key);
        if (l == null) {
            l = new Locale(lang, ctry);
            INSTANCES.put(key, l);
        }
        return l;
    }

    public static Locale get(int code) {
        if (code == 0) return get("");
        String lang = new String(new char[] { (char) ((code >>> 24) & 0xFF), (char) ((code >>> 16) & 0xFF) });
        int c = code & 0xFFFF;
        String ctry = c != 0 ? new String(new char[] { (char) ((c >>> 8) & 0xFF), (char) (c & 0xFF) }) : "";
        return get(lang, ctry);
    }

    public static Locale get(int code, String variant) { return get(code); }

    public static boolean isR2L(Locale locale) { return false; }

    public int getCode() {
        int code = 0;
        if (language.length() >= 2) code = (language.charAt(0) & 0xFF) << 24 | (language.charAt(1) & 0xFF) << 16;
        if (country.length() >= 2) code |= (country.charAt(0) & 0xFF) << 8 | (country.charAt(1) & 0xFF);
        return code;
    }

    public String getLanguage() { return language; }

    public String getCountry() { return country; }

    public String getVariant() { return ""; }

    public String toString() {
        return country.length() > 0 ? language + "_" + country : language;
    }
}
