package com.goner.app.data.repo;

import androidx.annotation.Nullable;

import com.goner.app.ApiClient;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;

import org.json.JSONException;
import org.json.JSONObject;

// 서버 API 호출을 Task<JSONObject> 로 바꿔 주는 부분 (repo 들이 같이 씀)
// 200 이 아니면 실패로 보내고, 서버가 준 에러 코드("not_friend" 등)는 ServerException.code 에 담음
final class ServerApi {

    private ServerApi() {
    }

    static class ServerException extends Exception {
        final int status;
        final String code;

        ServerException(int status, String code) {
            super(status + " " + code);
            this.status = status;
            this.code = code;
        }
    }

    static Task<JSONObject> get(String url) {
        return call("GET", url, null);
    }

    static Task<JSONObject> post(String url, JSONObject body) {
        return call("POST", url, body.toString());
    }

    private static Task<JSONObject> call(String method, String url, @Nullable String body) {
        TaskCompletionSource<JSONObject> source = new TaskCompletionSource<>();
        ApiClient.request(method, url, body, new ApiClient.Callback() {
            @Override
            public void onResult(int statusCode, String text) {
                try {
                    JSONObject json = text == null || text.isEmpty() ? new JSONObject() : new JSONObject(text);
                    if (statusCode == 200) source.setResult(json);
                    else source.setException(new ServerException(statusCode, json.optString("error")));
                } catch (JSONException e) {
                    source.setException(e);
                }
            }

            @Override
            public void onError(Exception e) {
                source.setException(e);
            }
        });
        return source.getTask();
    }

    // 서버 에러 코드 꺼내기 (서버 에러가 아니면 null)
    @Nullable
    static String errorCode(@Nullable Exception e) {
        return e instanceof ServerException ? ((ServerException) e).code : null;
    }
}
