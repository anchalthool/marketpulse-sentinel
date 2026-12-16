package com.marketpulse.sentinel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MarketpulseSentinelApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                MarketpulseSentinelApplication.class,
                args
        );
    }
}