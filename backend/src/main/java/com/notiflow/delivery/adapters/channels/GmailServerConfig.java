package com.notiflow.delivery.adapters.channels;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class GmailServerConfig {

    /** Not a property on purpose: passwords of businesses must never go to another server. Only tests replace it. */
    @Bean
    GmailServer gmailServer() {
        return new GmailServer("smtp.gmail.com", 587, true);
    }
}
