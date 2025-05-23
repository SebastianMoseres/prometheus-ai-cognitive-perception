package NeuralNetworks;

import BasicAI.AITuple; // If think method needs to return AITuple
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap; // For example featureMeans/StdDevs

public class LidarFreeSpacePredictor extends NN_Scratch_Revamp_MultiLayer {
    private static final long serialVersionUID = 1L; // Different serial for different class

    // --- Define specific I/O sizes for THIS Lidar NN ---
    public static final int LIDAR_NN_INPUT_SIZE = 8;  // Assuming 8 Lidar beams from your sensor
    public static final int LIDAR_NN_OUTPUT_SIZE = 8; // Assuming 8 output probabilities (one per sector/beam)

    /**
     * Constructor for the LidarFreeSpacePredictor.
     * @param hiddenLayerSizes Array defining the sizes of the hidden layers.
     * @param featureMeans     Means for input feature standardization (for Lidar distances).
     * @param featureStdDevs   Standard deviations for input standardization.
     */
    public LidarFreeSpacePredictor(int[] hiddenLayerSizes, Map<String, Double> featureMeans, Map<String, Double> featureStdDevs) {
        // Call the superclass constructor.
        // NOTE: The superclass uses generic INPUT_SIZE and OUTPUT_SIZE constants for some internal array initializations
        // like indexToFact. This might be slightly awkward if LIDAR_NN_INPUT_SIZE != NN_Scratch_Revamp_MultiLayer.INPUT_SIZE.
        // For now, let's proceed. A cleaner way would be for the superclass to take input/output sizes as constructor args.
        // Or, we make sure that the superclass's INPUT_SIZE is treated as a MAX_FEATURES and OUTPUT_SIZE as MAX_OUTPUTS
        // and the actual layerSizes array passed to super dictates the true dimensions used.
        // The current super constructor uses its own constants INPUT_SIZE, OUTPUT_SIZE for indexToFact only.
        // The layerSizes array creation in super will correctly use LIDAR_NN_INPUT_SIZE as the first element if we pass it correctly.

        // We need to construct the full layerSizes array for the superclass: [input, h1, h2, ..., output]
        super(
            createFullLayerSizes(LIDAR_NN_INPUT_SIZE, hiddenLayerSizes, LIDAR_NN_OUTPUT_SIZE),
            featureMeans, // These means/stdDevs should be specific to Lidar beams
            featureStdDevs
        );
        System.out.println("LidarFreeSpacePredictor Initialized. Input: " + LIDAR_NN_INPUT_SIZE + ", Output: " + LIDAR_NN_OUTPUT_SIZE);
    }

    // Helper to construct the full layer array for the superclass constructor
    private static int[] createFullLayerSizes(int inputSize, int[] hiddenSizes, int outputSize) {
        int[] fullSizes = new int[hiddenSizes.length + 2];
        fullSizes[0] = inputSize;
        System.arraycopy(hiddenSizes, 0, fullSizes, 1, hiddenSizes.length);
        fullSizes[fullSizes.length - 1] = outputSize;
        return fullSizes;
    }

    /**
     * Preprocesses raw Lidar distance array for NN input.
     * Example: Normalization (e.g., divide by max Lidar range).
     * The superclass preprocessInput is designed for AITuples. We override it for double[].
     *
     * @param lidarDistances Raw distances from the Lidar sensor.
     * @return Processed feature vector for the NN.
     */
    public double[] preprocessLidarInput(double[] lidarDistances) {
        if (lidarDistances.length != LIDAR_NN_INPUT_SIZE) {
            throw new IllegalArgumentException("Lidar input array size mismatch. Expected " + LIDAR_NN_INPUT_SIZE + ", got " + lidarDistances.length);
        }
        double[] processedInput = new double[LIDAR_NN_INPUT_SIZE];
        double maxLidarRange = 50.0; // Should match the maxDistance in your lidarSensor

        // Simple normalization: scale to 0-1 range.
        // More advanced: use standardization if you calculate mean/stdDev for each beam.
        for (int i = 0; i < lidarDistances.length; i++) {
            processedInput[i] = lidarDistances[i] / maxLidarRange;
            // Clamp values to be safe, e.g., after noise
            processedInput[i] = Math.max(0.0, Math.min(1.0, processedInput[i]));
        }
        return processedInput;
    }

    /**
     * Takes raw Lidar distances, preprocesses them, and gets NN predictions.
     * @param lidarDistances Raw distances from the Lidar sensor.
     * @return Array of probabilities for each sector being free.
     */
    public double[] predictFreeSpace(double[] lidarDistances) {
        double[] processedInput = preprocessLidarInput(lidarDistances);
        return super.predictRaw(processedInput);
    }

    // You would override initializeMappings if this NN had specific output fact strings.
    // For probability outputs, it's not strictly necessary unless you want to name the output neurons.
    // The superclass's initializeMappings will run, but indexToFact might be for the wrong OUTPUT_SIZE.
}