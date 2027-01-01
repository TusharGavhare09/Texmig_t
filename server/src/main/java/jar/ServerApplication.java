package jar;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.*;

@SpringBootApplication
public class ServerApplication {
    public static void main(String[] args) { SpringApplication.run(ServerApplication.class, args); }

    @Bean
   WebMvcConfigurer cors(@org.springframework.beans.factory.annotation.Value("${CLIENT_URL:http://localhost:5173}") String clientUrl)  {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry r) {
                r.addMapping("/**").allowedOrigins(clientUrl);
            }
        };
    }
}
