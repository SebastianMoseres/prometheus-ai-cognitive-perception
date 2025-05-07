package NeuralNetworks;

import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.io.*;
import java.util.*;

/**
 * NN_Scratch_Revamp: Implements a customizable feedforward neural network from scratch.
 *
 * Key Features:
 * - Customizable Architecture: Supports variable single hidden layer size.
 * - Input Standardization: Normalizes numerical inputs using mean and standard deviation
 *   calculated from the training set (provided during construction).
 * - Adam Optimizer: Uses the Adam optimization algorithm for potentially faster and
 *   more stable training compared to basic SGD.
 * - Multi-Label Classification: Output layer uses Sigmoid activation, suitable for
 *   predicting the presence/absence of multiple independent facts.
 * - Persistence: Implements Serializable to save/load the trained model state,
 *   including architecture, weights, normalization stats, and optimizer state.
 *
 * NOTE: This version expects base fact names (e.g., "BATTERY", "ROOM") as output targets.
 *       Dynamic values should be handled by post-processing after prediction.
 */
public class NN_Scratch_Revamp implements AIProcedure, Serializable {
    // Serialization ID: Important for loading saved models
    private static final long serialVersionUID = 3L; // Incremented due to mapping changes

    // --- Configuration Constants ---
    public static final int INPUT_SIZE = 12;
    public static final int OUTPUT_SIZE = 43; // *** ENSURE this count matches the facts array below ***

    // --- Network Architecture ---
    // Store actual sizes determined during construction or from constants
    private final int inputSize; // Will be set to INPUT_SIZE
    private final int hiddenSize;
    private final int outputSize; // Will be set to OUTPUT_SIZE

    // --- Network Parameters (Keep private) ---
    private double[][] weightsInputHidden;
    private double[][] weightsHiddenOutput;
    private double[] biasHidden;
    private double[] biasOutput;

    // --- Input Standardization Parameters (Keep private) ---
    private final Map<String, Double> featureMeans;
    private final Map<String, Double> featureStdDevs;
    private static final List<String> NUMERICAL_FEATURES_TO_STANDARDIZE = Arrays.asList(
            "INFRARED", "BATTERY", "XCOORD", "YCOORD", "TOUCH", "CHARGESTATION", "ORIENTATION", "ROOM"
    );

    // --- Adam Optimizer Parameters (Keep private) ---
    private static final double ADAM_BETA1 = 0.9;
    private static final double ADAM_BETA2 = 0.999;
    private static final double ADAM_EPSILON = 1e-8;

    // --- Adam Optimizer State Variables (Keep private) ---
    private double[][] m_weightsInputHidden;
    private double[][] m_weightsHiddenOutput;
    private double[] m_biasHidden;
    private double[] m_biasOutput;
    private double[][] v_weightsInputHidden;
    private double[][] v_weightsHiddenOutput;
    private double[] v_biasHidden;
    private double[] v_biasOutput;

    // --- Input/Output Mappings ---
    public static final Map<String, Double> cameraEncoding = new HashMap<>();
    // Keep fact maps private, access via getter
    private final Map<String, Integer> factToIndex = new HashMap<>();
    private final String[] indexToFact;

    // Static initializer for cameraEncoding
    static {
        cameraEncoding.put("gray", 0.1);
        cameraEncoding.put("black", 0.5);
        cameraEncoding.put("red", 0.9);
        cameraEncoding.put("green", 0.7);
    }

    /**
     * Constructor
     * @param hiddenLayerSize The number of neurons in the hidden layer.
     * @param means A map containing the mean for each numerical feature.
     * @param stdDevs A map containing the standard deviation for each numerical feature.
     */
    public NN_Scratch_Revamp(int hiddenLayerSize, Map<String, Double> means, Map<String, Double> stdDevs) {
        // Use the public static final constants for input/output size
        this.inputSize = INPUT_SIZE;
        this.outputSize = OUTPUT_SIZE;
        this.hiddenSize = hiddenLayerSize;
        this.indexToFact = new String[this.outputSize]; // Use instance variable size

        this.featureMeans = new HashMap<>(means);
        this.featureStdDevs = new HashMap<>(stdDevs);
        System.out.println("NN Initialized with Input Size: " + this.inputSize +
                           ", Hidden Size: " + this.hiddenSize +
                           ", Output Size: " + this.outputSize);
        System.out.println("Using Means: " + this.featureMeans);
        System.out.println("Using StdDevs: " + this.featureStdDevs);

        initializeMappings(); // Sets up fact mapping
        initializeWeightsAndAdamState(); // Initializes weights, biases, and Adam state
    }

    /**
     * Initializes mappings for output facts. Uses base fact names.
     */
    private void initializeMappings() {
        // *** Using the final refined list - MAKE SURE THIS IS EXACTLY 43 ITEMS ***
         String[] facts_final_43 = {
            // Charge station relative position (9)
            "$AT(C)", "$!AT(C)", "$DETECT(C)", "$!DETECT(C)", "$DIR(C)", "$!DIR(C)",
            "$TO_LEFT(C)", "$TO_RIGHT(C)", "$BEHIND(C)",
            // Touching states (6)
            "$TOUCHING(OBSTACLE)", "$!TOUCHING(OBSTACLE)",
            "$TOUCHING(WALL)", "$!TOUCHING(WALL)", "$AT(N)", "$!AT(N)",
            // Detection presence (6)
             "$DETECT(OBSTACLE)", "$!DETECT(OBSTACLE)",
             "$DETECT(WALL)", "$!DETECT(WALL)",
             "$DETECT(N)", "$!DETECT(N)",
            // Base facts for dynamic distance/value (6)
             "$WALL",          // Base fact for wall distance
             "$OBSTACLE",      // Base fact for obstacle distance
             "$NURSE",         // Base fact for nurse distance/presence?
             "$CHARGESTATION", // Base fact for charge station distance
             "BATTERY",        // Base fact for battery numeric value
             "ROOM",           // Base fact for room numeric value
            // Direction (4)
            "DIR(EAST)", "DIR(NORTH)", "DIR(WEST)", "DIR(SOUTH)",
            // Battery State Thresholds (4)
            "$BATTERY(EMPTY)", "$!BATTERY(EMPTY)",
            "$BATTERY(FULL)", "$!BATTERY(FULL)",
            // Plugged State (2)
            "$PLUGGED", "$!PLUGGED",
             // Task-Related (2)
            "$HOLDING_DELIVERY", "$!HOLDING_DELIVERY",
             // Base Coord concepts (4) - NN predicts presence, post-proc adds coords
             "ROBOTCOORD", "OBSTACLECOORD", "NURSECOORD", "CHARGESTATIONCOORD",
             // Special State (1)
             "$WAITING"
             // TOTAL: 9 + 6 + 6 + 6 + 4 + 4 + 2 + 2 + 4 + 1 = 44 !! STILL WRONG COUNT
             // Let's try removing $DETECT(C) and $!DETECT(C) as they are covered by others?
             // No, let's remove the base coord concepts except ROBOTCOORD, assuming
             // those specific coords are generated by the original Classification logic if needed
             // and aren't primary prediction targets for the NN itself.

         };
         String[] facts_final_43_v2 = {
             // Charge station relative position (9)
             "$AT(C)", "$!AT(C)", "$DETECT(C)", "$!DETECT(C)", "$DIR(C)", "$!DIR(C)",
             "$TO_LEFT(C)", "$TO_RIGHT(C)", "$BEHIND(C)",
             // Touching states (6) -> 15
             "$TOUCHING(OBSTACLE)", "$!TOUCHING(OBSTACLE)",
             "$TOUCHING(WALL)", "$!TOUCHING(WALL)", "$AT(N)", "$!AT(N)",
             // Detection presence (6) -> 21
              "$DETECT(OBSTACLE)", "$!DETECT(OBSTACLE)",
              "$DETECT(WALL)", "$!DETECT(WALL)",
              "$DETECT(N)", "$!DETECT(N)",
             // Base facts for dynamic distance/value (6) -> 27
              "$WALL", "$OBSTACLE", "$NURSE", "$CHARGESTATION", "BATTERY", "ROOM",
             // Direction (4) -> 31
             "DIR(EAST)", "DIR(NORTH)", "DIR(WEST)", "DIR(SOUTH)",
             // Battery State Thresholds (4) -> 35
             "$BATTERY(EMPTY)", "$!BATTERY(EMPTY)", "$BATTERY(FULL)", "$!BATTERY(FULL)",
             // Plugged State (2) -> 37
             "$PLUGGED", "$!PLUGGED",
              // Task-Related (2) -> 39
             "$HOLDING_DELIVERY", "$!HOLDING_DELIVERY",
              // Base Coord concepts (1) -> 40
              "ROBOTCOORD", // Predict presence of ROBOTCOORD string, value added later
              // Special State (1) -> 41
              "$WAITING",
              // What else is missing from the original 43? Possibly generic concepts.
               "DELIVERY", // 42 - General task concept
               "OBSTACLE" // 43 - General concept, maybe redundant with $TOUCHING/$DETECT? Let's keep for now.

          };


        if (facts_final_43_v2.length != this.outputSize) { // Check against instance variable
             System.err.println("FATAL ERROR: Final facts list length (" + facts_final_43_v2.length
                                + ") does not match NN outputSize (" + this.outputSize + ").");
             throw new IllegalStateException("Fact list length mismatch."); // Halt on error
        }

        for (int i = 0; i < this.outputSize; i++) {
            factToIndex.put(facts_final_43_v2[i], i);
            indexToFact[i] = facts_final_43_v2[i];
        }
         System.out.println("Fact mappings initialized (" + factToIndex.size() + " facts).");
    }

    // private void initializeMappings() {
    //     // *** ENSURE THIS LIST IS USED AND HAS 43 BASE FACTS ***
    //      String[] facts_final_43_v2 = {
    //          // Charge station relative position (9)
    //          "$AT(C)", "$!AT(C)", "$DETECT(C)", "$!DETECT(C)", "$DIR(C)", "$!DIR(C)",
    //          "$TO_LEFT(C)", "$TO_RIGHT(C)", "$BEHIND(C)",
    //          // Touching states (6) -> 15
    //          "$TOUCHING(OBSTACLE)", "$!TOUCHING(OBSTACLE)",
    //          "$TOUCHING(WALL)", "$!TOUCHING(WALL)", "$AT(N)", "$!AT(N)",
    //          // Detection presence (6) -> 21
    //           "$DETECT(OBSTACLE)", "$!DETECT(OBSTACLE)",
    //           "$DETECT(WALL)", "$!DETECT(WALL)",
    //           "$DETECT(N)", "$!DETECT(N)",
    //          // Base facts for dynamic distance/value (6) -> 27
    //           "$WALL", "$OBSTACLE", "$NURSE", "$CHARGESTATION", "BATTERY", "ROOM",
    //          // Direction (4) -> 31
    //          "DIR(EAST)", "DIR(NORTH)", "DIR(WEST)", "DIR(SOUTH)",
    //          // Battery State Thresholds (4) -> 35
    //          "$BATTERY(EMPTY)", "$!BATTERY(EMPTY)", "$BATTERY(FULL)", "$!BATTERY(FULL)",
    //          // Plugged State (2) -> 37
    //          "$PLUGGED", "$!PLUGGED",
    //           // Task-Related (2) -> 39
    //          "$HOLDING_DELIVERY", "$!HOLDING_DELIVERY",
    //           // Base Coord concepts (1) -> 40
    //           "ROBOTCOORD",
    //           // Special State (1) -> 41
    //           "$WAITING",
    //           // General Concepts (2) -> 43
    //            "DELIVERY",
    //            "OBSTACLE"
    //       };

    //     if (facts_final_43_v2.length != this.outputSize) {
    //          System.err.println("FATAL ERROR: Final facts list length (" + facts_final_43_v2.length
    //                             + ") does not match NN outputSize (" + this.outputSize + ").");
    //          throw new IllegalStateException("Fact list length mismatch.");
    //     }

    //     for (int i = 0; i < this.outputSize; i++) {
    //         factToIndex.put(facts_final_43_v2[i], i);
    //         indexToFact[i] = facts_final_43_v2[i];
    //     }
    //      System.out.println("Fact mappings initialized (" + factToIndex.size() + " facts).");
    // }


    /** Getter for factToIndex map */
    public Map<String, Integer> getFactToIndex() {
        return Collections.unmodifiableMap(factToIndex);
    }


    /** Initializes weights and Adam state */
    private void initializeWeightsAndAdamState() {
        Random rand = new Random(42);

        // Use instance variables for sizes
        weightsInputHidden = new double[this.inputSize][this.hiddenSize];
        biasHidden = new double[this.hiddenSize];
        for (int i = 0; i < this.inputSize; i++) {
            for (int j = 0; j < this.hiddenSize; j++) {
                weightsInputHidden[i][j] = rand.nextGaussian() * Math.sqrt(2.0 / this.inputSize);
            }
        }
        weightsHiddenOutput = new double[this.hiddenSize][this.outputSize];
        biasOutput = new double[this.outputSize];
        for (int i = 0; i < this.hiddenSize; i++) {
            for (int j = 0; j < this.outputSize; j++) {
                 weightsHiddenOutput[i][j] = rand.nextGaussian() * Math.sqrt(2.0 / (this.hiddenSize + this.outputSize));
            }
        }

        // Initialize Adam State Variables
        m_weightsInputHidden = new double[this.inputSize][this.hiddenSize];
        m_weightsHiddenOutput = new double[this.hiddenSize][this.outputSize];
        m_biasHidden = new double[this.hiddenSize];
        m_biasOutput = new double[this.outputSize];
        v_weightsInputHidden = new double[this.inputSize][this.hiddenSize];
        v_weightsHiddenOutput = new double[this.hiddenSize][this.outputSize];
        v_biasHidden = new double[this.hiddenSize];
        v_biasOutput = new double[this.outputSize];

        System.out.println("Weights and Adam states initialized.");
    }


    // --- think method --- (Uses instance variables for sizes)
    @Override
    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData) {
        double[] input = preprocessInput(inputData); // Uses inputSize internally
        double[] hiddenActivations = new double[this.hiddenSize];
        double[] outputActivations = new double[this.outputSize];

        // Forward prop Input -> Hidden
        for (int h = 0; h < this.hiddenSize; h++) {
            double sum = biasHidden[h];
            for (int i = 0; i < this.inputSize; i++) {
                sum += input[i] * weightsInputHidden[i][h];
            }
            hiddenActivations[h] = relu(sum);
        }

        // Forward prop Hidden -> Output
        for (int o = 0; o < this.outputSize; o++) {
            double sum = biasOutput[o];
            for (int h = 0; h < this.hiddenSize; h++) {
                sum += hiddenActivations[h] * weightsHiddenOutput[h][o];
            }
            outputActivations[o] = sigmoid(sum);
        }
        // Return BASE predictions (AITuples with base fact tags)
        return postprocessOutput(outputActivations);
    }


    // --- preprocessInput method --- (Uses instance variable inputSize)
     private double[] preprocessInput(ArrayList<AITuple> inputData) {
         double[] processed = new double[this.inputSize];
         Map<String, Double> tempInputMap = new HashMap<>();

         // Corrected value extraction logic (using tuple.type)
         for (AITuple tuple : inputData) {
             try {
                 double numericValue = 0.0;
                  switch (tuple.type) {
                      case 'i': numericValue = (double) tuple.iValue; break;
                      case 'f': numericValue = (double) tuple.fValue; break;
                      case 's':
                          switch (tuple.tag) {
                              case "CAMERA": numericValue = NN_Scratch_Revamp.cameraEncoding.getOrDefault(tuple.sValue.toLowerCase(), 0.0); break;
                              case "PLUGGED": case "TURNEDON": case "HOLDING_DELIVERY": numericValue = "true".equalsIgnoreCase(tuple.sValue) ? 1.0 : 0.0; break;
                              default: try { numericValue = Double.parseDouble(tuple.sValue); } catch (NumberFormatException e) { numericValue = 0.0;} break;
                          }
                          break;
                      // Ignore 'd', 'x'
                  }
                  tempInputMap.put(tuple.tag, numericValue);
             } catch (Exception e) { tempInputMap.put(tuple.tag, 0.0); }
         }

         // Standardization
         String[] featureOrder = {
              "INFRARED", "BATTERY", "XCOORD", "YCOORD", "CAMERA", "PLUGGED",
              "TURNEDON", "HOLDING_DELIVERY", "ORIENTATION", "ROOM", "TOUCH", "CHARGESTATION"
         };
         if (featureOrder.length != this.inputSize) { throw new IllegalStateException("Feature order length mismatch."); }

         for (int i = 0; i < this.inputSize; i++) {
             String featureName = featureOrder[i];
             double value = tempInputMap.getOrDefault(featureName, 0.0);
             if (NUMERICAL_FEATURES_TO_STANDARDIZE.contains(featureName)) {
                  double mean = featureMeans.getOrDefault(featureName, 0.0);
                  double stdDev = featureStdDevs.getOrDefault(featureName, 1.0);
                 if (stdDev > 1e-7) { processed[i] = (value - mean) / stdDev; }
                 else { processed[i] = 0.0; } // Standardized value is 0 if std dev is 0
              } else { processed[i] = value; }
          }
         return processed;
     } // End preprocessInput


    // --- postprocessOutput method --- (Returns BASE predictions)
    private ArrayList<AITuple> postprocessOutput(double[] outputProbabilities) {
        ArrayList<AITuple> result = new ArrayList<>();
        double threshold = 0.5;
        for (int i = 0; i < this.outputSize; i++) { // Use instance variable
            if (outputProbabilities[i] > threshold) {
                String fact = indexToFact[i]; // Get BASE fact name (e.g., "BATTERY")
                if (fact != null) {
                    // Return AITuple with BASE fact name and confidence
                    result.add(new AITuple("Fact", fact, (float) outputProbabilities[i]));
                } else { System.err.println("Warning: No fact mapped for output index " + i); }
            }
        }
        return result; // List of AITuples with BASE fact names
    }

    // --- Activation Functions ---
    private double relu(double x) { return Math.max(0, x); }
    private double reluDerivative(double x) { return (x > 0) ? 1.0 : 0.0; }
    private double sigmoid(double x) {
         double clippedX = Math.max(-700, Math.min(700, x));
         return 1.0 / (1.0 + Math.exp(-clippedX));
     }
    // sigmoidDerivative removed as it's not strictly needed for BCE+Sigmoid backprop

    // --- train method --- (Uses instance variables for sizes)
     public void train(ArrayList<double[]> inputs, ArrayList<double[]> targets, int epochs, int miniBatchSize, double learningRate) {
        int n = inputs.size();
        Random shuffleRand = new Random(System.currentTimeMillis());
        int adamTimestep = 0;

        for (int epoch = 0; epoch < epochs; epoch++) {
            // --- Shuffle Data ---
            ArrayList<Integer> indices = new ArrayList<>(); for(int i=0; i<n; i++) indices.add(i); Collections.shuffle(indices, shuffleRand);
            ArrayList<double[]> shuffledInputs = new ArrayList<>(n); ArrayList<double[]> shuffledTargets = new ArrayList<>(n);
            for(int index : indices) { shuffledInputs.add(inputs.get(index)); shuffledTargets.add(targets.get(index)); }

            double epochLoss = 0.0;
            for (int batchStart = 0; batchStart < n; batchStart += miniBatchSize) {
                int batchEnd = Math.min(batchStart + miniBatchSize, n);
                int currentBatchSize = batchEnd - batchStart;

                // Init Gradients
                double[][] gradWInputHidden = new double[this.inputSize][this.hiddenSize];
                double[][] gradWHiddenOutput = new double[this.hiddenSize][this.outputSize];
                double[] gradBiasHidden = new double[this.hiddenSize];
                double[] gradBiasOutput = new double[this.outputSize];

                for (int i = batchStart; i < batchEnd; i++) {
                    double[] input = shuffledInputs.get(i);
                    double[] target = shuffledTargets.get(i);

                    // --- Forward Pass ---
                    double[] hiddenPreActivation = new double[this.hiddenSize];
                    double[] hiddenActivation = new double[this.hiddenSize];
                    double[] outputPreActivation = new double[this.outputSize];
                    double[] outputActivation = new double[this.outputSize];
                    // Input -> Hidden
                    for (int h = 0; h < this.hiddenSize; h++) {
                        double sum = biasHidden[h];
                        for (int j = 0; j < this.inputSize; j++) { sum += input[j] * weightsInputHidden[j][h]; }
                        hiddenPreActivation[h] = sum; hiddenActivation[h] = relu(sum);
                    }
                    // Hidden -> Output
                    for (int o = 0; o < this.outputSize; o++) {
                        double sum = biasOutput[o];
                        for (int h = 0; h < this.hiddenSize; h++) { sum += hiddenActivation[h] * weightsHiddenOutput[h][o]; }
                        outputPreActivation[o] = sum; outputActivation[o] = sigmoid(sum);
                    }

                    // --- Loss ---
                    double sampleLoss = 0.0; double epsilon = 1e-9;
                    for (int o = 0; o < this.outputSize; o++) {
                        double y_hat = Math.max(epsilon, Math.min(1.0 - epsilon, outputActivation[o]));
                        double y = target[o]; sampleLoss -= (y * Math.log(y_hat) + (1.0 - y) * Math.log(1.0 - y_hat));
                    }
                    epochLoss += sampleLoss / this.outputSize;

                    // --- Backward Pass ---
                    double[] outputDelta = new double[this.outputSize];
                    for (int o = 0; o < this.outputSize; o++) { outputDelta[o] = outputActivation[o] - target[o]; }
                    double[] hiddenDelta = new double[this.hiddenSize];
                    for (int h = 0; h < this.hiddenSize; h++) {
                        double errorSumWeighted = 0.0;
                        for (int o = 0; o < this.outputSize; o++) { errorSumWeighted += outputDelta[o] * weightsHiddenOutput[h][o]; }
                        hiddenDelta[h] = errorSumWeighted * reluDerivative(hiddenPreActivation[h]);
                    }

                    // --- Accumulate Gradients ---
                    for (int h = 0; h < this.hiddenSize; h++) { for (int o = 0; o < this.outputSize; o++) { gradWHiddenOutput[h][o] += outputDelta[o] * hiddenActivation[h]; } }
                    for (int o = 0; o < this.outputSize; o++) { gradBiasOutput[o] += outputDelta[o]; }
                    for (int j = 0; j < this.inputSize; j++) { for (int h = 0; h < this.hiddenSize; h++) { gradWInputHidden[j][h] += hiddenDelta[h] * input[j]; } }
                    for (int h = 0; h < this.hiddenSize; h++) { gradBiasHidden[h] += hiddenDelta[h]; }

                } // End batch sample loop

                // --- Adam Update ---
                adamTimestep++;
                double beta1_t = Math.pow(ADAM_BETA1, adamTimestep);
                double beta2_t = Math.pow(ADAM_BETA2, adamTimestep);
                // Apply bias correction to learning rate
                double corrected_lr = learningRate * Math.sqrt(1.0 - beta2_t) / (1.0 - beta1_t);

                 // Update Hidden -> Output weights and biases
                 for (int h = 0; h < this.hiddenSize; h++) { for (int o = 0; o < this.outputSize; o++) { double grad = gradWHiddenOutput[h][o] / currentBatchSize; m_weightsHiddenOutput[h][o] = ADAM_BETA1 * m_weightsHiddenOutput[h][o] + (1.0 - ADAM_BETA1) * grad; v_weightsHiddenOutput[h][o] = ADAM_BETA2 * v_weightsHiddenOutput[h][o] + (1.0 - ADAM_BETA2) * (grad * grad); weightsHiddenOutput[h][o] -= corrected_lr * m_weightsHiddenOutput[h][o] / (Math.sqrt(v_weightsHiddenOutput[h][o]) + ADAM_EPSILON); } }
                 for (int o = 0; o < this.outputSize; o++) { double grad = gradBiasOutput[o] / currentBatchSize; m_biasOutput[o] = ADAM_BETA1 * m_biasOutput[o] + (1.0 - ADAM_BETA1) * grad; v_biasOutput[o] = ADAM_BETA2 * v_biasOutput[o] + (1.0 - ADAM_BETA2) * (grad * grad); biasOutput[o] -= corrected_lr * m_biasOutput[o] / (Math.sqrt(v_biasOutput[o]) + ADAM_EPSILON); }
                 // Update Input -> Hidden weights and biases
                 for (int j = 0; j < this.inputSize; j++) { for (int h = 0; h < this.hiddenSize; h++) { double grad = gradWInputHidden[j][h] / currentBatchSize; m_weightsInputHidden[j][h] = ADAM_BETA1 * m_weightsInputHidden[j][h] + (1.0 - ADAM_BETA1) * grad; v_weightsInputHidden[j][h] = ADAM_BETA2 * v_weightsInputHidden[j][h] + (1.0 - ADAM_BETA2) * (grad * grad); weightsInputHidden[j][h] -= corrected_lr * m_weightsInputHidden[j][h] / (Math.sqrt(v_weightsInputHidden[j][h]) + ADAM_EPSILON); } }
                 for (int h = 0; h < this.hiddenSize; h++) { double grad = gradBiasHidden[h] / currentBatchSize; m_biasHidden[h] = ADAM_BETA1 * m_biasHidden[h] + (1.0 - ADAM_BETA1) * grad; v_biasHidden[h] = ADAM_BETA2 * v_biasHidden[h] + (1.0 - ADAM_BETA2) * (grad * grad); biasHidden[h] -= corrected_lr * m_biasHidden[h] / (Math.sqrt(v_biasHidden[h]) + ADAM_EPSILON); }

            } // End mini-batch loop
            System.out.printf("Epoch %d/%d - Average Loss: %.6f\n", epoch + 1, epochs, epochLoss / n);
        } // End epoch loop
        System.out.println("Training finished.");
    } // End train method


    // --- save & load methods --- (Corrected class name)
    public void save(String filename) throws IOException {
        System.out.println("Saving model state to: " + filename);
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filename))) {
            out.writeObject(this);
        }
        System.out.println("Model saved successfully.");
    }

    public static NN_Scratch_Revamp load(String filename) throws IOException, ClassNotFoundException {
        System.out.println("Loading model state from: " + filename);
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(filename))) {
            NN_Scratch_Revamp loadedNN = (NN_Scratch_Revamp) in.readObject();
            System.out.println("Model loaded successfully.");
            System.out.println(" -> Loaded Architecture: Input=" + loadedNN.inputSize +
                               ", Hidden=" + loadedNN.hiddenSize + ", Output=" + loadedNN.outputSize);
             System.out.println(" -> Loaded Means: " + loadedNN.featureMeans.size() + " features");
             System.out.println(" -> Loaded StdDevs: " + loadedNN.featureStdDevs.size() + " features");
            return loadedNN;
        }
    }

    public int getHiddenSize() {
        return hiddenSize;
    }

    public Map<String, Double> getFeatureMeans() {
        return Collections.unmodifiableMap(featureMeans); // Return an unmodifiable map for safety
    }
    
    public Map<String, Double> getFeatureStdDevs() {
        return Collections.unmodifiableMap(featureStdDevs); // Return an unmodifiable map for safety
    }

} // End class NN_Scratch_Revamp