package NeuralNetworks;

import BasicAI.AITuple;
import NeuralNetworks.NN_Scratch;
import java.util.*;

/**
 * Feb 2025
 * Sebastian "Sebo" Moseres Maestre
 * The DataPreparer class is responsible for processing raw input and output
 * data, transforming them
 * into a format suitable for training a neural network.
 * 
 * It contains methods for preparing inputs and targets, where inputs are
 * transformed from raw AITuple
 * objects into a normalized format, and targets are transformed into a one-hot
 * encoded format.
 * 
 * Methods:
 * prepareInputs(List<List<AITuple>> rawInputs) - Prepares and normalizes the
 * input data for the neural network.
 * prepareTargets(List<List<String>> rawOutputs, Map<String, Integer>
 * factToIndex) - Prepares the target data
 * and encodes it as a one-hot vector based on a provided fact-to-index map.
 */
public class DataPreparer {

    public static double[][] prepareInputs(List<List<AITuple>> rawInputs) {
        /**
         * Prepares the input data for the neural network by normalizing the raw input
         * values.
         * 
         * This method processes a list of raw input data represented as AITuple
         * objects, normalizing specific
         * values based on predefined constants. The resulting data is returned as a 2D
         * array, where each row
         * corresponds to an input sample.
         * 
         * @param rawInputs A list of lists of AITuple objects representing the raw
         *                  input data.
         * @return A 2D array of doubles representing the normalized input data.
         */
        double[][] inputs = new double[rawInputs.size()][NN_Scratch.INPUT_SIZE];

        for (int i = 0; i < rawInputs.size(); i++) {
            inputs[i] = preprocess(rawInputs.get(i));
        }
        return inputs;
    }

    private static double[] preprocess(List<AITuple> tuples) {
        /**
         * Processes the list of AITuple objects for a single input, normalizing each
         * value.
         * 
         * This method iterates through the AITuple objects, checking their tag to
         * determine how to process
         * each value. Depending on the type of sensor or value, the corresponding value
         * is normalized or
         * encoded accordingly.
         * 
         * @param tuples A list of AITuple objects representing a single input's
         *               features.
         * @return A normalized array of doubles representing the processed input data.
         */
        Map<String, Double> values = new HashMap<>();

        for (AITuple tuple : tuples) {
            switch (tuple.tag) {
                case "INFRARED":
                case "BATTERY":
                case "XCOORD":
                case "YCOORD":
                    values.put(tuple.tag, (double) tuple.fValue);
                    break;
                case "CAMERA":
                    values.put(tuple.tag, NN_Scratch.cameraEncoding.getOrDefault(tuple.sValue, 0.0));
                    break;
                case "PLUGGED":
                case "TURNEDON":
                case "HOLDING_DELIVERY":
                    values.put(tuple.tag, Boolean.parseBoolean(tuple.sValue) ? 1.0 : 0.0);
                    break;
                case "ORIENTATION":
                case "ROOM":
                    values.put(tuple.tag, (double) tuple.iValue);
                    break;
                case "TOUCH":
                case "CHARGESTATION":
                    // Add new cases for TOUCH and CHARGESTATION, assuming their value is numeric
                    values.put(tuple.tag, (double) tuple.fValue);
                    break;
            }
        }

        return new double[] {
                values.getOrDefault("INFRARED", 0.0) / 100.0,
                values.getOrDefault("BATTERY", 0.0) / 100.0,
                values.getOrDefault("XCOORD", 0.0) / 200.0,
                values.getOrDefault("YCOORD", 0.0) / 200.0,
                values.getOrDefault("CAMERA", 0.0),
                values.getOrDefault("PLUGGED", 0.0),
                values.getOrDefault("TURNEDON", 0.0),
                values.getOrDefault("HOLDING_DELIVERY", 0.0),
                values.getOrDefault("ORIENTATION", 0.0) / 3.0,
                values.getOrDefault("ROOM", 0.0),
                values.getOrDefault("TOUCH", 0.0), // For TOUCH sensor value
                values.getOrDefault("CHARGESTATION", 0.0) // For CHARGESTATION sensor value
        };
    }

    public static double[][] prepareTargets(List<List<String>> rawOutputs, Map<String, Integer> factToIndex) {
        /**
         * Prepares the target data for the neural network by encoding the outputs as a
         * one-hot vector.
         * 
         * This method iterates through the raw output data (represented as a list of
         * facts), using the provided fact-to-index map to convert each fact into an index in the target vector.
         * The target vector is initialized
         * with zeros, and positions corresponding to facts are set to 1.0.
         * 
         * @param rawOutputs  A list of lists of strings representing the raw output
         *                    facts.
         * @param factToIndex A map that maps each fact (string) to a corresponding
         *                    index.
         * @return A 2D array of doubles representing the one-hot encoded target data.
         */
        double[][] targets = new double[rawOutputs.size()][NN_Scratch.OUTPUT_SIZE];

        for (int i = 0; i < rawOutputs.size(); i++) {
            for (String fact : rawOutputs.get(i)) {
                Integer index = factToIndex.get(fact);
                if (index != null) {
                    targets[i][index] = 1.0;
                }
            }
        }
        return targets;
    }
}
