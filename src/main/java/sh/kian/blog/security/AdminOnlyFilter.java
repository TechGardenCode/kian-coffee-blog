package sh.kian.blog.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Defense-in-depth: even with a valid JWT carrying blog:write, only the
 * configured Keycloak sub may execute write requests.
 */
@Component
public class AdminOnlyFilter extends OncePerRequestFilter {

  private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

  private final String adminSub;

  public AdminOnlyFilter(@Value("${blog.admin-sub:}") String adminSub) {
    this.adminSub = adminSub;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
      throws ServletException, IOException {

    if (isWriteToApi(req)) {
      Authentication auth = SecurityContextHolder.getContext().getAuthentication();
      if (auth instanceof JwtAuthenticationToken jwt) {
        String sub = jwt.getToken().getSubject();
        if (adminSub == null || adminSub.isBlank() || !adminSub.equals(sub)) {
          resp.sendError(HttpServletResponse.SC_FORBIDDEN, "not the configured blog admin");
          return;
        }
      }
    }
    chain.doFilter(req, resp);
  }

  private boolean isWriteToApi(HttpServletRequest req) {
    return WRITE_METHODS.contains(req.getMethod()) && req.getRequestURI().startsWith("/api/");
  }
}
