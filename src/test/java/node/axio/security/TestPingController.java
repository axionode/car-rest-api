package node.axio.security;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/test")
public class TestPingController {

    @GetMapping("/ping")
    public ResponseEntity<String> get() {
        return ResponseEntity.ok("ok");
    }

    @PostMapping("/ping")
    public ResponseEntity<String> post() {
        return ResponseEntity.ok("ok");
    }
}
