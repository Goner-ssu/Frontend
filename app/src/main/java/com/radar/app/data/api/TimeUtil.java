package com.radar.app.data.api;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class TimeUtil {

    private static final TimeZone KOREA = TimeZone.getTimeZone("Asia/Seoul");

    public static Date parse(String utc) {
        if (utc == null || utc.isEmpty()) return null;
        try {
            String clean = utc.replaceAll("\\.\\d+", "");
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            return format.parse(clean);
        } catch (Exception e) {
            return null;
        }
    }

    public static String time(String utc) {
        return format(utc, "HH:mm");
    }

    public static String date(String utc) {
        return format(utc, "M월 d일 (E)");
    }

    public static int month(String utc) {
        String m = format(utc, "M");
        return m.isEmpty() ? 0 : Integer.parseInt(m);
    }

    private static String format(String utc, String pattern) {
        Date date = parse(utc);
        if (date == null) return "";
        SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.KOREAN);
        format.setTimeZone(KOREA);
        return format.format(date);
    }
}
