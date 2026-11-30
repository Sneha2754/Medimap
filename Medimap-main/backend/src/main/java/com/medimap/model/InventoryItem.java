package com.medimap.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class InventoryItem {
    public int id;
    public int pharmacyId;
    public int medicineId;
    public int stock;
    public double price;
}
