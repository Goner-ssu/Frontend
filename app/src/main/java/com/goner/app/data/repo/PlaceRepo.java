package com.goner.app.data.repo;

import android.net.Uri;

import com.goner.app.ApiClient;
import com.goner.app.data.model.Place;
import com.google.android.gms.tasks.Task;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

// 장소 키워드 검색 (서버가 카카오 검색을 대신 해 줌, docs/API.md "PlaceSearch" 포트 8087)
public class PlaceRepo {

    public Task<List<Place>> search(String query) {
        String url = ApiClient.PLACE_SEARCH_URL + "/search?query=" + Uri.encode(query);
        return ServerApi.get(url).continueWith(task -> {
            JSONArray arr = task.getResult().getJSONArray("places");
            List<Place> list = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Place p = new Place();
                p.name = o.optString("name");
                // 도로명 주소 있으면 그걸로, 없으면 지번
                String road = o.optString("roadAddress");
                p.address = road.isEmpty() ? o.optString("address") : road;
                p.lat = o.optDouble("lat");
                p.lng = o.optDouble("lng");
                list.add(p);
            }
            return list;
        });
    }
}
