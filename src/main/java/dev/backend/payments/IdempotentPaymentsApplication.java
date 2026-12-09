package dev.backend.payments;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class IdempotentPaymentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(IdempotentPaymentsApplication.class, args);
    }

}
