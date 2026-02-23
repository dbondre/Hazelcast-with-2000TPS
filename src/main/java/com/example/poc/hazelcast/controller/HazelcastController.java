package com.example.poc.hazelcast.controller;

import com.example.poc.hazelcast.service.HazelcastService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HazelcastController {

    private final HazelcastService service;

    public HazelcastController(HazelcastService service) {
        this.service = service;
    }

    @GetMapping("/add-external-data")
    public String addExternalData() {
        service.addDummyDataExternal();
        return "15K dummy records added into Hazelcast!";
    }

    @GetMapping("/fetch-all-data-with-metrics")
    public Map<String, Object> fetchAllDataWithMetrics() {
        return service.fetchAllDataWithMetrics();
    }
}
