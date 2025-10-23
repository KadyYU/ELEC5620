package com.example.myapplication6;

import java.util.HashMap;
import java.util.Map;

public class User {
    public String username;
    public String password;
    public double latitude = -1;
    public double longitude = -1;
    public Map<String, String> groups = new HashMap<>();

    public User() {
        // Default constructor required for calls to DataSnapshot.getValue(User.class)
    }

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public void setLocation(double latitude, double longitude){
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getUsername() {
        return username;
    }

    // New Method: Add Associated Users and Notes
    public void addGroupMember(String phoneNumber, String remark) {
        groups.put(phoneNumber, remark);
    }

    // New Method: Get Associated User List
    public Map<String, String> getGroups() {
        return groups;
    }

    // New Method: Update Notes
    public void updateRemark(String phoneNumber, String newRemark) {
        if (groups.containsKey(phoneNumber)) {
            groups.put(phoneNumber, newRemark);
        }
    }

    // New Method: Delete Associated User
    public void removeGroupMember(String phoneNumber) {
        groups.remove(phoneNumber);
    }
}