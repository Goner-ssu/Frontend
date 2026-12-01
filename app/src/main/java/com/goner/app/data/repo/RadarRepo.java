package com.goner.app.data.repo;

import com.google.android.gms.tasks.Task;

import org.json.JSONObject;

public final class RadarRepo {

    private RadarRepo() {
    }

    public static Task<JSONObject> get(String url) {
        return ServerApi.get(url);
    }

    public static Task<JSONObject> post(String url, JSONObject body) {
        return ServerApi.post(url, body);
    }

    public static String errorCode(Exception e) {
        String code = ServerApi.errorCode(e);
        return code != null ? code : "network_error";
    }
}
