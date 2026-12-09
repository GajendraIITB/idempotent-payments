package dev.backend.payments;

import org.springframework.boot.SpringApplication;

public class TestIdempotentPaymentsApplication {

    public static void main(String[] args) {
        SpringApplication.from(IdempotentPaymentsApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
