package sh.kian.blog.render;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlugGeneratorTest {

  @Test
  void lowercases_and_hyphenates() {
    assertThat(SlugGenerator.baseSlug("Hello World")).isEqualTo("hello-world");
  }

  @Test
  void strips_punctuation_and_collapses_runs() {
    assertThat(SlugGenerator.baseSlug("Foo, bar — & baz??!  qux")).isEqualTo("foo-bar-baz-qux");
  }

  @Test
  void normalizes_diacritics() {
    assertThat(SlugGenerator.baseSlug("Café Münch")).isEqualTo("cafe-munch");
  }

  @Test
  void trims_edge_hyphens() {
    assertThat(SlugGenerator.baseSlug("--hi--")).isEqualTo("hi");
  }

  @Test
  void empty_input_yields_empty_string() {
    assertThat(SlugGenerator.baseSlug("")).isEmpty();
    assertThat(SlugGenerator.baseSlug("---")).isEmpty();
    assertThat(SlugGenerator.baseSlug(null)).isEmpty();
  }

  @Test
  void truncates_long_input() {
    String slug = SlugGenerator.baseSlug("a".repeat(200));
    assertThat(slug.length()).isLessThanOrEqualTo(80);
  }
}
