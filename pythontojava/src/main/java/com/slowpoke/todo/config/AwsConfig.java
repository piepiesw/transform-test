package com.slowpoke.todo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;

/**
 * AWS SDK configuration for Bedrock Runtime client.
 */
@Configuration
public class AwsConfig {
    
    @Value("${aws.region:us-west-2}")
    private String awsRegion;
    
    /**
     * Create BedrockRuntimeClient bean.
     * Uses default credentials provider chain and configured region.
     * 
     * @return configured BedrockRuntimeClient
     */
    @Bean
    public BedrockRuntimeClient bedrockRuntimeClient() {
        return BedrockRuntimeClient.builder()
                .region(Region.of(awsRegion))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }
}
