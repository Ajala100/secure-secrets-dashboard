package com.ahmad.secretsdashboard.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;

@Configuration
public class AwsSecretsManagerConfig {

    @Bean
    SecretsManagerClient secretsManagerClient(@Value("${aws.region}") String region) {
        // Uses the AWS SDK default credential provider chain:
        // ECS task role in AWS, or the local AWS profile during development.
        return SecretsManagerClient.builder()
                .region(Region.of(region))
                .build();
    }
}
