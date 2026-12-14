package com.devotedtex.crm.prospects;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

@Entity
@Table(name = "sales_prospects")
public class SalesProspect {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name="company_name",nullable=false,length=255) @NotBlank @Size(max=255) private String companyName;
    @Column(length=255) @Size(max=255) private String domain;
    @Column(length=600) @Size(max=600) private String website;
    @Column(nullable=false,length=120) @NotBlank @Size(max=120) private String country;
    @Column(name="customer_type",length=64) @Size(max=64) private String customerType;
    @Column(name="contact_name",length=160) @Size(max=160) private String contactName;
    @Column(name="contact_title",length=160) @Size(max=160) private String contactTitle;
    @Column(length=200) @Email @Size(max=200) private String email;
    @Column(name="email_status",length=32) @Size(max=32) private String emailStatus;
    @Column(name="linkedin_url",length=600) @Size(max=600) private String linkedinUrl;
    @Column(name="apollo_person_id",length=80) @Size(max=80) private String apolloPersonId;
    @Column(name="source_type",nullable=false,length=32) @NotBlank @Size(max=32) private String sourceType;
    @Column(name="source_url",length=1000) @Size(max=1000) private String sourceUrl;
    @Column(columnDefinition="TEXT") private String evidence;
    @Column(nullable=false) @Min(0) @Max(100) private int score;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private ProspectStatus status = ProspectStatus.NEW;
    @Column(name="last_contacted_at") private Instant lastContactedAt;
    @Column(name="replied_at") private Instant repliedAt;
    @Column(name="created_by",nullable=false,length=120) private String createdBy;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    @Column(name="updated_at",nullable=false) private Instant updatedAt;

    @PrePersist void create(){Instant now=Instant.now();createdAt=now;updatedAt=now;if(status==null)status=ProspectStatus.NEW;}
    @PreUpdate void update(){updatedAt=Instant.now();}

    public Long getId(){return id;}
    public String getCompanyName(){return companyName;} public void setCompanyName(String v){companyName=v;}
    public String getDomain(){return domain;} public void setDomain(String v){domain=v;}
    public String getWebsite(){return website;} public void setWebsite(String v){website=v;}
    @Column(name="company_address",length=600) @Size(max=600) private String companyAddress;
    @Column(name="company_country",length=120) @Size(max=120) private String companyCountry;
    @Column(name="location_source",length=100) private String locationSource;
    @Column(name="location_checked_at") private Instant locationCheckedAt;

    public String getCompanyAddress(){return companyAddress;}
    public String getCompanyCountry(){return companyCountry;}
    public String getLocationSource(){return locationSource;}
    public Instant getLocationCheckedAt(){return locationCheckedAt;}

    void recordLocation(String address, String country, String source) {
        this.companyAddress = address;
        this.companyCountry = country;
        this.locationSource = source;
        this.locationCheckedAt = Instant.now();
    }

    public String getCountry(){return country;} public void setCountry(String v){country=v;}
    public String getCustomerType(){return customerType;} public void setCustomerType(String v){customerType=v;}
    public String getContactName(){return contactName;} public void setContactName(String v){contactName=v;}
    public String getContactTitle(){return contactTitle;} public void setContactTitle(String v){contactTitle=v;}
    public String getEmail(){return email;} public void setEmail(String v){email=v;}
    public String getEmailStatus(){return emailStatus;} public void setEmailStatus(String v){emailStatus=v;}
    public String getLinkedinUrl(){return linkedinUrl;} public void setLinkedinUrl(String v){linkedinUrl=v;}
    public String getApolloPersonId(){return apolloPersonId;} public void setApolloPersonId(String v){apolloPersonId=v;}
    public String getSourceType(){return sourceType;} public void setSourceType(String v){sourceType=v;}
    public String getSourceUrl(){return sourceUrl;} public void setSourceUrl(String v){sourceUrl=v;}
    public String getEvidence(){return evidence;} public void setEvidence(String v){evidence=v;}
    public int getScore(){return score;} public void setScore(int v){score=v;}
    public ProspectStatus getStatus(){return status;} public void setStatus(ProspectStatus v){status=v;}
    public Instant getLastContactedAt(){return lastContactedAt;} public void setLastContactedAt(Instant v){lastContactedAt=v;}
    public Instant getRepliedAt(){return repliedAt;} public void setRepliedAt(Instant v){repliedAt=v;}
    public String getCreatedBy(){return createdBy;} public void setCreatedBy(String v){createdBy=v;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
