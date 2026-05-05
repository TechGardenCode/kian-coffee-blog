package sh.kian.blog.render;

import org.springframework.stereotype.Component;

@Component
public class ReadingTime {

  private static final int WORDS_PER_MINUTE = 220;

  public int minutesFor(String markdown) {
    if (markdown == null || markdown.isBlank()) {
      return 1;
    }
    int wordCount = markdown.trim().split("\\s+").length;
    int minutes = (wordCount + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE;
    return Math.max(1, minutes);
  }
}
