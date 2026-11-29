package com.ahmad.secretsdashboard.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import software.amazon.awssdk.services.secretsmanager.model.GetSecretValueRequest;
import software.amazon.awssdk.services.secretsmanager.model.ListSecretsRequest;
import software.amazon.awssdk.services.secretsmanager.model.SecretListEntry;

import java.util.List;

@Service
public class SecretService {
    private final SecretsManagerClient client;
    private final String namePrefix;
    private final boolean enabled;

    public SecretService(
            SecretsManagerClient client,
            @Value("${aws.secrets-manager.name-prefix:}") String namePrefix,
            @Value("${aws.secrets-manager.enabled:false}") boolean enabled) {
        this.client = client;
        this.namePrefix = namePrefix == null ? "" : namePrefix;
        this.enabled = enabled;
    }

    public List<SecretSummary> listSecrets() {
        if (!enabled) return List.of();
        var request = ListSecretsRequest.builder()
                .filters(namePrefix.isBlank() ? List.of() : List.of(
                        software.amazon.awssdk.services.secretsmanager.model.Filter.builder()
                                .key("name").values(namePrefix).build()))
                .maxResults(100)
                .build();

        return client.listSecretsPaginator(request).stream()
                .flatMap(response -> response.secretList().stream())
                .map(this::toSummary)
                .toList();
    }

    private SecretSummary toSummary(SecretListEntry entry) {
        return new SecretSummary(entry.name(), entry.lastChangedDate(),
                entry.lastAccessedDate(), entry.arn());
    }

    /**
     * Retrieve a value for an internal integration or a locally controlled demo.
     * Never log or return this value from a public controller.
     */
    public String retrieveSecretValue(String secretId) {
        if (!enabled) throw new IllegalStateException("AWS Secrets Manager integration is disabled.");
        return client.getSecretValue(GetSecretValueRequest.builder()
                .secretId(secretId)
                .build()).secretString();
    }

    public record SecretSummary(String name,
                                java.time.Instant lastChanged,
                                java.time.Instant lastAccessed,
                                String arn) {}
}
