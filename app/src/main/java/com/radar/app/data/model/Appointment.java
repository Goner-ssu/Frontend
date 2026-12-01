package com.radar.app.data.model;

import java.util.List;

public class Appointment {

    private String id;
    private String title;
    private int month;
    private String date;
    private String time;
    private String place;
    private List<Participant> participants;

    // 기록 목록에서만 사용 (목록 API는 참여자 대신 인원수와 내 결과만 줌)
    private int memberCount;
    private int myLateMinutes;
    private boolean myAbsent;

    public Appointment(String id, String title, int month, String date, String time,
                       String place, List<Participant> participants) {
        this.id = id;
        this.title = title;
        this.month = month;
        this.date = date;
        this.time = time;
        this.place = place;
        this.participants = participants;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public int getMonth() { return month; }
    public String getTime() { return time; }
    public String getPlace() { return place; }
    public void setTime(String time) { this.time = time; }
    public List<Participant> getParticipants() { return participants; }

    public void setMyRecord(int memberCount, int myLateMinutes, boolean myAbsent) {
        this.memberCount = memberCount;
        this.myLateMinutes = myLateMinutes;
        this.myAbsent = myAbsent;
    }
    public int getMemberCount() { return memberCount; }
    public int getMyLateMinutes() { return myLateMinutes; }
    public boolean isMyAbsent() { return myAbsent; }

    public String getDateTimePlace() {
        return date + " · " + time + " · " + place;
    }

    public int getLateCount() {
        int count = 0;
        for (Participant p : participants) {
            if (p.isLate()) {
                count++;
            }
        }
        return count;
    }

    public int getOnTimeCount() {
        return participants.size() - getLateCount();
    }
}