package com.example.myapplication6;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.annotation.NonNull;

import android.os.Build;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.TextView;

// ======（chat imports）======
import android.widget.EditText;
import android.widget.ImageButton;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import com.google.firebase.FirebaseApp;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;

import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class AlertNotification extends AppCompatActivity {
    //Monitoring the CSR lifecycle
    String Tag="my_tag";
    //Jump to Home Page csr plus
    private ImageView mB_home;

    // ====== chat state ======
    private RecyclerView chatRecycler;
    private EditText chatInput;
    private ImageButton chatSend;
    private ChatAdapter chatAdapter;
    private final ArrayList<ChatMsg> messages = new ArrayList<>();

    private GenerativeModel generativeModel;               // Firebase AI model
    private GenerativeModelFutures modelFutures;           // Java futures wrapper
    private final Executor callbackExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_alert_notification);

        // Retrieve data passed from Map.java
        Intent intent = getIntent();
        float precipitation = intent.getFloatExtra("precipitation", 0);
        double latitude = intent.getDoubleExtra("latitude", 0);
        double longitude = intent.getDoubleExtra("longitude", 0);
        long timestamp = intent.getLongExtra("timestamp", 0);

        // Time formatting
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String formattedDate = sdf.format(new Date(timestamp));

        // Display precipitation amount, latitude and longitude, and time (keep in Chinese)
        TextView alertTextView = findViewById(R.id.alertTextView);
        alertTextView.setText(String.format(Locale.getDefault(),
                "Flood Risk Alert!\nRainfall: %.2f mm\nLatitude: %.5f\nLongitude: %.5f\nTime: %s",
                precipitation, latitude, longitude, formattedDate));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Set to full screen and hide the system navigation bar
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            // For API levels below 30, use the legacy immersion mode implementation.
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        Log.d(Tag, "onCreate: ");

        mB_home = findViewById(R.id.imageView5);
        mB_home.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(AlertNotification.this, Home.class);
                startActivity(intent);
            }
        });

        // ====== chat UI ======
        chatRecycler = findViewById(R.id.chatRecycler);
        chatInput    = findViewById(R.id.chatInput);
        chatSend     = findViewById(R.id.chatSend);

        if (chatRecycler != null) {
            chatRecycler.setLayoutManager(new LinearLayoutManager(this));
            chatAdapter = new ChatAdapter(messages);
            chatRecycler.setAdapter(chatAdapter);
        }

        // ====== init Firebase AI ======
        try { FirebaseApp.initializeApp(this); } catch (IllegalStateException ignore) {}
        generativeModel = FirebaseAI.getInstance().generativeModel("gemini-2.5-flash");
        modelFutures    = GenerativeModelFutures.from(generativeModel);

        // English welcome message
        appendMessageSafe(new ChatMsg("Hi! I can analyze the flood alert and suggest actions.", false));

        // ====== send button ======
        if (chatSend != null) {
            chatSend.setOnClickListener(v -> {
                if (chatInput == null) return;
                String userText = chatInput.getText().toString().trim();
                if (userText.isEmpty()) return;

                appendMessageSafe(new ChatMsg(userText, true));
                chatInput.setText("");

                if (modelFutures == null) {
                    appendMessageSafe(new ChatMsg("(AI is not initialized yet.)", false));
                    return;
                }

                // Build English prompt with page context + short history
                String prompt = buildPromptWithContext(
                        userText, precipitation, latitude, longitude, formattedDate);

                // Wrap as Content for generateContent(...)
                Content content = new Content.Builder().addText(prompt).build();

                ListenableFuture<?> future = modelFutures.generateContent(content);
                Futures.addCallback((ListenableFuture<?>) future, new FutureCallback<Object>() {
                    @Override
                    public void onSuccess(Object result) {
                        String reply = extractText(result);
                        runOnUiThread(() -> appendMessageSafe(new ChatMsg(reply, false)));
                    }
                    @Override
                    public void onFailure(Throwable t) {
                        Log.e(Tag, "AI generateContent failed", t);
                        runOnUiThread(() ->
                                appendMessageSafe(new ChatMsg("(Error: " + t.getMessage() + ")", false)));
                    }
                }, callbackExecutor);
            });
        }
    }

    // Build English prompt with context + recent turns
    private String buildPromptWithContext(String latestUserText,
                                          float precipitation,
                                          double latitude,
                                          double longitude,
                                          String formattedDate) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.getDefault(),
                "You are a Flood Alert Assistant. Answer in concise English.\n" +
                        "Current alert context:\n" +
                        "- Rainfall: %.2f mm\n- Latitude: %.5f\n- Longitude: %.5f\n- Time: %s\n\n",
                precipitation, latitude, longitude, formattedDate));

        // append recent 6 messages
        int start = Math.max(0, messages.size() - 6);
        for (int i = start; i < messages.size(); i++) {
            ChatMsg m = messages.get(i);
            sb.append(m.isUser ? "User: " : "Assistant: ").append(m.text).append("\n");
        }
        sb.append("User: ").append(latestUserText).append("\nAssistant: ");
        return sb.toString();
    }

    // Try to extract text from different response types
    private String extractText(Object result) {
        if (result == null) return "(no response)";
        if (result instanceof String) return (String) result;
        String[] methods = new String[]{"getText", "text", "getContent", "toString"};
        for (String m : methods) {
            try {
                Method method = result.getClass().getMethod(m);
                Object r = method.invoke(result);
                if (r != null) return r.toString();
            } catch (Exception ignored) {}
        }
        return result.toString();
    }

    private void appendMessageSafe(ChatMsg msg) {
        messages.add(msg);
        if (chatAdapter != null) {
            chatAdapter.notifyItemInserted(messages.size() - 1);
            if (chatRecycler != null) chatRecycler.scrollToPosition(messages.size() - 1);
        }
    }

    // Simple chat list implementation (labels switched to English)
    private static class ChatMsg {
        final String text;
        final boolean isUser;
        ChatMsg(String text, boolean isUser) { this.text = text; this.isUser = isUser; }
    }

    private static class ChatAdapter extends RecyclerView.Adapter<ChatViewHolder> {
        private final ArrayList<ChatMsg> data;
        ChatAdapter(ArrayList<ChatMsg> data) { this.data = data; setHasStableIds(true); }
        @Override public long getItemId(int position) { return position; }
        @Override public int getItemCount() { return data.size(); }

        @NonNull
        @Override
        public ChatViewHolder onCreateViewHolder(@NonNull android.view.ViewGroup parent, int viewType) {
            View v = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(android.R.layout.simple_list_item_1, parent, false);
            return new ChatViewHolder(v);
        }
        @Override
        public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
            ChatMsg msg = data.get(position);
            TextView tv = holder.itemView.findViewById(android.R.id.text1);
            tv.setText((msg.isUser ? "Me: " : "Assistant: ") + msg.text);
        }
    }
    private static class ChatViewHolder extends RecyclerView.ViewHolder {
        public ChatViewHolder(@NonNull View itemView) { super(itemView); }
    }

    // ====== Original Lifecycle ======
    @Override
    protected void onStart() {
        super.onStart();
        Log.d(Tag, "onStart: ");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(Tag, "onResume: ");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(Tag, "onPause: ");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(Tag, "onStop: ");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(Tag, "onDestroy: ");
    }
}
