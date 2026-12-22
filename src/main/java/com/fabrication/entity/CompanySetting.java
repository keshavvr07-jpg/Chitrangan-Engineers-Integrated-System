package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "company_settings")
public class CompanySetting {
    @Id @Column(name = "setting_key", length = 100) private String key;
    @Column(name = "setting_value", length = 4000) private String value;
    public CompanySetting() {}
    public CompanySetting(String key, String value) { this.key = key; this.value = value; }
    public String getKey() { return key; } public String getValue() { return value; } public void setValue(String v) { value = v; }
}
