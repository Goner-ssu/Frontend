package com.goner.app.data.repo;

import com.goner.app.ApiClient;
import com.goner.app.data.model.Friend;
import com.goner.app.data.model.FriendRequest;
import com.goner.app.data.model.User;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

// 친구 관련은 전부 서버 API (docs/API.md "Friend", 포트 8086). Firestore 규칙상 앱이 직접 못 씀
// 서버는 상대를 friendCode 로 구분함 (uid 안 알려줌)
public class FriendRepo {

    private static final String URL = ApiClient.FRIEND_URL;
    private static final long REQUEST_EXPIRE_MILLIS = TimeUnit.DAYS.toMillis(7);

    // 코드 검색 결과 (친구 추가 검색, QR 스캔, 초대 링크가 같이 씀)
    public static class SearchResult {
        public static final int NOT_FOUND = 0; // 없는 코드
        public static final int ME = 1;        // 내 코드
        public static final int FRIEND = 2;    // 이미 친구
        public static final int SENT = 3;      // 내가 이미 요청 보냄
        public static final int RECEIVED = 4;  // 상대가 나한테 요청 보냄 → 수락 가능
        public static final int NONE = 5;      // 요청 보낼 수 있음

        public int state;
        public User user;              // NOT_FOUND 면 null (nickname, friendCode 만 있음)
        public FriendRequest request;  // SENT / RECEIVED 일 때 그 요청
    }

    // GET /list
    public Task<List<Friend>> listFriends() {
        return ServerApi.get(URL + "/list").continueWith(task -> {
            JSONArray arr = task.getResult().getJSONArray("friends");
            List<Friend> list = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Friend f = new Friend();
                f.setNickname(o.optString("nickname"));
                f.setFriendCode(o.optString("friendCode"));
                list.add(f);
            }
            list.sort((a, b) -> a.getNickname().compareTo(b.getNickname()));
            return list;
        });
    }

    public Task<Long> countFriends() {
        return listFriends().continueWith(task -> (long) task.getResult().size());
    }

    public Task<Void> removeFriend(String friendCode) {
        return post("/remove", friendCode);
    }

    // GET /requests 의 받은 요청 (만료된 건 서버가 빼 줌)
    public Task<List<FriendRequest>> listReceived() {
        return listRequests("received");
    }

    public Task<List<FriendRequest>> listSent() {
        return listRequests("sent");
    }

    private Task<List<FriendRequest>> listRequests(String key) {
        boolean sent = key.equals("sent");
        return ServerApi.get(URL + "/requests").continueWith(task -> {
            JSONArray arr = task.getResult().getJSONArray(key);
            List<FriendRequest> list = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                list.add(toRequest(arr.getJSONObject(i), sent));
            }
            return list;
        });
    }

    // 서버 요청 항목 → FriendRequest. 상대 정보만 오니까 sent 면 to*, 받은 거면 from* 에 넣음
    private FriendRequest toRequest(JSONObject o, boolean sent) {
        FriendRequest r = new FriendRequest();
        String code = o.optString("friendCode");
        String nickname = o.optString("nickname");
        r.setId((sent ? "sent:" : "received:") + code); // 화면에서 구분용
        if (sent) {
            r.setToFriendCode(code);
            r.setToNickname(nickname);
        } else {
            r.setFromFriendCode(code);
            r.setFromNickname(nickname);
        }
        Date created = o.has("createdAt") ? Date.from(Instant.parse(o.optString("createdAt"))) : new Date();
        r.setCreatedAt(new Timestamp(created));
        r.setExpiresAt(new Timestamp(new Date(created.getTime() + REQUEST_EXPIRE_MILLIS)));
        return r;
    }

    // 받은 요청 수락 / 거절, 보낸 요청 취소
    public Task<Void> accept(FriendRequest request) {
        return post("/accept", request.getFromFriendCode());
    }

    public Task<Void> reject(FriendRequest request) {
        return post("/reject", request.getFromFriendCode());
    }

    public Task<Void> cancel(FriendRequest request) {
        return post("/cancel", request.getToFriendCode());
    }

    // 요청 보내고, 화면에 쓸 보낸 요청을 만들어서 돌려줌
    public Task<FriendRequest> sendRequest(User to) {
        return post("/request", to.getFriendCode()).continueWith(task -> {
            task.getResult();
            FriendRequest r = new FriendRequest();
            r.setId("sent:" + to.getFriendCode());
            r.setToFriendCode(to.getFriendCode());
            r.setToNickname(to.getNickname());
            Date now = new Date();
            r.setCreatedAt(new Timestamp(now));
            r.setExpiresAt(new Timestamp(new Date(now.getTime() + REQUEST_EXPIRE_MILLIS)));
            return r;
        });
    }

    // 초대 링크 "친구 되기": 요청 보내는데, 상대가 이미 나한테 보낸 상태면 그걸 수락. 바로 친구 됐으면 true
    public Task<Boolean> befriend(String friendCode) {
        return post("/request", friendCode).continueWithTask(task -> {
            if ("request_received".equals(ServerApi.errorCode(task.getException()))) {
                return post("/accept", friendCode).continueWith(t -> {
                    t.getResult();
                    return true;
                });
            }
            task.getResult();
            return Tasks.forResult(false);
        });
    }

    // 코드 검색 + 친구/요청 상태. /search 가 상태를 안 줘서 /list, /requests 도 같이 봄
    public Task<SearchResult> search(String code) {
        Task<JSONObject> searchTask = ServerApi.get(URL + "/search?code=" + code);
        Task<List<Friend>> friendsTask = listFriends();
        Task<List<FriendRequest>> sentTask = listSent();
        Task<List<FriendRequest>> receivedTask = listReceived();
        return Tasks.whenAllComplete(searchTask, friendsTask, sentTask, receivedTask).continueWith(t -> {
            SearchResult result = new SearchResult();
            if ("user_not_found".equals(ServerApi.errorCode(searchTask.getException()))) {
                result.state = SearchResult.NOT_FOUND;
                return result;
            }
            JSONObject o = searchTask.getResult(); // 다른 에러면 여기서 실패로 넘어감
            User user = new User();
            user.setNickname(o.optString("nickname"));
            user.setFriendCode(o.optString("friendCode"));
            result.user = user;

            if (o.optBoolean("isMe")) {
                result.state = SearchResult.ME;
                return result;
            }
            for (Friend f : friendsTask.getResult()) {
                if (code.equals(f.getFriendCode())) {
                    result.state = SearchResult.FRIEND;
                    return result;
                }
            }
            result.request = find(sentTask.getResult(), code, true);
            if (result.request != null) {
                result.state = SearchResult.SENT;
                return result;
            }
            result.request = find(receivedTask.getResult(), code, false);
            result.state = result.request != null ? SearchResult.RECEIVED : SearchResult.NONE;
            return result;
        });
    }

    private FriendRequest find(List<FriendRequest> list, String code, boolean sent) {
        for (FriendRequest r : list) {
            if (code.equals(sent ? r.getToFriendCode() : r.getFromFriendCode())) return r;
        }
        return null;
    }

    private Task<Void> post(String path, String friendCode) {
        JSONObject body = new JSONObject();
        try {
            body.put("friendCode", friendCode);
        } catch (JSONException e) {
            return Tasks.forException(e);
        }
        return ServerApi.post(URL + path, body).continueWith(task -> {
            task.getResult();
            return null;
        });
    }
}
