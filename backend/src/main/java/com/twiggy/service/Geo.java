package com.twiggy.service;

public final class Geo {
    private static final double ROAD_FACTOR = 1.3;    // roads are longer than a straight line
    private static final double KM_PER_HOUR = 25;     // average city speed

    private Geo() {
    }

    public static int travelMinutes(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.pow(Math.sin(dLng / 2), 2);
        double km = 2 * 6371 * Math.asin(Math.sqrt(h));
        return (int) Math.ceil(km * ROAD_FACTOR / KM_PER_HOUR * 60);
    }
}
