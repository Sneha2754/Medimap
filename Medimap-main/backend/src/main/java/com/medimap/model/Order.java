package com.medimap.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Order {
    public int id;
    public int pharmacyId;
    public int medicineId;
    public String medicineName;
    public int quantity;
    public String customer;
    public Integer userId;       // absent on some seeded orders
    public String status;        // pending | ready | completed | cancelled
    public String createdAt;
}
