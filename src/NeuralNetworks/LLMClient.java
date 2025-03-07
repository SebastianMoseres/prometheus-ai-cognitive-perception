package NeuralNetworks;

import java.net.http.*;
import java.net.URI;
import java.net.http.HttpRequest.BodyPublishers;
import java.io.IOException;

public class LLMClient {

    // Hugging Face API token
    private static final String apiKey = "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"; // Replace with your Hugging Face API token
    private static final String apiUrl = "https://api-inference.huggingface.co/models/gpt2-medium";

    public static String getLLMResponse(String prompt) throws IOException, InterruptedException {
        // Create the HttpClient instance
        HttpClient client = HttpClient.newHttpClient();

        // Request body in raw JSON format
        String requestBody = "{\"inputs\": \"" + prompt + "\"}";

        // Build the HTTP request
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(apiUrl))
            .header("Authorization", "Bearer " + apiKey)
            .header("Content-Type", "application/json")
            .POST(BodyPublishers.ofString(requestBody)) // Correctly using the requestBody variable here
            .build();

        // Send the request and get the response
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        // Manually parse the response string to extract the content
        String responseBody = response.body();

        // Find the start and end indices of the "generated_text" field in the JSON response
        int startIndex = responseBody.indexOf("\"generated_text\":\"") + 18;  // Position where the generated text starts
        int endIndex = responseBody.indexOf("\"}", startIndex);  // Position where the generated text ends

        // If we found the "generated_text" field and extracted it correctly
        if (startIndex != -1 && endIndex != -1) {
            return responseBody.substring(startIndex, endIndex); // Extract and return the content
        } else {
            return "Error: Unable to parse the response content.";
        }
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        // Example prompt to send to the LLM
        String prompt = "Write one sentence explaining the concept of Artificial Intelligence.";

        // Get the response from the LLM
        String response = getLLMResponse(prompt);

        // Print the LLM's response
        System.out.println("LLM Response: " + response);
    }
}
