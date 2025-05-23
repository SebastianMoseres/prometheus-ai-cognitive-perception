package NeuralNetworks;

import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.io.*;
import java.util.*;

/**
 * NN_Scratch_Revamp_MultiLayer: Implements a customizable MULTI-LAYER feedforward neural network.
 *
 * Key Features:
 * - Customizable Architecture: Supports variable number and sizes of hidden layers.
 * - Input Standardization: Normalizes numerical inputs using mean and standard deviation.
 * - Adam Optimizer: Uses Adam optimization.
 * - Multi-Label Classification: Output layer uses Sigmoid activation.
 * - Persistence: Implements Serializable.
 */
public class NN_Scratch_Revamp_MultiLayer implements AIProcedure, Serializable {
    // Increase version ID for structural changes
    private static final long serialVersionUID = 4L;

    // --- Configuration Constants ---
    public static final int INPUT_SIZE = 12;
    public static final int OUTPUT_SIZE = 43; // MUST match the length of facts_final_43_v2

    // --- Network Architecture (Now dynamic) ---
    private final int inputSize;
    private final int outputSize;
    private final int[] layerSizes; // Stores sizes: [inputSize, hidden1Size, hidden2Size, ..., outputSize]
    private final int numLayers; // Total number of layers including input and output

    // --- Network Parameters (Lists for multiple layers) ---
    private List<double[][]> weights; // weights.get(i) is weights from layer i to i+1
    private List<double[]> biases;    // biases.get(i) is bias for layer i+1

    // --- Input Standardization Parameters ---
    private final Map<String, Double> featureMeans;
    private final Map<String, Double> featureStdDevs;
    private static final List<String> NUMERICAL_FEATURES_TO_STANDARDIZE = Arrays.asList(
            "INFRARED", "BATTERY", "XCOORD", "YCOORD", "TOUCH", "CHARGESTATION", "ORIENTATION", "ROOM"
    );

    // --- Adam Optimizer Parameters ---
    private static final double ADAM_BETA1 = 0.9;
    private static final double ADAM_BETA2 = 0.999;
    private static final double ADAM_EPSILON = 1e-8;

    // --- Adam Optimizer State Variables (Lists) ---
    private List<double[][]> m_weights;
    private List<double[]> m_biases;
    private List<double[][]> v_weights;
    private List<double[]> v_biases;

    // --- Input/Output Mappings ---
    public static final Map<String, Double> cameraEncoding = new HashMap<>();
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
     * Constructor for Multi-Layer Network.
     * @param hiddenLayerSizes An array specifying the size of EACH hidden layer. E.g., [64, 32] for two hidden layers.
     * @param means            Mean values for input standardization.
     * @param stdDevs          Standard deviation values for input standardization.
     */
    public NN_Scratch_Revamp_MultiLayer(int[] fullLayerSizes, Map<String, Double> means, Map<String, Double> stdDevs) {
        if (fullLayerSizes == null || fullLayerSizes.length < 2) {
            throw new IllegalArgumentException("fullLayerSizes array must have at least input and output layers.");
        }
        this.layerSizes = Arrays.copyOf(fullLayerSizes, fullLayerSizes.length);

        this.inputSize = this.layerSizes[0];    // Derived from passed array
        this.outputSize = this.layerSizes[this.layerSizes.length-1];
        this.indexToFact = new String[this.outputSize];
        int[] hiddenLayerSizes = Arrays.copyOfRange(this.layerSizes, 1, this.layerSizes.length - 1); // Extract hidden layer sizes

        // Build the full layer size array: [input, hidden1, ..., hiddenN, output]
        
        this.numLayers = this.layerSizes.length; // + input + output
        this.layerSizes[0] = this.inputSize;
        for (int i = 0; i < hiddenLayerSizes.length; i++) {
            if (hiddenLayerSizes[i] <= 0) {
                 throw new IllegalArgumentException("Hidden layer sizes must be positive.");
            }
            this.layerSizes[i + 1] = hiddenLayerSizes[i];
        }
        this.layerSizes[this.numLayers - 1] = this.outputSize;

        // Defensive copies of maps
        this.featureMeans = (means != null) ? new HashMap<>(means) : new HashMap<>();
        this.featureStdDevs = (stdDevs != null) ? new HashMap<>(stdDevs) : new HashMap<>();

        System.out.println("NN Initialized with Layer Sizes: " + Arrays.toString(this.layerSizes));
        System.out.println("Using Means: " + this.featureMeans);
        System.out.println("Using StdDevs: " + this.featureStdDevs);

        if (this.outputSize == OUTPUT_SIZE) {
            System.out.println("Output size matches expected size: " + OUTPUT_SIZE);
            initializeMappings();
                }
        initializeWeightsAndAdamState();
    }

    /** Initializes mappings for output facts. */
    private void initializeMappings() {
         String[] facts_final_43_v2 = {
             "$AT(C)", "$!AT(C)", "$DETECT(C)", "$!DETECT(C)", "$DIR(C)", "$!DIR(C)",
             "$TO_LEFT(C)", "$TO_RIGHT(C)", "$BEHIND(C)",
             "$TOUCHING(OBSTACLE)", "$!TOUCHING(OBSTACLE)",
             "$TOUCHING(WALL)", "$!TOUCHING(WALL)", "$AT(N)", "$!AT(N)",
             "$DETECT(OBSTACLE)", "$!DETECT(OBSTACLE)",
             "$DETECT(WALL)", "$!DETECT(WALL)",
             "$DETECT(N)", "$!DETECT(N)",
             "$WALL", "$OBSTACLE", "$NURSE", "$CHARGESTATION", "BATTERY", "ROOM",
             "DIR(EAST)", "DIR(NORTH)", "DIR(WEST)", "DIR(SOUTH)",
             "$BATTERY(EMPTY)", "$!BATTERY(EMPTY)", "$BATTERY(FULL)", "$!BATTERY(FULL)",
             "$PLUGGED", "$!PLUGGED",
             "$HOLDING_DELIVERY", "$!HOLDING_DELIVERY",
             "ROBOTCOORD",
             "$WAITING",
             "DELIVERY",
             "OBSTACLE"
          };

        if (facts_final_43_v2.length != this.outputSize) {
             System.err.println("FATAL ERROR: Internal facts list length (" + facts_final_43_v2.length + ") does not match configured OUTPUT_SIZE (" + this.outputSize + ").");
             throw new IllegalStateException("Fact list length mismatch during initialization.");
        }
        for (int i = 0; i < this.outputSize; i++) { factToIndex.put(facts_final_43_v2[i], i); indexToFact[i] = facts_final_43_v2[i]; }
        System.out.println("Fact mappings initialized (" + factToIndex.size() + " facts).");
    }

    /** Getter for factToIndex map */
    public Map<String, Integer> getFactToIndex() { return Collections.unmodifiableMap(factToIndex); }

    /** Initializes weights, biases, and Adam states for all layers */
    private void initializeWeightsAndAdamState() {
        weights = new ArrayList<>();
        biases = new ArrayList<>();
        m_weights = new ArrayList<>();
        m_biases = new ArrayList<>();
        v_weights = new ArrayList<>();
        v_biases = new ArrayList<>();

        Random rand = new Random(42);

        for (int i = 0; i < numLayers - 1; i++) {
            int rows = layerSizes[i];
            int cols = layerSizes[i + 1];

            double[][] W = new double[rows][cols];
            for (int r = 0; r < rows; r++) { for (int c = 0; c < cols; c++) { W[r][c] = rand.nextGaussian() * Math.sqrt(2.0 / rows); } }
            weights.add(W);

            double[] b = new double[cols]; // Biases default to 0.0
            biases.add(b);

            m_weights.add(new double[rows][cols]);
            m_biases.add(new double[cols]);
            v_weights.add(new double[rows][cols]);
            v_biases.add(new double[cols]);
        }
        System.out.println("Weights, biases, and Adam states initialized for " + (numLayers - 1) + " connections.");
    }

    /** Performs forward propagation through the multi-layer network. */
    @Override
    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData) {
        double[] currentActivations = preprocessInput(inputData);

        // Hidden layers (ReLU activation)
        for (int i = 0; i < numLayers - 2; i++) {
            currentActivations = calculateLayerOutput(currentActivations, weights.get(i), biases.get(i), true); // isHidden=true for ReLU
        }

        // Output layer (Sigmoid activation)
        double[] outputActivations = calculateLayerOutput(currentActivations, weights.get(numLayers - 2), biases.get(numLayers - 2), false); // isHidden=false for Sigmoid

        return postprocessOutput(outputActivations);
    }


    /** This is for Lidar and Camera NN's
     * Performs a forward pass with an already preprocessed double array input.
     * @param processedInput The preprocessed feature vector.
     * @return The raw output activations from the network.
     */
    public double[] predictRaw(double[] processedInput) {
        if (processedInput.length != this.layerSizes[0]) {
            throw new IllegalArgumentException("Input vector size " + processedInput.length +
                                               " does not match network input layer size " + this.layerSizes[0]);
        }

        double[] currentActivations = processedInput;

        // Propagate through hidden layers (ReLU activation)
        for (int i = 0; i < numLayers - 2; i++) {
            // The calculateLayerOutput method is private, so we need to replicate its logic
            // or make it protected / package-private, or call a public wrapper.
            // For now, let's assume calculateLayerOutput is accessible or its logic is inlined.
            double[][] W = weights.get(i);
            double[] b = biases.get(i);
            int nextLayerSize = layerSizes[i + 1];
            double[] nextActivations = new double[nextLayerSize];

            for (int j = 0; j < nextLayerSize; j++) {
                double sum = b[j];
                for (int k = 0; k < layerSizes[i]; k++) {
                    sum += currentActivations[k] * W[k][j];
                }
                nextActivations[j] = relu(sum);
            }
            currentActivations = nextActivations;
        }

        // Propagate from last hidden layer to output layer (Sigmoid activation)
        double[][] W_out = weights.get(numLayers - 2);
        double[] b_out = biases.get(numLayers - 2);
        double[] outputActivations = new double[this.outputSize]; // this.outputSize is from NN_Scratch_Revamp_MultiLayer's constant
                                                                 // It should actually be layerSizes[numLayers - 1]
        
        int finalOutputLayerSize = layerSizes[numLayers - 1]; // Use the size from the layerSizes array
        outputActivations = new double[finalOutputLayerSize];


        for (int o = 0; o < finalOutputLayerSize; o++) {
            double sum = b_out[o];
            for (int h = 0; h < layerSizes[numLayers - 2]; h++) {
                sum += currentActivations[h] * W_out[h][o];
            }
            outputActivations[o] = sigmoid(sum);
        }
        return outputActivations;
    }

    /** Helper for forward pass calculation of a single layer. */
    private double[] calculateLayerOutput(double[] inputs, double[][] layerWeights, double[] layerBiases, boolean isHiddenLayer) {
        int inputDim = inputs.length;
        int outputDim = layerBiases.length;
        double[] outputs = new double[outputDim];

        for (int j = 0; j < outputDim; j++) { // Output neuron index
            double sum = layerBiases[j];
            for (int k = 0; k < inputDim; k++) { // Input neuron index
                 // Ensure weight matrix dimensions match input/output dimensions
                 if (k >= layerWeights.length || j >= layerWeights[k].length) {
                    throw new ArrayIndexOutOfBoundsException("Weight index out of bounds: W[" + k + "][" + j + "] accessed, but dimensions are [" + layerWeights.length + "][" + (layerWeights.length > 0 ? layerWeights[0].length : 0) + "]");
                }
                sum += inputs[k] * layerWeights[k][j];
            }
            outputs[j] = isHiddenLayer ? relu(sum) : sigmoid(sum);
        }
        return outputs;
    }


    /** Preprocesses raw AITuple input into a standardized double array. */
     private double[] preprocessInput(ArrayList<AITuple> inputData) {
         double[] processed = new double[this.inputSize];
         Map<String, Double> tempInputMap = new HashMap<>();

         for (AITuple tuple : inputData) {
             try {
                 double numericValue = Double.NaN; // Use NaN as default
                  switch (tuple.type) {
                      case 'i': numericValue = (double) tuple.iValue; break;
                      case 'f': numericValue = (double) tuple.fValue; break;
                      case 's':
                          switch (tuple.tag) {
                              case "CAMERA": numericValue = NN_Scratch_Revamp_MultiLayer.cameraEncoding.getOrDefault(tuple.sValue.toLowerCase(), 0.0); break;
                              case "PLUGGED": case "TURNEDON": case "HOLDING_DELIVERY": numericValue = "true".equalsIgnoreCase(tuple.sValue) ? 1.0 : 0.0; break;
                              default: try { numericValue = Double.parseDouble(tuple.sValue); } catch (NumberFormatException | NullPointerException e) { /* Keep NaN */ } break;
                          }
                          break;
                  }
                  // Only put valid numbers or specific encodings
                  if (!Double.isNaN(numericValue)) {
                       tempInputMap.put(tuple.tag, numericValue);
                  }
             } catch (Exception e) { /* Ignore exceptions during extraction */ }
         }

         String[] featureOrder = { "INFRARED", "BATTERY", "XCOORD", "YCOORD", "CAMERA", "PLUGGED", "TURNEDON", "HOLDING_DELIVERY", "ORIENTATION", "ROOM", "TOUCH", "CHARGESTATION" };
         if (featureOrder.length != this.inputSize) { throw new IllegalStateException("Feature order length mismatch."); }

         for (int i = 0; i < this.inputSize; i++) {
             String featureName = featureOrder[i];
             double value = tempInputMap.getOrDefault(featureName, 0.0); // Default to 0 if feature missing
             if (NUMERICAL_FEATURES_TO_STANDARDIZE.contains(featureName)) {
                  double mean = featureMeans.getOrDefault(featureName, 0.0);
                  double stdDev = featureStdDevs.getOrDefault(featureName, 1.0);
                 processed[i] = (stdDev > 1e-7) ? (value - mean) / stdDev : 0.0;
              } else {
                  processed[i] = value; // Use non-standardized value for categorical/boolean
              }
          }
         return processed;
     }

    /** Converts raw NN output probabilities to a list of AITuple facts above a threshold. */
    private ArrayList<AITuple> postprocessOutput(double[] outputProbabilities) {
        ArrayList<AITuple> result = new ArrayList<>();
        double threshold = 0.5;
        for (int i = 0; i < this.outputSize; i++) {
            if (outputProbabilities[i] > threshold) {
                String fact = indexToFact[i];
                if (fact != null) { result.add(new AITuple("Fact", fact, (float) outputProbabilities[i])); }
                else { System.err.println("Warning: No fact mapped for output index " + i); }
            }
        }
        return result;
    }


    // --- Activation Functions ---
    private double relu(double x) { return Math.max(0, x); }
    private double reluDerivative(double x) { return (x > 0) ? 1.0 : 0.0; }
    private double sigmoid(double x) { double clip = Math.max(-700, Math.min(700, x)); return 1.0 / (1.0 + Math.exp(-clip)); }


    // --- train method (Adapted for Multi-Layer) ---
     public void train(ArrayList<double[]> inputs, ArrayList<double[]> targets, int epochs, int miniBatchSize, double learningRate) {
        int n = inputs.size();
        Random shuffleRand = new Random(System.currentTimeMillis());
        int adamTimestep = 0;

        for (int epoch = 0; epoch < epochs; epoch++) {
            // --- Shuffle Data ---
            ArrayList<Integer> indices = new ArrayList<>(); for(int i=0; i<n; i++) indices.add(i); Collections.shuffle(indices, shuffleRand);

            double epochLoss = 0.0;
            for (int batchStart = 0; batchStart < n; batchStart += miniBatchSize) {
                int batchEnd = Math.min(batchStart + miniBatchSize, n);
                int currentBatchSize = batchEnd - batchStart;

                // --- Initialize Gradients for the Batch ---
                List<double[][]> batchGradWeights = new ArrayList<>();
                List<double[]> batchGradBiases = new ArrayList<>();
                for (int i = 0; i < numLayers - 1; i++) {
                    batchGradWeights.add(new double[layerSizes[i]][layerSizes[i+1]]);
                    batchGradBiases.add(new double[layerSizes[i+1]]);
                }

                // --- Process Mini-Batch ---
                for (int idx = batchStart; idx < batchEnd; idx++) {
                    int sampleIndex = indices.get(idx);
                    double[] input = inputs.get(sampleIndex);
                    double[] target = targets.get(sampleIndex);

                    // --- Forward Pass (Store activations and pre-activations) ---
                    List<double[]> layerActivations = new ArrayList<>();
                    List<double[]> layerPreActivations = new ArrayList<>();
                    layerActivations.add(input);

                    double[] currentActivations = input;
                    // Hidden layers (ReLU)
                    for (int i = 0; i < numLayers - 2; i++) {
                        double[][] W = weights.get(i);
                        double[] b = biases.get(i);
                        int nextLayerSize = layerSizes[i + 1];
                        double[] preActs = new double[nextLayerSize];
                        double[] acts = new double[nextLayerSize];
                        for (int j = 0; j < nextLayerSize; j++) {
                            double sum = b[j];
                            for (int k = 0; k < layerSizes[i]; k++) { sum += currentActivations[k] * W[k][j]; }
                            preActs[j] = sum;
                            acts[j] = relu(sum);
                        }
                        layerPreActivations.add(preActs);
                        layerActivations.add(acts);
                        currentActivations = acts;
                    }
                    // Output layer (Sigmoid)
                    double[][] W_out = weights.get(numLayers - 2);
                    double[] b_out = biases.get(numLayers - 2);
                    double[] outputPreActs = new double[outputSize];
                    double[] outputActs = new double[outputSize];
                    for (int o = 0; o < outputSize; o++) {
                        double sum = b_out[o];
                        for (int h = 0; h < layerSizes[numLayers - 2]; h++) { sum += currentActivations[h] * W_out[h][o]; }
                        outputPreActs[o] = sum;
                        outputActs[o] = sigmoid(sum);
                    }
                    layerPreActivations.add(outputPreActs); // Add pre-activations for the output layer
                    layerActivations.add(outputActs);    // Add final activations

                    // --- Loss (Binary Cross-Entropy) ---
                    double sampleLoss = 0.0; double epsilon = 1e-9;
                    for (int o = 0; o < outputSize; o++) {
                        double y_hat = Math.max(epsilon, Math.min(1.0 - epsilon, outputActs[o]));
                        double y = target[o]; sampleLoss -= (y * Math.log(y_hat) + (1.0 - y) * Math.log(1.0 - y_hat));
                    }
                    epochLoss += sampleLoss / outputSize;

                    // --- Backward Pass ---
                    // Output layer delta (Error * Derivative of Sigmoid is simplified for BCE)
                    double[] currentDelta = new double[outputSize];
                    for (int o = 0; o < outputSize; o++) { currentDelta[o] = outputActs[o] - target[o]; }

                    // Loop backwards through layers
                    for (int i = numLayers - 2; i >= 0; i--) {
                        double[] prevLayerActivations = layerActivations.get(i); // Activations from layer i
                        double[] currentLayerPreActivations = layerPreActivations.get(i); // PreActs for layer i+1

                        // Calculate gradients for weights and biases (connection i -> i+1)
                        double[][] gradW = batchGradWeights.get(i);
                        double[] gradB = batchGradBiases.get(i);
                        for (int j = 0; j < layerSizes[i+1]; j++) { // Neuron in layer i+1
                            gradB[j] += currentDelta[j];
                            for (int k = 0; k < layerSizes[i]; k++) { // Neuron in layer i
                                gradW[k][j] += currentDelta[j] * prevLayerActivations[k];
                            }
                        }

                        // Calculate delta for the *previous* layer (layer i), unless it's the input layer
                        if (i > 0) {
                            double[][] W_current = weights.get(i); // Weights i -> i+1
                            double[] prevDelta = new double[layerSizes[i]]; // Delta for layer i
                            double[] prevLayerPreActivations = layerPreActivations.get(i-1); // PreActs for layer i
                            for(int k = 0; k < layerSizes[i]; k++) { // Neuron in layer i
                                double errorSumWeighted = 0.0;
                                for(int j = 0; j < layerSizes[i+1]; j++) { // Neuron in layer i+1
                                    errorSumWeighted += currentDelta[j] * W_current[k][j];
                                }
                                prevDelta[k] = errorSumWeighted * reluDerivative(prevLayerPreActivations[k]); // Use ReLU derivative
                            }
                            currentDelta = prevDelta; // Use this delta in the next (previous layer) iteration
                        }
                    }
                } // End batch sample loop

                // --- Adam Update ---
                adamTimestep++;
                double beta1_t = Math.pow(ADAM_BETA1, adamTimestep);
                double beta2_t = Math.pow(ADAM_BETA2, adamTimestep);
                double corrected_lr = learningRate * Math.sqrt(1.0 - beta2_t) / (1.0 - beta1_t + ADAM_EPSILON);

                for (int i = 0; i < numLayers - 1; i++) {
                    double[][] W = weights.get(i); double[] b = biases.get(i);
                    double[][] gradW = batchGradWeights.get(i); double[] gradB = batchGradBiases.get(i);
                    double[][] mW = m_weights.get(i); double[] mb = m_biases.get(i);
                    double[][] vW = v_weights.get(i); double[] vb = v_biases.get(i);
                    for (int r = 0; r < layerSizes[i]; r++) { for (int c = 0; c < layerSizes[i+1]; c++) { double grad = gradW[r][c] / currentBatchSize; mW[r][c] = ADAM_BETA1 * mW[r][c] + (1.0 - ADAM_BETA1) * grad; vW[r][c] = ADAM_BETA2 * vW[r][c] + (1.0 - ADAM_BETA2) * (grad * grad); W[r][c] -= corrected_lr * mW[r][c] / (Math.sqrt(vW[r][c]) + ADAM_EPSILON); } }
                    for (int c = 0; c < layerSizes[i+1]; c++) { double grad = gradB[c] / currentBatchSize; mb[c] = ADAM_BETA1 * mb[c] + (1.0 - ADAM_BETA1) * grad; vb[c] = ADAM_BETA2 * vb[c] + (1.0 - ADAM_BETA2) * (grad * grad); b[c] -= corrected_lr * mb[c] / (Math.sqrt(vb[c]) + ADAM_EPSILON); }
                }

            } // End mini-batch loop
            System.out.printf("Epoch %d/%d - Average Loss: %.6f\n", epoch + 1, epochs, epochLoss / n);
        } // End epoch loop
        System.out.println("Training finished.");
    } // End train method


    // --- save & load methods ---
    public void save(String filename) throws IOException {
        System.out.println("Saving multi-layer model state to: " + filename);
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filename))) {
            out.writeObject(this);
        }
        System.out.println("Model saved successfully.");
    }

    public static NN_Scratch_Revamp_MultiLayer load(String filename) throws IOException, ClassNotFoundException {
        System.out.println("Loading multi-layer model state from: " + filename);
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(filename))) {
            NN_Scratch_Revamp_MultiLayer loadedNN = (NN_Scratch_Revamp_MultiLayer) in.readObject();
            System.out.println("Model loaded successfully.");
            System.out.println(" -> Loaded Layer Sizes: " + Arrays.toString(loadedNN.layerSizes));
             System.out.println(" -> Loaded Means: " + loadedNN.featureMeans.size() + " features");
             System.out.println(" -> Loaded StdDevs: " + loadedNN.featureStdDevs.size() + " features");
            return loadedNN;
        }
    }



    // --- Add getters if needed ---
    public int[] getLayerSizes() { return Arrays.copyOf(layerSizes, layerSizes.length); }
    public Map<String, Double> getFeatureMeans() { return Collections.unmodifiableMap(featureMeans); }
    public Map<String, Double> getFeatureStdDevs() { return Collections.unmodifiableMap(featureStdDevs); }

} // End class NN_Scratch_Revamp_MultiLayer