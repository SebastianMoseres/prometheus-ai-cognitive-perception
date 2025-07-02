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
    public ConfigFileReader(String filename, boolean think2) throws Exception {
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

            } else if (token.equals("object=")) {
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next();
                data4 = fileReader.next();
                data5 = fileReader.next();
                objects.add(new WorldObject(data1, "n/a", Integer.parseInt(data2), Integer.parseInt(data3), Integer.parseInt(data4), Integer.parseInt(data5),"n/a","n/a","n/a", think2));

            } else if (token.equals("room=")){
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next();
                objects.add(new WorldObject(data1, "n/a", Integer.parseInt(data2), Integer.parseInt(data3)));

            } else if (token.equals("chargeStation=")){
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next(); //color of the charging station, put in ID
                objects.add(new WorldObject(token, data3, Integer.parseInt(data1), Integer.parseInt(data2)));
            } else if (token.equals("nurseStation=")) {
                data1 = fileReader.next();
                data2 = fileReader.next();
                data3 = fileReader.next(); //color of the nurs station, put in ID
                objects.add(new WorldObject(token, data3, Integer.parseInt(data1), Integer.parseInt(data2)));
            } else if (token.equals("robotfile=")) { //case where parsing a robot, comes in its own sim file
                String robotFilePath = fileReader.next();
                WorldObject robotObj = loadRobotFromFile(robotFilePath);
                if (robotObj != null) {
                    objects.add(robotObj);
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

        // Display objects loaded
        System.out.println("\n--- LOADED OBJECTS ---");
        for (WorldObject obj : objects) {
            if (obj.shape.equals("robot=")) {
                System.out.println("[Robot] ID: " + obj.name +
                        " | Pos: (" + obj.xCoord + "," + obj.yCoord + ")" +
                        " | Dir: " + obj.direction +
                        " | AI: " + obj.robot.aiType +
                        " | Battery: " + obj.robot.getbatteryLevel()+
                        " | Plugged: " + obj.robot.getpluggedState()+
                        " | Delivering: " + obj.robot.isHoldingDelivery() +
                        " | RoomToDeliver: " + obj.robot.getRoomToDeliver());
            } else {
                System.out.println("[Object] Type: " + obj.shape +
                        " | Pos: (" + obj.xCoord + "," + obj.yCoord + ")");
            }
        }
    }

    //To load a specific robot
    private WorldObject loadRobotFromFile(String filepath) throws Exception {
        File file = new File(filepath);
        Scanner reader = new Scanner(file);

        String id = "";
        int x = 0, y = 0, width = -1, height = -1;
        String direction = "n/a", aiType = "", knowledgeBase = "N/A";
        int battery = 100, roomToDeliver = -1;
        boolean plugged = false, delivery = false;

        while (reader.hasNext()) {
            String key = reader.next();
            String value = reader.next();

            switch (key) {
                case "id=" -> id = value;
                case "x=" -> x = Integer.parseInt(value);
                case "y=" -> y = Integer.parseInt(value);
                case "width=" -> width = Integer.parseInt(value);
                case "height=" -> height = Integer.parseInt(value);
                case "direction=" -> direction = value;
                case "aiType=" -> aiType = value;
                case "knowledgeBase=" -> knowledgeBase = value;
                case "battery=" -> battery = Integer.parseInt(value);
                case "plugged=" -> plugged = Boolean.parseBoolean(value);
                case "roomToDeliver=" -> roomToDeliver = Integer.parseInt(value);
                case "delivery=" -> delivery = Boolean.parseBoolean(value);
                default -> System.out.println("Unknown robot config key: " + key);
            }
        }
        reader.close();

        WorldObject robotObj = new WorldObject("robot=", id, x, y, width, height, direction, aiType, knowledgeBase, false);
        robotObj.robot.setbatteryLevel(battery);
        robotObj.robot.setpluggledState(plugged);
        robotObj.robot.setRoomToDeliver(roomToDeliver);
        robotObj.robot.setHoldingDelivery(delivery);

        System.out.println("Loaded robot from: " + filepath);
        System.out.println("  ID             : " + id);
        System.out.println("  Coordinates    : (" + x + ", " + y + ")");
        System.out.println("  Size           : " + width + "x" + height);
        System.out.println("  Direction      : " + direction);
        System.out.println("  AI Type        : " + aiType);
        System.out.println("  Knowledge Base : " + knowledgeBase);
        System.out.println("  Battery        : " + battery);
        System.out.println("  Plugged        : " + plugged);
        System.out.println("  Delivery       : " + delivery);
        System.out.println("  RoomToDeliver  : " + roomToDeliver);


        return robotObj;
    }

}
