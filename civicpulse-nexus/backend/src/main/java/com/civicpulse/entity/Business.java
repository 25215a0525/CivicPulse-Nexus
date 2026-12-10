package com.civicpulse.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "businesses")
public class Business {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "citizen_id")
    private Citizen owner;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(length = 400)
    private String address;
    private Integer ward;
    public Business() {}
    public Business(Citizen owner, String name, String address, Integer ward) { this.owner = owner; this.name = name; this.address = address; this.ward = ward; }
    public Long getId() { return id; }
    public Citizen getOwner() { return owner; }
    public String getName() { return name; } public void setName(String name) { this.name = name; }
    public String getAddress() { return address; } public void setAddress(String address) { this.address = address; }
    public Integer getWard() { return ward; } public void setWard(Integer ward) { this.ward = ward; }
}
