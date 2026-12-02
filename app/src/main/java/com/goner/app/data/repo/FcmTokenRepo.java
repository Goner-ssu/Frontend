package com.goner.app.data.repo;

import com.goner.app.ApiClient;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.messaging.FirebaseMessaging;

import org.json.JSONException;
import org.json.JSONObject;

// 푸시 받을 기기 토큰을 알림 서버에 등록/삭제 (저장은 서버가 함, 로그인 상태에서만 호출)
public final class FcmTokenRepo {

    private static final String URL = ApiClient.NOTIFICATION_URL;

    private FcmTokenRepo() {
    }

    // 로그인 후 앱 켤 때
    public static Task<Void> register() {
        return FirebaseMessaging.getInstance().getToken().onSuccessTask(FcmTokenRepo::register);
    }

    // 토큰 바뀌었을 때 (onNewToken)
    public static Task<Void> register(String token) {
        return send("/token", token);
    }

    // 로그아웃 직전 (로그아웃하고 나면 인증이 없어서 못 지움)
    public static Task<Void> unregister() {
        return FirebaseMessaging.getInstance().getToken().onSuccessTask(token -> send("/token/delete", token));
    }

    private static Task<Void> send(String path, String token) {
        try {
            JSONObject body = new JSONObject().put("token", token);
            return ServerApi.post(URL + path, body).continueWith(task -> {
                task.getResult();
                return null;
            });
        } catch (JSONException e) {
            return Tasks.forException(e);
        }
    }
}
