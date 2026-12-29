package com.sams.config;

import com.sams.service.SeedDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Runs ONLY when the user explicitly activates the "seed" profile:
 *   mvn spring-boot:run -Dspring-boot.run.profiles=seed
 * Requires SAMS_DEMO_PASSWORD env var or falls back to prompting via Admin UI.
 */
@Component
@Profile("seed")
@Order(3)
public class SeedDataRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedDataRunner.class);
    private final SeedDataService seedDataService;

    public SeedDataRunner(SeedDataService seedDataService) {
        this.seedDataService = seedDataService;
    }

    @Override
    public void run(ApplicationArguments args) {
        String demoPassword = System.getenv("SAMS_DEMO_PASSWORD");
        if (demoPassword == null || demoPassword.isBlank()) {
            log.warn("Seed profile active, but SAMS_DEMO_PASSWORD env var is not set. " +
                    "Skipping CLI seed. Set SAMS_DEMO_PASSWORD or use /admin/settings in the UI.");
            return;
        }
        SeedDataService.SeedResult result = seedDataService.loadSampleData(demoPassword);
        log.info("Seed result: {}", result.message());
    }
}
