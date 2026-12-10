package com.example.farmerautomation.trade;

import java.util.Set;

/** Tracks offers that failed during the current villager visit so selection can move on. */
public final class OfferBlockTracker {
    private OfferBlockTracker() { }

    public static boolean block(Set<Integer> blockedOffers, int offerIndex) {
        return blockedOffers != null && offerIndex >= 0 && blockedOffers.add(offerIndex);
    }
}
