package NeuralNetworks; // Or your chosen package

import org.knowm.xchart.*;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class TestLidarNN {

    // --- Configuration ---
    private static final String MODEL_TO_TEST = "trained_lidar_nn[32, 16, 8].ser"; // Or your specific Lidar model filename
    // Use the Lidar log file that contains UNSEEN test data
    private static final String TEST_DATA_FILENAME = "lidar_test_log.txt"; // Or whichever log is for testing
    private static final String RESULTS_OUTPUT_DIR = "test_results_lidar";
    private static final String GRAPH_SUBDIR = "graphs";
    private static final String LOG_SUBDIR = "logs";
    private static final double PREDICTION_THRESHOLD = 0.5; // Threshold to convert probability to binary prediction

    static class TestCase {
        double[] rawInput;      // Raw Lidar distances
        double[] expectedOutput; // Ground truth (0.0 or 1.0)

        TestCase(double[] i, double[] e) {
            rawInput = i;
            expectedOutput = e;
        }
    }

    public static void main(String[] args) throws IOException {
        System.out.println("--- Starting Lidar NN Model Evaluation ---");
        System.out.println("Model: " + MODEL_TO_TEST);
        System.out.println("Test Data: " + TEST_DATA_FILENAME);

        // --- Create Output Directories ---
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
        String logFilename = Paths.get(logDirPath.toString(), "LidarNN_eval_log_" + timeStamp + ".txt").toString();

        try (PrintWriter logWriter = new PrintWriter(new FileWriter(logFilename, true))) {
            logWriter.println("--- Lidar NN Evaluation ---");
            logWriter.println("Timestamp: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            logWriter.println("Model: " + MODEL_TO_TEST);
            logWriter.println("Test Data: " + TEST_DATA_FILENAME);

            // --- Load Lidar NN Model ---
            LidarFreeSpacePredictor lidarNN;
            try {
                // Assuming NN_Scratch_Revamp_MultiLayer.load can cast to LidarFreeSpacePredictor
                // If not, you might need a static load method in LidarFreeSpacePredictor itself
                // or load as NN_Scratch_Revamp_MultiLayer and then ensure it's used appropriately.
                // For simplicity, let's assume LidarFreeSpacePredictor has a load method or
                // that NN_Scratch_Revamp_MultiLayer.load() returns a compatible type that can be cast
                // if the saved object IS a LidarFreeSpacePredictor.
                // A safer way is: NN_Scratch_Revamp_MultiLayer loadedModel = NN_Scratch_Revamp_MultiLayer.load(MODEL_TO_TEST);
                //                     if (!(loadedModel instanceof LidarFreeSpacePredictor)) throw new ClassCastException(...);
                //                     lidarNN = (LidarFreeSpacePredictor) loadedModel;
                
                // Simplified:
                lidarNN = (LidarFreeSpacePredictor) NN_Scratch_Revamp_MultiLayer.load(MODEL_TO_TEST); // Adjust if Generic... is your base
                logWriter.println("Lidar NN Model loaded successfully.");
            } catch (Exception e) {
                logWriter.println("ERROR loading Lidar NN model: " + e.getMessage());
                e.printStackTrace(logWriter);
                System.err.println("Failed to load Lidar NN model. Exiting.");
                return;
            }

            // --- Load Test Data ---
            LidarLogParser.LidarTrainingData testData = LidarLogParser.parse(TEST_DATA_FILENAME);
            if (testData == null || testData.inputs.isEmpty()) {
                logWriter.println("No Lidar test data loaded.");
                System.err.println("No Lidar test data loaded. Exiting.");
                return;
            }
            logWriter.println("Loaded " + testData.inputs.size() + " Lidar test samples.");

            List<TestCase> testCases = new ArrayList<>();
            for (int i = 0; i < testData.inputs.size(); i++) {
                testCases.add(new TestCase(testData.inputs.get(i), testData.outputs.get(i)));
            }

            // --- Evaluation Metrics ---
            List<Double> perCaseSectorAccuracy = new ArrayList<>(); // Avg accuracy of sectors for that one case
            long totalCorrectSectorPredictions = 0;
            long totalSectorsEvaluated = 0;
            List<Double> msePerCase = new ArrayList<>();


            // --- Loop Through Test Cases ---
            int testCaseNum = 0;
            for (TestCase tc : testCases) {
                testCaseNum++;
                logWriter.println("\n--- Test Case " + testCaseNum + " ---");
                logWriter.println("Raw Input: " + Arrays.toString(tc.rawInput));
                logWriter.println("Expected Output (GT): " + Arrays.toString(tc.expectedOutput));

                double[] preprocessedInput = lidarNN.preprocessLidarInput(tc.rawInput);
                double[] nnProbOutput = lidarNN.predictFreeSpace(tc.rawInput); // or predictRaw if using preprocessedInput

                logWriter.println("NN Predicted Probabilities: " + formatDoubleArray(nnProbOutput, 4));

                int correctPredictionsThisCase = 0;
                double sumSquaredErrorThisCase = 0;

                for (int i = 0; i < LidarFreeSpacePredictor.LIDAR_NN_OUTPUT_SIZE; i++) {
                    boolean nnPredictedFree = nnProbOutput[i] > PREDICTION_THRESHOLD;
                    boolean gtIsFree = tc.expectedOutput[i] > PREDICTION_THRESHOLD; // GT is 0.0 or 1.0

                    if (nnPredictedFree == gtIsFree) {
                        correctPredictionsThisCase++;
                        totalCorrectSectorPredictions++;
                    }
                    double error = nnProbOutput[i] - tc.expectedOutput[i];
                    sumSquaredErrorThisCase += error * error;
                    totalSectorsEvaluated++;
                }
                double caseAccuracy = (double) correctPredictionsThisCase / LidarFreeSpacePredictor.LIDAR_NN_OUTPUT_SIZE * 100.0;
                perCaseSectorAccuracy.add(caseAccuracy);
                msePerCase.add(sumSquaredErrorThisCase / LidarFreeSpacePredictor.LIDAR_NN_OUTPUT_SIZE);

                logWriter.printf("Sectors Correct this Case: %d/%d (%.2f%%)\n",
                        correctPredictionsThisCase, LidarFreeSpacePredictor.LIDAR_NN_OUTPUT_SIZE, caseAccuracy);
                logWriter.printf("MSE this Case: %.4f\n", msePerCase.get(msePerCase.size()-1));

            } // End test case loop

            // --- Calculate and Log Overall Results ---
            double overallSectorAccuracy = (totalSectorsEvaluated > 0) ?
                    (double) totalCorrectSectorPredictions / totalSectorsEvaluated * 100.0 : 0.0;
            double averageCaseAccuracy = perCaseSectorAccuracy.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            double averageMSE = msePerCase.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

            logWriter.println("\n===== Lidar NN Evaluation Summary =====");
            logWriter.printf("Overall Sector Prediction Accuracy: %.2f%% (%d/%d)\n",
                    overallSectorAccuracy, totalCorrectSectorPredictions, totalSectorsEvaluated);
            logWriter.printf("Average Per-Case Accuracy: %.2f%%\n", averageCaseAccuracy);
            logWriter.printf("Average MSE: %.4f\n", averageMSE);
            System.out.printf("Overall Lidar Sector Prediction Accuracy: %.2f%%\n", overallSectorAccuracy);
            System.out.printf("Average Lidar Per-Case Accuracy: %.2f%%\n", averageCaseAccuracy);
            System.out.printf("Average Lidar MSE: %.4f\n", averageMSE);


            // --- Generate Graphs ---
            String graphOutputDir = graphDirPath.toString();
            try {
                generateAccuracyLineChart(perCaseSectorAccuracy, "Lidar NN - Per-Case Sector Accuracy",
                    Paths.get(graphOutputDir, "lidar_case_accuracy_line_" + timeStamp + ".png").toString());
                generateAccuracyHistogram(perCaseSectorAccuracy, "Lidar NN - Distribution of Per-Case Accuracies",
                    Paths.get(graphOutputDir, "lidar_case_accuracy_hist_" + timeStamp + ".png").toString());
                generateAccuracyLineChart(msePerCase, "Lidar NN - Per-Case MSE",
                    Paths.get(graphOutputDir, "lidar_case_mse_line_" + timeStamp + ".png").toString());

                logWriter.println("Graphs saved to " + graphOutputDir);
            } catch (Exception e) {
                logWriter.println("Error generating graphs: " + e.getMessage());
                e.printStackTrace(logWriter);
            }

            logWriter.println("--- Lidar NN Evaluation Finished ---");
        }
        System.out.println("Evaluation complete. Log saved to: " + logFilename);
    }

    private static String formatDoubleArray(double[] array, int precision) {
        if (array == null) return "[]";
        String formatString = "%." + precision + "f";
        return Arrays.stream(array)
                .mapToObj(d -> String.format(Locale.US, formatString, d))
                .collect(Collectors.joining(", ", "[", "]"));
    }

    // Re-use or adapt graphing methods from TestNN_Revamp or create new ones
    private static void generateAccuracyLineChart(List<Double> data, String title, String filename) throws IOException {
        if (data.isEmpty()) return;
        XYChart chart = new XYChartBuilder().width(800).height(600).title(title)
                .xAxisTitle("Test Case Number").yAxisTitle("Value").build();
        chart.getStyler().setLegendVisible(false);
        if (!title.toLowerCase().contains("mse")) { // Only set Y-axis for accuracy
             chart.getStyler().setYAxisMin(0.0).setYAxisMax(100.0);
        }

        List<Integer> xData = IntStream.rangeClosed(1, data.size()).boxed().collect(Collectors.toList());
        chart.addSeries("Data", xData, data);
        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
    }

    private static void generateAccuracyHistogram(List<Double> accuracies, String title, String filename) throws IOException {
        if (accuracies.isEmpty()) return;
        CategoryChart chart = new CategoryChartBuilder().width(800).height(600).title(title)
                .xAxisTitle("Accuracy Bins (%)").yAxisTitle("Frequency").build();
        int numBins = 10;
        double minVal = 0.0, maxVal = 100.0;
        double binWidth = (maxVal - minVal) / numBins;
        if (binWidth <= 0) return;

        List<String> binLabels = new ArrayList<>();
        List<Double> frequencies = new ArrayList<>();
        long[] counts = new long[numBins];

        for (double acc : accuracies) {
            int binIndex = (int) Math.floor((acc - minVal) / binWidth);
            if (acc >= maxVal) binIndex = numBins - 1;
            binIndex = Math.max(0, Math.min(numBins - 1, binIndex));
            counts[binIndex]++;
        }
        for (int i = 0; i < numBins; i++) {
            binLabels.add(String.format("%.0f-%.0f", minVal + i * binWidth, minVal + (i + 1) * binWidth));
            frequencies.add((double) counts[i]);
        }
        chart.addSeries("Frequency", binLabels, frequencies);
        chart.getStyler().setXAxisLabelRotation(45);
        chart.getStyler().setLegendVisible(false);
        BitmapEncoder.saveBitmap(chart, filename, BitmapFormat.PNG);
    }
}