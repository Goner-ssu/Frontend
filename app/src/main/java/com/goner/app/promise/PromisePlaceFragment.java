package com.goner.app.promise;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.goner.app.BuildConfig;
import com.goner.app.R;
import com.goner.app.data.model.Place;
import com.goner.app.data.repo.PlaceRepo;
import com.naver.maps.geometry.LatLng;
import com.naver.maps.map.CameraAnimation;
import com.naver.maps.map.CameraUpdate;
import com.naver.maps.map.MapFragment;
import com.naver.maps.map.NaverMap;
import com.naver.maps.map.NaverMapOptions;
import com.naver.maps.map.overlay.Marker;
import com.naver.maps.map.util.MarkerIcons;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

// 약속 만들기 3단계: 장소 검색하거나 지도 눌러서 고르기
public class PromisePlaceFragment extends Fragment {

    private final PlaceRepo placeRepo = new PlaceRepo();
    private AppointmentDraft draft;
    private EditText editSearch;
    private TextView textPlace;
    private RecyclerView recyclerResults;
    private PlaceResultAdapter adapter;
    private Button buttonNext;
    private NaverMap naverMap;
    private Marker marker;

    public PromisePlaceFragment() {
        super(R.layout.fragment_create_place);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        draft = new ViewModelProvider(requireActivity()).get(CreatePromiseViewModel.class).getDraft();

        editSearch = view.findViewById(R.id.edit_search);
        textPlace = view.findViewById(R.id.text_place);
        recyclerResults = view.findViewById(R.id.recycler_results);
        buttonNext = view.findViewById(R.id.button_next);

        // 카드 모서리 둥글게 잘리게 (지도·검색 결과 목록이 카드 안에 뜸)
        view.findViewById(R.id.map_card).setClipToOutline(true);
        setupMap();

        adapter = new PlaceResultAdapter(this::selectPlace);
        recyclerResults.setAdapter(adapter);

        editSearch.setOnEditorActionListener((v, actionId, event) -> {
            // 물리 키보드 엔터는 IME_NULL로 들어오고 눌림·뗌 두 번 옴
            boolean enterKey = event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER;
            if (actionId != EditorInfo.IME_ACTION_SEARCH && !enterKey) return false;
            if (!enterKey || event.getAction() == KeyEvent.ACTION_DOWN) search();
            return true;
        });

        buttonNext.setOnClickListener(v -> {
            ((CreatePromiseActivity) requireActivity()).showNext(new PromiseFriendsFragment());
        });

        if (hasPlace()) showPlace(); // 뒤로 왔을 때 고른 장소 다시 보여줌
        updateButton();

        // 테스트용: debug 빌드에서만 버튼 보이고, 누르면 강남역으로 채움 (서버 배포되면 지워도 됨)
        if (BuildConfig.DEBUG) {
            View testButton = view.findViewById(R.id.button_test_place);
            testButton.setVisibility(View.VISIBLE);
            testButton.setOnClickListener(v -> {
                Place test = new Place();
                test.name = "강남역 2호선";
                test.address = "서울 강남구 강남대로 396";
                test.lng = 127.027619;
                test.lat = 37.497952;
                selectPlace(test);
            });
        }
    }

    // 레이더 화면이랑 같은 방식 (TextureView여야 카드 모서리대로 잘림)
    private void setupMap() {
        FragmentManager fm = getChildFragmentManager();
        MapFragment mapFragment = (MapFragment) fm.findFragmentById(R.id.map_fragment);
        if (mapFragment == null) {
            mapFragment = MapFragment.newInstance(new NaverMapOptions().useTextureView(true));
            fm.beginTransaction().add(R.id.map_fragment, mapFragment).commit();
        }
        mapFragment.getMapAsync(map -> {
            naverMap = map;
            map.getUiSettings().setZoomControlEnabled(false);
            marker = new Marker();
            marker.setIcon(MarkerIcons.BLACK);
            marker.setIconTintColor(ContextCompat.getColor(requireContext(), R.color.orange));
            map.setOnMapClickListener((point, latLng) -> pickOnMap(latLng, null));
            // 지도에 있는 건물·가게 아이콘 누르면 그 이름 그대로 씀
            map.setOnSymbolClickListener(symbol -> {
                pickOnMap(symbol.getPosition(), symbol.getCaption().replace('\n', ' '));
                return true;
            });
            if (hasPlace()) showMarker();
        });
    }

    // 지도 누른 곳에 마커 찍고 주소 찾아서 채움. 이름 없으면 짧은 주소를 이름으로
    private void pickOnMap(LatLng latLng, @Nullable String name) {
        recyclerResults.setVisibility(View.GONE);
        hideKeyboard();
        marker.setPosition(latLng);
        marker.setMap(naverMap);

        Geocoder geocoder = new Geocoder(requireContext(), Locale.KOREA);
        new Thread(() -> {
            String address = findAddress(geocoder, latLng);
            textPlace.post(() -> {
                // 그 사이 다른 곳 눌렀으면 옛날 결과는 버림
                if (!isAdded() || !latLng.equals(marker.getPosition())) return;
                Place place = new Place();
                place.address = address != null ? address
                        : String.format(Locale.US, "%.5f, %.5f", latLng.latitude, latLng.longitude);
                if (name != null && !name.isEmpty()) place.name = name;
                else if (address != null) place.name = shortAddress(address);
                else place.name = getString(R.string.create_place_map_pick);
                place.lat = latLng.latitude;
                place.lng = latLng.longitude;
                selectPlace(place);
            });
        }).start();
    }

    // "서울특별시 중구 서소문동 11-1" → "서소문동 11-1"
    static String shortAddress(String address) {
        String[] parts = address.trim().split("\\s+");
        if (parts.length <= 2) return address.trim();
        return parts[parts.length - 2] + " " + parts[parts.length - 1];
    }

    // 네트워크 타서 메인 스레드에서 부르면 안 됨. 못 찾으면 null
    @SuppressWarnings("deprecation")
    private static String findAddress(Geocoder geocoder, LatLng latLng) {
        try {
            List<Address> list = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1);
            if (list == null || list.isEmpty()) return null;
            String line = list.get(0).getAddressLine(0);
            return line == null ? null : line.replaceFirst("^대한민국 ", "");
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    private void showMarker() {
        if (naverMap == null) return;
        LatLng latLng = new LatLng(draft.placeLat, draft.placeLng);
        marker.setPosition(latLng);
        marker.setMap(naverMap);
        naverMap.moveCamera(CameraUpdate.scrollTo(latLng).animate(CameraAnimation.Easing));
    }

    // 검색창에서 엔터 → 서버 장소 검색 (서버가 카카오 키워드 검색 대신 해 줌)
    private void search() {
        String query = editSearch.getText().toString().trim();
        if (query.isEmpty()) return;
        hideKeyboard();

        placeRepo.search(query)
                .addOnSuccessListener(places -> {
                    if (!isAdded()) return;
                    if (places.isEmpty()) {
                        recyclerResults.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), R.string.create_place_no_result, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    adapter.setItems(places);
                    recyclerResults.setVisibility(View.VISIBLE);
                })
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(requireContext(), R.string.create_place_failed, Toast.LENGTH_SHORT).show();
                });
    }

    // 검색 결과에서 고르면 그 장소 이름·주소·좌표로 채움
    private void selectPlace(Place place) {
        recyclerResults.setVisibility(View.GONE);
        draft.placeName = place.name;
        draft.placeAddress = place.address;
        draft.placeLat = place.lat;
        draft.placeLng = place.lng;
        showPlace();
        showMarker();
        updateButton();
    }

    private void showPlace() {
        textPlace.setText(getString(R.string.create_place_info, draft.placeName, draft.placeAddress));
    }

    private boolean hasPlace() {
        return draft.placeName != null && draft.placeAddress != null
                && (draft.placeLat != 0 || draft.placeLng != 0);
    }

    // 이름·주소·좌표 다 있을 때만 다음 가능
    private void updateButton() {
        buttonNext.setEnabled(hasPlace());
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(editSearch.getWindowToken(), 0);
        editSearch.clearFocus();
    }
}
