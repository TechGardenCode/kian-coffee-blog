package sh.kian.blog.post;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import sh.kian.blog.post.dto.CreatePostDto;
import sh.kian.blog.post.dto.PostDto;
import sh.kian.blog.post.dto.PostSummaryDto;
import sh.kian.blog.post.dto.RenderRequestDto;
import sh.kian.blog.post.dto.RenderResponseDto;
import sh.kian.blog.post.dto.UpdatePostDto;
import sh.kian.blog.render.MarkdownRenderer;
import sh.kian.blog.render.ReadingTime;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/api/posts")
public class PostController {

  private final PostService postService;
  private final MarkdownRenderer markdownRenderer;
  private final ReadingTime readingTime;

  public PostController(PostService postService,
                        MarkdownRenderer markdownRenderer,
                        ReadingTime readingTime) {
    this.postService = postService;
    this.markdownRenderer = markdownRenderer;
    this.readingTime = readingTime;
  }

  @GetMapping
  public ResponseEntity<Page<PostSummaryDto>> list(@RequestParam(required = false) String tag,
                                                   @RequestParam(defaultValue = "0") int page,
                                                   @RequestParam(defaultValue = "20") int size) {
    int safeSize = Math.max(1, Math.min(100, size));
    Page<PostSummaryDto> body = postService.listPublished(tag, Math.max(0, page), safeSize);
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60))
            .cachePublic()
            .staleWhileRevalidate(Duration.ofSeconds(300)))
        .body(body);
  }

  @GetMapping("/{slug}")
  public ResponseEntity<PostDto> getBySlug(@PathVariable String slug) {
    PostDto dto = postService.findPublishedBySlug(slug);
    if (dto == null) {
      throw new PostNotFoundException(slug);
    }
    return ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(Duration.ofSeconds(60))
            .cachePublic()
            .staleWhileRevalidate(Duration.ofSeconds(300)))
        .lastModified(dto.updatedAt().toInstant())
        .body(dto);
  }

  @GetMapping("/id/{id}")
  public PostDto getById(@PathVariable UUID id) {
    return postService.findById(id);
  }

  @PostMapping
  public ResponseEntity<PostDto> create(@Valid @RequestBody CreatePostDto dto,
                                        @AuthenticationPrincipal Jwt jwt) {
    UUID authorSub = UUID.fromString(jwt.getSubject());
    PostDto created = postService.create(dto, authorSub);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
        .path("/id/{id}")
        .buildAndExpand(created.id())
        .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @PutMapping("/{id}")
  public PostDto update(@PathVariable UUID id, @Valid @RequestBody UpdatePostDto dto) {
    return postService.update(id, dto);
  }

  @PostMapping("/{id}/publish")
  public PostDto publish(@PathVariable UUID id) {
    return postService.publish(id);
  }

  @PostMapping("/{id}/unpublish")
  public PostDto unpublish(@PathVariable UUID id) {
    return postService.unpublish(id);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    postService.softDelete(id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/render")
  public RenderResponseDto render(@RequestBody RenderRequestDto req) {
    String md = req.bodyMd() == null ? "" : req.bodyMd();
    return new RenderResponseDto(markdownRenderer.render(md), readingTime.minutesFor(md));
  }
}
