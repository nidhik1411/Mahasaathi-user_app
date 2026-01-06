package com.nidhi.mahasaathi_userside;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatbotActivity extends AppCompatActivity {

    private static final String TAG = "ChatbotActivity";
    private static final String PREFS = "chat_prefs_v1";
    private static final String KEY_MESSAGES = "key_messages";

    // Replace with your server URL
    private static final String NGROK_URL = "https://ba3b8fd887ca.ngrok-free.app/chat";

    // UI
    private RecyclerView rvChat;
    private EditText etMessage;
    private ImageButton btnMic, btnSend, ivBack;
    private LinearLayout layoutTyping;

    // Chat
    private ChatAdapter adapter;
    private List<Message> messages = new ArrayList<>();

    private SharedPreferences prefs;
    private Gson gson = new Gson();

    // Speech recognition launcher
    private ActivityResultLauncher<Intent> speechLauncher;

    // HTTP client
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(120, java.util.concurrent.TimeUnit.SECONDS)
            .build();

    private final int MAX_PERSIST = 40;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatbot);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);

        // Bind Views
        rvChat = findViewById(R.id.rvChat);
        etMessage = findViewById(R.id.etMessage);
        btnMic = findViewById(R.id.btnMic);
        btnSend = findViewById(R.id.btnSend);
        ivBack = findViewById(R.id.iv_back);
        layoutTyping = findViewById(R.id.layoutTyping);

        // RecyclerView setup
        adapter = new ChatAdapter(this, messages);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(adapter);

        loadSavedMessages();

        setupSendButton();
        setupMicButton();
        setupBackButton();
        setupSpeechLauncher();
    }

    private void setupBackButton() {
        ivBack.setOnClickListener(v -> finish());
    }

    private void setupSpeechLauncher() {
        speechLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result != null && result.getResultCode() == Activity.RESULT_OK) {
                        Intent data = result.getData();
                        if (data != null) {
                            ArrayList<String> res =
                                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);

                            if (res != null && !res.isEmpty()) {
                                String spoken = res.get(0);
                                etMessage.setText(spoken);
                                sendMessage(spoken);
                            }
                        }
                    }
                }
        );
    }

    private void setupMicButton() {
        btnMic.setOnClickListener(v -> {
            if (ActivityCompat.checkSelfPermission(this,
                    Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {

                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.RECORD_AUDIO}, 1234);
                return;
            }
            startVoiceInput();
        });
    }

    private void startVoiceInput() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak...");
        speechLauncher.launch(i);
    }

    private void setupSendButton() {
        btnSend.setOnClickListener(v -> {
            String msg = etMessage.getText().toString().trim();
            if (!TextUtils.isEmpty(msg)) {
                etMessage.setText("");
                sendMessage(msg);
            }
        });
    }

    private void sendMessage(String text) {
        messages.add(new Message(text, Message.Type.USER));
        adapter.notifyItemInserted(messages.size() - 1);
        rvChat.scrollToPosition(messages.size() - 1);
        saveMessages();

        showTyping(true);
        callBackend(text);
    }

    private void showTyping(boolean show) {
        layoutTyping.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void callBackend(String text) {

        new Thread(() -> {
            try {
                JSONObject obj = new JSONObject();
                obj.put("user_uid", "android_user_001");
                obj.put("query", text);

                RequestBody body =
                        RequestBody.create(obj.toString(),
                                MediaType.get("application/json"));

                Request req = new Request.Builder()
                        .url(NGROK_URL)
                        .post(body)
                        .build();

                client.newCall(req).enqueue(new Callback() {
                    @Override
                    public void onFailure(@NonNull Call call, @NonNull IOException e) {
                        runOnUiThread(() -> {
                            showTyping(false);
                            messages.add(new Message("Error connecting to server.", Message.Type.BOT));
                            adapter.notifyItemInserted(messages.size() - 1);
                        });
                    }

                    @Override
                    public void onResponse(@NonNull Call call, @NonNull Response response)
                            throws IOException {

                        String resp = response.body() != null ? response.body().string() : "";

                        runOnUiThread(() -> {
                            showTyping(false);
                            handleServerResponse(resp);
                        });
                    }
                });

            } catch (JSONException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void handleServerResponse(String resp) {

        try {
            JSONObject r = new JSONObject(resp);

            String reply = r.optString("reply", "Sorry, I couldn't understand.");
            String intent = r.optString("intent", null);

            JSONObject debug = r.optJSONObject("debug");
            JSONObject data = debug != null ? debug.optJSONObject("intent_data") : null;

            // If backend sent INTENT → show special CARD
            if (intent != null && !intent.equals("null") && data != null) {

                Message card = new Message("", Message.Type.CARD);

                // The card title is the bot's reply
                card.cardTitle = reply;

                switch (intent) {

                    case "findNearest":
                        String name = data.optString("name", "Unknown");
                        int dist = data.optInt("distance_m", 0);

                        card.cardSubtitle = name + " • " + dist + " meters away";

                        card.cardActionUri =
                                "https://www.google.com/maps/search/?api=1&query=" +
                                        name.replace(" ", "+");
                        break;

                    case "checkFood":
                        String fname = data.optString("name", "Unknown");
                        int fdist = data.optInt("distance_m", 0);

                        card.cardSubtitle = fname + " • " + fdist + " meters away";

                        card.cardActionUri =
                                "https://www.google.com/maps/search/?api=1&query=" +
                                        fname.replace(" ", "+");
                        break;

                    case "checkCrowd":
                        String level = data.optString("level", "Unknown");
                        String place = data.optString("place", "");

                        card.cardSubtitle = place + " • Crowd: " + level;
                        card.cardActionUri = null; // no maps for crowd intent
                        break;

                    default:
                        card.cardSubtitle = "";
                        card.cardActionUri = null;
                }

                // Add the card message
                messages.add(card);
            }
            else {
                // Normal bot text
                messages.add(new Message(reply, Message.Type.BOT));
            }

        } catch (Exception e) {
            messages.add(new Message("Error parsing response.", Message.Type.BOT));
        }

        adapter.notifyItemInserted(messages.size() - 1);
        rvChat.scrollToPosition(messages.size() - 1);
        saveMessages();
    }


    private void saveMessages() {
        try {
            if (messages.size() > MAX_PERSIST) {
                messages = messages.subList(messages.size() - MAX_PERSIST, messages.size());
            }
            prefs.edit().putString(KEY_MESSAGES, gson.toJson(messages)).apply();
        } catch (Exception e) {
            Log.e(TAG, "Persist error", e);
        }
    }

    private void loadSavedMessages() {
        try {
            String json = prefs.getString(KEY_MESSAGES, null);
            if (json != null) {
                Type t = new TypeToken<List<Message>>() {}.getType();
                List<Message> saved = gson.fromJson(json, t);
                if (saved != null) {
                    messages.clear();
                    messages.addAll(saved);
                    adapter.notifyDataSetChanged();
                }
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        if (requestCode == 1234 &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {

            startVoiceInput();
        } else {
            super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        }
    }
}
