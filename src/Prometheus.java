import java.awt.Color;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import static java.lang.System.exit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import BasicAI.AITuple;
import ExpertSystem.ES;
import ExpertSystem.Rule;
import KnowledgeNetworks.KNN;
import MetaModeller.META;
import NeuralNetworks.CameraObjectIdentifier;
import NeuralNetworks.LidarFreeSpacePredictor;
import NeuralNetworks.NN_Scratch_Revamp_MultiLayer;
import ObjectsAI.Classification;
import ObjectsAI.Goal;

public class Prometheus {
    // AI Layers
    private NN_Scratch_Revamp_MultiLayer nn;
    KNN knn;
    private ES es;
    META meta;
    Classification classification;
    private int starting;

    private LidarFreeSpacePredictor loadedLidarNN;
    private CameraObjectIdentifier loadedCameraNN;
    private NN_Scratch_Revamp_MultiLayer loadedMainNN;

    int count = 1;

    // Sensors and motors
    WorldModel wm;
    WorldObject o;
    logCreatorSensors sensor_logging;

    static private PrintWriter lidarDataLogger;
    static private PrintWriter cameraDataLogger;
    static private boolean loggersInitialized = false; // Flag to ensure one-time setup

    public Prometheus() throws Exception {
        this.wm = null;
        this.o = null;

        this.knn = new KNN("KnowledgeNetworks/knn.txt"); // This is like a starting point for the memory - what it has
                                                         // remembered?
        this.es = new ES(new ArrayList<>());

        this.starting = 0;
        initializeAllNNs(); // Load all NNs

        ArrayList<Goal> goals = new ArrayList<>();
        goals = knn.think("$NIL");
        if (goals == null) {
            System.out.println("Error Message: KNN goal is null.");
            exit(3);
        }
        this.meta = null; // new META(goals, this.knn.getKnn_map());
        initializeNnDataLoggers();
    }

    public Prometheus(String knn_source_file) throws Exception {
        this.wm = null;
        this.o = null;

        this.knn = new KNN(knn_source_file);
        this.es = new ES(new ArrayList<>());

        this.starting = 0;
        // --- Load Specialized NNs (DUPLICATED LOGIC - Consider refactoring to a
        // private init method) ---

        initializeAllNNs(); // Load all NNs

        ArrayList<Goal> goals = new ArrayList<>();
        goals = knn.think("$NIL");
        if (goals == null) {
            System.out.println("Error Message: KNN goal is null.");
            exit(3);
        }
        this.meta = null; // new META(goals, this.knn.getKnn_map());
    }

    private void initializeNnDataLoggers() {
        if (!loggersInitialized) {
            try {
                // LIDAR LOG
                File lidarLogFile = new File("lidar_train_log.txt");
                boolean isLidarLogNew = !lidarLogFile.exists() || lidarLogFile.length() == 0;
                // Always open in append mode (true) so we don't lose data if program restarts
                // quickly
                // Manual deletion is required if you want a completely fresh log.
                lidarDataLogger = new PrintWriter(new FileWriter(lidarLogFile, true));
                if (isLidarLogNew) {
                    // --- Define Lidar Input/Output Meaning ---
                    // Assuming 8 beams for Lidar, starting East (0 deg) and going CCW by 45 deg
                    String lidarInputHeader = "Input: [Beam0_Dist(East), Beam1_Dist(NE), Beam2_Dist(North), Beam3_Dist(NW), Beam4_Dist(West), Beam5_Dist(SW), Beam6_Dist(South), Beam7_Dist(SE)]";
                    // Assuming Lidar NN output is free space probability for each corresponding
                    // sector
                    String lidarOutputHeader = "Output: [Sector0_Free(East), Sector1_Free(NE), Sector2_Free(North), Sector3_Free(NW), Sector4_Free(West), Sector5_Free(SW), Sector6_Free(South), Sector7_Free(SE)]";
                    lidarDataLogger.println("# Lidar Training Data Log");
                    lidarDataLogger.println("# " + lidarInputHeader);
                    lidarDataLogger.println("# " + lidarOutputHeader);
                    lidarDataLogger.println("# Output values: 1.0 for Free, 0.0 for Blocked");
                    lidarDataLogger.println(
                            "# Input distances are raw from sensor (potentially noisy, capped at maxDistance)");
                    lidarDataLogger.flush(); // Ensure header is written immediately
                }

                // CAMERA LOG
                File cameraLogFile = new File("camera_train_log.txt");
                boolean isCameraLogNew = !cameraLogFile.exists() || cameraLogFile.length() == 0;
                cameraDataLogger = new PrintWriter(new FileWriter(cameraLogFile, true)); // Append mode
                if (isCameraLogNew) {
                    // --- Define Camera Input/Output Meaning ---
                    // Assuming 9 input features: 3 RGB + 6 one-hot color labels
                    // Order of one-hot: "red", "yellow", "green", "black", "gray",
                    // "background/unknown"
                    String cameraInputHeader = "Input: [NormR, NormG, NormB, IsRed_Label, IsYellow_Label, IsGreen_Label, IsBlack_Label, IsGray_Label, IsOther_Label]";
                    // Assuming 5 output classes for object type
                    // Order: Wall, Obstacle, Nurse, Chargestation, Background/Other
                    String cameraOutputHeader = "Output: [IsWall_GT, IsObstacle_GT, IsNurse_GT, IsChargestation_GT, IsBackgroundOrOther_GT]";
                    cameraDataLogger.println("# Camera Object Identification Training Data Log");
                    cameraDataLogger.println("# " + cameraInputHeader);
                    cameraDataLogger.println("# " + cameraOutputHeader);
                    cameraDataLogger.println("# Output values are one-hot encoded ground truth object type");
                    cameraDataLogger.println(
                            "# Input RGB values are normalized (0-1). Label is one-hot for *perceived* color.");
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

    static public void closeLoggers() {
        if (lidarDataLogger != null) {
            lidarDataLogger.close();
            System.out.println("INFO: Lidar data logger closed.");
        }
        if (cameraDataLogger != null) {
            cameraDataLogger.close();
            System.out.println("INFO: Camera data logger closed.");
        }
        loggersInitialized = false; // Reset for potential re-initialization if needed
    }

    private void initializeAllNNs() throws Exception {
        String lidarModelFile = "trained_lidar_nn[32, 16, 8].ser"; // Adjust filename
        String cameraModelFile = "trained_Camera_nn[32, 16, 8].ser"; // Adjust filename
        String mainNNModelFile = "trained_model_h128,64,32,16.ser"; // ADJUST THIS to your best main NN model file

        try {
            System.out.println("Loading Lidar NN model from: " + lidarModelFile);
            this.loadedLidarNN = (LidarFreeSpacePredictor) NN_Scratch_Revamp_MultiLayer.load(lidarModelFile);
            System.out.println("Lidar NN model loaded successfully.");

            System.out.println("Loading Camera NN model from: " + cameraModelFile);
            this.loadedCameraNN = (CameraObjectIdentifier) NN_Scratch_Revamp_MultiLayer.load(cameraModelFile);
            System.out.println("Camera NN model loaded successfully.");

            System.out.println("Loading Main State Classifier NN model from: " + mainNNModelFile);
            this.loadedMainNN = NN_Scratch_Revamp_MultiLayer.load(mainNNModelFile); // No cast needed if type is
                                                                                    // NN_Scratch_Revamp_MultiLayer
            System.out.println("Main State Classifier NN model loaded successfully.");

        } catch (IOException | ClassNotFoundException e) {
            System.err.println("FATAL ERROR: Could not load one or more NN models.");
            e.printStackTrace();
            throw new Exception("Failed to initialize Prometheus due to NN loading error.", e);
        } catch (ClassCastException e) {
            System.err
                    .println("FATAL ERROR: Model loaded is not of the expected NN type (Lidar or Camera specialized).");
            e.printStackTrace();
            throw new Exception("Failed to initialize Prometheus due to NN type mismatch.", e);
        }
    }

    private double[] combineCameraFeatures(double r, double g, double b, double[] oneHotLabel) {
        double[] features = new double[3 + oneHotLabel.length];
        features[0] = r;
        features[1] = g;
        features[2] = b;
        System.arraycopy(oneHotLabel, 0, features, 3, oneHotLabel.length);
        return features;
    }

    public ArrayList<AITuple> generateLidarFacts(double[] lidarProbabilities, String robotOrientation) {
        ArrayList<AITuple> facts = new ArrayList<>();
        // Use a slightly higher threshold if we're making boolean assertions
        double highConfidenceThreshold = 0.7; // e.g., be 70% sure it's clear/blocked

        // Lidar sectors: 0=East, 1=NE, 2=North, 3=NW, 4=West, 5=SW, 6=South, 7=SE.
        int robotForwardAbsSector = -1;
        int robotLeftAbsSector = -1;
        int robotRightAbsSector = -1;
        int robotRearAbsSector = -1;

        if ("north".equalsIgnoreCase(robotOrientation)) {
            robotForwardAbsSector = 2;
            robotLeftAbsSector = 4;
            robotRightAbsSector = 0;
            robotRearAbsSector = 6;
        } else if ("east".equalsIgnoreCase(robotOrientation)) {
            robotForwardAbsSector = 0;
            robotLeftAbsSector = 2;
            robotRightAbsSector = 6;
            robotRearAbsSector = 4;
        } else if ("south".equalsIgnoreCase(robotOrientation)) {
            robotForwardAbsSector = 6;
            robotLeftAbsSector = 0;
            robotRightAbsSector = 4;
            robotRearAbsSector = 2;
        } else if ("west".equalsIgnoreCase(robotOrientation)) {
            robotForwardAbsSector = 4;
            robotLeftAbsSector = 6;
            robotRightAbsSector = 2;
            robotRearAbsSector = 0;
        } else {
            System.err.println("LidarFacts: Unknown robot orientation: " + robotOrientation);
            return facts;
        }

        // Check for null or incorrect length before accessing
        if (lidarProbabilities == null || lidarProbabilities.length != 8) {
            System.err.println("generateLidarFacts: Invalid lidarProbabilities array.");
            return facts;
        }

        // --- Generate Facts for FORWARD ---
        if (lidarProbabilities[robotForwardAbsSector] > highConfidenceThreshold) {
            facts.add(new AITuple("LidarPerception", "$LIDAR_CLEAR_FORWARD")); // Type 'x'
        } else if (lidarProbabilities[robotForwardAbsSector] < (1.0 - highConfidenceThreshold)) {
            facts.add(new AITuple("LidarPerception", "$LIDAR_BLOCKED_FORWARD")); // Type 'x'
        }

        // --- Generate Facts for LEFT ---
        if (lidarProbabilities[robotLeftAbsSector] > highConfidenceThreshold) {
            facts.add(new AITuple("LidarPerception", "$LIDAR_CLEAR_LEFT")); // Type 'x'
        } else if (lidarProbabilities[robotLeftAbsSector] < (1.0 - highConfidenceThreshold)) {
            facts.add(new AITuple("LidarPerception", "$LIDAR_BLOCKED_LEFT")); // Type 'x'
        }

        // --- Generate Facts for RIGHT ---
        if (lidarProbabilities[robotRightAbsSector] > highConfidenceThreshold) {
            facts.add(new AITuple("LidarPerception", "$LIDAR_CLEAR_RIGHT")); // Type 'x'
        } else if (lidarProbabilities[robotRightAbsSector] < (1.0 - highConfidenceThreshold)) {
            facts.add(new AITuple("LidarPerception", "$LIDAR_BLOCKED_RIGHT")); // Type 'x'
        }

        // --- Generate Facts for REAR ---
        if (robotRearAbsSector != -1) {
            if (lidarProbabilities[robotRearAbsSector] > highConfidenceThreshold) {
                facts.add(new AITuple("LidarPerception", "$LIDAR_CLEAR_REAR")); // Type 'x'
            } else if (lidarProbabilities[robotRearAbsSector] < (1.0 - highConfidenceThreshold)) {
                facts.add(new AITuple("LidarPerception", "$LIDAR_BLOCKED_REAR")); // Type 'x'
            }
        }

        return facts;
    }

    public ArrayList<AITuple> generateCameraFacts(double[] cameraProbabilities, double lidarForwardDistance) {
        ArrayList<AITuple> facts = new ArrayList<>();
        // Use a slightly higher threshold if we're making boolean assertions
        double highConfidenceThreshold = 0.7; // e.g., 70% sure of the object type
        double lidarMaxDistance = 50.0;
        double closeDistanceThreshold = 10.0; // Define what "close" means for an object

        String[] objectTypeNames = { "WALL", "OBSTACLE", "NURSE", "CHARGESTATION", "BACKGROUND" }; // For constructing
                                                                                                   // tags

        // Check for null or incorrect length
        if (cameraProbabilities == null || cameraProbabilities.length != objectTypeNames.length) {
            System.err.println("generateCameraFacts: Invalid cameraProbabilities array.");
            return facts;
        }

        int predictedIndex = -1;
        double maxProb = 0.0;
        for (int i = 0; i < cameraProbabilities.length; i++) {
            if (cameraProbabilities[i] > maxProb) {
                maxProb = cameraProbabilities[i];
                predictedIndex = i;
            }
        }

        if (predictedIndex != -1 && maxProb > highConfidenceThreshold) {
            String detectedObjectType = objectTypeNames[predictedIndex];

            // General detection fact (type 'x')
            facts.add(new AITuple("CameraPerception", "$CAMERA_DETECTS_" + detectedObjectType.toUpperCase()));

            // Specific "is_close" fact if applicable (type 'x')
            if (!"BACKGROUND".equals(detectedObjectType) &&
                    lidarForwardDistance > 0 &&
                    lidarForwardDistance < closeDistanceThreshold && // Object is close
                    lidarForwardDistance < lidarMaxDistance) { // Lidar actually hit something

                facts.add(new AITuple("CameraPerception", "$CAMERA_" + detectedObjectType.toUpperCase() + "_IS_CLOSE"));
            }

        } else { // Low confidence or predicted background with low confidence
            if (predictedIndex != -1 && "BACKGROUND".equals(objectTypeNames[predictedIndex])) {
                // If best guess (even if below highConfidenceThreshold) is background
                facts.add(new AITuple("CameraPerception", "$CAMERA_DETECTS_BACKGROUND"));
            } else {
                facts.add(new AITuple("CameraPerception", "$CAMERA_DETECTS_UNKNOWN"));
            }
        }
        return facts;
    }

    // --- Helper method to convert command string to AITuple ---
    public AITuple stringToTuple(String commandString) {
        if (commandString == null)
            return new AITuple("Command", "#WAIT"); // Default if null

        if (commandString.startsWith("#FORWARD[") || commandString.startsWith("#TURN[")
                || commandString.startsWith("#REVERSE[")) {
            try {
                // Robustly extract command name and value
                int openBracket = commandString.indexOf("[");
                int closeBracket = commandString.indexOf("]");
                if (openBracket != -1 && closeBracket != -1 && closeBracket > openBracket) {
                    String commandName = commandString.substring(0, openBracket);
                    String valueStr = commandString.substring(openBracket + 1, closeBracket);
                    int number = Integer.parseInt(valueStr);
                    return new AITuple("Command", commandName, number);
                }
            } catch (Exception e) {
                System.err.println(
                        "Error parsing command string with value: '" + commandString + "' - " + e.getMessage());
                // Fallback: return the command part without value
                return new AITuple("Command", commandString.split("\\[")[0].trim());
            }
        }
        // For commands without values (e.g., #PLUG, #DELIVER)
        return new AITuple("Command", commandString);
    }

    private boolean factsContainsTag(ArrayList<AITuple> allCurrentFacts, String tagToFind) {
        if (allCurrentFacts == null || tagToFind == null || tagToFind.isEmpty()) {
            return false;
        } else {
            for (AITuple fact : allCurrentFacts) {
                if (fact != null && tagToFind.equalsIgnoreCase(fact.tag)) {
                    return true; // Found the tag
                }
            }
            return false; // Tag not found in any fact
        }
    }

    // The think() method - the main prometheus pipeline
    public AITuple think(int depth, WorldModel worldModel, WorldObject worldObject) throws Exception {
        System.out.println("================================= Iteration" + count
                + " ===============================================");
        count++;
        ArrayList<AITuple> tuples = new ArrayList<>();
        ArrayList<AITuple> ai_tuples = new ArrayList<>(); // This is for facts from classification but to be replaced by
                                                          // NN's

        ArrayList<AITuple> new_ai_tuples = new ArrayList<>();

        ArrayList<Rule> rules;
        ArrayList<String> facts;
        ArrayList<String> recommendations;
        int result;

        this.wm = worldModel;
        this.o = worldObject;

        // Step 1: Invoke sensors

        // Just added to be able to log the sensor information from new sensors (Lidar,
        // GPS, Camera_revamp)
        if (this.sensor_logging == null) {
            this.sensor_logging = new logCreatorSensors(wm, o);
        } else {
            this.sensor_logging.refresh();
        }
        // logCreatorSensors new_sensor_logging = new logCreatorSensors(wm, o);

        result = this.wm.infrared(this.o);
        tuples.add(new AITuple("sensor", "INFRARED", result));

        String color_seen;
        color_seen = this.wm.camera(this.o);
        tuples.add(new AITuple("sensor", "CAMERA", color_seen));

        result = this.wm.touch(this.o);
        tuples.add(new AITuple("sensor", "TOUCH", result));

        result = wm.chargeStation(this.o);
        tuples.add(new AITuple("sensor", "CHARGESTATION", result));

        result = wm.batteryLevel(this.o);
        tuples.add(new AITuple("robotinfo", "BATTERY", result));

        // for dir, let 0=east, 1=north, 2=west,3=south
        String dir = wm.Orientation(this.o);
        if (dir.equals("north")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 1));
        } else if (dir.equals("south")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 3));
        } else if (dir.equals("east")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 0));
        } else if (dir.equals("west")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 2));
        }

        boolean state_info = wm.pluggedState(this.o);
        if (state_info == true) {
            tuples.add(new AITuple("robotinfo", "PLUGGED", "true"));
        } else {
            tuples.add(new AITuple("robotinfo", "PLUGGED", "false"));
        }
        state_info = wm.OnorOff(this.o);
        if (state_info == true) {
            tuples.add(new AITuple("robotinfo", "TURNEDON", "true"));
        } else {
            tuples.add(new AITuple("robotinfo", "TURNEDON", "false"));
        }

        int XCoord = wm.XCoord(this.o);
        tuples.add(new AITuple("robotinfo", "XCOORD", XCoord));
        int YCoord = wm.YCoord(this.o);
        tuples.add(new AITuple("robotinfo", "YCOORD", YCoord));

        boolean holding_delivery = wm.isdeliveryheld(this.o);
        if (holding_delivery == true) {
            tuples.add(new AITuple("taskinfo", "HOLDING_DELIVERY", "true"));
        } else {
            tuples.add(new AITuple("taskinfo", "HOLDING_DELIVERY", "false"));
        }

        int room_delivery = wm.getroomtodeliver(this.o);
        tuples.add(new AITuple("taskinfo", "ROOM", room_delivery));

        String robotOrientation = dir; // Get robot's current orientation

        // === Data Generation & Logging for Lidar/Camera NNs ===
        // 1. Lidar Data
        double[] lidarDistances = this.wm.lidar(this.o); // Calls WorldModel, which calls Robot's lidarSensor
        int numLidarBeams = lidarDistances.length;
        if (numLidarBeams > 0) { // Only log if we got valid lidar data
            // double[] lidarGroundTruth = this.wm.getLidarGroundTruth(this.o,
            // numLidarBeams); // Calls WorldModel, then Robot
            double[] lidarGroundTruth = this.o.robot.generateLidarGroundTruth(this.wm, this.o,
                    this.wm.getAllWorldObjects(), lidarDistances);
            // Log Lidar Data
            // Format: "Input: [d1, d2, ...] Output: [gt1, gt2, ...]"
            lidarDataLogger.println("Input: " + formatDoubleArrayForLog(lidarDistances) +
                    " Output: " + formatDoubleArrayForLog(lidarGroundTruth));
            lidarDataLogger.flush(); // <<< ADDed THIS LINE
            System.out.println("DEBUG: Flushed lidarDataLogger after println."); // Confirm flush
        }

        // 2. Camera Data
        Color dominantColor = this.wm.cameraRevampDominantColor(this.o);
        String perceivedColorLabel = this.wm.cameraRevampLabel(this.o, dominantColor);

        double r_norm = dominantColor.getRed() / 255.0;
        double g_norm = dominantColor.getGreen() / 255.0;
        double b_norm = dominantColor.getBlue() / 255.0;
        double[] cameraLabelOneHot = this.o.robot.createOneHotColorVector(perceivedColorLabel);
        double[] cameraNNInputFeatures = combineCameraFeatures(r_norm, g_norm, b_norm, cameraLabelOneHot);

        double[] cameraGroundTruth = this.wm.getCameraGroundTruth(this.o); // Calls WorldModel, then Robot

        // Log Camera Data
        // Format: "Input: [r,g,b,oh1..ohN] Output: [gt1, gt2, ...]"
        cameraDataLogger.println("Input: " + formatDoubleArrayForLog(cameraNNInputFeatures) +
                " Output: " + formatDoubleArrayForLog(cameraGroundTruth));
        cameraDataLogger.flush();
        System.out.println("DEBUG: Flushed cameraDataLogger after println."); // Confirm flush
        // --- END DATA GENERATION & LOGGING ---

        if (this.starting == 0) {
            this.classification = new Classification(tuples, true);
            ArrayList<Goal> goals = this.knn.think("$NIL");
            this.meta = new META(goals);
            this.starting = 1;
        }

        // Have to call the NN's here

        // Step 2: Call the neural networks to classify the sensor data

        // --- Step 2.1: Main State Classifier NN (replaces Classification.java) ---
        ArrayList<AITuple> mainNNFacts = new ArrayList<>();
        if (this.loadedMainNN != null) {
            mainNNFacts = this.loadedMainNN.think(0, tuples); // Pass only original sensor tuples
            new_ai_tuples.addAll(mainNNFacts);
            System.out.println("MainNN Derived Facts: " + mainNNFacts.size() + " -> " + mainNNFacts);
        } else {
            System.err.println(
                    "Prometheus: Main State Classifier NN not loaded! Falling back to basic sensors or Classification.java if available.");
            // Fallback: use Classification.java output
            // new_ai_tuples.addAll(originalSensorTuples); // Or use Classification.java
            // Classification tempClassification = new Classification(originalSensorTuples,
            // false);
            // allCurrentFacts.addAll(tempClassification.functions(originalSensorTuples));
        }

        // --- Step 2.2: Lidar NN Processing & Fact Generation ---
        double[] lidarRawDistances = this.wm.lidar(this.o);
        double lidarForwardRawDistanceForCamera = -1.0; // For camera context

        if (this.loadedLidarNN != null && lidarRawDistances != null && lidarRawDistances.length == 8) {
            int robotForwardAbsSectorIndex = -1;
            if ("north".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 2;
            else if ("east".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 0;
            else if ("south".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 6;
            else if ("west".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 4;

            if (robotForwardAbsSectorIndex != -1) {
                lidarForwardRawDistanceForCamera = lidarRawDistances[robotForwardAbsSectorIndex];
            }

            double[] lidarProbabilities = this.loadedLidarNN.predictFreeSpace(lidarRawDistances);
            ArrayList<AITuple> lidarDerivedFacts = generateLidarFacts(lidarProbabilities, robotOrientation);
            new_ai_tuples.addAll(lidarDerivedFacts);
            System.out.println("Lidar Derived Facts: " + lidarDerivedFacts.size() + " -> " + lidarDerivedFacts);
        } else {
            System.err.println("Prometheus: Lidar NN not loaded or invalid raw Lidar data.");
        }

        // --- Step 2.2: Camera NN Processing & Fact Generation ---
        if (this.loadedCameraNN != null && this.o.robot != null) { // Ensure robot object exists for
                                                                   // createOneHotColorVector
            dominantColor = this.wm.cameraRevampDominantColor(this.o);
            perceivedColorLabel = this.wm.cameraRevampLabel(this.o, dominantColor);
            r_norm = dominantColor.getRed() / 255.0;
            g_norm = dominantColor.getGreen() / 255.0;
            b_norm = dominantColor.getBlue() / 255.0;
            cameraLabelOneHot = this.o.robot.createOneHotColorVector(perceivedColorLabel); // Make sure this.o.robot is
                                                                                           // not null

            double[] cameraNNRawInputFeatures = combineCameraFeatures(r_norm, g_norm, b_norm, cameraLabelOneHot);
            double[] cameraProbabilities = this.loadedCameraNN.predictObjectType(cameraNNRawInputFeatures);

            ArrayList<AITuple> cameraDerivedFacts = generateCameraFacts(cameraProbabilities,
                    lidarForwardRawDistanceForCamera); // Use Lidar forward distance
            new_ai_tuples.addAll(cameraDerivedFacts);
            System.out.println("Camera Derived Facts: " + cameraDerivedFacts.size() + " -> " + cameraDerivedFacts);
        } else {
            System.err.println("Prometheus: Camera NN not loaded or robot instance missing.");
        }

        // new_ai_tuples can replace classification at this point I believe

        // Step 2: classify the sensor data // We have essentially replaced this with
        // the above
        // (the initial interpretation)
        // tuples = this.nn.think(depth, tuples);

        // Generate lidar Facts 1.

        // Generate Camera Facts 2.

        boolean log = true;
        ai_tuples = this.classification.functions(tuples); // This is point I really care about!!!!!
        // temporary, just to check if tuples printing correctly
        System.out.println(ai_tuples);

        // Step 3: Call the knowledge nodes to activate related information
        // (given the initial interpretation, select appropriate learned behaviors)
        rules = this.knn.think(depth, ai_tuples);
        // System.out.println("should print goals");
        // System.out.println(this.knn.think("$NIL"));
        // System.out.println("these are KNN RULES");
        // System.out.println(rules);

        // Step 4: Call the expert system to produce a recommendation list of moves
        facts = this.es.parseAITuple(ai_tuples);
        recommendations = this.es.think(facts, rules);
        System.out.println("here are the recommendations:" + recommendations);

        // Step 5: Call the meta for the final move
        AITuple final_cmd = this.meta.think(ai_tuples, recommendations);

        // Step 6: the final command
        return final_cmd;
    }
    // This method is for the new NN Pipeline (the replacement of
    // Classification.java)
    public AITuple think2(int depth, WorldModel worldModel, WorldObject worldObject) throws Exception {
        System.out.println("================================= Iteration " + count
                + " ===============================================");
        count++;
        this.wm = worldModel;
        this.o = worldObject;

        // This will hold ALL facts generated by NNs for the current step
        ArrayList<AITuple> allCurrentFacts = new ArrayList<>();

        // --- Step 1: Gather Original Basic Sensor Data into AITuples ---
        // This list is specifically for the input to loadedMainNN
        ArrayList<AITuple> originalSensorTuplesForMainNN = new ArrayList<>();
        int irVal = this.wm.infrared(this.o);
        originalSensorTuplesForMainNN.add(new AITuple("sensor", "INFRARED", irVal));

        // The old "CAMERA" string AITuple - required if loadedMainNN's preprocessInput
        // expects it
        String oldCameraVal = this.wm.camera(this.o);
        originalSensorTuplesForMainNN.add(new AITuple("sensor", "CAMERA", oldCameraVal));

        originalSensorTuplesForMainNN.add(new AITuple("sensor", "TOUCH", wm.touch(this.o)));
        originalSensorTuplesForMainNN.add(new AITuple("sensor", "CHARGESTATION", wm.chargeStation(this.o)));
        originalSensorTuplesForMainNN.add(new AITuple("robotinfo", "BATTERY", wm.batteryLevel(this.o)));

        String robotOrientation = wm.Orientation(this.o); // Get orientation once
        int orientationCode = 0;
        if ("north".equalsIgnoreCase(robotOrientation))
            orientationCode = 1;
        else if ("east".equalsIgnoreCase(robotOrientation))
            orientationCode = 0; // East is 0
        else if ("west".equalsIgnoreCase(robotOrientation))
            orientationCode = 2;
        else if ("south".equalsIgnoreCase(robotOrientation))
            orientationCode = 3;
        originalSensorTuplesForMainNN.add(new AITuple("robotinfo", "ORIENTATION", orientationCode));

        originalSensorTuplesForMainNN
                .add(new AITuple("robotinfo", "PLUGGED", wm.pluggedState(this.o) ? "true" : "false"));
        originalSensorTuplesForMainNN.add(new AITuple("robotinfo", "TURNEDON", wm.OnorOff(this.o) ? "true" : "false"));
        originalSensorTuplesForMainNN.add(new AITuple("robotinfo", "XCOORD", wm.XCoord(this.o)));
        originalSensorTuplesForMainNN.add(new AITuple("robotinfo", "YCOORD", wm.YCoord(this.o)));
        originalSensorTuplesForMainNN
                .add(new AITuple("taskinfo", "HOLDING_DELIVERY", wm.isdeliveryheld(this.o) ? "true" : "false"));
        originalSensorTuplesForMainNN.add(new AITuple("taskinfo", "ROOM", wm.getroomtodeliver(this.o)));

        System.out.println("Original Sensor Tuples (for MainNN): " + originalSensorTuplesForMainNN.size() + " -> "
                + originalSensorTuplesForMainNN);

        AITuple roomSensorTuple = null;
        for (AITuple t : originalSensorTuplesForMainNN) {
            if ("ROOM".equalsIgnoreCase(t.tag) && t.type == 'i') {
                roomSensorTuple = t;
                break;
            }
        }
        if (roomSensorTuple != null && roomSensorTuple.iValue != -1) {
            // Create the AITuple in the format postProcessMainNNOutput would have for META
            AITuple roomFactForMeta = new AITuple("Fact", "ROOM", roomSensorTuple.iValue); // Type 'i'
            allCurrentFacts.add(roomFactForMeta); // Add directly to allCurrentFacts
            System.out.println("DEBUG: Directly added ROOM fact for META: " + roomFactForMeta);
        }

        // --- Step 2: Main State Classifier NN (This is the primary replacement for
        // Classification.java) ---
        if (this.loadedMainNN != null) {
            ArrayList<AITuple> mainNNGeneratedFacts = this.loadedMainNN.think(0, originalSensorTuplesForMainNN);
            System.out.println("DEBUG: MainNN Raw Output Facts: " + mainNNGeneratedFacts); // <--- ADD THIS LINE

            ArrayList<AITuple> mainNNProcessedFacts = postProcessMainNNOutput(mainNNGeneratedFacts,
                    originalSensorTuplesForMainNN);

            allCurrentFacts.addAll(mainNNProcessedFacts);
            System.out.println(
                    "MainNN Processed/Derived Facts: " + mainNNProcessedFacts.size() + " -> " + mainNNProcessedFacts);
        } else {
            System.err.println(
                    "Prometheus CRITICAL: Main State Classifier NN (loadedMainNN) not loaded! Fact generation will be incomplete.");
            // Consider a fallback or error state if mainNN is essential
            // For now, execution will continue with fewer facts if other NNs load.
        }

        // --- Step 3: Lidar NN Processing & Fact Generation ---
        double[] lidarRawDistances = this.wm.lidar(this.o); // Get Lidar data
        double lidarForwardRawDistanceForCamera = -1.0; // Initialize for camera context

        if (this.loadedLidarNN != null && lidarRawDistances != null && lidarRawDistances.length == 8) {
            int robotForwardAbsSectorIndex = -1;
            if ("north".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 2;
            else if ("east".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 0;
            else if ("south".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 6;
            else if ("west".equalsIgnoreCase(robotOrientation))
                robotForwardAbsSectorIndex = 4;

            if (robotForwardAbsSectorIndex != -1) {
                lidarForwardRawDistanceForCamera = lidarRawDistances[robotForwardAbsSectorIndex];
            }

            double[] lidarProbabilities = this.loadedLidarNN.predictFreeSpace(lidarRawDistances);
            ArrayList<AITuple> lidarDerivedFacts = generateLidarFacts(lidarProbabilities, robotOrientation);
            allCurrentFacts.addAll(lidarDerivedFacts); // Add to the main fact list
            System.out.println("Lidar Derived Facts: " + lidarDerivedFacts.size() + " -> " + lidarDerivedFacts);
        } else {
            System.err.println(
                    "Prometheus: Lidar NN not loaded or invalid raw Lidar data. Skipping Lidar fact generation.");
        }

        // --- Step 4: Camera NN Processing & Fact Generation ---
        if (this.loadedCameraNN != null && this.o.robot != null) {
            Color dominantColor = this.wm.cameraRevampDominantColor(this.o);
            String perceivedColorLabel = this.wm.cameraRevampLabel(this.o, dominantColor);
            double r_norm = dominantColor.getRed() / 255.0;
            double g_norm = dominantColor.getGreen() / 255.0;
            double b_norm = dominantColor.getBlue() / 255.0;
            double[] cameraLabelOneHot = this.o.robot.createOneHotColorVector(perceivedColorLabel);

            double[] cameraNNRawInputFeatures = combineCameraFeatures(r_norm, g_norm, b_norm, cameraLabelOneHot);
            double[] cameraProbabilities = this.loadedCameraNN.predictObjectType(cameraNNRawInputFeatures);

            ArrayList<AITuple> cameraDerivedFacts = generateCameraFacts(cameraProbabilities,
                    lidarForwardRawDistanceForCamera);
            allCurrentFacts.addAll(cameraDerivedFacts); // Add to the main fact list
            System.out.println("Camera Derived Facts: " + cameraDerivedFacts.size() + " -> " + cameraDerivedFacts);
        } else {
            System.err.println(
                    "Prometheus: Camera NN not loaded or robot instance missing. Skipping Camera fact generation.");
        }

        // --- Optional: Data Logging for Training Specialized NNs ---
        // This section should only be active if you are actively generating training
        // data
        // for LidarFreeSpacePredictor and CameraObjectIdentifier.
        // Oce already trained, can comment this out.
        if (loggersInitialized && this.o.robot != null) {
            // LIDAR DATA LOGGING
            if (lidarRawDistances != null && lidarRawDistances.length > 0 && lidarDataLogger != null) {
                double[] lidarGroundTruth = this.o.robot.generateLidarGroundTruth(this.wm, this.o,
                        this.wm.getAllWorldObjects(), lidarRawDistances);
                lidarDataLogger.println("Input: " + formatDoubleArrayForLog(lidarRawDistances) +
                        " Output: " + formatDoubleArrayForLog(lidarGroundTruth));
                lidarDataLogger.flush(); // Ensure data is written out
            }
            // CAMERA DATA LOGGING
            if (this.loadedCameraNN != null && this.o.robot != null && cameraDataLogger != null) { // Check if camera
                                                                                                // processing was
                                                                                                // attempted
                // Re-derive cameraNNRawInputFeatures or ensure it's passed down if needed here
                // For simplicity, I am assuming cameraNNRawInputFeatures variable from step 4
                // might not be in perfect scope here.
                // The data logging was already present in your pasted code, I'm just putting it
                // under this conditional block.
                Color dominantColorForLog = this.wm.cameraRevampDominantColor(this.o); // Redundant call, optimize if
                                                                                    // performance critical
                String perceivedColorLabelForLog = this.wm.cameraRevampLabel(this.o, dominantColorForLog);
                double r_norm_log = dominantColorForLog.getRed() / 255.0;
                double g_norm_log = dominantColorForLog.getGreen() / 255.0;
                double b_norm_log = dominantColorForLog.getBlue() / 255.0;
                double[] cameraLabelOneHot_log = this.o.robot.createOneHotColorVector(perceivedColorLabelForLog);
                double[] cameraNNRawInputFeatures_log = combineCameraFeatures(r_norm_log, g_norm_log, b_norm_log,
                        cameraLabelOneHot_log);
                double[] cameraGroundTruth_log = this.wm.getCameraGroundTruth(this.o);
                cameraDataLogger.println("Input: " + formatDoubleArrayForLog(cameraNNRawInputFeatures_log) +
                        " Output: " + formatDoubleArrayForLog(cameraGroundTruth_log));
                cameraDataLogger.flush(); // Ensure data is written out
            }
        }
        // --- End Data Logging Block ---

        // --- META Initialization & Old Classification.java Handling ---
        if (this.starting == 0) { // First time think() is called, or if meta needs re-init
            if (this.meta == null) {
                System.out.println("Prometheus think: Initializing META controller...");
                ArrayList<Goal> goals = this.knn.think("$NIL");
                if (goals != null && !goals.isEmpty()) {
                    try {
                        this.meta = new META(goals);
                        System.out.println("Prometheus think: META controller initialized successfully.");
                    } catch (Exception e) {
                        System.err.println("Prometheus think: ERROR during META initialization: " + e.getMessage());
                        e.printStackTrace();
                        // If META is critical, you might want to throw an exception here to stop
                        // throw new Exception("Fatal error: META could not be initialized.", e);
                        // For now, meta will remain null, and downstream checks should handle it.
                    }
                } else {
                    System.err.println("Prometheus think: KNN returned null/empty initial goals. META cannot be initialized.");
                    // throw new Exception("Cannot proceed, META could not be initialized from KNN goals.");
                }
            }
            this.starting = 1; // Mark that first-time setup has been attempted
        }
    
        // --- Update META's internal model ALWAYS if meta exists ---
        if (this.meta != null) {
            try {
                this.meta.modeler(allCurrentFacts); // Pass AITuples
            } catch (Exception e) {
                System.err.println("Prometheus think: ERROR during meta.modeler(): " + e.getMessage());
                e.printStackTrace();
                // Decide how to proceed. Maybe set a "meta_error" flag.
            }
        } else {
            System.err.println("Prometheus think: META is null, skipping modeler update and target direction facts.");
        }


        // --- Step X: Generate Direction-to-Target Facts (if applicable) ---
        // This should happen AFTER meta.modeler() if modeler updates map state used by
        // getDeliveryTargetCoordinates
        // OR, if META is initialized and we have a delivery goal, we can calculate it.
        // Let's assume META has been initialized (e.g., in constructor or first think
        // cycle)
        // and its internal 'room' and 'map' are up-to-date from the *previous* cycle's
        // modeler call,
        // or modeler is called early in this cycle.
        // For now, let's call it before deduplication and KNN.

        // --- Step X: Generate Direction-to-Target Facts (if applicable) ---
        if (this.meta != null && this.meta.getActive_goal() != null && // USE GETTER
                this.meta.getRoom() != -1 && this.meta.getMap() != null) { // USE GETTERS

            int currentRobotCol = this.o.xCoord;
            int currentRobotRow = this.o.yCoord;
            // robotOrientation string is already available

            // Call the getter for map, then the method on the map object
            int[] targetMapIndices = this.meta.getMap().getDeliveryTargetCoordinates(); // USE GETTER

            if (targetMapIndices != null) {
                int targetRow = targetMapIndices[0];
                int targetCol = targetMapIndices[1];

                ArrayList<AITuple> targetDirFacts = calculateRelativeDirectionToTarget(
                        currentRobotCol, currentRobotRow, robotOrientation,
                        targetCol, targetRow);
                allCurrentFacts.addAll(targetDirFacts);
                System.out.println("DEBUG Prometheus: Added Target Direction Facts: " + targetDirFacts);
            } else {
                System.out.println("DEBUG Prometheus: Could not get target coordinates for current delivery room "
                        + this.meta.getRoom()); // USE GETTER
            }
        }

    

        // --- Remove calls to old Classification.java since mainNN replaces it ---
        // old line: ai_tuples = this.classification.functions(tuples);
        // 'tuples' was originalSensorTuplesForMainNN.
        // 'ai_tuples' was then used for KNN/ES/META.
        // Now, 'allCurrentFacts' (which includes mainNNFacts) should be used.
        // So, the line `ai_tuples = this.classification.functions(tuples);` should be
        // REMOVED
        // since loadedMainNN is doing its job.

        // --- Deduplicate all collected facts ---
        ArrayList<AITuple> uniqueFacts = new ArrayList<>();
        Set<String> factSignatures = new HashSet<>(); // Using toString for signature
        for (AITuple factTuple : allCurrentFacts) {
            if (factTuple != null && factSignatures.add(factTuple.toString())) {
                uniqueFacts.add(factTuple);
            }
        }
        allCurrentFacts = uniqueFacts;
        System.out.println(
                "All Combined & Unique Facts for Reasoning: " + allCurrentFacts.size() + " -> " + allCurrentFacts);

        // --- Step 5: Feed combined facts to KNN (KNN) ---
        ArrayList<Rule> rules = this.knn.think(depth, allCurrentFacts); // KNN uses the full fact list
        System.out.println("KNN retrieved " + (rules != null ? rules.size() : 0) + " rules.");

        // --- Step 6: Expert System Processing (ES) ---
        ArrayList<String> esFactStrings = this.es.parseAITuple(allCurrentFacts);

        ArrayList<String> esRecommendations = this.es.think(esFactStrings, rules);
        System.out.println("ES recommendations: " + esRecommendations);

        AITuple final_cmd = null;
        boolean demoActionPrioritized = false;

        if (this.meta == null) { // Defensive check, should be caught earlier
            throw new IllegalStateException("META controller is not initialized before use in think method.");
        }

        // --- Step 7.1: Check for specific demo actions based on ES recommendations ---
        // --- Prioritized Action Selection for Demonstration ---
        if (esRecommendations != null && !esRecommendations.isEmpty()) {
            // Define the exact string outputs from your NEW ES rules, matching ES's Clause.toString() for actions
            // It's CRUCIAL these strings EXACTLY match what appears in your 'esRecommendations' list from the log.
            String esActionForward15 = "#FORWARD[15] []"; // Example, adjust if your ES outputs differently
            String esActionForward10 = "#FORWARD[10] []";
            String esActionForward5  = "#FORWARD[5] []";
            String esActionTurnLeft  = "#TURN[270] []";
            String esActionTurnRight = "#TURN[90] []";
            String esActionTurnAround= "#TURN[180] []";
            String esActionReverse5  = "#REVERSE[5] []";
            String esActionReverse10 = "#REVERSE[10] []";
            // Add any other specific action strings your NEW demo rules might output

            // --- Prioritize actions driven by new Lidar/Camera perceptions ---

            // Scenario 1: Lidar says FORWARD is CLEAR, and ES recommends a FORWARD action from a Lidar rule
            if (factsContainsTag(allCurrentFacts, "$LIDAR_CLEAR_FORWARD")) {
                if (esRecommendations.contains(esActionForward15)) {
                    final_cmd = stringToTuple(esActionForward15); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Lidar): Path Clear, ES suggested FORWARD[15] -> Taking it.");
                } else if (esRecommendations.contains(esActionForward10) && !demoActionPrioritized) {
                    final_cmd = stringToTuple(esActionForward10); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Lidar): Path Clear, ES suggested FORWARD[10] -> Taking it.");
                } else if (esRecommendations.contains(esActionForward5) && !demoActionPrioritized) {
                    final_cmd = stringToTuple(esActionForward5); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Lidar): Path Clear, ES suggested FORWARD[5] -> Taking it.");
                }
            }

            // Scenario 2: Lidar says FORWARD is BLOCKED, side is CLEAR, and ES recommends a relevant TURN
            if (!demoActionPrioritized && factsContainsTag(allCurrentFacts, "$LIDAR_BLOCKED_FORWARD")) {
                if (factsContainsTag(allCurrentFacts, "$LIDAR_CLEAR_RIGHT") && esRecommendations.contains(esActionTurnRight)) {
                    final_cmd = stringToTuple(esActionTurnRight); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Lidar): FWD Blocked, Right Clear, ES suggested TURN[90] -> Taking it.");
                } else if (factsContainsTag(allCurrentFacts, "$LIDAR_CLEAR_LEFT") && esRecommendations.contains(esActionTurnLeft) && !demoActionPrioritized) {
                    final_cmd = stringToTuple(esActionTurnLeft); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Lidar): FWD Blocked, Left Clear, ES suggested TURN[270] -> Taking it.");
                }
                // Fallback if specific side clear turn not found, but a general turn was recommended due to block
                else if (esRecommendations.contains(esActionTurnRight) && !demoActionPrioritized ) {
                    final_cmd = stringToTuple(esActionTurnRight); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Lidar): FWD Blocked, ES suggested TURN[90] (fallback) -> Taking it.");
                } else if (esRecommendations.contains(esActionTurnLeft) && !demoActionPrioritized) {
                    final_cmd = stringToTuple(esActionTurnLeft); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Lidar): FWD Blocked, ES suggested TURN[270] (fallback) -> Taking it.");
                }
            }

            // Scenario 3: Camera sees WALL IS CLOSE, and ES recommends REVERSE
            if (!demoActionPrioritized && factsContainsTag(allCurrentFacts, "$CAMERA_WALL_IS_CLOSE")) {
                if (esRecommendations.contains(esActionReverse10)) {
                    final_cmd = stringToTuple(esActionReverse10); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Camera): Wall IS CLOSE, ES suggested REVERSE[10] -> Taking it.");
                } else if (esRecommendations.contains(esActionReverse5) && !demoActionPrioritized) { // If there's a REVERSE[5] rule
                    final_cmd = stringToTuple(esActionReverse5); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Camera): Wall IS CLOSE, ES suggested REVERSE[5] -> Taking it.");
                }
            }

            // Scenario 4: Camera sees OBSTACLE IS CLOSE, and ES recommends REVERSE
            if (!demoActionPrioritized && factsContainsTag(allCurrentFacts, "$CAMERA_OBSTACLE_IS_CLOSE")) {
                if (esRecommendations.contains(esActionReverse5)) { // Assuming rule CAMERA_DEMO_AVOID_CLOSE_OBSTACLE outputs #REVERSE[5]
                    final_cmd = stringToTuple(esActionReverse5); demoActionPrioritized = true;
                    System.out.println("Prometheus Demo (Camera): Obstacle IS CLOSE, ES suggested REVERSE[5] -> Taking it.");
                }
            }
            
            // Scenario 5: Camera sees CHARGER, BATTERY is EMPTY, and ES recommends FORWARD
            if (!demoActionPrioritized && 
                factsContainsTag(allCurrentFacts, "$CAMERA_DETECTS_CHARGESTATION") &&
                factsContainsTag(allCurrentFacts, "$BATTERY(EMPTY)") && // This fact comes from postProcessMainNNOutput
                (esRecommendations.contains(esActionForward5) || esRecommendations.contains(esActionForward10)) ) {
                // Prefer smaller step if both are options
                if (esRecommendations.contains(esActionForward5)) {
                    final_cmd = stringToTuple(esActionForward5);
                } else {
                    final_cmd = stringToTuple(esActionForward10);
                }
                demoActionPrioritized = true;
                System.out.println("Prometheus Demo (Camera): Sees Charger, Battery Empty, ES suggested FORWARD -> " + final_cmd.tag);
            }

            // You can add more scenarios for other specific Lidar/Camera facts and ES rule outputs
            // For example, if target is to the LEFT and Lidar says LEFT is clear, and ES recommends TURN LEFT
            if (!demoActionPrioritized &&
                factsContainsTag(allCurrentFacts, "$TARGET_IS_LEFT") && // Assuming you implement this
                factsContainsTag(allCurrentFacts, "$LIDAR_CLEAR_LEFT") &&
                esRecommendations.contains(esActionTurnLeft)) {
                final_cmd = stringToTuple(esActionTurnLeft); demoActionPrioritized = true;
                System.out.println("Prometheus Demo (Nav): Target LEFT, Lidar CLEAR LEFT, ES suggested TURN LEFT -> Taking it.");
            }
            if (!demoActionPrioritized &&
                factsContainsTag(allCurrentFacts, "$TARGET_IS_RIGHT") && // Assuming you implement this
                factsContainsTag(allCurrentFacts, "$LIDAR_CLEAR_RIGHT") &&
                esRecommendations.contains(esActionTurnRight)) {
                final_cmd = stringToTuple(esActionTurnRight); demoActionPrioritized = true;
                System.out.println("Prometheus Demo (Nav): Target RIGHT, Lidar CLEAR RIGHT, ES suggested TURN RIGHT -> Taking it.");
            }
        }
        // --- Step 7.2: Final Command Generation (META) if NN's not provide es does not
        // provide sufficient actions from NN's ---

        if (!demoActionPrioritized) { // If no specific demo rule was prioritized
            System.out
                    .println("Prometheus Demo: No specific NN-driven demo action prioritized, using full META logic.");
            if (this.meta == null) {
                final_cmd = this.meta.think(allCurrentFacts, esRecommendations);
                System.out.println("META final command: " + final_cmd);
            }
        }
        // AITuple final_cmd = this.meta.think(allCurrentFacts, esRecommendations); //
        // Meta uses full fact list
        System.out.println("Final Command Chosen: " + final_cmd);
        return final_cmd;
    }

    private ArrayList<AITuple> postProcessMainNNOutput(ArrayList<AITuple> mainNNBaseFacts, ArrayList<AITuple> originalSensorTuplesForContext) {
        ArrayList<AITuple> processedFacts = new ArrayList<>();
        Map<String, AITuple> sensorContext = new HashMap<>();
        for (AITuple sensorTuple : originalSensorTuplesForContext) {
            if (sensorTuple != null && sensorTuple.tag != null) {
                sensorContext.put(sensorTuple.tag.toUpperCase(), sensorTuple); // Use uppercase for robust lookup
            }
        }

        if (mainNNBaseFacts == null) {
            System.err.println("postProcessMainNNOutput: Received null list from Main NN.");
            return processedFacts; // Return empty list
        }

        for (AITuple nnBaseFact : mainNNBaseFacts) {
            if (nnBaseFact == null || nnBaseFact.tag == null) {
                System.err.println("postProcessMainNNOutput: Skipped null or malformed base fact from Main NN.");
                continue;
            }

            String baseTagFromNN = nnBaseFact.tag; // This is a tag from your facts_final_43_v2 list
            // float nnConfidence = nnBaseFact.fValue; // NN's confidence, can be used if
            // needed for thresholds

            AITuple finalFactTuple = null;
            String factCategory = "Fact"; // Default category for these processed facts

            // This switch statement translates the NN's conceptual output (baseTagFromNN)
            // into an AITuple whose .tag is for KNN and whose string form (after
            // ES.parseAITuple)
            // is for your ES rules and META.modeler.
            switch (baseTagFromNN) {
                // --- Group 1: Simple Boolean Facts (No Value in ES string) ---
                // AITuple type 'x'. ES.parseAITuple will make the string just the tag.
                // KNN will use the tag directly.
                case "$AT(C)":
                case "$!AT(C)":
                case "$!DIR(C)": // Assumes ES rule is "IF $!DIR(C)" (e.g., not generally facing charger)
                case "$TO_LEFT(C)":
                case "$TO_RIGHT(C)":
                case "$BEHIND(C)":
                case "$!TOUCHING(OBSTACLE)": // Note: $TOUCHING(OBSTACLE) with value is handled below.
                case "$!TOUCHING(WALL)": // Note: $TOUCHING(WALL) with value is handled below.
                case "$AT(N)":
                case "$!AT(N)":
                case "$!DETECT(OBSTACLE)": // General "not detecting"
                case "$!DETECT(WALL)":
                case "$!DETECT(N)":
                case "$!DETECT(C)":
                case "$BATTERY(EMPTY)": // ES rule: IF $BATTERY(EMPTY)
                case "$!BATTERY(EMPTY)":
                case "$BATTERY(FULL)":
                case "$!BATTERY(FULL)":
                case "$PLUGGED":
                case "$!PLUGGED":
                case "$HOLDING_DELIVERY":
                case "$!HOLDING_DELIVERY":
                case "$WAITING":
                    finalFactTuple = new AITuple(factCategory, baseTagFromNN);
                    break;

                // --- Group 2: Facts that are Predicate(Term) for ES ---
                // AITuple type 's'. ES.parseAITuple -> "PREDICATE(TERM_STRING)"
                // Clause.java parses to predicate="PREDICATE", terms=["TERM_STRING"]
                case "$TOUCHING(OBSTACLE)": // NN output tag might be this full string
                    finalFactTuple = new AITuple(factCategory, "$TOUCHING", "OBSTACLE");
                    break;
                case "$TOUCHING(WALL)": // NN output tag might be this full string
                    finalFactTuple = new AITuple(factCategory, "$TOUCHING", "WALL");
                    break;

                // --- Group 3: Facts that need a specific value from sensors for ES/META ---
                // AITuple type 'i' or 's'. ES.parseAITuple -> "TAG(VALUE)"
                // KNN uses the base TAG part.
                case "$DETECT(OBSTACLE)": // NN signals general obstacle detection
                case "$OBSTACLE": // NN might signal general obstacle concept
                    AITuple irObs = sensorContext.get("INFRARED");
                    if (irObs != null && irObs.type == 'i' && irObs.iValue > 0 && irObs.iValue <= 100) { // Valid IR
                                                                                                        // range
                        // ES Rule: $OBSTACLE(<x>)
                        // KNN Tag: $OBSTACLE
                        finalFactTuple = new AITuple(factCategory, "$OBSTACLE", irObs.iValue); // type 'i'
                    } else {
                        // Fallback if no good IR, but NN detected it conceptually
                        finalFactTuple = new AITuple(factCategory, "$DETECT(OBSTACLE)"); // type 'x', matches
                                                                                        // $!DETECT(OBSTACLE) sibling
                    }
                    break;

                case "$DETECT(WALL)": // NN signals general wall detection
                case "$WALL": // NN might signal general wall concept
                    AITuple irWall = sensorContext.get("INFRARED");
                    if (irWall != null && irWall.type == 'i' && irWall.iValue > 0 && irWall.iValue <= 100) {
                        // ES Rule: $WALL(<x>)
                        // KNN Tag: $WALL
                        finalFactTuple = new AITuple(factCategory, "$WALL", irWall.iValue); // type 'i'
                    } else {
                        finalFactTuple = new AITuple(factCategory, "$DETECT(WALL)"); // type 'x'
                    }
                    break;

                case "$DETECT(N)": // NN signals general Nurse detection
                case "$NURSE": // NN might signal general Nurse concept
                    AITuple irNurse = sensorContext.get("INFRARED");
                    if (irNurse != null && irNurse.type == 'i' && irNurse.iValue > 0 && irNurse.iValue <= 100) {
                        // ES Rule might be $NURSE(<x>) or use $DETECT(N)
                        // KNN Tag: $NURSE or $DETECT(N)
                        finalFactTuple = new AITuple(factCategory, "$NURSE", irNurse.iValue); // type 'i' ->
                                                                                            // "$NURSE(dist)"
                    } else {
                        finalFactTuple = new AITuple(factCategory, "$DETECT(N)"); // type 'x'
                    }
                    break;

                case "$DETECT(C)": // NN signals general Charger detection
                case "$CHARGESTATION": // NN might signal general Charger concept
                    AITuple irCharger = sensorContext.get("INFRARED");
                    if (irCharger != null && irCharger.type == 'i' && irCharger.iValue > 0 && irCharger.iValue <= 100) {
                        // ES Rule might be $CHARGESTATION(<x>) or use $DETECT(C)
                        // KNN Tag: $CHARGESTATION or $DETECT(C)
                        finalFactTuple = new AITuple(factCategory, "$CHARGESTATION", irCharger.iValue); // type 'i' ->
                                                                                                        // "$CHARGESTATION(dist)"
                    } else {
                        // If the rule is just "IF $DETECT(C)" (type x from above handles this)
                        // This case provides a valued alternative if distance is available.
                        // If this else is hit, it means main NN mentioned $DETECT(C) or $CHARGESTATION
                        // but we don't have a good IR reading. The type 'x' from Group 1 might be
                        // preferred here.
                        // Let's ensure $DETECT(C) is type 'x' if no distance.
                        if (baseTagFromNN.equals("$DETECT(C)")) { // If the NN explicitly said $DETECT(C) (boolean)
                            finalFactTuple = new AITuple(factCategory, "$DETECT(C)"); // Type 'x' as per Group 1
                        } else { // If NN said $CHARGESTATION (concept)
                            finalFactTuple = new AITuple(factCategory, "$CHARGESTATION"); // Type 'x'
                        }
                    }
                    break;

                case "BATTERY": // NN signals BATTERY concept is relevant
                    AITuple batterySensor = sensorContext.get("BATTERY");
                    if (batterySensor != null && batterySensor.type == 'i') {
                        // KNN Tag: BATTERY
                        // META expects to parse "BATTERY(value)"
                        finalFactTuple = new AITuple(factCategory, "BATTERY", batterySensor.iValue); // type 'i'
                    } else {
                        finalFactTuple = new AITuple(factCategory, "BATTERY"); // type 'x', fallback
                    }
                    break;

                case "ROOM": // NN signals ROOM concept is relevant
                    AITuple roomSensor = sensorContext.get("ROOM");
                    if (roomSensor != null && roomSensor.type == 'i' && roomSensor.iValue != -1) { // -1 might mean no
                                                                                                // room
                        // KNN Tag: ROOM
                        // META expects to parse "ROOM(value)"
                        finalFactTuple = new AITuple(factCategory, "ROOM", roomSensor.iValue); // type 'i'
                    } else {
                        finalFactTuple = new AITuple(factCategory, "ROOM"); // type 'x', fallback
                    }
                    break;

                // --- Group 4: Facts where the NN tag IS the full string ES/META expects (type
                // 'x') ---
                // Example: DIR(EAST), DIR(NORTH), etc. from facts_final_43_v2
                // META.modeler parses these directly.
                // KNN Node TAG would be "DIR(EAST)".
                case "DIR(EAST)":
                case "DIR(NORTH)":
                case "DIR(WEST)":
                case "DIR(SOUTH)":
                    finalFactTuple = new AITuple(factCategory, baseTagFromNN); // Type 'x'
                    break;

                case "ROBOTCOORD": // NN signals ROBOTCOORD concept
                    AITuple xSensor = sensorContext.get("XCOORD");
                    AITuple ySensor = sensorContext.get("YCOORD");
                    if (xSensor != null && ySensor != null && xSensor.type == 'i' && ySensor.type == 'i') {
                        // KNN Tag: "ROBOTCOORD"
                        // META.modeler expects "ROBOTCOORD(x,y)"
                        // So, we make the tag itself "ROBOTCOORD(x,y)" and type 'x'
                        finalFactTuple = new AITuple(factCategory,
                                "ROBOTCOORD(" + xSensor.iValue + "," + ySensor.iValue + ")"); // Type 'x'
                    } else {
                        finalFactTuple = new AITuple(factCategory, "ROBOTCOORD"); // Fallback, type 'x'
                    }
                    break;

                // This specific one "$DIR(C)" from your ES rules seems to be a boolean "facing
                // charger"
                // It's already handled in Group 1 if nnPredictedTag is exactly "$DIR(C)"
                // No further action needed here unless facts_final_43_v2 has a different base
                // tag for it.

                default:
                    // For any tags from facts_final_43_v2 not explicitly handled above,
                    // assume they are boolean-like concepts for ES/KNN.
                    System.out.println("Warning: MainNN fact '" + baseTagFromNN
                            + "' using default post-processing (type 'x', tag as is).");
                    finalFactTuple = new AITuple(factCategory, baseTagFromNN); // Type 'x'
                    break;
            }
            processedFacts.add(finalFactTuple);
        }
        return processedFacts;
    }

    /**
     * Calculates the general relative direction from the robot to a target point.
     * Outputs simple facts like $TARGET_IS_FORWARD, $TARGET_IS_LEFT, etc.
     * Assumes standard screen/array coordinates where (0,0) is top-left,
     * X increases to the right (columns), Y increases downwards (rows).
     * Assumes robot orientation "north" is -Y, "east" is +X, "south" is +Y, "west"
     * is -X.
     *
     * @param robotCol         Current column (X-like) coordinate of the robot.
     * @param robotRow         Current row (Y-like) coordinate of the robot.
     * @param robotOrientation String ("north", "east", "south", "west").
     * @param targetCol        Target column (X-like) coordinate.
     * @param targetRow        Target row (Y-like) coordinate.
     * @return ArrayList of AITuples representing the relative direction. Usually
     *         one fact.
     */
    private ArrayList<AITuple> calculateRelativeDirectionToTarget(int robotCol, int robotRow, String robotOrientation,
            int targetCol, int targetRow) {

        ArrayList<AITuple> facts = new ArrayList<>();
        String factCategory = "NavContext"; // Category for these navigational context facts

        // Calculate vector from robot to target in world coordinates
        double deltaCol = targetCol - robotCol; // Change in X (columns)
        double deltaRow = targetRow - robotRow; // Change in Y (rows)

        // Angle of the target relative to the world's positive X-axis (East=0,
        // North=90, West=180, South=270)
        // Math.atan2(y, x)
        // For screen coordinates where Y increases downwards, the y-component for atan2
        // is often (targetY - robotY) or deltaRow.
        // If we want standard math angles (0=East, 90=North), and our grid Y increases
        // downwards,
        // then a positive deltaRow (target is below robot) means a negative Y in math,
        // and a negative deltaRow (target is above robot) means a positive Y in math.
        // So we use -deltaRow for the y-component of atan2.
        double angleToTargetWorldRad = Math.atan2(-deltaRow, deltaCol);
        double angleToTargetWorldDeg = Math.toDegrees(angleToTargetWorldRad);
        if (angleToTargetWorldDeg < 0) {
            angleToTargetWorldDeg += 360.0; // Normalize to 0-359.9 degrees
        }

        // Robot's current absolute orientation in degrees (East=0, North=90, West=180,
        // South=270)
        double robotAbsoluteAngleDeg = 0;
        if ("east".equalsIgnoreCase(robotOrientation))
            robotAbsoluteAngleDeg = 0;
        else if ("north".equalsIgnoreCase(robotOrientation))
            robotAbsoluteAngleDeg = 90;
        else if ("west".equalsIgnoreCase(robotOrientation))
            robotAbsoluteAngleDeg = 180;
        else if ("south".equalsIgnoreCase(robotOrientation))
            robotAbsoluteAngleDeg = 270;
        else {
            System.err.println("calculateRelativeDirectionToTarget: Unknown robot orientation: " + robotOrientation);
            return facts; // No direction facts if orientation unknown
        }

        // Relative angle: (Angle to Target in World) - (Robot's Angle in World)
        double relativeAngleDeg = angleToTargetWorldDeg - robotAbsoluteAngleDeg;

        // Normalize relativeAngleDeg to be between -180 (exclusive) and +180
        // (inclusive)
        // This range makes it easier to define sectors around the robot's nose (0
        // degrees relative)
        while (relativeAngleDeg <= -180.0)
            relativeAngleDeg += 360.0;
        while (relativeAngleDeg > 180.0)
            relativeAngleDeg -= 360.0;

        String relativeDirectionTag = null;
        // Define angular sectors for relative directions (robot's nose is 0 degrees
        // relative)
        // These sectors are 45 degrees wide.
        if (relativeAngleDeg >= -22.5 && relativeAngleDeg <= 22.5) {
            relativeDirectionTag = "$TARGET_IS_FORWARD";
        } else if (relativeAngleDeg > 22.5 && relativeAngleDeg <= 67.5) {
            relativeDirectionTag = "$TARGET_IS_FORWARD_RIGHT";
        } else if (relativeAngleDeg > 67.5 && relativeAngleDeg <= 112.5) {
            relativeDirectionTag = "$TARGET_IS_RIGHT";
        } else if (relativeAngleDeg > 112.5 && relativeAngleDeg <= 157.5) {
            relativeDirectionTag = "$TARGET_IS_REAR_RIGHT";
        } else if (relativeAngleDeg > 157.5 || relativeAngleDeg <= -157.5) { // Handles wrap-around for BEHIND
            relativeDirectionTag = "$TARGET_IS_BEHIND";
        } else if (relativeAngleDeg > -157.5 && relativeAngleDeg <= -112.5) { // e.g., -150 is REAR_LEFT
            relativeDirectionTag = "$TARGET_IS_REAR_LEFT";
        } else if (relativeAngleDeg > -112.5 && relativeAngleDeg <= -67.5) { // e.g., -90 is LEFT
            relativeDirectionTag = "$TARGET_IS_LEFT";
        } else if (relativeAngleDeg > -67.5 && relativeAngleDeg <= -22.5) { // e.g., -45 is FORWARD_LEFT
            relativeDirectionTag = "$TARGET_IS_FORWARD_LEFT";
        }

        if (relativeDirectionTag != null) {
            facts.add(new AITuple(factCategory, relativeDirectionTag)); // Type 'x'
            System.out.println("DEBUG NavContext: Robot at (col=" + robotCol + ",row=" + robotRow + ") facing "
                    + robotOrientation +
                    ", Target at (col=" + targetCol + ",row=" + targetRow + "). Relative Angle: "
                    + String.format(Locale.US, "%.1f", relativeAngleDeg) +
                    " deg -> " + relativeDirectionTag);
        } else {
            // This should ideally not be reached if the angle ranges cover all
            // possibilities.
            System.err.println(
                    "calculateRelativeDirectionToTarget: Could not determine relative direction for relative angle "
                            + relativeAngleDeg);
        }
        return facts;
    }

    private String formatDoubleArrayForLog(double[] array) {
        if (array == null)
            return "[]";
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

}