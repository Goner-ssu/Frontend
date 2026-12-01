package com.goner.app.data.model;

import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.List;

// 약속 하나 (서버 Appointment /list, /detail 응답). /list 는 목록 칸만, /detail 은 전부 채워짐
public class Appointment {

    private String id;
    private String title;
    private String placeName;
    private String placeAddress;
    private double placeLat;
    private double placeLng;
    private Timestamp appointmentTime;
    private Timestamp endTime;
    private String penaltyType;   // DbValues.PENALTY_...
    private String penaltyText;   // CUSTOM 일 때만 있음
    private String status;        // DbValues.APPOINTMENT_...
    private boolean host;         // 내가 방장인지
    private String myStatus;      // JOINED / INVITED / NONE (detail 만)
    private int memberCount;      // 참여 확정 수
    private int waitingCount;     // 응답 대기 수
    private String hostNickname;
    private List<Participant> members = new ArrayList<>();      // 참여 확정한 사람 (list)
    private List<Participant> participants = new ArrayList<>(); // 초대받은 사람 전부 + 상태 (detail)

    public Appointment() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getPlaceName() { return placeName; }
    public void setPlaceName(String placeName) { this.placeName = placeName; }

    public String getPlaceAddress() { return placeAddress; }
    public void setPlaceAddress(String placeAddress) { this.placeAddress = placeAddress; }

    public double getPlaceLat() { return placeLat; }
    public void setPlaceLat(double placeLat) { this.placeLat = placeLat; }

    public double getPlaceLng() { return placeLng; }
    public void setPlaceLng(double placeLng) { this.placeLng = placeLng; }

    public Timestamp getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(Timestamp appointmentTime) { this.appointmentTime = appointmentTime; }

    public Timestamp getEndTime() { return endTime; }
    public void setEndTime(Timestamp endTime) { this.endTime = endTime; }

    public String getPenaltyType() { return penaltyType; }
    public void setPenaltyType(String penaltyType) { this.penaltyType = penaltyType; }

    public String getPenaltyText() { return penaltyText; }
    public void setPenaltyText(String penaltyText) { this.penaltyText = penaltyText; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isHost() { return host; }
    public void setHost(boolean host) { this.host = host; }

    public String getMyStatus() { return myStatus; }
    public void setMyStatus(String myStatus) { this.myStatus = myStatus; }

    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }

    public int getWaitingCount() { return waitingCount; }
    public void setWaitingCount(int waitingCount) { this.waitingCount = waitingCount; }

    public String getHostNickname() { return hostNickname; }
    public void setHostNickname(String hostNickname) { this.hostNickname = hostNickname; }

    public List<Participant> getMembers() { return members; }
    public void setMembers(List<Participant> members) { this.members = members; }

    public List<Participant> getParticipants() { return participants; }
    public void setParticipants(List<Participant> participants) { this.participants = participants; }
}
