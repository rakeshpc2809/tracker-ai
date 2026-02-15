package com.oreki.trackerai.config;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.oreki.trackerai.service.PortfolioAgent;

@Configuration
public class McpConfig {

    @Bean
    public ToolCallbackProvider portfolioTools(PortfolioAgent PortfolioAgent) {
        // This explicitly scans the 'portfolioService' bean for methods with @Tool
        return MethodToolCallbackProvider.builder()
                .toolObjects(PortfolioAgent)
                .build();
    }
}