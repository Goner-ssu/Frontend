package com.goner.app.promise;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.goner.app.R;
import com.goner.app.data.DbValues;

// 약속 만들기 5단계: 벌칙 고르기 (하나만)
public class PromisePenaltyFragment extends Fragment {

    private static final int CUSTOM_MAX = 20;

    private AppointmentDraft draft;
    private View cardMeal, cardCoffee, cardCustom, cardNone;
    private EditText editCustom;
    private Button buttonNext;

    public PromisePenaltyFragment() {
        super(R.layout.fragment_create_penalty);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        draft = new ViewModelProvider(requireActivity()).get(CreatePromiseViewModel.class).getDraft();

        cardMeal = view.findViewById(R.id.card_meal);
        cardCoffee = view.findViewById(R.id.card_coffee);
        cardCustom = view.findViewById(R.id.card_custom);
        cardNone = view.findViewById(R.id.card_none);
        editCustom = view.findViewById(R.id.edit_custom);
        buttonNext = view.findViewById(R.id.button_next);

        editCustom.setFilters(new InputFilter[]{new InputFilter.LengthFilter(CUSTOM_MAX)});
        // 뒤로 왔을 때 직접 입력했던 값 다시 보여줌
        if (DbValues.PENALTY_CUSTOM.equals(draft.penalty_type)) editCustom.setText(draft.penalty_text);

        cardMeal.setOnClickListener(v -> select(AppointmentDraft.CHOICE_MEAL));
        cardCoffee.setOnClickListener(v -> select(AppointmentDraft.CHOICE_COFFEE));
        cardCustom.setOnClickListener(v -> select(AppointmentDraft.CHOICE_CUSTOM));
        cardNone.setOnClickListener(v -> select(AppointmentDraft.CHOICE_NONE));

        editCustom.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (DbValues.PENALTY_CUSTOM.equals(draft.penalty_type)) {
                    draft.penalty_text = s.toString().trim();
                    updateButton();
                }
            }
        });

        buttonNext.setOnClickListener(v -> {
            ((CreatePromiseActivity) requireActivity()).showNext(new PromiseSummaryFragment());
        });

        showSelected();
    }

    // 카드 하나 고르면 ERD 값(type/text)으로 바꿔서 채움. 밥·커피 = 꼴찌가 사기(LAST_PLACE), 없음 = null
    private void select(String choice) {
        draft.penaltyChoice = choice;
        if (AppointmentDraft.CHOICE_MEAL.equals(choice)) {
            draft.penalty_type = DbValues.PENALTY_LAST_PLACE;
            draft.penalty_text = getString(R.string.penalty_meal);
        } else if (AppointmentDraft.CHOICE_COFFEE.equals(choice)) {
            draft.penalty_type = DbValues.PENALTY_LAST_PLACE;
            draft.penalty_text = getString(R.string.penalty_coffee);
        } else if (AppointmentDraft.CHOICE_NONE.equals(choice)) {
            draft.penalty_type = null;
            draft.penalty_text = null;
        } else { // 직접 입력
            draft.penalty_type = DbValues.PENALTY_CUSTOM;
            draft.penalty_text = editCustom.getText().toString().trim();
        }

        showSelected();
        if (AppointmentDraft.CHOICE_CUSTOM.equals(choice)) editCustom.requestFocus();
    }

    private void showSelected() {
        String choice = draft.penaltyChoice;
        cardMeal.setSelected(AppointmentDraft.CHOICE_MEAL.equals(choice));
        cardCoffee.setSelected(AppointmentDraft.CHOICE_COFFEE.equals(choice));
        cardCustom.setSelected(AppointmentDraft.CHOICE_CUSTOM.equals(choice));
        cardNone.setSelected(AppointmentDraft.CHOICE_NONE.equals(choice));
        editCustom.setVisibility(AppointmentDraft.CHOICE_CUSTOM.equals(choice) ? View.VISIBLE : View.GONE);
        updateButton();
    }

    // 하나 골라야 하고, 직접 입력이면 내용도 있어야 다음 가능
    private void updateButton() {
        boolean ok = draft.penaltyChoice != null;
        if (AppointmentDraft.CHOICE_CUSTOM.equals(draft.penaltyChoice)) {
            ok = draft.penalty_text != null && !draft.penalty_text.isEmpty();
        }
        buttonNext.setEnabled(ok);
    }
}
