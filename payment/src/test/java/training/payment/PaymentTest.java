package training.payment;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import static org.junit.jupiter.api.Assertions.*;

class PaymentTest {
    private final UUID id = UUID.randomUUID();
    private final PaymentController.Request demo = new PaymentController.Request("0000000000000000");

    @Test void mapsOutcomesAndSendsOnlyId() {
        for (var entry : java.util.Map.of("PAID",200,"MISSING",404,"PAID_ALREADY",409,"UNAVAILABLE",503).entrySet()) {
            var controller = new PaymentController(command -> {
                assertEquals("PAY|" + id,command);
                return entry.getKey();
            });
            assertEquals(entry.getValue(), controller.pay(id,demo).getStatusCode().value());
        }
    }

    @Test void invalidNumberNeverReachesQueue() {
        var controller = new PaymentController(command -> fail("Should not send"));
        assertEquals(400, controller.pay(id,new PaymentController.Request("invalid")).getStatusCode().value());
        assertFalse(demo.toString().contains(demo.card_number()));
    }

    @Test void unavailableBroker() {
        var controller = new PaymentController(command -> { throw new AmqpException("Offline"); });
        assertEquals(503, controller.pay(id,demo).getStatusCode().value());
    }
}
