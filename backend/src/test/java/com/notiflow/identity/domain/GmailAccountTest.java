package com.notiflow.identity.domain;

import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GmailAccountTest {

    @Test
    void removesTheSpacesOfTheAppPasswordAndDoesNotPrintIt() {
        GmailAccount account = new GmailAccount("shop@gmail.com", "abcd efgh ijkl mnop");

        assertThat(account.appPassword()).isEqualTo("abcdefghijklmnop");
        assertThat(account.toString()).contains("shop@gmail.com").doesNotContain("abcd");
        assertThat(GmailAccount.fromCredential(account.toCredential())).isEqualTo(account);
    }

    @ParameterizedTest
    @CsvSource({
            "shop@gmail.com,",
            ", abcdefghijklmnop",
            "shop, abcdefghijklmnop",
            "a:b@gmail.com, abcdefghijklmnop",
            "shop@gmail.com, my-real-password"})
    void rejectsAnIncompleteOrInvalidAccountWithoutPrintingThePassword(String address, String appPassword) {
        assertThatThrownBy(() -> new GmailAccount(address, appPassword))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageNotContaining(String.valueOf(appPassword));
    }
}
