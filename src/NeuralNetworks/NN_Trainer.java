package NeuralNetworks;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * Feb 2025
 * Sebastian Moseres Maestre
 * The NN_Trainer class is responsible for training a neural network using data parsed from a log file.
 * It prepares the data, trains the network, and saves the trained model to a file.
 * 
 * Usage:
 * java NeuralNetworks.NN_Trainer
 * 
 * Methods:
 * main(String[] args) - The entry point of the application. It loads and parses the training data,
 *                       prepares the inputs and targets, trains the neural network, and saves the trained model.
 * 
 * @throws IOException if there is an error reading the log file or saving the model.
 */
public class NN_Trainer {
    /**
     * The main entry point of the application.
     * 
     * This method performs the following tasks:
     * 1. Loads and parses the training data from the log file "classification_log.txt".
     * 2. Prepares the inputs and targets for training the neural network.
     * 3. Trains the neural network using the prepared data for 1000 epochs with mini-batch gradient descent.
     * 4. Saves the trained model to a file "trained_model.ser".
     * 
     * @throws IOException If there is an error reading the log file or saving the model.
     */
    public static void main(String[] args) throws IOException {
        // Load and parse data
        LogParser.TrainingData trainingData = LogParser.parse("classification_log.txt");
        
        // Prepare network and data
        NN_Scratch nn = new NN_Scratch();
        double[][] inputs = DataPreparer.prepareInputs(trainingData.inputs);
        double[][] targets = DataPreparer.prepareTargets(trainingData.outputs, nn.getFactToIndex());

        // Convert arrays to ArrayLists for training
        ArrayList<double[]> inputList = new ArrayList<>(Arrays.asList(inputs));
        ArrayList<double[]> targetList = new ArrayList<>(Arrays.asList(targets));

        // Train the network with 1000 epochs and mini-batch size of 10
        nn.train(inputList, targetList, 1000, 10);
        System.out.println("Training completed!");

        nn.save("trained_model2.ser");
        System.out.println("Model saved!");
    }
}
