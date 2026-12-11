package org.lessons.milestone4.ticket.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // necessario: senza di esso le @PreAuthorize (es. UserController.index) vengono ignorate
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(requests -> requests
                // API REST: le regole più specifiche vanno per prime.
                // Scrittura API solo ADMIN (come create/edit/delete lato MVC),
                // lettura API per qualsiasi utente autenticato.
                .requestMatchers(HttpMethod.POST, "/api/tickets").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/tickets/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/tickets/**").hasAuthority("ADMIN")
                .requestMatchers("/api/**").authenticated()

                // REGOLE SPECIFICHE MVC
                .requestMatchers(HttpMethod.POST, "/tickets/*/editStato").hasAnyAuthority("ADMIN", "OPERATORE")
                .requestMatchers(HttpMethod.POST, "/tickets/*/note").hasAnyAuthority("ADMIN", "OPERATORE")

                // L'ADMIN può accedere alle pagine di creazione e modifica
                .requestMatchers("/tickets/create", "/tickets/*/edit").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.POST, "/tickets/create", "/tickets/*/edit", "/tickets/*/delete")
                .hasAuthority("ADMIN")

                // REGOLE GENERALI
                .requestMatchers("/tickets", "/tickets/*", "/users/**", "/note/**").authenticated()// basta essersi autenticato per vedere queste pagine
                .requestMatchers("/**").permitAll())
                //relativo al login
                .formLogin(form -> form
                        .loginPage("/") // login i trova  si trova alla homepage.
                        .loginProcessingUrl("/login")
                        .failureUrl("/?error=true") // se il login fallisce, torna alla homepage con un parametro di errore.
                        .permitAll()
                )
                .logout(logout -> logout.logoutSuccessUrl("/"))// dopo il logout torniamo alla homepage
                // CSRF riabilitato per i form MVC (Thymeleaf inserisce il token
                // automaticamente nei form con th:action). Per le API REST, stateless
                // e con HTTP Basic, il CSRF non si applica.
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                // CORS lasciato al comportamento di default (nessuna origine
                // cross-origin abilitata): non più disabilitato in blocco.
                .httpBasic(httpBasic -> {});

        return http.build();
    }

    @Bean
    DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    DatabaseUserDetailsService userDetailsService() {
        return new DatabaseUserDetailsService();//recuperiamo l'utente
    }

    @Bean
    PasswordEncoder passwordEncoder() {//codifico la password
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

}
