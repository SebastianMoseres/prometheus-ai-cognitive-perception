package NeuralNetworks;
import java.io.*;
import java.util.*;

public class LogFileCleaner {
    public static void main(String[] args) {
        String inputFilePath = "classification_log.txt"; // Path to the input file
        String outputFilePath = "classification_log.txt"; // Path to the output file

        try (BufferedReader reader = new BufferedReader(new FileReader(inputFilePath));
             BufferedWriter writer = new BufferedWriter(new FileWriter(outputFilePath))) {

            String line;
            List<String> inputLines = new ArrayList<>();
            List<String> outputLines = new ArrayList<>();

            // Read all lines from the input file
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("Input:")) {
                    inputLines.add(line);
                } else if (line.startsWith("Output:")) {
                    outputLines.add(line);
                }
            }

            // Ensure that each input has a corresponding output
            for (int i = 0; i < inputLines.size(); i++) {
                if (i < outputLines.size()) {
                    writer.write(inputLines.get(i));
                    writer.newLine();
                    writer.write(outputLines.get(i));
                    writer.newLine();
                } else {
                    // Handle cases where there is no corresponding output
                    writer.write(inputLines.get(i) + " [No Output]");
                    writer.newLine();
                }
            }

            System.out.println("Data cleaned up and written to " + outputFilePath);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}