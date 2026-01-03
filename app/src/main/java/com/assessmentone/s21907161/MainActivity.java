package com.assessmentone.s21907161;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.provider.CallLog;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * MainActivity with automatic SMS + CALL integration.
 *
 * NOTE:
 * - Make sure you have the following permissions in AndroidManifest.xml:
 *   <uses-permission android:name="android.permission.SEND_SMS" />
 *   <uses-permission android:name="android.permission.CALL_PHONE" />
 *   <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
 *
 * - Test on a real device (emulator doesn't reliably support telephony/SMS).
 * - Replace custom class names (appdatabase, emgcontactdao, emgcontact) if your project uses different names.
 */
public class MainActivity extends AppCompatActivity {

    private Button updatebtn;
    private Button emergencybtn;
    private Button calenderbtn;
    private Button calldailbtn;
    private Button calldaillistbtn;
    private Button callansbtn;
    private Button callrejectbtn;
    private TextView callStatus;
    private Button exitbtn;

    // Your Room DB / DAO types (use exact class names from your project)
    private appdatabase db;
    private emgcontactdao emgcontactdao;

    private ExecutorService executor;
    private static final int LOCATION_PERMISSION_REQUEST = 1234;
    private FusedLocationProviderClient fusedLocationClient;

    // Permissions for auto-send and auto-call
    private static final int PERMISSION_REQUEST_SEND_AND_CALL = 5678;

    // Pending contact + location stored while requesting permissions
    private emgcontact pendingContact = null;
    private Location pendingLocation = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Apply window insets to root view
        if (findViewById(R.id.calendar) != null) {
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.calendar), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // --- Find views ---
        exitbtn = findViewById(R.id.exitbtn);
        calenderbtn = findViewById(R.id.calenderbtn);
        updatebtn = findViewById(R.id.updatebtn);
        calldailbtn = findViewById(R.id.calldailbtn);
        calldaillistbtn = findViewById(R.id.calldaillistbtn);
        callansbtn = findViewById(R.id.callansbtn);
        callrejectbtn = findViewById(R.id.callrejectbtn);
        callStatus = findViewById(R.id.callStatus);
        emergencybtn = findViewById(R.id.emergencybtn);

        // --- Exit button ---
        if (exitbtn != null) {
            exitbtn.setOnClickListener(v -> finishAffinity());
        }

        // --- Calendar button: start calendar activity ---
        if (calenderbtn != null) {
            calenderbtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, calendar.class)));
        }

        // --- Update button: open admin screen ---
        if (updatebtn != null) {
            updatebtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, adminscreen.class)));
        }

        // --- Call dial button: open call activity ---
        if (calldailbtn != null) {
            calldailbtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, call.class)));
        }

        // --- Open device call log ---
        if (calldaillistbtn != null) {
            calldaillistbtn.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setType(CallLog.Calls.CONTENT_TYPE);
                if (intent.resolveActivity(getPackageManager()) != null) {
                    startActivity(intent);
                } else {
                    Toast.makeText(MainActivity.this, "No app found to view call log", Toast.LENGTH_SHORT).show();
                }
            });
        }

        // --- Answer / Reject simulated buttons ---
        View.OnClickListener clickListener = v -> {
            if (v.getId() == R.id.callansbtn) {
                if (callStatus != null) callStatus.setText("Call answered");
                Toast.makeText(MainActivity.this, "You answered the call.", Toast.LENGTH_SHORT).show();
            } else if (v.getId() == R.id.callrejectbtn) {
                if (callStatus != null) callStatus.setText("Call declined");
                Toast.makeText(MainActivity.this, "You declined the call.", Toast.LENGTH_SHORT).show();
            }
        };
        if (callansbtn != null) callansbtn.setOnClickListener(clickListener);
        if (callrejectbtn != null) callrejectbtn.setOnClickListener(clickListener);

        // --- Init DB, executor and fused location client ---
        db = appdatabase.getDatabase(this);
        executor = Executors.newSingleThreadExecutor();
        emgcontactdao = db.emgcontactdao();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Request location permission if not granted (used by emergency button)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
        }

        // --- Emergency button: fetch last contact + location, then automatically send SMS and call ---
        if (emergencybtn != null) {
            emergencybtn.setOnClickListener(v -> {
                // Load last contact in background
                executor.execute(() -> {
                    final emgcontact last = emgcontactdao.getLast();
                    runOnUiThread(() -> {
                        if (last == null) {
                            Toast.makeText(MainActivity.this, "No emergency contacts found", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        // Save pending contact in case we need to request permissions
                        pendingContact = last;

                        // If location permission granted, get location then proceed to permission check for SMS+CALL
                        if (ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.ACCESS_FINE_LOCATION)
                                == PackageManager.PERMISSION_GRANTED) {
                            fusedLocationClient.getLastLocation()
                                    .addOnSuccessListener(location -> {
                                        pendingLocation = location;
                                        checkAndRequestPermissionsThenSendAndCall(pendingContact, pendingLocation);
                                    })
                                    .addOnFailureListener(e -> {
                                        pendingLocation = null;
                                        checkAndRequestPermissionsThenSendAndCall(pendingContact, null);
                                    });
                        } else {
                            // No location permission — still proceed to ask for SEND_SMS and CALL_PHONE (and optionally location)
                            pendingLocation = null;
                            checkAndRequestPermissionsThenSendAndCall(pendingContact, null);
                        }
                    });
                });
            });
        }
    }

    /**
     * Check & request SEND_SMS and CALL_PHONE (and optionally ACCESS_FINE_LOCATION),
     * then send SMS and place call when permissions are granted.
     */
    private void checkAndRequestPermissionsThenSendAndCall(final emgcontact contact, final Location location) {
        if (contact == null) {
            Toast.makeText(this, "No contact available", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean smsGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean callGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        boolean locGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;

        // If all required granted, proceed
        if (smsGranted && callGranted) {
            sendSmsAndCall(contact, location);
            return;
        }

        // Request missing permissions (we include location optionally to make future flow smoother)
        String[] perms = new String[] {
                Manifest.permission.SEND_SMS,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.ACCESS_FINE_LOCATION
        };
        ActivityCompat.requestPermissions(this, perms, PERMISSION_REQUEST_SEND_AND_CALL);
    }

    /**
     * Sends SMS (SmsManager) and places call (ACTION_CALL).
     * Requires SEND_SMS and CALL_PHONE granted.
     */
    private void sendSmsAndCall(@NonNull emgcontact contact, Location location) {
        if (contact == null) {
            Toast.makeText(this, "No contact to use", Toast.LENGTH_SHORT).show();
            return;
        }

        String rawPhone = contact.phone != null ? contact.phone.trim() : "";
        if (rawPhone.isEmpty()) {
            Toast.makeText(this, "Contact has no phone number", Toast.LENGTH_SHORT).show();
            return;
        }

        // Clean phone number (keep digits and +)
        String cleaned = rawPhone.replaceAll("[^0-9+]", "");
        String encodedPhone = Uri.encode(cleaned);

        // Build SMS body
        String smsBody = contact.sms != null ? contact.sms : "EMERGENCY! I need help. Please respond ASAP.";
        if (location != null) {
            String maps = "https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
            smsBody = smsBody + "\nMy location: " + maps;
        } else {
            smsBody = smsBody + "\nLocation: (unavailable)";
        }

        // 1) Send SMS via SmsManager
        try {
            SmsManager smsManager = SmsManager.getDefault();
            if (smsBody.length() > 160) {
                java.util.ArrayList<String> parts = smsManager.divideMessage(smsBody);
                smsManager.sendMultipartTextMessage(cleaned, null, parts, null, null);
            } else {
                smsManager.sendTextMessage(cleaned, null, smsBody, null, null);
            }
            Toast.makeText(this, "SMS sent (attempt)", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to send SMS: " + e.getMessage(), Toast.LENGTH_LONG).show();
            // continue to call even if SMS fails
        }

        // 2) Place the call using ACTION_CALL
        try {
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + encodedPhone));
            if (callIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(callIntent); // this will immediately start the call
            } else {
                Toast.makeText(this, "No app found to place calls", Toast.LENGTH_SHORT).show();
            }
        } catch (SecurityException se) {
            Toast.makeText(this, "Call permission missing: " + se.getMessage(), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Failed to place call: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // Handle permission results (both location request and SEND+CAll combined)
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_SEND_AND_CALL) {
            boolean smsGranted = false;
            boolean callGranted = false;
            boolean locGranted = false;

            for (int i = 0; i < permissions.length; i++) {
                String p = permissions[i];
                int result = (grantResults.length > i) ? grantResults[i] : PackageManager.PERMISSION_DENIED;
                if (Manifest.permission.SEND_SMS.equals(p)) {
                    smsGranted = result == PackageManager.PERMISSION_GRANTED;
                } else if (Manifest.permission.CALL_PHONE.equals(p)) {
                    callGranted = result == PackageManager.PERMISSION_GRANTED;
                } else if (Manifest.permission.ACCESS_FINE_LOCATION.equals(p)) {
                    locGranted = result == PackageManager.PERMISSION_GRANTED;
                }
            }

            if (smsGranted && callGranted) {
                // proceed with pending contact/location if available, otherwise fetch latest
                if (pendingContact != null) {
                    // If location permission was granted now, try to fetch location fresh
                    if (locGranted) {
                        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                            // TODO: Consider calling
                            //    ActivityCompat#requestPermissions
                            // here to request the missing permissions, and then overriding
                            //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                            //                                          int[] grantResults)
                            // to handle the case where the user grants the permission. See the documentation
                            // for ActivityCompat#requestPermissions for more details.
                            return;
                        }
                        fusedLocationClient.getLastLocation()
                                .addOnSuccessListener(location -> sendSmsAndCall(pendingContact, location))
                                .addOnFailureListener(e -> sendSmsAndCall(pendingContact, pendingLocation));
                    } else {
                        sendSmsAndCall(pendingContact, pendingLocation);
                    }
                } else {
                    // No pending contact — try to fetch last contact and send
                    boolean finalLocGranted = locGranted;
                    executor.execute(() -> {
                        final emgcontact last = emgcontactdao.getLast();
                        runOnUiThread(() -> {
                            if (last == null) {
                                Toast.makeText(MainActivity.this, "No emergency contacts found", Toast.LENGTH_SHORT).show();
                                return;
                            }
                            if (finalLocGranted) {
                                fusedLocationClient.getLastLocation()
                                        .addOnSuccessListener(location -> sendSmsAndCall(last, location))
                                        .addOnFailureListener(e -> sendSmsAndCall(last, null));
                            } else {
                                sendSmsAndCall(last, null);
                            }
                        });
                    });
                }
            } else {
                Toast.makeText(this, "SEND_SMS or CALL_PHONE permission denied. Cannot auto-send/call.", Toast.LENGTH_LONG).show();
            }
        }

        // Also handle location-only permission request if you used LOCATION_PERMISSION_REQUEST separately
        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (!granted) {
                Toast.makeText(this, "Location permission denied. Location will be unavailable.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}
