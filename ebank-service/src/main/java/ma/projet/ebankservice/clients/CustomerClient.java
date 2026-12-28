package ma.projet.ebankservice.clients;

import ma.projet.ebankservice.dto.CustomerDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;

@FeignClient(name = "customer-service", url = "${customer.service.url}",
             fallback = CustomerClientFallback.class)
public interface CustomerClient {
    @GetMapping("/customers")
    List<CustomerDto> getCustomers();
}
