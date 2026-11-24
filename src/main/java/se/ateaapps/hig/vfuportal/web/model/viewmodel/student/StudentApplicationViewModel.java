package se.ateaapps.hig.vfuportal.web.model.viewmodel.student;

import jakarta.validation.constraints.Size;

public class StudentApplicationViewModel {
    private String phoneNumber;
    private String email;
    @Size(max=10_000, message = "Personligt brev max längd 10 000 tecken")
    @Size(min=1, message = "Måste skriva personligt brev")
    private String letterContent;
    private int yearOfBirth;
    private String region;
    private boolean acceptDataProcessing;

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getLetterContent() {
        return letterContent;
    }

    public void setLetterContent(String letterContent) {
        this.letterContent = letterContent;
    }

    public int getYearOfBirth() {
        return yearOfBirth;
    }

    public void setYearOfBirth(int yearOfBirth) {
        this.yearOfBirth = yearOfBirth;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public boolean isAcceptDataProcessing() {
        return acceptDataProcessing;
    }

    public void setAcceptDataProcessing(boolean acceptDataProcessing) {
        this.acceptDataProcessing = acceptDataProcessing;
    }
}
