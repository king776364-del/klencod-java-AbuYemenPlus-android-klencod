package com.abuyemen.plus;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private final List<Models.Conv> items = new ArrayList<>();
    private ConvAdapter adapter;
    private TextView empty;
    private TextView status;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean polling = false;
    private final Runnable pollTask = new Runnable() {
        @Override public void run() {
            if (!polling) return;
            load();
            handler.postDelayed(this, Config.LIST_POLL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.loggedIn(this)) {
            goLogin();
            return;
        }
        setContentView(R.layout.activity_main);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setTitle(R.string.app_name);

        empty = findViewById(R.id.empty);
        status = findViewById(R.id.status);
        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ConvAdapter();
        list.setAdapter(adapter);

        findViewById(R.id.btnNew).setOnClickListener(v -> askEmail());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Session.loggedIn(this)) return;
        polling = true;
        handler.removeCallbacks(pollTask);
        handler.post(pollTask);
    }

    @Override
    protected void onPause() {
        super.onPause();
        polling = false;
        handler.removeCallbacks(pollTask);
    }

    private void load() {
        Api.call(this, "GET", "/api/conversations", null, (json, error, code) -> {
            if (isFinishing() || isDestroyed()) return;
            if (code == 401) {
                logoutLocal();
                return;
            }
            if (error != null || json == null) {
                status.setText(error != null ? error : getString(R.string.network_error));
                status.setVisibility(View.VISIBLE);
                return;
            }
            status.setVisibility(View.GONE);
            JSONArray arr = json.optJSONArray("conversations");
            items.clear();
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) items.add(Models.Conv.from(o));
                }
            }
            adapter.notifyDataSetChanged();
            empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void askEmail() {
        final EditText input = new EditText(this);
        input.setHint("example@gmail.com");
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        FrameLayout box = new FrameLayout(this);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, 0, pad, 0);
        box.addView(input);
        new AlertDialog.Builder(this)
                .setTitle(R.string.new_chat_title)
                .setMessage(R.string.new_chat_message)
                .setView(box)
                .setPositiveButton(R.string.start, (d, w) -> startChat(input.getText().toString().trim()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void startChat(String email) {
        if (email.isEmpty()) return;
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
        } catch (JSONException e) {
            return;
        }
        Api.call(this, "POST", "/api/conversations", body, (json, error, code) -> {
            if (isFinishing() || isDestroyed()) return;
            if (code == 401) {
                logoutLocal();
                return;
            }
            if (error != null || json == null) {
                Toast.makeText(this, error != null ? error : getString(R.string.network_error), Toast.LENGTH_LONG).show();
                return;
            }
            JSONObject c = json.optJSONObject("conversation");
            if (c == null) return;
            openChat(c.optLong("id"), c.optString("otherName"));
        });
    }

    private void openChat(long id, String name) {
        Intent i = new Intent(this, ChatActivity.class);
        i.putExtra(ChatActivity.EXTRA_ID, id);
        i.putExtra(ChatActivity.EXTRA_NAME, name);
        startActivity(i);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_privacy) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Config.BASE_URL + "/privacy")));
            return true;
        } else if (id == R.id.action_signout) {
            new AlertDialog.Builder(this)
                    .setMessage(R.string.signout_confirm)
                    .setPositiveButton(R.string.yes, (d, w) -> logoutLocal())
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        } else if (id == R.id.action_delete) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_confirm_title)
                    .setMessage(R.string.delete_confirm_message)
                    .setPositiveButton(R.string.delete, (d, w) -> deleteAccount())
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void deleteAccount() {
        Api.call(this, "DELETE", "/api/me", null, (json, error, code) -> {
            if (isFinishing() || isDestroyed()) return;
            if (error != null && code != 401) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                return;
            }
            logoutLocal();
        });
    }

    private void logoutLocal() {
        polling = false;
        handler.removeCallbacks(pollTask);
        Session.clear(this);
        GoogleAuth.client(this).signOut();
        goLogin();
    }

    private void goLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private class ConvAdapter extends RecyclerView.Adapter<ConvAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            final TextView avatar, name, last, time;
            VH(View v) {
                super(v);
                avatar = v.findViewById(R.id.avatar);
                name = v.findViewById(R.id.name);
                last = v.findViewById(R.id.last);
                time = v.findViewById(R.id.time);
            }
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            final Models.Conv c = items.get(position);
            h.avatar.setText(Fmt.initial(c.name));
            h.name.setText(c.name);
            String last = c.last;
            if (!last.isEmpty() && c.lastSender == Session.userId(MainActivity.this)) {
                last = getString(R.string.you_prefix) + last;
            }
            h.last.setText(last.replace('\n', ' '));
            h.time.setText(Fmt.time(c.ts));
            h.itemView.setOnClickListener(v -> openChat(c.id, c.name));
        }

        @Override
        public int getItemCount() { return items.size(); }
    }
}