package com.goner.app;

import android.os.Bundle;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.goner.app.databinding.ActivityTermsBinding;
import com.goner.app.R;
import com.goner.app.common.Nav;

public class TermsActivity extends AppCompatActivity {
    public static final String EXTRA_TYPE = "type";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivityTermsBinding binding = ActivityTermsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String type = getIntent().getStringExtra(EXTRA_TYPE);
        int title = R.string.mypage5_title;
        int body = R.array.terms_location;
        if (Nav.TERMS_SERVICE.equals(type)) {
            title = R.string.mypage_terms_service;
            body = R.array.terms_service;
        } else if (Nav.TERMS_PRIVACY.equals(type)) {
            title = R.string.mypage_terms_privacy;
            body = R.array.terms_privacy;
        }

        binding.topBar.titleText.setText(title);
        binding.topBar.backButton.setOnClickListener(v -> finish());

        String[] lines = getResources().getStringArray(body);
        for (int i = 0; i < lines.length; i++) {
            ((TextView) binding.termsContent.getChildAt(i + 1)).setText(lines[i]);
        }
    }
}