package NeuralNetworks;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.*; // Imports ArrayList, HashSet, List, Map, Random, Set, Collections, Date
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.awt.Font; // Needed for Font object
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// XChart Imports
import org.knowm.xchart.*;
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;
import org.knowm.xchart.style.Styler;
// import org.knowm.xchart.style.Styler.TextAlignment; // Explicit import

// Project-specific Imports
import BasicAI.AITuple;
import ObjectsAI.Classification;

/**
 * TestNN_Revamp: Evaluates trained Neural Network models against ground truth
 * and baseline.
 *
 * Incorporates post-processing to format NN outputs with dynamic values before
 * comparison.
 */
public class TestNN_Revamp {

    // --- Configuration ---
    // private static final List<String> MODELS_TO_TEST = Arrays.asList(
    //         "src/trained_model_h64,32.ser", "trained_model_h64.ser", "trained_model_h32.ser", "trained_model_h128.ser" // Or your actual models
    // );
    
    // private static final List<String> MODELS_TO_TEST = Arrays.asList(
    //         "trained_model_h64,32.ser", "trained_model_h128,64,32.ser", "trained_model_h64.ser", "trained_model_h32.ser", // Or your actual models
    // );
    private static final List<String> MODELS_TO_TEST = Arrays.asList(
        "trained_model_h128,64,32,16.ser"
    );
    
    // 'trained_model_h128,64,32,16.ser'
    private static final String TEST_DATA_FILENAME = "classification_log2.txt";
    private static final String RESULTS_OUTPUT_DIR = "test_results"; // Main results folder
    private static final String GRAPH_SUBDIR = "graphs"; // Subfolder for graphs
    private static final String LOG_SUBDIR = "logs"; // Subfolder for detailed logs
    // --- END: REPLACE CONFIGURATION CONSTANTS ---
    // ***********************************************************

    // --- TestCase Class ---
    static class TestCase {
        ArrayList<AITuple> input;
        List<String> expectedOutput;

        TestCase(ArrayList<AITuple> i, List<String> e) {
            input = i;
            expectedOutput = e;
        }
    }

    // --- main Method ---
    public static void main(String[] args) {
        System.out.println("--- Starting NN Model Evaluation (NN vs Ground Truth ONLY) ---");
        System.out.println("Test Data File: " + TEST_DATA_FILENAME);
        System.out.println("Models to Evaluate: " + MODELS_TO_TEST);
        System.out.println("Output Directory: " + RESULTS_OUTPUT_DIR);
        System.out.println("------------------------------------");

        // --- Create Output Directories ---
        Path logDirPath = Paths.get(RESULTS_OUTPUT_DIR, LOG_SUBDIR);
        Path graphDirPath = Paths.get(RESULTS_OUTPUT_DIR, GRAPH_SUBDIR);
        try {
            Files.createDirectories(logDirPath);
            Files.createDirectories(graphDirPath);
            System.out.println("Created/verified output directories.");
        } catch (IOException e) {
            System.err.println("ERROR: Could not create output directories: " + e.getMessage());
            e.printStackTrace();
            return;
        }

        // --- Setup Log File ---
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String logFilename = Paths.get(logDirPath.toString(), "NN_vs_GT_log_" + timeStamp + ".txt").toString();
        System.out.println("Detailed NN vs Ground Truth comparison log will be saved to: " + logFilename);

        try (PrintWriter logWriter = new PrintWriter(new FileWriter(logFilename, true))) {
            logWriter.println("--- Starting NN Model Evaluation (NN vs Ground Truth ONLY) ---");
            logWriter.println("Timestamp: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            logWriter.println("Test Data File: " + TEST_DATA_FILENAME);
            logWriter.println("Models Evaluated: " + MODELS_TO_TEST);
            logWriter.println("------------------------------------");

            // --- Load Test Data ---
            List<TestCase> testCases = loadTestCasesFromFile(TEST_DATA_FILENAME);
            if (testCases.isEmpty()) {
                System.err.println("No test cases loaded. Exiting.");
                logWriter.println("ERROR: No test cases loaded. Exiting.");
                return;
            }
            System.out.println("Loaded " + testCases.size() + " test cases.");
            logWriter.println("Loaded " + testCases.size() + " test cases.");

            // --- Results Storage ---
            Map<String, List<Double>> model_nnVsGtAccuracies = new HashMap<>();
            for (String modelFile : MODELS_TO_TEST) {
                model_nnVsGtAccuracies.put(modelFile, new ArrayList<>());
            }

            // --- Loop Through Each Model ---
            for (String modelFilename : MODELS_TO_TEST) {
                System.out.println("\n===== Evaluating Model: " + modelFilename + " =====");
                logWriter.println("\n===== Evaluating Model: " + modelFilename + " =====");
                // NN_Scratch_Revamp nn = null;
                NN_Scratch_Revamp_MultiLayer nn = null;

                try {
                    // nn = NN_Scratch_Revamp.load(modelFilename);
                    nn = NN_Scratch_Revamp_MultiLayer.load(modelFilename);

                    logWriter.println(" -> Model loaded successfully.");
                    // Assuming nn has these fields populated after loading
                    logWriter.println(" -> Architecture: Input=" + nn.INPUT_SIZE + ", Hidden=" + nn.getLayerSizes()
                            + ", Output=" + nn.OUTPUT_SIZE);
                    logWriter.println(" -> Loaded Means: " + nn.getFeatureMeans() + " features");
                    logWriter.println(" -> Loaded StdDevs: " + nn.getFeatureStdDevs() + " features");
                } catch (Exception e) {
                    String errorMsg = "ERROR: Failed to load model '" + modelFilename + "'. Skipping.";
                    System.err.println(errorMsg);
                    logWriter.println(errorMsg + " Details: " + e.getMessage());
                    e.printStackTrace(logWriter);
                    continue;
                }

                List<Double> current_nnVsGtAccuracies = model_nnVsGtAccuracies.get(modelFilename);

                // --- Loop Through Test Cases ---
                int testCaseNum = 0;
                for (TestCase testCase : testCases) {
                    testCaseNum++;
                    logWriter.println(
                            "\n--- Processing Test Case " + testCaseNum + " for model " + modelFilename + " ---");

                    // Log Input/GT once per test case
                    if (MODELS_TO_TEST.indexOf(modelFilename) == 0) {
                        logWriter.println("  --- Test Input ---");
                        testCase.input.forEach(t -> logWriter.println("    " + t.toString()));
                        logWriter.println(
                                "  --- Ground Truth Output (" + testCase.expectedOutput.size() + " facts) ---");
                        testCase.expectedOutput.forEach(f -> logWriter.println("    Fact: " + f));
                    }

                    // Run NN & Post-Process
                    System.out.print("."); // Console progress indicator
                    List<String> nnOutputTags = runNeuralNetworkAndPostProcess(nn, testCase.input, logWriter);

                    // Compare NN Output vs Ground Truth
                    logWriter.println("  --- Comparisons for Test Case " + testCaseNum + " ---");
                    double nnVsGtAccuracy = compareOutputs(nnOutputTags, testCase.expectedOutput,
                            "NN (Post-Processed) vs Ground Truth", logWriter);
                    current_nnVsGtAccuracies.add(nnVsGtAccuracy);

                } // End test case loop
                System.out.println();
                logWriter.println("===== Finished Evaluation for Model: " + modelFilename + " =====");
            } // End model loop

            // --- Calculate and Print/Log Averages ---
            System.out.println("\n==============================================");
            System.out.println("=== Overall Average Results (" + testCases.size() + " Test Cases) ===");
            System.out.println("==============================================");
            logWriter.println("\n==============================================");
            logWriter.println("=== Overall Average Results (" + testCases.size() + " Test Cases) ===");
            logWriter.println("==============================================");
            Map<String, Double> modelAverageAccuraciesNNvsGT = new HashMap<>();
            for (String modelFilename : MODELS_TO_TEST) {
                String summaryLine1 = "--- Model: " + modelFilename + " ---";
                System.out.println(summaryLine1);
                logWriter.println(summaryLine1);
                double avgNnVsGtAccuracy = calculateAverage(model_nnVsGtAccuracies.get(modelFilename));
                String summaryLineNN = String.format("  Average NN Accuracy (vs Ground Truth):           %.2f%%",
                        avgNnVsGtAccuracy);
                System.out.println(summaryLineNN);
                logWriter.println(summaryLineNN);
                modelAverageAccuraciesNNvsGT.put(modelFilename, avgNnVsGtAccuracy);
            }
            System.out.println("==============================================");
            logWriter.println("==============================================");

            // --- Generate Graphs ---
            System.out.println("\n--- Generating Graphs ---");
            logWriter.println("\n--- Generating Graphs ---");
            String graphOutputDir = Paths.get(RESULTS_OUTPUT_DIR, GRAPH_SUBDIR).toString();
            try {
                System.out.println("Saving graphs in: " + Paths.get(graphOutputDir).toAbsolutePath());
                logWriter.println("Saving graphs in: " + Paths.get(graphOutputDir).toAbsolutePath());
                // Generate graphs ONLY for NN vs GT results
                for (String modelFilename : MODELS_TO_TEST) {
                    String modelNameShort = modelFilename.replace(".ser", "");
                    List<Double> accuracies = model_nnVsGtAccuracies.get(modelFilename);
                    String lineChartFilename = Paths
                            .get(graphOutputDir, modelNameShort + "_NNvsGT_accuracy_line_" + timeStamp + ".png")
                            .toString();
                    generateAccuracyLineChart(accuracies, "'" + modelNameShort + "' NN vs GT Accuracy per Case",
                            lineChartFilename);
                    String nnHistFilename = Paths
                            .get(graphOutputDir, modelNameShort + "_NNvsGT_accuracy_hist_" + timeStamp + ".png")
                            .toString();
                    generateAccuracyHistogram(accuracies, "'" + modelNameShort + "' NN vs GT Accuracy Distribution",
                            nnHistFilename);
                }
                String comparisonBarChartFilename = Paths
                        .get(graphOutputDir, "model_comparison_NNvsGT_bar_" + timeStamp + ".png").toString();
                generateModelComparisonBarChart(modelAverageAccuraciesNNvsGT,
                        "Model Average Accuracy Comparison (NN vs GT)", comparisonBarChartFilename);

                System.out.println("Graphs saved successfully.");
                logWriter.println("Graphs saved successfully.");
            } catch (IOException e) {
                String errorMsg = "Error generating or saving graphs: " + e.getMessage();
                System.err.println(errorMsg);
                logWriter.println("ERROR: " + errorMsg);
                e.printStackTrace(logWriter);
            } catch (NoClassDefFoundError | ExceptionInInitializerError graphError) {
                String errorMsg = "ERROR: XChart library not found or could not initialize. Cannot generate graphs. Check Classpath.";
                System.err.println(errorMsg);
                logWriter.println(errorMsg);
                graphError.printStackTrace(logWriter);
            }

            System.out.println("--- Evaluation Process Finished ---");
            logWriter.println("--- Evaluation Process Finished ---");

        } catch (IOException e) {
            System.err.println("ERROR: Could not open or write to log file '" + logFilename + "': " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Runs NN inference AND post-processes results based on NN base fact predictions
     * and original input values. Logs details to PrintWriter.
     */
    private static List<String> runNeuralNetworkAndPostProcess(NN_Scratch_Revamp_MultiLayer nn, ArrayList<AITuple> originalInput, PrintWriter logWriter) {
        List<AITuple> nnBasePredictionTuples = null;
        List<String> finalFactStrings = new ArrayList<>();
        logWriter.println("  --- Neural Network Base Output (Before Post-Processing) ---");

        Map<String, AITuple> inputLookup = new HashMap<>();
        for(AITuple t : originalInput) { inputLookup.putIfAbsent(t.tag, t); }
        // logWriter.println("    DEBUG: Input Lookup Map: " + inputLookup);

        try {
            nnBasePredictionTuples = nn.think(0, new ArrayList<>(originalInput));

            if (nnBasePredictionTuples != null) {
                 List<String> baseTags = nnBasePredictionTuples.stream().map(t -> t.tag).collect(Collectors.toList());
                 logWriter.println("    (NN predicted " + nnBasePredictionTuples.size() + " base facts): " + baseTags);
                 logWriter.println("    --- Starting Post-Processing ---");

                 for (AITuple predictedTuple : nnBasePredictionTuples) {
                     String baseFact = predictedTuple.tag;
                     String finalFact = baseFact; // Default to base fact

                     try {
                         switch (baseFact) {
                             case "BATTERY":
                                 AITuple batteryTuple = inputLookup.get("BATTERY");
                                 if (batteryTuple != null) {
                                     String valStr = "ERR";
                                     if(batteryTuple.type == 'i') valStr = String.valueOf(batteryTuple.iValue);
                                     else if(batteryTuple.type == 'f') valStr = String.format("%.0f", batteryTuple.fValue);
                                     else if(batteryTuple.type == 's') valStr = batteryTuple.sValue;
                                     try {
                                         finalFact = String.format("BATTERY(%d)", Integer.parseInt(valStr));
                                     } catch (NumberFormatException e) { finalFact = "BATTERY(" + valStr + ")"; }
                                 } else { logWriter.println("    WARN: NN predicted BATTERY, but no BATTERY input found."); }
                                 break;

                             case "ROOM":
                                 AITuple roomTuple = inputLookup.get("ROOM");
                                 if (roomTuple != null && roomTuple.type == 'i') {
                                     finalFact = String.format("ROOM(%d)", roomTuple.iValue);
                                 } else { logWriter.println("    WARN: NN predicted ROOM, but no integer ROOM input found."); }
                                 break;

                             case "$WALL":
                                 AITuple irWall = inputLookup.get("INFRARED");
                                 AITuple camWall = inputLookup.get("CAMERA");
                                 // Condition: Camera sees black AND IR distance is valid/relevant
                                 if (camWall != null && "black".equalsIgnoreCase(camWall.sValue) && irWall != null && irWall.type == 'i' && irWall.iValue > 0 && irWall.iValue <= 100) {
                                      finalFact = String.format("$WALL(%d)", irWall.iValue);
                                 } else {
                                      // Keep base fact $WALL if conditions not met but NN predicted it
                                      logWriter.println("    INFO: NN predicted $WALL, but conditions for dynamic value (Camera:black + IR distance) not met. Keeping base fact.");
                                      // finalFact remains baseFact ($WALL)
                                 }
                                 break;

                             case "$OBSTACLE":
                                 AITuple irObs = inputLookup.get("INFRARED");
                                 AITuple camObs = inputLookup.get("CAMERA");
                                 // Condition: Camera sees red AND IR distance is valid/relevant
                                 if (camObs != null && "red".equalsIgnoreCase(camObs.sValue) && irObs != null && irObs.type == 'i' && irObs.iValue > 0 && irObs.iValue <= 100) {
                                     finalFact = String.format("$OBSTACLE(%d)", irObs.iValue);
                                 } else {
                                     logWriter.println("    INFO: NN predicted $OBSTACLE, but conditions for dynamic value (Camera:red + IR distance) not met. Keeping base fact.");
                                     // finalFact remains baseFact ($OBSTACLE)
                                 }
                                 break;

                             case "$NURSE":
                                  AITuple irNurse = inputLookup.get("INFRARED");
                                  AITuple camNurse = inputLookup.get("CAMERA");
                                  // Condition: Camera sees green AND IR distance is valid/relevant
                                  if (camNurse != null && "green".equalsIgnoreCase(camNurse.sValue) && irNurse != null && irNurse.type == 'i' && irNurse.iValue > 0 && irNurse.iValue <= 100) {
                                      finalFact = String.format("$NURSE(%d)", irNurse.iValue);
                                  } else {
                                      logWriter.println("    INFO: NN predicted $NURSE, but conditions for dynamic value (Camera:green + IR distance) not met. Keeping base fact $NURSE.");
                                      // finalFact remains baseFact ($NURSE)
                                  }
                                  break;

                             case "$CHARGESTATION":
                                 // This base fact likely maps to $AT(C), $DETECT(C), etc. based on sensor:CHARGESTATION value
                                 // Or, if it maps to $CHARGESTATION(value), it should use Camera:yellow + IR distance
                                 AITuple irCS = inputLookup.get("INFRARED");
                                 AITuple camCS = inputLookup.get("CAMERA");
                                 if (camCS != null && "yellow".equalsIgnoreCase(camCS.sValue) && irCS != null && irCS.type == 'i' && irCS.iValue > 0 && irCS.iValue <= 100) {
                                      finalFact = String.format("$CHARGESTATION(%d)", irCS.iValue);
                                      logWriter.println("    INFO: NN predicted $CHARGESTATION, conditions met, creating dynamic fact: " + finalFact);
                                 } else {
                                     logWriter.println("    INFO: NN predicted $CHARGESTATION, conditions for dynamic value not met. Keeping base fact.");
                                     // finalFact remains baseFact ($CHARGESTATION)
                                 }
                                 break;

                             case "ROBOTCOORD":
                                 AITuple xTupleR = inputLookup.get("XCOORD"); AITuple yTupleR = inputLookup.get("YCOORD");
                                 if (xTupleR != null && yTupleR != null && xTupleR.type == 'i' && yTupleR.type == 'i') {
                                     finalFact = String.format("ROBOTCOORD(%d,%d)", xTupleR.iValue, yTupleR.iValue);
                                 } else { logWriter.println("    WARN: NN predicted ROBOTCOORD, but missing/non-integer XCOORD or YCOORD input. Keeping base fact."); }
                                 break;

                             case "OBSTACLECOORD": // Calculation needed!
                             case "NURSECOORD":    // Calculation needed!
                             case "CHARGESTATIONCOORD": // Calculation needed!
                                 logWriter.println("    INFO: NN predicted base coord fact '" + baseFact + "'. Post-processing calculation not implemented. Keeping base fact.");
                                 finalFact = baseFact;
                                 break;

                             default: // Static fact - no change needed
                                 finalFact = baseFact;
                                 break;
                         }
                     } catch (Exception e) {
                         logWriter.println("    ERROR during post-processing dynamic fact '" + baseFact + "': " + e.getMessage());
                         e.printStackTrace(logWriter);
                         finalFact = baseFact; // Fallback
                     }
                     finalFactStrings.add(finalFact);
                 }
                 logWriter.println("    --- Finished Post-Processing ---");
                 logWriter.println("  --- Neural Network Final Output (After Post-Processing) ---");
                 logWriter.println("    (NN final output " + finalFactStrings.size() + " facts): " + finalFactStrings);

            } else { logWriter.println("    NN returned null base prediction output."); }
        } catch (Exception e) { logWriter.println("    ERROR during NN inference: " + e.getMessage()); e.printStackTrace(logWriter); }

        return finalFactStrings;
    }
    // --- END: REPLACE runNeuralNetworkAndPostProcess METHOD ---
    private static List<String> runClassification(ArrayList<AITuple> input, PrintWriter logWriter) {
        Classification classification = new Classification(input, false); // Ensure Classification's internal logging is
                                                                          // off
        ArrayList<AITuple> classificationResultTuples = null;
        List<String> classificationOutputTags = new ArrayList<>();
        logWriter.println("  --- Classification Method Output ---");
        try {
            classificationResultTuples = classification.functions(new ArrayList<>(input));
            if (classificationResultTuples != null) {
                classificationOutputTags = classificationResultTuples.stream().map(t -> t.tag)
                        .collect(Collectors.toList());
                logWriter.println("    (Classification generated " + classificationOutputTags.size() + " facts): "
                        + classificationOutputTags);
            } else {
                logWriter.println("    Classification returned null output.");
            }
        } catch (IOException e) {
            logWriter.println("    Error during classification: " + e.getMessage());
            e.printStackTrace(logWriter);
        } catch (Exception e) {
            logWriter.println("    Unexpected error during classification: " + e.getMessage());
            e.printStackTrace(logWriter);
        }
        return classificationOutputTags;
    }

    /**
     * Compares two lists of output tags, logs details to PrintWriter.
     * Includes filtering of ignored facts and detailed mismatch reporting.
     */
    private static double compareOutputs(List<String> output1, List<String> output2, String description,
            PrintWriter logWriter) {
        Set<String> factsToIgnore = new HashSet<>(Arrays.asList("$WAITING")); // Define facts to ignore
        List<String> filteredOutput1 = (output1 == null) ? new ArrayList<>()
                : output1.stream().filter(fact -> !factsToIgnore.contains(fact)).collect(Collectors.toList());
        List<String> filteredOutput2 = (output2 == null) ? new ArrayList<>()
                : output2.stream().filter(fact -> !factsToIgnore.contains(fact)).collect(Collectors.toList());
        Set<String> set1 = new HashSet<>(filteredOutput1);
        Set<String> set2 = new HashSet<>(filteredOutput2);
        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);
        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);
        Set<String> onlyInSet1 = new HashSet<>(set1);
        onlyInSet1.removeAll(set2);
        Set<String> onlyInSet2 = new HashSet<>(set2);
        onlyInSet2.removeAll(set1);
        double jaccardIndex = 0.0;
        if (!union.isEmpty()) {
            jaccardIndex = ((double) intersection.size() / union.size()) * 100.0;
        } else if (set1.isEmpty() && set2.isEmpty()) {
            jaccardIndex = 100.0;
        }

        // Log detailed comparison results
        logWriter.println("    Comparison Details: [" + description + "]");
        logWriter.println("      (Ignoring facts: " + factsToIgnore + ")");
        logWriter.println("      Set 1 (Filtered Size): " + set1.size() + " " + set1);
        logWriter.println("      Set 2 (Filtered Size): " + set2.size() + " " + set2);
        logWriter.println("      Intersection Size: " + intersection.size() + " " + intersection);
        logWriter.println("      Union Size: " + union.size());
        if (!onlyInSet1.isEmpty()) {
            logWriter.println("      Facts ONLY in Set 1 ('" + description.split(" vs ")[0] + "' not in '"
                    + description.split(" vs ")[1] + "'): " + onlyInSet1);
        } else {
            logWriter.println("      Facts ONLY in Set 1: None");
        }
        if (!onlyInSet2.isEmpty()) {
            logWriter.println("      Facts ONLY in Set 2 ('" + description.split(" vs ")[1] + "' not in '"
                    + description.split(" vs ")[0] + "'): " + onlyInSet2);
        } else {
            logWriter.println("      Facts ONLY in Set 2: None");
        }
        logWriter.printf("      Accuracy (Jaccard Index - Intersection / Union): %.2f%%\n", jaccardIndex);
        logWriter.println("    ------------------------------------");

        return jaccardIndex;
    }

    // --- File Loading Methods ---

    /** Loads test cases (Input/Output pairs) from the log file */
    private static List<TestCase> loadTestCasesFromFile(String filename) {
        List<TestCase> testCases = new ArrayList<>();
        Pattern inputPattern = Pattern.compile("^Input:\\s*\\[(.*)\\]$");
        Pattern outputPattern = Pattern.compile("^Output:\\s*\\[(.*)\\]$");

        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            ArrayList<AITuple> currentInput = null;
            List<String> currentExpectedOutput = null;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty())
                    continue;

                Matcher inputMatcher = inputPattern.matcher(line);
                Matcher outputMatcher = outputPattern.matcher(line);

                if (inputMatcher.matches()) {
                    if (currentInput != null) { // Found new input before output for previous
                        System.err.println(
                                "Warning: Found new 'Input:' line before matching 'Output:'. Discarding previous incomplete input.");
                    }
                    currentInput = parseInputLine(inputMatcher.group(1));
                    currentExpectedOutput = null; // Reset for the new input
                } else if (outputMatcher.matches()) {
                    if (currentInput != null) {
                        currentExpectedOutput = parseOutputLine(outputMatcher.group(1));
                        testCases.add(new TestCase(currentInput, currentExpectedOutput));
                        currentInput = null; // Reset for next pair
                        currentExpectedOutput = null;
                    } else {
                        System.err.println("Warning: Found 'Output:' line without preceding 'Input:'. Skipping.");
                    }
                }
            }
            if (currentInput != null) { // File ended after an Input line
                System.err.println(
                        "Warning: File ended after an 'Input:' line without a matching 'Output:'. Discarding last input.");
            }
        } catch (IOException e) {
            System.err.println("Error reading test data file '" + filename + "': " + e.getMessage());
            e.printStackTrace(); // Make sure errors here are visible
        }
        return testCases;
    }

    /** Parses a single line of Input data string into AITuples */
    private static ArrayList<AITuple> parseInputLine(String content) {
        ArrayList<AITuple> tuples = new ArrayList<>();
        if (content == null || content.trim().isEmpty())
            return tuples;

        String[] pairs = content.split("\\s*,\\s*");
        for (String pair : pairs) {
            String[] parts = pair.split("\\s*:\\s*", 3);
            if (parts.length == 3) {
                String category = parts[0].trim();
                String tag = parts[1].trim();
                String valueStr = parts[2].trim();
                // Pass value as String, AITuple constructor should handle parsing if needed,
                // or NN_Scratch_Revamp handles parsing during preprocessing. Keep it simple
                // here.
                tuples.add(new AITuple(category, tag, valueStr));
            } else {
                System.err.println("Warning: Malformed input pair skipped during parsing: '" + pair + "'");
            }
        }
        return tuples;
    }

    /**
     * Parses the Output: [...] line using regex to handle facts containing commas.
     * Correctly extracts facts like "TAG(Val1,Val2)".
     * Includes enhanced debugging output.
     */
    private static List<String> parseOutputLine(String content) {
        List<String> facts = new ArrayList<>();
        // System.out.println("DEBUG: Parsing Output Line Content: '" + content + "'");
        // // Print the raw content

        if (content == null || content.trim().isEmpty()) {
            // System.out.println("DEBUG: Content is null or empty, returning empty list.");
            return facts;
        }

        // Regex: Find "Fact : " and capture everything until the next ", Fact :" or end
        // of string.
        // Using positive lookahead `(?=...)` to find the boundary without consuming it.
        Pattern factPattern = Pattern.compile("Fact\\s*:\\s*(.*?)(?=\\s*,\\s*Fact\\s*:|\\s*$)");
        Matcher matcher = factPattern.matcher(content);

        int findCount = 0;
        int lastEnd = 0;
        while (matcher.find()) {
            findCount++;
            // System.out.println("DEBUG: Match #" + findCount + " found.");
            try {
                // group(0) is the entire matched sequence including "Fact : " up to the
                // lookahead point
                // System.out.println("DEBUG: Full Match (group 0): '" + matcher.group(0) +
                // "'");

                // group(1) is the content captured by (.*?) - the actual fact data
                String factContent = matcher.group(1).trim();
                // System.out.println("DEBUG: Captured Content (group 1): '" + factContent +
                // "'");

                if (!factContent.isEmpty()) {
                    facts.add(factContent);
                    // System.out.println("DEBUG: Added Fact: '" + factContent + "'");
                } else {
                    // System.out.println("DEBUG: Captured content is empty, not adding.");
                }
                lastEnd = matcher.end(); // Update the end position of the last successful match
            } catch (Exception e) {
                // Catch potential exceptions during group access (though unlikely here)
                System.err.println("ERROR: Exception during regex match processing: " + e.getMessage());
                e.printStackTrace();
            }
        }

        System.out.println("DEBUG: Regex matcher loop finished. Total matches found: " + findCount);

        // --- Sanity Checks & Final Output ---

        // Check if the entire string was likely processed
        if (lastEnd < content.trim().length() && findCount > 0) {
            // If we found matches but didn't reach the end, print the remainder
            System.err.println("WARNING: Regex processed up to index " + lastEnd + ". Remaining unprocessed content: '"
                    + content.substring(lastEnd) + "'");
        } else if (lastEnd == 0 && !content.trim().isEmpty()) {
            System.err.println("WARNING: Regex found 0 matches and did not process any part of the non-empty content.");
        }

        // Count expected facts based on "Fact :" occurrences
        int expectedFactCount = 0;
        Pattern countPattern = Pattern.compile("Fact\\s*:");
        Matcher countMatcher = countPattern.matcher(content);
        while (countMatcher.find()) {
            expectedFactCount++;
        }

        System.out.println("DEBUG: Found " + facts.size() + " facts using regex.");
        System.out.println("DEBUG: Expected facts based on 'Fact :' count: " + expectedFactCount);
        System.out.println("DEBUG: Final extracted facts list: " + facts);

        if (facts.size() != expectedFactCount && expectedFactCount > 0) {
            System.err.println("WARNING: Mismatch between extracted facts (" + facts.size() + ") and expected count ("
                    + expectedFactCount + "). Review DEBUG logs above for line: '" + content + "'");
        } else if (facts.isEmpty() && expectedFactCount > 0) {
            System.err.println("WARNING: Expected " + expectedFactCount
                    + " facts but extracted 0. Review DEBUG logs above for line: '" + content + "'");
        }

        return facts;
    }

    // --- Comparison and Calculation Methods ---

    /**
     * MODIFIED: Compares two lists of output tags, logs details to PrintWriter.
     */

    /** Calculates the average of a list of doubles */
    private static double calculateAverage(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return 0.0;
        }
        // Simple average calculation
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
    }

    // --- Graph Generation Methods ---

    /** Generates a line chart showing accuracy over test cases */
    private static void generateAccuracyLineChart(List<Double> accuracies, String title, String filename)
            throws IOException {
        if (accuracies.isEmpty()) {
            System.out.println("Skipping line chart generation for '" + title + "' - no data.");
            return;
        }
        XYChart chart = new XYChartBuilder().width(800).height(600).title(title)
                .xAxisTitle("Test Case Number").yAxisTitle("Accuracy (%)").build();
        chart.getStyler().setYAxisMin(0.0).setYAxisMax(100.0); // Ensure Y-axis is 0-100%
        chart.getStyler().setLegendVisible(false); // Only one series

        List<Integer> xData = IntStream.rangeClosed(1, accuracies.size()).boxed().collect(Collectors.toList());
        chart.addSeries("Accuracy", xData, accuracies);

        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
        System.out.println("Saved line chart: " + filename);
    }

    /** Generates a bar chart comparing the average accuracy of different models */
    private static void generateModelComparisonBarChart(Map<String, Double> modelAverages, String title,
            String filename) throws IOException {
        if (modelAverages.isEmpty()) {
            System.out.println("Skipping model comparison bar chart - no model averages provided.");
            return;
        }
        CategoryChart chart = new CategoryChartBuilder().width(800).height(600).title(title)
                .xAxisTitle("Model").yAxisTitle("Average Accuracy (%)").build();
        chart.getStyler().setYAxisMin(0.0).setYAxisMax(100.0); // Ensure Y-axis is 0-100%
        chart.getStyler().setLegendVisible(false); // Only one series
        chart.getStyler().setXAxisLabelRotation(45); // Rotate model names if they get long

        // Extract model names (shortened) and average scores
        List<String> modelNames = new ArrayList<>();
        List<Double> averageScores = new ArrayList<>();
        // Sort by model name for consistent order (optional)
        List<String> sortedKeys = new ArrayList<>(modelAverages.keySet());
        Collections.sort(sortedKeys);

        for (String modelFile : sortedKeys) {
            modelNames.add(modelFile.replace(".ser", "").replace("trained_model_", "")); // Shorten name
            averageScores.add(modelAverages.get(modelFile));
        }

        chart.addSeries("Avg Accuracy (vs GT)", modelNames, averageScores);

        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
        System.out.println("Saved model comparison bar chart: " + filename);
    }

    /** Generates a histogram showing the distribution of accuracy scores */
    private static void generateAccuracyHistogram(List<Double> accuracies, String title, String filename)
            throws IOException {
        if (accuracies.isEmpty()) {
            System.out.println("Skipping histogram generation for '" + title + "' - no data.");
            return;
        }
        CategoryChart chart = new CategoryChartBuilder().width(800).height(600).title(title)
                .xAxisTitle("Accuracy Bins (%)").yAxisTitle("Frequency (Number of Test Cases)").build();

        // --- Manually Calculate Histogram Data ---
        int numBins = 10; // Number of bins for the histogram (e.g., 0-10, 10-20, ..., 90-100)
        double minVal = 0.0;
        double maxVal = 100.0; // Accuracy is typically 0-100%

        double binWidth = (maxVal - minVal) / numBins;
        if (binWidth <= 0) { // Safety check
            System.err.println("Warning: Invalid bin width for histogram '" + title + "'. Skipping.");
            return;
        }

        List<String> binLabels = new ArrayList<>();
        List<Double> frequencies = new ArrayList<>();
        long[] counts = new long[numBins]; // Array to hold counts for each bin

        // Calculate frequencies
        for (double acc : accuracies) {
            int binIndex = (int) Math.floor((acc - minVal) / binWidth);
            // Handle edge case where accuracy is exactly maxVal
            if (acc >= maxVal) {
                binIndex = numBins - 1;
            }
            // Clamp index just in case of floating point issues
            binIndex = Math.max(0, Math.min(numBins - 1, binIndex));
            counts[binIndex]++;
        }

        // Create labels and frequency list for the chart
        for (int i = 0; i < numBins; i++) {
            double binStart = minVal + i * binWidth;
            double binEnd = binStart + binWidth;
            binLabels.add(String.format("%.0f-%.0f", binStart, binEnd)); // Use integer format for % bins
            frequencies.add((double) counts[i]);
        }
        chart.addSeries("Frequency", binLabels, frequencies);
        // --- End of Manual Calculation ---

        // --- Styling ---
        chart.getStyler().setXAxisLabelRotation(45);
        // chart.getStyler().setXAxisLabelAlignment(Styler.TextAlignment.Right); // Use
        // imported enum
        chart.getStyler().setAxisTickLabelsFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 10));
        chart.getStyler().setLegendVisible(false); // Only one series

        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
        System.out.println("Saved histogram: " + filename);
    }

    // --- Unused helper method (can be removed if not needed) ---
    private static ArrayList<AITuple> generateTestInput() {
        /* ... implementation ... */ return new ArrayList<>();
    }

    // --- Unused helper method (can be removed if not needed) ---
    private static void compareOutputs(List<String> nnOutput, List<String> classificationOutput) {
        /* ... implementation ... */}

} // End of TestNN class