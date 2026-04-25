package com.ticks;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TicksApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicksApplication.class, args);
    }

}
