package fr.pipelinemonitor.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@SpringBootApplication
public class ApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiApplication.class, args);
    }

    /** L'horloge est injectée plutôt qu'appelée directement : les tests peuvent ainsi "figer" le temps. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
