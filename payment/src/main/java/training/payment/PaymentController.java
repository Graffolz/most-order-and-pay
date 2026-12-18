package training.payment;

import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.AmqpException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class PaymentController {
    private final Commands commands;

    public PaymentController(Commands commands) { this.commands = commands; }

    public record Request(String card_number) {
        @Override public String toString() { return "PaymentRequest"; }
    }

    @PostMapping("/payment")
    public ResponseEntity<Map<String,String>> pay(@RequestParam UUID id, @RequestBody Request request) {
        if (!"0000000000000000".equals(request.card_number())) {
            return ResponseEntity.badRequest().body(Map.of("error","Use only the demo number"));
        }
        try {
            return switch (commands.send("PAY|" + id)) {
                case "PAID" -> ResponseEntity.ok(Map.of("id",id.toString(),"status","PAID"));
                case "MISSING" -> ResponseEntity.status(404).body(Map.of("error","Order not found"));
                case "PAID_ALREADY" -> ResponseEntity.status(409).body(Map.of("error","Already paid"));
                default -> unavailable();
            };
        } catch (AmqpException ex) {
            return unavailable();
        }
    }

    private ResponseEntity<Map<String,String>> unavailable() {
        return ResponseEntity.status(503).body(Map.of("error","Order service unavailable"));
    }
}
