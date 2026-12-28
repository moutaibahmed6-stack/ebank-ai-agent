package ma.projet.ebankservice;

import ma.projet.ebankservice.entities.BankAccount;
import ma.projet.ebankservice.repositories.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner seedAccounts(BankAccountRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.save(new BankAccount(1L, 1L, new BigDecimal("12500.00"), "MAD", "COURANT"));
                repository.save(new BankAccount(2L, 2L, new BigDecimal("8200.00"), "MAD", "EPARGNE"));
                repository.save(new BankAccount(3L, 3L, new BigDecimal("15300.00"), "MAD", "COURANT"));
            }
        };
    }
}
