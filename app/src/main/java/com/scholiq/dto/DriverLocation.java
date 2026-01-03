package com.scholiq.dto;

import java.io.Serializable;
import java.util.Date;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DriverLocation implements Serializable {
    private String id;
    private String title;
    private Long driverId;
    private Long schoolId;
    private String session;
    private Long currentDateTime; // Changed from Date to Long
    private Long todayDate;       // Changed from Date to Long
    private String latitude;
    private String longitude;
    private Long vehicleId;
    private String vehicleType;
    private String driverName;
    private String driverPhone;
    private String vehicleNumber;
    private String coDriverName;
    private String coDriverPhone;
    private String coDriverId;

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public void setVehicleNumber(String vehicleNumber) {
        this.vehicleNumber = vehicleNumber;
    }

    // Utility methods to convert between Long and Date
    public Date getCurrentDateTimeAsDate() {
        return currentDateTime != null ? new Date(currentDateTime) : null;
    }

    public void setCurrentDateTimeFromDate(Date date) {
        this.currentDateTime = date != null ? date.getTime() : null;
    }

    public Date getTodayDateAsDate() {
        return todayDate != null ? new Date(todayDate) : null;
    }

    public void setTodayDateFromDate(Date date) {
        this.todayDate = date != null ? date.getTime() : null;
    }

    // Keep existing getters and setters for other fields
    public Long getSchoolId() {
        return schoolId;
    }

    public void setSchoolId(Long schoolId) {
        this.schoolId = schoolId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Long getDriverId() {
        return driverId;
    }

    public void setDriverId(Long driverId) {
        this.driverId = driverId;
    }

    public String getSession() {
        return session;
    }

    public void setSession(String session) {
        this.session = session;
    }

    public Long getCurrentDateTime() {
        return currentDateTime;
    }

    public void setCurrentDateTime(Long currentDateTime) {
        this.currentDateTime = currentDateTime;
    }

    public Long getTodayDate() {
        return todayDate;
    }

    public void setTodayDate(Long todayDate) {
        this.todayDate = todayDate;
    }

    public String getLatitude() {
        return latitude;
    }

    public void setLatitude(String latitude) {
        this.latitude = latitude;
    }

    public String getLongitude() {
        return longitude;
    }

    public void setLongitude(String longitude) {
        this.longitude = longitude;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getVehicleType() {
        return vehicleType;
    }

    public void setVehicleType(String vehicleType) {
        this.vehicleType = vehicleType;
    }

    public String getDriverName() {
        return driverName;
    }

    public void setDriverName(String driverName) {
        this.driverName = driverName;
    }

    public String getDriverPhone() {
        return driverPhone;
    }

    public void setDriverPhone(String driverPhone) {
        this.driverPhone = driverPhone;
    }
}