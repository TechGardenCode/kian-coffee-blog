package sh.kian.blog.feed;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SitemapController {

  @GetMapping(value = "/sitemap.xml", produces = "application/xml; charset=UTF-8")
  public String sitemap() {
    return """
        <?xml version="1.0" encoding="UTF-8"?>
        <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9"></urlset>
        """;
  }
}
