package com.covid.view;

import java.awt.HeadlessException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Scanner;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.json.JSONException;
import org.json.JSONObject;

public class CovidApiChartMultipleCountries {

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.print("Ülke ismini girin: ");
            String country = scanner.nextLine().trim().toLowerCase();

            System.out.print("Tarih girin (M/d/yy formatında, örn: 5/14/23): ");
            String inputDateStr = scanner.nextLine().trim();

            SwingUtilities.invokeLater(() -> createDailyChart(country, inputDateStr));
        }
    }

    @SuppressWarnings("CallToPrintStackTrace")
    public static void createDailyChart(String country, String inputDateStr) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        try {
            String apiUrl = "https://disease.sh/v3/covid-19/historical/" + country + "?lastdays=all";
            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");

            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                System.err.println("API çağrısı başarısız: " + responseCode + " - " + country);
                return;
            }

            StringBuilder response;
            try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
            }

            JSONObject json = new JSONObject(response.toString());
            JSONObject timeline = json.getJSONObject("timeline");

            JSONObject cases = timeline.getJSONObject("cases");
            JSONObject deaths = timeline.getJSONObject("deaths");
            JSONObject recovered = timeline.getJSONObject("recovered");

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("M/d/yy", Locale.US);

            if (!cases.has(inputDateStr) || !deaths.has(inputDateStr) || !recovered.has(inputDateStr)) {
                System.out.println("Girilen tarih API verisinde yok: " + inputDateStr);
                return;
            }

            // Günlük vaka sayısı hesaplama: bugün - dünkü vaka
            // Öncelikle inputDateStr tarihini LocalDate'e çevir
            LocalDate inputDate = LocalDate.parse(inputDateStr, formatter);
            LocalDate prevDate = inputDate.minusDays(1);
            String prevDateStr = prevDate.format(formatter);

            // Veriler varsa günlük farkı hesapla
            long todayCases = cases.optLong(inputDateStr, 0);
            long yesterdayCases = cases.optLong(prevDateStr, 0);
            long dailyCases = Math.max(todayCases - yesterdayCases, 0);

            long todayDeaths = deaths.optLong(inputDateStr, 0);
            long yesterdayDeaths = deaths.optLong(prevDateStr, 0);
            long dailyDeaths = Math.max(todayDeaths - yesterdayDeaths, 0);

            long todayRecovered = recovered.optLong(inputDateStr, 0);
            long yesterdayRecovered = recovered.optLong(prevDateStr, 0);
            long dailyRecovered = Math.max(todayRecovered - yesterdayRecovered, 0);

            dataset.addValue(dailyCases, "Günlük Vaka", inputDateStr);
            dataset.addValue(dailyDeaths, "Günlük Ölüm", inputDateStr);
            dataset.addValue(dailyRecovered, "Günlük İyileşen", inputDateStr);

            JFreeChart barChart = ChartFactory.createBarChart(
                    country + " COVID-19 Günlük Vaka Analizi (" + inputDateStr + ")",
                    "Durum",
                    "Kişi Sayısı",
                    dataset,
                    PlotOrientation.VERTICAL,
                    true, true, false);

            ChartPanel chartPanel = new ChartPanel(barChart);
            chartPanel.setPreferredSize(new java.awt.Dimension(800, 600));
            chartPanel.setDisplayToolTips(true);  // Tooltip aktif

            JFrame frame = new JFrame("COVID-19 Günlük Vaka Analizi - " + country);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setContentPane(chartPanel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

        } catch (HeadlessException | IOException | JSONException e) {
            System.err.println("Hata oluştu: " + e.getMessage() + " - Ülke: " + country);
            e.printStackTrace();
        }
    }
}
