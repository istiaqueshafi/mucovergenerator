package com.mu.covergenerator;

public class Teacher {
    private String name;
    private String designation;
    private String department;
    private String defaultCourseTitle;
    private String defaultCourseCode;

    public Teacher(String name, String designation, String department, String defaultCourseTitle, String defaultCourseCode) {
        this.name = name;
        this.designation = designation;
        this.department = department;
        this.defaultCourseTitle = defaultCourseTitle;
        this.defaultCourseCode = defaultCourseCode;
    }

    public String getName() { return name; }
    public String getDesignation() { return designation; }
    public String getDepartment() { return department; }
    public String getDefaultCourseTitle() { return defaultCourseTitle; }
    public String getDefaultCourseCode() { return defaultCourseCode; }

    @Override
    public String toString() {
        return name + " (" + designation + ")\n" + defaultCourseCode;
    }
}