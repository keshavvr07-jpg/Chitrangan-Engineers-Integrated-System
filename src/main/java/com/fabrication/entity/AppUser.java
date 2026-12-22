package com.fabrication.entity;

import jakarta.persistence.*;

@Entity @Table(name = "users")
public class AppUser extends BaseEntity {
    @Column(nullable = false, length = 100) private String fullName;
    @Column(nullable = false, unique = true, length = 150) private String email;
    @Column(nullable = false, length = 25) private String phone;
    @Column(length = 150) private String companyName;
    @Column(length = 500) private String address;
    @Column(nullable = false, length = 100) private String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Role role = Role.CUSTOMER;
    @Column(nullable = false) private boolean enabled = true;

    @Column(length = 180) private String profilePhotoName;
    @Column(length = 80) private String department;
    @Column(length = 80) private String designation;
    @Column(length = 150) private String specialization;
    @Column(length = 30) private String gstNumber;
    @Column(length = 100) private String contactPerson;

    public String getFullName() { return fullName; } public void setFullName(String v) { fullName = v; }
    public String getEmail() { return email; } public void setEmail(String v) { email = v; }
    public String getPhone() { return phone; } public void setPhone(String v) { phone = v; }
    public String getCompanyName() { return companyName; } public void setCompanyName(String v) { companyName = v; }
    public String getAddress() { return address; } public void setAddress(String v) { address = v; }
    public String getPasswordHash() { return passwordHash; } public void setPasswordHash(String v) { passwordHash = v; }
    public Role getRole() { return role; } public void setRole(Role v) { role = v; }
    public boolean isEnabled() { return enabled; } public void setEnabled(boolean v) { enabled = v; }

    public String getProfilePhotoName() { return profilePhotoName; } public void setProfilePhotoName(String v) { profilePhotoName = v; }
    public String getDepartment() { return department; } public void setDepartment(String v) { department = v; }
    public String getDesignation() { return designation; } public void setDesignation(String v) { designation = v; }
    public String getSpecialization() { return specialization; } public void setSpecialization(String v) { specialization = v; }
    public String getGstNumber() { return gstNumber; } public void setGstNumber(String v) { gstNumber = v; }
    public String getContactPerson() { return contactPerson; } public void setContactPerson(String v) { contactPerson = v; }
}
