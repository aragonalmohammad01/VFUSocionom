package se.ateaapps.hig.vfuportal.web.model;

public class StudentData {
    private String email;
    private String name;
    private String dob;
    private String phoneNumber;
    private String hashedPassword;

    public StudentData(String email, String name, String dob, String phoneNumber) {
        setEmail(email);
        setName(name);
        setDob(dob);
        setPhoneNumber(phoneNumber);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDob() {
        return dob;
    }

    public void setDob(String dob) {
        this.dob = dob;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getHashedPassword() {
        return hashedPassword;
    }

    public void setHashedPassword(String hashedPassword) {
        this.hashedPassword = hashedPassword;
    }
}
