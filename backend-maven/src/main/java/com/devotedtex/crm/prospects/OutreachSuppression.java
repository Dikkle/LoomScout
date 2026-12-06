package com.devotedtex.crm.prospects;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="outreach_suppressions")
public class OutreachSuppression {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=200) private String email;
    @Column(nullable=false,length=500) private String reason;
    @Column(name="created_by",nullable=false,length=120) private String createdBy;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @PrePersist void create(){createdAt=Instant.now();}
    public Long getId(){return id;} public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getReason(){return reason;} public void setReason(String v){reason=v;}
    public String getCreatedBy(){return createdBy;} public void setCreatedBy(String v){createdBy=v;}
    public Instant getCreatedAt(){return createdAt;}
}
