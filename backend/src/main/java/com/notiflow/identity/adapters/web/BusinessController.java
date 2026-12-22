package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.BusinessAccount;
import com.notiflow.identity.domain.Business;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/business")
class BusinessController {

    private static final String ORIGIN = "https?://[a-z0-9.-]+(:\\d{1,5})?";

    private final BusinessAccount account;

    BusinessController(BusinessAccount account) {
        this.account = account;
    }

    @GetMapping
    BusinessResponse get(@AuthenticationPrincipal UUID businessId) {
        return BusinessResponse.from(account.get(businessId));
    }

    @PutMapping
    BusinessResponse update(@AuthenticationPrincipal UUID businessId, @Valid @RequestBody ProfileRequest request) {
        return BusinessResponse.from(account.updateProfile(businessId, request.companyName(),
                request.messagePrefix(), request.messageSuffix(), request.allowedOrigins()));
    }

    @PostMapping("/api-key/rotate")
    ApiKeyResponse rotateApiKey(@AuthenticationPrincipal UUID businessId) {
        return new ApiKeyResponse(account.rotateApiKey(businessId));
    }

    record ProfileRequest(
            @NotBlank @Size(max = 200) String companyName,
            @NotNull @Size(max = 200) String messagePrefix,
            @NotNull @Size(max = 200) String messageSuffix,
            @NotNull @Size(max = 20) List<@NotNull @Pattern(regexp = ORIGIN) String> allowedOrigins) {
    }

    record ApiKeyResponse(String apiKey) {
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
