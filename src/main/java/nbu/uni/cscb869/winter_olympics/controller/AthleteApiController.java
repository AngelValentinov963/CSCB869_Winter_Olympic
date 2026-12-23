package nbu.uni.cscb869.winter_olympics.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;

import nbu.uni.cscb869.winter_olympics.dto.AthleteCreateDTO;
import nbu.uni.cscb869.winter_olympics.dto.AthleteUpdateDTO;

import nbu.uni.cscb869.winter_olympics.service.AthleteService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/athletes")
public class AthleteApiController {

    private final AthleteService athleteService;

    // ==========================================
    // REGISTER ATHLETE
    // ==========================================

    @PostMapping("/register")
    public ResponseEntity<String> registerAthlete(
            @Valid @RequestBody AthleteCreateDTO athleteDTO
    ) {

        athleteService.create(athleteDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body("Athlete registered successfully.");
    }

    // ==========================================
    // GET CURRENT ATHLETE
    // ==========================================

    @GetMapping("/me")
    @PreAuthorize("hasRole('athlete')")
    public ResponseEntity<Athlete> getCurrentAthlete(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Athlete athlete =
                athleteService.findByKeycloakId(
                        jwt.getSubject()
                );

        return ResponseEntity.ok(athlete);
    }

    // ==========================================
    // GET ALL ATHLETES
    // ==========================================

    @GetMapping
    @PreAuthorize("hasRole('administrator')")
    public ResponseEntity<List<Athlete>> getAllAthletes() {

        return ResponseEntity.ok(
                athleteService.findAll()
        );
    }

    // ==========================================
    // GET ATHLETE BY ID
    // ==========================================

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('administrator')")
    public ResponseEntity<Athlete> getAthlete(
            @PathVariable Long id
    ) {

        return ResponseEntity.ok(
                athleteService.findById(id)
        );
    }

    // ==========================================
    // UPDATE ATHLETE
    // ==========================================

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('administrator')")
    public ResponseEntity<Athlete> updateAthlete(
            @PathVariable Long id,
            @Valid @RequestBody AthleteUpdateDTO dto
    ) {

        Athlete updatedAthlete =
                athleteService.update(id, dto);

        return ResponseEntity.ok(updatedAthlete);
    }

    // ==========================================
    // DELETE ATHLETE
    // ==========================================

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('administrator')")
    public ResponseEntity<Void> deleteAthlete(
            @PathVariable Long id
    ) {

        athleteService.delete(id);

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // GET ATHLETE COMPETITIONS
    // ==========================================

    @GetMapping("/{id}/competitions")
    @PreAuthorize("hasRole('administrator')")
    public ResponseEntity<List<Long>> getAthleteCompetitions(
            @PathVariable("id") Long id
    ) {

        List<Long> competitionIds =
                athleteService.getRegisteredCompetitionIds(id);

        return ResponseEntity.ok(competitionIds);
    }

    // ==========================================
// UPDATE CURRENT ATHLETE
// ==========================================

    @PutMapping("/me")
    @PreAuthorize("hasRole('athlete')")
    public ResponseEntity<Athlete> updateMe(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AthleteUpdateDTO dto
    ) {

        Athlete currentAthlete =
                athleteService.findByKeycloakId(
                        jwt.getSubject()
                );

        Athlete updatedAthlete =
                athleteService.update(
                        currentAthlete.getId(),
                        dto
                );

        return ResponseEntity.ok(updatedAthlete);
    }

// ==========================================
// DELETE CURRENT ATHLETE
// ==========================================

    @DeleteMapping("/me")
    @PreAuthorize("hasRole('athlete')")
    public ResponseEntity<Void> deleteMe(
            @AuthenticationPrincipal Jwt jwt
    ) {

        Athlete currentAthlete =
                athleteService.findByKeycloakId(
                        jwt.getSubject()
                );

        athleteService.delete(currentAthlete.getId());

        return ResponseEntity.noContent().build();
    }
}