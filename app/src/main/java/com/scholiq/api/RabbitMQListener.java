package com.scholiq.api;

import android.util.Log;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeoutException;

public class RabbitMQListener {

    private static final String TAG = "RabbitMQListener";

    private static final String QUEUE_NAME = "vechile_queue";
    private static final String EXCHANGE_NAME = "fanoutExchange";
    private static final String HOST = "62.72.56.17";
    private static final int PORT = 5672;
    private static final String USERNAME = "guest";
    private static final String PASSWORD = "guest";

    private Connection connection;
    private Channel channel;
    private ExecutorService executorService;

    public interface MessageListener {
        void onMessageReceived(String message);
    }

    private final MessageListener messageListener;

    public RabbitMQListener(MessageListener listener) {
        this.messageListener = listener;
        this.executorService = Executors.newSingleThreadExecutor();
    }

    public void startListening() {
        executorService.execute(() -> {
            try {
                ConnectionFactory factory = new ConnectionFactory();
                factory.setHost(HOST);
                factory.setPort(PORT);
                factory.setUsername(USERNAME);
                factory.setPassword(PASSWORD);

                connection = factory.newConnection();
                channel = connection.createChannel();

                channel.exchangeDeclare(EXCHANGE_NAME, "fanout");
                String queueName = channel.queueDeclare().getQueue();
                channel.queueBind(queueName, EXCHANGE_NAME, "");

                Log.d(TAG, "Waiting for messages...");

                DeliverCallback deliverCallback = (consumerTag, delivery) -> {
                    String message = new String(delivery.getBody(), "UTF-8");
                    Log.d(TAG, "Received: " + message);

                    // Notify listener
                    if (messageListener != null) {
                        messageListener.onMessageReceived(message);
                    }
                };

                channel.basicConsume(queueName, true, deliverCallback, consumerTag -> {});
            } catch (IOException | TimeoutException e) {
                Log.e(TAG, "Error in RabbitMQ Listener", e);
            }
        });
    }

    public void stopListening() {
        executorService.shutdown();
        try {
            if (channel != null && channel.isOpen()) {
                channel.close();
            }
            if (connection != null && connection.isOpen()) {
                connection.close();
            }
        } catch (IOException | TimeoutException e) {
            Log.e(TAG, "Error closing RabbitMQ connection", e);
        }
    }
}
