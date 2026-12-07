package com.goner.app.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.goner.app.R;
import com.goner.app.common.ConfirmDialog;
import com.goner.app.data.DbValues;
import com.goner.app.data.model.Appointment;
import com.goner.app.data.model.FriendRequest;
import com.goner.app.data.repo.AppointmentRepo;
import com.goner.app.data.repo.FriendRepo;
import com.goner.app.data.repo.UserRepo;
import com.goner.app.friend.AddFriendActivity;
import com.goner.app.friend.FriendActivity;
import com.goner.app.notification.NotificationActivity;
import com.goner.app.notification.NotificationSeen;
import com.goner.app.promise.CreatePromiseActivity;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private static final String REQUEST_DELETE = "delete_promise";
    private static final String KEY_DELETE_ID = "delete_id";

    private final AppointmentRepo appointmentRepo = new AppointmentRepo();
    private final FriendRepo friendRepo = new FriendRepo();
    private final UserRepo userRepo = new UserRepo();
    private String uid;
    private PromiseAdapter adapter;
    private RecyclerView recycler;
    private SwipeRefreshLayout swipe;
    private View emptyLayout;
    private View progress;
    private View unreadDot;
    private String deleteId; // 삭제 확인창 띄운 약속

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        uid = FirebaseAuth.getInstance().getUid();
        if (savedInstanceState != null) deleteId = savedInstanceState.getString(KEY_DELETE_ID);

        emptyLayout = view.findViewById(R.id.layout_empty);
        progress = view.findViewById(R.id.progress_home);
        unreadDot = view.findViewById(R.id.unread_dot);
        recycler = view.findViewById(R.id.recycler_promises);
        swipe = view.findViewById(R.id.swipe_home);
        swipe.setOnRefreshListener(this::load);

        adapter = new PromiseAdapter(this::showMenu);
        recycler.setAdapter(adapter);

        view.findViewById(R.id.button_bell).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationActivity.class)));
        view.findViewById(R.id.button_add).setOnClickListener(v -> showAddMenu());
        view.findViewById(R.id.button_create).setOnClickListener(v -> openCreatePromise());
        view.findViewById(R.id.button_add_friend).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), FriendActivity.class)));

        getChildFragmentManager().setFragmentResultListener(REQUEST_DELETE, getViewLifecycleOwner(),
                (key, result) -> deletePromise());

        if (uid == null) showList(false); // 로그인 전이면 불러올 게 없어서 바로 빈 상태
    }

    // 서버 /list 로 내 약속 + 초대 읽어서 카드 목록, 초대·친구 요청으로 벨 점
    // (서버 API 는 실시간이 아니라 화면 보일 때마다 다시 읽음)
    private void load() {
        if (uid == null) return;
        Task<AppointmentRepo.MyAppointments> listTask = userRepo.getUser(uid)
                .continueWithTask(t -> appointmentRepo.listMine(t.getResult() == null ? null : t.getResult().getFriendCode()));
        Task<List<FriendRequest>> requestTask = friendRepo.listReceived();

        listTask.addOnSuccessListener(result -> {
                    if (adapter == null) return;
                    List<Appointment> list = new ArrayList<>();
                    for (Appointment a : result.appointments) {
                        if (!DbValues.APPOINTMENT_ENDED.equals(a.getStatus())) list.add(a); // 끝난 건 기록 보기에서
                    }
                    adapter.setItems(list); // 서버가 약속 시각 순으로 줌
                    showList(!list.isEmpty());
                })
                .addOnFailureListener(e -> {
                    if (adapter == null) return;
                    showList(false);
                    Snackbar.make(requireView(), R.string.home_load_failed, Snackbar.LENGTH_SHORT).show();
                });

        // 안 읽은 알림 있으면 벨에 점. 알림 화면과 같은 기준 (받은 친구 요청 + 약속 초대 중 아직 안 본 것)
        Tasks.whenAllSuccess(requestTask, listTask).addOnSuccessListener(results -> {
            if (!isAdded()) return;
            @SuppressWarnings("unchecked")
            List<FriendRequest> requests = (List<FriendRequest>) results.get(0);
            AppointmentRepo.MyAppointments mine = (AppointmentRepo.MyAppointments) results.get(1);
            boolean unread = NotificationSeen.hasUnread(requireContext(), requests, mine.invitations);
            unreadDot.setVisibility(unread ? View.VISIBLE : View.GONE);
        });
    }

    // 다른 화면 갔다 오면 다시 읽음 (약속 만들기·초대 응답 후, 알림 화면 본 뒤 벨 점)
    @Override
    public void onResume() {
        super.onResume();
        load();
    }

    // 하단 탭으로 홈이 다시 보일 때
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) load();
    }

    // 불러오기 끝나면 로딩 숨기고 목록 / 빈 상태 중 하나만 보임
    private void showList(boolean hasItems) {
        progress.setVisibility(View.GONE);
        swipe.setRefreshing(false);
        recycler.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        emptyLayout.setVisibility(hasItems ? View.GONE : View.VISIBLE);
    }

    // + 버튼
    private void showAddMenu() {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View view = getLayoutInflater().inflate(R.layout.sheet_add_menu, null);
        view.findViewById(R.id.menu_add_promise).setOnClickListener(v -> {
            sheet.dismiss();
            openCreatePromise();
        });
        view.findViewById(R.id.menu_add_friend).setOnClickListener(v -> {
            sheet.dismiss();
            openAddFriend();
        });
        sheet.setContentView(view);
        sheet.show();
    }

    private void openCreatePromise() {
        startActivity(new Intent(requireContext(), CreatePromiseActivity.class));
    }

    private void openAddFriend() {
        startActivity(new Intent(requireContext(), AddFriendActivity.class));
    }

    private void showMenu(Appointment appointment) {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View view = getLayoutInflater().inflate(R.layout.sheet_promise_menu, null);
        view.findViewById(R.id.menu_edit).setOnClickListener(v -> {
            sheet.dismiss();
            Intent intent = new Intent(requireContext(), CreatePromiseActivity.class);
            intent.putExtra(CreatePromiseActivity.EXTRA_APPOINTMENT_ID, appointment.getId());
            startActivity(intent);
        });
        view.findViewById(R.id.menu_delete).setOnClickListener(v -> {
            sheet.dismiss();
            deleteId = appointment.getId();
            ConfirmDialog.show(getChildFragmentManager(), REQUEST_DELETE,
                    getString(R.string.delete_promise_title),
                    getString(R.string.delete_promise_message),
                    getString(R.string.delete));
        });
        sheet.setContentView(view);
        sheet.show();
    }

    private void deletePromise() {
        if (deleteId == null) return;
        appointmentRepo.delete(deleteId)
                .addOnSuccessListener(v -> load())
                .addOnFailureListener(e -> {
                    if (isAdded()) Toast.makeText(requireContext(), R.string.delete_failed, Toast.LENGTH_SHORT).show();
                });
        deleteId = null;
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_DELETE_ID, deleteId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        adapter = null;
    }
}
