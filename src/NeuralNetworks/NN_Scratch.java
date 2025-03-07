package NeuralNetworks;

import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.io.*;
import java.util.*;

public class NN_Scratch implements AIProcedure, Serializable {
    private static final long serialVersionUID = 1L;

    // Updated configuration:
    // 12 features: INFRARED, BATTERY, XCOORD, YCOORD, CAMERA, PLUGGED, TURNEDON, HOLDING_DELIVERY, ORIENTATION, ROOM, TOUCH, CHARGESTATION
    public static final int INPUT_SIZE = 12;
    public static final int HIDDEN_SIZE = 32; // Increased capacity
    public static final int OUTPUT_SIZE = 35; // Based on unique facts in log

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
    
    private void initializeMappings() {
        // Camera color encoding (expanded with "green")
        cameraEncoding.put("gray", 0.1);
        cameraEncoding.put("black", 0.5);
        cameraEncoding.put("red", 0.9);
        cameraEncoding.put("green", 0.7);
        
        // Fact encoding (based on log analysis)
        String[] facts = {
            "$WAITING", "$!BATTERY(EMPTY)", "$!BATTERY(FULL)", "BATTERY", 
            "$!PLUGGED", "$HOLDING_DELIVERY", "DELIVERY", "ROOM(1)", "NURSE", 
            "$!AT(C)", "$!DETECT(C)", "$!DIR(C)", "$!TOUCHING(OBSTACLE)", 
            "$!TOUCHING(WALL)", "$!AT(N)", "$WALL", "$DETECT(WALL)", 
            "DIR(NORTH)", "DIR(WEST)", "DIR(SOUTH)", "ROBOTCOORD", 
            "$TOUCHING(OBSTACLE)", "OBSTACLE", "$OBSTACLE", "OBSTACLECOORD"
        };
        
        for (int i = 0; i < facts.length; i++) {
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
                case "TOUCH":            // New feature
                case "CHARGESTATION":    // New feature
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
        processed[10] = inputMap.getOrDefault("TOUCH", 0.0);           // New feature: TOUCH
        processed[11] = inputMap.getOrDefault("CHARGESTATION", 0.0);     // New feature: CHARGESTATION
        
        return processed;
    }
    
    private ArrayList<AITuple> postprocessOutput(double[] output) {
        ArrayList<AITuple> result = new ArrayList<>();
        for (int i = 0; i < OUTPUT_SIZE; i++) {
            if (output[i] > 0.5) { // Activation threshold
                String fact = indexToFact[i];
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
    public void train(ArrayList<double[]> inputs, ArrayList<double[]> targets, int epochs, int miniBatchSize) {
        double learningRate = 0.1; // Adjust as needed
        int n = inputs.size();
        Random shuffleRand = new Random(42);
        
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
                    
                    // Compute loss (Mean Squared Error)
                    double loss = 0.0;
                    for (int o = 0; o < OUTPUT_SIZE; o++) {
                        double diff = outputAct[o] - target[o];
                        loss += diff * diff;
                    }
                    totalLoss += loss / OUTPUT_SIZE;
                    
                    // Backpropagation: output layer delta
                    double[] outputDelta = new double[OUTPUT_SIZE];
                    for (int o = 0; o < OUTPUT_SIZE; o++) {
                        double error = outputAct[o] - target[o];
                        outputDelta[o] = error * outputAct[o] * (1 - outputAct[o]);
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
