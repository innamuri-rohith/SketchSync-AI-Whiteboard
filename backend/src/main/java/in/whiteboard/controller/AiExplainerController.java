package in.whiteboard.controller;

import com.fasterxml.jackson.databind.JsonNode;
import in.whiteboard.service.ExplainerService;
import java.security.Principal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AiExplainerController {
    private final ExplainerService explainer;

    public AiExplainerController(ExplainerService explainer) {
        this.explainer = explainer;
    }

    @PostMapping("/api/boards/{id}/explain")
    ExplainerService.Explanation explain(@PathVariable String id, Principal user,
                                         @RequestBody JsonNode request) {
        return explainer.explain(id, user.getName(), request);
    }

    @PostMapping("/api/boards/{id}/write")
    ExplainerService.Explanation write(@PathVariable String id, Principal user,
                                       @RequestBody JsonNode request) {
        return explainer.writeTopic(id, user.getName(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalid(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> unavailable(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(Map.of("error", ex.getReason() == null ? "AI explanation failed." : ex.getReason()));
    }
}
