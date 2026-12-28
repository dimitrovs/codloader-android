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

/** Minimal date formatting API (best-effort over java.text). */
public abstract class DateFormat {

    // values match the documented RIM constants (apps inline them);
    // a spec is a date selector (bits 3-5) OR-ed with a time selector (bits 0-2)
    public static final int TIME_FULL = 4;
    public static final int TIME_LONG = 5;
    public static final int TIME_MEDIUM = 6;
    public static final int TIME_DEFAULT = 6;
    public static final int TIME_SHORT = 7;
    public static final int DATE_FULL = 32;
    public static final int DATE_LONG = 40;
    public static final int DATE_MEDIUM = 48;
    public static final int DATE_DEFAULT = 48;
    public static final int DATE_SHORT = 56;
    public static final int DATETIME_DEFAULT = DATE_DEFAULT | TIME_DEFAULT;

    // calendar field constants (java.text.DateFormat-compatible where they overlap)
    public static final int ERA_FIELD = 0;
    public static final int YEAR_FIELD = 1;
    public static final int MONTH_FIELD = 2;
    public static final int DATE_FIELD = 5;
    public static final int DAY_OF_WEEK_FIELD = 7;
    public static final int AM_PM_FIELD = 9;
    public static final int HOUR_FIELD = 10;
    public static final int HOUR_OF_DAY_FIELD = 11;
    public static final int MINUTE_FIELD = 12;
    public static final int SECOND_FIELD = 13;
    public static final int MILLISECOND_FIELD = 14;
    public static final int TIMEZONE_FIELD = 90;

    private static final int TIME_MASK = 0x07;
    private static final int DATE_MASK = 0x38;

    /** Format milliseconds-since-epoch in the local time zone. */
    public abstract String formatLocal(long millis);

    public static DateFormat getInstance(int spec) {
        String date;
        switch (spec & DATE_MASK) {
            case DATE_FULL:   date = "EEEE, MMMM d, yyyy"; break;
            case DATE_LONG:   date = "MMMM d, yyyy"; break;
            case DATE_MEDIUM: date = "MMM d, yyyy"; break;
            case DATE_SHORT:  date = "M/d/yy"; break;
            default:          date = null;
        }
        String time;
        switch (spec & TIME_MASK) {
            case TIME_FULL:
            case TIME_LONG:
            case TIME_MEDIUM: time = "h:mm:ss a"; break;
            case TIME_SHORT:  time = "h:mm a"; break;
            default:          time = null;
        }
        if (date == null && time == null) return new SimpleDateFormat("M/d/yy h:mm a");
        if (date == null) return new SimpleDateFormat(time);
        if (time == null) return new SimpleDateFormat(date);
        return new SimpleDateFormat(date + " " + time);
    }
}
