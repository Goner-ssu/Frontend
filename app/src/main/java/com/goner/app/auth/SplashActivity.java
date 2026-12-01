package com.goner.app.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.goner.app.LoginActivity;
import com.goner.app.OnboardingActivity;
import com.goner.app.R;
import com.goner.app.data.repo.UserRepo;
import com.goner.app.main.MainActivity;
import com.google.firebase.auth.FirebaseAuth;

// 스플래시: 1.2초 보여주고 로그인 / 온보딩 / 메인 중 하나로 보냄
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY_MS = 1200L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable navigate = this::navigateNext;
    private final UserRepo userRepo = new UserRepo();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        handler.postDelayed(navigate, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        // 대기 중에 뒤로가기로 나가면 다음 화면 안 띄움
        handler.removeCallbacks(navigate);
        super.onDestroy();
    }

    private void navigateNext() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) { // 로그인 안 됨 → 팀원 로그인 화면 (로그인 후 온보딩/메인 분기는 거기서 함)
            goTo(LoginActivity.class);
            return;
        }
        // 로그인은 했는데 friendCode 가 없으면 온보딩(프로필) 안 끝낸 사람 → 온보딩
        // (로그인 때 users 문서가 먼저 생겨서 문서 있는지로는 구분 못 함)
        userRepo.getUser(uid)
                .addOnSuccessListener(user -> goTo(user == null || user.getFriendCode() == null
                        ? OnboardingActivity.class : MainActivity.class))
                .addOnFailureListener(e -> goTo(MainActivity.class)); // 네트워크 등으로 못 읽으면 일단 메인
    }

    private void goTo(Class<?> next) {
        if (isFinishing() || isDestroyed()) return;
        Intent intent = new Intent(this, next);
        // 초대 링크(21번)로 들어왔으면 링크 정보 그대로 넘겨줌
        intent.setData(getIntent().getData());
        if (getIntent().getExtras() != null) intent.putExtras(getIntent().getExtras());
        startActivity(intent);
        finish();
    }
}
