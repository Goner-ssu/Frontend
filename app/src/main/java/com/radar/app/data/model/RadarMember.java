package com.radar.app.data.model;

public class RadarMember {

    private String name;
    private int colorResId;
    private double latitude;
    private double longitude;
    private boolean isMe;
    private String departTime;
    private int pokeCount = 0;

    public RadarMember(String name, int colorResId, double latitude, double longitude,
                       boolean isMe, String departTime) {
        this.name = name;
        this.colorResId = colorResId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.isMe = isMe;
        this.departTime = departTime;
    }

    public String getName() { return name; }
    public int getColorResId() { return colorResId; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isMe() { return isMe; }
    public String getDepartTime() { return departTime; }
    public int getPokeCount() { return pokeCount; }

    public void addPoke() {
        pokeCount++;
    }
}