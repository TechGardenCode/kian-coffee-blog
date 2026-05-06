package sh.kian.blog.feed;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RssController {

  @GetMapping(value = "/feed/rss.xml", produces = "application/rss+xml; charset=UTF-8")
  public String rss() {
    return """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0"><channel>
          <title>kian.coffee blog</title>
          <link>https://kian.coffee/blog</link>
          <description>Notes on infrastructure, design, and code.</description>
        </channel></rss>
        """;
  }

  @GetMapping(value = "/feed/atom.xml", produces = MediaType.APPLICATION_XML_VALUE)
  public String atom() {
    return """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom">
          <title>kian.coffee blog</title>
          <id>https://kian.coffee/blog</id>
        </feed>
        """;
  }
}
