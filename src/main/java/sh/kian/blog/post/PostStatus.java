package sh.kian.blog.post;

public enum PostStatus {
  DRAFT("draft"),
  PUBLISHED("published"),
  ARCHIVED("archived");

  private final String dbValue;

  PostStatus(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static PostStatus fromDb(String s) {
    for (PostStatus v : values()) {
      if (v.dbValue.equals(s)) {
        return v;
      }
    }
    throw new IllegalArgumentException("Unknown post status: " + s);
  }
}
