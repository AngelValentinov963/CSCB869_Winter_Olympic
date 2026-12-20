package nbu.uni.cscb869.winter_olympics.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import nbu.uni.cscb869.winter_olympics.data.entity.Gender;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AthleteUpdateDTO {

    @NotBlank(message = "First name is required.")
    @Size(
            max = 80,
            message = "First name cannot exceed 80 characters."
    )
    private String firstName;

    @NotBlank(message = "Last name is required.")
    @Size(
            max = 80,
            message = "Last name cannot exceed 80 characters."
    )
    private String lastName;

    @NotBlank(message = "Country is required.")
    @Size(
            max = 80,
            message = "Country cannot exceed 80 characters."
    )
    private String country;

    @NotNull(message = "Gender is required.")
    private Gender gender;

    @NotNull(message = "Birth date is required.")
    @Past(message = "Birth date must be in the past.")
    private LocalDate birthDate;
}