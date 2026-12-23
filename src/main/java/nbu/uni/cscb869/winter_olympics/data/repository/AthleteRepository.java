package nbu.uni.cscb869.winter_olympics.data.repository;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.entity.Gender;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AthleteRepository
        extends JpaRepository<Athlete, Long> {

    List<Athlete> findByCountry(String country);

    List<Athlete> findByGender(Gender gender);

    List<Athlete> findByBirthDateBefore(LocalDate date);

    Optional<Athlete> findByKeycloakId(String keycloakId);

    @Query(
            value = """
                    SELECT COUNT(*)
                    FROM result
                    WHERE athlete_id = :athleteId
                    """,
            nativeQuery = true
    )
    long countResultsByAthleteId(
            @Param("athleteId") Long athleteId
    );
}