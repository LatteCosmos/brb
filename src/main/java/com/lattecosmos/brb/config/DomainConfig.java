package com.lattecosmos.brb.config;

import com.lattecosmos.brb.domain.StatusResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/** Registers the framework-free domain classes as Spring beans. */
@Configuration
public class DomainConfig {

    @Bean
    public StatusResolver statusResolver(AppProperties props) {
        return new StatusResolver(Duration.ofMinutes(props.justFinishedMinutes()));
    }
}
