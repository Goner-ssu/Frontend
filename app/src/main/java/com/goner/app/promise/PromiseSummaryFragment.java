package com.goner.app.promise;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.goner.app.R;
import com.goner.app.data.model.Friend;
import com.goner.app.data.repo.AppointmentRepo;
import com.goner.app.main.MainActivity;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// 약속 만들기 마지막: 입력한 내용 확인하고 저장
public class PromiseSummaryFragment extends Fragment {

    private final AppointmentRepo appointmentRepo = new AppointmentRepo();
    private AppointmentDraft draft;

    public PromiseSummaryFragment() {
        super(R.layout.fragment_create_summary);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        draft = new ViewModelProvider(requireActivity()).get(CreatePromiseViewModel.class).getDraft();

        SimpleDateFormat timeFormat = new SimpleDateFormat("M월 d일 (E) a h:mm", Locale.KOREA);
        String time = draft.appointmentTime == null ? "" : timeFormat.format(draft.appointmentTime.toDate());

        // 친구 이름 "민수, 지현, 준호"
        List<String> names = new ArrayList<>();
        for (Friend f : draft.selectedFriends) names.add(f.getNickname());
        int count = draft.selectedFriends.size();


        setRow(view.findViewById(R.id.row_title), R.string.summary_label_title, draft.title, null,
                CreatePromiseActivity.STEP_NAME);
        setRow(view.findViewById(R.id.row_time), R.string.summary_label_time, time, null,
                CreatePromiseActivity.STEP_TIME);
        setRow(view.findViewById(R.id.row_place), R.string.summary_label_place, draft.placeName, draft.placeAddress,
                CreatePromiseActivity.STEP_PLACE);
        setRow(view.findViewById(R.id.row_friends), R.string.summary_label_friends, String.join(", ", names),
                getString(R.string.summary_friends_count, count, count + 1),
                CreatePromiseActivity.STEP_FRIENDS);
        String penalty = PenaltyText.of(requireContext(), draft.penalty_type, draft.penalty_text);
        setRow(view.findViewById(R.id.row_penalty), R.string.summary_label_penalty,
                penalty == null ? getString(R.string.penalty_none) : penalty,
                penalty == null ? null : getString(R.string.summary_penalty_target),
                CreatePromiseActivity.STEP_PENALTY);

        // 수정일 때: 참여자 변경은 아직 저장 못 해서 친구 칸 "수정" 숨김, 버튼은 "저장하기"
        if (draft.appointmentId != null) {
            view.findViewById(R.id.row_friends).findViewById(R.id.button_edit).setVisibility(View.INVISIBLE);
            ((TextView) view.findViewById(R.id.button_create)).setText(R.string.summary_save_edit);
        }
        view.findViewById(R.id.button_create).setOnClickListener(v -> save());
    }

    // 요약 카드 한 줄 채우기 (sub 가 null 이면 보조 문구 숨김)
    private void setRow(View row, int labelRes, String value, @Nullable String sub, int step) {
        ((TextView) row.findViewById(R.id.text_label)).setText(labelRes);
        ((TextView) row.findViewById(R.id.text_value)).setText(value);
        TextView subView = row.findViewById(R.id.text_sub);
        subView.setText(sub);
        subView.setVisibility(sub == null ? View.GONE : View.VISIBLE);
        row.findViewById(R.id.button_edit).setOnClickListener(v ->
                ((CreatePromiseActivity) requireActivity()).goToStep(step));
    }

    private void save() {
        if (FirebaseAuth.getInstance().getUid() == null) {
            Toast.makeText(requireContext(), R.string.create_need_login, Toast.LENGTH_SHORT).show();
            return;
        }
        CreatePromiseActivity activity = (CreatePromiseActivity) requireActivity();
        activity.showLoading(true);

        AppointmentRepo.Form form = new AppointmentRepo.Form();
        form.title = draft.title;
        form.placeName = draft.placeName;
        form.placeAddress = draft.placeAddress;
        form.placeLat = draft.placeLat;
        form.placeLng = draft.placeLng;
        form.appointmentTime = draft.appointmentTime;
        form.penaltyType = draft.penalty_type;
        form.penaltyText = draft.penalty_text;

        Task<String> task;
        if (draft.appointmentId != null) {
            // 수정: 초대한 친구는 못 바꿈 (서버 /update 가 invitees 안 받음)
            task = appointmentRepo.update(draft.appointmentId, form).continueWith(t -> {
                t.getResult();
                return draft.appointmentId;
            });
        } else {
            for (Friend f : draft.selectedFriends) form.inviteeCodes.add(f.getFriendCode());
            task = appointmentRepo.create(form);
        }

        task.addOnSuccessListener(id -> {
                    if (!isAdded()) return;
                    if (draft.appointmentId == null) {
                        // 새로 만든 거면 생성 완료 화면
                        activity.showCreated(id);
                        return;
                    }
                    // 수정이면 홈으로 가서 토스트
                    Intent intent = new Intent(requireContext(), MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    intent.putExtra(MainActivity.EXTRA_TOAST, getString(R.string.home_toast_edited));
                    startActivity(intent);
                    requireActivity().finish();
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    Log.w("PromiseSummary", "약속 저장 실패", e);
                    activity.showLoading(false);
                    Toast.makeText(requireContext(), R.string.create_failed, Toast.LENGTH_SHORT).show();
                });
    }
}
