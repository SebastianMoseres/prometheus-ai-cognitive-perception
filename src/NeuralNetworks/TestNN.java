package NeuralNetworks;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.knowm.xchart.*;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
// import org.knowm.xchart.style.Styler;
// import org.knowm.xchart.style.Styler.TextAlignment;
import java.util.stream.IntStream;
import java.util.Arrays;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

import BasicAI.AITuple;
import ObjectsAI.Classification;

public class TestNN {

    // Structure to hold a single test case from the file
    static class TestCase {

        ArrayList<AITuple> input;
        List<String> expectedOutput; // Store expected tags as strings

        TestCase(ArrayList<AITuple> input, List<String> expectedOutput) {
            this.input = input;
            this.expectedOutput = expectedOutput;
        }
    }

    // Main method that loads the model, loads test data from file, runs inference, performs classification, and compares outputs
    public static void main(String[] args) {
        // Declare the neural network object (NN_Scratch)
        NN_Scratch nn = null;
        String modelFilename = "trained_model2.ser";
        String testDataFilename = "classification_log2.txt"; // Your data file

        try {
            // Load the trained model from file
            nn = NN_Scratch.load(modelFilename);
            System.out.println("Model '" + modelFilename + "' loaded successfully!");
        } catch (IOException | ClassNotFoundException e) {
            // If model loading fails, print an error message and exit
            System.err.println("Error loading the model '" + modelFilename + "': " + e.getMessage());
            e.printStackTrace();
            return;  // Exit if model loading fails
        }

        // Load test cases from the specified file
        List<TestCase> testCases = loadTestCasesFromFile(testDataFilename);
        if (testCases.isEmpty()) {
            System.err.println("No test cases loaded from '" + testDataFilename + "'. Exiting.");
            return;
        }
        System.out.println("Loaded " + testCases.size() + " test cases from '" + testDataFilename + "'.");

        // Lists to store accuracy results for averaging
        List<Double> nnAccuracies = new ArrayList<>();
        List<Double> classificationAccuracies = new ArrayList<>();
        List<Double> nnVsClassificationAccuracies = new ArrayList<>();

        int testCaseNum = 0;
        for (TestCase testCase : testCases) {
            testCaseNum++;
            System.out.println("\n=== Processing Test Case " + testCaseNum + " ===");

            // --- Print Input and Ground Truth ---
            System.out.println("--- Test Input ---");
            testCase.input.forEach(t -> System.out.println("  " + t.category + " : " + t.tag + " : " + t.toString())); // Use getValueAsString or similar
            System.out.println("--- Ground Truth Output (" + testCase.expectedOutput.size() + " facts) ---");
            // testCase.expectedOutput.forEach(f -> System.out.println("  " + f));

            // --- Run Neural Network ---
            List<AITuple> nnResultTuples = null;
            List<String> nnOutputTags = new ArrayList<>();
            System.out.println("\n--- Neural Network Output ---");
            try {
                // Make sure the nn.think() method exists and accepts these parameters
                // The '0' might be a placeholder for a specific thinking mode or ID
                nnResultTuples = nn.think(0, new ArrayList<>(testCase.input)); // Pass a copy if needed
                if (nnResultTuples != null) {
                    // Extract tags (assuming AITuple has a 'tag' field or similar getter)
                    nnOutputTags = nnResultTuples.stream().map(t -> t.tag).collect(Collectors.toList());
                    nnResultTuples.forEach(f -> System.out.println("  Category: " + f.category + " Tag: (" + f.tag + ") Value: " + f.fValue)); // Adjust based on AITuple structure
                    System.out.println("  (NN generated " + nnOutputTags.size() + " facts)");
                } else {
                    System.out.println("  NN returned null output.");
                }
            } catch (Exception e) {
                System.err.println("  Error during NN inference: " + e.getMessage());
                e.printStackTrace();
                // Continue to next test case or handle error as needed
            }

            // --- Run Classification Method ---
            // Check if Classification needs to be instantiated per case or can be reused
            Classification classification = new Classification(testCase.input, false); // Assuming constructor takes input
            ArrayList<AITuple> classificationResultTuples = null;
            List<String> classificationOutputTags = new ArrayList<>();
            System.out.println("\n--- Classification Method Output ---");
            try {
                // Ensure the 'functions' method exists and takes input
                classificationResultTuples = classification.functions(new ArrayList<>(testCase.input)); // Pass a copy
                if (classificationResultTuples != null) {
                    // Extract tags
                    classificationOutputTags = classificationResultTuples.stream().map(t -> t.tag).collect(Collectors.toList());
                    classificationResultTuples.forEach(f -> System.out.println("  Category: " + f.category + " Tag: (" + f.tag + ")")); // Adjust based on AITuple
                    System.out.println("  (Classification generated " + classificationOutputTags.size() + " facts)");
                } else {
                    System.out.println("  Classification returned null output.");
                }
            } catch (IOException e) { // Catch specific exceptions if known
                System.err.println("  Error during classification: " + e.getMessage());
                e.printStackTrace();
                // Continue or handle
            } catch (Exception e) { // Catch other potential exceptions
                System.err.println("  Unexpected error during classification: " + e.getMessage());
                e.printStackTrace();
            }

            // --- Compare Outputs ---
            System.out.println("\n--- Comparisons for Test Case " + testCaseNum + " ---");
            // Compare NN vs Ground Truth
            double nnAccuracy = compareOutputs(nnOutputTags, testCase.expectedOutput, "NN vs Ground Truth");
            nnAccuracies.add(nnAccuracy);

            // Compare Classification vs Ground Truth
            double classificationAccuracy = compareOutputs(classificationOutputTags, testCase.expectedOutput, "Classification vs Ground Truth");
            classificationAccuracies.add(classificationAccuracy);

            // Compare NN vs Classification (original comparison)
            double nnVsClassAccuracy = compareOutputs(nnOutputTags, classificationOutputTags, "NN vs Classification");
            nnVsClassificationAccuracies.add(nnVsClassAccuracy);

        } // End of loop through test cases

        // --- Calculate and Print Overall Averages ---
        System.out.println("\n=====================================");
        System.out.println("=== Overall Average Results (" + testCases.size() + " Test Cases) ===");
        System.out.println("=====================================");
        System.out.printf("Average NN Accuracy (vs Ground Truth):           %.2f%%\n", calculateAverage(nnAccuracies));
        System.out.printf("Average Classification Accuracy (vs Ground Truth): %.2f%%\n", calculateAverage(classificationAccuracies));
        System.out.printf("Average NN vs Classification Similarity:         %.2f%%\n", calculateAverage(nnVsClassificationAccuracies));
        System.out.println("=====================================");

        // --- Generate Graphs ---
        // Define the output directory
        String outputDir = "test_results/graphs"; // Relative path to save graphs

        // Generate a timestamp string
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());

        try {
            // Create the output directory if it doesn't exist
            Path outputPath = Paths.get(outputDir);
            Files.createDirectories(outputPath); // Creates parent directories if needed

            System.out.println("\nGenerating graphs in " + outputDir + "...");

            // Generate filenames with path and timestamp
            String lineChartFilename = Paths.get(outputDir, "nn_accuracy_line_" + timeStamp + ".png").toString();
            String nnHistFilename = Paths.get(outputDir, "nn_accuracy_hist_" + timeStamp + ".png").toString();
            String classHistFilename = Paths.get(outputDir, "classification_accuracy_hist_" + timeStamp + ".png").toString();
            String barChartFilename = Paths.get(outputDir, "average_accuracies_bar_" + timeStamp + ".png").toString();


            generateAccuracyLineChart(nnAccuracies, "NN Accuracy per Test Case", lineChartFilename);
            generateAccuracyHistogram(nnAccuracies, "NN Accuracy Distribution (vs GT)", nnHistFilename);
            generateAccuracyHistogram(classificationAccuracies, "Classification Accuracy Distribution (vs GT)", classHistFilename);
            generateAccuracyBarChart(calculateAverage(nnAccuracies), calculateAverage(classificationAccuracies), calculateAverage(nnVsClassificationAccuracies), barChartFilename);
            System.out.println("Graphs saved successfully.");

        } catch (IOException e) {
            System.err.println("Error generating or saving graphs: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Helper method to load test cases from the specified file
    private static List<TestCase> loadTestCasesFromFile(String filename) {
        List<TestCase> testCases = new ArrayList<>();
        // Pattern to match the Input/Output lines and capture the content inside brackets
        Pattern inputPattern = Pattern.compile("^Input:\\s*\\[(.*)\\]$");
        Pattern outputPattern = Pattern.compile("^Output:\\s*\\[(.*)\\]$");

        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            ArrayList<AITuple> currentInput = null;
            List<String> currentExpectedOutput = null;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                Matcher inputMatcher = inputPattern.matcher(line);
                Matcher outputMatcher = outputPattern.matcher(line);

                if (inputMatcher.matches()) {
                    // If we were building a previous test case, store it first (handles missing Output lines)
                    if (currentInput != null && currentExpectedOutput != null) {
                        System.err.println("Warning: Found new 'Input:' line before 'Output:' for previous input. Storing previous case.");
                        testCases.add(new TestCase(currentInput, currentExpectedOutput));
                        currentExpectedOutput = null; // Reset expected output
                    } else if (currentInput != null) {
                        System.err.println("Warning: Found new 'Input:' line but previous input had no matching 'Output:'. Discarding previous input.");
                    }

                    currentInput = parseInputLine(inputMatcher.group(1));
                    currentExpectedOutput = null; // Reset expected output for the new input

                } else if (outputMatcher.matches()) {
                    if (currentInput != null) {
                        currentExpectedOutput = parseOutputLine(outputMatcher.group(1));
                        // Add the completed test case
                        testCases.add(new TestCase(currentInput, currentExpectedOutput));
                        // Reset for the next pair
                        currentInput = null;
                        currentExpectedOutput = null;
                    } else {
                        System.err.println("Warning: Found 'Output:' line without a preceding 'Input:' line. Skipping.");
                    }
                }
            }
            // Handle case where the file ends after an Input line without a matching Output
            if (currentInput != null && currentExpectedOutput == null) {
                System.err.println("Warning: File ended after an 'Input:' line without a matching 'Output:'. Discarding last input.");
            } else if (currentInput != null && currentExpectedOutput != null) {
                // This case should theoretically be handled by the InputMatcher check block,
                // but added as a safeguard if the last pair is Input/Output exactly at EOF.
                testCases.add(new TestCase(currentInput, currentExpectedOutput));
            }

        } catch (IOException e) {
            System.err.println("Error reading test data file '" + filename + "': " + e.getMessage());
            e.printStackTrace();
        }
        return testCases;
    }

    // Helper method to parse the content inside the Input: [...] line
    private static ArrayList<AITuple> parseInputLine(String content) {
        ArrayList<AITuple> tuples = new ArrayList<>();
        if (content == null || content.trim().isEmpty()) {
            return tuples;
        }
        String[] pairs = content.split("\\s*,\\s*"); // Split by comma, allowing whitespace around it
        for (String pair : pairs) {
            String[] parts = pair.split("\\s*:\\s*", 3); // Split by colon, limit to 3 parts
            if (parts.length == 3) {
                String category = parts[0].trim();
                String tag = parts[1].trim();
                String valueStr = parts[2].trim();

                // Attempt to parse value to its likely type for AITuple constructor
                // (AITuple needs to handle Object or have specific constructors)
                Object value;
                try {
                    value = Integer.parseInt(valueStr);
                } catch (NumberFormatException e1) {
                    try {
                        value = Double.parseDouble(valueStr); // Or Float
                    } catch (NumberFormatException e2) {
                        if (valueStr.equalsIgnoreCase("true") || valueStr.equalsIgnoreCase("false")) {
                            value = Boolean.parseBoolean(valueStr);
                        } else {
                            value = valueStr; // Keep as string if not number or boolean
                        }
                    }
                }
                // Assuming AITuple constructor can handle Object or you have specific ones
                // Example: new AITuple(category, tag, value);
                // Adjust based on your actual AITuple constructors.
                // If AITuple only takes String value, use: new AITuple(category, tag, valueStr);
                // Let's assume it takes String value based on the original generateTestInput
                tuples.add(new AITuple(category, tag, valueStr));

            } else {
                System.err.println("Warning: Malformed input pair skipped: '" + pair + "'");
            }
        }
        return tuples;
    }

    // Helper method to parse the content inside the Output: [...] line
    private static List<String> parseOutputLine(String content) {
        List<String> facts = new ArrayList<>();
        if (content == null || content.trim().isEmpty()) {
            return facts;
        }
        String[] parts = content.split("\\s*,\\s*"); // Split by comma
        for (String part : parts) {
            String[] factParts = part.split("\\s*:\\s*", 2); // Split by colon
            if (factParts.length == 2 && factParts[0].trim().equalsIgnoreCase("Fact")) {
                facts.add(factParts[1].trim()); // Add the fact tag (e.g., "$WAITING", "ROOM(1)")
            } else {
                System.err.println("Warning: Malformed output fact skipped: '" + part + "'");
            }
        }
        return facts;
    }

    // Helper method to compare two lists of output tags (using Sets as in the original)
    // Returns accuracy percentage.
    private static double compareOutputs(List<String> output1, List<String> output2, String description) {
        // Handle null lists gracefully
        Set<String> set1 = (output1 == null) ? new HashSet<>() : new HashSet<>(output1);
        Set<String> set2 = (output2 == null) ? new HashSet<>() : new HashSet<>(output2);

        // Find the intersection (common elements)
        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);

        // Find elements only in set1 and only in set2 for detailed reporting
        Set<String> onlyInSet1 = new HashSet<>(set1);
        onlyInSet1.removeAll(set2);

        Set<String> onlyInSet2 = new HashSet<>(set2);
        onlyInSet2.removeAll(set1);

        // Calculate the match percentage based on the maximum size (like the original logic)
        // Alternative: Jaccard Index = (double) intersection.size() / union.size() if union is calculated
        double accuracy = 0.0;
        int maxSetSize = Math.max(set1.size(), set2.size());

        if (maxSetSize > 0) {
            accuracy = ((double) intersection.size() / maxSetSize) * 100.0;
        } else if (set1.isEmpty() && set2.isEmpty()) {
            accuracy = 100.0; // Both empty means a perfect match
        }

        // Print the comparison details
        System.out.println("  Comparison: [" + description + "]");
        System.out.println("    Set 1 Size: " + set1.size() + ", Set 2 Size: " + set2.size() + ", Intersection: " + intersection.size());
        if (!onlyInSet1.isEmpty()) {
            System.out.println("    Only in Set 1: " + onlyInSet1);
        }
        if (!onlyInSet2.isEmpty()) {
            System.out.println("    Only in Set 2: " + onlyInSet2);
        }
        System.out.printf("    Accuracy (Intersection / Max Size): %.2f%%\n", accuracy);

        return accuracy;
    }

    // Helper method to calculate the average of a list of doubles
    private static double calculateAverage(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return 0.0;
        }
        double sum = 0;
        for (double val : values) {
            sum += val;
        }
        return sum / values.size();
    }

    private static void generateAccuracyLineChart(List<Double> accuracies, String title, String filename) throws IOException {
        XYChart chart = new XYChartBuilder().width(800).height(600).title(title).xAxisTitle("Test Case Number").yAxisTitle("Accuracy (%)").build();

        // Generate X-axis data (1, 2, 3, ..., number of test cases)
        List<Integer> xData = IntStream.rangeClosed(1, accuracies.size()).boxed().collect(Collectors.toList());

        chart.addSeries("Accuracy", xData, accuracies);
        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
        System.out.println("Saved line chart to " + filename);
    }

    private static void generateAccuracyBarChart(double nnAvg, double classAvg, double nnVsClassAvg, String filename) throws IOException {
        CategoryChart chart = new CategoryChartBuilder().width(800).height(600).title("Average Accuracy Comparison").xAxisTitle("Comparison").yAxisTitle("Accuracy (%)").build();

        List<String> categories = Arrays.asList("NN vs GT", "Class vs GT", "NN vs Class");
        List<Double> data = Arrays.asList(nnAvg, classAvg, nnVsClassAvg);

        chart.addSeries("Averages", categories, data);
        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
        System.out.println("Saved bar chart to " + filename);
    }

    private static void generateAccuracyHistogram(List<Double> accuracies, String title, String filename) throws IOException {
        CategoryChart chart = new CategoryChartBuilder().width(800).height(600).title(title).xAxisTitle("Accuracy (%)").yAxisTitle("Frequency").build();

        // --- Manually Calculate Histogram Data ---
        int numBins = 10; // Or adjust as needed
        double minVal = 0.0; // Assume accuracy is 0-100
        double maxVal = 100.0;

        if (accuracies.isEmpty() || maxVal <= minVal) {
             System.err.println("Warning: Cannot generate histogram for '" + title + "' due to no data or invalid range.");
             chart.addSeries("No Data", Arrays.asList("N/A"), Arrays.asList(0.0));
        } else {
            double binWidth = (maxVal - minVal) / numBins;
            if (binWidth <= 0) binWidth = 1; // Avoid division by zero or infinite loops if max=min

            List<String> binLabels = new ArrayList<>();
            List<Double> frequencies = new ArrayList<>();

            for (int i = 0; i < numBins; i++) {
                double binStart = minVal + i * binWidth;
                double binEnd = binStart + binWidth;
                binLabels.add(String.format("%.1f - %.1f", binStart, binEnd));

                final double currentBinStart = binStart;
                final double currentBinEnd = binEnd;
                final boolean isLastBin = (i == numBins - 1);

                long count = accuracies.stream()
                    .filter(v -> v >= currentBinStart && (v < currentBinEnd || (isLastBin && v <= currentBinEnd)))
                    .count();
                frequencies.add((double) count);
            }
             chart.addSeries("Frequency", binLabels, frequencies);
        }
        // --- End of Manual Calculation ---


        // --- Styling ---
        chart.getStyler().setXAxisLabelRotation(45);
        // Use the imported enum directly:
        // chart.getStyler().setXAxisLabelAlignment(TextAlignment.Right); // Changed this line
        chart.getStyler().setAxisTickLabelsFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 10)); // Smaller font

        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
        System.out.println("Saved histogram to " + filename);
    }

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
