package com.agentbridge.enterprise.seed;

import io.quarkus.runtime.StartupEvent;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.transaction.Transactional;

import java.util.logging.Logger;

@ApplicationScoped
public class DataSeeder {

    private static final Logger LOGGER = Logger.getLogger(DataSeeder.class.getName());

    @Transactional
    public void onStart(@Observes StartupEvent event) {
        LOGGER.info("Data seeding handled by import.sql");
    }
}

// Made with Bob
