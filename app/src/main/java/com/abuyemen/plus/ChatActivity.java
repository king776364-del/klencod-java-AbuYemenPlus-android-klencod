package com.abuyemen.plus;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChatActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "conversation_id";
    public static final String EXTRA_NAME = "conversation_name";

    private long convId;
    private long myId;
    private long pollAfter = 0;
    private boolean loading = false;
    private boolean polling = false;
    private final List<Models.Msg> msgs = new ArrayList<>();
    private final Set<Long> seen = new HashSet<>();
    private MsgAdapter adapter;
    private RecyclerView recycler;
    private EditText input;
    private View btnSend;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pollTask = new Runnable() {
        @Override public void run() {
            if (!polling) return;
            loadMessages();
            handler.postDelayed(this, Config.CHAT_POLL_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        convId = getIntent().getLongExtra(EXTRA_ID, 0);
        if (convId <= 0 || !Session.loggedIn(this)) {
            finish();
            return;
        }
        myId = Session.userId(this);
        setContentView(R.layout.activity_chat);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String name = getIntent().getStringExtra(EXTRA_NAME);
        setTitle(name == null || name.isEmpty() ? getString(R.string.app_name) : name);
        if (getSupportActionBar() != null) getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        recycler = findViewById(R.id.messages);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        recycler.setLayoutManager(lm);
        adapter = new MsgAdapter();
        recycler.setAdapter(adapter);

        input = findViewById(R.id.input);
        btnSend = findViewById(R.id.btnSend);
        btnSend.setOnClickListener(v -> send());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (convId <= 0 || !Session.loggedIn(this)) return;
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

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadMessages() {
        if (loading) return;
        loading = true;
        String path = "/api/conversations/" + convId + "/messages" + (pollAfter > 0 ? "?after=" + pollAfter : "");
        Api.call(this, "GET", path, null, (json, error, code) -> {
            loading = false;
            if (isFinishing() || isDestroyed()) return;
            if (code == 401) {
                Session.clear(this);
                GoogleAuth.client(this).signOut();
                Intent i = new Intent(this, LoginActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                finish();
                return;
            }
            if (code == 404) {
                Toast.makeText(this, error, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            if (error != null || json == null) return;
            JSONArray arr = json.optJSONArray("messages");
            if (arr == null) return;
            List<Models.Msg> incoming = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) incoming.add(Models.Msg.from(o));
            }
            addMessages(incoming, true);
        });
    }

    private void addMessages(List<Models.Msg> incoming, boolean fromPoll) {
        boolean changed = false;
        for (Models.Msg m : incoming) {
            if (fromPoll && m.id > pollAfter) pollAfter = m.id;
            if (seen.add(m.id)) {
                msgs.add(m);
                changed = true;
            }
        }
        if (!changed) return;
        Collections.sort(msgs, new Comparator<Models.Msg>() {
            @Override public int compare(Models.Msg a, Models.Msg b) {
                return Long.compare(a.id, b.id);
            }
        });
        adapter.notifyDataSetChanged();
        recycler.scrollToPosition(msgs.size() - 1);
    }

    private void send() {
        final String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        JSONObject body = new JSONObject();
        try {
            body.put("body", text);
        } catch (JSONException e) {
            return;
        }
        btnSend.setEnabled(false);
        Api.call(this, "POST", "/api/conversations/" + convId + "/messages", body, (json, error, code) -> {
            if (isFinishing() || isDestroyed()) return;
            btnSend.setEnabled(true);
            if (error != null || json == null) {
                Toast.makeText(this, error != null ? error : getString(R.string.network_error), Toast.LENGTH_LONG).show();
                return;
            }
            JSONObject m = json.optJSONObject("message");
            if (m == null) return;
            input.setText("");
            List<Models.Msg> one = new ArrayList<>();
            one.add(Models.Msg.from(m));
            addMessages(one, false);
        });
    }

    private class MsgAdapter extends RecyclerView.Adapter<MsgAdapter.VH> {
        class VH extends RecyclerView.ViewHolder {
            final LinearLayout bubble;
            final TextView body, time;
            VH(View v) {
                super(v);
                bubble = v.findViewById(R.id.bubble);
                body = v.findViewById(R.id.body);
                time = v.findViewById(R.id.time);
            }
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_message, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int position) {
            Models.Msg m = msgs.get(position);
            boolean mine = m.senderId == myId;
            h.body.setText(m.body);
            h.time.setText(Fmt.time(m.ts));
            h.bubble.setBackgroundResource(mine ? R.drawable.bg_bubble_mine : R.drawable.bg_bubble_other);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) h.bubble.getLayoutParams();
            lp.gravity = mine ? Gravity.RIGHT : Gravity.LEFT;
            h.bubble.setLayoutParams(lp);
            int max = (int) (getResources().getDisplayMetrics().widthPixels * 0.78f);
            h.body.setMaxWidth(max);
        }

        @Override
        public int getItemCount() { return msgs.size(); }
    }
}
