package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.BusinessAccount;
import com.notiflow.identity.domain.Business;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/business")
class BusinessController {

    private final BusinessAccount account;

    BusinessController(BusinessAccount account) {
        this.account = account;
    }

    @GetMapping
    BusinessResponse get(@AuthenticationPrincipal UUID businessId) {
        return BusinessResponse.from(account.get(businessId));
    }

    record BusinessResponse(UUID id, String loginEmail, String companyName, String messagePrefix, String messageSuffix,
                            String apiKeyPrefix, List<String> allowedOrigins, Instant createdAt) {

        static BusinessResponse from(Business business) {
            return new BusinessResponse(business.id(), business.loginEmail(), business.companyName(),
                    business.messagePrefix(), business.messageSuffix(), business.apiKeyPrefix(),
                    business.allowedOrigins(), business.createdAt());
        }
    }
}
