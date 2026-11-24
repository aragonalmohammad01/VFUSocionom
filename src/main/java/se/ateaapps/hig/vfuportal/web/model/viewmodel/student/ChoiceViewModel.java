package se.ateaapps.hig.vfuportal.web.model.viewmodel.student;

import jakarta.validation.constraints.Size;
import se.ateaapps.hig.vfuportal.web.model.Unit;

import java.util.List;

public class ChoiceViewModel {
    private String email;
    private String region;
    private List<Unit> unitChoices;
    private String role;
    private String name;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public List<Unit> getUnitChoices() {
        return unitChoices;
    }

    public void setUnitChoices(List<Unit> unitChoices) {
        this.unitChoices = unitChoices;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
