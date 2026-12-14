package com.accounts.service.impl;

import com.accounts.dto.AccountsDto;
import com.accounts.dto.CardsDto;
import com.accounts.dto.CustomerDetailsDto;
import com.accounts.dto.LoansDto;
import com.accounts.entity.Accounts;
import com.accounts.entity.Customer;
import com.accounts.exception.ResourceNotFoundException;
import com.accounts.mapper.AccountsMapper;
import com.accounts.mapper.CustomerMapper;
import com.accounts.repositery.AccountsRepository;
import com.accounts.repositery.CustomerRepository;
import com.accounts.service.ICustomerService;
import com.accounts.service.client.CardsClient;
import com.accounts.service.client.LoansClient;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ICustomerServiceImpl implements ICustomerService {

    private static final Logger logger= LoggerFactory.getLogger(ICustomerServiceImpl.class);
    private final AccountsRepository accountsRepository;
    private final CustomerRepository customerRepository;
    private final CardsClient cardsClient;
    private final LoansClient loansClient;

    @Override
    public CustomerDetailsDto fetchCustomerDetails(String mobileNumber) {
        logger.debug("Looking up customer by mobileNumber: {}", mobileNumber);
        Customer customer=customerRepository.findByMobileNumber(mobileNumber)
                .orElseThrow(()->new ResourceNotFoundException("Customer with this mobile number not found "+mobileNumber));

        Accounts accounts=accountsRepository.findByCustomerId(customer.getCustomerId())
                .orElseThrow(()->new ResourceNotFoundException("Accoutns not found"));

        CustomerDetailsDto customerDetailsDto= CustomerMapper.mapToCustomerDetailsDto(customer,new CustomerDetailsDto());
        customerDetailsDto.setAccountsDto(AccountsMapper.mapToAccountsDto(accounts,new AccountsDto()));

        logger.debug("Calling loans service for mobileNumber: {}", mobileNumber);
        ResponseEntity<LoansDto> loansDtoResponseEntity=loansClient.fetchLoanDetails(mobileNumber);
        if (loansDtoResponseEntity !=null) {
            customerDetailsDto.setLoansDto(loansDtoResponseEntity.getBody());
        }else {
            logger.warn("Loans service call failed or fell back for mobileNumber: {}", mobileNumber);
        }


        logger.debug("Calling cards service for mobileNumber: {}", mobileNumber);
        ResponseEntity<CardsDto> cardsDtoResponseEntity=cardsClient.fetchCardDetails(mobileNumber);
        if (cardsDtoResponseEntity !=null) {
            customerDetailsDto.setCardsDto(cardsDtoResponseEntity.getBody());
        }else {
            logger.warn("Cards service call failed or fell back for mobileNumber: {}", mobileNumber);
        }

        return customerDetailsDto;

    }
}
