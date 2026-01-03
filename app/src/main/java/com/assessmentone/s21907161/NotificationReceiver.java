package com.assessmentone.s21907161; // Make sure this package matches

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build; // Import Build

import androidx.core.app.NotificationCompat;

public class NotificationReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "event_channel_id_1"; // Ensure this is unique
    public static final String TITLE_EXTRA = "title_extra";
    public static final String MESSAGE_EXTRA = "message_extra";
    public static final int NOTIFICATION_ID = 1; // Base notification ID

    @Override
    public void onReceive(Context context, Intent intent) {
        String title = intent.getStringExtra(TITLE_EXTRA);
        String message = intent.getStringExtra(MESSAGE_EXTRA);
        String alarmType = intent.getStringExtra(calendar.ALARM_TYPE_EXTRA); // Get the alarm type


        int notificationIdToUse = intent.getIntExtra("requestCode", NOTIFICATION_ID); // Example, ideally pass actual request code


        // Optional: Customize notification further based on alarmType
        if (alarmType != null) {
            System.out.println("NotificationReceiver: Received alarm of type: " + alarmType);
            // Example: if (calendar.ALARM_TYPE_DAY_BEFORE.equals(alarmType))
        }


        Intent mainActivityIntent = new Intent(context, calendar.class); // Or your main activity
        mainActivityIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, mainActivityIntent, flags);


        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground) // Replace with your notification icon
                .setContentTitle(title != null ? title : "Event Reminder")
                .setContentText(message != null ? message : "You have an upcoming event.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(notificationIdToUse, builder.build());
        }
    }
}

