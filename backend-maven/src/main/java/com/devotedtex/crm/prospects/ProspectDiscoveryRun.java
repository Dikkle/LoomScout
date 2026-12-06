package com.devotedtex.crm.prospects;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="prospect_discovery_runs")
public class ProspectDiscoveryRun {
    public enum Status { RUNNING, DONE, FAILED }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=120) private String country;
    @Column(nullable=false,length=500) private String keywords;
    @Column(name="customer_type",length=64) private String customerType;
    @Column(name="job_titles",length=800) private String jobTitles;
    @Column(name="requested_count",nullable=false) private int requestedCount;
    @Column(name="created_count",nullable=false) private int createdCount;
    @Column(name="updated_count",nullable=false) private int updatedCount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Status status=Status.RUNNING;
    @Column(length=1000) private String message;
    @Column(name="created_by",nullable=false,length=120) private String createdBy;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="completed_at") private Instant completedAt;
    @PrePersist void create(){createdAt=Instant.now();}
    public Long getId(){return id;}
    public String getCountry(){return country;} public void setCountry(String v){country=v;}
    public String getKeywords(){return keywords;} public void setKeywords(String v){keywords=v;}
    public String getCustomerType(){return customerType;} public void setCustomerType(String v){customerType=v;}
    public String getJobTitles(){return jobTitles;} public void setJobTitles(String v){jobTitles=v;}
    public int getRequestedCount(){return requestedCount;} public void setRequestedCount(int v){requestedCount=v;}
    public int getCreatedCount(){return createdCount;} public void setCreatedCount(int v){createdCount=v;}
    public int getUpdatedCount(){return updatedCount;} public void setUpdatedCount(int v){updatedCount=v;}
    public Status getStatus(){return status;} public void setStatus(Status v){status=v;}
    public String getMessage(){return message;} public void setMessage(String v){message=v;}
    public String getCreatedBy(){return createdBy;} public void setCreatedBy(String v){createdBy=v;}
    public Instant getCreatedAt(){return createdAt;}
    public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant v){completedAt=v;}
}
