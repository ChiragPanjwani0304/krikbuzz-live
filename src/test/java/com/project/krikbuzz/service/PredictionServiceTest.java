package com.project.krikbuzz.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PredictionServiceTest {

    @Test
    void scoresExactNextAndFarBuckets() {
        assertEquals(10, PredictionService.points("6-10", 8));
        assertEquals(3, PredictionService.points("0-5", 6));
        assertEquals(0, PredictionService.points("0-5", 14));
    }
}