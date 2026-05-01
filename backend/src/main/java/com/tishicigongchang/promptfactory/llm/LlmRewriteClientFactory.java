package com.tishicigongchang.promptfactory.llm;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class LlmRewriteClientFactory {

    private final Map<ProviderTarget, LlmRewriteClient> clients;

    public LlmRewriteClientFactory(List<LlmRewriteClient> clients) {
        this.clients = Map.copyOf(clients.stream()
                .collect(Collectors.toMap(LlmRewriteClient::provider, Function.identity())));
    }

    public LlmRewriteClient getClient(ProviderTarget provider) {
        LlmRewriteClient client = clients.get(provider);
        if (client == null) {
            throw new IllegalStateException("No rewrite client registered for provider: " + provider);
        }
        return client;
    }
}
