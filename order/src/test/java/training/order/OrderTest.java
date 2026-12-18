package training.order;

import java.util.UUID;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import static org.junit.jupiter.api.Assertions.*;

class OrderTest {
    @Test void orderContainsAmountAndReturnsIdentifier() {
        var controller = new OrderController(command -> {
            String[] parts = command.split("\\|");
            assertEquals("CREATE", parts[0]);
            UUID.fromString(parts[1]);
            assertEquals("12.50", parts[2]);
            assertEquals("a@example.test", parts[3]);
            return "CREATED";
        });
        var result = controller.create(new OrderController.Request(new BigDecimal("12.5"), "a@example.test"));
        assertEquals(200, result.getStatusCode().value());
        UUID.fromString(result.getBody().get("id"));
    }

    @Test void invalidOrderNeverReachesQueue() {
        var controller = new OrderController(command -> fail("Should not send"));
        for (String value : new String[]{"-1","0","0.001","1E12"}) {
            assertEquals(400, controller.create(new OrderController.Request(new BigDecimal(value), "a@example.test"))
                    .getStatusCode().value());
        }
        assertEquals(400, controller.create(new OrderController.Request(BigDecimal.ONE,"invalid")).getStatusCode().value());
    }

    @Test void unavailableBroker() {
        var controller = new OrderController(command -> { throw new AmqpException("Offline"); });
        assertEquals(503, controller.create(new OrderController.Request(BigDecimal.ONE,"a@example.test"))
                .getStatusCode().value());
    }
}
