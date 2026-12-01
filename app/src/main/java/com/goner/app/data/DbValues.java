package com.goner.app.data;

// DB/서버에 들어가는 값(상태, 벌칙 종류) 모아 둠 (백엔드 AppointmentFunction 기준)
public final class DbValues {

    private DbValues() {
    }

    // appointments.status
    public static final String APPOINTMENT_WAITING = "WAITING";     // 초대 응답 대기
    public static final String APPOINTMENT_CONFIRMED = "CONFIRMED"; // 초대한 사람 모두 응답
    public static final String APPOINTMENT_ENDED = "ENDED";

    // participants.status
    public static final String PARTICIPANT_INVITED = "INVITED";
    public static final String PARTICIPANT_JOINED = "JOINED";
    public static final String PARTICIPANT_DECLINED = "DECLINED";

    // penaltyType (CUSTOM 만 penaltyText 있음)
    public static final String PENALTY_MEAL = "MEAL";
    public static final String PENALTY_COFFEE = "COFFEE";
    public static final String PENALTY_CUSTOM = "CUSTOM";
    public static final String PENALTY_NONE = "NONE";
}
