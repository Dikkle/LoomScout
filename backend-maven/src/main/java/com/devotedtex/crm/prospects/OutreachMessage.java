package com.devotedtex.crm.prospects;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="outreach_messages")
public class OutreachMessage {
    public enum Direction { OUTBOUND, INBOUND }
    public enum Status { DRAFT, QUEUED, SENT, FAILED, RECEIVED, REPLIED }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="prospect_id",nullable=false) private Long prospectId;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Direction direction;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Status status;
    @Column(name="sender_email",length=200) private String senderEmail;
    @Column(name="recipient_email",length=200) private String recipientEmail;
    @Column(nullable=false,length=500) private String subject;
    @Column(nullable=false,columnDefinition="TEXT") private String body;
    @Column(name="message_id",length=500) private String messageId;
    @Column(name="in_reply_to",length=500) private String inReplyTo;
    @Column(name="error_message",length=1000) private String errorMessage;
    @Column(name="sent_at") private Instant sentAt;
    @Column(name="received_at") private Instant receivedAt;
    @Column(name="created_by",nullable=false,length=120) private String createdBy;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @PrePersist void create(){createdAt=Instant.now();}
    public Long getId(){return id;}
    public Long getProspectId(){return prospectId;} public void setProspectId(Long v){prospectId=v;}
    public Direction getDirection(){return direction;} public void setDirection(Direction v){direction=v;}
    public Status getStatus(){return status;} public void setStatus(Status v){status=v;}
    public String getSenderEmail(){return senderEmail;} public void setSenderEmail(String v){senderEmail=v;}
    public String getRecipientEmail(){return recipientEmail;} public void setRecipientEmail(String v){recipientEmail=v;}
    public String getSubject(){return subject;} public void setSubject(String v){subject=v;}
    public String getBody(){return body;} public void setBody(String v){body=v;}
    public String getMessageId(){return messageId;} public void setMessageId(String v){messageId=v;}
    public String getInReplyTo(){return inReplyTo;} public void setInReplyTo(String v){inReplyTo=v;}
    public String getErrorMessage(){return errorMessage;} public void setErrorMessage(String v){errorMessage=v;}
    public Instant getSentAt(){return sentAt;} public void setSentAt(Instant v){sentAt=v;}
    public Instant getReceivedAt(){return receivedAt;} public void setReceivedAt(Instant v){receivedAt=v;}
    public String getCreatedBy(){return createdBy;} public void setCreatedBy(String v){createdBy=v;}
    public Instant getCreatedAt(){return createdAt;}
}
