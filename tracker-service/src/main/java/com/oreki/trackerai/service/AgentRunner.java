package com.oreki.trackerai.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.Scanner;

@Component
public class AgentRunner implements CommandLineRunner {

    private final ChatClient chatClient;
    private final PortfolioAgent portfolioAgent; // Save this to use it locally

    public AgentRunner(ChatClient.Builder builder, PortfolioAgent portfolioAgent) {
        this.portfolioAgent = portfolioAgent;
        // FIX: Do NOT attach defaultTools here. Keep the client clean.
        this.chatClient = builder.build(); 
    }

    @Override
    public void run(String... args) {
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("==================================================");
        System.out.println("🤖 HYBRID AGENT ONLINE");
        System.out.println("   Worker:  Llama 3.1:8b (Fetches Data)");
        System.out.println("   Manager: DeepSeek R1:7b (Analyzes Strategy)");
        System.out.println("==================================================");

        while (true) {
            System.out.print("\nYOU: ");
            String input = scanner.nextLine();
            if ("exit".equalsIgnoreCase(input)) break;

            System.out.println("... 🛠️  Llama is fetching data...");

            // PHASE 1: THE WORKER (Llama 3.1)
            // We attach tools ONLY for this specific call
            String rawResponse = chatClient.prompt()
                    .user(input)
                    .tools(portfolioAgent) // <--- ATTACH TOOLS HERE ONLY
                    .options(OllamaOptions.builder()
                            .model("llama3.1:8b")
                            .temperature(0.0)
                            .build())
                    .call()
                    .content();

            System.out.println("... 🧠 DeepSeek is analyzing...");

            // PHASE 2: THE MANAGER (DeepSeek-R1)
            // No .tools() are called here, so DeepSeek receives a pure text request.
            String finalAnalysis = chatClient.prompt()
                    .system("You are a Senior Financial Analyst. Review the findings.")
                    .user(u -> u.text("USER QUESTION: {question}\n\nJUNIOR RESEARCHER FINDINGS:\n{data}")
                            .param("question", input)
                            .param("data", rawResponse))
                    .options(OllamaOptions.builder()
                            .model("deepseek-r1:7b")
                            .temperature(0.6)
                            .build())
                    .call()
                    .content();

            String cleanOutput = finalAnalysis.replaceAll("(?s)<think>.*?</think>", "").trim();
            System.out.println("\nAI MANAGER:\n" + cleanOutput);
        }
    }
}