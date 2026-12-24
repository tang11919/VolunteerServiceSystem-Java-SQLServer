package com.volunteer.model;

/** 志愿者信息。 */
public class Volunteer {
    private int volunteerId;
    private String volunteerNo;
    private String name;
    private String phone;
    private String specialty;

    public Volunteer() {
    }

    public Volunteer(int volunteerId, String volunteerNo, String name, String phone, String specialty) {
        this.volunteerId = volunteerId;
        this.volunteerNo = volunteerNo;
        this.name = name;
        this.phone = phone;
        this.specialty = specialty;
    }

    public int getVolunteerId() {
        return volunteerId;
    }

    public void setVolunteerId(int volunteerId) {
        this.volunteerId = volunteerId;
    }

    public String getVolunteerNo() {
        return volunteerNo;
    }

    public void setVolunteerNo(String volunteerNo) {
        this.volunteerNo = volunteerNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    @Override
    public String toString() {
        return volunteerNo + " - " + name;
    }
}
