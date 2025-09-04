package com.example.leafymart_client_v1.Model;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Message {
    private int id;
    private int senderId;
    private String senderType;
    private String messageContent;
    private String imageUrl;
    private String createdAt;
    private boolean isRead;

    public Message(int id, int senderId, String senderType, String messageContent,
                   String imageUrl, String createdAt, boolean isRead) {
        this.id = id;
        this.senderId = senderId;
        this.senderType = senderType;
        this.messageContent = messageContent;
        this.imageUrl = imageUrl;
        this.createdAt = createdAt;
        this.isRead = isRead;
    }

    public int getId() { return id; }
    public int getSenderId() { return senderId; }
    public String getSenderType() { return senderType; }
    public String getMessage() { return messageContent; }
    public String getImageUrl() { return imageUrl; }
    public String getCreatedAt() { return createdAt; }
    public boolean isRead() { return isRead; }

    public String getFormattedTime() {
        try {
            // Server sends "2025-08-27 16:40:45"
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date d = sdf.parse(createdAt);
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(d);
        } catch (ParseException e) {
            return createdAt;
        }
    }
}
