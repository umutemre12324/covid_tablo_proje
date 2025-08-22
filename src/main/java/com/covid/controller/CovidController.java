package com.covid.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.covid.view.CompireGrafik.CovidData;
import com.covid.view.CovidDataFetcher;


@RestController
@RequestMapping("/api/covid")
public class CovidController {

    @GetMapping("/current/{country}")
    public CovidData getCurrentData(@PathVariable String country) {
        return CovidDataFetcher.fetchCurrentData(country);
    }

    @GetMapping("/history/{country}")
    public CovidData getHistoricalData(@PathVariable String country) {
        return CovidDataFetcher.fetchHistoricalData(country);
    }
}
