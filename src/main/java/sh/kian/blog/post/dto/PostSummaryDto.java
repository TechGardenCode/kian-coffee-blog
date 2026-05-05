package sh.kian.blog.post.dto;

import sh.kian.blog.post.Post;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PostSummaryDto(
    UUID id,
    String slug,
    String title,
    String description,
    List<String> tags,
    String status,
    OffsetDateTime publishedAt,
    Integer readingMinutes,
    UUID coverImageId,
    OffsetDateTime updatedAt
) {
  public static PostSummaryDto from(Post p) {
    return new PostSummaryDto(
        p.getId(),
        p.getSlug(),
        p.getTitle(),
        p.getDescription(),
        List.copyOf(p.getTags()),
        p.getStatus().dbValue(),
        p.getPublishedAt(),
        p.getReadingMinutes(),
        p.getCoverImage() == null ? null : p.getCoverImage().getId(),
        p.getUpdatedAt()
    );
  }
}
