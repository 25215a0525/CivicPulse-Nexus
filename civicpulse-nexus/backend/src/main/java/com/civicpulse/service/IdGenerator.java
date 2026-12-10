package com.civicpulse.service;

import java.time.Year;
import java.util.UUID;

final class IdGenerator {
    private IdGenerator() {}
    static String create(String prefix) {
        return prefix + "-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
