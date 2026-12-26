package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.springframework.http.HttpStatus.*;

@Service
public class MatchingService {
    private final MatchingRepository repository;
    private final PortalMail mail;
    private final UnitService units;

    MatchingService(MatchingRepository repository, PortalMail mail, UnitService units) {
        this.repository = repository;
        this.mail = mail;
        this.units = units;
    }

    @Transactional(readOnly = true)
    public Overview overview() {
        return new Overview(repository.statistics(), repository.placements(),
                repository.manualCandidates(), repository.openPlaces(), units.all(), proposal());
    }

    @Transactional(readOnly = true)
    public Proposal proposal() {
        var candidates = repository.candidates();
        var preferences = new HashMap<String, List<Preference>>();
        for (var preference : repository.preferences()) {
            preferences.computeIfAbsent(preference.email(), key -> new ArrayList<>()).add(preference);
        }
        var places = repository.openPlaces();
        var byUnit = new HashMap<Long, List<OpenPlace>>();
        for (var place : places) byUnit.computeIfAbsent(place.unitId(), key -> new ArrayList<>()).add(place);
        var owners = new HashMap<Long, Candidate>();
        for (var candidate : candidates) assign(candidate, new HashSet<>(), preferences, byUnit, owners);
        var matches = new ArrayList<Match>();
        for (var place : places) {
            var student = owners.get(place.id());
            if (student == null) continue;
            int priority = preferences.getOrDefault(student.email(), List.of()).stream()
                    .filter(choice -> choice.unitId() == place.unitId()).findFirst().orElseThrow().priority();
            matches.add(new Match(student.email(), student.fullName(), place.id(), place.unitName(),
                    place.municipality(), place.supervisors(), priority));
        }
        matches.sort(Comparator.comparing(Match::email));
        return new Proposal(matches, candidates.size() - matches.size());
    }

    private boolean assign(Candidate student, Set<Long> visited,
                           Map<String, List<Preference>> preferences,
                           Map<Long, List<OpenPlace>> placesByUnit, Map<Long, Candidate> owners) {
        for (var preference : preferences.getOrDefault(student.email(), List.of())) {
            for (var place : placesByUnit.getOrDefault(preference.unitId(), List.of())) {
                if (!visited.add(place.id())) continue;
                var previous = owners.get(place.id());
                if (previous == null || assign(previous, visited, preferences, placesByUnit, owners)) {
                    owners.put(place.id(), student);
                    return true;
                }
            }
        }
        return false;
    }

    @Transactional
    public void confirm(List<Selection> selections) {
        var current = proposal().matches().stream().map(match -> new Selection(match.email(), match.placeId())).toList();
        if (selections == null || !new HashSet<>(selections).equals(new HashSet<>(current))
                || selections.size() != current.size()) {
            throw new ResponseStatusException(CONFLICT, "Underlaget har ändrats. Granska matchningen igen.");
        }
        try {
            for (var selection : selections) repository.assign(selection.email(), selection.placeId());
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "En student eller plats hann ändras. Granska matchningen igen.");
        }
    }

    @Transactional
    public void manual(Selection selection) {
        if (selection == null || selection.email() == null
                || !repository.canManuallyAssign(selection.email(), selection.placeId())) {
            throw new ResponseStatusException(CONFLICT, "Studenten eller platsen kan inte matchas.");
        }
        try {
            repository.assign(selection.email(), selection.placeId());
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Studenten eller platsen hann ändras.");
        }
    }

    @Transactional
    public void remove(String email) {
        if (!repository.remove(email)) throw new ResponseStatusException(NOT_FOUND, "Placeringen finns inte.");
    }

    @Transactional
    public NoticeResult sendNotices() {
        int sent = 0;
        int simulated = 0;
        for (var notice : repository.pendingNotifications()) {
            if (mail.matched(notice.fullName(), notice.email(), notice.unitName())) sent++;
            else simulated++;
            repository.publish(notice.applicationId());
        }
        return new NoticeResult(sent, simulated);
    }

    public record Candidate(String email, String fullName, OffsetDateTime submittedAt,
                            long regionId, String region) {}
    public record Preference(String email, long unitId, int priority) {}
    public record OpenPlace(long id, long unitId, String unitName, String municipality,
                            String regions, String supervisors) {}
    public record Placement(String email, String fullName, long placeId, String unitName,
                            String municipality, String supervisors, boolean published) {}
    public record RegionStatistics(String region, int students, int places) {}
    public record Statistics(int students, int registered, int placed, int places,
                             int emptyPlaces, List<RegionStatistics> regions) {}
    public record Notification(String email, String fullName, String unitName, long applicationId) {}
    public record Match(String email, String fullName, long placeId, String unitName,
                        String municipality, String supervisors, int priority) {}
    public record Selection(String email, long placeId) {}
    public record Proposal(List<Match> matches, int unmatched) {}
    public record Overview(Statistics statistics, List<Placement> placements,
                           List<Candidate> unmatchedStudents, List<OpenPlace> openPlaces,
                           List<UnitService.Unit> units, Proposal proposal) {}
    public record NoticeResult(int sent, int simulated) {}
}
