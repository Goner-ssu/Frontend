package com.goner.app.promise;

import android.content.Context;

import com.goner.app.R;
import com.goner.app.data.DbValues;

// 벌칙 종류 → 화면에 보일 문구 (서버는 직접 입력일 때만 문구를 저장함)
public final class PenaltyText {

    private PenaltyText() {
    }

    // 벌칙 없음이면 null
    public static String of(Context context, String type, String text) {
        if (DbValues.PENALTY_MEAL.equals(type)) return context.getString(R.string.penalty_meal);
        if (DbValues.PENALTY_COFFEE.equals(type)) return context.getString(R.string.penalty_coffee);
        if (DbValues.PENALTY_CUSTOM.equals(type)) return text;
        return null;
    }
}
