package jar;

import java.util.Map;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserRepository users;
    private final AuthService auth;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserController(UserRepository users, AuthService auth) {
        this.users = users;
        this.auth = auth;
    }

    record AuthRequest(String name, String email, String password) {}

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody AuthRequest req) {
        if (blank(req.name()) || blank(req.email()) || blank(req.password()))
            return fail("Missing Details");
        if (users.findByEmail(req.email()) != null) return fail("User already exists");
        User u = new User();
        u.name = req.name();
        u.email = req.email();
        u.password = encoder.encode(req.password());
        return success(users.save(u));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody AuthRequest req) {
        User u = users.findByEmail(req.email());
        if (u == null || req.password() == null || !encoder.matches(req.password(), u.password))
            return fail("Invalid credentials");
        return success(u);
    }

    @GetMapping("/credits")
    public Map<String, Object> credits(@RequestHeader("token") String token) {
        User u = users.findById(auth.userId(token)).orElseThrow();
        return Map.of("success", true, "credits", u.creditBalance, "user", Map.of("name", u.name));
    }

    private Map<String, Object> success(User u) {
        return Map.of("success", true, "token", auth.createToken(u.id), "user", Map.of("name", u.name));
    }

    private static Map<String, Object> fail(String message) {
        return Map.of("success", false, "message", message);
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }
}
