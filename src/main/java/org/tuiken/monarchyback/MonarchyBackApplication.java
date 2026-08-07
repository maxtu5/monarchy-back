package org.tuiken.monarchyback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class MonarchyBackApplication {

    public static void main(String[] args) {
        SpringApplication.run(MonarchyBackApplication.class, args);
    }

}
