package com.goner.app.promise;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ShortAddressTest {

    @Test
    public void 동이랑_번지만_남김() {
        assertEquals("서소문동 11-1", PromisePlaceFragment.shortAddress("서울특별시 중구 서소문동 11-1"));
        assertEquals("강남대로 396", PromisePlaceFragment.shortAddress("서울 강남구 강남대로 396"));
    }

    @Test
    public void 짧으면_그대로() {
        assertEquals("서울특별시 중구", PromisePlaceFragment.shortAddress(" 서울특별시 중구 "));
    }
}
