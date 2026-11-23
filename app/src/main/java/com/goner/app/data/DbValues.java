package com.goner.app.data;

// DB에 들어가는 값(상태, 벌칙 종류)은 여기 모아 둠 (팀 ERD 최신본 기준)
public final class DbValues {

    private DbValues() {
    }

    // appointments.status (ACTIVE/ENDED 로 바꾸는 건 레이더·서버 담당)
    public static final String APPOINTMENT_WAITING = "WAITING"; // 시작 전 (초대 응답 대기 포함)
    public static final String APPOINTMENT_ACTIVE = "ACTIVE";
    public static final String APPOINTMENT_ENDED = "ENDED";

    // participants.status. 초대만 받고 아직 응답 안 했으면 status 없음(null)
    public static final String PARTICIPANT_JOINED = "JOINED";
    public static final String PARTICIPANT_DECLINED = "DECLINED";

    // penalty_type. 벌칙 없음은 null
    public static final String PENALTY_PER_MINUTE = "PER_MINUTE";
    public static final String PENALTY_LAST_PLACE = "LAST_PLACE";
    public static final String PENALTY_CUSTOM = "CUSTOM";
}
