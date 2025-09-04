package com.example.leafymart_client_v1.Activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.leafymart_client_v1.Adapter.MessageAdapter;
import com.example.leafymart_client_v1.Model.Message;
import com.example.leafymart_client_v1.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChatActivity extends AppCompatActivity {
    private static final String TAG = "ChatActivity";
    private RecyclerView messagesRecyclerView;
    private MessageAdapter messageAdapter;
    private List<Message> messageList;
    private Set<Integer> loadedMessageIds = new HashSet<>();
    private EditText messageEditText;
    private ImageButton sendButton;
    private RequestQueue requestQueue;
    private int conversationId = -1;
    private int currentUserId;

    private Handler pollingHandler;
    private Runnable pollingRunnable;
    private static final long POLLING_INTERVAL_MS = 5000;
    private static final String BASE_URL = "http://10.0.2.2:5000";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle("Support Chat");
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        currentUserId = sharedPreferences.getInt("LOGGED_IN_USER_ID", -1);

        if (currentUserId == -1) {
            Toast.makeText(this, "Error: User not logged in.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        messagesRecyclerView = findViewById(R.id.messagesRecyclerView);
        messageEditText = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);

        requestQueue = Volley.newRequestQueue(this);
        messageList = new ArrayList<>();
        messageAdapter = new MessageAdapter(messageList, currentUserId);

        messagesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        messagesRecyclerView.setAdapter(messageAdapter);

        sendButton.setOnClickListener(v -> sendMessage());
        sendButton.setEnabled(false);

        startOrGetConversation();
    }

    private void startOrGetConversation() {
        String url = BASE_URL + "/conversations/start";
        JSONObject body = new JSONObject();
        try {
            body.put("user_id", currentUserId);
        } catch (JSONException e) { return; }

        JsonObjectRequest req = new JsonObjectRequest(Request.Method.POST, url, body,
                response -> {
                    try {
                        if (response.getBoolean("success")) {
                            conversationId = response.getInt("conversation_id");
                            sendButton.setEnabled(true);
                            loadMessages();
                            startMessagePolling();
                        }
                    } catch (JSONException e) { e.printStackTrace(); }
                },
                this::handleVolleyError
        );
        configureRequest(req);
        requestQueue.add(req);
    }

    private void sendMessage() {
        if (conversationId == -1) return;

        String text = messageEditText.getText().toString().trim();
        if (text.isEmpty()) return;

        String url = BASE_URL + "/conversations/" + conversationId + "/messages";
        JSONObject body = new JSONObject();
        try {
            body.put("sender_id", currentUserId);
            body.put("sender_type", "user");
            body.put("message", text);
        } catch (JSONException e) { return; }

        sendButton.setEnabled(false);

        JsonObjectRequest req = new JsonObjectRequest(Request.Method.POST, url, body,
                response -> {
                    sendButton.setEnabled(true);
                    messageEditText.setText("");
                    loadMessages();  // refresh after sending
                },
                error -> {
                    sendButton.setEnabled(true);
                    handleVolleyError(error);
                });
        configureRequest(req);
        requestQueue.add(req);
    }

    private void loadMessages() {
        if (conversationId == -1) return;

        String url = BASE_URL + "/conversations/" + conversationId + "/messages";
        JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        if (response.getBoolean("success")) {
                            JSONArray arr = response.getJSONArray("messages");
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject o = arr.getJSONObject(i);
                                int id = o.getInt("id");
                                if (loadedMessageIds.contains(id)) continue;

                                Message m = new Message(
                                        id,
                                        o.getInt("sender_id"),
                                        o.optString("sender_type", "user"),
                                        o.getString("message"),
                                        o.optString("image_url", null),
                                        o.getString("created_at"),
                                        o.optInt("is_read", 0) == 1
                                );
                                messageList.add(m);
                                loadedMessageIds.add(id);
                                messageAdapter.notifyItemInserted(messageList.size() - 1);
                                messagesRecyclerView.scrollToPosition(messageList.size() - 1);
                            }
                        }
                    } catch (JSONException e) { e.printStackTrace(); }
                },
                this::handleVolleyError
        );
        configureRequest(req);
        requestQueue.add(req);
    }

    private void startMessagePolling() {
        if (pollingHandler == null) pollingHandler = new Handler(Looper.getMainLooper());
        stopMessagePolling();
        pollingRunnable = () -> {
            loadMessages();
            pollingHandler.postDelayed(pollingRunnable, POLLING_INTERVAL_MS);
        };
        pollingHandler.postDelayed(pollingRunnable, POLLING_INTERVAL_MS);
    }

    private void stopMessagePolling() {
        if (pollingHandler != null && pollingRunnable != null)
            pollingHandler.removeCallbacks(pollingRunnable);
    }

    private void handleVolleyError(VolleyError error) {
        Log.e(TAG, "Volley error: " + error.toString());
    }

    private void configureRequest(JsonObjectRequest req) {
        req.setRetryPolicy(new DefaultRetryPolicy(
                10000, DefaultRetryPolicy.DEFAULT_MAX_RETRIES, DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));
        req.setTag(TAG);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }

    @Override protected void onPause() { super.onPause(); stopMessagePolling(); }
    @Override protected void onResume() { super.onResume(); if (conversationId != -1) startMessagePolling(); }
    @Override protected void onDestroy() { super.onDestroy(); stopMessagePolling(); if (requestQueue != null) requestQueue.cancelAll(TAG); }
}
