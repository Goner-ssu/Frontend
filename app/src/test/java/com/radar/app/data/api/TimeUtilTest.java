package com.radar.app.data.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class TimeUtilTest {

    @Test
    public void utcToKorea() {
        assertEquals("19:00", TimeUtil.time("2026-10-11T10:00:00Z"));
        assertEquals("10월 11일 (일)", TimeUtil.date("2026-10-11T10:00:00Z"));
        assertEquals(10, TimeUtil.month("2026-10-11T10:00:00Z"));
    }

    @Test
    public void fractionSecondsAndDateChange() {
        assertEquals("08:30", TimeUtil.time("2026-12-31T23:30:00.123456000Z"));
        assertEquals(1, TimeUtil.month("2026-12-31T23:30:00.123456000Z"));
    }

    @Test
    public void emptyValue() {
        assertNull(TimeUtil.parse(""));
        assertEquals("", TimeUtil.time(null));
    }
}
