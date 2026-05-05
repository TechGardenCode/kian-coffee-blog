package sh.kian.blog.render;

import org.springframework.stereotype.Component;
import sh.kian.blog.post.PostRepository;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class SlugGenerator {

  private static final Pattern NON_ALPHANUM = Pattern.compile("[^a-z0-9]+");
  private static final Pattern EDGE_HYPHEN = Pattern.compile("(^-+|-+$)");
  private static final int MAX_LENGTH = 80;

  private final PostRepository repository;

  public SlugGenerator(PostRepository repository) {
    this.repository = repository;
  }

  /** Generates a unique slug from a freeform string (typically a post title). */
  public String generate(String input) {
    return ensureUnique(baseSlug(input));
  }

  /** Normalizes a user-supplied slug and ensures it's unique. */
  public String ensureUnique(String desired) {
    String base = baseSlug(desired);
    if (base.isEmpty()) {
      base = "post";
    }
    if (!repository.existsBySlug(base)) {
      return base;
    }
    int n = 2;
    while (repository.existsBySlug(base + "-" + n)) {
      n++;
    }
    return base + "-" + n;
  }

  /** Pure: lowercase ASCII, hyphenated, no diacritics, no edge hyphens. */
  public static String baseSlug(String input) {
    if (input == null) {
      return "";
    }
    String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
        .toLowerCase(Locale.ROOT);
    String hyphenated = NON_ALPHANUM.matcher(normalized).replaceAll("-");
    String trimmed = EDGE_HYPHEN.matcher(hyphenated).replaceAll("");
    if (trimmed.length() > MAX_LENGTH) {
      trimmed = trimmed.substring(0, MAX_LENGTH);
      trimmed = EDGE_HYPHEN.matcher(trimmed).replaceAll("");
    }
    return trimmed;
  }
}
