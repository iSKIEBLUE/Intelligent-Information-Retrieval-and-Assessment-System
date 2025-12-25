package com.example.aiquiz;

import java.util.ArrayList;
import java.util.List;

public class UserData {
    public int userId;
    public String username;
    public String hashedPassword; 
    public List<HistoryEntry> history;

    
    public UserData(int id, String username, String hashedPassword) {
        this.userId = id;
        this.username = username;
        this.hashedPassword = hashedPassword;
        this.history = new ArrayList<>();
    }

    public static class HistoryEntry {
        public String topic;
        public Integer score;
        public String timestamp;

        public HistoryEntry(String topic, Integer score, String timestamp) {
            this.topic = topic;
            this.score = score;
            this.timestamp = timestamp;
        }
    }
}