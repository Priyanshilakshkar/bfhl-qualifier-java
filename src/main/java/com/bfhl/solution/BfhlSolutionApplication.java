package com.bfhl.solution;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BfhlSolutionApplication {

    private static final Logger log = LoggerFactory.getLogger(BfhlSolutionApplication.class);

    public static void main(String[] args) {
        log.info("Starting BFHL Solution Application...");
        SpringApplication app = new SpringApplication(BfhlSolutionApplication.class);
        app.setWebApplicationType(org.springframework.boot.WebApplicationType.NONE);
        app.run(args);
        log.info("BFHL Solution Application finished startup execution.");
    }
}
