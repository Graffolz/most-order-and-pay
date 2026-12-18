package training.core;

import java.util.UUID;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class Notifications {
    private final JdbcTemplate db;
    private final RabbitTemplate rabbit;

    Notifications(JdbcTemplate db, RabbitTemplate rabbit) {
        this.db = db;
        this.rabbit = rabbit;
    }

    private record Event(long sequence, String text) {}

    @Scheduled(fixedDelay = 2000)
    void publish() {
        var pending = db.query("""
                SELECT n.sequence_id, n.kind, o.id, o.amount, o.email
                FROM notifications n JOIN orders o ON o.id=n.order_id
                ORDER BY n.sequence_id LIMIT 50
                """, (rs,n) -> new Event(rs.getLong(1), String.join("|", rs.getString(2),
                        rs.getObject(3, UUID.class).toString(), rs.getBigDecimal(4).toPlainString(), rs.getString(5))));
        for (var event : pending) {
            rabbit.invoke(channel -> {
                channel.convertAndSend("shop.notifications", event.text());
                channel.waitForConfirmsOrDie(5000);
                return true;
            });
            db.update("DELETE FROM notifications WHERE sequence_id=?", event.sequence());
        }
    }
}
