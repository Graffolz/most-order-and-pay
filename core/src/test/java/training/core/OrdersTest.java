package training.core;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import static org.junit.jupiter.api.Assertions.*;

class OrdersTest {
    private final UUID id = UUID.randomUUID();
    private Orders orders;
    private JdbcTemplate db;

    @BeforeEach void setUp() {
        var data = new DriverManagerDataSource("jdbc:h2:mem:" + id + ";DB_CLOSE_DELAY=-1");
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(data);
        db = new JdbcTemplate(data);
        orders = new Orders(db);
    }

    @Test void orderCanBePaidOnlyOnce() {
        assertEquals("MISSING", orders.process("PAY|" + id));
        String request = "CREATE|" + id + "|19.59|customer@example.test";
        assertEquals("CREATED", orders.process(request));
        assertEquals("DUPLICATE", orders.process(request));
        assertEquals("19.59", orders.find(id).orElseThrow().amount().toPlainString());
        assertEquals("PAID", orders.process("PAY|" + id));
        assertEquals("PAID_ALREADY", orders.process("PAY|" + id));
        assertFalse(orders.deleteUnpaid(id));
        assertTrue(orders.find(id).orElseThrow().paid());
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM notifications", Integer.class));
    }

    @Test void deleteOnlyUnpaid() {
        assertEquals("INVALID", orders.process("CREATE|" + id + "|0|customer@example.test"));
        assertEquals("INVALID", orders.process("PAY|broken"));
        assertEquals("CREATED", orders.process("CREATE|" + id + "|2|customer@example.test"));
        assertTrue(orders.deleteUnpaid(id));
        assertTrue(orders.find(id).isEmpty());
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM notifications", Integer.class));
    }
}
