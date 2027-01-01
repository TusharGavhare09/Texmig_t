package jar;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("users")
public class User {
    @Id
    public String id;
    public String name;
    public String email;
    public String password;
    public int creditBalance = 5;
}