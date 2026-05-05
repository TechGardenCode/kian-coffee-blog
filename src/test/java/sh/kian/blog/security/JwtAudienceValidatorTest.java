package sh.kian.blog.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAudienceValidatorTest {

  private final JwtAudienceValidator validator = new JwtAudienceValidator("api.blog");

  @Test
  void accepts_jwt_whose_audience_contains_required() {
    Jwt jwt = jwtWithAud(List.of("kian-coffee-web", "api.blog"));
    OAuth2TokenValidatorResult result = validator.validate(jwt);
    assertThat(result.hasErrors()).isFalse();
  }

  @Test
  void rejects_jwt_with_wrong_audience() {
    Jwt jwt = jwtWithAud(List.of("kian-coffee-web", "something-else"));
    OAuth2TokenValidatorResult result = validator.validate(jwt);
    assertThat(result.hasErrors()).isTrue();
    assertThat(result.getErrors()).anyMatch(e -> e.getDescription().contains("api.blog"));
  }

  @Test
  void rejects_jwt_with_no_audience_claim() {
    Jwt jwt = Jwt.withTokenValue("t")
        .header("alg", "none")
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(60))
        .subject("u")
        .build();
    OAuth2TokenValidatorResult result = validator.validate(jwt);
    assertThat(result.hasErrors()).isTrue();
  }

  private static Jwt jwtWithAud(List<String> aud) {
    return Jwt.withTokenValue("t")
        .header("alg", "RS256")
        .issuedAt(Instant.now())
        .expiresAt(Instant.now().plusSeconds(60))
        .subject("user-sub")
        .claim("aud", aud)
        .audience(aud)
        .claims(c -> c.putAll(Map.of()))
        .build();
  }
}
