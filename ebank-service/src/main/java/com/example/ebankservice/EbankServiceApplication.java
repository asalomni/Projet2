
package com.example.ebankservice;

import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.repository.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner commandLineRunner(BankAccountRepository repository) {
        return args -> {
            for (int i = 1; i <= 3; i++) {
                for (int j = 0; j < 5; j++) {
                    repository.save(
                            BankAccount.builder()
                                    .id(java.util.UUID.randomUUID().toString())
                                    .createdAt(new java.util.Date())
                                    .type(Math.random() > 0.5 ? "CURRENT-ACCOUNT" : "SAVING-ACCOUNT")
                                    .balance(1000 + Math.random() * 60000)
                                    .customerId((long) i)
                                    .build()
                    );
                }
            }
        };
    }
}
