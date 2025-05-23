package NeuralNetworks;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap; // For dummy means/stddevs
import java.util.Map;

public class CameraTrainer {
    private static final String TRAINING_DATA_FILE = "camera_train_log.txt";
    private static final int[] HIDDEN_LAYER_SIZES = {32, 16, 8}; // Example architecture
    private static final int EPOCHS = 1000;
    private static final int MINI_BATCH_SIZE = 10;
    private static final double LEARNING_RATE = 0.001;
    private static final String MODEL_OUTPUT_FILENAME = "trained_Camera_nn"+ Arrays.toString(HIDDEN_LAYER_SIZES)+ ".ser";

    public static void main(String[] args) throws IOException {
        System.out.println("--- Training CameraFreeSpacePredictor NN ---");

        CameraLogParser.CameraTrainingData trainingData = CameraLogParser.parse(TRAINING_DATA_FILE);
        if (trainingData == null || trainingData.inputs.isEmpty()) { /* error */ return; }

        // For Camera, inputs are distances. Calculate or define normalization stats.
        // Option 1: Simple scaling (0-1) is done in CameraObjectIdentifier.preprocessCameraInput
        // So, pass empty or dummy maps here if standardization is handled internally by the NN class.
        Map<String, Double> dummyMeans = new HashMap<>();
        Map<String, Double> dummyStdDevs = new HashMap<>();
        // Option 2: If you want NN_Scratch_Revamp_MultiLayer to do it,
        // you'd need to adapt calculateNormalizationStats for double[] inputs
        // and create "feature names" like "beam0", "beam1"...

        CameraObjectIdentifier CameraNN = new CameraObjectIdentifier(HIDDEN_LAYER_SIZES, dummyMeans, dummyStdDevs);

        // The train method in NN_Scratch_Revamp_MultiLayer needs ArrayList<double[]>
        ArrayList<double[]> processedInputs = new ArrayList<>();
        for(double[] rawInput : trainingData.inputs) {
            processedInputs.add(CameraNN.preprocessCameraInput(rawInput));
        }

        CameraNN.train(processedInputs, new ArrayList<>(trainingData.outputs), EPOCHS, MINI_BATCH_SIZE, LEARNING_RATE);
        CameraNN.save(MODEL_OUTPUT_FILENAME);
        System.out.println("Camera NN training complete. Model saved to " + MODEL_OUTPUT_FILENAME);
    }
}