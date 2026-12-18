
package nbu.uni.cscb869.winter_olympics.config;

import org.jspecify.annotations.NonNull;
import org.keycloak.admin.client.Keycloak;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class KeycloakConnectionTest implements CommandLineRunner {

    private final Keycloak keycloak;
    private final String realm;

    public KeycloakConnectionTest(
            Keycloak keycloak,
            @Value("${keycloak.realm}") String realm) {
        this.keycloak = keycloak;
        this.realm = realm;
    }

    @Override
    public void run(String @NonNull ... args) {
        try {
            long userCount = keycloak
                    .realm(realm)
                    .users()
                    .count();

            System.out.println("================================");
            System.out.println("KEYCLOAK CONNECTION SUCCESSFUL");
            System.out.println("Realm: " + realm);
            System.out.println("Users: " + userCount);
            System.out.println("================================");

        } catch (Exception e) {
            System.err.println("KEYCLOAK CONNECTION FAILED");
            e.printStackTrace();
        }
    }
}
