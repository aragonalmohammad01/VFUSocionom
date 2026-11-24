package se.ateaapps.hig.vfuportal.web.model.viewmodel.student;

import java.util.Arrays;
import java.util.List;

public class StatusViewModel {
    private String unitName;
    private String unitMunicipality;
    private boolean isMatched;
    private List<Supervisor> supervisors;
    private boolean isAssignedSupervisor;
    private String email;
    private String name;
    private String role;
    private int yearOfBirth;
    private String phoneNumber;
    private String region;
    private List<Choice> choices;
    private String matchInfo;

    private final List<String> PRIORITY_NAMES =
            Arrays.asList("Förstahandsval",
                    "Andrahandsval",
                    "Tredjehandsval",
                    "Fjärdehandsval",
                    "Femtehandsval");

    public boolean isAssignedSupervisor() {
        return isAssignedSupervisor;
    }

    public void setAssignedSupervisor(boolean assignedSupervisor) {
        isAssignedSupervisor = assignedSupervisor;
    }

    public String getUnitName() {
        return unitName;
    }

    public void setUnitName(String unitName) {
        this.unitName = unitName;
    }

    public String getUnitMunicipality() {
        return unitMunicipality;
    }

    public void setUnitMunicipality(String unitMunicipality) {
        this.unitMunicipality = unitMunicipality;
    }

    public boolean isMatched() {
        return isMatched;
    }

    public void setMatched(boolean matched) {
        isMatched = matched;
    }

    public List<Supervisor> getSupervisors() {
        return supervisors;
    }

    public void setSupervisors(List<Supervisor> supervisors) {
        this.supervisors = supervisors;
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

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public int getYearOfBirth() {
        return yearOfBirth;
    }

    public void setYearOfBirth(int yearOfBirth) {
        this.yearOfBirth = yearOfBirth;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getMatchInfo() {
        return matchInfo;
    }

    public void setMatchInfo(String matchInfo) {
        this.matchInfo = matchInfo;
    }

    public void setChoices(List<String> choices) {
        List<Choice> result = new java.util.ArrayList<>();
        for (int i = 0; i < choices.size(); i++) {
            Choice choice = new Choice();
            if (i >= PRIORITY_NAMES.size()) {
                choice.setPriorityName("Val " + (i + 1));
            } else {
                choice.setPriorityName(PRIORITY_NAMES.get(i));
            }
            choice.setName(choices.get(i));
            result.add(choice);
        }
        this.choices = result;
    }

    public List<Choice> getChoices() {
        return choices;
    }


    public static class Supervisor {
        private String name;
        private String email;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }
    }

    public static class Choice {
        private String priorityName;
        private String name;

        public String getPriorityName() {
            return priorityName;
        }

        public void setPriorityName(String priorityName) {
            this.priorityName = priorityName;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

}


