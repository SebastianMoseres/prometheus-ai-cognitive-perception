package ObjectsAI;

import java.io.File;
import java.util.ArrayList;
import java.util.Scanner;

// ============================================================================
// Programmer   : Joseph Vybihal
// Creation Date: January 2024
// Purpose      : To extract the configuration data to build the simulation
//
// Input  : Configuration file
// Uses   : WorldModel & MemorizedObject
// Outputs: Configuration parameters including world objects
//
// Other Developer Modifications (name - change)
// ---------------------------------------------
// TBD

public class AImemoryParser {
    // World Parameters
    int maxIterations, maxWidth, maxHeight, delay;
    boolean displayModel, displayIteration;

    // Objects that populate the model
    ArrayList<MemorizedObject> objects;

    // Constructor does all the work **********************************************
    public AImemoryParser(String filename) throws Exception {
        String token, data1, data2, data3, data4, data5, data6, data7, data8;
        File ptr = new File(filename);
        objects = new ArrayList<>();

        // Open the configuration file
        System.out.println("Running from path: "+ptr.getAbsolutePath());
        Scanner fileReader = new Scanner(ptr);

        // Process file token-by-token: key object type ("tag="), "#" as comment
        while(fileReader.hasNext()) {
            token = fileReader.next();

            if (token.equals("maxIteration=")) {
                token = fileReader.next();
                this.maxIterations = Integer.parseInt(token);

            } else if (token.equals("delay=")) {
                token = fileReader.next();
                this.delay = Integer.parseInt(token);

            } else if (token.equals("maxWidth=")) {
                token = fileReader.next();
                this.maxWidth = Integer.parseInt(token);

            } else if (token.equals("maxHeight=")) {
                token = fileReader.next();
                this.maxHeight = Integer.parseInt(token);

            } else if (token.equals("displayModel=")) {
                token = fileReader.next();
                if (token.equals("no")) this.displayModel = false;
                else this.displayModel = true;

            } else if (token.equals("displayIteration=")) {
                token = fileReader.next();
                if (token.equals("no")) this.displayIteration = false;
                else this.displayIteration = true;

            } else if (token.equals("#")) {
                token = fileReader.nextLine();

            } else if (token.equals("robot=")) {
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next();
                data4 = fileReader.next();
                data5 = fileReader.next();
                data6 = fileReader.next();
                data7 = fileReader.next();
                data8 = fileReader.next();
                objects.add(new MemorizedObject(token, data1, Integer.parseInt(data2), Integer.parseInt(data3),Integer.parseInt(data4), Integer.parseInt(data5), data6, data7, data8));

            } else if (token.equals("object=")) {
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next();
                data4 = fileReader.next();
                data5 = fileReader.next();
                objects.add(new MemorizedObject(data1, "n/a", Integer.parseInt(data2), Integer.parseInt(data3), Integer.parseInt(data4), Integer.parseInt(data5),"n/a","n/a","n/a"));

            } else if (token.equals("room=")){
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next();
                objects.add(new MemorizedObject(data1, "n/a", Integer.parseInt(data2), Integer.parseInt(data3)));

            } else if (token.equals("chargeStation=")){
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next(); //color of the charging station, put in ID
                objects.add(new MemorizedObject(token, data3, Integer.parseInt(data1), Integer.parseInt(data2) ));
            } else if (token.equals("nurseStation=")) {
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next(); //color of the nurs station, put in ID
                objects.add(new MemorizedObject(token, data3, Integer.parseInt(data1), Integer.parseInt(data2)));
            } else if (token.equals("battery=")){
                data1 = fileReader.next();
                for (MemorizedObject obj : objects) {
                    if (obj.robot == true) {
                        obj.battery = Integer.parseInt(data1);
                    }
                }
            } else if (token.equals("plugged=")){
                data1 = fileReader.next();
                boolean plugged_state;
                if (data1.equals("false")) {
                    plugged_state=false;
                } else {
                    plugged_state=true;
                }
                for (MemorizedObject obj : objects) {
                    if (obj.robot == true) {
                        obj.plugged = plugged_state;
                    }
                }
            }
            else {
                System.out.println("Config file token error: "+token);
            }

        }

        fileReader.close();

        // Display simulation parameters
        System.out.println("CONFIGURATION PARAMETERS");
        System.out.println("maxIterations    : "+this.maxIterations);
        System.out.println("maxWidth         : "+this.maxWidth);
        System.out.println("maxHeight        : "+this.maxHeight);
        System.out.println("delay            : "+this.delay);
        System.out.println("displayModel     : "+this.displayModel);
        System.out.println("displayIteration : "+this.displayIteration);
    }
}
