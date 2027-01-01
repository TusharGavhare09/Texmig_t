package jar;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Login tokens and credit changes. */
@Service
public class AuthService {
    private final SecretKey key;
    private final MongoTemplate mongo;

    public AuthService(@Value("${JWT_SECRET}") String secret, MongoTemplate mongo) throws Exception {
        this.key = Keys.hmacShaKeyFor(MessageDigest.getInstance("SHA-256")
                .digest(secret.getBytes(StandardCharsets.UTF_8)));
        this.mongo = mongo;
    }

    public String createToken(String userId) {
        return Jwts.builder().subject(userId)
                .expiration(new Date(System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000))
                .signWith(key).compact();
    }

    public String userId(String token) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login again");
        }
    }

    /** Adds or removes credits in one step. Returns null if there are not enough. */
    public User changeCredits(String userId, int amount) {
        Criteria c = Criteria.where("id").is(userId);
        if (amount < 0) c = c.and("creditBalance").gte(-amount);
        return mongo.findAndModify(Query.query(c), new Update().inc("creditBalance", amount),
                FindAndModifyOptions.options().returnNew(true), User.class);
    }
}
