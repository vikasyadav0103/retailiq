package com.innov8labs.retailiq.dashboard;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ForecastClockConfiguration {
    @Bean
    Clock retailIqClock() {
        return Clock.systemUTC();
    }
}
