package sh.kian.blog.post;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.UUID;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class PostNotFoundException extends RuntimeException {
  public PostNotFoundException(UUID id) {
    super("post not found: " + id);
  }
  public PostNotFoundException(String slug) {
    super("post not found: " + slug);
  }
}
