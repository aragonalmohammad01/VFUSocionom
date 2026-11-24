package se.ateaapps.hig.vfuportal.web.model.viewmodel.student;

import java.util.List;

public class StudentUnitFormViewModel {

    private String email;
    private List<Integer> choices;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<Integer> getChoices() {
        return choices;
    }

    public void setChoices(List<Integer> choices) {
        this.choices = choices;
    }
}
