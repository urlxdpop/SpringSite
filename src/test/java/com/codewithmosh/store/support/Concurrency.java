package com.codewithmosh.store.support;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class Concurrency {
    
    public static List<Integer> runConcurrently(int n, Callable<Integer> task) throws Exception {
        var pool = Executors.newFixedThreadPool(n);
        var ready = new CountDownLatch(n);
        var go = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return task.call();
            }));
        }
        ready.await();
        go.countDown();
        List<Integer> codes = new ArrayList<>();
        for (var f : futures)
            codes.add(f.get(30, TimeUnit.SECONDS));
        pool.shutdown();
        return codes;
    }
}
