package nbu.uni.cscb869.winter_olympics.service.impl;

import lombok.RequiredArgsConstructor;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.entity.Participation;

import nbu.uni.cscb869.winter_olympics.data.repository.AthleteRepository;
import nbu.uni.cscb869.winter_olympics.data.repository.ParticipationRepository;

import nbu.uni.cscb869.winter_olympics.dto.AthleteCreateDTO;
import nbu.uni.cscb869.winter_olympics.dto.AthleteUpdateDTO;
import nbu.uni.cscb869.winter_olympics.dto.RegisterUserDTO;

import nbu.uni.cscb869.winter_olympics.service.AthleteService;
import nbu.uni.cscb869.winter_olympics.service.KeyCloakService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AthleteServiceImpl implements AthleteService {

    private final AthleteRepository athleteRepository;

    private final ParticipationRepository participationRepository;

    private final KeyCloakService keycloakService;

    // ==========================================
    // CREATE ATHLETE
    // ==========================================

    @Override
    public Athlete create(AthleteCreateDTO dto) {

        RegisterUserDTO registerUserDTO =
                new RegisterUserDTO(
                        dto.getUsername(),
                        dto.getPassword(),
                        dto.getEmail(),
                        dto.getFirstName(),
                        dto.getLastName()
                );

        String keycloakId =
                keycloakService.createUser(registerUserDTO);

        try {

            keycloakService.assignRole(
                    keycloakId,
                    "athlete"
            );

            Athlete athlete = Athlete.builder()
                    .firstName(dto.getFirstName())
                    .lastName(dto.getLastName())
                    .country(dto.getCountry())
                    .gender(dto.getGender())
                    .birthDate(dto.getBirthDate())
                    .keycloakId(keycloakId)
                    .build();

            return athleteRepository.save(athlete);

        } catch (RuntimeException exception) {

            try {

                keycloakService.deleteUser(keycloakId);

            } catch (RuntimeException cleanupException) {

                exception.addSuppressed(cleanupException);
            }

            throw exception;
        }
    }

    // ==========================================
    // UPDATE ATHLETE
    // ==========================================

    @Override
    @Transactional
    public Athlete update(Long id, AthleteUpdateDTO dto) {

        Athlete existingAthlete = findById(id);

        boolean genderChanged =
                existingAthlete.getGender() != dto.getGender();

        boolean birthDateChanged =
                !existingAthlete.getBirthDate()
                        .equals(dto.getBirthDate());

        if (genderChanged || birthDateChanged) {

            List<Participation> participations =
                    participationRepository.findAllByAthleteId(id);

            if (!participations.isEmpty()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot change gender or birth date while "
                                + "the athlete is registered for competitions."
                );
            }
        }

        existingAthlete.setFirstName(
                dto.getFirstName().trim()
        );

        existingAthlete.setLastName(
                dto.getLastName().trim()
        );

        existingAthlete.setCountry(
                dto.getCountry().trim()
        );

        existingAthlete.setGender(
                dto.getGender()
        );

        existingAthlete.setBirthDate(
                dto.getBirthDate()
        );

        return athleteRepository.save(existingAthlete);
    }

    // ==========================================
    // DELETE ATHLETE
    // ==========================================

    @Override
    @Transactional
    public void delete(Long id) {

        Athlete athlete = findById(id);

        long resultCount =
                athleteRepository.countResultsByAthleteId(id);

        if (resultCount > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete an athlete with recorded competition results."
            );
        }

        List<Participation> participations =
                participationRepository.findAllByAthleteId(id);

        if (!participations.isEmpty()) {

            participationRepository.deleteAll(participations);
            participationRepository.flush();
        }

        String keycloakId = athlete.getKeycloakId();

        athleteRepository.delete(athlete);
        athleteRepository.flush();

        try {

            keycloakService.deleteUser(keycloakId);

        } catch (RuntimeException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to delete the corresponding Keycloak account.",
                    exception
            );
        }
    }

    // ==========================================
    // FIND ATHLETE BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Athlete findById(Long id) {

        return athleteRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Athlete not found with ID: " + id
                        )
                );
    }

    // ==========================================
    // FIND ALL ATHLETES
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<Athlete> findAll() {

        return athleteRepository.findAll();
    }

    // ==========================================
    // FIND ATHLETES BY COUNTRY
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<Athlete> findByCountry(String country) {

        return athleteRepository.findByCountry(country);
    }

    // ==========================================
    // FIND ATHLETE BY KEYCLOAK ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public Athlete findByKeycloakId(String keycloakId) {

        return athleteRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Athlete profile not found."
                        )
                );
    }

    // ==========================================
    // GET REGISTERED COMPETITION IDS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<Long> getRegisteredCompetitionIds(Long athleteId) {

        findById(athleteId);

        return participationRepository
                .findAllByAthleteId(athleteId)
                .stream()
                .map(participation ->
                        participation.getCompetition().getId()
                )
                .distinct()
                .sorted()
                .toList();
    }
}