package com.covid.view;

import java.awt.Color;
import java.awt.Paint;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.CategoryToolTipGenerator;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.category.DefaultCategoryDataset;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

public class CompireGrafik {

    private static final String API_BASE = "https://disease.sh/v3/covid-19/countries/%s";

    public static void compareCountriesWithType(String[] countries, String graphType) {
        Map<String, CovidData> dataMap = new HashMap<>();

        for (String countryName : countries) {
            CovidData data = fetchCovidDataByName(countryName);
            if (data != null) {
                dataMap.put(countryName, data);
            } else {
                System.out.println("Veri alınamadı: " + countryName);
            }
        }

        if (dataMap.isEmpty()) {
            System.out.println("Veri alınamadı, grafik çizilemiyor.");
            return;
        }

        SwingUtilities.invokeLater(() -> createAndShowChartByType(dataMap, graphType));
    }

    @SuppressWarnings({"unchecked", "UseSpecificCatch"})
    private static CovidData fetchCovidDataByName(String countryName) {
        try {
            String encodedName = URLEncoder.encode(countryName, StandardCharsets.UTF_8);
            URL url = new URL(String.format(API_BASE, encodedName));
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            if (conn.getResponseCode() != 200) {
                System.err.println("HTTP Hatası: " + conn.getResponseCode() + " - " + countryName);
                return null;
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
            }

            JSONParser parser = new JSONParser();
            JSONObject json = (JSONObject) parser.parse(response.toString());

            long cases = ((Number) json.getOrDefault("cases", 0)).longValue();
            long deaths = ((Number) json.getOrDefault("deaths", 0)).longValue();
            long recovered = ((Number) json.getOrDefault("recovered", 0)).longValue();
            long population = ((Number) json.getOrDefault("population", 0)).longValue();

            return new CovidData(cases, deaths, recovered, population);

        } catch (Exception e) {
            System.err.println("Hata: " + e.getMessage());
            return null;
        }
    }

    static void createAndShowChartByType(Map<String, CovidData> dataMap, String graphType) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Map.Entry<String, CovidData> entry : dataMap.entrySet()) {
            String country = entry.getKey();
            CovidData data = entry.getValue();

            switch (graphType) {
                case "İyileşen Sayısı" -> dataset.addValue(data.recovered, "İyileşen Sayısı", country);
                case "Toplam Vaka" -> dataset.addValue(data.cases, "Toplam Vaka Sayısı", country);
                case "Toplam Ölüm" -> dataset.addValue(data.deaths, "Toplam Ölüm Sayısı", country);
                default -> {
                    System.err.println("Bilinmeyen grafik türü: " + graphType);
                    return;
                }
            }
        }

        String chartTitle = switch (graphType) {
            case "İyileşen Sayısı" -> "Ülkelere Göre COVID-19 İyileşen Sayısı";
            case "Toplam Vaka" -> "Ülkelere Göre COVID-19 Toplam Vaka Sayısı";
            case "Toplam Ölüm" -> "Ülkelere Göre COVID-19 Toplam Ölüm Sayısı";
            default -> "COVID-19 Grafik";
        };

        JFreeChart chart = ChartFactory.createBarChart(
                chartTitle,
                "Ülke",
                "Kişi Sayısı",
                dataset,
                PlotOrientation.VERTICAL,
                true, true, false);

        Paint[] colors = generateColors(dataMap.size());

        CategoryPlot plot = chart.getCategoryPlot();
        CustomBarRenderer renderer = new CustomBarRenderer(colors, dataset);
        plot.setRenderer(renderer);

        // Fontlar
        chart.getTitle().setFont(new java.awt.Font("Segoe UI", java.awt.Font.BOLD, 18));
        plot.getDomainAxis().setLabelFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14));
        plot.getDomainAxis().setTickLabelFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));
        plot.getRangeAxis().setLabelFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 14));
        plot.getRangeAxis().setTickLabelFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 12));

        displayChart(chart, chartTitle);
    }

    private static Paint[] generateColors(int count) {
        Paint[] colors = new Paint[count];
        float hueStep = 1.0f / count;
        for (int i = 0; i < count; i++) {
            colors[i] = Color.getHSBColor(hueStep * i, 0.7f, 0.9f);
        }
        return colors;
    }

    private static void displayChart(JFreeChart chart, String title) {
        JFrame frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(900, 650);
        frame.add(new ChartPanel(chart));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // Tooltip desteği için güncellenmiş CustomBarRenderer
    static class CustomBarRenderer extends BarRenderer {
        private final Paint[] colors;
        @SuppressWarnings("unused")
        private final CategoryDataset dataset;

        public CustomBarRenderer(Paint[] colors, CategoryDataset dataset) {
            this.colors = colors;
            this.dataset = dataset;
            // Tooltip generator ayarla
            setDefaultToolTipGenerator((CategoryToolTipGenerator) (catDataset, row, column) -> {
                Number value = catDataset.getValue(row, column);
                String category = (String) catDataset.getColumnKey(column);
                String series = (String) catDataset.getRowKey(row);
                return String.format("%s - %s: %,d", category, series, value.longValue());
            });
        }

        @Override
        public Paint getItemPaint(int row, int column) {
            return colors[column % colors.length];
        }
    }

    public static class CovidData {
        public long cases;
        public long deaths;
        public long recovered;
        public long population;

        public CovidData(long cases, long deaths, long recovered, long population) {
            this.cases = cases;
            this.deaths = deaths;
            this.recovered = recovered;
            this.population = population;
        }
    }
}

















