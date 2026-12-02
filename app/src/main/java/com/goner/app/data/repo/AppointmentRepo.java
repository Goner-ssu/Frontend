package com.goner.app.data.repo;

import androidx.annotation.Nullable;

import com.goner.app.ApiClient;
import com.goner.app.data.model.Appointment;
import com.goner.app.data.model.Participant;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

// 약속은 전부 서버 API (docs/API.md "Appointment", 포트 8088). Firestore 규칙상 앱은 쓰기 불가
public class AppointmentRepo {

    private static final String URL = ApiClient.APPOINTMENT_URL;

    // GET /list 결과: 참여 중인 약속 + 초대받고 아직 응답 안 한 약속
    public static class MyAppointments {
        public List<Appointment> appointments = new ArrayList<>();
        public List<Appointment> invitations = new ArrayList<>();
    }

    // 약속 만들 때·수정할 때 보내는 값
    public static class Form {
        public String title;
        public String placeName;
        public String placeAddress;
        public double placeLat;
        public double placeLng;
        public Timestamp appointmentTime;
        public String penaltyType;
        public String penaltyText;
        public List<String> inviteeCodes = new ArrayList<>(); // 만들 때만 (친구코드)
    }

    // myFriendCode: 목록 응답에 방장 표시가 없어서, 첫 참여자(=방장)가 나인지로 판단하려고 받음
    public Task<MyAppointments> listMine(@Nullable String myFriendCode) {
        return ServerApi.get(URL + "/list").continueWith(task -> {
            JSONObject o = task.getResult();
            MyAppointments result = new MyAppointments();
            JSONArray joined = o.getJSONArray("appointments");
            for (int i = 0; i < joined.length(); i++) {
                result.appointments.add(toAppointment(joined.getJSONObject(i), myFriendCode));
            }
            JSONArray invited = o.getJSONArray("invitations");
            for (int i = 0; i < invited.length(); i++) {
                Appointment a = toAppointment(invited.getJSONObject(i), myFriendCode);
                a.setHost(false);
                result.invitations.add(a);
            }
            return result;
        });
    }

    // GET /detail. 초대 링크로 온 사람(myStatus NONE)은 참여자 목록이 빈 배열
    public Task<Appointment> detail(String id) {
        return ServerApi.get(URL + "/detail?id=" + id).continueWith(task -> {
            JSONObject o = task.getResult();
            Appointment a = toAppointment(o, null);
            a.setPlaceAddress(o.optString("placeAddress"));
            a.setPlaceLat(o.optDouble("placeLat"));
            a.setPlaceLng(o.optDouble("placeLng"));
            a.setEndTime(toTimestamp(o.optString("endTime")));
            a.setPenaltyType(o.optString("penaltyType"));
            a.setPenaltyText(o.optString("penaltyText"));
            a.setHost(o.optBoolean("isHost"));
            a.setMyStatus(o.optString("myStatus"));

            JSONArray arr = o.getJSONArray("participants");
            List<Participant> list = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject p = arr.getJSONObject(i);
                Participant part = toParticipant(p);
                part.setStatus(p.optString("status"));
                part.setHost(p.optBoolean("isHost"));
                part.setMe(p.optBoolean("isMe"));
                if (part.isHost()) a.setHostNickname(part.getNickname());
                list.add(part);
            }
            a.setParticipants(list);
            return a;
        });
    }

    // POST /create → 새 약속 id
    public Task<String> create(Form form) {
        try {
            JSONObject body = toBody(form);
            body.put("invitees", new JSONArray(form.inviteeCodes));
            return ServerApi.post(URL + "/create", body)
                    .continueWith(task -> task.getResult().getString("appointmentId"));
        } catch (JSONException e) {
            return Tasks.forException(e);
        }
    }

    // POST /update (방장만, 약속 1시간 전까지). 초대한 친구는 못 바꿈
    public Task<Void> update(String id, Form form) {
        try {
            JSONObject body = toBody(form);
            body.put("appointmentId", id);
            return done(ServerApi.post(URL + "/update", body));
        } catch (JSONException e) {
            return Tasks.forException(e);
        }
    }

    public Task<Void> delete(String id) {
        return post("/delete", id);
    }

    // 초대 수락 / 거절 (모두 응답하면 서버가 status 를 CONFIRMED 로)
    public Task<Void> join(String id) {
        return post("/join", id);
    }

    public Task<Void> decline(String id) {
        return post("/decline", id);
    }

    private Task<Void> post(String path, String id) {
        try {
            return done(ServerApi.post(URL + path, new JSONObject().put("appointmentId", id)));
        } catch (JSONException e) {
            return Tasks.forException(e);
        }
    }

    private Task<Void> done(Task<JSONObject> task) {
        return task.continueWith(t -> {
            t.getResult();
            return null;
        });
    }

    private static final DateTimeFormatter SERVER_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private JSONObject toBody(Form form) throws JSONException {
        // 서버는 "2027-01-01T19:00:00+09:00" 같은 시각 문자열을 받음
        String time = form.appointmentTime.toDate().toInstant()
                .atZone(ZoneId.of("Asia/Seoul")).format(SERVER_TIME); // toString()은 초가 0이면 ":00"을 빼먹어서 서버가 invalid_time 냄
        return new JSONObject()
                .put("title", form.title)
                .put("placeName", form.placeName)
                .put("placeAddress", form.placeAddress)
                .put("placeLat", form.placeLat)
                .put("placeLng", form.placeLng)
                .put("appointmentTime", time)
                .put("penaltyType", form.penaltyType)
                .put("penaltyText", form.penaltyText == null ? "" : form.penaltyText);
    }

    // 목록·상세 공통 칸
    private Appointment toAppointment(JSONObject o, @Nullable String myFriendCode) throws JSONException {
        Appointment a = new Appointment();
        a.setId(o.getString("id"));
        a.setTitle(o.optString("title"));
        a.setPlaceName(o.optString("placeName"));
        a.setAppointmentTime(toTimestamp(o.optString("appointmentTime")));
        a.setStatus(o.optString("status"));
        a.setMemberCount(o.optInt("memberCount"));
        a.setWaitingCount(o.optInt("waitingCount"));

        JSONArray arr = o.getJSONArray("members");
        List<Participant> members = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) members.add(toParticipant(arr.getJSONObject(i)));
        a.setMembers(members);
        // 참여자 배열 맨 앞이 방장 (방장은 나가기 불가라 항상 첫 번째)
        if (!members.isEmpty()) {
            Participant first = members.get(0);
            a.setHostNickname(first.getNickname());
            a.setHost(myFriendCode != null && myFriendCode.equals(first.getFriendCode()));
        }
        return a;
    }

    private Participant toParticipant(JSONObject o) {
        Participant p = new Participant();
        p.setNickname(o.optString("nickname"));
        p.setFriendCode(o.optString("friendCode"));
        return p;
    }

    private Timestamp toTimestamp(String text) {
        if (text == null || text.isEmpty()) return null;
        return new Timestamp(Date.from(Instant.parse(text)));
    }
}
