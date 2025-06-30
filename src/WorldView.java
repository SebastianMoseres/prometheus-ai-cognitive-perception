import java.awt.Canvas;
import java.awt.Color;
import java.awt.Frame;
import java.awt.Graphics;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Scanner;

import BasicAI.AITuple;
import ObjectsAI.Classification;

// ============================================================================
// Programmer   : Joseph Vybihal
// Creation Date: January 2024
// Purpose      : Displays the GUI simulation from the model
//
// Input  : Configuration file & World model
// Uses   : ConfigFileReader, WorldModel, Frame, Canvas
// Outputs: Simulator's GUI view
//
// Other Developer Modifications (name - change)
// ---------------------------------------------
// TBD

public class WorldView {
    private Frame f;
    private MyCanvas c;

    private WorldModel wm;

    private int worldWidth, worldHeight;
    private boolean displayModel;
    char[][] map;
    static private PrintWriter lidarDataLogger;
    static private PrintWriter cameraDataLogger;
    static private boolean loggersInitialized = false; // Flag to ensure one-time setup

    // ==========================================================================
    // ======================== CONSTRUCTOR =====================================
    // ==========================================================================
    public WorldView(ConfigFileReader config) {
        this.worldHeight = config.maxHeight;
        this.worldWidth = config.maxWidth;
        ;
        this.displayModel = config.displayModel;

        f = new Frame("Prometheus Simulator");
        c = new MyCanvas(this.worldWidth, this.worldHeight, Color.GRAY);

        wm = new WorldModel(config, Color.GRAY);

        f.add(c);
        f.setLayout(null);
        f.setSize(this.worldWidth, this.worldHeight);
        f.setVisible(true);
    }


    // ============================================================================
    // ==================== MAIN OBJECT SIMULATION LOOP ===========================
    // ============================================================================

    // This function handles the simulation loop.
    //
    // Foreach (robot) move(robot.think()) & Update model & Update view
    //
    // Physics is handled in the model.
    //
    public void update(int index, boolean interactive, boolean think2) throws Exception {
        ArrayList<AITuple> tuples = new ArrayList<AITuple>();
        ArrayList<AITuple> inputFacts = new ArrayList<AITuple>();
        String token, argument;
        AITuple recommendation = null;
        Scanner in;
        int result;
        int value1 = 0;

        // For all the autonomous objects in the world, make them move.

        System.out.println("In update");
        for (WorldObject o : wm.objects) {

            //
            // Handling Robot objects
            //

            if (o.shape.equals("robot=") && !o.robot.done) {

                // Step 1: Get sensor data for specific entities
                // sometimesRandom  does not need sensor input (skip this step)
                // prometheus       gets sensor input on its own (skip this step)
                // es               needs sensor input
                // Step 2: Think
                // Consider next step based on sensor data
                if (o.robot.aiType.equals("es") && !interactive) {
                    //step 1
                    result = wm.infrared(o);
                    inputFacts.add(new AITuple("sensor", "INFRARED", result));

                    result = wm.ultrasound(o);
                    inputFacts.add(new AITuple("sensor", "ULTRASOUND", result));

                    result = wm.touch(o);
                    inputFacts.add(new AITuple("sensor", "TOUCH", result));

                    result = wm.chargeStation(o);
                    inputFacts.add(new AITuple("sensor", "CHARGESTATION", result));
                    //System.out.println(inputFacts);

                    //System.out.println("in World view: es case");
                    //step 2
                    tuples = o.robot.ai.think(0, inputFacts);
                    //System.out.println(tuples);
                }
                //THIS IS THE ONE BEING TESTED ON . ONLY USE THIS ONE.
                if (o.robot.aiType.equals("prometheus") && !interactive && !think2) {
                    // System.out.println("in World view: prometheus case");
                    recommendation = o.robot.prometheus.think(0, wm, o);
                    // recommendation = o.robot.prometheus.think2(0, wm, o);
                }
                
                else if (o.robot.aiType.equals("prometheus") && !interactive && think2) {
                    // System.out.println("in World view: prometheus case with think2");
                    recommendation = o.robot.prometheus.think2(0, wm, o);
                }


                else {
                    //Interactive Mode!!!
                    if (index == 0){
                    initializeNnDataLoggers();
                    }

                    //I invoke the senors so that I can log the data from them
                    ArrayList<AITuple> sensor_tuples = new ArrayList<>();
                    ArrayList<AITuple> ai_tuples = new ArrayList<>();

                    result = this.wm.infrared(o);
                    tuples.add(new AITuple("sensor","INFRARED",result));

                    String color_seen;
                    color_seen = this.wm.camera(o);
                    tuples.add(new AITuple("sensor","CAMERA",color_seen));

                    result = this.wm.touch(o);
                    tuples.add(new AITuple("sensor","TOUCH",result));

                    result = wm.chargeStation(o);
                    tuples.add(new AITuple("sensor", "CHARGESTATION", result));

                    result=wm.batteryLevel(o);
                    tuples.add(new AITuple("robotinfo", "BATTERY", result));

                    //for dir, let 0=east, 1=north, 2=west,3=south
                    String dir= wm.Orientation(o);
                    if (dir.equals("north")) {
                        tuples.add(new AITuple("robotinfo", "ORIENTATION", 1));
                    } else if (dir.equals("south")) {
                        tuples.add(new AITuple("robotinfo", "ORIENTATION", 3));
                    } else if (dir.equals("east")) {
                        tuples.add(new AITuple("robotinfo", "ORIENTATION", 0));
                    } else if (dir.equals("west")) {
                        tuples.add(new AITuple("robotinfo", "ORIENTATION", 2));
                    }

                    boolean state_info = wm.pluggedState(o);
                    if (state_info==true) {
                        tuples.add(new AITuple("robotinfo", "PLUGGED", "true"));
                    } else {
                        tuples.add(new AITuple("robotinfo", "PLUGGED", "false"));
                    }
                    state_info = wm.OnorOff(o);
                    if (state_info==true) {
                        tuples.add(new AITuple("robotinfo", "TURNEDON", "true"));
                    } else {
                        tuples.add(new AITuple("robotinfo", "TURNEDON", "false"));
                    }

                    int XCoord = wm.XCoord(o);
                    tuples.add(new AITuple("robotinfo","XCOORD", XCoord));
                    int YCoord = wm.YCoord(o);
                    tuples.add(new AITuple("robotinfo","YCOORD", YCoord));


                    boolean holding_delivery = wm.isdeliveryheld(o);
                    if (holding_delivery==true) {
                        tuples.add(new AITuple("taskinfo", "HOLDING_DELIVERY", "true"));
                    } else {
                        tuples.add(new AITuple("taskinfo", "HOLDING_DELIVERY", "false"));
                    }

                    int room_delivery = wm.getroomtodeliver(o);
                    tuples.add(new AITuple("taskinfo", "ROOM", room_delivery));

                    // === NEW: Data Generation & Logging for Lidar/Camera NNs ===
                    if (o.robot != null && loggersInitialized) { // Ensure robot and loggers are ready
                        // 1. Lidar Data
                        double[] lidarDistances = this.wm.lidar(o); // Calls WorldModel, which calls Robot's lidarSensor
                        int numLidarBeams = lidarDistances.length;
                        if (numLidarBeams > 0) { // Only log if we got valid lidar data
                            // double[] lidarGroundTruth = this.wm.getLidarGroundTruth(this.o, numLidarBeams); // Calls WorldModel, then Robot
                            double[] lidarGroundTruth = o.robot.generateLidarGroundTruth(this.wm, o, this.wm.getAllWorldObjects(), lidarDistances);
                            // Log Lidar Data
                            // Format: "Input: [d1, d2, ...] Output: [gt1, gt2, ...]"
                            lidarDataLogger.println("Input: " + formatDoubleArray(lidarDistances) +
                                                    " Output: " + formatDoubleArray(lidarGroundTruth));
                            lidarDataLogger.flush(); // <<< ADDed THIS LINE
                           // System.out.println("DEBUG: Flushed lidarDataLogger after println."); // Confirm flush
                        }

                        // 2. Camera Data
                        Color dominantColor = this.wm.cameraRevampDominantColor(o);
                        String perceivedColorLabel = this.wm.cameraRevampLabel(o, dominantColor);

                        double r_norm = dominantColor.getRed() / 255.0;
                        double g_norm = dominantColor.getGreen() / 255.0;
                        double b_norm = dominantColor.getBlue() / 255.0;
                        double[] cameraLabelOneHot = o.robot.createOneHotColorVector(perceivedColorLabel);
                        double[] cameraNNInputFeatures = combineCameraFeatures(r_norm, g_norm, b_norm, cameraLabelOneHot);

                        double[] cameraGroundTruth = this.wm.getCameraGroundTruth(o); // Calls WorldModel, then Robot

                        // Log Camera Data
                        // Format: "Input: [r,g,b,oh1..ohN] Output: [gt1, gt2, ...]"
                        cameraDataLogger.println("Input: " + formatDoubleArray(cameraNNInputFeatures) +
                                                " Output: " + formatDoubleArray(cameraGroundTruth));
                        cameraDataLogger.flush(); // <<< ADDed THIS LINE
                        // System.out.println("DEBUG: Flushed cameraDataLogger after println."); // Confirm flush
                    }
                    // --- END NEW DATA GENERATION & LOGGING ---

                    //// Sebs Sensors
                    
        

                    // This calls the new sensors (Camera_revamp, Lidar, GPS) and logs the data into sensor_log.txt

                    // Idea is to get almost a map of the robot in space in relation to the objects around it, and if
                    // it is pointing in the direction of it to get the color and thus the identity of the object.
                    // I want these things (pos of robot, pos of objects, and type of objects) to be the 
                    // labels for the training data of the Neural Network I am going to use to classify 
                    // the objects around the robot: Sensor_NN

                    logCreatorSensors log = new logCreatorSensors(wm, o);

                    
                    
                    // I call classifcation here with the information from the sensors from above so that
                    // I can log both into the classification_log.txt which is used as 
                    //dataset to train and test first Neural Network: NN_scratch_revamp_multilayer
                    Classification classification = new Classification(tuples, true);


                    // This is part where I logging the data from the sensors for the first NN
                    // So the sensors that were already there
                    ai_tuples = classification.functions(tuples);


                    System.out.println("Interactive mode is true");
                    in = new Scanner(System.in);
                    System.out.println("Enter command for robot (w=up, a=left, s=down, d=right, q=quit): ");
                    char input = in.next().charAt(0);
    
                    if (input == 'w' || input == 's') {
                        System.out.println("Enter value for command: ");
                        int input2 = in.nextInt();
                        value1 = input2;
                        //value1 = Character.getNumericValue(input2);
                    }
                    switch (input) {
                        case 'w':
                            recommendation = new AITuple("command","#FORWARD", value1);
                            break;
                        case 'a':
                            recommendation = new AITuple("command","#TURN", 270); // Assuming -90 is left turn
                            break;
                        case 's':
                            recommendation = new AITuple("command","#REVERSE", value1);
                            break;
                        case 'd':
                            recommendation = new AITuple("command","#TURN", 90); // Assuming 90 is right turn
                            break;
                        case 'q':
                            System.out.println("Quitting...");
                            recommendation = new AITuple("command","#SAVE_STATE");
                            break;
                        default:
                            System.out.println("Invalid input. Use 'w', 'a', 's', 'd'.");
                            continue;
                    }
                    
                }
                //else if (o.robot.aiType.equals("knn")) {}


                // Step 3: Move
                // Change robot state in the model based on their thinking

                System.out.println(recommendation.toString());
                if (recommendation.type == 'x') {
                    if (recommendation.tag.startsWith("#PLUG") || recommendation.tag.startsWith("#UNPLUG")) {
                        wm.plug_or_unplug(o);
                    } else if (recommendation.tag.startsWith("#CHARGE")) {
                        wm.charge(o);
                    } else if (recommendation.tag.startsWith("#DELIVER")) {
                        wm.setroomtodeliver(o,-1);
                        wm.setdelivery(o, false);

                        //if the robot is done, we make sure to save its state
                        o.robot.tasks_accomplished();

                    } else if (recommendation.tag.startsWith("#PICK_DELIVERY")) {
                        wm.setdelivery(o,true);
                    } else if (recommendation.tag.startsWith("$WAIT")) {continue;
                    } else if (recommendation.tag.startsWith("#SAVE_STATE")) {
                        o.robot.done=true;
                    }else System.out.println("No such cmd defined!");

                } else {
                    int value = recommendation.iValue;
                    if (recommendation.tag.startsWith("#FORWARD")) wm.forward(o, value);
                    else if (recommendation.tag.startsWith("#REVERSE")) wm.reverse(o, value);
                    else if (recommendation.tag.startsWith("#TURN")) wm.turn(o, value);
                    else System.out.println("No such cmd defined!");

                }
            }
        }

        // Step 4: Update the screen for the user
        // Modify the view based on the new model

        wm.setModelBackground(Color.gray);
        c.repaint();
        if (this.displayModel) wm.displayModel();
    }

    public void closeLoggers() {
        // Close the loggers
        for (WorldObject o : wm.objects) {

            //
            // Handling Robot objects
            //

            if (o.shape.equals("robot=")) {
                if (o.robot.aiType.equals("prometheus")) {
                    o.robot.prometheus.closeLoggers();
                }
            }
        }
    }

    private String formatDoubleArray(double[] array) {
        if (array == null) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < array.length; i++) {
            // Format to a few decimal places to keep logs cleaner
            sb.append(String.format(Locale.US, "%.4f", array[i]));
            if (i < array.length - 1) {
                sb.append(", ");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private double[] combineCameraFeatures(double r, double g, double b, double[] oneHotLabel) {
        double[] features = new double[3 + oneHotLabel.length];
        features[0] = r;
        features[1] = g;
        features[2] = b;
        System.arraycopy(oneHotLabel, 0, features, 3, oneHotLabel.length);
        return features;
    }

    public boolean isDone() {
        for (WorldObject o : wm.objects) {
            if (o.shape.equals("robot=") && !o.robot.done) {
                return false;
            }
        }

        return true;
    }


    private void initializeNnDataLoggers() {
        if (!loggersInitialized) {
            try {
                // LIDAR LOG
                File lidarLogFile = new File("lidar_train_log.txt");
                boolean isLidarLogNew = !lidarLogFile.exists() || lidarLogFile.length() == 0;
                // Always open in append mode (true) so we don't lose data if program restarts quickly
                // Manual deletion is required if you want a completely fresh log.
                lidarDataLogger = new PrintWriter(new FileWriter(lidarLogFile, true));
                if (isLidarLogNew) {
                    // --- Define Lidar Input/Output Meaning ---
                    // Assuming 8 beams for Lidar, starting East (0 deg) and going CCW by 45 deg
                    String lidarInputHeader = "Input: [Beam0_Dist(East), Beam1_Dist(NE), Beam2_Dist(North), Beam3_Dist(NW), Beam4_Dist(West), Beam5_Dist(SW), Beam6_Dist(South), Beam7_Dist(SE)]";
                    // Assuming Lidar NN output is free space probability for each corresponding sector
                    String lidarOutputHeader = "Output: [Sector0_Free(East), Sector1_Free(NE), Sector2_Free(North), Sector3_Free(NW), Sector4_Free(West), Sector5_Free(SW), Sector6_Free(South), Sector7_Free(SE)]";
                    lidarDataLogger.println("# Lidar Training Data Log");
                    lidarDataLogger.println("# " + lidarInputHeader);
                    lidarDataLogger.println("# " + lidarOutputHeader);
                    lidarDataLogger.println("# Output values: 1.0 for Free, 0.0 for Blocked");
                    lidarDataLogger.println("# Input distances are raw from sensor (potentially noisy, capped at maxDistance)");
                    lidarDataLogger.flush(); // Ensure header is written immediately
                }

                // CAMERA LOG
                File cameraLogFile = new File("camera_train_log.txt");
                boolean isCameraLogNew = !cameraLogFile.exists() || cameraLogFile.length() == 0;
                cameraDataLogger = new PrintWriter(new FileWriter(cameraLogFile, true)); // Append mode
                if (isCameraLogNew) {
                    // --- Define Camera Input/Output Meaning ---
                    // Assuming 9 input features: 3 RGB + 6 one-hot color labels
                    // Order of one-hot: "red", "yellow", "green", "black", "gray", "background/unknown"
                    String cameraInputHeader = "Input: [NormR, NormG, NormB, IsRed_Label, IsYellow_Label, IsGreen_Label, IsBlack_Label, IsGray_Label, IsOther_Label]";
                    // Assuming 5 output classes for object type
                    // Order: Wall, Obstacle, Nurse, Chargestation, Background/Other
                    String cameraOutputHeader = "Output: [IsWall_GT, IsObstacle_GT, IsNurse_GT, IsChargestation_GT, IsBackgroundOrOther_GT]";
                    cameraDataLogger.println("# Camera Object Identification Training Data Log");
                    cameraDataLogger.println("# " + cameraInputHeader);
                    cameraDataLogger.println("# " + cameraOutputHeader);
                    cameraDataLogger.println("# Output values are one-hot encoded ground truth object type");
                    cameraDataLogger.println("# Input RGB values are normalized (0-1). Label is one-hot for *perceived* color.");
                    cameraDataLogger.flush(); // Ensure header is written immediately
                }

                System.out.println("INFO: Lidar and Camera NN training log files opened (appending).");
                loggersInitialized = true;
            } catch (IOException e) {
                System.err.println("ERROR: Could not initialize NN data loggers: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }


    // ==============================================================================
    // ============================ UPDATING THE SCREEN =============================
    // ==============================================================================

    // The actual canvas that houses the display window
    // -- Initializing the canvas
    // -- The paint() function that draws the objects to the window
    class MyCanvas extends Canvas {
        Color aColor;

        public MyCanvas(int width, int height, Color aColor) {
            this.aColor = aColor;
            setBackground(this.aColor);
            setSize(width, height);
        }

        public void paint(Graphics g) {
            setBackground(this.aColor);
            for (WorldObject wo : wm.objects) {

                if (wo.shape.equals("circle")) {
                    g.setColor(Color.red);
                    g.fillOval(wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);
                    wm.fillOval(Color.red, wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);

                } else if (wo.shape.equals("rect")) {
                    g.setColor(Color.black);
                    g.fillRect(wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);
                    wm.fillRect(Color.black, wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);


                } else if (wo.shape.equals("chargeStation=") || wo.shape.equals("chargeStation")) {
                    g.setColor(Color.yellow);

                    // Colour in top of charging Station
                    g.fillRect(wo.xCoord, wo.yCoord, 10, 10);

                    wm.fillChargeStation(Color.yellow, wo.xCoord, wo.yCoord, 10, 10);

                }else if (wo.shape.equals("nurseStation=") || wo.shape.equals("nurseStation")) {
                    g.setColor(Color.green);

                    // Colour in top of charging Station
                    g.fillRect(wo.xCoord, wo.yCoord, 10, 10);

                    wm.fillChargeStation(Color.green, wo.xCoord, wo.yCoord, 10, 10);

                } else if (wo.shape.equals("robot=")) {
                    // Body shape & color
                    g.setColor(Color.blue);
                    g.drawRect(wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);
                    wm.fillRect(Color.blue, wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);

                    // Front indicator
                    if (wo.direction.equals("north")) {
                        g.fillOval(wo.xCoord + 4, wo.yCoord, 3, 3);
                    } else if (wo.direction.equals("south")) {
                        g.fillOval(wo.xCoord + 4, wo.yCoord + 10, 3, 3);
                    } else if (wo.direction.equals("east")) {
                        g.fillOval(wo.xCoord + 8, wo.yCoord + 4, 3, 3);
                    } else if (wo.direction.equals("west")) {
                        g.fillOval(wo.xCoord, wo.yCoord + 4, 3, 3);
                    }

                    // Sensing emitter pulse
                    if (wo.robot != null) {

                        if (wo.robot.displayType.equals("infrared") && !wo.robot.testAndSetSensorDisplayFlag()) {
                            g.setColor(Color.pink);
                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
                        }

                        if (wo.robot.displayType.equals("ultrasound") && !wo.robot.testAndSetSensorDisplayFlag()) {
                            g.setColor(Color.green);
                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
                        }

                        if (wo.robot.displayType.equals("touch") && !wo.robot.testAndSetSensorDisplayFlag()) {
                            g.setColor(Color.black);
                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
                        }

                        if (wo.robot.displayType.equals("chargeStation") && !wo.robot.testAndSetSensorDisplayFlag()) {
                            g.setColor(Color.yellow);
                            int radius = wo.robot.endX;
                            g.drawOval(wo.robot.startX - radius, wo.robot.startY - radius, radius * 2, radius * 2);
                        }

                    }

                } else {
                    System.out.println("WordView Error: " + wo.shape);
                }
            }
        }
    }
}



