package sh.kian.blog.render;

import org.commonmark.Extension;
import org.commonmark.ext.autolink.AutolinkExtension;
import org.commonmark.ext.footnotes.FootnotesExtension;
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.ext.heading.anchor.HeadingAnchorExtension;
import org.commonmark.ext.task.list.items.TaskListItemsExtension;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

@Component
public class MarkdownRenderer {

  private static final List<Extension> EXTENSIONS = List.of(
      TablesExtension.create(),
      StrikethroughExtension.create(),
      AutolinkExtension.create(),
      FootnotesExtension.create(),
      HeadingAnchorExtension.create(),
      TaskListItemsExtension.create()
  );

  private static final PolicyFactory POLICY = new HtmlPolicyBuilder()
      .allowElements("p","br","hr","blockquote",
          "h1","h2","h3","h4","h5","h6",
          "ul","ol","li","dl","dt","dd",
          "strong","em","del","code","pre","kbd",
          "a","img","figure","figcaption",
          "table","thead","tbody","tr","th","td","caption",
          "details","summary","sup","sub","section","span","input")
      .allowAttributes("href","title").onElements("a")
      .allowAttributes("src","alt","title","width","height","loading").onElements("img")
      .allowAttributes("class").matching(Pattern.compile("language-[a-zA-Z0-9+#._-]+")).onElements("code")
      .allowAttributes("id").onElements("h1","h2","h3","h4","h5","h6")
      .allowAttributes("class").matching(Pattern.compile("(footnotes|task-list-item|footnote-ref|footnote-backref)"))
        .onElements("section","li","a","sup")
      .allowAttributes("type","disabled","checked").onElements("input")
      .allowAttributes("role","aria-label").onElements("section","a")
      .allowStandardUrlProtocols()
      .toFactory();

  private final Parser parser;
  private final HtmlRenderer renderer;

  public MarkdownRenderer() {
    this.parser = Parser.builder().extensions(EXTENSIONS).build();
    this.renderer = HtmlRenderer.builder().extensions(EXTENSIONS).build();
  }

  public String render(String markdown) {
    if (markdown == null || markdown.isBlank()) {
      return "";
    }
    String rawHtml = renderer.render(parser.parse(markdown));
    return POLICY.sanitize(rawHtml);
  }
}
