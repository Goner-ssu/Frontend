package com.radar.app.data.model;

public class RadarMember {

    private String name;
    private int colorResId;
    private double latitude;
    private double longitude;
    private boolean isMe;

    public RadarMember(String name, int colorResId, double latitude, double longitude, boolean isMe) {
        this.name = name;
        this.colorResId = colorResId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.isMe = isMe;
    }

    public String getName() { return name; }
    public int getColorResId() { return colorResId; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isMe() { return isMe; }
}