import java.util.Scanner;
// import Prometheus;

// ===========================================================================
// Programmer   : Joseph Vybihal
// Creation Date: January 2024
// Purpose      : Main simulation loop and world configuration file processing
//
// Input : World configuration filename
// Uses  : ConfigurationFileReader & WorldView (GUI simulation)
// Output: Console user input and error messages
//
// Other Developer Modifications (name - change)
// ---------------------------------------------
// TBD

// /home/2023/smoser4/winter2025
// ./COGS444/promethenous/src/simconfig.txt

public class Main {
    public static void main(String[] args) {
        Scanner userInput = new Scanner(System.in);
        String simConfigFilename;
        int i;
        boolean done = false;

        System.out.println("Prometheus BasicAI.AI Simulator vr 0.1");
        System.out.println("Simulation configuration filename: simconfig.txt");
        // simConfigFilename = userInput.nextLine();

        simConfigFilename = "simconfig.txt";


        try {
            // Extract configuration file and build the world object
            boolean interactive = false;
            boolean think2 = false;

            System.out.println("Do you want to run the simulation in interactive mode? (yes/no): ");
            String response = userInput.nextLine().trim().toLowerCase();
            if (response.equals("yes")) {
                interactive = true;
                System.out.println("Interactive mode enabled.");
            } else if (response.equals("no")) {
                interactive = false;
            } else {
                System.out.println("Invalid input. Defaulting to non-interactive mode.");
                interactive = false;
            }

            System.out.println("Do you want to run the simulation with think2 enabled? (yes/no): ");
            response = userInput.nextLine().trim().toLowerCase();
            if (response.equals("yes")) {
                think2 = true;
                System.out.println("Think2 mode enabled.");
            } else if (response.equals("no")) {
                think2 = false;
            } else {
                System.out.println("Invalid input. Defaulting to think2 disabled.");
                think2 = false;
            }

            ConfigFileReader config = new ConfigFileReader(simConfigFilename, think2);
            
            System.out.println("Current Working Directory:" + System.getProperty("user.dir"));

            WorldView wv = new WorldView(config);
            

            

            Thread.sleep(7000);


            // Main simulation loop
            i = 0 ;
            while(!wv.isDone()) {
                //Display run-time information
                if (config.displayIteration) System.out.print("..." + (i + 1));
                //temporarily waiting just  to check whats going on. delete later
                //Thread.sleep(30);

                //Perform simulation step
                if (config.delay > 0) Thread.sleep(config.delay);
                System.out.println("Got before update");
                wv.update(i,interactive, think2);
                System.out.println("Got after update");
                i++;
                if (config.maxIterations != 0) {
                    if (i > config.maxIterations) break;
                }

            }
            wv.closeLoggers();

            if (config.displayIteration) System.out.println("...Done.");

        } 
        catch(Exception e) {
            System.out.println("Exception in simulation loop.");
            System.out.println(e.getMessage());
            e.printStackTrace();
        }

        System.out.println("Simulation Ended.");
    }
}