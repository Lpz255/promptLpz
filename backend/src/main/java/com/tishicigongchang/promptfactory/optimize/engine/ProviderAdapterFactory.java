package com.tishicigongchang.promptfactory.optimize.engine;

import com.tishicigongchang.promptfactory.optimize.ProviderTarget;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ProviderAdapterFactory {

    private final Map<ProviderTarget, ProviderAdapter> adapterMap;

    public ProviderAdapterFactory(List<ProviderAdapter> adapters) {
        this.adapterMap = adapters.stream()
                .filter(a -> a instanceof ClaudeProviderAdapter || a instanceof GptProviderAdapter || a instanceof GeminiProviderAdapter || a instanceof CodexProviderAdapter)
                .collect(Collectors.toMap(this::resolveProvider, Function.identity()));
    }

    public ProviderAdapter getAdapter(ProviderTarget target) {
        return adapterMap.getOrDefault(target, adapterMap.get(ProviderTarget.CLAUDE));
    }

    private ProviderTarget resolveProvider(ProviderAdapter adapter) {
        if (adapter instanceof ClaudeProviderAdapter claude) return claude.provider();
        if (adapter instanceof GptProviderAdapter gpt) return gpt.provider();
        if (adapter instanceof GeminiProviderAdapter gemini) return gemini.provider();
        if (adapter instanceof CodexProviderAdapter codex) return codex.provider();
        return ProviderTarget.CLAUDE;
    }
}
