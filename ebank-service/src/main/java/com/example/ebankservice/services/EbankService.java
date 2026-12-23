
package com.example.ebankservice.services;

import com.example.ebankservice.feign.CustomerClientFallback;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.example.ebankservice.entities.BankAccount;
import com.example.ebankservice.feign.CustomerRestClient;
import com.example.ebankservice.model.Customer;
import com.example.ebankservice.repository.BankAccountRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class   EbankService {

    private BankAccountRepository accountRepository;
    private CustomerRestClient customerRestClient;

    public EbankService(
            BankAccountRepository accountRepository,
            CustomerRestClient customerRestClient) {
        this.accountRepository = accountRepository;
        this.customerRestClient = customerRestClient;
    }

    @McpTool(description = "Get all bank accounts with their customers")
    public List<BankAccount> getAllBankAccounts() {
        return accountRepository.findAll().stream().map(this::withCustomer).toList();
    }

    @McpTool(description = "Get a bank account by id")
    public BankAccount getBankAccountById(@McpToolParam(description = "The bank account id") String id) {
        return accountRepository.findById(id)
                .map(this::withCustomer)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    @McpTool(description = "Save a new bank account (type, balance, customerId)")
    public BankAccount save(@McpToolParam(description = "The bank account to save") BankAccount bankAccount) {
        Customer customer = customerRestClient.getCustomerById(bankAccount.getCustomerId());
        if (CustomerClientFallback.UNAVAILABLE.equals(customer.getName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Unknown customer, or customer-service is unavailable");
        }
        bankAccount.setId(UUID.randomUUID().toString());
        bankAccount.setCreatedAt(new Date());
        return accountRepository.save(bankAccount);
    }

    private BankAccount withCustomer(BankAccount account) {
        account.setCustomer(customerRestClient.getCustomerById(account.getCustomerId()));
        return account;
    }
}
