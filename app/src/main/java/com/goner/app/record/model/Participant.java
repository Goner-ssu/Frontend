package com.goner.app.record.model;

public class Participant {

    private String name;
    private String arrivalTime;
    private int lateMinutes;
    private boolean isMe;
    private boolean absent;

    public Participant(String name, String arrivalTime, int lateMinutes, boolean isMe, boolean absent) {
        this.name = name;
        this.arrivalTime = arrivalTime;
        this.lateMinutes = lateMinutes;
        this.isMe = isMe;
        this.absent = absent;
    }

    public String getName() { return name; }
    public String getArrivalTime() { return arrivalTime; }
    public int getLateMinutes() { return lateMinutes; }
    public boolean isMe() { return isMe; }
    public boolean isAbsent() { return absent; }

    public boolean isLate() {
        return absent || lateMinutes > 0;
    }
    public String getArrivalText() {
        if (absent) {
            return "도착하지 못했어요";
        } else if (isLate()) {
            return arrivalTime + " · " + lateMinutes + "분 지각";
        } else {
            if (lateMinutes == 0) {
                return arrivalTime + " · 정각 도착";
            }
            return arrivalTime + " · " + Math.abs(lateMinutes) + "분 일찍";
        }
    }
}