package NeuralNetworks;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;

/**
 * NN_Trainer: Trains the NN_Scratch neural network.
 *
 * Responsibilities:
 * 1. Load and parse training data (Inputs and expected Fact outputs) from a log file.
 * 2. Calculate normalization statistics (mean, standard deviation) for numerical features
 *    from the *entire training dataset*.
 * 3. Prepare input and target arrays suitable for the NN_Scratch training method.
 * 4. Instantiate the NN_Scratch model with a specified architecture and the calculated normalization stats.
 * 5. Train the network using the prepared data and specified hyperparameters.
 * 6. Save the trained model (including weights, normalization stats, etc.) to a file.
 */
public class NN_Trainer_Revamp {

    // --- Configuration for Training ---
    // These can be changed to train different models or adjust the training process.
    private static final String TRAINING_DATA_FILE = "classification_log.txt"; // File with Input/Output pairs
    private static final int INPUT_LAYER_SIZE = 12; // Must match the number of features extracted by DataPreparer/preprocessInput
    private static final int OUTPUT_LAYER_SIZE = 43; // Must match the number of unique facts defined in NN_Scratch
    private static final int HIDDEN_LAYER_SIZE = 128; // *** CHANGE THIS to train different architectures *** (e.g., 32, 64, 128)
    private static final int[] HIDDEN_LAYER_SIZES = {128, 64, 32, 16}; // Two hidden layers
    private static final int EPOCHS = 2000;          // Number of training iterations over the dataset
    private static final int MINI_BATCH_SIZE = 10;   // Number of samples per weight update
    private static final double LEARNING_RATE = 0.001; // Learning rate for Adam (Adam is less sensitive, but 0.001 is a common starting point)
    // Filename for the saved model - incorporate architecture for clarity
    private static final String MODEL_OUTPUT_FILENAME = "trained_model_h" + Arrays.toString(HIDDEN_LAYER_SIZES).replaceAll("[\\[\\] ]", "") + ".ser";
    /**
     * Main method to execute the training process.
     */
    public static void main(String[] args) throws IOException {
        System.out.println("--- Starting Neural Network Training ---");
        System.out.println("Training data file: " + TRAINING_DATA_FILE);
        System.out.println("Network Architecture: Input=" + INPUT_LAYER_SIZE +
                           ", Hidden=" + HIDDEN_LAYER_SIZE + ", Output=" + OUTPUT_LAYER_SIZE);
        System.out.println("Training Epochs: " + EPOCHS);
        System.out.println("Mini-Batch Size: " + MINI_BATCH_SIZE);
        System.out.println("Adam Learning Rate: " + LEARNING_RATE);
        System.out.println("Output Model File: " + MODEL_OUTPUT_FILENAME);
        System.out.println("----------------------------------------");

        // --- 1. Load and Parse Training Data ---
        System.out.println("Loading and parsing training data...");
        LogParser.TrainingData trainingData = LogParser.parse(TRAINING_DATA_FILE);
        if (trainingData == null || trainingData.inputs.isEmpty()) {
            System.err.println("Failed to load or parse training data. Exiting.");
            return;
        }
        System.out.println("Loaded " + trainingData.inputs.size() + " training samples.");

        // --- 2. Calculate Normalization Statistics (Mean and Standard Deviation) ---
        // These stats are calculated *only* from the training data.
        System.out.println("Calculating normalization statistics from training data...");
        Map<String, Double> means = new HashMap<>();
        Map<String, Double> stdDevs = new HashMap<>();
        calculateNormalizationStats(trainingData.inputs, means, stdDevs);
        System.out.println("Normalization Stats Calculated:");
        System.out.println("  Means: " + means);
        System.out.println("  StdDevs: " + stdDevs);


        // --- 3. Instantiate the Neural Network ---
        // Pass the calculated stats and specified architecture to the constructor.
        System.out.println("Initializing Neural Network (NN_Scratch)...");
        // NN_Scratch_Revamp nn = new NN_Scratch_Revamp (HIDDEN_LAYER_SIZE, means, stdDevs);
        NN_Scratch_Revamp_MultiLayer nn = new NN_Scratch_Revamp_MultiLayer(HIDDEN_LAYER_SIZES, means, stdDevs);



        // --- 4. Prepare Inputs and Targets for Training ---
        // Note: Inputs are prepared numerically, but NN's internal preprocessInput will handle standardization.
        // Targets need to be converted to multi-hot encoded vectors.
        System.out.println("Preparing training inputs and targets...");
        // Use the DataPreparer to convert AITuple inputs into double[][]
        // IMPORTANT: Ensure DataPreparer.prepareInputs respects the same feature order
        //            as NN_Scratch.preprocessInput expects!
        double[][] inputs = DataPreparer.prepareInputs(trainingData.inputs);

        // Use DataPreparer to convert List<String> facts into multi-hot encoded double[][] targets
        double[][] targets = DataPreparer.prepareTargets(trainingData.outputs, nn.getFactToIndex());

        // Convert arrays to ArrayLists required by the NN_Scratch.train method
        ArrayList<double[]> inputList = new ArrayList<>(Arrays.asList(inputs));
        ArrayList<double[]> targetList = new ArrayList<>(Arrays.asList(targets));
        System.out.println("Input/Target preparation complete.");


        // --- 5. Train the Network ---
        System.out.println("Starting network training...");
        long startTime = System.currentTimeMillis();

        nn.train(inputList, targetList, EPOCHS, MINI_BATCH_SIZE, LEARNING_RATE);

        long endTime = System.currentTimeMillis();
        System.out.println("Training completed in " + (endTime - startTime) / 1000.0 + " seconds.");


        // --- 6. Save the Trained Model ---
        // The saved model includes weights, architecture info, normalization stats, and Adam state.
        System.out.println("Saving trained model...");
        try {
             nn.save(MODEL_OUTPUT_FILENAME);
             System.out.println("Model successfully saved to '" + MODEL_OUTPUT_FILENAME + "'");
        } catch (IOException e) {
             System.err.println("ERROR: Failed to save the trained model!");
             e.printStackTrace();
        }
         System.out.println("--- Training Process Finished ---");
    }

    /**
     * Calculates the mean and standard deviation for specified numerical features
     * from the raw training input data (List of ArrayList<AITuple>).
     * MODIFIED to correctly access values from AITuple based on its type.
     *
     * @param rawInputs The list of raw training inputs, where each element is an ArrayList of AITuples for one sample.
     * @param outMeans  Map to be populated with feature means.
     * @param outStdDevs Map to be populated with feature standard deviations.
     */
    private static void calculateNormalizationStats(List<ArrayList<BasicAI.AITuple>> rawInputs,
                                                   Map<String, Double> outMeans,
                                                   Map<String, Double> outStdDevs) {

        // Features to calculate stats for (must match NN_Scratch list)
        List<String> featuresToNormalize = Arrays.asList(
             "INFRARED", "BATTERY", "XCOORD", "YCOORD", "TOUCH", "CHARGESTATION", "ORIENTATION", "ROOM"
         );

        Map<String, List<Double>> featureValues = new HashMap<>();
        for (String feature : featuresToNormalize) {
            featureValues.put(feature, new ArrayList<>());
        }

        // --- Step 1: Extract all numeric values for each feature ---
        for (ArrayList<BasicAI.AITuple> sample : rawInputs) {
            for (BasicAI.AITuple tuple : sample) {
                // Only process features we intend to normalize
                if (featuresToNormalize.contains(tuple.tag)) {
                    double valueToAdd = Double.NaN; // Use NaN as a marker for non-numeric/failed parse
                    try {
                        switch (tuple.type) {
                            case 'i':
                                valueToAdd = (double) tuple.iValue;
                                break;
                            case 'f':
                                valueToAdd = (double) tuple.fValue;
                                break;
                            case 's': // Handle numeric values potentially stored as strings
                                valueToAdd = Double.parseDouble(tuple.sValue);
                                break;
                             // Ignore 'd' (double array) and 'x' (no value) for stats calculation
                             // case 'd':
                             // case 'x':
                             // default:
                             //     break; // Keep valueToAdd as NaN
                        }
                        // Only add valid numbers to the list
                        if (!Double.isNaN(valueToAdd)) {
                             featureValues.get(tuple.tag).add(valueToAdd);
                        } else {
                             // Optionally print warning only once per feature type?
                             // System.err.println("Warning: Could not extract numeric value during stats calculation for " + tuple.tag + " type " + tuple.type);
                        }
                    } catch (NumberFormatException e) {
                        System.err.println("Warning: Skipping non-numeric string value during stats calculation for " + tuple.tag + ": " + tuple.sValue);
                    } catch (Exception e) {
                        System.err.println("Error processing tuple during stats calc: " + tuple + " - " + e.getMessage());
                    }
                }
            }
        }

        // --- Step 2: Calculate Mean and Standard Deviation for each feature ---
        for (String feature : featuresToNormalize) {
            List<Double> values = featureValues.get(feature);
            // Check if we actually collected any valid values for this feature
            if (values == null || values.isEmpty()) {
                System.out.println(" -> Feature '" + feature + "' had no valid numeric values in training data. Using Mean=0, StdDev=1.");
                outMeans.put(feature, 0.0);
                outStdDevs.put(feature, 1.0); // Avoid division by zero later
                continue;
            }

            // Calculate Mean
            double sum = 0.0;
            for (double val : values) {
                sum += val;
            }
            double mean = sum / values.size();
            outMeans.put(feature, mean);

            // Calculate Standard Deviation
            double sumSquaredDiff = 0.0;
            for (double val : values) {
                sumSquaredDiff += Math.pow(val - mean, 2);
            }
            double variance = sumSquaredDiff / values.size(); // Population variance
            double stdDev = Math.sqrt(variance);

            // Handle cases where standard deviation is zero (feature is constant)
            if (stdDev < 1e-7) {
                System.out.println(" -> Feature '" + feature + "' has near-zero standard deviation. Setting StdDev to 1.0 for scaling.");
                outStdDevs.put(feature, 1.0);
            } else {
                outStdDevs.put(feature, stdDev);
            }
        }
    } // End of calculateNormalizationStats
}