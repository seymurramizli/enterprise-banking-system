package com.banking.common.util;

import com.banking.common.enums.Currency;

import java.util.Random;

public class AccountNumberGenerator {
    private static final Random RANDOM = new Random();

    public static String generate(Currency currency) {
        StringBuilder accountNumber = new StringBuilder();
        accountNumber.append(currency.name());
        accountNumber.append(String.format("%02d", RANDOM.nextInt(100))); // Branch code
        accountNumber.append(String.format("%08d", RANDOM.nextInt(100000000))); // Account number
        accountNumber.append(String.format("%02d", calculateCheckDigit(accountNumber.toString()))); // Check digit
        return accountNumber.toString();
    }

    private static int calculateCheckDigit(String accountNumber) {
        // Simple checksum algorithm (for demonstration)
        int sum = 0;
        for (int i = 0; i < accountNumber.length(); i++) {
            sum += accountNumber.charAt(i);
        }
        return sum % 97;
    }
}