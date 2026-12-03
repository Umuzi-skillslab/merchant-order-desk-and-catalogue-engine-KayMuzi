package rules;

import config.RoutingConfig;

public abstract class AbstractRoutingRule implements RoutingRule {

    protected final RoutingConfig config;
    private final int priority;
    private final String ruleId;

    protected AbstractRoutingRule(
            RoutingConfig config,
            int priority,
            String ruleId) {

        if (config == null) {
            throw new IllegalArgumentException("RoutingConfig cannot be null");
        }

        if (priority < 1) {
            throw new IllegalArgumentException("Priority must be positive");
        }

        if (ruleId == null || ruleId.isBlank()) {
            throw new IllegalArgumentException("Rule ID cannot be blank");
        }

        this.config = config;
        this.priority = priority;
        this.ruleId = ruleId;
    }

    @Override
    public int priority() {
        return priority;
    }

    @Override
    public String getRuleId() {
        return ruleId;
    }
}
