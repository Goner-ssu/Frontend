package com.goner.app.promise;

import com.goner.app.data.DbValues;
import com.goner.app.data.model.Friend;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.List;

// 약속 만들기 단계별 입력값 모아두는 곳 (마지막에 appointments 문서로 저장)
public class AppointmentDraft {

    // 홈에서 "수정하기"로 들어온 경우 기존 약속 id (새로 만들 때는 null)
    public String appointmentId;

    public String title;
    public Timestamp appointmentTime;
    public String placeName;
    public String placeAddress;
    public double placeLat;
    public double placeLng;
    public List<Friend> selectedFriends = new ArrayList<>();
    public String penalty_type; // DbValues.PENALTY_..., 벌칙 없음이면 null
    public String penalty_text;

    // 벌칙 화면에서 고른 카드 (DB 에는 안 들어감. 밥·커피가 둘 다 LAST_PLACE 라 따로 기억)
    public static final String CHOICE_MEAL = "meal";
    public static final String CHOICE_COFFEE = "coffee";
    public static final String CHOICE_CUSTOM = "custom";
    public static final String CHOICE_NONE = "none";
    public String penaltyChoice;

    // 수정할 때 DB 값 보고 어떤 카드였는지 되살림
    public static String choiceOf(String type, String text, String mealText, String coffeeText) {
        if (type == null) return CHOICE_NONE;
        if (DbValues.PENALTY_LAST_PLACE.equals(type) && mealText.equals(text)) return CHOICE_MEAL;
        if (DbValues.PENALTY_LAST_PLACE.equals(type) && coffeeText.equals(text)) return CHOICE_COFFEE;
        return CHOICE_CUSTOM;
    }
}
