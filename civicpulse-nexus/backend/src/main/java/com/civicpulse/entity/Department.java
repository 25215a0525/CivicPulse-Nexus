package com.civicpulse.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "departments")
public class Department {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String name;
    @Column(length = 100)
    private String officerName;
    protected Department() {}
    public Department(String name, String officerName) { this.name = name; this.officerName = officerName; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getOfficerName() { return officerName; }
    public void setOfficerName(String value) { officerName = value; }
}
