package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "contact_messages")
public class ContactMessage extends BaseEntity {
    @Column(nullable = false, length = 100) private String name;
    @Column(nullable = false, length = 150) private String email;
    @Column(length = 25) private String phone;
    @Column(nullable = false, length = 3000) private String message;
    @Column(nullable = false) private boolean seen;

    public String getName() { return name; } public void setName(String v) { name = v; }
    public String getEmail() { return email; } public void setEmail(String v) { email = v; }
    public String getPhone() { return phone; } public void setPhone(String v) { phone = v; }
    public String getMessage() { return message; } public void setMessage(String v) { message = v; }
    public boolean isSeen() { return seen; } public void setSeen(boolean v) { seen = v; }
}
