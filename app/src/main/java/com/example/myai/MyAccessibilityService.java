package com.example.myai;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MyAccessibilityService extends AccessibilityService {

    public static MyAccessibilityService instance;

    private WindowManager windowManager;
    private Button floatingMic;
    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private Intent speechIntent;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        setupVoice();
        createFloatingButton();
    }

    private void setupVoice() {
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS && tts != null) {
                tts.setLanguage(new Locale("hi", "IN"));
            }
        });

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            showToast("इस डिवाइस पर Speech Recognition उपलब्ध नहीं है");
            return;
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override
            public void onReadyForSpeech(Bundle params) {
                setMicText("🔴");
            }

            @Override
            public void onResults(Bundle results) {
                setMicText("🎤");
                ArrayList<String> matches =
                        results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) {
                    processCommand(matches.get(0));
                }
            }

            @Override
            public void onError(int error) {
                setMicText("🎤");
                showToast("आवाज़ समझ नहीं आई");
            }

            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void createFloatingButton() {
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        floatingMic = new Button(this);
        floatingMic.setText("🎤");
        floatingMic.setTextSize(20);
        floatingMic.setBackgroundColor(Color.parseColor("#CC1A73E8"));
        floatingMic.setTextColor(Color.WHITE);

        int size = (int) (56 * getResources().getDisplayMetrics().density);
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                size, size,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = 50;
        params.y = 300;

        floatingMic.setOnTouchListener(new View.OnTouchListener() {
            private int initialX;
            private int initialY;
            private float initialTouchX;
            private float initialTouchY;
            private long touchStartTime;
            private boolean moved;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = params.x;
                        initialY = params.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        touchStartTime = System.currentTimeMillis();
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (event.getRawX() - initialTouchX);
                        int dy = (int) (event.getRawY() - initialTouchY);
                        moved |= Math.abs(dx) > 8 || Math.abs(dy) > 8;
                        params.x = initialX + dx;
                        params.y = initialY + dy;
                        windowManager.updateViewLayout(floatingMic, params);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved && System.currentTimeMillis() - touchStartTime < 500) {
                            if (tts != null) {
                                tts.stop();
                            }
                            if (speechRecognizer != null) {
                                speechRecognizer.startListening(speechIntent);
                            } else {
                                showToast("Speech Recognition उपलब्ध नहीं है");
                            }
                        }
                        return true;
                    default:
                        return false;
                }
            }
        });

        windowManager.addView(floatingMic, params);
    }

    public void processCommand(String command) {
        String lower = command.toLowerCase(Locale.ROOT);

        if (lower.contains("नीचे स्क्रॉल") || lower.contains("scroll down")
                || lower.contains("neeche scroll")) {
            performScroll(true);
            speak("नीचे स्क्रॉल किया");
            return;
        }
        if (lower.contains("ऊपर स्क्रॉल") || lower.contains("scroll up")
                || lower.contains("upar scroll")) {
            performScroll(false);
            speak("ऊपर स्क्रॉल किया");
            return;
        }
        if (lower.contains("बैक") || lower.contains("back")) {
            performGlobalAction(GLOBAL_ACTION_BACK);
            return;
        }
        if (lower.contains("होम") || lower.contains("home")) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            return;
        }
        if (lower.startsWith("click ") || lower.contains("दबाओ")
                || lower.contains("dabao")) {
            String target = command.replaceAll("(?i)click|दबाओ|dabao", "").trim();
            boolean clicked = clickByText(target);
            speak(clicked ? target + " दबा दिया" : target + " नहीं मिला");
            return;
        }
        if (lower.contains("खोलो") || lower.contains("चलाओ")
                || lower.contains("open") || lower.contains("kholo")) {
            if (openInstalledApp(lower)) {
                speak("ऐप खोल रहा हूँ");
                return;
            }
        }

        showToast("Gemini सोच रहा है...");
        askGemini(command);
    }

    private void performScroll(boolean scrollDown) {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int x = metrics.widthPixels / 2;
        int startY = scrollDown ? (int) (metrics.heightPixels * 0.75)
                : (int) (metrics.heightPixels * 0.25);
        int endY = scrollDown ? (int) (metrics.heightPixels * 0.25)
                : (int) (metrics.heightPixels * 0.75);

        Path swipePath = new Path();
        swipePath.moveTo(x, startY);
        swipePath.lineTo(x, endY);

        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(swipePath, 0, 300));
        dispatchGesture(builder.build(), null, null);
    }

    private boolean clickByText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) {
            return false;
        }
        List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(text);
        if (nodes != null) {
            for (AccessibilityNodeInfo node : nodes) {
                if (node.isClickable() && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true;
                }
                AccessibilityNodeInfo parent = node.getParent();
                if (parent != null && parent.isClickable()
                        && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean openInstalledApp(String query) {
        PackageManager packageManager = getPackageManager();
        List<ApplicationInfo> apps =
                packageManager.getInstalledApplications(PackageManager.GET_META_DATA);
        for (ApplicationInfo app : apps) {
            String appName = packageManager.getApplicationLabel(app).toString()
                    .toLowerCase(Locale.ROOT);
            if (appName.length() > 2 && query.contains(appName)) {
                Intent launchIntent = packageManager.getLaunchIntentForPackage(app.packageName);
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launchIntent);
                    return true;
                }
            }
        }
        return false;
    }

    private void askGemini(String prompt) {
        String apiKey = BuildConfig.GEMINI_API_KEY.trim();
        if (apiKey.isEmpty()) {
            showToast("Gemini API key सेट नहीं है");
            speak("Gemini API key सेट नहीं है");
            return;
        }

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String encodedKey = URLEncoder.encode(apiKey, "UTF-8");
                URL url = new URL("https://generativelanguage.googleapis.com/v1beta/"
                        + "models/gemini-2.5-flash:generateContent?key=" + encodedKey);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);

                String shortPrompt = prompt + " (जवाब 2-3 आसान वाक्यों में दें, बिना स्टार चिन्हों के)";
                JSONObject textPart = new JSONObject().put("text", shortPrompt);
                JSONObject body = new JSONObject()
                        .put("contents", new JSONArray().put(
                                new JSONObject().put("parts", new JSONArray().put(textPart))));

                try (OutputStream output = connection.getOutputStream()) {
                    output.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                int responseCode = connection.getResponseCode();
                InputStream responseStream = responseCode >= 200 && responseCode < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                if (responseStream == null) {
                    throw new IOException("Gemini returned HTTP " + responseCode);
                }

                StringBuilder response = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(responseStream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                }
                if (responseCode < 200 || responseCode >= 300) {
                    throw new IOException("Gemini returned HTTP " + responseCode);
                }

                JSONObject json = new JSONObject(response.toString());
                String reply = json.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                        .replace("*", "");

                new Handler(Looper.getMainLooper()).post(() -> {
                    showToast(reply);
                    speak(reply);
                });
            } catch (Exception exception) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    showToast("Gemini से जवाब नहीं मिला। API key और इंटरनेट जाँचें।");
                    speak("इंटरनेट या API की जाँच करें");
                });
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }).start();
    }

    private void setMicText(String text) {
        if (floatingMic != null) {
            floatingMic.setText(text);
        }
    }

    private void speak(String text) {
        if (tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {
        cleanup();
    }

    @Override
    public void onDestroy() {
        cleanup();
        super.onDestroy();
    }

    private void cleanup() {
        if (floatingMic != null && windowManager != null && floatingMic.isAttachedToWindow()) {
            windowManager.removeView(floatingMic);
        }
        floatingMic = null;
        windowManager = null;
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        if (tts != null) {
            tts.shutdown();
            tts = null;
        }
        if (instance == this) {
            instance = null;
        }
    }
}
