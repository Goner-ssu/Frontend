package com.goner.app;

import android.app.Activity;
import android.content.Intent;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.tasks.Tasks;
import com.goner.app.data.repo.FcmTokenRepo;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

import java.util.concurrent.TimeUnit;

public class AccountActions {
    public static void logout(Activity activity) {
        // 로그아웃한 기기로 푸시 안 가게 토큰 먼저 지움. 실패하거나 느려도 로그아웃은 진행
        Tasks.withTimeout(FcmTokenRepo.unregister(), 5, TimeUnit.SECONDS)
                .addOnCompleteListener(activity, t -> signOut(activity));
    }

    private static void signOut(Activity activity) {
        FirebaseAuth.getInstance().signOut();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(activity.getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        GoogleSignIn.getClient(activity, gso).signOut().addOnCompleteListener(task -> {
            Intent intent = new Intent(activity, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
        });
    }
}
