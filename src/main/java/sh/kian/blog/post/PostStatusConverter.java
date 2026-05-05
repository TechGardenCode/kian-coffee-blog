package sh.kian.blog.post;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class PostStatusConverter implements AttributeConverter<PostStatus, String> {

  @Override
  public String convertToDatabaseColumn(PostStatus attribute) {
    return attribute == null ? null : attribute.dbValue();
  }

  @Override
  public PostStatus convertToEntityAttribute(String dbData) {
    return dbData == null ? null : PostStatus.fromDb(dbData);
  }
}
