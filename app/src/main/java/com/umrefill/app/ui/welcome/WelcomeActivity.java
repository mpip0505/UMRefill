package com.umrefill.app.ui.welcome;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.umrefill.app.R;
import com.umrefill.app.ui.account.LoginActivity;
import com.umrefill.app.ui.main.MainActivity;
import com.umrefill.app.util.SessionManager;

/**
 * 01 Welcome: the first screen, with Log in or Continue as guest (FR1.1). The choice is
 * remembered, so later starts go straight to the Home tab until the user logs out.
 */
public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!SessionManager.needsWelcome()) {
            openHome();
            return;
        }
        if (getSupportActionBar() != null) getSupportActionBar().hide();
        setContentView(R.layout.activity_welcome);
        keepClearOfSystemBars(findViewById(R.id.rootWelcome));

        findViewById(R.id.btnWelcomeLogin).setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));
        findViewById(R.id.btnGuest).setOnClickListener(v -> {
            SessionManager.continueAsGuest();
            openHome();
        });
    }

    /** Back from Login: continue if it worked, otherwise stay here. */
    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && SessionManager.isLoggedIn()) openHome();
    }

    private void openHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish(); // Back from Home leaves the app instead of returning here
    }

    private static void keepClearOfSystemBars(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }
}
