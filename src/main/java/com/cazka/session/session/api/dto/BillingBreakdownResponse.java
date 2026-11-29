package com.cazka.session.session.api.dto;

public class BillingBreakdownResponse {

    private final long baseCostRp;
    private final long rentalCostRp;
    private final long energyCostRp;
    private final long totalCostRp;
    private final long estimatedPlnCostRp;

    public BillingBreakdownResponse(
            long baseCostRp,
            long rentalCostRp,
            long energyCostRp,
            long totalCostRp,
            long estimatedPlnCostRp) {
        this.baseCostRp = baseCostRp;
        this.rentalCostRp = rentalCostRp;
        this.energyCostRp = energyCostRp;
        this.totalCostRp = totalCostRp;
        this.estimatedPlnCostRp = estimatedPlnCostRp;
    }

    public long getBaseCostRp() {
        return baseCostRp;
    }

    public long getRentalCostRp() {
        return rentalCostRp;
    }

    public long getEnergyCostRp() {
        return energyCostRp;
    }

    public long getTotalCostRp() {
        return totalCostRp;
    }

    public long getEstimatedPlnCostRp() {
        return estimatedPlnCostRp;
    }
}
