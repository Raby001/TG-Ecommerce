package com.tgecommerce.tg_ecommerce.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()

                        // Public endpoints
                        .requestMatchers(
                                "/error",
                                "/api/auth/**",
                                "/api/products/**",
                                "/api/roles",
                                "/api/roles/**"
                        ).permitAll()

                        // Admin only
                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        // Owner and Admin
                        .requestMatchers("/api/owner/**")
                        .hasAnyRole("OWNER", "ADMIN")

                        // Everything else requires authentication
                        .anyRequest().authenticated()
                );

        return http.build();
    }
}