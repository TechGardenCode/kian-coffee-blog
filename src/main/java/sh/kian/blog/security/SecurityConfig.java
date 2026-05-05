package sh.kian.blog.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Configuration
public class SecurityConfig {

  private static final String REQUIRED_AUD = "api.blog";

  private final String issuerUri;
  private final AdminOnlyFilter adminOnlyFilter;

  public SecurityConfig(
      @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
      AdminOnlyFilter adminOnlyFilter) {
    this.issuerUri = issuerUri;
    this.adminOnlyFilter = adminOnlyFilter;
  }

  @Bean
  SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    return http
        .csrf(AbstractHttpConfigurer::disable)
        .cors(Customizer.withDefaults())
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/error").permitAll()
            .requestMatchers(HttpMethod.GET,
                "/api/posts", "/api/posts/*",
                "/api/media/*",
                "/feed/**", "/sitemap.xml",
                "/actuator/health", "/actuator/health/**",
                "/actuator/prometheus").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/posts/id/**").authenticated()
            .anyRequest().authenticated())
        .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwtAuthenticationConverter())))
        .addFilterAfter(adminOnlyFilter, AuthorizationFilter.class)
        .build();
  }

  @Bean
  JwtDecoder jwtDecoder() {
    NimbusJwtDecoder decoder = (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(issuerUri);
    OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
    OAuth2TokenValidator<Jwt> withAudience = new DelegatingOAuth2TokenValidator<>(
        withIssuer, new JwtAudienceValidator(REQUIRED_AUD));
    decoder.setJwtValidator(withAudience);
    return decoder;
  }

  /** Merge OAuth scopes + Keycloak realm/client roles into SCOPE_* authorities. */
  @Bean
  Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter() {
    return jwt -> {
      Collection<GrantedAuthority> authorities = new ArrayList<>();

      List<String> scopes = Optional.ofNullable(jwt.getClaimAsString("scope"))
          .map(s -> Arrays.asList(s.split(" ")))
          .orElse(Collections.emptyList());
      scopes.forEach(s -> authorities.add(new SimpleGrantedAuthority("SCOPE_" + s)));

      Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
      if (realmAccess != null && realmAccess.get("roles") instanceof Collection<?> roles) {
        roles.forEach(r -> authorities.add(new SimpleGrantedAuthority("SCOPE_" + r.toString())));
      }

      Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
      if (resourceAccess != null) {
        resourceAccess.forEach((client, val) -> {
          if (val instanceof Map<?, ?> rolesMap
              && rolesMap.get("roles") instanceof Collection<?> rolesCol) {
            rolesCol.forEach(r -> authorities.add(new SimpleGrantedAuthority("SCOPE_" + r.toString())));
          }
        });
      }

      return new JwtAuthenticationToken(jwt, authorities, jwt.getSubject());
    };
  }
}
