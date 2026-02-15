# 🚀 Tracker AI: Hybrid Financial Agent

A strict, secure, and intelligent portfolio tracker powered by a **Hybrid AI Architecture**.

This project uses **Llama 3.1** as a "Worker" to fetch real-time data from Google Sheets and **DeepSeek-R1** as a "Manager" to provide high-level strategic analysis.

## 🏗️ Architecture: The "Manager-Worker" Pattern



* **The Body (Spring Boot):** Orchestrates the conversation and tool execution.
* **The Worker (Llama 3.1:8b):** A tool-enabled model that reliably calls the Google Sheets API to fetch live portfolio data. It does not hallucinate numbers.
* **The Brain (DeepSeek-R1:7b):** A reasoning model that takes the raw data from Llama and applies financial logic (e.g., "Is 2% Gold allocation too low?") to give advice.
* **The Infrastructure (Docker):** Runs local Ollama instances on Intel Arc/NVIDIA GPUs.

---

## 🛠️ Prerequisites

* **Docker Desktop** (or Docker Engine)
* **Java 21** (JDK)
* **Google Cloud Project** (for Sheets API)
* **Ollama** (Running via Docker)

---
