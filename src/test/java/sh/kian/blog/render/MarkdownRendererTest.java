package sh.kian.blog.render;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarkdownRendererTest {

  private final MarkdownRenderer renderer = new MarkdownRenderer();

  @Test
  void renders_paragraphs() {
    String html = renderer.render("Hello **world**.");
    assertThat(html).contains("<p>").contains("<strong>world</strong>");
  }

  @Test
  void renders_fenced_code_with_language_class() {
    String html = renderer.render("""
        ```rust
        fn main() {}
        ```
        """);
    assertThat(html).contains("<pre>").contains("<code class=\"language-rust\">");
  }

  @Test
  void renders_gfm_tables() {
    String html = renderer.render("""
        | a | b |
        |---|---|
        | 1 | 2 |
        """);
    assertThat(html).contains("<table>").contains("<th>a</th>");
  }

  @Test
  void strips_inline_script_tags() {
    String html = renderer.render("Hello <script>alert(1)</script> world");
    assertThat(html).doesNotContain("<script");
    assertThat(html).doesNotContain("alert(1)");
  }

  @Test
  void strips_event_handlers_on_links() {
    String html = renderer.render("[click](javascript:alert(1))");
    assertThat(html).doesNotContain("javascript:");
  }

  @Test
  void blank_input_yields_empty_string() {
    assertThat(renderer.render("")).isEmpty();
    assertThat(renderer.render(null)).isEmpty();
  }

  @Test
  void heading_anchor_id_survives_sanitizer() {
    String html = renderer.render("## Hello world\n");
    assertThat(html).contains("<h2").contains("id=\"hello-world\"");
  }
}
