package com.goner.app.data.model;

// 약속 참여자 한 명 (서버 응답의 members / participants 항목)
public class Participant {

    private String nickname;
    private String friendCode;
    private String status;  // DbValues.PARTICIPANT_... (detail 만)
    private boolean host;   // 방장인지 (detail 만)
    private boolean me;     // 나인지 (detail 만)

    public Participant() {
    }

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getFriendCode() { return friendCode; }
    public void setFriendCode(String friendCode) { this.friendCode = friendCode; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isHost() { return host; }
    public void setHost(boolean host) { this.host = host; }

    public boolean isMe() { return me; }
    public void setMe(boolean me) { this.me = me; }
}
