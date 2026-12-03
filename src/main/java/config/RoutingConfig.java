package config;

import java.math.BigDecimal;
import java.util.Set;

public class RoutingConfig {

    // Amount threshold for choosing a primary provider
    private final BigDecimal providerAMaxAmount;

    // Banks supported by each payment processor
    private final Set<String> providerABanks;
    private final Set<String> providerBBanks;

    // Provider identifiers
    private final String providerAId;
    private final String providerBId;

    // Provider to use when fallback is required
    private final String fallbackProviderId;

    public RoutingConfig(
            BigDecimal providerAMaxAmount,
            Set<String> providerABanks,
            Set<String> providerBBanks,
            String providerAId,
            String providerBId,
            String fallbackProviderId) {

        if (providerAMaxAmount == null ||
                providerAMaxAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Provider A maximum amount must be positive");
        }

        this.providerAMaxAmount = providerAMaxAmount;
        this.providerABanks = Set.copyOf(providerABanks);
        this.providerBBanks = Set.copyOf(providerBBanks);
        this.providerAId = providerAId;
        this.providerBId = providerBId;
        this.fallbackProviderId = fallbackProviderId;
    }

    public BigDecimal getProviderAMaxAmount() {
        return providerAMaxAmount;
    }

    public Set<String> getProviderABanks() {
        return providerABanks;
    }

    public Set<String> getProviderBBanks() {
        return providerBBanks;
    }

    public String getProviderAId() {
        return providerAId;
    }

    public String getProviderBId() {
        return providerBId;
    }

    public String getFallbackProviderId() {
        return fallbackProviderId;
    }

    // Checks whether at least one provider supports the bank
    public boolean isBankSupported(String bank) {
        return providerABanks.contains(bank)
                || providerBBanks.contains(bank);
    }

    // Checks whether Provider A supports the bank
    public boolean isProviderASupported(String bank) {
        return providerABanks.contains(bank);
    }

    // Checks whether Provider B supports the bank
    public boolean isProviderBSupported(String bank) {
        return providerBBanks.contains(bank);
    }

    public boolean supportsBank(String providerId, String bank) {

        if (providerId == null || bank == null) {
            return false;
        }

        if (providerAId.equals(providerId)) {
            return isProviderASupported(bank);
        }

        if (providerBId.equals(providerId)) {
            return isProviderBSupported(bank);
        }

        return false;
    }
}
