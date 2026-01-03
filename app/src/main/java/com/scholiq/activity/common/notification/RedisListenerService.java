/*
package com.scholiq.activity.common.notification;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import com.scholiq.R;

import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPubSub;

public class RedisListenerService extends Service {
    private static final String TAG = "RedisListenerService";
    private static final String HOST = "62.72.56.17";
    private static final int PORT = 6379;
    private static final String CHANNEL = "mychannel";
    private Thread redisThread;
    private Jedis jedis;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        startForeground(1, createNotification());
        startRedisListener();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (jedis != null) {
            jedis.close();
        }
        if (redisThread != null && redisThread.isAlive()) {
            redisThread.interrupt();
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startRedisListener() {
        redisThread = new Thread(() -> {
            try {
                jedis = new Jedis(HOST, PORT);
                jedis.connect();
                Log.d(TAG, "Connected to Redis");

                jedis.subscribe(new JedisPubSub() {
                    @Override
                    public void onMessage(String channel, String message) {
                        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                        Notification notification = null;
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            notification = new Notification.Builder(RedisListenerService.this, "RedisServiceChannel")
                                    .setContentTitle("New Message")
                                    .setContentText(message)
                                    .setSmallIcon(R.drawable.ic_notification)
                                    .setVibrate(new long[]{0, 500, 1000})
                                    .setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
                                    .build();
                        } else {
                            notification = new Notification.Builder(RedisListenerService.this)
                                    .setContentTitle("New Message")
                                    .setContentText(message)
                                    .setSmallIcon(R.drawable.ic_notification)
                                    .setVibrate(new long[]{0, 500, 1000})
                                    .setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
                                    .build();
                        }
                        notificationManager.notify(1, notification);
                        // Handle the message here
                    }
                }, CHANNEL);

            } catch (Exception e) {
                Log.e(TAG, "Error in Redis listener", e);
            }
        });
        redisThread.start();
    }

    private Notification createNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return new Notification.Builder(this, "RedisServiceChannel")
                    .setContentTitle("Redis Listener")
                    .setContentText("Listening for messages...")
                    .setSmallIcon(R.drawable.ic_notification)
                    .build();
        } else {
            return new Notification.Builder(this)
                    .setContentTitle("Redis Listener")
                    .setContentText("Listening for messages...")
                    .setSmallIcon(R.drawable.ic_notification)
                    .build();
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "RedisServiceChannel",
                    "Redis Listener Service",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}

*/
