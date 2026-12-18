package training.payment;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class PaymentApplication {
    public static void main(String[] args) {
        SpringApplication.run(PaymentApplication.class, args);
    }

    @Bean Queue requests() { return new Queue("shop.requests"); }

    @Bean Commands commands(RabbitTemplate rabbit) {
        return request -> {
            Object response = rabbit.convertSendAndReceive("shop.requests", request);
            return response instanceof String text ? text : "UNAVAILABLE";
        };
    }
}

interface Commands {
    String send(String command);
}
