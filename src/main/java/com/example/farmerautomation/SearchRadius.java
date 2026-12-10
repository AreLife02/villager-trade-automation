package com.example.farmerautomation;

/** Exact spherical radius check shared by villager scanners. */
public final class SearchRadius {
    private SearchRadius() { }

    public static boolean contains(double distanceSquared, double radius) {
        return Double.isFinite(distanceSquared) && distanceSquared >= 0.0
                && Double.isFinite(radius) && radius >= 0.0
                && distanceSquared <= radius * radius;
    }
}
