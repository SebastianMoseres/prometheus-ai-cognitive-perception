package NeuralNetworks; // Or your common parsing package

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CameraLogParser {

    public static class CameraTrainingData {
        public final List<double[]> inputs;
        public final List<double[]> outputs;

        public CameraTrainingData(List<double[]> inputs, List<double[]> outputs) {
            this.inputs = inputs;
            this.outputs = outputs;
        }
    }

    public static CameraTrainingData parse(String filePath) throws IOException {
        List<double[]> inputs = new ArrayList<>();
        List<double[]> outputs = new ArrayList<>();
        Pattern linePattern = Pattern.compile("Input: \\[(.*?)\\] Output: \\[(.*?)\\]");

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("#") || line.trim().isEmpty()) { // Skip comments and empty lines
                    continue;
                }
                Matcher matcher = linePattern.matcher(line);
                if (matcher.matches()) {
                    String inputStr = matcher.group(1);
                    String outputStr = matcher.group(2);
                    inputs.add(parseToArray(inputStr));
                    outputs.add(parseToArray(outputStr));
                } else {
                    System.err.println("Warning: Could not parse Camera log line: " + line);
                }
            }
        }
        return new CameraTrainingData(inputs, outputs);
    }

    private static double[] parseToArray(String arrayStr) {
        if (arrayStr.isEmpty()) return new double[0];
        String[] parts = arrayStr.split(",\\s*");
        return Arrays.stream(parts)
                     .mapToDouble(s -> {
                         try { return Double.parseDouble(s.trim()); }
                         catch (NumberFormatException e) {
                             System.err.println("Error parsing double: '" + s + "' in " + arrayStr);
                             return 0.0; // Or throw error / return NaN
                         }
                     })
                     .toArray();
    }
}