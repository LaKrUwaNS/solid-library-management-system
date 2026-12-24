package com.library.service.fine;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry resolving {@link FineCalculationStrategy} implementations by policy name.
 * New strategies can be registered dynamically without modifying {@code FineCalculator}.
 */
public class FinePolicyRegistry {

    private final Map<String, FineCalculationStrategy> strategies = new LinkedHashMap<>();
    private final FineCalculationStrategy defaultStrategy;

    public FinePolicyRegistry(List<FineCalculationStrategy> initialStrategies,
                              FineCalculationStrategy defaultStrategy) {
        this.defaultStrategy = defaultStrategy;
        for (FineCalculationStrategy strategy : initialStrategies) {
            register(strategy);
        }
    }

    public static FinePolicyRegistry withDefaults() {
        StandardFineStrategy standard = new StandardFineStrategy();
        return new FinePolicyRegistry(
                List.of(standard, new TieredFineStrategy(), new GracePeriodFineStrategy()),
                standard
        );
    }

    public void register(FineCalculationStrategy strategy) {
        strategies.put(strategy.getPolicyName().trim().toUpperCase(), strategy);
    }

    public FineCalculationStrategy resolve(String policyName) {
        if (policyName == null || policyName.isBlank()) {
            return defaultStrategy;
        }
        return strategies.getOrDefault(policyName.trim().toUpperCase(), defaultStrategy);
    }
}
