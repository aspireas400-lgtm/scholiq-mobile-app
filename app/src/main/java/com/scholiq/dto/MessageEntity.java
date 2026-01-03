package com.scholiq.dto;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class MessageEntity implements Serializable {
    private Long messageId;
    private String subject;
    private String content;
    private String fromMail;
    private String type;
    private String mailType;
    private String classWise;
    private String classSectionWise;
    private String schoolId;
    private Date date;
    private List<String> recipients;
    private String recipient;
    private String attachmentData;
    private byte[] attachmentsData;
    private Date creationDateTime;
    private String role;
    private List<String> senderName;
}
