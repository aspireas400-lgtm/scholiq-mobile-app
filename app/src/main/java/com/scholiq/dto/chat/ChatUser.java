package com.scholiq.dto.chat;

import java.io.Serializable;

import lombok.Data;
import lombok.Setter;

@Data
@Setter
public class ChatUser implements Serializable {

    private String id; // MongoDB uses String/ObjectId as primary key
    private String name;
    private String schoolId;
    private String session;
    private String usertable;
    private String className;
    private String section;

    public String getSession() {
        return session;
    }

    public void setSession(String session) {
        this.session = session;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSchoolId() {
        return schoolId;
    }

    public void setSchoolId(String schoolId) {
        this.schoolId = schoolId;
    }

    public String getUsertable() {
        return usertable;
    }

    public void setUsertable(String usertable) {
        this.usertable = usertable;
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
}

