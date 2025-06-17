package NeuralNetworks;

import BasicAI.AITuple;
import java.util.*;

public class DataPreparer {
    // This class is responsible for preparing the input and output data for the initial 
    // classification replacement neural network  

    // MODIFIED: Accept List<ArrayList<AITuple>> to match LogParser output
    public static double[][] prepareInputs(List<ArrayList<AITuple>> rawInputs) {
        // Use INPUT_SIZE from NN_Scratch_Revamp (assuming you renamed it)
        // If still using NN_Scratch, use that name.
        double[][] inputs = new double[rawInputs.size()][NN_Scratch_Revamp.INPUT_SIZE];

        for (int i = 0; i < rawInputs.size(); i++) {
            // Pass the ArrayList<AITuple> directly
            inputs[i] = preprocessSingleSample(rawInputs.get(i));
        }
        return inputs;
    }

    private static double[] preprocessSingleSample(ArrayList<AITuple> tuples) {
        Map<String, Double> values = new HashMap<>();

        // --- Corrected Value Extraction Logic ---
        for (AITuple tuple : tuples) {
            try {
                double numericValue = 0.0;
                 switch (tuple.type) {
                     case 'i': numericValue = (double) tuple.iValue; break;
                     case 'f': numericValue = (double) tuple.fValue; break;
                     case 's':
                         switch (tuple.tag) {
                             case "CAMERA": numericValue = NN_Scratch_Revamp.cameraEncoding.getOrDefault(tuple.sValue.toLowerCase(), 0.0); break; // Use correct class name
                             case "PLUGGED": case "TURNEDON": case "HOLDING_DELIVERY": numericValue = "true".equalsIgnoreCase(tuple.sValue) ? 1.0 : 0.0; break;
                             default: try { numericValue = Double.parseDouble(tuple.sValue); } catch (NumberFormatException e) { numericValue = 0.0;} break;
                         }
                         break;
                     // Ignore 'd', 'x' by default
                 }
                 values.put(tuple.tag, numericValue);
            } catch (Exception e) { values.put(tuple.tag, 0.0); } // Default on error
        }
        // --- End Corrected Value Extraction ---

        // --- Populate output array (NO SCALING HERE - handled by NN_Scratch) ---
        return new double[] {
            values.getOrDefault("INFRARED", 0.0),
            values.getOrDefault("BATTERY", 0.0),
            values.getOrDefault("XCOORD", 0.0),
            values.getOrDefault("YCOORD", 0.0),
            values.getOrDefault("CAMERA", 0.0),
            values.getOrDefault("PLUGGED", 0.0),
            values.getOrDefault("TURNEDON", 0.0),
            values.getOrDefault("HOLDING_DELIVERY", 0.0),
            values.getOrDefault("ORIENTATION", 0.0),
            values.getOrDefault("ROOM", 0.0),
            values.getOrDefault("TOUCH", 0.0),
            values.getOrDefault("CHARGESTATION", 0.0)
        };
    } // End preprocessSingleSample


    // MODIFIED: Use correct NN class name for OUTPUT_SIZE if you renamed it
    public static double[][] prepareTargets(List<List<String>> rawOutputs, Map<String, Integer> factToIndex) {
        double[][] targets = new double[rawOutputs.size()][NN_Scratch_Revamp.OUTPUT_SIZE]; // Check class name
        for (int i = 0; i < rawOutputs.size(); i++) {
             if (rawOutputs.get(i) == null) continue;
             for (String fact : rawOutputs.get(i)) {
                 Integer index = factToIndex.get(fact);
                 if (index != null) {
                     if (index >= 0 && index < NN_Scratch_Revamp.OUTPUT_SIZE) { // Check class name
                         targets[i][index] = 1.0;
                     } else { /* warning */ }
                 } else { /* warning */ }
             }
         }
        return targets;
    }
} // End DataPreparer