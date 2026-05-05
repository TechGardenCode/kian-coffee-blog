package sh.kian.blog.media;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/media")
public class MediaController {

  private final MediaService mediaService;

  public MediaController(MediaService mediaService) {
    this.mediaService = mediaService;
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @ResponseStatus(HttpStatus.CREATED)
  public Map<String, Object> upload(@RequestParam("file") MultipartFile file,
                                    @AuthenticationPrincipal Jwt jwt) throws IOException {
    UUID who = UUID.fromString(jwt.getSubject());
    Media saved = mediaService.upload(file, who);
    return Map.of(
        "id", saved.getId(),
        "filename", saved.getFilename(),
        "mimeType", saved.getMimeType(),
        "byteCount", saved.getByteCount(),
        "url", "/api/media/" + saved.getId()
    );
  }

  @GetMapping("/{id}")
  public ResponseEntity<byte[]> get(@PathVariable UUID id) {
    Media m = mediaService.find(id);
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(m.getMimeType()))
        .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
        .body(m.getBytes());
  }
}
