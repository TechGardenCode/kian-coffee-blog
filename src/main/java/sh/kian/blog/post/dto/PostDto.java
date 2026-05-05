package sh.kian.blog.post.dto;

import sh.kian.blog.post.Post;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PostDto(
    UUID id,
    String slug,
    String title,
    String description,
    String bodyMd,
    String bodyHtml,
    List<String> tags,
    String status,
    OffsetDateTime publishedAt,
    Integer readingMinutes,
    UUID coverImageId,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
  public static PostDto from(Post p) {
    return new PostDto(
        p.getId(),
        p.getSlug(),
        p.getTitle(),
        p.getDescription(),
        p.getBodyMd(),
        p.getBodyHtml(),
        List.copyOf(p.getTags()),
        p.getStatus().dbValue(),
        p.getPublishedAt(),
        p.getReadingMinutes(),
        p.getCoverImage() == null ? null : p.getCoverImage().getId(),
        p.getCreatedAt(),
        p.getUpdatedAt()
    );
  }
}
