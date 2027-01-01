package jar;

import java.util.Map;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public UserController(UserRepository users) {
        this.users = users;
    }

    record AuthRequest(String name, String email, String password) {}

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody AuthRequest req) {
        if (req.name() == null || req.email() == null || req.password() == null)
            return Map.of("success", false, "message", "Missing Details");
        if (users.findByEmail(req.email()) != null)
            return Map.of("success", false, "message", "User already exists");

        User u = new User();
        u.name = req.name();
        u.email = req.email();
        u.password = encoder.encode(req.password());
        users.save(u);
        return Map.of("success", true, "message", "Registered");
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody AuthRequest req) {
        User u = users.findByEmail(req.email());
        if (u == null || req.password() == null || !encoder.matches(req.password(), u.password))
            return Map.of("success", false, "message", "Invalid credentials");
        return Map.of("success", true, "name", u.name);
    }
}