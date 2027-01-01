package jar;

import java.util.Base64;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/image")
public class ImageController {
    private final AuthService auth;
    private final ImageRecordRepository images;
    private final String apiKey;
    private final RestClient client = RestClient.create();

    public ImageController(AuthService auth, ImageRecordRepository images,
                           @Value("${CLIPDROP_API}") String apiKey) {
        this.auth = auth;
        this.images = images;
        this.apiKey = apiKey.replaceAll("[\"'\\s;]", "");
    }

    record Request(String prompt, String image) {}

    @PostMapping("/generate-image")
    public Map<String, Object> generate(@RequestHeader("token") String token, @RequestBody Request req) {
        String id = auth.userId(token);
        if (req.prompt() == null || req.prompt().isBlank()) return fail("Enter a prompt");
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("prompt", req.prompt());
        Map<String, Object> result = callClipDrop(id, "text-to-image/v1", form);
        if (Boolean.TRUE.equals(result.get("success"))) {
            ImageRecord r = new ImageRecord();
            r.userId = id;
            r.prompt = req.prompt();
            r.image = (String) result.get("resultImage");
            images.save(r);
        }
        return result;
    }

    @PostMapping("/remove-background")
    public Map<String, Object> removeBackground(@RequestHeader("token") String token, @RequestBody Request req) {
        String id = auth.userId(token);
        if (req.image() == null || !req.image().startsWith("data:image/")) return fail("Generate an image first");
        byte[] input = Base64.getDecoder().decode(req.image().substring(req.image().indexOf(',') + 1));
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("image_file", new ByteArrayResource(input) {
            @Override
            public String getFilename() { return "image.png"; }
        });
        return callClipDrop(id, "remove-background/v1", form);
    }

    @GetMapping("/history")
    public Map<String, Object> history(@RequestHeader("token") String token) {
        return Map.of("success", true, "images", images.findTop12ByUserIdOrderByIdDesc(auth.userId(token)));
    }

    /** Takes 1 credit, calls ClipDrop, and returns the credit if the call fails. */
    private Map<String, Object> callClipDrop(String userId, String path,
                                             LinkedMultiValueMap<String, Object> form) {
        User user = auth.changeCredits(userId, -1);
        if (user == null) return Map.of("success", false, "message", "No Credit Balance", "creditBalance", 0);
        try {
            byte[] image = client.post().uri("https://clipdrop-api.co/" + path)
                    .header("x-api-key", apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form).retrieve().body(byte[].class);
            return Map.of("success", true, "creditBalance", user.creditBalance,
                    "resultImage", "data:image/png;base64," + Base64.getEncoder().encodeToString(image));
        } catch (Exception e) {
            System.out.println("CLIPDROP ERROR: " + e);
            auth.changeCredits(userId, 1);
            return fail("Image service failed. Check the ClipDrop key.");
        }
    }

    private static Map<String, Object> fail(String message) {
        return Map.of("success", false, "message", message);
    }
}
