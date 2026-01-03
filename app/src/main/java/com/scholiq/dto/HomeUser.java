package com.scholiq.dto;

import java.util.Date;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
@Data
public class HomeUser {
    private Long id;
    private Long imageRefId;
    private Long tableId;  //studentId, schoolId,staff Id
    public String name;
    private String userId;
    private String email;
    private String phone;
    private String tableName;
    private String role;
    private String password;
    private String tempPassword;
    private Integer loginUserId;
    private String session;  // Added session year
    private Long createdUserId;
    private Long schoolId;
    private Date creationDateTime;
    //staff
    private String ctClassName;
    private String ctSectionName;
    private boolean classTeacher;
    //student
    private String rollNo;
    private String admissionNo;
    private String className;
    private String section;
    //transport Information
    private boolean isVehicleDriver;
    private boolean isVehicleCoDriver;
    private boolean isVehicleUser;
    private String pickUpLocation;
    private Double pickUpLatitude;
    private Double pickUpLongitude;
    private String dropLocation;
    private Double dropLatitude;
    private Double dropLongitude;
    private String vehiclePrice;
    private Long vehicleId;
    private String vehicleType;
    private String vehicleName;
    private String vehicleNumber;
    private byte[] image;

    public Long getTableId() {
        return tableId;
    }

    public String getVehicleNumber() {
        return vehicleNumber;
    }

    public void setVehicleNumber(String vehicleNumber) {
        this.vehicleNumber = vehicleNumber;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getImageRefId() {
        return imageRefId;
    }

    public void setImageRefId(Long imageRefId) {
        this.imageRefId = imageRefId;
    }



    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getTempPassword() {
        return tempPassword;
    }

    public void setTempPassword(String tempPassword) {
        this.tempPassword = tempPassword;
    }

    public Integer getLoginUserId() {
        return loginUserId;
    }

    public void setLoginUserId(Integer loginUserId) {
        this.loginUserId = loginUserId;
    }

    public String getSession() {
        return session;
    }

    public void setSession(String session) {
        this.session = session;
    }

    public Long getCreatedUserId() {
        return createdUserId;
    }

    public void setCreatedUserId(Long createdUserId) {
        this.createdUserId = createdUserId;
    }

    public Long getSchoolId() {
        return schoolId;
    }

    public void setSchoolId(Long schoolId) {
        this.schoolId = schoolId;
    }

    public Date getCreationDateTime() {
        return creationDateTime;
    }

    public void setCreationDateTime(Date creationDateTime) {
        this.creationDateTime = creationDateTime;
    }

    public String getCtClassName() {
        return ctClassName;
    }

    public void setCtClassName(String ctClassName) {
        this.ctClassName = ctClassName;
    }

    public String getCtSectionName() {
        return ctSectionName;
    }

    public void setCtSectionName(String ctSectionName) {
        this.ctSectionName = ctSectionName;
    }

    public boolean isClassTeacher() {
        return classTeacher;
    }

    public void setClassTeacher(boolean classTeacher) {
        this.classTeacher = classTeacher;
    }

    public String getRollNo() {
        return rollNo;
    }

    public void setRollNo(String rollNo) {
        this.rollNo = rollNo;
    }

    public String getAdmissionNo() {
        return admissionNo;
    }

    public void setAdmissionNo(String admissionNo) {
        this.admissionNo = admissionNo;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public boolean isVehicleDriver() {
        return isVehicleDriver;
    }

    public void setVehicleDriver(boolean vehicleDriver) {
        isVehicleDriver = vehicleDriver;
    }

    public boolean isVehicleCoDriver() {
        return isVehicleCoDriver;
    }

    public void setVehicleCoDriver(boolean vehicleCoDriver) {
        isVehicleCoDriver = vehicleCoDriver;
    }

    public boolean isVehicleUser() {
        return isVehicleUser;
    }

    public void setVehicleUser(boolean vehicleUser) {
        isVehicleUser = vehicleUser;
    }

    public String getPickUpLocation() {
        return pickUpLocation;
    }

    public void setPickUpLocation(String pickUpLocation) {
        this.pickUpLocation = pickUpLocation;
    }

    public Double getPickUpLatitude() {
        return pickUpLatitude;
    }

    public void setPickUpLatitude(Double pickUpLatitude) {
        this.pickUpLatitude = pickUpLatitude;
    }

    public Double getPickUpLongitude() {
        return pickUpLongitude;
    }

    public void setPickUpLongitude(Double pickUpLongitude) {
        this.pickUpLongitude = pickUpLongitude;
    }

    public String getDropLocation() {
        return dropLocation;
    }

    public void setDropLocation(String dropLocation) {
        this.dropLocation = dropLocation;
    }

    public Double getDropLatitude() {
        return dropLatitude;
    }

    public void setDropLatitude(Double dropLatitude) {
        this.dropLatitude = dropLatitude;
    }

    public Double getDropLongitude() {
        return dropLongitude;
    }

    public void setDropLongitude(Double dropLongitude) {
        this.dropLongitude = dropLongitude;
    }

    public String getVehiclePrice() {
        return vehiclePrice;
    }

    public void setVehiclePrice(String vehiclePrice) {
        this.vehiclePrice = vehiclePrice;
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

    public String getVehicleName() {
        return vehicleName;
    }

    public void setVehicleName(String vehicleName) {
        this.vehicleName = vehicleName;
    }

    public byte[] getImage() {
        return image;
    }

    public void setImage(byte[] image) {
        this.image = image;
    }
}
