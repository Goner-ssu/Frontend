package com.radar.app.data.api;

import android.os.Handler;
import android.os.Looper;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

// 백엔드 API 호출. 로그인 토큰을 헤더에 붙이고 결과는 메인 스레드로 돌려줌
public class ApiClient {

    public static final String APPOINTMENT = "https://appointment-1060141471388.asia-northeast3.run.app";
    public static final String RECORD = "https://record-1060141471388.asia-northeast3.run.app";
    public static final String POSTPONE = "https://postpone-1060141471388.asia-northeast3.run.app";
    public static final String NOTIFICATION = "https://notification-1060141471388.asia-northeast3.run.app";
    public static final String ARRIVAL = "https://arrival-1060141471388.asia-northeast3.run.app";

    public interface Callback {
        void onSuccess(JSONObject result);
        void onError(String error);
    }

    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static void get(String url, Callback callback) {
        request("GET", url, null, callback);
    }

    public static void post(String url, JSONObject body, Callback callback) {
        request("POST", url, body, callback);
    }

    private static void request(String method, String url, JSONObject body, Callback callback) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            callback.onError("not_logged_in");
            return;
        }
        user.getIdToken(false).addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                callback.onError("token_failed");
                return;
            }
            String token = task.getResult().getToken();
            new Thread(() -> send(method, url, body, token, callback)).start();
        });
    }

    private static void send(String method, String url, JSONObject body, String token, Callback callback) {
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Authorization", "Bearer " + token);
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                OutputStream out = conn.getOutputStream();
                out.write(body.toString().getBytes("UTF-8"));
                out.close();
            }

            int code = conn.getResponseCode();
            InputStream in = code < 400 ? conn.getInputStream() : conn.getErrorStream();
            StringBuilder sb = new StringBuilder();
            if (in != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
            }
            conn.disconnect();

            JSONObject json = sb.length() > 0 ? new JSONObject(sb.toString()) : new JSONObject();
            if (code < 400) {
                mainHandler.post(() -> callback.onSuccess(json));
            } else {
                String error = json.optString("error", "http_" + code);
                mainHandler.post(() -> callback.onError(error));
            }
        } catch (Exception e) {
            mainHandler.post(() -> callback.onError("network_error"));
        }
    }
}
