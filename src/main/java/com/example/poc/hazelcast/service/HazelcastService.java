package com.example.poc.hazelcast.service;

import com.example.poc.hazelcast.data.DummyDataLoader;
import com.example.poc.hazelcast.model.DataRecord;
import com.hazelcast.core.HazelcastInstance;
import com.hazelcast.map.IMap;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class HazelcastService {

    private final HazelcastInstance hazelcastInstance;
    private final DummyDataLoader dataLoader;

    public HazelcastService(HazelcastInstance hazelcastInstance,
                            DummyDataLoader dataLoader) {
        this.hazelcastInstance = hazelcastInstance;
        this.dataLoader = dataLoader;
    }

    /**
     * Load dummy data into Hazelcast
     */
    public void addDummyDataExternal() {

        IMap<String, String> map = hazelcastInstance.getMap("data-map");
        List<DataRecord> records = dataLoader.loadData();

        for (DataRecord record : records) {
            map.put(record.getKey(), record.getValue());
        }

        System.out.println("✅ Loaded " + records.size() + " records into Hazelcast");
    }

    /**
     * TRUE ~2000 TPS using controlled concurrency
     * Prints metrics to terminal only
     */
    public void fetchAllDataWithMetrics() throws Exception {

        IMap<String, String> map = hazelcastInstance.getMap("data-map");
        List<DataRecord> records = dataLoader.loadData();

        int TARGET_TPS = 2000;
        int DURATION_SEC = 10;

        int totalRequests = TARGET_TPS * DURATION_SEC;

        System.out.println("🔥 Running load test...");
        System.out.println("Target TPS: " + TARGET_TPS);
        System.out.println("Duration: " + DURATION_SEC + " sec");
        System.out.println("Total Requests: " + totalRequests);

        ExecutorService executor = Executors.newFixedThreadPool(300);

        Semaphore rateLimiter = new Semaphore(0);

        ScheduledExecutorService scheduler =
                Executors.newScheduledThreadPool(1);

        // Release permits evenly -> precise TPS
        scheduler.scheduleAtFixedRate(
                () -> rateLimiter.release(TARGET_TPS / 10),
                0,
                100,
                TimeUnit.MILLISECONDS
        );

        AtomicLong minLatency = new AtomicLong(Long.MAX_VALUE);
        AtomicLong maxLatency = new AtomicLong(0);

        Instant startTotal = Instant.now();

        CountDownLatch latch = new CountDownLatch(totalRequests);

        for (int i = 0; i < totalRequests; i++) {

            final String key =
                    records.get(i % records.size()).getKey();

            executor.submit(() -> {
                try {

                    rateLimiter.acquire();

                    Instant start = Instant.now();

                    String value = map.get(key);

                    Instant end = Instant.now();

                    long latency =
                            Duration.between(start, end).toMillis();

                    minLatency.updateAndGet(x -> Math.min(x, latency));
                    maxLatency.updateAndGet(x -> Math.max(x, latency));

                    // 🔥 Print data to terminal
//                    System.out.println("Key: " + key + " -> " + value);

                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();

        Instant endTotal = Instant.now();

        executor.shutdown();
        scheduler.shutdown();

        long totalDuration =
                Duration.between(startTotal, endTotal).toMillis();

        long approxTPS =
                totalRequests * 1000 / Math.max(totalDuration, 1);

        System.out.println("\n========== FINAL METRICS ==========");
        System.out.println("Min Latency: " + minLatency.get() + " ms");
        System.out.println("Max Latency: " + maxLatency.get() + " ms");
        System.out.println("Total Ops: " + totalRequests);
        System.out.println("Total Time: " + totalDuration + " ms");
        System.out.println("🔥 Achieved TPS: " + approxTPS);
        System.out.println("===================================");
    }
}
