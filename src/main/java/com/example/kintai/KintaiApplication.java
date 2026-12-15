package com.example.kintai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
public class KintaiApplication {
    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone(AppTime.TOKYO));
        SpringApplication.run(KintaiApplication.class, args);
    }
}
