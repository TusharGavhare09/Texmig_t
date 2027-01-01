package jar;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("images")
public class ImageRecord {
    @Id public String id;
    public String userId;
    public String prompt;
    public String image;
}
