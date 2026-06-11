package com.example.dubiai;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

public class NotificationListener extends NotificationListenerService {

    private TextToSpeech tts;

    @Override
    public void onCreate() {
        super.onCreate();

        tts = new TextToSpeech(getApplicationContext(), status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                tts.setPitch(0.9f);
                tts.setSpeechRate(0.9f);
            }
        });
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {

        String packageName = sbn.getPackageName();

        // Only announce selected apps
        if (packageName.contains("whatsapp") ||
                packageName.contains("gmail") ||
                packageName.contains("messaging")) {

            CharSequence title = sbn.getNotification()
                    .extras.getCharSequence("android.title");

            CharSequence text = sbn.getNotification()
                    .extras.getCharSequence("android.text");

            String appName = getAppName(packageName);

            String message;

            if (title != null) {
                message = "Nikki, new " + appName +
                        " notification from " + title;
            } else {
                message = "Nikki, you received a new " + appName + " notification.";
            }

            speak(message);
        }
    }

    private String getAppName(String packageName) {
        if (packageName.contains("whatsapp")) return "WhatsApp";
        if (packageName.contains("gmail")) return "Gmail";
        if (packageName.contains("messaging")) return "message";
        return "notification";
    }

    private void speak(String text) {
        if (tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
        }
    }

    @Override
    public void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}