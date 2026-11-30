package com.radar.app.data.model;

import java.util.List;

public class Appointment {

    private int id;
    private String title;
    private int month;
    private String date;
    private String time;
    private String place;
    private List<Participant> participants;

    public Appointment(int id, String title, int month, String date, String time,
                       String place, List<Participant> participants) {
        this.id = id;
        this.title = title;
        this.month = month;
        this.date = date;
        this.time = time;
        this.place = place;
        this.participants = participants;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public int getMonth() { return month; }
    public String getTime() { return time; }
    public String getPlace() { return place; }
    public void setTime(String time) { this.time = time; }
    public List<Participant> getParticipants() { return participants; }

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