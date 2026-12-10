package com.civicpulse.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "administrators")
public class Administrator {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String username;
    @Column(nullable = false, length = 120)
    private String displayName;
    @Column(nullable = false, length = 30)
    private String role = "SUPER_ADMIN";
    @Column(nullable = false)
    private boolean active = true;
    public Administrator() {}
    public Administrator(String username, String displayName, String role) { this.username = username; this.displayName = displayName; this.role = role; }
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getRole() { return role; }
    public boolean isActive() { return active; }
}
