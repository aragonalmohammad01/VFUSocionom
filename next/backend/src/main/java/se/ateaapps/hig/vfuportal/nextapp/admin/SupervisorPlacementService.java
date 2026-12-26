package se.ateaapps.hig.vfuportal.nextapp.admin;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SupervisorPlacementService {
    private final JdbcClient jdbc;

    SupervisorPlacementService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<Place> places(String supervisorEmail) {
        return jdbc.sql("""
                SELECT p.id AS place_id, u.name AS unit_name, m.name AS municipality,
                       student.full_name AS student_name, student.email AS student_email,
                       student.phone_number AS student_phone
                FROM place_supervisors supervisor
                JOIN places p ON p.id = supervisor.place_id
                JOIN units u ON u.id = p.unit_id
                JOIN municipalities m ON m.id = u.municipality_id
                LEFT JOIN student_placements placement ON placement.place_id = p.id
                LEFT JOIN student_applications application ON application.id = placement.application_id
                LEFT JOIN student_profiles student ON student.email = application.student_email
                WHERE supervisor.email = :email
                ORDER BY u.name, p.id
                """).param("email", supervisorEmail).query(Place.class).list();
    }

    public record Place(long placeId, String unitName, String municipality,
                        String studentName, String studentEmail, String studentPhone) {}
}
