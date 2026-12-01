package com.radar.app.data.model;

import java.io.Serializable;

public class RadarMember implements Serializable {

    private String uid;
    private String name;
    private String friendCode;
    private int colorResId;
    private boolean hasLocation = false;
    private double latitude;
    private double longitude;
    private boolean isMe;
    private String departTime;
    private boolean postponeAccepted;
    private String arrivalTime;
    private int pokeCount = 0;
    private int lateMinutes = 0;
    private boolean absent = false;

    public RadarMember(String uid, String name, String friendCode, int colorResId, boolean isMe,
                       String departTime, boolean postponeAccepted, String arrivalTime) {
        this.uid = uid;
        this.name = name;
        this.friendCode = friendCode;
        this.colorResId = colorResId;
        this.isMe = isMe;
        this.departTime = departTime;
        this.postponeAccepted = postponeAccepted;
        this.arrivalTime = arrivalTime;
    }

    public String getUid() { return uid; }
    public String getName() { return name; }
    public String getFriendCode() { return friendCode; }
    public int getColorResId() { return colorResId; }
    public boolean hasLocation() { return hasLocation; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isMe() { return isMe; }
    public String getDepartTime() { return departTime; }
    public boolean isPostponeAccepted() { return postponeAccepted; }
    public String getArrivalTime() { return arrivalTime; }
    public int getPokeCount() { return pokeCount; }
    public int getLateMinutes() { return lateMinutes; }
    public boolean isAbsent() { return absent; }

    public void setResult(int lateMinutes, boolean absent) {
        this.lateMinutes = lateMinutes;
        this.absent = absent;
    }

    public void setArrivalTime(String arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    public void setLocation(double latitude, double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.hasLocation = true;
    }

    public void copyLocalState(RadarMember old) {
        this.pokeCount = old.pokeCount;
        if (old.hasLocation) {
            setLocation(old.latitude, old.longitude);
        }
    }

    public void addPoke() {
        pokeCount++;
    }
}
