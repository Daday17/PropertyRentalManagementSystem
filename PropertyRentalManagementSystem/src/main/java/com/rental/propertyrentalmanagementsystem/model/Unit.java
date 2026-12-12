package com.rental.propertyrentalmanagementsystem.model;

import java.math.BigDecimal;

public class Unit {

    private int id;
    private int propertyId;
    private String unitNumber;
    private BigDecimal monthlyRent;
    private String status;

    public Unit() {
    }

    public Unit(int id, int propertyId, String unitNumber, BigDecimal monthlyRent, String status) {
        this.id = id;
        this.propertyId = propertyId;
        this.unitNumber = unitNumber;
        this.monthlyRent = monthlyRent;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(int propertyId) {
        this.propertyId = propertyId;
    }

    public String getUnitNumber() {
        return unitNumber;
    }

    public void setUnitNumber(String unitNumber) {
        this.unitNumber = unitNumber;
    }

    public BigDecimal getMonthlyRent() {
        return monthlyRent;
    }

    public void setMonthlyRent(BigDecimal monthlyRent) {
        this.monthlyRent = monthlyRent;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}