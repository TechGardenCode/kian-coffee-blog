package sh.kian.blog.media;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.util.UUID;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class MediaNotFoundException extends RuntimeException {
  public MediaNotFoundException(UUID id) {
    super("media not found: " + id);
  }
}
