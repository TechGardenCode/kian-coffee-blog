package sh.kian.blog.media;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "media", schema = "blog")
public class Media {

  @Id
  @Column(name = "id", nullable = false)
  private UUID id;

  @Column(name = "filename", nullable = false)
  private String filename;

  @Column(name = "mime_type", nullable = false)
  private String mimeType;

  @Column(name = "bytes", nullable = false)
  private byte[] bytes;

  @Column(name = "byte_count", nullable = false)
  private int byteCount;

  @Column(name = "width")
  private Integer width;

  @Column(name = "height")
  private Integer height;

  @Column(name = "uploaded_by", nullable = false)
  private UUID uploadedBy;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  public UUID getId() { return id; }
  public void setId(UUID id) { this.id = id; }

  public String getFilename() { return filename; }
  public void setFilename(String filename) { this.filename = filename; }

  public String getMimeType() { return mimeType; }
  public void setMimeType(String mimeType) { this.mimeType = mimeType; }

  public byte[] getBytes() { return bytes; }
  public void setBytes(byte[] bytes) { this.bytes = bytes; }

  public int getByteCount() { return byteCount; }
  public void setByteCount(int byteCount) { this.byteCount = byteCount; }

  public Integer getWidth() { return width; }
  public void setWidth(Integer width) { this.width = width; }

  public Integer getHeight() { return height; }
  public void setHeight(Integer height) { this.height = height; }

  public UUID getUploadedBy() { return uploadedBy; }
  public void setUploadedBy(UUID uploadedBy) { this.uploadedBy = uploadedBy; }

  public OffsetDateTime getCreatedAt() { return createdAt; }
}
