package com.abuyemen.plus;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;

import org.json.JSONException;
import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {
    private Button btnGoogle;
    private ProgressBar progress;
    private TextView status;

    private final ActivityResultLauncher<Intent> signInLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                try {
                    GoogleSignInAccount account = task.getResult(ApiException.class);
                    String idToken = account.getIdToken();
                    if (idToken == null || idToken.isEmpty()) {
                        showError(getString(R.string.login_failed, -1));
                        return;
                    }
                    exchange(idToken);
                } catch (ApiException e) {
                    if (e.getStatusCode() == 12501) {
                        showError(getString(R.string.login_cancelled));
                    } else {
                        showError(getString(R.string.login_failed, e.getStatusCode()));
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Session.loggedIn(this)) {
            openMain();
            return;
        }
        setContentView(R.layout.activity_login);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        btnGoogle = findViewById(R.id.btnGoogle);
        progress = findViewById(R.id.progress);
        status = findViewById(R.id.status);

        findViewById(R.id.linkPrivacy).setOnClickListener(v -> {
            if (Config.isConfigured()) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Config.BASE_URL + "/privacy")));
            }
        });

        if (!Config.isConfigured()) {
            btnGoogle.setEnabled(false);
            showError(getString(R.string.login_not_configured));
            return;
        }

        btnGoogle.setOnClickListener(v -> {
            status.setVisibility(View.GONE);
            // نخرج من أي حساب سابق ليظهر اختيار الحساب في كل مرة
            GoogleAuth.client(this).signOut().addOnCompleteListener(t ->
                    signInLauncher.launch(GoogleAuth.client(this).getSignInIntent()));
        });
    }

    private void exchange(String idToken) {
        setBusy(true);
        JSONObject body = new JSONObject();
        try {
            body.put("idToken", idToken);
        } catch (JSONException e) {
            setBusy(false);
            return;
        }
        Api.call(this, "POST", "/api/auth/google", body, (json, error, code) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null || json == null) {
                setBusy(false);
                showError(error != null ? error : getString(R.string.network_error));
                GoogleAuth.client(this).signOut();
                return;
            }
            JSONObject user = json.optJSONObject("user");
            String token = json.optString("token", "");
            if (user == null || token.isEmpty()) {
                setBusy(false);
                showError(getString(R.string.network_error));
                return;
            }
            Session.save(this, token, user.optLong("id"), user.optString("name"), user.optString("email"));
            openMain();
        });
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnGoogle.setEnabled(!busy);
    }

    private void showError(String msg) {
        status.setText(msg);
        status.setVisibility(View.VISIBLE);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
