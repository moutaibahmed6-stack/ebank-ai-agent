package ma.projet.ebankservice.clients;

import ma.projet.ebankservice.dto.CustomerDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class CustomerClientFallback implements CustomerClient {
    private static final Logger log = LoggerFactory.getLogger(CustomerClientFallback.class);

    @Override
    public List<CustomerDto> getCustomers() {
        log.warn("Customer Service indisponible : comptes renvoyes sans details clients (fallback).");
        return List.of();
    }
}
