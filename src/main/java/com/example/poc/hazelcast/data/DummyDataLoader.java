package com.example.poc.hazelcast.data;

import com.example.poc.hazelcast.model.DataRecord;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class DummyDataLoader {

    public List<DataRecord> loadData() {

        InputStream inputStream =
                getClass().getResourceAsStream("/data/dummy-data.csv");

        if (inputStream == null) {
            throw new RuntimeException(
                    "dummy-data.csv not found in resources/data folder");
        }

        try (BufferedReader reader =
                     new BufferedReader(new InputStreamReader(inputStream))) {

            return reader.lines()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty())
                    .filter(line -> line.contains("\t")) // valid tab-separated rows
                    .map(line -> {
                        String[] parts = line.split("\t", 2);
                        return new DataRecord(parts[0], parts[1]);
                    })
                    .collect(Collectors.toList());

        } catch (Exception e) {
            throw new RuntimeException("Failed to load dummy data", e);
        }
    }
}
