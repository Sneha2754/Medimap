package com.medimap.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Medicine {
    public int id;
    public String name;
    public String category;
    public String generic;
    public String composition;
    public String uses;
    public String dosage;
    public String form;
    public double basePrice;
}
