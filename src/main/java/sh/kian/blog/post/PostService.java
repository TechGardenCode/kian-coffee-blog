package sh.kian.blog.post;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sh.kian.blog.media.Media;
import sh.kian.blog.media.MediaRepository;
import sh.kian.blog.post.dto.CreatePostDto;
import sh.kian.blog.post.dto.PostDto;
import sh.kian.blog.post.dto.PostSummaryDto;
import sh.kian.blog.post.dto.UpdatePostDto;
import sh.kian.blog.render.MarkdownRenderer;
import sh.kian.blog.render.ReadingTime;
import sh.kian.blog.render.SlugGenerator;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PostService {

  private final PostRepository postRepository;
  private final MediaRepository mediaRepository;
  private final MarkdownRenderer markdownRenderer;
  private final ReadingTime readingTime;
  private final SlugGenerator slugGenerator;

  public PostService(PostRepository postRepository,
                     MediaRepository mediaRepository,
                     MarkdownRenderer markdownRenderer,
                     ReadingTime readingTime,
                     SlugGenerator slugGenerator) {
    this.postRepository = postRepository;
    this.mediaRepository = mediaRepository;
    this.markdownRenderer = markdownRenderer;
    this.readingTime = readingTime;
    this.slugGenerator = slugGenerator;
  }

  @Transactional(readOnly = true)
  @Cacheable(cacheNames = "posts-list", key = "T(java.util.Objects).hash(#tag, #page, #size)")
  public Page<PostSummaryDto> listPublished(String tag, int page, int size) {
    Pageable pageable = PageRequest.of(page, size, Sort.unsorted());
    return postRepository.findPublic(PostStatus.PUBLISHED, tag, pageable)
        .map(PostSummaryDto::from);
  }

  @Transactional(readOnly = true)
  @Cacheable(cacheNames = "post", key = "#slug", unless = "#result == null")
  public PostDto findPublishedBySlug(String slug) {
    return postRepository.findBySlugAndDeletedAtIsNull(slug)
        .filter(p -> p.getStatus() == PostStatus.PUBLISHED)
        .map(PostDto::from)
        .orElse(null);
  }

  @Transactional(readOnly = true)
  public PostDto findById(UUID id) {
    return postRepository.findByIdAndDeletedAtIsNull(id)
        .map(PostDto::from)
        .orElseThrow(() -> new PostNotFoundException(id));
  }

  @Transactional
  @CacheEvict(cacheNames = {"post", "posts-list", "feed"}, allEntries = true)
  public PostDto create(CreatePostDto dto, UUID authorSub) {
    String slug = (dto.slug() == null || dto.slug().isBlank())
        ? slugGenerator.generate(dto.title())
        : slugGenerator.ensureUnique(dto.slug());

    String html = markdownRenderer.render(dto.bodyMd());
    Post post = new Post();
    post.setId(UUID.randomUUID());
    post.setSlug(slug);
    post.setTitle(dto.title());
    post.setDescription(dto.description());
    post.setBodyMd(dto.bodyMd());
    post.setBodyHtml(html);
    post.setBodyHtmlAt(OffsetDateTime.now());
    post.setReadingMinutes(readingTime.minutesFor(dto.bodyMd()));
    post.setTags(normalizeTags(dto.tags()));
    post.setStatus(PostStatus.DRAFT);
    post.setAuthorSub(authorSub);
    post.setCoverImage(resolveCover(dto.coverImageId()));
    Post saved = postRepository.save(post);
    return PostDto.from(saved);
  }

  @Transactional
  @CacheEvict(cacheNames = {"post", "posts-list", "feed"}, allEntries = true)
  public PostDto update(UUID id, UpdatePostDto dto) {
    Post post = postRepository.findByIdAndDeletedAtIsNull(id)
        .orElseThrow(() -> new PostNotFoundException(id));

    if (dto.title() != null && !dto.title().isBlank()) {
      post.setTitle(dto.title());
    }
    if (dto.slug() != null && !dto.slug().isBlank() && !dto.slug().equals(post.getSlug())) {
      post.setSlug(slugGenerator.ensureUnique(dto.slug()));
    }
    if (dto.description() != null) {
      post.setDescription(dto.description());
    }
    if (dto.bodyMd() != null) {
      post.setBodyMd(dto.bodyMd());
      post.setBodyHtml(markdownRenderer.render(dto.bodyMd()));
      post.setBodyHtmlAt(OffsetDateTime.now());
      post.setReadingMinutes(readingTime.minutesFor(dto.bodyMd()));
    }
    if (dto.tags() != null) {
      post.setTags(normalizeTags(dto.tags()));
    }
    if (dto.coverImageId() != null) {
      post.setCoverImage(resolveCover(dto.coverImageId()));
    }
    return PostDto.from(post);
  }

  @Transactional
  @CacheEvict(cacheNames = {"post", "posts-list", "feed"}, allEntries = true)
  public PostDto publish(UUID id) {
    Post post = postRepository.findByIdAndDeletedAtIsNull(id)
        .orElseThrow(() -> new PostNotFoundException(id));
    post.setStatus(PostStatus.PUBLISHED);
    if (post.getPublishedAt() == null) {
      post.setPublishedAt(OffsetDateTime.now());
    }
    return PostDto.from(post);
  }

  @Transactional
  @CacheEvict(cacheNames = {"post", "posts-list", "feed"}, allEntries = true)
  public PostDto unpublish(UUID id) {
    Post post = postRepository.findByIdAndDeletedAtIsNull(id)
        .orElseThrow(() -> new PostNotFoundException(id));
    post.setStatus(PostStatus.DRAFT);
    return PostDto.from(post);
  }

  @Transactional
  @CacheEvict(cacheNames = {"post", "posts-list", "feed"}, allEntries = true)
  public void softDelete(UUID id) {
    Post post = postRepository.findByIdAndDeletedAtIsNull(id)
        .orElseThrow(() -> new PostNotFoundException(id));
    post.setDeletedAt(OffsetDateTime.now());
  }

  private List<String> normalizeTags(List<String> input) {
    if (input == null) {
      return new ArrayList<>();
    }
    return input.stream()
        .filter(t -> t != null && !t.isBlank())
        .map(String::trim)
        .map(String::toLowerCase)
        .distinct()
        .toList();
  }

  private Media resolveCover(UUID id) {
    if (id == null) {
      return null;
    }
    return mediaRepository.findById(id)
        .orElseThrow(() -> new IllegalArgumentException("cover image not found: " + id));
  }
}
