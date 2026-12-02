package com.goner.app.data.repo;

import com.goner.app.ApiClient;
import com.goner.app.data.DbPaths;
import com.goner.app.data.model.User;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import org.json.JSONException;
import org.json.JSONObject;

// 사용자 정보 읽기 (Firestore), 알람 설정 저장 (서버)
public class UserRepo {

    // 실시간으로 받을 때 (문서 없으면 null)
    public interface UserListener {
        void onChanged(User user);
    }

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    // users/{uid} 한 명 (문서 없으면 null)
    public Task<User> getUser(String uid) {
        return db.collection(DbPaths.USERS).document(uid).get()
                .continueWith(task -> toUser(task.getResult()));
    }

    // users/{uid} 바뀔 때마다 받음 (마이페이지). 화면 끝날 때 remove() 해야 함
    public ListenerRegistration listenUser(String uid, UserListener listener) {
        return db.collection(DbPaths.USERS).document(uid)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;
                    listener.onChanged(toUser(value));
                });
    }

    // 알람 ON/OFF. 서버가 users.notificationEnabled 에 저장하고 푸시 보낼 때 이 값을 봄
    public Task<Void> setNotiEnabled(boolean enabled) {
        try {
            JSONObject body = new JSONObject().put("enabled", enabled);
            return ServerApi.post(ApiClient.NOTIFICATION_URL + "/setting", body).continueWith(task -> {
                task.getResult();
                return null;
            });
        } catch (JSONException e) {
            return Tasks.forException(e);
        }
    }

    // 서버가 users 문서에 uid 필드를 안 넣어서 문서 id 로 채움
    private static User toUser(DocumentSnapshot doc) {
        User user = doc.toObject(User.class);
        if (user != null) user.setUid(doc.getId());
        return user;
    }
}
