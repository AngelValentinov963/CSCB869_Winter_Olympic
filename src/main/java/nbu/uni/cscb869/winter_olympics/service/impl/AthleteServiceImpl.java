
package nbu.uni.cscb869.winter_olympics.service.impl;

import nbu.uni.cscb869.winter_olympics.data.entity.Athlete;
import nbu.uni.cscb869.winter_olympics.data.repository.AthleteRepository;
import nbu.uni.cscb869.winter_olympics.dto.AthleteCreateDTO;
import nbu.uni.cscb869.winter_olympics.dto.RegisterUserDTO;
import nbu.uni.cscb869.winter_olympics.service.AthleteService;
import nbu.uni.cscb869.winter_olympics.service.KeyCloakService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;


@Service
public class AthleteServiceImpl implements AthleteService {

    private final AthleteRepository athleteRepository;
    private final KeyCloakService keycloakService;

    public AthleteServiceImpl(
            AthleteRepository athleteRepository,
            KeyCloakService keycloakService) {

        this.athleteRepository = athleteRepository;
        this.keycloakService = keycloakService;
    }

    @Override
    public Athlete create(AthleteCreateDTO dto) {

        RegisterUserDTO registerUserDTO = new RegisterUserDTO(
                dto.getUsername(),
                dto.getPassword(),
                dto.getEmail(),
                dto.getFirstName(),
                dto.getLastName()
        );

        String keycloakId = keycloakService.createUser(registerUserDTO);

        try {
            // Assign the athlete realm role
            keycloakService.assignRole(keycloakId, "athlete");

            Athlete athlete = Athlete.builder()
                    .firstName(dto.getFirstName())
                    .lastName(dto.getLastName())
                    .country(dto.getCountry())
                    .gender(dto.getGender())
                    .birthDate(dto.getBirthDate())
                    .keycloakId(keycloakId)
                    .build();

            return athleteRepository.save(athlete);

        } catch (RuntimeException e) {

            try {
                keycloakService.deleteUser(keycloakId);
            } catch (RuntimeException cleanupException) {
                e.addSuppressed(cleanupException);
            }

            throw e;
        }
    }
    @Override
    public Athlete update(Long id, Athlete athlete) {
        return athleteRepository.save(athlete);
    }

    @Override
    public void delete(Long id) {
        athleteRepository.deleteById(id);
    }

    @Override
    public Athlete findById(Long id) {
        return athleteRepository.findById(id).orElse(null);
    }

    @Override
    public List<Athlete> findAll() {
        return athleteRepository.findAll();
    }

    @Override
    public List<Athlete> findByCountry(String country) {
        return athleteRepository.findByCountry(country);
    }

    @Override
    public Athlete findByKeycloakId(String keycloakId) {

        return athleteRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Athlete profile not found"
                ));
    }
}
