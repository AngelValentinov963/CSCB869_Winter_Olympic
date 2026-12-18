package nbu.uni.cscb869.winter_olympics.service.impl;

import nbu.uni.cscb869.winter_olympics.dto.RegisterUserDTO;
import nbu.uni.cscb869.winter_olympics.service.KeyCloakService;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.UserRepresentation;
import org.keycloak.representations.idm.CredentialRepresentation;
import jakarta.ws.rs.core.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KeycloakAdminService implements KeyCloakService {

    private final Keycloak keycloak;
    private final String realm;

    public KeycloakAdminService(
            Keycloak keycloak,
            @Value("${keycloak.realm}") String realm) {
        this.keycloak = keycloak;
        this.realm = realm;
    }

    @Override
    public String createUser(RegisterUserDTO dto) {

        UserRepresentation user = new UserRepresentation();

        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getLastName());

        user.setEnabled(true);
        user.setEmailVerified(false);
        user.setRequiredActions(List.of());

        CredentialRepresentation credential =
                new CredentialRepresentation();

        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(dto.getPassword());
        credential.setTemporary(false);

        user.setCredentials(List.of(credential));
        try (Response response = keycloak
                .realm(realm)
                .users()
                .create(user)) {

            if (response.getStatus() != 201) {
                throw new RuntimeException(
                        "Failed to create Keycloak user. Status: "
                                + response.getStatus()
                );
            }

            String location = response.getHeaderString("Location");

            if (location == null) {
                throw new RuntimeException(
                        "Keycloak created the user but returned no Location header."
                );
            }

            String keycloakUserId =
                    location.substring(location.lastIndexOf('/') + 1);

            return keycloakUserId;
        }
    }

    @Override
    public void deleteUser(String keycloakUserId) {

        keycloak.realm(realm)
                .users()
                .get(keycloakUserId)
                .remove();
    }

    @Override
    public void assignRole(String keycloakUserId, String roleName) {

        var role = keycloak.realm(realm)
                .roles()
                .get(roleName)
                .toRepresentation();

        keycloak.realm(realm)
                .users()
                .get(keycloakUserId)
                .roles()
                .realmLevel()
                .add(List.of(role));
    }
}