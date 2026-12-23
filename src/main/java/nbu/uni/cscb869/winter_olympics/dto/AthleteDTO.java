package nbu.uni.cscb869.winter_olympics.dto;

import lombok.Data;
import nbu.uni.cscb869.winter_olympics.data.entity.Gender;

import java.time.LocalDate;

@Data
public class AthleteDTO {

    private Long id;

    private String firstName;

    private String lastName;

    private String country;

    private Gender gender;

    private LocalDate birthDate;

    private Integer age;
}