// Draws the dashboard charts from the JSON in each canvas's data-chart attribute.
// Colors come from CSS custom properties (app.css), so light and dark mode each use
// their own validated steps; charts are redrawn when the color scheme changes.
(() => {
    if (typeof Chart === "undefined") {
        return; // Chart.js failed to load: the data tables below each chart still work.
    }

    const css = (name) => getComputedStyle(document.documentElement).getPropertyValue(name).trim();
    const charts = [];

    function palette() {
        return {
            series: css("--series-1"),
            ordinal: [css("--ordinal-1"), css("--ordinal-2"), css("--ordinal-3"), css("--ordinal-4")],
            text: css("--muted"),
            grid: css("--grid"),
            surface: css("--surface"),
        };
    }

    function config(spec, colors) {
        const horizontal = spec.kind === "bar";
        const fill = spec.ordinal
            ? spec.values.map((_, i) => colors.ordinal[Math.min(i, colors.ordinal.length - 1)])
            : colors.series;
        const valueAxis = {
            beginAtZero: true,
            grid: { color: colors.grid, drawTicks: false },
            border: { display: false },
            ticks: { color: colors.text, precision: 0, padding: 6 },
        };
        // Long names (rules) would be clipped by the chart edge: shorten the axis label,
        // the tooltip and the data table keep the full text.
        const shorten = (label) => (label.length > 24 ? `${label.slice(0, 23)}…` : label);
        const categoryAxis = {
            grid: { display: false },
            border: { color: colors.grid },
            ticks: {
                color: colors.text,
                autoSkip: !horizontal,
                maxRotation: 0,
                callback(value) {
                    return shorten(String(this.getLabelForValue(value)));
                },
            },
        };
        return {
            type: "bar",
            data: {
                labels: spec.labels,
                datasets: [{
                    label: spec.series,
                    data: spec.values,
                    backgroundColor: fill,
                    hoverBackgroundColor: fill,
                    // Thin marks with a 4px rounded data end, square at the baseline.
                    maxBarThickness: 24,
                    borderRadius: 4,
                    borderSkipped: "start",
                    borderWidth: 0,
                }],
            },
            options: {
                indexAxis: horizontal ? "y" : "x",
                responsive: true,
                maintainAspectRatio: false,
                animation: false,
                // Hover anywhere in a bar's band, not only on the bar itself.
                interaction: { mode: "index", intersect: false, axis: horizontal ? "y" : "x" },
                scales: horizontal ? { x: valueAxis, y: categoryAxis } : { x: categoryAxis, y: valueAxis },
                plugins: {
                    // One series per chart: the title names it, no legend box.
                    legend: { display: false },
                    tooltip: {
                        displayColors: false,
                        callbacks: { label: (item) => `${spec.series}: ${item.formattedValue}` },
                    },
                },
            },
        };
    }

    function drawAll() {
        const colors = palette();
        charts.splice(0).forEach((chart) => chart.destroy());
        document.querySelectorAll("canvas[data-chart]").forEach((canvas) => {
            const spec = JSON.parse(canvas.getAttribute("data-chart"));
            charts.push(new Chart(canvas, config(spec, colors)));
        });
    }

    drawAll();
    window.matchMedia("(prefers-color-scheme: dark)").addEventListener("change", drawAll);
})();
