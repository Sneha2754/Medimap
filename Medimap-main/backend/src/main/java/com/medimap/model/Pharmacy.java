package com.medimap.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Pharmacy {
    public int id;
    public String name;
    public String address;
    public double lat;
    public double lng;
    public boolean open24x7;
    public String opensAt;
    public String closesAt;
    public String phone = "";
    public String status;        // approved | pending | rejected
    public boolean manualClosed;
    public Integer ownerId;
    public String createdAt;
}
