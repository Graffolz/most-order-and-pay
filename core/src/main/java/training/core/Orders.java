package training.core;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Orders {
    private final JdbcTemplate db;

    public Orders(JdbcTemplate db) { this.db = db; }

    record Order(UUID id, BigDecimal amount, String email, boolean paid) {}

    Optional<Order> find(UUID id) {
        return db.query("SELECT amount,email,paid FROM orders WHERE id=?",
                (rs,n) -> new Order(id, rs.getBigDecimal(1), rs.getString(2), rs.getBoolean(3)), id)
                .stream().findFirst();
    }

    @Transactional
    public boolean deleteUnpaid(UUID id) {
        return db.update("DELETE FROM orders WHERE id=? AND paid=FALSE", id) == 1;
    }

    @RabbitListener(queues = "shop.requests")
    @Transactional
    public String process(String input) {
        if (input == null || input.length() > 350) return "INVALID";
        String[] parts = input.split("\\|", -1);
        if (parts.length < 2) return "INVALID";
        UUID id;
        try {
            id = UUID.fromString(parts[1]);
            if (!id.toString().equals(parts[1])) return "INVALID";
        } catch (IllegalArgumentException ex) {
            return "INVALID";
        }
        if ("CREATE".equals(parts[0]) && parts.length == 4) {
            if (!parts[2].matches("[0-9]{1,9}(\\.[0-9]{1,2})?")
                    || !parts[3].matches("[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,120}\\.[A-Za-z]{2,24}")) {
                return "INVALID";
            }
            BigDecimal amount = new BigDecimal(parts[2]);
            if (amount.signum() <= 0) return "INVALID";
            if (find(id).isPresent()) return "DUPLICATE";
            db.update("INSERT INTO orders(id, amount, email, paid) VALUES(?,?,?,FALSE)", id, amount, parts[3]);
            enqueue(id, "CREATED");
            return "CREATED";
        }
        if ("PAY".equals(parts[0]) && parts.length == 2) {
            if (db.update("UPDATE orders SET paid=TRUE WHERE id=? AND paid=FALSE", id) == 0) {
                return find(id).isEmpty() ? "MISSING" : "PAID_ALREADY";
            }
            enqueue(id, "PAID");
            return "PAID";
        }
        return "INVALID";
    }

    private void enqueue(UUID id, String type) {
        db.update("INSERT INTO notifications(order_id,kind) VALUES(?,?)", id, type);
    }
}
