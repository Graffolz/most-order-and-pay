package training.order;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.springframework.amqp.AmqpException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class OrderController {
    private final Commands commands;

    public OrderController(Commands commands) { this.commands = commands; }

    public record Request(BigDecimal amount, String email) {
        @Override public String toString() { return "OrderRequest"; }
    }

    @PostMapping("/order")
    public ResponseEntity<Map<String,String>> create(@RequestBody Request order) {
        var amount = order.amount();
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.scale() < -8
                || amount.precision() - amount.scale() > 9 || order.email() == null
                || !order.email().matches("[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,120}\\.[A-Za-z]{2,24}")) {
            return ResponseEntity.badRequest().body(Map.of("error","Invalid amount or email"));
        }
        String id = UUID.randomUUID().toString();
        try {
            String result = commands.send("CREATE|" + id + "|" + amount.setScale(2).toPlainString() + "|" + order.email());
            if ("CREATED".equals(result)) return ResponseEntity.status(201).body(Map.of("id",id,"status",result));
        } catch (AmqpException ex) {
            return unavailable();
        }
        return unavailable();
    }

    private ResponseEntity<Map<String,String>> unavailable() {
        return ResponseEntity.status(503).body(Map.of("error","Order service unavailable"));
    }
}
