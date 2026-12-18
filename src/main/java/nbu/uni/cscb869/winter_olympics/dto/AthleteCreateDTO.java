
package nbu.uni.cscb869.winter_olympics.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import nbu.uni.cscb869.winter_olympics.data.entity.Gender;

import java.time.LocalDate;

@Data
public class AthleteCreateDTO {

    // Keycloak account details

    @NotBlank
    @Size(min = 3, max = 80)
    private String username;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 8, max = 100)
    private String password;


    // Athlete details

    @NotBlank
    @Size(max = 80)
    private String firstName;

    @NotBlank
    @Size(max = 80)
    private String lastName;

    @NotBlank
    @Size(max = 80)
    private String country;

    @NotNull
    private Gender gender;

    @NotNull
    @Past
    private LocalDate birthDate;
}
