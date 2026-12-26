package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
public class RegionService {
    private final RegionRepository repository;

    RegionService(RegionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Region> regions() {
        return repository.regions();
    }

    @Transactional
    public void addRegion(String name) {
        try {
            repository.addRegion(name.strip());
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Studieorten finns redan.");
        }
    }

    @Transactional
    public void addMunicipality(long regionId, String name) {
        lockRegion(regionId);
        String normalized = name.strip();
        long municipalityId;
        try {
            municipalityId = repository.municipalityId(normalized)
                    .orElseGet(() -> repository.addMunicipality(normalized));
            if (repository.linked(regionId, municipalityId)) {
                throw new ResponseStatusException(CONFLICT, "Kommunen finns redan på studieorten.");
            }
            repository.link(regionId, municipalityId);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Kommunen finns redan eller kan inte läggas till.");
        }
    }

    @Transactional
    public void deleteRegion(long regionId) {
        lockRegion(regionId);
        var municipalities = repository.municipalityIds(regionId);
        if (repository.hasApplications(regionId) || municipalities.stream().anyMatch(repository::hasUnits)) {
            throw new ResponseStatusException(CONFLICT,
                    "Studieorten används av en ansökan eller en verksamhet och kan inte tas bort.");
        }
        try {
            repository.unlinkRegion(regionId);
            repository.deleteRegion(regionId);
            municipalities.forEach(repository::deleteMunicipalityIfUnlinked);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Studieorten används och kan inte tas bort.");
        }
    }

    @Transactional
    public void deleteMunicipality(long regionId, long municipalityId) {
        lockRegion(regionId);
        if (!repository.linked(regionId, municipalityId)) throw new ResponseStatusException(NOT_FOUND);
        if (repository.hasUnits(municipalityId)) {
            throw new ResponseStatusException(CONFLICT, "Kommunen används av en verksamhet och kan inte tas bort.");
        }
        try {
            repository.unlink(regionId, municipalityId);
            repository.deleteMunicipalityIfUnlinked(municipalityId);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(CONFLICT, "Kommunen används och kan inte tas bort.");
        }
    }

    private void lockRegion(long id) {
        if (repository.lockRegion(id).isEmpty()) throw new ResponseStatusException(NOT_FOUND, "Studieorten finns inte.");
    }

    public record Municipality(long id, String name) {}
    public record Region(long id, String name, List<Municipality> municipalities) {}
}
