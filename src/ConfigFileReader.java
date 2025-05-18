import java.io.File;
import java.util.ArrayList;
import java.util.Scanner;

// ============================================================================
// Programmer   : Joseph Vybihal
// Creation Date: January 2024
// Purpose      : To extract the configuration data to build the simulation
//
// Input  : Configuration file
// Uses   : WorldModel & WorldObject
// Outputs: Configuration parameters including world objects
//
// Other Developer Modifications (name - change)
// ---------------------------------------------
// TBD

public class ConfigFileReader {
    // World Parameters
    int maxIterations, maxWidth, maxHeight, delay;
    boolean displayModel, displayIteration;

    // Objects that populate the model
    ArrayList<WorldObject> objects;

    // Constructor does all the work **********************************************
    public ConfigFileReader(String filename) throws Exception {
        String token, data1, data2, data3, data4, data5, data6, data7, data8;
        File ptr = new File(filename);
        objects = new ArrayList<>();

        // Open the configuration file
        System.out.println("Running from path: "+ptr.getAbsolutePath());
        System.out.println("Current working directory: " + System.getProperty("user.dir"));
        Scanner fileReader = new Scanner(ptr);
        System.out.println("Got here!");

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
                data1 = fileReader.next(); //THIS IS THE ROBOT'S NAME USE AS ID
                data2 = fileReader.next();
                data3 = fileReader.next();
                data4 = fileReader.next();
                data5 = fileReader.next();
                data6 = fileReader.next();
                data7 = fileReader.next();
                data8 = fileReader.next();
                //# robot= ID x_coord y_coord width height direction aiType knowledgeBaseFilename

                objects.add(new WorldObject(token, data1, Integer.parseInt(data2), Integer.parseInt(data3),Integer.parseInt(data4), Integer.parseInt(data5), data6, data7, data8));

            } else if (token.equals("object=")) {
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next();
                data4 = fileReader.next();
                data5 = fileReader.next();
                objects.add(new WorldObject(data1, "n/a", Integer.parseInt(data2), Integer.parseInt(data3), Integer.parseInt(data4), Integer.parseInt(data5),"n/a","n/a","n/a"));

            } else if (token.equals("room=")){
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next();
                objects.add(new WorldObject(data1, "n/a", Integer.parseInt(data2), Integer.parseInt(data3)));

            } else if (token.equals("chargeStation=")){
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next(); //color of the charging station, put in ID
                objects.add(new WorldObject(token, data3, Integer.parseInt(data1), Integer.parseInt(data2) ));
            } else if (token.equals("nurseStation=")) {
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next(); //color of the nurs station, put in ID
                objects.add(new WorldObject(token, data3, Integer.parseInt(data1), Integer.parseInt(data2)));
            } else if (token.equals("battery=")){
                data1 = fileReader.next();
                for (WorldObject obj : objects) {
                    if (obj.robot != null) {
                        obj.robot.setbatteryLevel(Integer.parseInt(data1));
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
                for (WorldObject obj : objects) {
                    if (obj.robot != null) {
                        obj.robot.setpluggledState(plugged_state);
                    }
                }
            } else if (token.equals("roomtodeliver=")){
                data1 = fileReader.next();

                for (WorldObject obj : objects) {
                    if (obj.robot != null) {
                        obj.robot.setRoomToDeliver(Integer.parseInt(data1));
                    }
                }
            }  else if (token.equals("delivery=")){
                data1 = fileReader.next();
                boolean holding_delivery;
                if (data1.equals("false")) {
                    holding_delivery=false;
                } else {
                    holding_delivery=true;
                }
                for (WorldObject obj : objects) {
                    if (obj.robot != null) {
                        obj.robot.setHoldingDelivery(holding_delivery);
                    }
                }
            } else {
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
