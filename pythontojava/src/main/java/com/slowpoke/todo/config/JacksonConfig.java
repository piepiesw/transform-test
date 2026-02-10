package com.slowpoke.todo.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Jackson ObjectMapper configuration.
 */
@Configuration
public class JacksonConfig {
    
    /**
     * Create and configure ObjectMapper bean.
     * Disables writing dates as timestamps for proper ISO-8601 formatting.
     * 
     * @return configured ObjectMapper
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        mapper.findAndRegisterModules(); // Register JavaTimeModule for Java 8 date/time types
        return mapper;
    }
}
