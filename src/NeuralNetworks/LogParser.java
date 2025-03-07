package NeuralNetworks;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

import BasicAI.AITuple;

import java.io.*;
import java.util.*;

/**
 * feb 2025
 * Sebastian "Sebo" Moseres Maestre
 * The LogParser class is responsible for parsing a log file containing training
 * data for the neural network.
 * It extracts input-output pairs from the file and structures them in a way
 * suitable for training the network.
 * 
 * Usage:
 * LogParser.parse("file_path") - Parses the log file located at the given path.
 * 
 * Methods:
 * parse(String filePath) - Parses the log file and returns the extracted
 * training data (inputs and outputs).
 * 
 * Private Methods:
 * parseInputLine(String line) - Extracts the input data from a line in the log
 * file and returns a list of AITuple objects.
 * parseOutputLine(String line) - Extracts the output data (facts) from a line
 * in the log file and returns a list of strings.
 * parseValue(String value) - Attempts to parse a string value into an Integer,
 * Float, or returns it as a String.
 */

public class LogParser {
    public static class TrainingData {
        public final List<List<AITuple>> inputs = new ArrayList<>();
        public final List<List<String>> outputs = new ArrayList<>();
    }

    public static TrainingData parse(String filePath) throws IOException {
        /**
         * Parses the log file located at the specified file path and extracts the
         * training data.
         * 
         * This method reads the file line by line, extracting input and output data
         * into a TrainingData object.
         * Each "Input" line is processed and added to the inputs list, and each
         * "Output" line is processed
         * and added to the outputs list.
         * 
         * @param filePath The path to the log file to be parsed.
         * @return A TrainingData object containing the parsed inputs and outputs.
         * @throws IOException If an error occurs while reading the file.
         */
        TrainingData data = new TrainingData();
        BufferedReader reader = new BufferedReader(new FileReader(filePath));
        String line;

        while ((line = reader.readLine()) != null) {
            if (line.startsWith("Input:")) {
                data.inputs.add(parseInputLine(line));
            } else if (line.startsWith("Output:")) {
                data.outputs.add(parseOutputLine(line));
            }
        }
        reader.close();
        return data;
    }

    private static List<AITuple> parseInputLine(String line) {
        String content = line.replace("Input: [", "").replace("]", "");
        List<AITuple> tuples = new ArrayList<>();

        for (String part : content.split(", ")) {
            String[] components = part.split(" : ");
            String category = components[0];
            String type = components[1];
            String value = components[2];
            Object value1 = parseValue(value);
            if (value1 instanceof Integer) {
                tuples.add(new AITuple(category, type, (Integer) value1));
            } else if (value1 instanceof Float) {
                tuples.add(new AITuple(category, type, (Float) value1));
            } else {
                tuples.add(new AITuple(category, type, (String) value1));
            }

            // tuples.add(new AITuple(category, type, value1));
        }
        return tuples;
    }

    private static Object parseValue(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e1) {
            try {
                return Float.parseFloat(value);
            } catch (NumberFormatException e2) {
                return value;
            }
        }
    }

    private static List<String> parseOutputLine(String line) {
        String content = line.replace("Output: [", "").replace("]", "");
        List<String> facts = new ArrayList<>();

        for (String part : content.split(", Fact : ")) {
            if (part.startsWith("Fact : ")) {
                facts.add(part.replace("Fact : ", "").trim());
            } else {
                facts.add(part.trim());
            }
        }
        return facts;
    }
}