package com.hopefactory2021.fakegpslocation;

public final class GeoMathHarness {
    private static int checks;

    public static void main(String[] args) {
        check(GeoMath.valid(31.230416, 121.473701), "valid Shanghai");
        check(!GeoMath.valid(91.0, 0.0), "invalid latitude");
        check(!GeoMath.valid(0.0, 181.0), "invalid longitude");
        check(!GeoMath.valid(Double.NaN, 0.0), "NaN latitude");

        double distance = GeoMath.distanceMeters(31.230416, 121.473701, 31.230416, 121.474701);
        check(distance > 94.0 && distance < 97.0, "haversine east-west distance");
        double bearing = GeoMath.bearingDegrees(0.0, 0.0, 1.0, 0.0);
        check(Math.abs(bearing) < 0.001 || Math.abs(bearing - 360.0) < 0.001, "north bearing");

        double[] moved = GeoMath.destination(31.230416, 121.473701, 90.0, 100.0);
        double back = GeoMath.distanceMeters(31.230416, 121.473701, moved[0], moved[1]);
        check(Math.abs(back - 100.0) < 0.02, "destination distance");

        double[][] route = {
                {31.230416, 121.473701},
                {31.231416, 121.473701},
                {31.231416, 121.475701}
        };
        double total = GeoMath.polylineLengthMeters(route);
        check(total > 300.0 && total < 310.0, "polyline length");
        GeoMath.RoutePosition start = GeoMath.pointAtDistance(route, 0.0);
        check(start != null && Math.abs(start.lat - 31.230416) < 0.000001, "route start");
        GeoMath.RoutePosition mid = GeoMath.pointAtDistance(route, total / 2.0);
        check(mid != null && mid.lat > 31.2305 && mid.lon > 121.4737, "route midpoint");
        GeoMath.RoutePosition end = GeoMath.pointAtDistance(route, total + 50.0);
        check(end != null && Math.abs(end.lat - 31.231416) < 0.000001
                && Math.abs(end.lon - 121.475701) < 0.000001, "route clamped end");

        GeoMath.ParsedCoordinate decimal = GeoMath.parseCoordinates("31.230416, 121.473701");
        check(decimal != null && decimal.lat == 31.230416 && decimal.lon == 121.473701, "decimal coordinates");
        GeoMath.ParsedCoordinate chineseComma = GeoMath.parseCoordinates("geo:39.9042，116.4074");
        check(chineseComma != null && chineseComma.lat == 39.9042 && chineseComma.lon == 116.4074, "Chinese comma");
        GeoMath.ParsedCoordinate mapsUrl = GeoMath.parseCoordinates("https://maps.example/@48.85837,2.294481,17z");
        check(mapsUrl != null && mapsUrl.lat == 48.85837 && mapsUrl.lon == 2.294481, "maps URL coordinates");
        check(GeoMath.parseCoordinates("not coordinates") == null, "non-coordinate text");
        check(GeoMath.parseCoordinates("95.0, 10.0") == null, "out-of-range coordinates");

        System.out.println("GeoMathHarness: " + checks + " checks passed");
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            throw new AssertionError("Failed: " + label);
        }
    }
}
