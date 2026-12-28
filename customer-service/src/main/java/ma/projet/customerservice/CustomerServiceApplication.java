package ma.projet.customerservice;

import ma.projet.customerservice.entities.Customer;
import ma.projet.customerservice.repositories.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class CustomerServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner initCustomers(CustomerRepository repository) {
        return args -> {
            repository.save(new Customer("Ahmed", "ahmed@example.com"));
            repository.save(new Customer("Salma", "salma@example.com"));
            repository.save(new Customer("Yassine", "yassine@example.com"));
        };
    }
}
