package com.covid.view;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.json.simple.parser.ParseException;

import com.covid.view.CompireGrafik.CovidData;

public class CovidDataFetcher {

    public static CovidData fetchData(String countryCode) throws IOException, ParseException {
        String urlString = "https://disease.sh/v3/covid-19/countries/" + countryCode;

        HttpURLConnection connection = (HttpURLConnection) new URL(urlString).openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("User-Agent", "Mozilla/5.0");

        int responseCode = connection.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new IOException("Sunucu HTTP hatası verdi: " + responseCode);
        }

        StringBuilder response = new StringBuilder();
        try (Scanner scanner = new Scanner(connection.getInputStream(), "UTF-8")) {
            while (scanner.hasNextLine()) {
                response.append(scanner.nextLine());
            }
        }

        JSONParser parser = new JSONParser();
        JSONObject json = (JSONObject) parser.parse(response.toString());

        int cases = ((Long) json.get("cases")).intValue();
        int deaths = ((Long) json.get("deaths")).intValue();
        int recovered = ((Long) json.get("recovered")).intValue();

        return new CovidData(cases, deaths, recovered, recovered);
    }

    public static CovidData fetchHistoricalData(String countryCode, String date) throws IOException, ParseException {
        String urlString = "https://disease.sh/v3/covid-19/historical/" + countryCode + "?lastdays=all";

        HttpURLConnection connection = (HttpURLConnection) new URL(urlString).openConnection();
        connection.setRequestMethod("GET");
        connection.setRequestProperty("User-Agent", "Mozilla/5.0");

        int responseCode = connection.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new IOException("Sunucu HTTP hatası verdi: " + responseCode);
        }

        StringBuilder response = new StringBuilder();
        try (Scanner scanner = new Scanner(connection.getInputStream(), "UTF-8")) {
            while (scanner.hasNextLine()) {
                response.append(scanner.nextLine());
            }
        }

        JSONParser parser = new JSONParser();
        JSONObject json = (JSONObject) parser.parse(response.toString());

        JSONObject timeline = (JSONObject) json.get("timeline");
        JSONObject casesObj = (JSONObject) timeline.get("cases");
        JSONObject deathsObj = (JSONObject) timeline.get("deaths");
        JSONObject recoveredObj = (JSONObject) timeline.get("recovered");

        Integer cases = casesObj.get(date) != null ? ((Long) casesObj.get(date)).intValue() : 0;
        Integer deaths = deathsObj.get(date) != null ? ((Long) deathsObj.get(date)).intValue() : 0;
        Integer recovered = recoveredObj.get(date) != null ? ((Long) recoveredObj.get(date)).intValue() : 0;

        return new CovidData(cases, deaths, recovered, recovered);
    }

    // ==== EKLENEN: REST API için doğrudan kullanılabilir metodlar ====

    @SuppressWarnings("CallToPrintStackTrace")
    public static CovidData fetchCurrentData(String countryCode) {
        try {
            return fetchData(countryCode);
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            return null;
        }
    }

    @SuppressWarnings("CallToPrintStackTrace")
    public static CovidData fetchHistoricalData(String countryCode) {
        // Not: Tarih verisi istenmeden 30 günlük tüm veriler yerine sadece "son gün" gösterilir
        String today = java.time.format.DateTimeFormatter.ofPattern("M/d/yy")
                .format(java.time.LocalDate.now().minusDays(1));
        try {
            return fetchHistoricalData(countryCode, today);
        } catch (IOException | ParseException e) {
            e.printStackTrace();
            return null;
        }
    }
} 



