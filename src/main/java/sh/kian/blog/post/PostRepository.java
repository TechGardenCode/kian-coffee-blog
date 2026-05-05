package sh.kian.blog.post;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {

  @Query(value = """
      SELECT * FROM blog.post p
      WHERE p.deleted_at IS NULL
        AND p.status = :#{#status?.dbValue()}
        AND (CAST(:tag AS text) IS NULL OR :tag = ANY(p.tags))
      ORDER BY p.published_at DESC NULLS LAST
      """,
      countQuery = """
          SELECT count(*) FROM blog.post p
          WHERE p.deleted_at IS NULL
            AND p.status = :#{#status?.dbValue()}
            AND (CAST(:tag AS text) IS NULL OR :tag = ANY(p.tags))
          """,
      nativeQuery = true)
  Page<Post> findPublic(@Param("status") PostStatus status,
                        @Param("tag") String tag,
                        Pageable pageable);

  Optional<Post> findBySlugAndDeletedAtIsNull(String slug);

  Optional<Post> findByIdAndDeletedAtIsNull(UUID id);

  boolean existsBySlug(String slug);
}
