package sh.kian.blog.post;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;
import sh.kian.blog.media.Media;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "post", schema = "blog")
public class Post {

  @Id
  @Column(name = "id", nullable = false)
  private UUID id;

  @Column(name = "slug", nullable = false, unique = true)
  private String slug;

  @Column(name = "title", nullable = false)
  private String title;

  @Column(name = "description")
  private String description;

  @Column(name = "body_md", nullable = false, columnDefinition = "TEXT")
  private String bodyMd;

  @Column(name = "body_html", columnDefinition = "TEXT")
  private String bodyHtml;

  @Column(name = "body_html_at")
  private OffsetDateTime bodyHtmlAt;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "cover_image_id")
  private Media coverImage;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(name = "tags", columnDefinition = "text[]")
  private List<String> tags = new ArrayList<>();

  @Column(name = "status", nullable = false)
  private PostStatus status = PostStatus.DRAFT;

  @Column(name = "published_at")
  private OffsetDateTime publishedAt;

  @Column(name = "reading_minutes")
  private Integer readingMinutes;

  @Column(name = "author_sub", nullable = false)
  private UUID authorSub;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private OffsetDateTime updatedAt;

  @Column(name = "deleted_at")
  private OffsetDateTime deletedAt;

  public UUID getId() { return id; }
  public void setId(UUID id) { this.id = id; }

  public String getSlug() { return slug; }
  public void setSlug(String slug) { this.slug = slug; }

  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }

  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }

  public String getBodyMd() { return bodyMd; }
  public void setBodyMd(String bodyMd) { this.bodyMd = bodyMd; }

  public String getBodyHtml() { return bodyHtml; }
  public void setBodyHtml(String bodyHtml) { this.bodyHtml = bodyHtml; }

  public OffsetDateTime getBodyHtmlAt() { return bodyHtmlAt; }
  public void setBodyHtmlAt(OffsetDateTime bodyHtmlAt) { this.bodyHtmlAt = bodyHtmlAt; }

  public Media getCoverImage() { return coverImage; }
  public void setCoverImage(Media coverImage) { this.coverImage = coverImage; }

  public List<String> getTags() { return tags; }
  public void setTags(List<String> tags) { this.tags = tags == null ? new ArrayList<>() : tags; }

  public PostStatus getStatus() { return status; }
  public void setStatus(PostStatus status) { this.status = status; }

  public OffsetDateTime getPublishedAt() { return publishedAt; }
  public void setPublishedAt(OffsetDateTime publishedAt) { this.publishedAt = publishedAt; }

  public Integer getReadingMinutes() { return readingMinutes; }
  public void setReadingMinutes(Integer readingMinutes) { this.readingMinutes = readingMinutes; }

  public UUID getAuthorSub() { return authorSub; }
  public void setAuthorSub(UUID authorSub) { this.authorSub = authorSub; }

  public OffsetDateTime getCreatedAt() { return createdAt; }

  public OffsetDateTime getUpdatedAt() { return updatedAt; }

  public OffsetDateTime getDeletedAt() { return deletedAt; }
  public void setDeletedAt(OffsetDateTime deletedAt) { this.deletedAt = deletedAt; }
}
