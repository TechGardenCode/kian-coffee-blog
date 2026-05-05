package sh.kian.blog.post.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreatePostDto(
    @NotBlank @Size(max = 200) String title,
    @Size(max = 200) String slug,
    @Size(max = 500) String description,
    @NotBlank String bodyMd,
    List<String> tags,
    UUID coverImageId
) {}
