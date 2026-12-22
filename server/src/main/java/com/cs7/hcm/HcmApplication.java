package com.cs7.hcm;

import com.cs7.hcm.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
@EnableScheduling
public class HcmApplication {

    public static void main(String[] args) {
        SpringApplication.run(HcmApplication.class, args);
    }
}
