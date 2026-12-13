package com.example.myai;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private static final int RECORD_AUDIO_REQUEST = 1;
    private EditText inputBox;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inputBox = findViewById(R.id.inputBox);
        statusText = findViewById(R.id.statusText);
        Button permBtn = findViewById(R.id.permBtn);
        Button sendBtn = findViewById(R.id.sendBtn);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.RECORD_AUDIO}, RECORD_AUDIO_REQUEST);
        }

        permBtn.setOnClickListener(v -> {
            Toast.makeText(this, "Accessibility में 'My AI Assistant' ON करें",
                    Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        });

        sendBtn.setOnClickListener(v -> {
            String command = inputBox.getText().toString().trim();
            if (command.isEmpty()) {
                return;
            }
            inputBox.setText("");
            if (MyAccessibilityService.instance != null) {
                MyAccessibilityService.instance.processCommand(command);
            } else {
                Toast.makeText(this, "पहले ऊपर बटन दबाकर Service ON करें!",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (statusText == null) {
            return;
        }
        if (MyAccessibilityService.instance != null) {
            statusText.setText("स्टेटस: एक्टिव (Floating Mic चालू है)");
        } else {
            statusText.setText("स्टेटस: बंद (नीचे बटन दबाकर चालू करें)");
        }
    }
}
