package NeuralNetworks;

import BasicAI.AITuple;

import java.io.IOException;
import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import ObjectsAI.Classification;

public class TestNN {

    // Main method that loads the model, generates test data, runs inference, performs classification, and compares outputs
    public static void main(String[] args) {
        // Declare the neural network object (NN_Scratch)
        NN_Scratch nn = null;

        try {
            // Load the trained model from file, handling any potential IOException or ClassNotFoundException
            nn = NN_Scratch.load("trained_model.ser");
            System.out.println("Model loaded!");
        } catch (IOException | ClassNotFoundException e) {
            // If model loading fails, print an error message and exit
            System.err.println("Error loading the model: " + e.getMessage());
            return;  // Exit if model loading fails
        }

        // Generate test input data
        ArrayList<AITuple> testInput = generateTestInput();
        
        // Print the test input data
        System.out.println("=== Test Input ===");
        testInput.forEach(t -> System.out.println("Category" + t.category + "Tag: " + t.tag + " : " + t.getValue()));

        // Declare the result list for neural network output
        List<AITuple> NN_result = null;

        try {
            // Run the test input through the trained neural network
            NN_result = nn.think(0, new ArrayList<>(testInput));
            System.out.println("\n=== Network Output ===");
            // Print the output of the neural network
            NN_result.forEach(f -> System.out.println("Category: " + f.category + "Tag: (" + f.tag + ") Value: " + f.fValue));
        } catch (Exception e) {
            // If an error occurs during the neural network inference, print the error message
            System.err.println("Error during inference: " + e.getMessage());
        }

        // Collect the tags of the neural network output for comparison
        List<String> nnOutput = new ArrayList<>();
        for (AITuple tuple : NN_result) {
            nnOutput.add(tuple.tag);
        }

        // Create a Classification object to test the classification method
        Classification classification = new Classification(testInput, false);
        System.out.println("\n=== Classification Output ===");
        
        // Declare the result list for classification output
        ArrayList<AITuple> classificationOutput = null;

        try {
            // Run the test input through the classification function
            classificationOutput = classification.functions(testInput);
            classificationOutput.forEach(f -> System.out.println("Category: " + f.category + "Tag: (" + f.tag + ")"));
        } catch (IOException e) {
            // If an error occurs during classification, print the error message
            System.err.println("Error during classification: " + e.getMessage());
        }

        // Collect the tags of the classification output for comparison
        List<String> classificationOutputList = new ArrayList<>();
        for (AITuple tuple : classificationOutput) {
            classificationOutputList.add(tuple.tag);
        }

        // Compare the outputs from the neural network and classification methods
        System.out.println("\n=== Comparison ===");
        compareOutputs(nnOutput, classificationOutputList);
    }

    // Helper method to generate test input data
    private static ArrayList<AITuple> generateTestInput() {
        Random rand = new Random(); // Random number generator
        ArrayList<AITuple> testInput = new ArrayList<>();
        
        // List of possible colors to be used for testing
        String[] colors = {"red", "yellow", "black", "gray", "green"};
        
        // Generate random test data with various types of sensor and robot information
        testInput.add(new AITuple("sensor", "INFRARED", rand.nextInt(101)));  // Random infrared sensor value (0-100)
        testInput.add(new AITuple("sensor", "CAMERA", colors[rand.nextInt(colors.length)]));  // Random color for camera
        testInput.add(new AITuple("sensor", "TOUCH", rand.nextInt(101)));  // Random lidar sensor value (0-100)
        testInput.add(new AITuple("sensor", "CHARGESTATION", rand.nextInt(101)));  // Random lidar sensor value (0-100)
        testInput.add(new AITuple("robotinfo", "BATTERY", rand.nextInt(101)));  // Random battery level (0-100)
        testInput.add(new AITuple("robotinfo", "ORIENTATION", rand.nextInt(4)));  // Random robot orientation (0-3)
        testInput.add(new AITuple("robotinfo", "XCOORD", rand.nextInt(201)));  // Random X coordinate (0-200)
        testInput.add(new AITuple("robotinfo", "YCOORD", rand.nextInt(201)));  // Random Y coordinate (0-200)
        testInput.add(new AITuple("robotinfo", "PLUGGED", String.valueOf(rand.nextBoolean())));  // Random plugged status (true/false)
        testInput.add(new AITuple("robotinfo", "TURNEDON", "true"));  // Robot turned on status (always "true" in this case)
        testInput.add(new AITuple("taskinfo", "HOLDING_DELIVERY", String.valueOf(rand.nextBoolean())));  // Random task delivery status (true/false)
        testInput.add(new AITuple("taskinfo", "ROOM", rand.nextInt(10)));  // Random room number (0-9)
        
        return testInput;  // Return the generated test data
    }

    // Helper method to compare the output of the neural network and the classification
    private static void compareOutputs(List<String> nnOutput, List<String> classificationOutput) {
        // Convert both lists into sets to ignore order and duplicates
        Set<String> nnSet = new HashSet<>(nnOutput);
        Set<String> classificationSet = new HashSet<>(classificationOutput);

        // Find the intersection of both sets (common elements)
        Set<String> intersection = new HashSet<>(nnSet);
        intersection.retainAll(classificationSet);

        // Calculate the match percentage
        double accuracy = ((double) intersection.size() / Math.max(nnSet.size(), classificationSet.size())) * 100;

        // Print the matched outputs and accuracy
        System.out.println("Matched outputs: " + intersection.size() + " common items");
        System.out.println("Accuracy: " + accuracy + "%");
    }
}
