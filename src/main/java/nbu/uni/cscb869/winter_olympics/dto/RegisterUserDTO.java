package nbu.uni.cscb869.winter_olympics.dto;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegisterUserDTO {

    private String username;
    private String password;
    private String email;
    private String firstName;
    private String lastName;

}