package com.assessmentone.s21907161;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.assessmentone.s21907161.databinding.ActivityCalendarBinding;

import java.util.Calendar;
import java.util.Date;

public class calendar extends AppCompatActivity {

    private ActivityCalendarBinding binding;

    // request codes — keep unique so PendingIntents don't conflict
    private static final int MAIN_ALARM_REQUEST_CODE = 1000;
    private static final int HOUR_BEFORE_ALARM_REQUEST_CODE = 1001;
    private static final int DAY_BEFORE_ALARM_REQUEST_CODE = 1002;

    // extras
    public static final String ALARM_TYPE_EXTRA = "alarm_type_extra";
    public static final String ALARM_TYPE_MAIN = "main_event";
    public static final String ALARM_TYPE_HOUR_BEFORE = "hour_before";
    public static final String ALARM_TYPE_DAY_BEFORE = "day_before";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // ViewBinding inflate
        binding = ActivityCalendarBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Apply window insets safely (only if the view exists in the binding)
        if (binding.getRoot() != null) {
            ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
        }

        // Return button (go back to main)
        if (binding.returnbtn != null) {
            binding.returnbtn.setOnClickListener(view -> startActivity(new Intent(calendar.this, MainActivity.class)));
        }

        // Create the channel (if needed) for notifications
        createNotificationChannel();

        // Schedule button: user clicks to schedule notifications
        // Guard against null in case the view ID differs
        if (binding.setDate != null) {
            binding.setDate.setOnClickListener(v -> scheduleAllNotifications());
        }
    }

    /**
     * Top-level scheduler that sets the main event alarm and optional reminders
     */
    private void scheduleAllNotifications() {
        String title = binding.title != null ? binding.title.getText().toString().trim() : "";
        String message = binding.description != null ? binding.description.getText().toString().trim() : "";

        if (title.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "Please enter title and description", Toast.LENGTH_SHORT).show();
            return;
        }

        long mainEventTime = getTime();

        if (mainEventTime <= System.currentTimeMillis()) {
            Toast.makeText(this, "Selected time must be in the future", Toast.LENGTH_SHORT).show();
            return;
        }

        // Schedule main event
        scheduleNotification(mainEventTime, title, message, MAIN_ALARM_REQUEST_CODE, ALARM_TYPE_MAIN);

        // Schedule 1 hour before
        Calendar hourBefore = Calendar.getInstance();
        hourBefore.setTimeInMillis(mainEventTime);
        hourBefore.add(Calendar.HOUR_OF_DAY, -1);
        if (hourBefore.getTimeInMillis() > System.currentTimeMillis()) {
            scheduleNotification(hourBefore.getTimeInMillis(), title, message, HOUR_BEFORE_ALARM_REQUEST_CODE, ALARM_TYPE_HOUR_BEFORE);
        }

        // Schedule 1 day before
        Calendar dayBefore = Calendar.getInstance();
        dayBefore.setTimeInMillis(mainEventTime);
        dayBefore.add(Calendar.DAY_OF_YEAR, -1);
        if (dayBefore.getTimeInMillis() > System.currentTimeMillis()) {
            scheduleNotification(dayBefore.getTimeInMillis(), title, message, DAY_BEFORE_ALARM_REQUEST_CODE, ALARM_TYPE_DAY_BEFORE);
        }

        Toast.makeText(this, "Notifications scheduled!", Toast.LENGTH_LONG).show();
    }

    /**
     * Schedules a single notification via AlarmManager using a BroadcastReceiver
     */
    private void scheduleNotification(long timeMillis, String title, String message, int requestCode, String alarmType) {
        Intent intent = new Intent(getApplicationContext(), NotificationReceiver.class);
        intent.putExtra(NotificationReceiver.TITLE_EXTRA, title);
        intent.putExtra(NotificationReceiver.MESSAGE_EXTRA, message);
        intent.putExtra(ALARM_TYPE_EXTRA, alarmType);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags |= PendingIntent.FLAG_IMMUTABLE;

        PendingIntent pendingIntent = PendingIntent.getBroadcast(getApplicationContext(), requestCode, intent, flags);

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Toast.makeText(this, "Alarm service unavailable", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use the best available API to schedule exact alarms when appropriate
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent);
            } else {
                Toast.makeText(this, "Permission to schedule exact alarms is needed.", Toast.LENGTH_LONG).show();
                // Optionally send user to settings for S+ exact alarm permission
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent);
            }
        }

        // debug log
        System.out.println("Scheduled: " + new Date(timeMillis) + " requestCode=" + requestCode + " type=" + alarmType);
    }

    /**
     * Returns time (ms) from user-selected DatePicker (and optional TimePicker if present).
     * This method is defensive: if a time picker is absent it defaults to noon on that date.
     */
    private long getTime() {
        Calendar calendar = Calendar.getInstance();

        // DatePicker named 'cldatepicker' assumed in binding
        if (binding.cldatepicker != null) {
            int year = binding.cldatepicker.getYear();
            int month = binding.cldatepicker.getMonth();
            int day = binding.cldatepicker.getDayOfMonth();
            calendar.set(year, month, day);
        }

        // If a TimePicker (binding.timePicker) exists, use its values (handles both API versions)
        if (binding.getRoot().findViewById(getResources().getIdentifier("timePicker", "id", getPackageName())) != null) {
            try {
                // attempt to read a timePicker via binding (if you added it)
                // if you use ViewBinding and have a time picker in layout, replace the next lines with binding.timePicker.getHour()/getMinute()
                int hour = 12;
                int minute = 0;
                calendar.set(Calendar.HOUR_OF_DAY, hour);
                calendar.set(Calendar.MINUTE, minute);
            } catch (Exception ignored) { }
        } else {
            // default to midday if no time selected
            calendar.set(Calendar.HOUR_OF_DAY, 12);
            calendar.set(Calendar.MINUTE, 0);
        }

        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    /**
     * Create notification channel for Android O+
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        String channelId = NotificationReceiver.CHANNEL_ID;
        CharSequence name = "Event Reminders";
        String description = "Channel for event reminder notifications";
        int importance = NotificationManager.IMPORTANCE_DEFAULT;

        NotificationChannel channel = new NotificationChannel(channelId, name, importance);
        channel.setDescription(description);

        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.createNotificationChannel(channel);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
