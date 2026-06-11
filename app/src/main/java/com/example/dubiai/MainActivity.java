package com.example.dubiai;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    TextView statusText;
    Button micButton;
    TextToSpeech tts;

    ActivityResultLauncher<Intent> speechLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    ArrayList<String> resultList =
                            result.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);

                    if (resultList != null && !resultList.isEmpty()) {
                        String spokenText = resultList.get(0);
                        statusText.setText("You: " + spokenText);
                        processCommand(spokenText.toLowerCase());
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusText = findViewById(R.id.statusText);
        micButton = findViewById(R.id.micButton);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.US);
                speak("Hi Nikki, I am Luna from DuBiAI. What's up?");
            }
        });


        checkPermissions();

        micButton.setOnClickListener(v -> {
            startListening();

            // Glow animation
            micButton.animate()
                    .scaleX(1.3f)
                    .scaleY(1.3f)
                    .alpha(0.8f)
                    .setDuration(300)
                    .withEndAction(() -> micButton.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .alpha(1f)
                            .setDuration(300))
                    .start();
        });
    }

    private void checkPermissions() {
        ArrayList<String> permissions = new ArrayList<>();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.RECORD_AUDIO);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.READ_CONTACTS);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.CALL_PHONE);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.READ_PHONE_STATE);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.READ_CALL_LOG);

        if (!permissions.isEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toArray(new String[0]), 1);
        }
    }

    private void startListening() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Luna");
        speechLauncher.launch(intent);
    }

    private void processCommand(String command) {
        statusText.setText("Detected: " + command);

        if (command.contains("hey Luna") || command.contains("hi Luna")) {
            speak("Hi Nikki, what's up?");
        }

        else if (command.contains("view") && command.contains("number")) {
            String contactName = command
                    .replace("view", "")
                    .replace("number", "")
                    .replace("contact", "")
                    .replace("of", "")
                    .trim();

            viewContactNumber(contactName);
        }

        else if (command.contains("call") || command.contains("phone")) {
            String contactName = command
                    .replace("call to", "")
                    .replace("call", "")
                    .replace("phone", "")
                    .replace("to", "")
                    .trim();

            if (contactName.isEmpty()) {
                speak("Nikki, please tell me whom to call.");
            } else {
                callContact(contactName);
            }
        }

        else {
            speak("I heard you Nikki. I am learning.");
        }
    }

    private void viewContactNumber(String contactName) {
        String phoneNumber = findPhoneNumber(contactName);

        if (phoneNumber != null) {
            speak("Okay Nikki, showing number of " + contactName);
            openDialer(phoneNumber);
        } else {
            speak("Sorry Nikki, I could not find " + contactName + " in your contacts.");
        }
    }

    private void callContact(String contactName) {
        String phoneNumber = findPhoneNumber(contactName);

        if (phoneNumber != null) {
            speak("Okay Nikki, connecting call to " + contactName);
            makeDirectCall(phoneNumber);
        } else {
            speak("Sorry Nikki, I could not find " + contactName + " in your contacts.");
        }
    }

    private String findPhoneNumber(String name) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            speak("Nikki, please allow contacts permission.");
            return null;
        }

        Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                new String[]{"%" + name + "%"},
                null
        );

        if (cursor != null) {
            if (cursor.moveToFirst()) {
                String number = cursor.getString(
                        cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                );
                cursor.close();
                return number;
            }
            cursor.close();
        }

        return null;
    }

    private void openDialer(String number) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + number));
        startActivity(intent);
    }

    private void makeDirectCall(String number) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            speak("Nikki, please allow call permission.");
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, 2);
            return;
        }

        Intent intent = new Intent(Intent.ACTION_CALL);
        intent.setData(Uri.parse("tel:" + number));
        startActivity(intent);
    }

    private void speak(String text) {
        statusText.setText(text);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }
}