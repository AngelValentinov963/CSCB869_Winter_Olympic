package nbu.uni.cscb869.winter_olympics.data.repository;

import nbu.uni.cscb869.winter_olympics.data.entity.Result.Result;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ResultRepository extends JpaRepository<Result, Long> {

    // ==========================================
    // FIND RESULT BY COMPETITION AND ATHLETE
    // ==========================================

    Optional<Result> findByCompetitionIdAndAthleteId(
            Long competitionId,
            Long athleteId
    );

    // ==========================================
    // CHECK IF COMPETITION HAS RESULTS
    // ==========================================

    boolean existsByCompetitionId(Long competitionId);

    // ==========================================
    // CHECK IF ATHLETE HAS RESULTS
    // ==========================================

    boolean existsByAthleteId(Long athleteId);

    // ==========================================
    // GET ALL RESULTS FOR COMPETITION
    // ==========================================

    List<Result> findByCompetitionId(Long competitionId);

    // ==========================================
    // GET ALL RESULTS FOR ATHLETE
    // ==========================================

    List<Result> findByAthleteId(Long athleteId);
}