package com.civicpulse.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "services")
public class CitizenService {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 120)
    private String name;
    @Column(nullable = false, length = 60)
    private String category;
    @Column(nullable = false, length = 500)
    private String description;
    @Column(nullable = false, length = 60)
    private String turnaround;
    @Column(nullable = false, length = 30)
    private String icon;
    @Column(nullable = false)
    private boolean active = true;
    protected CitizenService() {}
    public CitizenService(String name, String category, String description, String turnaround, String icon) {
        this.name = name; this.category = category; this.description = description; this.turnaround = turnaround; this.icon = icon;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getTurnaround() { return turnaround; }
    public String getIcon() { return icon; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
