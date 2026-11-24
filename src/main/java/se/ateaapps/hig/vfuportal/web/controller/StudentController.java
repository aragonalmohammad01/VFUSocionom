package se.ateaapps.hig.vfuportal.web.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import se.ateaapps.hig.vfuportal.web.annotations.IsStudent;
import se.ateaapps.hig.vfuportal.web.database.Database;
import se.ateaapps.hig.vfuportal.web.database.DatabaseException;
import se.ateaapps.hig.vfuportal.web.model.*;
import se.ateaapps.hig.vfuportal.web.model.viewmodel.student.*;

import java.util.*;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@IsStudent
@Controller()
@RequestMapping("student")
public class StudentController {
    private final HttpSession session;
    private final Database database;

    @Autowired
    public StudentController(HttpSession session, Database database) {
        this.session = session;
        this.database = database;
    }

    @GetMapping()
    public String serveStudentHomePage(@RequestParam String email) throws DatabaseException {
        StudentData studentData = getValidStudentData(email);
        Student student = getStudent(studentData);

        return switch (Student.calculateState(student)) {
            case Student.State.NEW -> "redirect:/student/register?email=" + email;
            case Student.State.CHOOSE_VFU -> "redirect:/student/unit-choice?email=" + email;
            case Student.State.STATUS -> "redirect:/student/status?email=" + email;
        };
    }

    @PostMapping("/register")
    public String applyForm(@ModelAttribute StudentApplicationViewModel studentApplication) throws DatabaseException {
        if (!studentApplication.isAcceptDataProcessing()) {
            throw new IllegalArgumentException("Must accept data processing");
        }
        Student student = database.getSelector().getStudent(studentApplication.getEmail());

        if (Student.calculateState(student) != Student.State.NEW) {
            throw new IllegalStateException("Can't apply if you have already applied");
        }

        List<String> regions = database.getSelector().getAllRegionNames();
        if (!regions.contains(studentApplication.getRegion())) {
            throw new IllegalArgumentException("Region does not exist in database");
        }

        if (student != null && student.hasChosenVfu()) {
            throw new IllegalStateException("Can't choose if you have already chosen");
        }
        StudentData studentData = database.getSelector().getStudentData(studentApplication.getEmail());

        if (!studentData.getPhoneNumber().equals(studentApplication.getPhoneNumber())) {
            database.getInserter().updatePhoneNumberStudent(studentApplication.getPhoneNumber(), studentApplication.getEmail());
        }

        database.getInserter().addStudentFirstPage(studentApplication.getEmail(),
                new Region(studentApplication.getRegion()), studentApplication.getLetterContent());

        return "redirect:/student?email=" + studentApplication.getEmail();
    }

    @GetMapping("/register")
    public String serveStudentFirstPage(Model model, @RequestParam String email) throws DatabaseException {
        StudentData studentData = getValidStudentData(email);
        Student student = getStudent(studentData);

        if (Student.calculateState(student) != Student.State.NEW) {
            return "redirect:/student?email=" + email;
        }

        StudentApplicationViewModel studentApplication = new StudentApplicationViewModel();
        studentApplication.setEmail(email);
        studentApplication.setLetterContent("");
        studentApplication.setPhoneNumber(studentData.getPhoneNumber());
        studentApplication.setRegion("");
        studentApplication.setYearOfBirth(Integer.parseInt(studentData.getDob()));
        studentApplication.setAcceptDataProcessing(false);

        FirstViewModel viewModel = new FirstViewModel();
        viewModel.setEmail(email);
        viewModel.setYearOfBirth(Integer.parseInt(studentData.getDob()));
        viewModel.setHtmlContent(database.getSelector().getStudentFirstPageHtml());
        viewModel.setAllRegions(database.getSelector().getAllRegionNames());
        viewModel.setName(studentData.getName());
        viewModel.setRole("Student");

        model.addAttribute("studentApplication", studentApplication);
        model.addAttribute("viewModel", viewModel);
        // "logged_in/student/choice/choice" http://localhost:8080/student/student/register

        return "logged_in/student/register/register";
    }

    @PostMapping("/unit-choice")
    public String handleApplyChoice(@ModelAttribute StudentUnitFormViewModel unitForm) throws DatabaseException {
        int maxNumberOfChoices = 5;
        assertRequiredChoices(unitForm.getChoices());
        assertUniqueUnitChoices(unitForm.getChoices());
        assertValidUnitChoices(unitForm.getChoices());

        Student student = database.getSelector().getStudent(unitForm.getEmail());

        if (Student.calculateState(student) != Student.State.CHOOSE_VFU) {
            throw new IllegalStateException("Can't apply if you have already applied");
        }

        database.getInserter().setStudentChoices(student.getEmail(), unitForm
                .getChoices()
                .stream()
                .limit(maxNumberOfChoices)
                .collect(Collectors.toList()));

        return "redirect:/student?email=" + unitForm.getEmail();
    }

    @GetMapping("/unit-choice")
    public String serveStudentChoicePage(Model model, @RequestParam String email) throws DatabaseException {
        StudentData studentData = getValidStudentData(email);
        Student student = getStudent(studentData);

        if (Student.calculateState(student) != Student.State.CHOOSE_VFU) {
            return "redirect:/student?email=" + email;
        }

        List<Unit> allUnitsForRegion = database.getSelector().getAllUnitFromRegionForStudentChoice(student.getRegion().getName());
        List<Unit> allUnitsWithPlacesForRegion = new ArrayList<>();

        for (Unit unit : allUnitsForRegion) {
            if (database.getSelector().getnumberOfUnreservedPlacesInUnit(unit.getId()) > 0) {
                allUnitsWithPlacesForRegion.add(unit);
            }
        }

        StudentUnitFormViewModel unitForm = new StudentUnitFormViewModel();
        unitForm.setEmail(email);
        unitForm.setChoices(student.getChoices()
                .stream()
                .map(Unit::getId)
                .collect(Collectors.toList()));

        ChoiceViewModel viewModel = new ChoiceViewModel();
        viewModel.setEmail(email);
        viewModel.setUnitChoices(allUnitsWithPlacesForRegion);
        viewModel.setRegion(student.getRegion().getName());
        viewModel.setName(studentData.getName());
        viewModel.setRole("Student");

        model.addAttribute("viewModel", viewModel);
        model.addAttribute("unitForm", unitForm);

        return "logged_in/student/choice/choice";
    }

    @PostMapping("/update-letter")
    public String updateLetter(@ModelAttribute LetterViewModel letter) throws DatabaseException {
        StudentData studentData = getValidStudentData(letter.getEmail());
        Student student = getStudent(studentData);

        if (Student.calculateState(student) != Student.State.STATUS) {
            throw new IllegalStateException("Can't update letter if you haven't done registration");
        }

        database.getInserter().updatebrev(letter.getEmail(), letter.getContent());
        return "redirect:/student?email=" + letter.getEmail();
    }

    @PostMapping("/delete-and-start-again")
    public String deleteAndStartAgain(@ModelAttribute LetterViewModel letter) throws DatabaseException {
        StudentData studentData = getValidStudentData(letter.getEmail());
        Student student = getStudent(studentData);

        if (Student.calculateState(student) != Student.State.STATUS) {
            throw new IllegalStateException("Can't delete and start again if you haven't done registration");
        }

        database.getDeleter().deleteStudentContent(letter.getEmail());
        return "redirect:/student?email=" + letter.getEmail();
    }

    @GetMapping("/status")
    public String serveStudentStatusPage(Model model, @RequestParam String email) throws DatabaseException {
        StudentData studentData = getValidStudentData(email);
        Student student = getStudent(studentData);

        if (Student.calculateState(student) != Student.State.STATUS) {
            return "redirect:/student?email=" + email;
        }

        Place place = database.getSelector().getPlaceViaStudent(studentData.getEmail());

        StatusViewModel viewModel = new StatusViewModel();
        viewModel.setMatchInfo(database.getSelector().getStudentStatusPageHtml());
        viewModel.setEmail(studentData.getEmail());
        viewModel.setYearOfBirth(Integer.parseInt(studentData.getDob()));
        viewModel.setPhoneNumber(studentData.getPhoneNumber());
        viewModel.setRegion(student.getRegion().getName());
        viewModel.setName(studentData.getName());
        viewModel.setRole("Student");

        viewModel.setChoices(student.getChoices()
                .stream()
                .map(Unit::getName)
                .collect(Collectors.toList()));

        viewModel.setMatched(place != null);
        viewModel.setUnitName(place != null ? place.getUnit().getName() : null);
        viewModel.setUnitMunicipality(place != null ? place.getUnit().getMunicipality().getName() : null);
        viewModel.setAssignedSupervisor(place != null && (place.getHandledare() != null || !place.getHandledare().isEmpty()));
        viewModel.setSupervisors(place != null && place.getHandledare() != null ? place.getHandledare()
                .stream()
                .map(handledare -> {
            StatusViewModel.Supervisor supervisor = new StatusViewModel.Supervisor();
            supervisor.setName(handledare.getName());
            supervisor.setEmail(handledare.getEmail());
            return supervisor;
        }).collect(Collectors.toList()) : Collections.emptyList());

        model.addAttribute("viewModel", viewModel);

        LetterViewModel letter = new LetterViewModel();
        letter.setEmail(studentData.getEmail());
        letter.setContent(student.getPersonalLetter());
        model.addAttribute("letter", letter);

        return "logged_in/student/status/status";
    }

    /*
    @PostMapping("confirm-letter")
    public ModelAndView confirmLetter() {
        //TODO Assert that state allows this method
        return new ModelAndView("forward:/student");
    }
    */

    //Todo: Create a Spring Security for Secured("ROLE_STUDENT")

    private Student getStudent(StudentData studentData) throws DatabaseException {
        return database.getSelector().getStudent(studentData.getEmail());
    }

    private StudentData getValidStudentData(String studentEmail) throws DatabaseException,ResponseStatusException {
        return Optional.ofNullable(database.getSelector().getStudentData(studentEmail))
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Saknar student med denna email"));
    }

    private void assertRequiredChoices(List<Integer> choices) throws IllegalArgumentException { //Must be five or can be less/more?
        int numberOfChoices = 5; //Change depending on desired required amount of Unit choices
        if (choices.size() != numberOfChoices) {
            throw new IllegalArgumentException("Must choose " + numberOfChoices + " units, found " + choices.size() + " choices instead");
        }
    }
    private void assertUniqueUnitChoices(List<Integer> choices) throws IllegalArgumentException {
        if (choices.size() != new HashSet<>(choices).size()) {
            throw new IllegalArgumentException("Must choose unique units");
        }
    }
    private void assertValidUnitChoices(List<Integer> choices) {
        for (Object unit : choices) { //For-loop that checks if each unit is of type Integer
            assert unit instanceof Integer : new IllegalArgumentException("Found an invalid element" + unit);
        }
    }
}
