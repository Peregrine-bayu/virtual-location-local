package com.hopefactory2021.fakegpslocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GeoMath {
    private static final double EARTH_RADIUS_M = 6371008.8;
    private static final Pattern COORDINATES = Pattern.compile(
            "(-?\\d{1,3}(?:\\.\\d+)?)\\s*[,，]\\s*(-?\\d{1,3}(?:\\.\\d+)?)");

    private GeoMath() {
    }

    static boolean valid(double lat, double lon) {
        return !Double.isNaN(lat)
                && !Double.isInfinite(lat)
                && !Double.isNaN(lon)
                && !Double.isInfinite(lon)
                && lat >= -90.0
                && lat <= 90.0
                && lon >= -180.0
                && lon <= 180.0;
    }

    static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = Math.toRadians(lat2 - lat1);
        double dLambda = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dPhi / 2.0) * Math.sin(dPhi / 2.0)
                + Math.cos(phi1) * Math.cos(phi2)
                * Math.sin(dLambda / 2.0) * Math.sin(dLambda / 2.0);
        return 2.0 * EARTH_RADIUS_M * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0.0, 1.0 - a)));
    }

    static double bearingDegrees(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dLambda = Math.toRadians(lon2 - lon1);
        double y = Math.sin(dLambda) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2)
                - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLambda);
        return normalizeBearing(Math.toDegrees(Math.atan2(y, x)));
    }

    static double[] destination(double lat, double lon, double bearingDeg, double distanceM) {
        double angularDistance = distanceM / EARTH_RADIUS_M;
        double bearing = Math.toRadians(bearingDeg);
        double phi1 = Math.toRadians(lat);
        double lambda1 = Math.toRadians(lon);
        double sinPhi2 = Math.sin(phi1) * Math.cos(angularDistance)
                + Math.cos(phi1) * Math.sin(angularDistance) * Math.cos(bearing);
        double phi2 = Math.asin(clamp(sinPhi2, -1.0, 1.0));
        double lambda2 = lambda1 + Math.atan2(
                Math.sin(bearing) * Math.sin(angularDistance) * Math.cos(phi1),
                Math.cos(angularDistance) - Math.sin(phi1) * Math.sin(phi2));
        double outLon = ((Math.toDegrees(lambda2) + 540.0) % 360.0) - 180.0;
        return new double[]{Math.toDegrees(phi2), outLon};
    }

    static double[][] fromJsonArray(org.json.JSONArray array) {
        if (array == null || array.length() == 0) {
            return new double[0][0];
        }
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            org.json.JSONArray pair = array.optJSONArray(i);
            if (pair == null || pair.length() < 2) {
                org.json.JSONObject object = array.optJSONObject(i);
                if (object == null) {
                    continue;
                }
                double lat = object.optDouble("lat", Double.NaN);
                double lon = object.optDouble("lon", object.optDouble("lng", Double.NaN));
                if (valid(lat, lon)) {
                    points.add(new double[]{lat, lon});
                }
                continue;
            }
            double lat = pair.optDouble(0, Double.NaN);
            double lon = pair.optDouble(1, Double.NaN);
            if (valid(lat, lon)) {
                points.add(new double[]{lat, lon});
            }
        }
        return points.toArray(new double[0][]);
    }

    static double polylineLengthMeters(double[][] points) {
        if (points == null || points.length < 2) {
            return 0.0;
        }
        double total = 0.0;
        for (int i = 1; i < points.length; i++) {
            total += distanceMeters(
                    points[i - 1][0], points[i - 1][1],
                    points[i][0], points[i][1]);
        }
        return total;
    }

    static RoutePosition pointAtDistance(double[][] points, double distanceM) {
        if (points == null || points.length == 0) {
            return null;
        }
        if (points.length == 1) {
            return new RoutePosition(points[0][0], points[0][1], 0.0, 0.0);
        }
        double remaining = Math.max(0.0, distanceM);
        double travelled = 0.0;
        for (int i = 1; i < points.length; i++) {
            double segment = distanceMeters(
                    points[i - 1][0], points[i - 1][1],
                    points[i][0], points[i][1]);
            if (segment <= 0.0001) {
                continue;
            }
            if (remaining <= segment || i == points.length - 1) {
                double fraction = clamp(remaining / segment, 0.0, 1.0);
                double lat = points[i - 1][0] + (points[i][0] - points[i - 1][0]) * fraction;
                double lonDelta = points[i][1] - points[i - 1][1];
                if (lonDelta > 180.0) {
                    lonDelta -= 360.0;
                } else if (lonDelta < -180.0) {
                    lonDelta += 360.0;
                }
                double lon = normalizeLongitude(points[i - 1][1] + lonDelta * fraction);
                double bearing = bearingDegrees(
                        points[i - 1][0], points[i - 1][1],
                        points[i][0], points[i][1]);
                return new RoutePosition(lat, lon, bearing, Math.min(travelled + segment, Math.max(travelled, distanceM)));
            }
            remaining -= segment;
            travelled += segment;
        }
        double[] last = points[points.length - 1];
        return new RoutePosition(last[0], last[1], 0.0, travelled);
    }

    static ParsedCoordinate parseCoordinates(String input) {
        if (input == null) {
            return null;
        }
        String value = input.trim();
        Matcher matcher = COORDINATES.matcher(value);
        while (matcher.find()) {
            try {
                double lat = Double.parseDouble(matcher.group(1));
                double lon = Double.parseDouble(matcher.group(2));
                if (valid(lat, lon)) {
                    return new ParsedCoordinate(lat, lon);
                }
            } catch (NumberFormatException ignored) {
                // Keep scanning; the string may contain another coordinate pair.
            }
        }
        return null;
    }

    static String formatCoordinate(double value) {
        return String.format(Locale.US, "%.6f", value);
    }

    private static double normalizeLongitude(double longitude) {
        double out = ((longitude + 540.0) % 360.0) - 180.0;
        return out == -180.0 && longitude > 0.0 ? 180.0 : out;
    }

    private static double normalizeBearing(double bearing) {
        return ((bearing % 360.0) + 360.0) % 360.0;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    static final class ParsedCoordinate {
        final double lat;
        final double lon;

        ParsedCoordinate(double lat, double lon) {
            this.lat = lat;
            this.lon = lon;
        }
    }

    static final class RoutePosition {
        final double lat;
        final double lon;
        final double bearing;
        final double distance;

        RoutePosition(double lat, double lon, double bearing, double distance) {
            this.lat = lat;
            this.lon = lon;
            this.bearing = bearing;
            this.distance = distance;
        }
    }
}
