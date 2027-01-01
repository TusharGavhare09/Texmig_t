package jar;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.*;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/payment")
public class PaymentController {
    record Plan(int rupees, int credits) {}

    // Prices are decided here, never by the browser
    private static final Map<String, Plan> PLANS = Map.of(
            "Basic", new Plan(10, 100), "Advanced", new Plan(50, 500), "Business", new Plan(250, 5000));

    private final AuthService auth;
    private final PaymentRepository payments;
    private final MongoTemplate mongo;
    private final String keyId;
    private final String keySecret;

    public PaymentController(AuthService auth, PaymentRepository payments, MongoTemplate mongo,
                             @Value("${RAZORPAY_KEY_ID:}") String keyId,
                             @Value("${RAZORPAY_KEY_SECRET:}") String keySecret) {
        this.auth = auth;
        this.payments = payments;
        this.mongo = mongo;
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    record OrderRequest(String planId) {}
    record VerifyRequest(String razorpay_order_id, String razorpay_payment_id, String razorpay_signature) {}

    @PostMapping("/order")
    public Map<String, Object> order(@RequestHeader("token") String token, @RequestBody OrderRequest req) {
        String userId = auth.userId(token);
        Plan plan = req.planId() == null ? null : PLANS.get(req.planId());
        if (plan == null) return fail("Unknown plan");
        if (keyId.isBlank() || keySecret.isBlank()) return fail("Add Razorpay keys in .env");

        Map<?, ?> order = RestClient.create().post().uri("https://api.razorpay.com/v1/orders")
                .headers(h -> h.setBasicAuth(keyId, keySecret))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("amount", plan.rupees() * 100, "currency", "INR"))
                .retrieve().body(Map.class);

        Payment p = new Payment();
        p.orderId = (String) order.get("id");
        p.userId = userId;
        p.credits = plan.credits();
        payments.save(p);
        return Map.of("success", true, "key", keyId, "orderId", p.orderId, "amount", plan.rupees() * 100);
    }

    @PostMapping("/verify")
    public Map<String, Object> verify(@RequestHeader("token") String token, @RequestBody VerifyRequest req)
            throws Exception {
        String userId = auth.userId(token);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String expected = HexFormat.of().formatHex(mac.doFinal(
                (req.razorpay_order_id() + "|" + req.razorpay_payment_id()).getBytes(StandardCharsets.UTF_8)));
        if (req.razorpay_signature() == null
                || !MessageDigest.isEqual(expected.getBytes(), req.razorpay_signature().getBytes()))
            return fail("Payment not verified");

        // Marks the order paid only once, so credits cannot be added twice
        Payment p = mongo.findAndModify(
                Query.query(Criteria.where("orderId").is(req.razorpay_order_id())
                        .and("userId").is(userId).and("paid").is(false)),
                new Update().set("paid", true), Payment.class);
        if (p == null) return fail("Order already used or not found");
        auth.changeCredits(userId, p.credits);
        return Map.of("success", true, "message", "Credits added");
    }

    private static Map<String, Object> fail(String message) {
        return Map.of("success", false, "message", message);
    }
}
