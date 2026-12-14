package fr.scolaria.config;

import fr.scolaria.securite.FiltreJwt;
import fr.scolaria.securite.ReponsesSecurite;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
public class SecuriteConfig {

    private final FiltreJwt filtreJwt;
    private final String origines;

    public SecuriteConfig(FiltreJwt filtreJwt, @Value("${scolaria.cors-origins}") String origines) {
        this.filtreJwt = filtreJwt;
        this.origines = origines;
    }

    @Bean
    public PasswordEncoder encodeurMotDePasse() {
        return new BCryptPasswordEncoder(12);
    }

    /** Transaction independante pour les revocations qui doivent survivre a une exception metier. */
    @Bean
    public org.springframework.transaction.support.TransactionTemplate revocationIsolee(
            org.springframework.transaction.PlatformTransactionManager gestionnaire) {
        var template = new org.springframework.transaction.support.TransactionTemplate(gestionnaire);
        template.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return template;
    }

    @Bean
    public SecurityFilterChain chaineSecurite(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(sourceCors()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").hasRole("ADMIN")
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                .requestMatchers("/api/utilisateurs/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/classes").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/eleves").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/eleves/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/eleves/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/notes").hasAnyRole("PROFESSEUR", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/notes/**").hasAnyRole("PROFESSEUR", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/notes/**").hasAnyRole("PROFESSEUR", "ADMIN")
                .requestMatchers("/api/mes-enseignements").hasRole("PROFESSEUR")
                .requestMatchers("/api/tableau-de-bord/**").hasRole("ADMIN")
                .requestMatchers("/api/deliberations/**").hasAnyRole("ADMIN", "PROFESSEUR")
                .requestMatchers("/api/guardian/**").hasAnyRole("ADMIN", "PROFESSEUR", "PARENT", "ELEVE")
                .requestMatchers("/api/recherche").authenticated()
                .requestMatchers("/api/messages/**").hasAnyRole("ADMIN", "PROFESSEUR", "PARENT")
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new ReponsesSecurite.EntreeNonAuthentifiee())
                .accessDeniedHandler(new ReponsesSecurite.RefusAcces()))
            .headers(h -> h.frameOptions(f -> f.deny()).cacheControl(c -> { }))
            .addFilterBefore(filtreJwt, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource sourceCors() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origines.split(",")).map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
