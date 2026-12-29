package com.sams.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class TeacherForm {

    private String id;

    @NotBlank(message = "Employee ID is required")
    @Size(max = 30)
    private String employeeId;

    @NotBlank(message = "First name is required")
    @Size(max = 60)
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 60)
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    private String email;

    @Size(max = 20)
    private String phone;

    @NotBlank(message = "Department is required")
    @Size(max = 80)
    private String department;

    @Size(max = 80)
    private String designation;

    private List<String> assignedClassIds = new ArrayList<>();
    private List<String> assignedSubjectIds = new ArrayList<>();
    private String username;
    private String password;
    private boolean active = true;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEmployeeId() { return employeeId; }
    public void setEmployeeId(String employeeId) { this.employeeId = employeeId; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }
    public List<String> getAssignedClassIds() { return assignedClassIds; }
    public void setAssignedClassIds(List<String> assignedClassIds) {
        this.assignedClassIds = assignedClassIds != null ? assignedClassIds : new ArrayList<>();
    }
    public List<String> getAssignedSubjectIds() { return assignedSubjectIds; }
    public void setAssignedSubjectIds(List<String> assignedSubjectIds) {
        this.assignedSubjectIds = assignedSubjectIds != null ? assignedSubjectIds : new ArrayList<>();
    }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
