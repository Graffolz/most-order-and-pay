package training.core;

import org.springframework.amqp.core.Queue;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class Core {
    public static void main(String[] args) {
        SpringApplication.run(Core.class, args);
    }

    @Bean Queue requests() { return new Queue("shop.requests"); }
    @Bean Queue notificationQueue() { return new Queue("shop.notifications"); }
}
