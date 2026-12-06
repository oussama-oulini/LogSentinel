package ma.emsi.logsentinel.web;

import java.util.List;

/**
 * Data for one dashboard chart, serialized to JSON for {@code static/dashboard.js}. The JSON is
 * placed in an HTML attribute (escaped again by the view), so it also escapes {@code <}, {@code >}
 * and {@code &}.
 *
 * @param kind {@code column} (vertical bars over time) or {@code bar} (horizontal, categories)
 * @param series what the values count, shown in the tooltip
 * @param ordinal true when the categories are ordered levels (severity), drawn with a light-to-dark
 *     ramp instead of one color
 */
public record ChartSpec(
        String kind, String series, List<String> labels, List<Long> values, boolean ordinal) {

    public ChartSpec {
        if (labels.size() != values.size()) {
            throw new IllegalArgumentException("labels and values must have the same size");
        }
        labels = List.copyOf(labels);
        values = List.copyOf(values);
    }

    public String toJson() {
        StringBuilder json = new StringBuilder("{\"kind\":");
        string(json, kind);
        json.append(",\"series\":");
        string(json, series);
        json.append(",\"ordinal\":").append(ordinal).append(",\"labels\":[");
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            string(json, labels.get(i));
        }
        json.append("],\"values\":[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(values.get(i));
        }
        return json.append("]}").toString();
    }

    private static void string(StringBuilder json, String value) {
        if (value == null) {
            json.append("null");
            return;
        }
        json.append('"');
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                case '<', '>', '&', '\'' -> json.append(String.format("\\u%04x", (int) c));
                default -> {
                    if (c < 0x20 || c == ' ' || c == ' ') {
                        json.append(String.format("\\u%04x", (int) c));
                    } else {
                        json.append(c);
                    }
                }
            }
        }
        json.append('"');
    }
}
