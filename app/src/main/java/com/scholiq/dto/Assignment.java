package com.scholiq.dto;


public class Assignment {
    private String title;
    private String subject;
    private String batch;
    private String dueDate;

    public Assignment(String title, String subject, String batch, String dueDate) {
        this.title = title;
        this.subject = subject;
        this.batch = batch;
        this.dueDate = dueDate;
    }

    public String getTitle() {
        return title;
    }

    public String getSubject() {
        return subject;
    }

    public String getBatch() {
        return batch;
    }

    public String getDueDate() {
        return dueDate;
    }
}
