package ma.projet.ebankservice.dto;

import java.math.BigDecimal;

public record BankAccountResponse(Long id, Long customerId, BigDecimal balance,
                                  String currency, String type, CustomerDto customer) {}
