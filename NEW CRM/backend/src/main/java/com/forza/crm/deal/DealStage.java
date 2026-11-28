package com.forza.crm.deal;

public enum DealStage {
    QUALIFICATION(20),
    DISCOVERY(40),
    PROPOSAL(60),
    NEGOTIATION(80),
    CLOSED_WON(100),
    CLOSED_LOST(0);

    private final int defaultProbability;

    DealStage(int defaultProbability) {
        this.defaultProbability = defaultProbability;
    }

    public int defaultProbability() {
        return defaultProbability;
    }
}
