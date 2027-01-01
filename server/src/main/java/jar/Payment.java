package jar;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("payments")
public class Payment {
    @Id public String id;
    public String orderId;
    public String userId;
    public int credits;
    public boolean paid;
}
