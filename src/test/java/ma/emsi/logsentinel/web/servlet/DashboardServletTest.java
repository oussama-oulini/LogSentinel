package ma.emsi.logsentinel.web.servlet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import ma.emsi.logsentinel.web.ChartSpec;
import org.junit.jupiter.api.Test;

class DashboardServletTest {
    @Test
    void referencesTheChartJsFileShippedInTheWebJar() {
        // Servlet containers serve META-INF/resources of the war's jars; a version bump in
        // pom.xml without updating CHART_JS would break the dashboard silently.
        assertNotNull(
                getClass()
                        .getClassLoader()
                        .getResource("META-INF/resources" + DashboardServlet.CHART_JS),
                "Chart.js not found at " + DashboardServlet.CHART_JS);
    }

    @Test
    void escapesChartJsonForHtml() {
        String json =
                new ChartSpec(
                                "bar",
                                "Incidents",
                                List.of("rule \"<script>\" & 'x'", "line\nbreak"),
                                List.of(3L, 4L),
                                false)
                        .toJson();

        assertFalse(json.contains("<"));
        assertFalse(json.contains("&"));
        assertTrue(json.contains("\\u003cscript\\u003e"));
        assertTrue(json.contains("\\\"\\u003cscript"));
        assertTrue(json.contains("line\\nbreak"));
        assertTrue(json.endsWith("\"values\":[3,4]}"));
    }

    @Test
    void buildsCategoryChartsInEnumOrder() {
        var counts =
                new java.util.EnumMap<ma.emsi.logsentinel.model.Severity, Long>(
                        ma.emsi.logsentinel.model.Severity.class);
        counts.put(ma.emsi.logsentinel.model.Severity.CRITICAL, 1L);
        counts.put(ma.emsi.logsentinel.model.Severity.LOW, 5L);

        String json = DashboardServlet.categories(counts, "Incidents", true);

        assertEquals(
                "{\"kind\":\"bar\",\"series\":\"Incidents\",\"ordinal\":true,"
                        + "\"labels\":[\"LOW\",\"CRITICAL\"],\"values\":[5,1]}",
                json);
    }
}
