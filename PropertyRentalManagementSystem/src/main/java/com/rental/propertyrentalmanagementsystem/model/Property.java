package com.rental.propertyrentalmanagementsystem.model;

public class Property {

    private int id;
    private String name;
    private String address;
    private String propertyType;
    private String description;
    private boolean active;

    public Property() {
    }

    public Property(int id, String name, String address, String propertyType, String description, boolean active) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.propertyType = propertyType;
        this.description = description;
        this.active = active;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPropertyType() {
        return propertyType;
    }

    public void setPropertyType(String propertyType) {
        this.propertyType = propertyType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}