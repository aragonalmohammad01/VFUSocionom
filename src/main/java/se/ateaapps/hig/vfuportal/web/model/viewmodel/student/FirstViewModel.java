package se.ateaapps.hig.vfuportal.web.model.viewmodel.student;

import jakarta.validation.constraints.NotNull;

import java.util.List;

public class FirstViewModel {
    @NotNull
    private String name;
    @NotNull
    private String email;
    private int yearOfBirth;
    @NotNull
    private String htmlContent;
    @NotNull
    private List<String> allRegions;
    private String role;

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public int getYearOfBirth() {
        return yearOfBirth;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setYearOfBirth(int yearOfBirth) {
        this.yearOfBirth = yearOfBirth;
    }

    public String getHtmlContent() {
        return htmlContent;
    }

    public void setHtmlContent(String htmlContent) {
        this.htmlContent = htmlContent;
    }

    public List<String> getAllRegions() {
        return allRegions;
    }

    public void setAllRegions(List<String> allRegions) {
        this.allRegions = allRegions;
    }

    public String getRole() {
        return role;
    }
    public void setRole(String role) {
        this.role = role;
    }
}
