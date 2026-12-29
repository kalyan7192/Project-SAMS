package com.sams.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class SubjectForm {

    private String id;

    @NotBlank(message = "Subject code is required")
    @Size(max = 20)
    private String code;

    @NotBlank(message = "Subject name is required")
    @Size(max = 120)
    private String name;

    @NotBlank(message = "Department is required")
    @Size(max = 80)
    private String department;

    @Min(1)
    @Max(12)
    private int semester = 1;

    @Min(1)
    @Max(10)
    private int credits = 3;

    @Size(max = 400)
    private String description;

    private String teacherId;
    private List<String> classIds = new ArrayList<>();
    private boolean active = true;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public int getCredits() { return credits; }
    public void setCredits(int credits) { this.credits = credits; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTeacherId() { return teacherId; }
    public void setTeacherId(String teacherId) { this.teacherId = teacherId; }
    public List<String> getClassIds() { return classIds; }
    public void setClassIds(List<String> classIds) {
        this.classIds = classIds != null ? classIds : new ArrayList<>();
    }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
