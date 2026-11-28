package com.ticketx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TicketxApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketxApplication.class, args);
    }
}
