package com.oreki.trackerai.service;


import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.ValueRange;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;

@Service
public class PortfolioAgent {

    // --- CONFIGURATION ---
    // 1. PASTE YOUR SPREADSHEET ID HERE:
    @Value("${app.google.spreadsheet-id}")
    private String spreadsheetId;
    // 2. The exact name of the tab in your Google Sheset (Matches your filename)
    private static final String SHEET_NAME = "Portfolio Details";
    // ---------------------

    /**
     * Connects to Google Sheets and builds a map of "Fund Name" -> "Current Value".
     * Uses Smart Header Detection to find columns dynamically.
     */
 // ... imports remain the same

    private Map<String, Double> fetchPortfolioData() {
        System.out.println("--- [DEBUG] Starting Google Sheets Fetch ---"); // Checkpoint 1
        Map<String, Double> portfolio = new HashMap<>();
        try {
            // 1. Check Credentials File
            System.out.println("--- [DEBUG] Reading credentials.json..."); 
            java.io.File file = new java.io.File("credentials.json");
            if (!file.exists()) {
                System.out.println("--- [ERROR] credentials.json NOT FOUND at " + file.getAbsolutePath());
                return Map.of();
            }

            GoogleCredentials credentials = GoogleCredentials.fromStream(new FileInputStream(file))
                    .createScoped(Collections.singleton("https://www.googleapis.com/auth/spreadsheets.readonly"));

            System.out.println("--- [DEBUG] Authenticated. Connecting to API..."); // Checkpoint 2

            Sheets service = new Sheets.Builder(
                    new com.google.api.client.http.javanet.NetHttpTransport(),
                    new com.google.api.client.json.gson.GsonFactory(),
                    new HttpCredentialsAdapter(credentials))
                    .setApplicationName("TrackerAI")
                    .build();

            // 2. Executing API Call
            System.out.println("--- [DEBUG] Sending Request to Google for ID: " + spreadsheetId); 
            ValueRange response = service.spreadsheets().values()
                    .get(spreadsheetId, SHEET_NAME + "!A2:Z")
                    .execute();
            
            System.out.println("--- [DEBUG] Response Received!"); // Checkpoint 3

            List<List<Object>> values = response.getValues();
            if (values == null || values.isEmpty()) {
                System.out.println("--- [WARN] Sheet returned NO DATA (Empty List)");
                return Map.of();
            }
            
            System.out.println("--- [DEBUG] Processing " + values.size() + " rows..."); // Checkpoint 4

            // (Keep your parsing logic here, but don't print every row unless necessary)
            // ... [Insert your existing parsing logic] ...
            
            // Smart Header Detection Logic...
            List<Object> headers = values.get(0);
            int nameColIndex = -1;
            int valueColIndex = -1;
            
            // ... [Your existing header loop] ...
            
            System.out.println("--- [DEBUG] Scanning Headers: " + headers);

            for (int i = 0; i < headers.size(); i++) {
                String header = headers.get(i).toString().toLowerCase().trim(); // Trim removes hidden spaces

                // 1. Find Name (Only if not found yet)
                if (nameColIndex == -1) {
                    if (header.equals("fund/stock") || header.contains("scheme name") || header.contains("fund name")) {
                        nameColIndex = i;
                        System.out.println("--- [DEBUG] Found Name Column at index " + i + ": " + headers.get(i));
                    }
                }

                // 2. Find Value (Only if not found yet)
                if (valueColIndex == -1) {
                    if (header.equals("current value") || header.contains("current val") || header.contains("market val")) {
                        valueColIndex = i;
                        System.out.println("--- [DEBUG] Found Value Column at index " + i + ": " + headers.get(i));
                    }
                }
            }
            
            // Fallback: If "Fund/Stock" specifically wasn't caught by strict checks, try loose check
            if (nameColIndex == -1) {
                 for (int i = 0; i < headers.size(); i++) {
                     String header = headers.get(i).toString().toLowerCase();
                     if (header.contains("fund") || header.contains("stock")) {
                         nameColIndex = i;
                         System.out.println("--- [DEBUG] Fallback: Found Name Column at index " + i);
                         break; // Stop immediately!
                     }
                 }
            }

            if (nameColIndex == -1 || valueColIndex == -1) {
                System.out.println("--- [ERROR] Still could not find columns. NameIndex: " + nameColIndex + ", ValueIndex: " + valueColIndex);
                return Map.of();
            }
            // --- DATA PARSING ---
            // Start from Row 1 (Skip Header)
            for (int i = 1; i < values.size(); i++) {
                List<Object> row = values.get(i);
                // Ensure row is long enough to have both columns
                if (row.size() > Math.max(nameColIndex, valueColIndex)) {
                    try {
                        String name = row.get(nameColIndex).toString();
                        String rawValue = row.get(valueColIndex).toString();

                        // Clean price string (Remove "₹", ",", " ")
                        String cleanValue = rawValue.replaceAll("[^\\d.]", "");
                        
                        if (!cleanValue.isEmpty()) {
                            portfolio.put(name, Double.parseDouble(cleanValue));
                        }
                    } catch (Exception e) {
                        // Ignore bad rows (totals, empty lines)
                    }
                }
            }

            System.out.println("--- [DEBUG] Finished Parsing. Found " + portfolio.size() + " funds."); // Checkpoint 5

        } catch (IOException e) {
            System.out.println("--- [ERROR] IOException occurred:");
            e.printStackTrace(); // This will print the actual error to the console
            return Map.of();
        } catch (Exception e) {
             System.out.println("--- [ERROR] Unexpected Error:");
             e.printStackTrace();
             return Map.of();
        }
        return portfolio;
    }

    @Tool(description = "Calculates the total value of the user's investment portfolio from Google Sheets")
    public double getPortfolioValue() {
        Map<String, Double> data = fetchPortfolioData();
        return data.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    @Tool(description = "Checks if a specific fund category needs rebalancing based on live Sheet data")
    public String checkRebalance(String category) {
        Map<String, Double> data = fetchPortfolioData();

        // 1. Calculate Total Portfolio
        double totalPortfolioValue = data.values().stream().mapToDouble(Double::doubleValue).sum();

        // 2. Find the specific fund (Fuzzy Search)
        // This looks for any fund that *contains* the category name (e.g. "Gold" matches "Sovereign Gold Bond")
        String foundKey = data.keySet().stream()
                .filter(k -> k.toLowerCase().contains(category.toLowerCase()))
                .findFirst()
                .orElse(null);

        if (foundKey == null) {
            return "Category '" + category + "' not found in Sheet. Checked " + data.size() + " funds.";
        }

        // 3. Calculate Allocation
        double fundValue = data.get(foundKey);
        double allocation = (fundValue / totalPortfolioValue) * 100;

        // 4. Generate Advice
        if (allocation > 30.0) {
            return String.format("ALERT: %s (%s) is at %.2f%% of your portfolio. This is high! Consider selling.", 
                    category, foundKey, allocation);
        } else {
            return String.format("%s (%s) is healthy at %.2f%%. Keep investing.", 
                    category, foundKey, allocation);
        }
    }
}