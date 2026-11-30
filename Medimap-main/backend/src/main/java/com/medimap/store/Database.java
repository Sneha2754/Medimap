package com.medimap.store;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.medimap.model.*;

import java.util.ArrayList;
import java.util.List;

/** In-memory tables; serialised as data/db.json (same layout as the Node version). */
@JsonIgnoreProperties(ignoreUnknown = true)
public class Database {
    public List<User> users = new ArrayList<>();
    public List<Pharmacy> pharmacies = new ArrayList<>();
    public List<Medicine> medicines = new ArrayList<>();
    public List<InventoryItem> inventory = new ArrayList<>();
    public List<Order> orders = new ArrayList<>();
    public List<Notification> notifications = new ArrayList<>();
    public List<SavedItem> saved = new ArrayList<>();
}
