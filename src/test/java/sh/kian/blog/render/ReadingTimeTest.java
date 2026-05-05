package sh.kian.blog.render;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReadingTimeTest {

  private final ReadingTime rt = new ReadingTime();

  @Test
  void blank_yields_one() {
    assertThat(rt.minutesFor("")).isEqualTo(1);
    assertThat(rt.minutesFor("   ")).isEqualTo(1);
    assertThat(rt.minutesFor(null)).isEqualTo(1);
  }

  @Test
  void short_text_is_one_minute() {
    assertThat(rt.minutesFor("hello world")).isEqualTo(1);
  }

  @Test
  void rounds_up_partial_minute() {
    String oneAndChange = "word ".repeat(250);
    assertThat(rt.minutesFor(oneAndChange)).isEqualTo(2);
  }

  @Test
  void multi_minute_estimate() {
    String fiveMin = "word ".repeat(220 * 5);
    assertThat(rt.minutesFor(fiveMin)).isEqualTo(5);
  }
}
