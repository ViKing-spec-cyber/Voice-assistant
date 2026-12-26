package com.example.voiceassistant;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQUEST_AUDIO_PERMISSION = 1;

    private TextView statusText;
    private TextView heardText;
    private Button listenButton;

    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private boolean isListening = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(24), dp(24), dp(24), dp(24));
        layout.setBackgroundColor(Color.parseColor("#F5F7FA"));

        TextView titleText = new TextView(this);
        titleText.setText("Voice Assistant");
        titleText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        titleText.setTextColor(Color.parseColor("#111827"));
        titleText.setGravity(Gravity.CENTER);
        layout.addView(titleText);

        statusText = new TextView(this);
        statusText.setText("Tap the button and speak");
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        statusText.setTextColor(Color.parseColor("#374151"));
        statusText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        statusParams.setMargins(0, dp(24), 0, dp(16));
        statusText.setLayoutParams(statusParams);
        layout.addView(statusText);

        heardText = new TextView(this);
        heardText.setText("");
        heardText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        heardText.setTextColor(Color.parseColor("#4B5563"));
        heardText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams heardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        heardParams.setMargins(0, 0, 0, dp(32));
        heardText.setLayoutParams(heardParams);
        layout.addView(heardText);

        listenButton = new Button(this);
        listenButton.setText("Tap to Speak");
        listenButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        listenButton.setTextColor(Color.WHITE);
        listenButton.setBackgroundColor(Color.parseColor("#2563EB"));
        listenButton.setPadding(dp(32), dp(16), dp(32), dp(16));
        listenButton.setOnClickListener(v -> onListenClicked());
        layout.addView(listenButton);

        setContentView(layout);

        initTextToSpeech();
        initSpeechRecognizer();
    }

    private void initTextToSpeech() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS && tts != null) {
                int result = tts.setLanguage(Locale.getDefault());
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.US);
                }
                ttsReady = true;
            }
        });
    }

    private void initSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.setText("Speech recognition is not available on this device.");
            listenButton.setEnabled(false);
            return;
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                statusText.setText("Listening...");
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
                statusText.setText("Processing...");
            }

            @Override
            public void onError(int error) {
                isListening = false;
                listenButton.setText("Tap to Speak");
                statusText.setText(getErrorMessage(error));
            }

            @Override
            public void onResults(Bundle results) {
                isListening = false;
                listenButton.setText("Tap to Speak");
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    String spoken = matches.get(0);
                    heardText.setText("You said: \"" + spoken + "\"");
                    handleCommand(spoken);
                } else {
                    statusText.setText("Didn't catch that. Try again.");
                }
            }

            @Override
            public void onPartialResults(Bundle partialResults) {
            }

            @Override
            public void onEvent(int eventType, Bundle params) {
            }
        });
    }

    private void onListenClicked() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO_PERMISSION);
            return;
        }

        if (speechRecognizer == null) {
            statusText.setText("Speech recognizer not ready.");
            return;
        }

        if (isListening) {
            speechRecognizer.stopListening();
            isListening = false;
            listenButton.setText("Tap to Speak");
            statusText.setText("Stopped.");
            return;
        }

        if (tts != null) {
            tts.stop();
        }

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag());
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

        heardText.setText("");
        isListening = true;
        listenButton.setText("Stop Listening");
        speechRecognizer.startListening(intent);
    }

    private void handleCommand(String spokenText) {
        String lower = spokenText.toLowerCase(Locale.US).trim();
        String reply;

        if (lower.matches(".*\\b(hello|hi|hey)\\b.*")) {
            reply = "Hello! How can I help you?";
        } else if (lower.contains("time")) {
            String time = new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date());
            reply = "The time is " + time;
        } else if (lower.contains("date") || lower.contains("what day")) {
            String date = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(new Date());
            reply = "Today is " + date;
        } else if (lower.contains("your name") || lower.contains("who are you")) {
            reply = "I am your voice assistant.";
        } else if (lower.contains("how are you")) {
            reply = "I am doing great and ready to help!";
        } else if (lower.contains("open youtube")) {
            reply = openUrl("https://www.youtube.com") ? "Opening YouTube" : "Could not open YouTube.";
        } else if (lower.contains("open google")) {
            reply = openUrl("https://www.google.com") ? "Opening Google" : "Could not open Google.";
        } else if (lower.startsWith("search for ")) {
            String query = lower.substring("search for ".length()).trim();
            if (!query.isEmpty()) {
                reply = openUrl("https://www.google.com/search?q=" + Uri.encode(query))
                        ? "Searching for " + query
                        : "Could not open search.";
            } else {
                reply = "What would you like me to search for?";
            }
        } else {
            reply = "You said: " + spokenText;
        }

        statusText.setText(reply);
        speak(reply);
    }

    private boolean openUrl(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void speak(String text) {
        if (ttsReady && tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "voice_reply");
        }
    }

    private String getErrorMessage(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO:
                return "Audio recording error.";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "Microphone permission is required.";
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "Network error. Check your internet connection.";
            case SpeechRecognizer.ERROR_NO_MATCH:
                return "Didn't catch that. Tap to try again.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "Recognizer is busy. Try again in a moment.";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "No speech heard. Tap to try again.";
            default:
                return "Something went wrong. Tap to try again.";
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_AUDIO_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                onListenClicked();
            } else {
                statusText.setText("Microphone permission denied.");
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    private int dp(int value) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value,
                getResources().getDisplayMetrics()
        );
    }
}
