package com.rikkeipay.tracing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
@RestController
public class TracingApplication {

    private static final Logger log = LoggerFactory.getLogger(TracingApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(TracingApplication.class, args);
        log.info("Tracing application started!");
    }

    @GetMapping("/api/test-tracing")
    public String testTracing() {
        log.info("Received request for test-tracing endpoint.");
        // Simulate a service call
        performServiceLogic();
        log.info("Finished processing request.");
        return "Tracing test successful!";
    }

    private void performServiceLogic() {
        log.info("Executing core business logic in service layer...");
        // Some work happens here
    }
}
