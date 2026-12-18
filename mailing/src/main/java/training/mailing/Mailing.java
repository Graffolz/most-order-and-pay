package training.mailing;

import org.springframework.amqp.core.Queue;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class Mailing {
    public static void main(String[] args) {
        SpringApplication.run(Mailing.class, args);
    }

    @Bean Queue notifications() { return new Queue("shop.notifications"); }
}
