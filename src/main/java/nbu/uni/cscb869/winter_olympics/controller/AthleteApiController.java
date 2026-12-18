package nbu.uni.cscb869.winter_olympics.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.dto.AthleteCreateDTO;
import nbu.uni.cscb869.winter_olympics.service.AthleteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
@RequestMapping("/api/athletes")
public class AthleteApiController {

    private final AthleteService athleteService;

    @PostMapping("/register")
    public ResponseEntity<String> registerAthlete(
            @Valid @RequestBody AthleteCreateDTO athleteDTO) {

        athleteService.create(athleteDTO);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body("Athlete registered successfully");
    }

    @GetMapping("/me")
    public ResponseEntity<Athlete> getCurrentAthlete(
            @AuthenticationPrincipal Jwt jwt) {

        System.out.println("ME ENDPOINT REACHED");

        String keycloakId = jwt.getSubject();

        System.out.println("Keycloak ID: " + keycloakId);

        Athlete athlete = athleteService.findByKeycloakId(keycloakId);

        System.out.println("Athlete found: " + (athlete != null));

        return ResponseEntity.ok(athlete);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Athlete> getAthlete(
            @PathVariable long id) {

        return ResponseEntity.ok(
                athleteService.findById(id)
        );
    }

    @GetMapping
    public ResponseEntity<List<Athlete>> getAllAthletes() {
        return ResponseEntity.ok(athleteService.findAll());
    }
}