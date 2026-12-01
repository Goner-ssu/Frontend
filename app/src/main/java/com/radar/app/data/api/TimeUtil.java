package com.radar.app.data.api;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

// 서버 시각(UTC, 예: 2027-01-01T10:00:00.123Z)을 한국 시간으로 바꿔서 보여줌
public class TimeUtil {

    private static final TimeZone KOREA = TimeZone.getTimeZone("Asia/Seoul");

    public static Date parse(String utc) {
        if (utc == null || utc.isEmpty()) return null;
        try {
            // 소수점 아래 초는 버림
            String clean = utc.replaceAll("\\.\\d+", "");
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            return format.parse(clean);
        } catch (Exception e) {
            return null;
        }
    }

    // 19:00
    public static String time(String utc) {
        return format(utc, "HH:mm");
    }

    // 10월 11일 (일)
    public static String date(String utc) {
        return format(utc, "M월 d일 (E)");
    }

    // 10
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
