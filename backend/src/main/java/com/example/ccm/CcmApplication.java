package com.example.ccm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CcmApplication {
    public static void main(String[] args) {
        SpringApplication.run(CcmApplication.class, args);
    }
}
