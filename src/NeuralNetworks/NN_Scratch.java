package NeuralNetworks;

import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.io.*;
import java.util.*;

/**
 * The NN_Scratch class implements a simple neural network from scratch with one hidden layer.
 * It is designed for AI-related tasks and supports training, inference, and serialization.
 * 
 * <p>Features:
 * - Input layer with 12 features, hidden layer with 32 neurons, and output layer with 43 neurons.
 * - Supports preprocessing of input data and postprocessing of output data.
 * - Implements forward propagation, backpropagation, and mini-batch gradient descent for training.
 * - Includes methods for saving and loading the model using serialization.
 * 
 * <p>Key Components:
 * - Input features: INFRARED, BATTERY, XCOORD, YCOORD, CAMERA, PLUGGED, TURNEDON, HOLDING_DELIVERY, 
 *   ORIENTATION, ROOM, TOUCH, CHARGESTATION.
 * - Output facts: Encoded based on a predefined set of 35 unique facts.
 * - Activation functions: ReLU for the hidden layer and Sigmoid for the output layer.
 * - Training: Mini-batch gradient descent with Mean Squared Error (MSE) loss.
 * 
 * <p>Usage:
 * 1. Create an instance of NN_Scratch.
 * 2. Train the model using the `train` method with input and target data.
 * 3. Use the `think` method to perform inference on new input data.
 * 4. Save the trained model using the `save` method and reload it using the `load` method.
 * 
 * <p>Example:
 * <pre>
 * NN_Scratch nn = new NN_Scratch();
 * nn.train(trainingInputs, trainingTargets, 100, 32);
 * ArrayList<AITuple> output = nn.think(1, inputData);
 * nn.save("model.nn");
 * NN_Scratch loadedNN = NN_Scratch.load("model.nn");
 * </pre>
 * 
 * <p>Dependencies:
 * - Implements AIProcedure and Serializable interfaces.
 * - Uses standard Java collections (e.g., Map, ArrayList) and utility classes (e.g., Random).
 * 
 * <p>Note:
 * - The model is initialized with random weights and biases for reproducibility using a fixed seed.
 * - Input data must be preprocessed to match the expected format and scale.
 * - Output data is thresholded at 0.5 for binary classification of facts.
 * 
 */
public class NN_Scratch implements AIProcedure, Serializable {
    private static final long serialVersionUID = 1L;

    // Updated configuration:
    // 12 features: INFRARED, BATTERY, XCOORD, YCOORD, CAMERA, PLUGGED, TURNEDON, HOLDING_DELIVERY, ORIENTATION, ROOM, TOUCH, CHARGESTATION
    public static final int INPUT_SIZE = 12;
    public static final int HIDDEN_SIZE = 64; // Increased capacity
    public static final int OUTPUT_SIZE = 43; // Based on unique facts in log

    // Network parameters
    private double[][] weightsInputHidden;
    private double[][] weightsHiddenOutput;
    private double[] biasHidden;
    private double[] biasOutput;
    
    // Preprocessing mappings
    public static final Map<String, Double> cameraEncoding = new HashMap<>();
    private final Map<String, Integer> factToIndex = new HashMap<>();
    private final String[] indexToFact = new String[OUTPUT_SIZE];
    
    public NN_Scratch() {
        initializeMappings();
        initializeWeights();
    }
    
    /**
     * Initializes the mappings for camera color encoding and fact encoding.
     * 
     * <p>
     * This method performs the following tasks:
     * </p>
     * <ul>
     *   <li>Populates the `cameraEncoding` map with predefined color-to-value mappings,
     *       including "gray", "black", "red", and "green". These values represent
     *       specific encodings for camera color detection.</li>
     *   <li>Defines an array of fact strings representing various states, conditions,
     *       and attributes related to the system's operation. Each fact is assigned
     *       a unique index, which is stored in the `factToIndex` map for quick lookup.
     *       Additionally, the `indexToFact` array is populated to allow reverse mapping
     *       from index to fact.</li>
     * </ul>
     * 
     * <p>
     * This method is essential for setting up the initial mappings required for
     * interpreting camera input and system facts in the neural network.
     * </p>
     */
    private void initializeMappings() {
        // Camera color encoding (expanded with "green")
        cameraEncoding.put("gray", 0.1);
        cameraEncoding.put("black", 0.5);
        cameraEncoding.put("red", 0.9);
        cameraEncoding.put("green", 0.7);
        
        // Fact encoding (based on log analysis)
        String[] facts = {
            // Charging station detection
            "$AT(C)", "$!AT(C)", "$DETECT(C)", "$!DETECT(C)", "$DIR(C)", "$!DIR(C)",
            "$TO_LEFT(C)", "$TO_RIGHT(C)", "$BEHIND(C)",
        
            // Touch-based object classification
            "$TOUCHING(OBSTACLE)", "$!TOUCHING(OBSTACLE)",
            "$TOUCHING(WALL)", "$!TOUCHING(WALL)", "$AT(N)", "$!AT(N)",
        
            // Obstacle and wall detection
            "$DETECT(OBSTACLE)", "$!DETECT(OBSTACLE)",
            "$DETECT(WALL)", "$!DETECT(WALL)",
            "$DETECT(N)", "$!DETECT(N)",
        
            // Direction
            "DIR(EAST)", "DIR(NORTH)", "DIR(WEST)", "DIR(SOUTH)",
        
            // Battery State
            "$BATTERY(EMPTY)", "$!BATTERY(EMPTY)",
            "$BATTERY(FULL)", "$!BATTERY(FULL)",
            "BATTERY", 
        
            // Plugged State
            "$PLUGGED", "$!PLUGGED",
        
            // Power State
            "$TURNING_OFF", "SAVE_STATE",
        
            // Task-Related
            "$HOLDING_DELIVERY", "$!HOLDING_DELIVERY", "DELIVERY",
        
            // Room Information
            "ROOM(x)",
        
            // General Classifications
            "NURSE",
        
            // Distance-Based Facts (Dynamic)
            "CHARGESTATIONCOORD(x, y)",
            "OBSTACLECOORD(x, y)",
            "NURSECOORD(x, y)",
            "ROBOTCOORD(x, y)"
        };
        
        for (int i = 0; i < facts.length; i++) {
            System.out.println("fact: " + facts[i] + " index: " + i
            );
            factToIndex.put(facts[i], i);
            indexToFact[i] = facts[i];
        }
    }
    
    public Map<String, Integer> getFactToIndex() {
        return Collections.unmodifiableMap(factToIndex);
    }
    
    private void initializeWeights() {
        Random rand = new Random(42); // Seed for reproducibility
        
        // Initialize input-to-hidden weights and hidden biases
        weightsInputHidden = new double[INPUT_SIZE][HIDDEN_SIZE];
        biasHidden = new double[HIDDEN_SIZE];
        for (int i = 0; i < INPUT_SIZE; i++) {
            for (int j = 0; j < HIDDEN_SIZE; j++) {
                weightsInputHidden[i][j] = rand.nextGaussian() * 0.1;
            }
        }
        
        // Initialize hidden-to-output weights and output biases
        weightsHiddenOutput = new double[HIDDEN_SIZE][OUTPUT_SIZE];
        biasOutput = new double[OUTPUT_SIZE];
        for (int i = 0; i < HIDDEN_SIZE; i++) {
            for (int j = 0; j < OUTPUT_SIZE; j++) {
                weightsHiddenOutput[i][j] = rand.nextGaussian() * 0.1;
            }
        }
    }
    
    /**
     * Processes input data through a neural network using forward propagation.
     *
     * @param depth The depth of the computation (not used in this implementation).
     * @param inputData An ArrayList of AITuple objects representing the input data.
     * @return An ArrayList of AITuple objects representing the processed output data.
     *
     * The method performs the following steps:
     * 1. Preprocesses the input data into a format suitable for computation.
     * 2. Computes the activations of the hidden layer using the ReLU activation function.
     * 3. Computes the activations of the output layer using the sigmoid activation function.
     * 4. Postprocesses the output data into the desired format.
     */
    @Override
    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData) {
        double[] input = preprocessInput(inputData);
        double[] hidden = new double[HIDDEN_SIZE];
        double[] output = new double[OUTPUT_SIZE];
        
        // Forward propagation: input -> hidden
        for (int h = 0; h < HIDDEN_SIZE; h++) {
            double sum = biasHidden[h];
            for (int i = 0; i < INPUT_SIZE; i++) {
                sum += input[i] * weightsInputHidden[i][h];
            }
            hidden[h] = relu(sum);
        }
        
        // Hidden -> output
        for (int o = 0; o < OUTPUT_SIZE; o++) {
            double sum = biasOutput[o];
            for (int h = 0; h < HIDDEN_SIZE; h++) {
                sum += hidden[h] * weightsHiddenOutput[h][o];
            }
            output[o] = sigmoid(sum);
        }
        
        return postprocessOutput(output);
    }
    
    
    private double[] preprocessInput(ArrayList<AITuple> inputData) {
        double[] processed = new double[INPUT_SIZE];
        Map<String, Double> inputMap = new HashMap<>();
        
        // Extract values from AITuples
        for (AITuple tuple : inputData) {
            switch (tuple.tag) {
                case "INFRARED":
                case "BATTERY":
                case "XCOORD":
                case "YCOORD":
                case "TOUCH":            
                case "CHARGESTATION":    
                    inputMap.put(tuple.tag, (double) tuple.fValue);
                    break;
                case "CAMERA":
                    inputMap.put(tuple.tag, cameraEncoding.getOrDefault(tuple.sValue, 0.0));
                    break;
                case "PLUGGED":
                case "TURNEDON":
                case "HOLDING_DELIVERY":
                    inputMap.put(tuple.tag, tuple.sValue.equals("true") ? 1.0 : 0.0);
                    break;
                case "ORIENTATION":
                case "ROOM":
                    inputMap.put(tuple.tag, (double) tuple.iValue);
                    break;
            }
        }
        
        // Normalize and order features
        processed[0]  = inputMap.getOrDefault("INFRARED", 0.0) / 100.0;
        processed[1]  = inputMap.getOrDefault("BATTERY", 0.0) / 100.0;
        processed[2]  = inputMap.getOrDefault("XCOORD", 0.0) / 200.0;
        processed[3]  = inputMap.getOrDefault("YCOORD", 0.0) / 200.0;
        processed[4]  = inputMap.getOrDefault("CAMERA", 0.0);
        processed[5]  = inputMap.getOrDefault("PLUGGED", 0.0);
        processed[6]  = inputMap.getOrDefault("TURNEDON", 0.0);
        processed[7]  = inputMap.getOrDefault("HOLDING_DELIVERY", 0.0);
        processed[8]  = inputMap.getOrDefault("ORIENTATION", 0.0) / 3.0;
        processed[9]  = inputMap.getOrDefault("ROOM", 0.0);
        processed[10] = inputMap.getOrDefault("TOUCH", 0.0);           
        processed[11] = inputMap.getOrDefault("CHARGESTATION", 0.0);     
        
        return processed;
    }
    
    /**
     * Processes the output of a neural network and converts it into a list of AITuple objects.
     * Each tuple represents a fact with its associated confidence score if the output value
     * exceeds the activation threshold of 0.5.
     *
     * @param output An array of double values representing the neural network's output.
     * @return An ArrayList of AITuple objects containing facts and their confidence scores.
     *         Only facts corresponding to output values greater than 0.5 are included.
     */
    private ArrayList<AITuple> postprocessOutput(double[] output) {
        ArrayList<AITuple> result = new ArrayList<>();
        for (int i = 0; i < OUTPUT_SIZE; i++) {
            if (output[i] > 0.5) { // Activation threshold
                String fact = indexToFact[i]; // All the possible facts that seen from the log are in indexToFact
                                                // meaning that the outputs from the think are linked to the facts by index
                if (fact != null) {
                    result.add(new AITuple("Fact", fact, (float) output[i]));
                }
            }
        }
        return result;
    }
    
    public int getinputsize() {
        return INPUT_SIZE;
    }
    
    public int getoutputsize() {
        return OUTPUT_SIZE;
    }
    
    // Activation functions
    private double relu(double x) {
        return Math.max(0, x);
    }
    
    private double sigmoid(double x) {
        return 1.0 / (1.0 + Math.exp(-x));
    }
    
    // Enhanced training method using mini-batch gradient descent with loss logging
    /**
     * Trains the neural network using mini-batch gradient descent.
     *
     * @param inputs       A list of input vectors, where each vector represents a training example.
     * @param targets      A list of target output vectors corresponding to the input vectors.
     * @param epochs       The number of training epochs to perform.
     * @param miniBatchSize The size of each mini-batch used for gradient descent.
     *
     * The training process involves:
     * - Shuffling the training data at the start of each epoch.
     * - Dividing the data into mini-batches.
     * - Performing forward propagation to compute activations and loss.
     * - Performing backpropagation to compute gradients for weights and biases.
     * - Updating weights and biases using the averaged gradients from the mini-batch.
     *
     * The loss is computed using Mean Squared Error (MSE), and the activation functions used are:
     * - ReLU (Rectified Linear Unit) for the hidden layer.
     * - Sigmoid for the output layer.
     *
     * The method prints the average loss for each epoch to monitor training progress.
     */
    public void train(ArrayList<double[]> inputs, ArrayList<double[]> targets, int epochs, int miniBatchSize) {
        double learningRate = 0.01; // Adjust as needed
        int n = inputs.size();
        Random shuffleRand = new Random(42);
        System.out.println(HIDDEN_SIZE);
        
        for (int epoch = 0; epoch < epochs; epoch++) {
            // Create and shuffle indices
            ArrayList<Integer> indices = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                indices.add(i);
            }
            Collections.shuffle(indices, shuffleRand);
            
            double totalLoss = 0.0;
            for (int batchStart = 0; batchStart < n; batchStart += miniBatchSize) {
                int batchEnd = Math.min(batchStart + miniBatchSize, n);
                // Initialize gradient accumulators
                double[][] gradWInputHidden = new double[INPUT_SIZE][HIDDEN_SIZE];
                double[][] gradWHiddenOutput = new double[HIDDEN_SIZE][OUTPUT_SIZE];
                double[] gradBiasHidden = new double[HIDDEN_SIZE];
                double[] gradBiasOutput = new double[OUTPUT_SIZE];
                

                // Summary of Flow
                // 1.	Forward Pass:
                // •	Compute weighted sum of hidden neurons → apply ReLU.
                // •	Compute weighted sum of output neurons → apply Sigmoid.
                // 2.	Compute Loss: Mean Squared Error (MSE).
                // 3.	Backpropagate Error:
                // •	Compute output delta using sigmoid derivative.
                // •	Compute hidden delta using ReLU derivative.
                // 4.	Compute Gradients:
                // •	Hidden-to-output weights updated using \delta_o \cdot h_h.
                // •	Input-to-hidden weights updated using \delta_h \cdot x_i.



                int batchCount = 0;
                for (int idx = batchStart; idx < batchEnd; idx++) {
                    int i = indices.get(idx);
                    double[] input = inputs.get(i);
                    double[] target = targets.get(i);
                    
                    // Forward pass: compute hidden layer activations
                    double[] hiddenPreact = new double[HIDDEN_SIZE];
                    double[] hiddenAct = new double[HIDDEN_SIZE];
                    for (int h = 0; h < HIDDEN_SIZE; h++) {
                        double sum = biasHidden[h];
                        for (int j = 0; j < INPUT_SIZE; j++) {
                            sum += input[j] * weightsInputHidden[j][h];
                        }
                        hiddenPreact[h] = sum;
                        hiddenAct[h] = relu(sum);
                    }
                    
                    // Forward pass: compute output layer activations
                    double[] outputPreact = new double[OUTPUT_SIZE];
                    double[] outputAct = new double[OUTPUT_SIZE];
                    for (int o = 0; o < OUTPUT_SIZE; o++) {
                        double sum = biasOutput[o];
                        for (int h = 0; h < HIDDEN_SIZE; h++) {
                            sum += hiddenAct[h] * weightsHiddenOutput[h][o];
                        }
                        outputPreact[o] = sum;
                        outputAct[o] = sigmoid(sum);
                    }
                    
                    // Mean Squared Error
                    // double loss = 0.0;
                    // for (int o = 0; o < OUTPUT_SIZE; o++) {
                    //     double diff = outputAct[o] - target[o];
                    //     loss += diff * diff;
                    // }
                    // totalLoss += loss / OUTPUT_SIZE;

                    // Cross Entropy Loss
                    double loss = 0.0;
                    double epsilon = 1e-15;
                    for (int o = 0; o < OUTPUT_SIZE; o++) {
                        double y_hat = outputAct[o];
                        double y = target[o];
                        // double diff = y_hat-y;
                        loss += -(y*Math.log(y_hat + epsilon) + (1-y)*Math.log((1-y_hat)+epsilon));
                    }
                    totalLoss += loss/OUTPUT_SIZE;
                    
                    // Backpropagation: output layer delta
                    double[] outputDelta = new double[OUTPUT_SIZE];
                    for (int o = 0; o < OUTPUT_SIZE; o++) {
                        double error = outputAct[o] - target[o];
                        outputDelta[o] = error * outputAct[o] * (1 - outputAct[o]);
                        // \delta_o = (\hat{y}_o - y_o) \cdot \sigma{\prime}(\hat{y}_o)
                    }
                    
                    // Backpropagation: hidden layer delta
                    double[] hiddenDelta = new double[HIDDEN_SIZE];
                    for (int h = 0; h < HIDDEN_SIZE; h++) {
                        double errorSum = 0.0;
                        for (int o = 0; o < OUTPUT_SIZE; o++) {
                            errorSum += outputDelta[o] * weightsHiddenOutput[h][o];
                        }
                        hiddenDelta[h] = errorSum * (hiddenPreact[h] > 0 ? 1 : 0);
                    }
                    
                    // Accumulate gradients for hidden-to-output weights and biases
                    for (int h = 0; h < HIDDEN_SIZE; h++) {
                        for (int o = 0; o < OUTPUT_SIZE; o++) {
                            gradWHiddenOutput[h][o] += outputDelta[o] * hiddenAct[h];
                        }
                    }
                    for (int o = 0; o < OUTPUT_SIZE; o++) {
                        gradBiasOutput[o] += outputDelta[o];
                    }
                    
                    // Accumulate gradients for input-to-hidden weights and biases
                    for (int j = 0; j < INPUT_SIZE; j++) {
                        for (int h = 0; h < HIDDEN_SIZE; h++) {
                            gradWInputHidden[j][h] += hiddenDelta[h] * input[j];
                        }
                    }
                    for (int h = 0; h < HIDDEN_SIZE; h++) {
                        gradBiasHidden[h] += hiddenDelta[h];
                    }
                    
                    batchCount++;
                }
                // Update weights with averaged gradients from the mini-batch
                double factor = learningRate / batchCount;
                for (int j = 0; j < INPUT_SIZE; j++) {
                    for (int h = 0; h < HIDDEN_SIZE; h++) {
                        weightsInputHidden[j][h] -= factor * gradWInputHidden[j][h];
                    }
                }
                for (int h = 0; h < HIDDEN_SIZE; h++) {
                    for (int o = 0; o < OUTPUT_SIZE; o++) {
                        weightsHiddenOutput[h][o] -= factor * gradWHiddenOutput[h][o];
                    }
                }
                for (int h = 0; h < HIDDEN_SIZE; h++) {
                    biasHidden[h] -= factor * gradBiasHidden[h];
                }
                for (int o = 0; o < OUTPUT_SIZE; o++) {
                    biasOutput[o] -= factor * gradBiasOutput[o];
                }
            }
            System.out.println("Epoch " + epoch + " Loss: " + (totalLoss / n));
        }
    }
    
    public void save(String filename) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(filename))) {
            out.writeObject(this);
        }
    }
    
    public static NN_Scratch load(String filename) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(filename))) {
            return (NN_Scratch) in.readObject();
        }
    }
}
