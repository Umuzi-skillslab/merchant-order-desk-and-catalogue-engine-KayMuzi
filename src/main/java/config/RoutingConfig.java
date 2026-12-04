
package config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Set;

public class RoutingConfig {

    // Routing configuration
    private final BigDecimal providerAMaxAmount;
    private final Set<String> providerABanks;
    private final Set<String> providerBBanks;

    private final String providerAId;
    private final String providerBId;
    private final String fallbackProviderId;

    // Risk amount thresholds
    private final BigDecimal mediumAmountThreshold;
    private final BigDecimal highAmountThreshold;

    // Risk scoring values
    private final int mediumAmountScore;
    private final int highAmountScore;
    private final int mediumFrequencyScore;
    private final int highFrequencyScore;

    // Transaction frequency thresholds
    private final int mediumFrequencyCount;
    private final int highFrequencyCount;
    private final Duration frequencyWindow;

    // Overall risk classification thresholds
    private final int mediumRiskThreshold;
    private final int highRiskThreshold;

    public RoutingConfig(
            BigDecimal providerAMaxAmount,
            Set<String> providerABanks,
            Set<String> providerBBanks,
            String providerAId,
            String providerBId,
            String fallbackProviderId,
            BigDecimal mediumAmountThreshold,
            BigDecimal highAmountThreshold,
            int mediumAmountScore,
            int highAmountScore,
            int mediumFrequencyScore,
            int highFrequencyScore,
            int mediumFrequencyCount,
            int highFrequencyCount,
            Duration frequencyWindow,
            int mediumRiskThreshold,
            int highRiskThreshold) {

        if (providerAMaxAmount == null
                || providerAMaxAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Provider A maximum amount must be positive");
        }

        if (providerABanks == null || providerBBanks == null) {
            throw new IllegalArgumentException(
                    "Provider bank sets cannot be null");
        }

        if (mediumAmountThreshold == null
                || highAmountThreshold == null
                || mediumAmountThreshold.compareTo(BigDecimal.ZERO) <= 0
                || highAmountThreshold.compareTo(mediumAmountThreshold) <= 0) {
            throw new IllegalArgumentException(
                    "Risk amount thresholds must be positive and ordered");
        }

        if (mediumAmountScore <= 0 || highAmountScore <= 0
                || mediumFrequencyScore <= 0 || highFrequencyScore <= 0) {
            throw new IllegalArgumentException(
                    "Risk scores must be positive");
        }

        if (mediumFrequencyCount <= 0
                || highFrequencyCount <= mediumFrequencyCount) {
            throw new IllegalArgumentException(
                    "Frequency counts must be positive and ordered");
        }

        if (frequencyWindow == null || frequencyWindow.isZero()
                || frequencyWindow.isNegative()) {
            throw new IllegalArgumentException(
                    "Frequency window must be positive");
        }

        if (mediumRiskThreshold <= 0
                || highRiskThreshold <= mediumRiskThreshold) {
            throw new IllegalArgumentException(
                    "Risk classification thresholds must be positive and ordered");
        }

        this.providerAMaxAmount = providerAMaxAmount;
        this.providerABanks = Set.copyOf(providerABanks);
        this.providerBBanks = Set.copyOf(providerBBanks);

        this.providerAId = providerAId;
        this.providerBId = providerBId;
        this.fallbackProviderId = fallbackProviderId;

        this.mediumAmountThreshold = mediumAmountThreshold;
        this.highAmountThreshold = highAmountThreshold;

        this.mediumAmountScore = mediumAmountScore;
        this.highAmountScore = highAmountScore;
        this.mediumFrequencyScore = mediumFrequencyScore;
        this.highFrequencyScore = highFrequencyScore;

        this.mediumFrequencyCount = mediumFrequencyCount;
        this.highFrequencyCount = highFrequencyCount;
        this.frequencyWindow = frequencyWindow;

        this.mediumRiskThreshold = mediumRiskThreshold;
        this.highRiskThreshold = highRiskThreshold;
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

    public BigDecimal getMediumAmountThreshold() {
        return mediumAmountThreshold;
    }

    public BigDecimal getHighAmountThreshold() {
        return highAmountThreshold;
    }

    public int getMediumAmountScore() {
        return mediumAmountScore;
    }

    public int getHighAmountScore() {
        return highAmountScore;
    }

    public int getMediumFrequencyScore() {
        return mediumFrequencyScore;
    }

    public int getHighFrequencyScore() {
        return highFrequencyScore;
    }

    public int getMediumFrequencyCount() {
        return mediumFrequencyCount;
    }

    public int getHighFrequencyCount() {
        return highFrequencyCount;
    }

    public Duration getFrequencyWindow() {
        return frequencyWindow;
    }

    public int getMediumRiskThreshold() {
        return mediumRiskThreshold;
    }

    public int getHighRiskThreshold() {
        return highRiskThreshold;
    }

    public boolean isBankSupported(String bank) {
        return providerABanks.contains(bank)
                || providerBBanks.contains(bank);
    }

    public boolean isProviderASupported(String bank) {
        return providerABanks.contains(bank);
    }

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