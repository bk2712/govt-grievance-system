package com.example.demo;

import org.junit.jupiter.api.Test;

/** Verifies the Spring context loads with Flyway migrations against real Postgres + Redis. */
class GovtGrievanceSystemApplicationTests extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
        // Container boots + Flyway migrates + all beans wire correctly => this test passes.
    }
}
