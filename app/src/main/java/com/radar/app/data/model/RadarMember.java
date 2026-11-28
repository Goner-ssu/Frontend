package com.radar.app.data.model;

public class RadarMember {

    private String name;
    private int colorResId;
    private double latitude;
    private double longitude;
    private boolean isMe;
    private String departTime;
    private boolean postponeAccepted;
    private int pokeCount = 0;

    public RadarMember(String name, int colorResId, double latitude, double longitude,
                       boolean isMe, String departTime, boolean postponeAccepted) {
        this.name = name;
        this.colorResId = colorResId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.isMe = isMe;
        this.departTime = departTime;
        this.postponeAccepted = postponeAccepted;
    }

    public String getName() { return name; }
    public int getColorResId() { return colorResId; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isMe() { return isMe; }
    public String getDepartTime() { return departTime; }
    public boolean isPostponeAccepted() { return postponeAccepted; }
    public int getPokeCount() { return pokeCount; }

    public void addPoke() {
        pokeCount++;
    }
}