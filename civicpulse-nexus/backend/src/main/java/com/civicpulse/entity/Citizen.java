package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "citizens", uniqueConstraints = {
    @UniqueConstraint(name = "uk_citizen_email", columnNames = "email"),
    @UniqueConstraint(name = "uk_citizen_phone", columnNames = "phone_number")
})
public class Citizen {
    @Id
    @Column(name = "citizen_id", length = 32)
    private String id;
    @Column(nullable = false, length = 120)
    private String fullName;
    private LocalDate dateOfBirth;
    @Column(length = 30)
    private String gender;
    @Column(nullable = false, length = 20)
    private String phoneNumber;
    @Column(nullable = false, length = 160)
    private String email;
    @Column(nullable = false, length = 400)
    private String address;
    @Column(nullable = false)
    private Integer wardNumber;
    @Column(nullable = false)
    private boolean sample = false;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected Citizen() {}
    public Citizen(String id, String fullName, LocalDate dateOfBirth, String gender, String phoneNumber, String email, String address, Integer wardNumber, boolean sample) {
        this.id = id; this.fullName = fullName; this.dateOfBirth = dateOfBirth; this.gender = gender;
        this.phoneNumber = phoneNumber; this.email = email; this.address = address; this.wardNumber = wardNumber; this.sample = sample;
    }
    public String getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String value) { fullName = value; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate value) { dateOfBirth = value; }
    public String getGender() { return gender; }
    public void setGender(String value) { gender = value; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String value) { phoneNumber = value; }
    public String getEmail() { return email; }
    public void setEmail(String value) { email = value; }
    public String getAddress() { return address; }
    public void setAddress(String value) { address = value; }
    public Integer getWardNumber() { return wardNumber; }
    public void setWardNumber(Integer value) { wardNumber = value; }
    public boolean isSample() { return sample; }
    public void setSample(boolean value) { sample = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    @PrePersist
    void setCreatedAt() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}
