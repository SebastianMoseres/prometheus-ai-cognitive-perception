package NeuralNetworks; // Or your chosen package

import org.knowm.xchart.*;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/*
import org.knowm.xchart.BitmapEncoder;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;
import org.knowm.xchart.CategoryChart;
import org.knowm.xchart.CategoryChartBuilder;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;

 */

public class TestCameraNN {

    // --- Configuration ---
    private static final String MODEL_TO_TEST = "trained_Camera_nn[32, 16, 8].ser"; // Your Camera model
    private static final String TEST_DATA_FILENAME = "camera_test_log.txt"; // Test log for camera
    private static final String RESULTS_OUTPUT_DIR = "test_results_camera";
    private static final String GRAPH_SUBDIR = "graphs";
    private static final String LOG_SUBDIR = "logs";

    // For confusion matrix and class labels
    private static final String[] CLASS_LABELS = {"Wall", "Obstacle", "Nurse", "CS", "BG/Other"};


    static class TestCase {
        double[] rawInput;      // Raw Camera features (9 elements)
        double[] expectedOutput; // Ground truth (one-hot 5 elements)

        TestCase(double[] i, double[] e) {
            rawInput = i;
            expectedOutput = e;
        }
    }

    public static void main(String[] args) throws IOException {
        System.out.println("--- Starting Camera NN Model Evaluation ---");
        System.out.println("Model: " + MODEL_TO_TEST);
        System.out.println("Test Data: " + TEST_DATA_FILENAME);

        Path logDirPath = Paths.get(RESULTS_OUTPUT_DIR, LOG_SUBDIR);
        Path graphDirPath = Paths.get(RESULTS_OUTPUT_DIR, GRAPH_SUBDIR);
        try {
            Files.createDirectories(logDirPath);
            Files.createDirectories(graphDirPath);
        } catch (IOException e) {
            System.err.println("ERROR: Could not create output dirs: " + e.getMessage());
            return;
        }

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String logFilename = Paths.get(logDirPath.toString(), "CameraNN_eval_log_" + timeStamp + ".txt").toString();

        try (PrintWriter logWriter = new PrintWriter(new FileWriter(logFilename, true))) {
            logWriter.println("--- Camera NN Evaluation ---");
            logWriter.println("Timestamp: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            logWriter.println("Model: " + MODEL_TO_TEST);
            logWriter.println("Test Data: " + TEST_DATA_FILENAME);

            // --- Load Camera NN Model ---
            CameraObjectIdentifier cameraNN;
            try {
                // Similar loading consideration as LidarNN
                cameraNN = (CameraObjectIdentifier) NN_Scratch_Revamp_MultiLayer.load(MODEL_TO_TEST);
                logWriter.println("Camera NN Model loaded successfully.");
            } catch (Exception e) {
                logWriter.println("ERROR loading Camera NN model: " + e.getMessage());
                e.printStackTrace(logWriter);
                System.err.println("Failed to load Camera NN model. Exiting.");
                return;
            }

            // --- Load Test Data ---
            CameraLogParser.CameraTrainingData testData = CameraLogParser.parse(TEST_DATA_FILENAME);
            if (testData == null || testData.inputs.isEmpty()) {
                logWriter.println("No Camera test data loaded.");
                System.err.println("No Camera test data loaded. Exiting.");
                return;
            }
            logWriter.println("Loaded " + testData.inputs.size() + " Camera test samples.");

            List<TestCase> testCases = new ArrayList<>();
            for (int i = 0; i < testData.inputs.size(); i++) {
                testCases.add(new TestCase(testData.inputs.get(i), testData.outputs.get(i)));
            }

            // --- Evaluation Metrics ---
            List<Double> perCaseAccuracy = new ArrayList<>(); // 100.0 if correct, 0.0 if incorrect
            long totalCorrectClassifications = 0;
            int[][] confusionMatrix = new int[CLASS_LABELS.length][CLASS_LABELS.length];


            // --- Loop Through Test Cases ---
            int testCaseNum = 0;
            for (TestCase tc : testCases) {
                testCaseNum++;
                logWriter.println("\n--- Test Case " + testCaseNum + " ---");
                logWriter.println("Raw Input: " + formatDoubleArray(tc.rawInput, 4));
                logWriter.println("Expected Output (GT One-Hot): " + Arrays.toString(tc.expectedOutput));

                // CameraObjectIdentifier's preprocess is often a pass-through if inputs are already prepared
                // double[] preprocessedInput = cameraNN.preprocessCameraInput(tc.rawInput);
                double[] nnProbOutput = cameraNN.predictObjectType(tc.rawInput);

                logWriter.println("NN Predicted Probabilities: " + formatDoubleArray(nnProbOutput, 4));

                int predictedClassIndex = getPredictedClassIndex(nnProbOutput);
                int trueClassIndex = getTrueClassIndex(tc.expectedOutput);

                logWriter.println("Predicted Class: " + CLASS_LABELS[predictedClassIndex] + " (Index: " + predictedClassIndex + ")");
                logWriter.println("True Class: " + CLASS_LABELS[trueClassIndex] + " (Index: " + trueClassIndex + ")");

                if (predictedClassIndex == trueClassIndex) {
                    totalCorrectClassifications++;
                    perCaseAccuracy.add(100.0);
                    logWriter.println("Result: CORRECT");
                } else {
                    perCaseAccuracy.add(0.0);
                    logWriter.println("Result: INCORRECT");
                }
                confusionMatrix[trueClassIndex][predictedClassIndex]++;

            } // End test case loop

            // --- Calculate and Log Overall Results ---
            double overallAccuracy = (testCases.isEmpty()) ? 0.0 :
                    (double) totalCorrectClassifications / testCases.size() * 100.0;

            logWriter.println("\n===== Camera NN Evaluation Summary =====");
            logWriter.printf("Overall Classification Accuracy: %.2f%% (%d/%d)\n",
                    overallAccuracy, totalCorrectClassifications, testCases.size());
            System.out.printf("Overall Camera Classification Accuracy: %.2f%%\n", overallAccuracy);

            logWriter.println("\nConfusion Matrix (Rows: True, Cols: Predicted):");
            logWriter.print("        ");
            for (String label : CLASS_LABELS) logWriter.printf("%-10s", label.substring(0, Math.min(label.length(),7))+".."); // Shorten
            logWriter.println();
            for (int i = 0; i < CLASS_LABELS.length; i++) {
                logWriter.printf("%-8s", CLASS_LABELS[i].substring(0, Math.min(CLASS_LABELS[i].length(),7))+"..");
                for (int j = 0; j < CLASS_LABELS.length; j++) {
                    logWriter.printf("%-10d", confusionMatrix[i][j]);
                }
                logWriter.println();
            }
            System.out.println("\nConfusion Matrix (Rows: True, Cols: Predicted):");
            System.out.print("        ");
            for (String label : CLASS_LABELS) System.out.printf("%-10s", label.substring(0, Math.min(label.length(),7))+".."); // Shorten
            System.out.println();
            for (int i = 0; i < CLASS_LABELS.length; i++) {
                System.out.printf("%-8s", CLASS_LABELS[i].substring(0, Math.min(CLASS_LABELS[i].length(),7))+"..");
                for (int j = 0; j < CLASS_LABELS.length; j++) {
                    System.out.printf("%-10d", confusionMatrix[i][j]);
                }
                System.out.println();
            }


            // --- Generate Graphs ---
            String graphOutputDir = graphDirPath.toString();
            try {
                generateAccuracyLineChart(perCaseAccuracy, "Camera NN - Per-Case Accuracy (100=Correct)",
                    Paths.get(graphOutputDir, "camera_case_accuracy_line_" + timeStamp + ".png").toString());
                generateAccuracyHistogram(perCaseAccuracy, "Camera NN - Distribution of Per-Case Accuracies", // Will be bimodal
                    Paths.get(graphOutputDir, "camera_case_accuracy_hist_" + timeStamp + ".png").toString());
                // Could add a bar chart for precision/recall per class from confusion matrix if needed

                logWriter.println("Graphs saved to " + graphOutputDir);
            } catch (Exception e) {
                logWriter.println("Error generating graphs: " + e.getMessage());
                e.printStackTrace(logWriter);
            }

            logWriter.println("--- Camera NN Evaluation Finished ---");
        }
        System.out.println("Evaluation complete. Log saved to: " + logFilename);
    }

    private static int getPredictedClassIndex(double[] probabilities) {
        int maxIndex = 0;
        for (int i = 1; i < probabilities.length; i++) {
            if (probabilities[i] > probabilities[maxIndex]) {
                maxIndex = i;
            }
        }
        return maxIndex;
    }

    private static int getTrueClassIndex(double[] oneHotVector) {
        for (int i = 0; i < oneHotVector.length; i++) {
            if (oneHotVector[i] == 1.0) { // GT is exactly 1.0
                return i;
            }
        }
        return -1; // Should not happen for valid one-hot GT
    }

    private static String formatDoubleArray(double[] array, int precision) {
        if (array == null) return "[]";
        String formatString = "%." + precision + "f";
        return Arrays.stream(array)
                .mapToObj(d -> String.format(Locale.US, formatString, d))
                .collect(Collectors.joining(", ", "[", "]"));
    }
    // Re-use or adapt graphing methods from TestNN_Revamp or TestLidarNN
     private static void generateAccuracyLineChart(List<Double> data, String title, String filename) throws IOException {
        if (data.isEmpty()) return;
        XYChart chart = new XYChartBuilder().width(800).height(600).title(title)
                .xAxisTitle("Test Case Number").yAxisTitle("Accuracy (%)").build();
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setYAxisMin(0.0).setYAxisMax(100.0);

        List<Integer> xData = IntStream.rangeClosed(1, data.size()).boxed().collect(Collectors.toList());
        chart.addSeries("Data", xData, data);
        BitmapEncoder.saveBitmap(chart, filename, BitmapEncoder.BitmapFormat.PNG);
    }

    private static void generateAccuracyHistogram(List<Double> accuracies, String title, String filename) throws IOException {
        if (accuracies.isEmpty()) return;
        // For camera, accuracies are 0 or 100. A histogram might not be as informative as for Lidar.
        // Instead, let's make a simple bar chart: Correct vs. Incorrect counts.
        long correctCount = accuracies.stream().filter(acc -> acc == 100.0).count();
        long incorrectCount = accuracies.size() - correctCount;

        CategoryChart chart = new CategoryChartBuilder().width(800).height(600).title(title)
                .xAxisTitle("Outcome").yAxisTitle("Frequency (Number of Test Cases)").build();
        
        chart.addSeries("Counts", Arrays.asList("Correct", "Incorrect"), Arrays.asList((double)correctCount, (double)incorrectCount));
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setAvailableSpaceFill(.35); // Bar width

        BitmapEncoder.saveBitmap(chart, filename, BitmapEncoder.BitmapFormat.PNG);
    }
}