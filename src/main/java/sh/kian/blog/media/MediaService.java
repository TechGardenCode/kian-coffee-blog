package sh.kian.blog.media;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaService {

  private final MediaRepository repository;
  private final long maxBytes;
  private final Set<String> acceptedMime;

  public MediaService(MediaRepository repository,
                      @Value("${blog.upload.max-bytes:5242880}") long maxBytes,
                      @Value("${blog.upload.accepted-mime}") String acceptedMime) {
    this.repository = repository;
    this.maxBytes = maxBytes;
    this.acceptedMime = Set.of(acceptedMime.split(","));
  }

  @Transactional
  public Media upload(MultipartFile file, UUID uploadedBy) throws IOException {
    if (file.isEmpty()) {
      throw new IllegalArgumentException("empty upload");
    }
    if (file.getSize() > maxBytes) {
      throw new IllegalArgumentException("upload exceeds " + maxBytes + " bytes");
    }
    String mime = file.getContentType();
    if (mime == null || !acceptedMime.contains(mime)) {
      throw new IllegalArgumentException("unsupported mime type: " + mime);
    }
    Media m = new Media();
    m.setId(UUID.randomUUID());
    m.setFilename(safeFilename(file.getOriginalFilename()));
    m.setMimeType(mime);
    m.setBytes(file.getBytes());
    m.setByteCount((int) file.getSize());
    m.setUploadedBy(uploadedBy);
    return repository.save(m);
  }

  @Transactional(readOnly = true)
  public Media find(UUID id) {
    return repository.findById(id)
        .orElseThrow(() -> new MediaNotFoundException(id));
  }

  private static String safeFilename(String original) {
    if (original == null || original.isBlank()) {
      return "upload";
    }
    return original.replaceAll("[^A-Za-z0-9._-]", "_");
  }
}
