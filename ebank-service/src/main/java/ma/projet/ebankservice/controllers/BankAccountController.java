package ma.projet.ebankservice.controllers;

import ma.projet.ebankservice.clients.CustomerClient;
import ma.projet.ebankservice.dto.BankAccountResponse;
import ma.projet.ebankservice.dto.CustomerDto;
import ma.projet.ebankservice.entities.BankAccount;
import ma.projet.ebankservice.repositories.BankAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/accounts")
public class BankAccountController {
    private final BankAccountRepository accountRepository;
    private final CustomerClient customerClient;

    public BankAccountController(BankAccountRepository accountRepository, CustomerClient customerClient) {
        this.accountRepository = accountRepository;
        this.customerClient = customerClient;
    }

    // Etape de controle : comptes sans appeler Customer Service.
    @GetMapping("/raw")
    public List<BankAccount> rawAccounts() {
        return accountRepository.findAll();
    }

    // Communication OpenFeign : chaque compte est enrichi avec son client.
    @GetMapping
    public List<BankAccountResponse> allAccounts() {
        List<CustomerDto> customers = customerClient.getCustomers();
        return accountRepository.findAll().stream()
                .map(account -> toResponse(account, customers)).toList();
    }

    @GetMapping("/{id}")
    public BankAccountResponse accountById(@PathVariable Long id) {
        BankAccount account = accountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));
        return toResponse(account, customerClient.getCustomers());
    }

    private BankAccountResponse toResponse(BankAccount account, List<CustomerDto> customers) {
        CustomerDto customer = customers.stream()
                .filter(c -> account.getCustomerId().equals(c.id()))
                .findFirst().orElse(null);
        return new BankAccountResponse(account.getId(), account.getCustomerId(),
                account.getBalance(), account.getCurrency(), account.getType(), customer);
    }
}
