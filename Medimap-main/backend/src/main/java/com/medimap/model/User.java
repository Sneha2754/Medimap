package com.medimap.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class User {
    public int id;
    public String name;
    public String email;
    public String passwordHash;
    public String role;          // user | pharmacy | admin
    public String phone = "";
    public String city = "Bhopal";
    public Integer pharmacyId;
    public boolean active = true;
    public int searches;
    public String createdAt;
}
