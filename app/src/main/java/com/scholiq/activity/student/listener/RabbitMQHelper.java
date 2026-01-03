package com.scholiq.activity.student.listener;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.google.gson.Gson;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;
import com.scholiq.LoginActivity;
import com.scholiq.R;
import com.scholiq.dto.DriverLocation;

public class RabbitMQHelper {
    private static final String QUEUE_NAME = "notification_queues";
    private static int notificationId = 0;
    private static final String CHANNEL_ID = "DriverLocationUpdates";
    private static final String TAG = "RabbitMQFragment";

    private Context context;

    // Constructor to accept the context
    public RabbitMQHelper(Context context) {
        this.context = context;
    }

    public void listenForMessages() {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost("62.72.56.17");  // Set RabbitMQ server IP address
        factory.setPort(5672); // Default RabbitMQ port
        factory.setUsername("guest"); // RabbitMQ username
        factory.setPassword("guest"); // RabbitMQ password

        try {
            Connection connection = factory.newConnection();
            Channel channel = connection.createChannel();

            channel.queueDeclare(QUEUE_NAME, true, false, false, null);
            System.out.println("Waiting for messages...");

            DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                String message = new String(delivery.getBody(), "UTF-8");
                System.out.println("Received message: " + message);
                handleIncomingMessage(message);
                // Handle the message here (e.g., update UI, perform action)
            };

            // Start consuming messages (auto-acknowledge)
            channel.basicConsume(QUEUE_NAME, true, deliverCallback, consumerTag -> { });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleIncomingMessage(String message) {
        DriverLocation driverLocation = new Gson().fromJson(message, DriverLocation.class);
        Log.d(TAG, "DriverLocation: " + driverLocation);
        // Create a notification for each driver location update
        sendNotification(driverLocation);
    }

    private void sendNotification(DriverLocation driverLocation) {
        Intent intent = new Intent(context, LoginActivity.class); // MainActivity or any activity you want to open on click
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setContentTitle("Driver Location Update")
                .setContentText("Driver ID: " + driverLocation.getDriverId() +
                        " - Location: Lat: " + driverLocation.getLatitude() +
                        ", Lng: " + driverLocation.getLongitude()) // Add location details here
                .setSmallIcon(R.drawable.ic_notification) // Replace with your notification icon
                .setDefaults(Notification.DEFAULT_ALL)  // Enable default sound and vibration
                .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)) // Add notification sound
                .setVibrate(new long[]{1000, 1000}) // Add vibration
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build();

        NotificationManager notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            Log.d(TAG, "Notifying with ID: " + notificationId);
            notificationManager.notify(notificationId++, notification); // Unique notification ID
        } else {
            Log.e(TAG, "NotificationManager is null");
        }
    }
}
