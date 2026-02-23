package com.example.poc.hazelcast.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DataRecord {
    private String key;
    private String value;
}
