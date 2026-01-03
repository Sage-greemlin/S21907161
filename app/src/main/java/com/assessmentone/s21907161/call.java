package com.assessmentone.s21907161;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class call extends AppCompatActivity {

    private EditText numberinp;
    private FloatingActionButton callbtn;

    private static final int PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_call);

        // Safe: find views AFTER setContentView
        callbtn = findViewById(R.id.callbtn);
        numberinp = findViewById(R.id.numberinp);

        // Optional: handle window insets (status/nav bars)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Back returnbtn
        Button backbtn = findViewById(R.id.backbtn);
        backbtn.setOnClickListener(v -> startActivity(new Intent(call.this, MainActivity.class)));

        // Request CALL_PHONE permission if not already granted
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{android.Manifest.permission.CALL_PHONE},
                    PERMISSION_REQUEST_CODE);
        }

        // Click listener for call returnbtn
        callbtn.setOnClickListener(v -> {
            String number = numberinp.getText() != null ? numberinp.getText().toString().trim() : "";

            if (TextUtils.isEmpty(number)) {
                Toast.makeText(call.this, "Please enter a phone number.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Ensure permission before placing the call
            if (ContextCompat.checkSelfPermission(call.this, android.Manifest.permission.CALL_PHONE)
                    != PackageManager.PERMISSION_GRANTED) {
                // Ask for permission; the result will be handled in onRequestPermissionsResult
                ActivityCompat.requestPermissions(call.this,
                        new String[]{android.Manifest.permission.CALL_PHONE},
                        PERMISSION_REQUEST_CODE);
                return;
            }

            // Place the call (wrapped in try/catch to avoid crashes)
            Intent intent = new Intent(Intent.ACTION_CALL);
            intent.setData(Uri.parse("tel:" + number));
            try {
                startActivity(intent);
            } catch (SecurityException se) {
                // This should not happen because we checked permissions, but handle just in case
                Toast.makeText(call.this, "Permission denied to make calls.", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(call.this, "Unable to place call: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Optional: handle permission result so user gets feedback immediately
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Call permission granted. You can now place calls.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Call permission denied. App cannot place calls.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
