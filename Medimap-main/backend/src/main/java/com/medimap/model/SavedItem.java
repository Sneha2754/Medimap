package com.medimap.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class SavedItem {
    public int userId;
    public int medicineId;

    public SavedItem() { }

    public SavedItem(int userId, int medicineId) {
        this.userId = userId;
        this.medicineId = medicineId;
    }
}
