package com.medimap.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Notification {
    public int id;
    public int userId;
    public String type;          // available | low | offer
    public String text;
    public boolean read;
    public String createdAt;
}
