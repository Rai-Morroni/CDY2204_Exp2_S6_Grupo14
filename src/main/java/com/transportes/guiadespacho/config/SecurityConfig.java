package com.transportes.guiadespacho.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    // Nombres exactos de los roles que escribiremos en Azure AD B2C
    private static final String ROLE_DESCARGA = "ROLE_descarga";
    private static final String ROLE_ADMIN = "ROLE_admin";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // 1. Endpoint de Descarga: Permitido para el rol 'descarga' (y opcionalmente 'admin')
                        .requestMatchers(HttpMethod.GET, "/api/guias/*/descargar")
                            .hasAnyAuthority(ROLE_DESCARGA, ROLE_ADMIN)
                        
                        // 2. Resto de endpoints: Permitido SOLO para el rol 'admin'
                        .requestMatchers("/api/guias/**")
                            .hasAuthority(ROLE_ADMIN)
                        
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        
        // Azure B2C inyecta los custom claims con el prefijo "extension_"
        // Aquí le decimos a Spring que busque el claim "extension_rolTransporte"
        authoritiesConverter.setAuthoritiesClaimName("extension_rolTransporte");
        
        // Spring Security requiere por convención que las autoridades empiecen con "ROLE_"
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtAuthenticationConverter = new JwtAuthenticationConverter();
        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return jwtAuthenticationConverter;
    }
}