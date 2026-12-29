package com.sams.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class ClassRoomForm {

    private String id;

    @NotBlank(message = "Class name is required")
    @Size(max = 80)
    private String name;

    @NotBlank(message = "Section is required")
    @Size(max = 20)
    private String section;

    @NotBlank(message = "Department is required")
    @Size(max = 80)
    private String department;

    @Min(1)
    @Max(12)
    private int semester = 1;

    @NotBlank(message = "Academic year is required (e.g., 2026-27)")
    @Size(max = 20)
    private String academicYear;

    private String classTeacherId;
    private List<String> subjectIds = new ArrayList<>();

    @Min(1)
    @Max(500)
    private int capacity = 60;

    private boolean active = true;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public int getSemester() { return semester; }
    public void setSemester(int semester) { this.semester = semester; }
    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }
    public String getClassTeacherId() { return classTeacherId; }
    public void setClassTeacherId(String classTeacherId) { this.classTeacherId = classTeacherId; }
    public List<String> getSubjectIds() { return subjectIds; }
    public void setSubjectIds(List<String> subjectIds) {
        this.subjectIds = subjectIds != null ? subjectIds : new ArrayList<>();
    }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
