package com.radar.app.data;

import com.radar.app.data.model.Appointment;
import com.radar.app.R;
import com.radar.app.data.model.RadarMember;

import java.util.ArrayList;
import java.util.List;

public class DummyData {

    public static Appointment getRadarAppointment() {
        return new Appointment("5", "홍대 저녁 모임", 11, "11월 23일 (월)", "19:00", "강남역 11번 출구", new ArrayList<>());
    }

    public static List<RadarMember> getRadarMembers() {
        List<RadarMember> list = new ArrayList<>();
        list.add(new RadarMember("민수", R.color.member_1, 37.5010, 127.0245, false, "18:35", true, "18:41"));
        list.add(new RadarMember("나", R.color.member_2, 37.4945, 127.0290, true, "", false, ""));
        list.add(new RadarMember("지현", R.color.member_3, 37.4985, 127.0330, false, "18:40", false, "19:00"));
        list.add(new RadarMember("준호", R.color.member_4, 37.4930, 127.0215, false, "18:31", false, ""));
        return list;
    }

    public static String getPostponeRequester() {
        return "준호";
    }

    public static int getPostponeRequestMinutes() {
        return 20;
    }

    public static String getRadarPenalty() {
        return "커피";
    }
}