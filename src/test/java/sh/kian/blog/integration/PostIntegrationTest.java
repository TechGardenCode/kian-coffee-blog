package sh.kian.blog.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * End-to-end integration test. Boots the full Spring context against the postgres
 * defined in compose.yaml (auto-started by spring-boot-docker-compose), mocks the
 * Keycloak JwtDecoder, and exercises the public + admin HTTP surface.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
    "spring.docker.compose.skip.in-tests=false",
    "spring.docker.compose.lifecycle-management=start-and-stop",
    "spring.docker.compose.stop.command=down",
    "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://sso.test.local/realms/kian-coffee",
    "spring.main.allow-bean-definition-overriding=true"
})
@Import(PostIntegrationTest.MockJwtConfig.class)
@Tag("integration")
class PostIntegrationTest {

  static final UUID ADMIN_SUB = UUID.randomUUID();

  static {
    System.setProperty("BLOG_ADMIN_SUB", ADMIN_SUB.toString());
  }

  @LocalServerPort int port;
  @Autowired DataSource dataSource;

  private final RestTemplate http = new RestTemplate();

  @BeforeEach
  void truncatePosts() throws Exception {
    try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
      s.execute("TRUNCATE TABLE blog.post, blog.media RESTART IDENTITY CASCADE");
    }
  }

  @Test
  void list_anon_returns_empty() {
    ResponseEntity<JsonNode> resp = http.getForEntity(url("/api/posts"), JsonNode.class);
    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resp.getBody()).isNotNull();
    assertThat(resp.getBody().get("content").isArray()).isTrue();
    assertThat(resp.getBody().get("content").size()).isZero();
  }

  @Test
  void create_without_jwt_returns_401() {
    HttpHeaders h = new HttpHeaders();
    h.setContentType(MediaType.APPLICATION_JSON);
    HttpEntity<String> req = new HttpEntity<>("{\"title\":\"Hello\",\"bodyMd\":\"# yo\"}", h);
    HttpClientErrorException err = catchHttpError(() ->
        http.exchange(url("/api/posts"), HttpMethod.POST, req, String.class));
    assertThat(err.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  void create_with_admin_jwt_persists_post_with_rendered_html() {
    HttpHeaders h = adminHeaders();
    HttpEntity<Map<String, Object>> req = new HttpEntity<>(Map.of(
        "title", "Hello world",
        "bodyMd", "# Heading\n\nSome body text."
    ), h);

    ResponseEntity<JsonNode> resp = http.postForEntity(url("/api/posts"), req, JsonNode.class);
    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    JsonNode body = resp.getBody();
    assertThat(body).isNotNull();
    assertThat(body.get("slug").asText()).isEqualTo("hello-world");
    assertThat(body.get("status").asText()).isEqualTo("draft");
    assertThat(body.get("bodyHtml").asText()).contains("<h1");
    assertThat(body.get("bodyHtml").asText()).contains("Heading");
    assertThat(body.get("readingMinutes").asInt()).isGreaterThanOrEqualTo(1);
    assertThat(resp.getHeaders().getLocation()).isNotNull();
    assertThat(resp.getHeaders().getLocation().getPath()).contains("/api/posts/id/" + body.get("id").asText());
  }

  @Test
  void slug_collision_appends_suffix() {
    postRaw("Foo", "first");
    JsonNode second = postRaw("Foo", "second");
    assertThat(second.get("slug").asText()).isEqualTo("foo-2");
  }

  @Test
  void publish_then_get_by_slug_returns_post() {
    JsonNode created = postRaw("Public Post", "**body**");
    String id = created.get("id").asText();

    ResponseEntity<JsonNode> publishResp = http.exchange(
        url("/api/posts/" + id + "/publish"), HttpMethod.POST,
        new HttpEntity<>(adminHeaders()), JsonNode.class);
    assertThat(publishResp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(publishResp.getBody().get("status").asText()).isEqualTo("published");

    ResponseEntity<JsonNode> get = http.getForEntity(url("/api/posts/public-post"), JsonNode.class);
    assertThat(get.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(get.getBody().get("bodyHtml").asText()).contains("<strong>body</strong>");
  }

  @Test
  void unpublished_post_is_404_via_slug() {
    postRaw("Draft Only", "x");
    HttpClientErrorException err = catchHttpError(() ->
        http.getForEntity(url("/api/posts/draft-only"), String.class));
    assertThat(err.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void sanitizer_strips_script_in_markdown() {
    JsonNode created = postRaw("XSS test",
        "Hello <script>alert(1)</script> and <img src=x onerror=alert(1)>");
    String html = created.get("bodyHtml").asText();
    assertThat(html).doesNotContain("<script");
    assertThat(html).doesNotContain("onerror");
    assertThat(html).doesNotContain("alert(1)");
  }

  @Test
  void update_post_re_renders_html_and_updates_reading_time() {
    JsonNode created = postRaw("To be updated", "short");
    String id = created.get("id").asText();
    int origReading = created.get("readingMinutes").asInt();

    String longBody = "word ".repeat(700);
    HttpEntity<Map<String, Object>> req = new HttpEntity<>(
        Map.of("bodyMd", longBody), adminHeaders());
    ResponseEntity<JsonNode> resp = http.exchange(url("/api/posts/" + id),
        HttpMethod.PUT, req, JsonNode.class);

    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resp.getBody().get("readingMinutes").asInt()).isGreaterThan(origReading);
    assertThat(resp.getBody().get("bodyHtml").asText()).contains("word");
  }

  @Test
  void list_excludes_drafts_and_returns_only_published() {
    postRaw("Draft one", "x");

    JsonNode pub = postRaw("Public one", "x");
    http.postForObject(url("/api/posts/" + pub.get("id").asText() + "/publish"),
        new HttpEntity<>(adminHeaders()), JsonNode.class);

    ResponseEntity<JsonNode> resp = http.getForEntity(url("/api/posts"), JsonNode.class);
    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resp.getBody().get("content").size()).isEqualTo(1);
    assertThat(resp.getBody().get("content").get(0).get("slug").asText()).isEqualTo("public-one");
  }

  @Test
  void soft_delete_hides_post_from_get_by_id() {
    JsonNode created = postRaw("To be deleted", "x");
    String id = created.get("id").asText();

    ResponseEntity<Void> del = http.exchange(url("/api/posts/" + id),
        HttpMethod.DELETE, new HttpEntity<>(adminHeaders()), Void.class);
    assertThat(del.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

    HttpClientErrorException err = catchHttpError(() -> http.exchange(
        url("/api/posts/id/" + id), HttpMethod.GET,
        new HttpEntity<>(adminHeaders()), String.class));
    assertThat(err.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void stranger_jwt_is_forbidden_on_writes() {
    HttpHeaders h = new HttpHeaders();
    h.setContentType(MediaType.APPLICATION_JSON);
    h.setBearerAuth(MockJwtConfig.tokenFor(UUID.randomUUID()));
    HttpEntity<Map<String, Object>> req = new HttpEntity<>(Map.of(
        "title", "stranger", "bodyMd", "x"
    ), h);

    HttpClientErrorException err = catchHttpError(() ->
        http.postForEntity(url("/api/posts"), req, String.class));
    assertThat(err.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
  }

  @Test
  void admin_can_read_drafts_via_id_endpoint() {
    JsonNode draft = postRaw("Hidden", "x");
    String id = draft.get("id").asText();

    ResponseEntity<JsonNode> resp = http.exchange(url("/api/posts/id/" + id),
        HttpMethod.GET, new HttpEntity<>(adminHeaders()), JsonNode.class);
    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resp.getBody().get("status").asText()).isEqualTo("draft");
  }

  @Test
  void anon_cannot_read_drafts_via_id_endpoint() {
    JsonNode draft = postRaw("Hidden too", "x");
    String id = draft.get("id").asText();

    HttpClientErrorException err = catchHttpError(() ->
        http.getForEntity(url("/api/posts/id/" + id), String.class));
    assertThat(err.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  void render_endpoint_works_for_admin() {
    HttpEntity<Map<String, String>> req = new HttpEntity<>(
        Map.of("bodyMd", "# Hi"), adminHeaders());
    ResponseEntity<JsonNode> resp = http.postForEntity(url("/api/posts/render"), req, JsonNode.class);
    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resp.getBody().get("bodyHtml").asText()).contains("<h1");
    assertThat(resp.getBody().get("readingMinutes").asInt()).isGreaterThanOrEqualTo(1);
  }

  @Test
  void rss_and_sitemap_are_anon_accessible() {
    ResponseEntity<String> rss = http.getForEntity(url("/feed/rss.xml"), String.class);
    assertThat(rss.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(rss.getBody()).contains("<rss");

    ResponseEntity<String> sitemap = http.getForEntity(url("/sitemap.xml"), String.class);
    assertThat(sitemap.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(sitemap.getBody()).contains("<urlset");
  }

  @Test
  void published_get_sets_cache_control_headers() {
    JsonNode pub = postRaw("Cached post", "x");
    http.postForObject(url("/api/posts/" + pub.get("id").asText() + "/publish"),
        new HttpEntity<>(adminHeaders()), JsonNode.class);

    ResponseEntity<JsonNode> resp = http.getForEntity(url("/api/posts/cached-post"), JsonNode.class);
    String cc = resp.getHeaders().getCacheControl();
    assertThat(cc).contains("max-age=60");
    assertThat(cc).contains("public");
    assertThat(cc).contains("stale-while-revalidate=300");
    assertThat(resp.getHeaders().getLastModified()).isPositive();
  }

  @Test
  void actuator_health_is_up() {
    ResponseEntity<JsonNode> resp = http.getForEntity(url("/actuator/health"), JsonNode.class);
    assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(resp.getBody().get("status").asText()).isEqualTo("UP");
  }

  @Test
  void tags_normalize_and_persist() {
    HttpHeaders h = adminHeaders();
    HttpEntity<Map<String, Object>> req = new HttpEntity<>(Map.of(
        "title", "Tagged",
        "bodyMd", "x",
        "tags", List.of(" Java ", "JAVA", "spring", "")
    ), h);

    JsonNode created = http.postForObject(url("/api/posts"), req, JsonNode.class);
    JsonNode tags = created.get("tags");
    assertThat(tags.size()).isEqualTo(2);
    assertThat(tags.get(0).asText()).isEqualTo("java");
    assertThat(tags.get(1).asText()).isEqualTo("spring");
  }

  // helpers

  private HttpHeaders adminHeaders() {
    HttpHeaders h = new HttpHeaders();
    h.setContentType(MediaType.APPLICATION_JSON);
    h.setBearerAuth(MockJwtConfig.tokenFor(ADMIN_SUB));
    return h;
  }

  private JsonNode postRaw(String title, String bodyMd) {
    HttpEntity<Map<String, Object>> req = new HttpEntity<>(Map.of(
        "title", title, "bodyMd", bodyMd
    ), adminHeaders());
    return http.postForObject(url("/api/posts"), req, JsonNode.class);
  }

  private static HttpClientErrorException catchHttpError(Runnable r) {
    try {
      r.run();
    } catch (HttpClientErrorException e) {
      return e;
    }
    fail("expected HttpClientErrorException");
    return null;
  }

  private String url(String path) {
    return "http://localhost:" + port + path;
  }

  @TestConfiguration
  static class MockJwtConfig {

    static String tokenFor(UUID sub) {
      return "tok-" + sub;
    }

    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> {
        if (token == null || !token.startsWith("tok-")) {
          throw new org.springframework.security.oauth2.jwt.BadJwtException("bad token");
        }
        String sub = token.substring("tok-".length());
        return Jwt.withTokenValue(token)
            .header("alg", "RS256")
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(300))
            .subject(sub)
            .audience(List.of("api.blog"))
            .claim("scope", "blog:write")
            .build();
      };
    }
  }
}
