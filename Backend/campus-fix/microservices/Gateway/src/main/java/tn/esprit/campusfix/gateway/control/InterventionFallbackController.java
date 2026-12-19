package tn.esprit.campusfix.gateway.control;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InterventionFallbackController {

    // Le forward conserve la methode HTTP : le repli accepte aussi POST, PUT et DELETE.
    @RequestMapping("/fallback/intervention")
    public ResponseEntity<Map<String, Object>> interventionFallback() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "message", "Service Intervention temporairement indisponible",
                "service", "intervention",
                "degraded", true));
    }
}
