package NeuralNetworks;

import BasicAI.AITuple; // If think method needs to return AITuple
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap; // For example featureMeans/StdDevs

public class CameraObjectIdentifier extends NN_Scratch_Revamp_MultiLayer {
    private static final long serialVersionUID = 2L; // Different serial

    // --- Define specific I/O sizes for THIS Camera NN ---
    public static final int CAMERA_NN_INPUT_SIZE = 9;  // 3 RGB + 6 one-hot color label
    public static final int CAMERA_NN_OUTPUT_SIZE = 5; // IsWall, IsObstacle, IsNurse, IsCS, IsBG/Other

    public CameraObjectIdentifier(int[] hiddenLayerSizes, Map<String, Double> featureMeans, Map<String, Double> featureStdDevs) {
        super(
            createFullLayerSizes(CAMERA_NN_INPUT_SIZE, hiddenLayerSizes, CAMERA_NN_OUTPUT_SIZE),
            featureMeans, // Means/stdDevs for RGB values if standardized, one-hot labels usually aren't
            featureStdDevs
        );
        System.out.println("CameraObjectIdentifier Initialized. Input: " + CAMERA_NN_INPUT_SIZE + ", Output: " + CAMERA_NN_OUTPUT_SIZE);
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
     * Preprocesses the camera features (RGB + one-hot label).
     * RGB is already 0-1. One-hot is 0/1. So, might not need much preprocessing here.
     * @param cameraFeatures Raw camera features (9 elements).
     * @return Processed feature vector.
     */
    public double[] preprocessCameraInput(double[] cameraFeatures) {
        if (cameraFeatures.length != CAMERA_NN_INPUT_SIZE) {
            throw new IllegalArgumentException("Camera input array size mismatch. Expected " + CAMERA_NN_INPUT_SIZE + ", got " + cameraFeatures.length);
        }
        // For now, assume features are already appropriately scaled (RGB 0-1, one-hot 0/1)
        return cameraFeatures;
    }

    /**
     * Takes raw camera features, preprocesses, and gets NN predictions.
     * @param cameraFeatures Raw camera features.
     * @return Array of probabilities for each object type.
     */
    public double[] predictObjectType(double[] cameraFeatures) {
        double[] processedInput = preprocessCameraInput(cameraFeatures);
        return super.predictRaw(processedInput);
    }
}