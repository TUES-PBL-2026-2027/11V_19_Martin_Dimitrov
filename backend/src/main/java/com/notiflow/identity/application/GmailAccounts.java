package com.notiflow.identity.application;

import java.util.Optional;
import java.util.UUID;

public interface GmailAccounts {

    /** Empty if the business uses the platform account. */
    Optional<Account> gmailAccount(UUID businessId);

    record Account(String address, String appPassword) {

        @Override
        public String toString() {
            return "Account[address=%s]".formatted(address);
        }
    }
}
