
package com.civicai.app;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class AIAssistantActivity extends AppCompatActivity {

    private EditText etAIQuestion;
    private Button btnAISend;
    private ImageButton btnAIMic;
    private LinearLayout chatContainer;
    private ScrollView chatScrollView;
    private ProgressBar aiProgressBar;

    private SpeechRecognizer speechRecognizer;
    private String token;

    private static final String BASE_URL = ApiConfig.BASE_URL;

    private static final int MICROPHONE_PERMISSION_CODE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );

        setContentView(R.layout.activity_ai_assistant);

        etAIQuestion = findViewById(R.id.etAIQuestion);
        btnAISend = findViewById(R.id.btnAISend);
        btnAIMic = findViewById(R.id.btnAIMic);
        chatContainer = findViewById(R.id.chatContainer);
        chatScrollView = findViewById(R.id.chatScrollView);
        aiProgressBar = findViewById(R.id.aiProgressBar);

        SharedPreferences preferences =
                getSharedPreferences("CivicAIPreferences", MODE_PRIVATE);

        token = preferences.getString("JWT_TOKEN", "");

        findViewById(R.id.btnAIBack).setOnClickListener(v -> finish());

        btnAISend.setOnClickListener(v -> sendQuestion());

        btnAIMic.setOnClickListener(v -> startVoiceInput());

        etAIQuestion.setImeOptions(EditorInfo.IME_ACTION_SEND);

        etAIQuestion.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendQuestion();
                return true;
            }
            return false;
        });

        addMessage(
                "Hello! I am your CivicAI Assistant. Ask me anything!",
                false
        );
    }

    // AUTOMATIC LANGUAGE DETECTION

    private void startVoiceInput() {

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(
                    this,
                    "Speech recognition is not available.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
        ) != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    MICROPHONE_PERMISSION_CODE
            );

            return;
        }

        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);

        speechRecognizer.setRecognitionListener(new RecognitionListener() {

            @Override
            public void onReadyForSpeech(Bundle params) {
                Toast.makeText(
                        AIAssistantActivity.this,
                        "Listening... Speak in Marathi, Hindi or English.",
                        Toast.LENGTH_SHORT
                ).show();
            }

            @Override
            public void onBeginningOfSpeech() {
            }

            @Override
            public void onRmsChanged(float rmsdB) {
            }

            @Override
            public void onBufferReceived(byte[] buffer) {
            }

            @Override
            public void onEndOfSpeech() {
            }

            @Override
            public void onError(int error) {

                String message = "Speech recognition failed. Try again.";

                if (error == SpeechRecognizer.ERROR_NO_MATCH) {
                    message = "Speech not recognized. Please try again.";
                } else if (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    message = "No speech detected.";
                } else if (error == SpeechRecognizer.ERROR_NETWORK) {
                    message = "Internet connection is required.";
                }

                Toast.makeText(
                        AIAssistantActivity.this,
                        message,
                        Toast.LENGTH_LONG
                ).show();
            }

            @Override
            public void onResults(Bundle results) {

                if (results != null) {

                    ArrayList<String> matches =
                            results.getStringArrayList(
                                    SpeechRecognizer.RESULTS_RECOGNITION
                            );

                    if (matches != null && !matches.isEmpty()) {

                        String recognizedText = matches.get(0);

                        etAIQuestion.setText(recognizedText);

                        etAIQuestion.setSelection(
                                etAIQuestion.getText().length()
                        );
                    }
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }
        });

        Intent speechIntent =
                new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);

        speechIntent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        );

        speechIntent.putExtra(
                RecognizerIntent.EXTRA_MAX_RESULTS,
                1
        );

        speechIntent.putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                false
        );

        // Enable automatic language detection on Android 14+

        if (Build.VERSION.SDK_INT >= 34) {

            speechIntent.putExtra(
                    "android.speech.extra.ENABLE_LANGUAGE_DETECTION",
                    true
            );

            speechIntent.putExtra(
                    "android.speech.extra.ENABLE_LANGUAGE_SWITCH",
                    "balanced"
            );

            ArrayList<String> supportedLanguages = new ArrayList<>();

            supportedLanguages.add("mr-IN");
            supportedLanguages.add("hi-IN");
            supportedLanguages.add("en-IN");

            speechIntent.putStringArrayListExtra(
                    "android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES",
                    supportedLanguages
            );

            speechIntent.putStringArrayListExtra(
                    "android.speech.extra.LANGUAGE_SWITCH_ALLOWED_LANGUAGES",
                    supportedLanguages
            );
        }

        speechRecognizer.startListening(speechIntent);
    }

    // MICROPHONE PERMISSION

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {
        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == MICROPHONE_PERMISSION_CODE) {

            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                startVoiceInput();

            } else {

                Toast.makeText(
                        this,
                        "Microphone permission denied.",
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    // SEND QUESTION TO GEMINI

    private void sendQuestion() {

        final String question =
                etAIQuestion.getText().toString().trim();

        if (question.isEmpty()) {
            etAIQuestion.setError("Please enter your question");
            return;
        }

        if (token == null || token.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please login again.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        addMessage(question, true);

        etAIQuestion.setText("");

        btnAISend.setEnabled(false);
        aiProgressBar.setVisibility(View.VISIBLE);

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(BASE_URL + "/api/ai/ask");

                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(60000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                );

                JSONObject request = new JSONObject();
                request.put("question", question);

                OutputStream outputStream = connection.getOutputStream();

                outputStream.write(
                        request.toString().getBytes("UTF-8")
                );

                outputStream.flush();
                outputStream.close();

                int responseCode = connection.getResponseCode();

                InputStream inputStream;

                if (responseCode >= 200 && responseCode < 300) {
                    inputStream = connection.getInputStream();
                } else {
                    inputStream = connection.getErrorStream();
                }

                StringBuilder response = new StringBuilder();

                if (inputStream != null) {

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(inputStream)
                    );

                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                    inputStream.close();
                }

                final String responseText = response.toString();

                if (responseCode >= 200 && responseCode < 300) {

                    JSONObject responseObject =
                            new JSONObject(responseText);

                    String answer = responseObject.optString(
                            "answer",
                            "Sorry, no answer was received."
                    );

                    runOnUiThread(() -> addMessage(answer, false));

                } else {

                    runOnUiThread(() ->
                            addMessage(
                                    "Server Error (" + responseCode + ")",
                                    false
                            )
                    );
                }

            } catch (Exception e) {

                runOnUiThread(() ->
                        addMessage(
                                "Connection Error: " + e.getMessage(),
                                false
                        )
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }

                runOnUiThread(() -> {
                    aiProgressBar.setVisibility(View.GONE);
                    btnAISend.setEnabled(true);
                });
            }

        }).start();
    }

    // CHAT MESSAGE UI

    private void addMessage(String message, boolean isUser) {

        LinearLayout messageLayout = new LinearLayout(this);
        messageLayout.setOrientation(LinearLayout.VERTICAL);

        int screenWidth =
                getResources().getDisplayMetrics().widthPixels;

        LinearLayout.LayoutParams layoutParams =
                new LinearLayout.LayoutParams(
                        (int) (screenWidth * (isUser ? 0.75f : 0.85f)),
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        layoutParams.gravity =
                isUser ? Gravity.END : Gravity.START;

        layoutParams.setMargins(0, 8, 0, 8);

        messageLayout.setLayoutParams(layoutParams);

        GradientDrawable background = new GradientDrawable();

        background.setColor(
                isUser
                        ? Color.rgb(16, 45, 80)
                        : Color.WHITE
        );

        background.setCornerRadius(22f);

        messageLayout.setBackground(background);
        messageLayout.setPadding(16, 13, 16, 13);

        TextView sender = new TextView(this);

        sender.setText(isUser ? "YOU" : "CIVICAI ASSISTANT");
        sender.setTextSize(10);
        sender.setTypeface(null, Typeface.BOLD);

        sender.setTextColor(
                isUser
                        ? Color.rgb(190, 215, 240)
                        : Color.rgb(37, 99, 160)
        );

        TextView messageText = new TextView(this);

        messageText.setText(message);
        messageText.setTextSize(14);
        messageText.setLineSpacing(4, 1f);

        messageText.setTextColor(
                isUser
                        ? Color.WHITE
                        : Color.rgb(30, 41, 59)
        );

        messageText.setPadding(0, 7, 0, 0);

        messageLayout.addView(sender);
        messageLayout.addView(messageText);

        chatContainer.addView(messageLayout);

        chatScrollView.post(() ->
                chatScrollView.fullScroll(ScrollView.FOCUS_DOWN)
        );
    }

    @Override
    protected void onDestroy() {

        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }

        super.onDestroy();
    }
}
