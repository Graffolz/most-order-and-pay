package training.mailing;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import static org.junit.jupiter.api.Assertions.*;

class MailListenerTest {
    private final List<SimpleMailMessage> inbox = new ArrayList<>();
    private final MailSender fake = new MailSender() {
        public void send(SimpleMailMessage message) { inbox.add(message); }
        public void send(SimpleMailMessage... messages) { inbox.addAll(List.of(messages)); }
    };
    private final MailListener listener = new MailListener(fake);

    @Test void bothEventsProduceMessages() {
        UUID id = UUID.randomUUID();
        for (String event : List.of("CREATED","PAID")) {
            listener.receive(event + "|" + id + "|12.50|user@example.test");
        }
        assertEquals(2, inbox.size());
        assertTrue(inbox.get(0).getSubject().contains("создан"));
        assertTrue(inbox.get(1).getSubject().contains("оплачен"));
        for (var message : inbox) {
            assertArrayEquals(new String[]{"user@example.test"}, message.getTo());
            assertTrue(message.getText().contains(id.toString()));
            assertTrue(message.getText().contains("12.50"));
        }
    }

    @Test void refusesUnknownEventsAndExtraHeaders() {
        UUID id = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class, () -> listener.receive("OTHER|" + id + "|10.00|a@example.test"));
        assertThrows(IllegalArgumentException.class,
                () -> listener.receive("PAID|" + id + "|10.00|a@example.test\r\nBcc: extra@example.test"));
        assertTrue(inbox.isEmpty());
    }
}
