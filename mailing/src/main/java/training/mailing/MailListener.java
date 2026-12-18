package training.mailing;

import java.util.UUID;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Component;

@Component
class MailListener {
    private final MailSender mail;

    MailListener(MailSender mail) { this.mail = mail; }

    @RabbitListener(queues = "shop.notifications")
    public void receive(String input) {
        if (input == null || input.length() > 350) throw new IllegalArgumentException("Invalid notification");
        String[] parts = input.split("\\|", -1);
        if (parts.length != 4 || !parts[2].matches("[0-9]{1,9}\\.[0-9]{2}")
                || !parts[3].matches("[A-Za-z0-9._%+-]{1,64}@[A-Za-z0-9.-]{1,120}\\.[A-Za-z]{2,24}")) {
            throw new IllegalArgumentException("Invalid notification");
        }
        String subject = switch (parts[0]) {
            case "CREATED" -> "Учебный заказ создан";
            case "PAID" -> "Учебный заказ оплачен";
            default -> throw new IllegalArgumentException("Unknown event");
        };
        UUID id = UUID.fromString(parts[1]);
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("shop@example.test");
        message.setTo(parts[3]);
        message.setSubject(subject);
        message.setText(subject + ". Номер " + id + ". Сумма " + parts[2] + ". Реального платежа нет.");
        mail.send(message);
    }
}
