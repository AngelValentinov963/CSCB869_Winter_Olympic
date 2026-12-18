package nbu.uni.cscb869.winter_olympics.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final KeycloakRoleConverter keycloakRoleConverter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(
                List.of("http://localhost:5173")
        );

        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );

        configuration.setAllowedHeaders(
                List.of("Authorization", "Content-Type")
        );

        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http)
            throws Exception {

        http
                .cors(Customizer.withDefaults())

                .csrf(AbstractHttpConfigurer::disable)

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // CORS preflight requests
                        .requestMatchers(HttpMethod.OPTIONS, "/**")
                        .permitAll()

                        // PUBLIC: Athlete account registration
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/athletes/register"
                        )
                        .permitAll()

                        // ATHLETE: Personal profile
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/athletes/me"
                        )
                        .hasRole("athlete")

                        // ATHLETE: View personal registrations
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/competitions/my-registrations"
                        )
                        .hasRole("athlete")

                        // ATHLETE: Register for competition
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/competitions/*/register"
                        )
                        .hasRole("athlete")

                        // ATHLETE: Cancel registration
                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/competitions/*/register"
                        )
                        .hasRole("athlete")

                        // PUBLIC: Read-only Olympic data
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/olympics",
                                "/api/olympics/**",
                                "/api/competitions",
                                "/api/competitions/**",
                                "/api/rankings/**",
                                "/api/statistics/**"
                        )
                        .permitAll()

                        // PUBLIC: Competition rankings
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/biathlon/competitions/*/ranking",
                                "/api/slalom/competitions/*/ranking"
                        )
                        .permitAll()

                        // ADMINISTRATOR: Athlete management
                        .requestMatchers(
                                "/api/athletes",
                                "/api/athletes/**"
                        )
                        .hasRole("administrator")

                        // ADMINISTRATOR: Olympic management
                        .requestMatchers(
                                "/api/olympics",
                                "/api/olympics/**",
                                "/api/competitions",
                                "/api/competitions/**",
                                "/api/rankings/**",
                                "/api/statistics/**"
                        )
                        .hasRole("administrator")

                        // ADMINISTRATOR: Result management
                        .requestMatchers(
                                "/api/slalom/**",
                                "/api/biathlon/**"
                        )
                        .hasRole("administrator")

                        // ADMINISTRATOR: Administration endpoints
                        .requestMatchers(
                                "/admin/**",
                                "/api/admin/**"
                        )
                        .hasRole("administrator")

                        // Deny endpoints without explicit permissions
                        .anyRequest()
                        .denyAll()
                )

                .oauth2ResourceServer(oauth ->
                        oauth.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        keycloakRoleConverter
                                )
                        )
                );

        return http.build();
    }
}