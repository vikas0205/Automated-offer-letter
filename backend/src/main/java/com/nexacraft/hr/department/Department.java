package com.nexacraft.hr.department;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "departments")
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, unique = true, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "theme_color", nullable = false, length = 32)
    private String themeColor = "blue";

    @Column(name = "default_work_mode", length = 80)
    private String defaultWorkMode;

    @Column(name = "default_working_days", length = 100)
    private String defaultWorkingDays;

    @Column(name = "default_working_hours", length = 100)
    private String defaultWorkingHours;

    @Column(name = "default_notice_period_days")
    private Integer defaultNoticePeriodDays = 15;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    public void preUpdate() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getThemeColor() { return themeColor; }
    public void setThemeColor(String themeColor) { this.themeColor = themeColor; }
    public String getDefaultWorkMode() { return defaultWorkMode; }
    public void setDefaultWorkMode(String defaultWorkMode) { this.defaultWorkMode = defaultWorkMode; }
    public String getDefaultWorkingDays() { return defaultWorkingDays; }
    public void setDefaultWorkingDays(String defaultWorkingDays) { this.defaultWorkingDays = defaultWorkingDays; }
    public String getDefaultWorkingHours() { return defaultWorkingHours; }
    public void setDefaultWorkingHours(String defaultWorkingHours) { this.defaultWorkingHours = defaultWorkingHours; }
    public Integer getDefaultNoticePeriodDays() { return defaultNoticePeriodDays; }
    public void setDefaultNoticePeriodDays(Integer defaultNoticePeriodDays) { this.defaultNoticePeriodDays = defaultNoticePeriodDays; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
