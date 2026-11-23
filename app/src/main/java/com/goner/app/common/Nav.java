package com.goner.app.common;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.goner.app.AccountActions;
import com.goner.app.ConfirmDialog;
import com.goner.app.ProfileEditActivity;
import com.goner.app.R;
import com.goner.app.TermsActivity;
import com.goner.app.WithdrawActivity;

// 마이페이지에서 팀원(이가희)이 만든 화면으로 가는 입구
public final class Nav {

    // openTerms type
    public static final String TERMS_SERVICE = "service";
    public static final String TERMS_PRIVACY = "privacy";
    public static final String TERMS_LOCATION = "location";

    private Nav() {
    }

    public static void openEditProfile(Context context) {
        context.startActivity(new Intent(context, ProfileEditActivity.class));
    }

    // 팀원 확인 팝업 → 로그아웃 후 로그인 화면
    public static void openLogoutDialog(Activity activity) {
        ConfirmDialog.show(activity, R.string.mypage2_logout, R.string.mypage2_logoutex,
                R.string.mypage2_logoutbutton, v -> AccountActions.logout(activity));
    }

    // 지금은 위치정보 약관 화면 하나뿐이라 type 상관없이 그 화면 (나머지 약관은 팀원이 만들면 나누기)
    public static void openTerms(Context context, String type) {
        context.startActivity(new Intent(context, TermsActivity.class));
    }

    public static void openWithdraw(Context context) {
        context.startActivity(new Intent(context, WithdrawActivity.class));
    }
}
