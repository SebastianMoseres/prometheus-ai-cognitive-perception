import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;

import BasicAI.AIProcedure;
import BasicAI.AISometimesRandom;
import ExpertSystem.ES;

// Class Robot is a member of Class WorldObject
// Therefore, Robot contains those special parameters specific to Robot
// Parameters that Robots have in common to "regular" objects are stored in WorldObject
public class Robot {
    // Parameters for ModelView
    String displayType;
    int startX, startY, endX, endY;
    private boolean painted;
    private boolean turned_on = true;

    // State parameters
    private int battery = 100;
    private boolean plugged = false;
    private boolean holding_delivery;

    private ArrayList<String> delivery_list = null;

    // Parameters for sensor emitter
    int sEndX, sEndY, offsetX = 0, offsetY = 0;

    // Parameters for BasicAI.AI
    Prometheus prometheus;
    AIProcedure ai;
    private String knowledgeBaseFilename;
    public String aiType;
    public int room_to_deliver;
    public String ID;

    private Random random;

    public boolean done; //used by the woldview simulation to know when to shut down the simulation

    // Methods

    Robot(String aiType, String knowledgeBaseFilename, String ID, boolean think2) throws Exception {
        this.displayType = "n/a";
        this.startX = 0;
        this.startY = 0;
        this.endX = 0;
        this.endY = 0;
        this.painted = false;
        this.aiType = aiType;
        this.room_to_deliver = -1;
        this.ID = ID;
        this.done = false;

        this.random = new Random();

        if (aiType.equals("sometimesRandom")) {
            // System.out.println("in Robot constructor: sometimesRandom");
            this.ai = new AISometimesRandom(4, "#FORWARD", 10);
        } else if (aiType.equals("es")) {
            // System.out.println("in Robot constructor: ES");
            this.knowledgeBaseFilename = knowledgeBaseFilename;
            this.ai = new ES(this.knowledgeBaseFilename);
        } else if (aiType.equals("prometheus")) {
            // System.out.println("in Robot constructor:prometheus");
            this.prometheus = new Prometheus(think2);
        } else
            throw new Exception("Robot BasicAI.AI not defined, says: " + aiType);
    }

    public void tasks_accomplished() {
        this.done=true;
        //if the robot is done, we make sure to save its state
        //since it will shut down to not waste battery
        this.prometheus.meta.state_saver();
    }

    private void setSensorDisplay(String type, int x1, int y1, int x2, int y2) {
        this.displayType = type;
        this.startX = x1;
        this.startY = y1;
        this.endX = x2;
        this.endY = y2;
        this.painted = false;
    }

    public boolean testAndSetSensorDisplayFlag() {
        boolean result = this.painted;
        this.painted = !this.painted;
        return result;
    }

////////////////// Seb Made Changes //////////////////


    // Helper for adding noise (keep as is)
    private double addNoise(double measurement, double noiseStdDev) {
        return measurement + random.nextGaussian() * noiseStdDev;
    }

    /**
     * Simulates a 360-degree Lidar sensor.
     * Casts a specified number of beams evenly spaced around the robot.
     *
     * @param wm The world model.
     * @param wo The robot's world object.
     * @return Array of distance measurements for each beam, starting from angle 0 (East) and going counter-clockwise.
     */
    public double[] lidarSensor(WorldModel wm, WorldObject wo) {
        // --- Sensor Parameters (Configurable) ---
        int numBeams = 8;          // <<< How many beams for the full 360 degrees? (e.g., 8 beams = 45deg spacing)
        int maxDistance = 50;      // <<< Increased max distance? Lidar often sees further.
        double distanceNoiseStdDevFactor = 0.05; // Noise factor (e.g., 5% of distance)
        // -----------------------------------------

        double[] distances = new double[numBeams];
        if (numBeams <= 0) {
            return distances; // Return empty array if no beams
        }

        double angleIncrement = 360.0 / numBeams; // Calculate spacing for 360 degrees
        double robotCenterX = getRobotCenterX(wo);
        double robotCenterY = getRobotCenterY(wo);

        for (int i = 0; i < numBeams; i++) {
            // Calculate the absolute angle for this beam (0 = East, 90 = North, etc.)
            double currentAbsoluteAngle = i * angleIncrement;

            // Cast ray from robot center at this absolute angle
            distances[i] = castLidarRay(wm, wo, robotCenterX, robotCenterY, currentAbsoluteAngle, maxDistance);
            // Add noise
            distances[i] = addNoise(distances[i], distanceNoiseStdDevFactor * distances[i]);
            // Clamp distance
            distances[i] = Math.min(distances[i], maxDistance);
        }
        // System.out.println("DEBUG 360 Lidar Distances: " + Arrays.toString(distances)); // Optional
        return distances;
    }

    /**
     * Casts a single Lidar ray from a start point at a given angle.
     * (Keep the revised version from the previous response - it starts from center)
     *
     * @param wm WorldModel
     * @param self The robot object doing the sensing (to avoid self-collision)
     * @param startX Starting X coordinate (e.g., robot center)
     * @param startY Starting Y coordinate (e.g., robot center)
     * @param angle Angle in degrees (0=East, 90=North)
     * @param maxDistance Maximum distance to cast
     * @return Measured distance to the first hit, or maxDistance if no hit.
     */
    private double castLidarRay(WorldModel wm, WorldObject self, double startX, double startY, double angle, int maxDistance) {
        double rad = Math.toRadians(angle);
        double cosAngle = Math.cos(rad); // Cosine for X direction
        // IMPORTANT: Verify Y-axis direction in your wm.model array!
        // Using -sin(rad) assuming Y increases DOWNWARDS.
        double sinAngle = -Math.sin(rad); // Sine for Y direction
        double stepSize = 1; // Smaller step size
        double currentX = startX;
        double currentY = startY;
        double distance = 0;

        while (distance < maxDistance) {
            // currentX += stepSize * cosAngle;
            // currentY += stepSize * sinAngle;
            // distance += stepSize;

            int gridX = (int) Math.round(currentX);
            int gridY = (int) Math.round(currentY);

            // 1. Check Bounds
            if (gridX < 0 || gridX >= wm.model.length || gridY < 0 || gridY >= wm.model[0].length) {
                return distance; // Hit boundary
            }

            // 2. Check if the point is still inside the robot's own body *after* the first step
            if ( isWithinRobot(self, currentX, currentY)) {
                currentX += stepSize * cosAngle;
                currentY += stepSize * sinAngle;
                 // If we re-enter the robot after starting outside, treat as self-collision?
                 // Or just continue until we exit again? Let's continue for now.
                 continue;
            }
            else if (wm.model[gridX][gridY].equals(wm.background)){
                currentX += stepSize * cosAngle;
                currentY += stepSize * sinAngle;
                distance += stepSize;
            }

            // 3. Check for collision with non-background in the world model
            if (!wm.model[gridX][gridY].equals(wm.background)) {
                 // Hit something external!
                 return distance;
            }
        }
        // If loop finishes, means no obstacle hit within maxDistance
        return maxDistance;
    }

    

    private double normalizeAngle360(double angle) {
        while (angle < 0) angle += 360;
        while (angle >= 360) angle -= 360;
        return angle;
    }

    // --- END: REPLACE/ADD LIDAR SENSOR SECTION ---

    private double getRobotCenterX(WorldObject wo) {
        return wo.xCoord + (wo.xEnd / 2.0); // Center X
    }
    
    private double getRobotCenterY(WorldObject wo) {
        return wo.yCoord + (wo.yEnd / 2.0); // Center Y
    }

    private boolean isWithinRobot(WorldObject wo, double x, double y) {
        // Assuming xEnd, yEnd represent width/height starting from xCoord, yCoord
        double robotEndX = wo.xCoord + wo.xEnd;
        double robotEndY = wo.yCoord + wo.yEnd;
        // Use >= and <= for inclusive check
        return x >= wo.xCoord && x <= robotEndX &&
               y >= wo.yCoord && y <= robotEndY;
    }

    private double getDirectionAngle(String direction) {
        switch (direction.toLowerCase()) {
            case "north":
                return 90;
            case "east":
                return 0;
            case "south":
                return 270;
            case "west":
                return 180;
            default:
                return 0;
        }
    }

    // Added GPS sensor: returns current (x, y) coordinates with noise
    public double[] gpsSensor(WorldObject wo) {
        double gpsNoiseStdDev = 0.5; // Adjust noise level for realism
        double gpsX = addNoise(wo.xCoord, gpsNoiseStdDev);
        double gpsY = addNoise(wo.yCoord, gpsNoiseStdDev);
        return new double[] { gpsX, gpsY };
    }

    // Added by Sebastian: Revamped camera sensor for more realistic behavior
    /**
     * Analyzes the visual data from a simulated camera sensor and maps the detected dominant color
     * to a corresponding label.
     *
     * @param wm The world model containing the environment and objects.
     * @param wo The world object representing the position and orientation of the camera sensor.
     * @return A string label corresponding to the dominant color detected by the camera.
     *
     * The method performs the following steps:
     * 1. Defines a maximum distance limit for the camera sensor's visibility.
     * 2. Samples a patch of the environment within a narrow field of view (FOV) to determine the dominant color.
     * 3. Optionally, updates the sensor display for visualization (commented out in the current implementation).
     * 4. Logs the detected color's RGB values to the console for debugging purposes.
     * 5. Maps the detected dominant color to a string label and returns it.
     */
    public String camera_revamp(WorldModel wm, WorldObject wo) {
        int distanceLimit = 50; // Maximum distance the sensor can "see"
        // Sample a patch by casting multiple rays within a narrow field of view (FOV)
        Color dominantColor = sampleCameraPatch(wm, wo, distanceLimit);
        // Optionally update the sensor display for visualization
        //setSensorDisplay("camera", wo.xCoord + offsetX, wo.yCoord + offsetY, sEndX, sEndY);
        // Map the measured color to a string label
        System.out.println("Detected Color - R:" + dominantColor.getRed() 
        + " G:" + dominantColor.getGreen() 
        + " B:" + dominantColor.getBlue());
        return mapColorToLabel(dominantColor);
    }

    // Samples multiple rays (a "patch") and returns the dominant color
    /**
     * Samples the colors within a narrow field-of-view from a given world object
     * and determines the dominant color detected within the specified distance limit.
     *
     * @param wm The world model containing the environment and background color.
     * @param wo The world object from which the sampling originates, including its direction.
     * @param distanceLimit The maximum distance to consider for sampling colors.
     * @return The dominant color detected within the field-of-view, or the background color
     *         if no other colors are detected.
     */
    public Color sampleCameraPatch(WorldModel wm, WorldObject wo, int distanceLimit) {
        int samples = 3; // e.g., 3 samples across a small field-of-view
        double fov = 10.0;
        double baseAngle = getDirectionAngle(wo.direction);
        double startAngle = baseAngle - fov / 2;
        double angleIncrement = fov / (samples - 1);

        // Map to count occurrences of colors
        java.util.Map<Color, Integer> colorCount = new java.util.HashMap<>();

        for (int i = 0; i < samples; i++) {
            double sampleAngle = startAngle + i * angleIncrement;
            // Each ray simulates a "pixel" in the camera image
            Color sampleColor = castColorRayWithPhysics(wm, wo, sampleAngle, distanceLimit);
            colorCount.put(sampleColor, colorCount.getOrDefault(sampleColor, 0) + 1);
        }

        // Determine the dominant (most frequent) color
        Color dominantColor = wm.background; // default to background color if none detected
        int maxCount = 0;
        for (java.util.Map.Entry<Color, Integer> entry : colorCount.entrySet()) {
            Color color = entry.getKey();
            // Skip background color unless it's the only option
            if (color.equals(wm.background)) continue;
    
            if (entry.getValue() > maxCount) {
                dominantColor = color;
                maxCount = entry.getValue();
            }
        }
        
        // If all samples were background, return it
        return (maxCount == 0) ? wm.background : dominantColor;
    }

    // Casts a ray at a given angle and returns the color encountered, with noise
    // added
    // Revised castColorRayWithPhysics
    private Color castColorRayWithPhysics(WorldModel wm, WorldObject self, double angle, int distanceLimit) {
        double robotCenterX = getRobotCenterX(self);
        double robotCenterY = getRobotCenterY(self);

        double currentX = robotCenterX; // START FROM CENTER
        double currentY = robotCenterY;

        double rad = Math.toRadians(angle);
        double cosAngle = Math.cos(rad);
        double sinAngle = -Math.sin(rad); // Assuming Y increases downward
        double stepSize = 1.0;
        int steps = 0; // Use distance instead of steps for clarity
        double distanceTraveled = 0.0;
        Color currentColor = wm.background;

        while (distanceTraveled < distanceLimit) {
            currentX += stepSize * cosAngle;
            currentY += stepSize * sinAngle;
            distanceTraveled += stepSize;

            int gridX = (int) Math.round(currentX);
            int gridY = (int) Math.round(currentY);

            if (gridX < 0 || gridX >= wm.model.length || gridY < 0 || gridY >= wm.model[0].length) break;

            // Only consider hits once the ray is *outside* the robot's body
            if (!isWithinRobot(self, currentX, currentY)) {
                currentColor = wm.model[gridX][gridY];
                if (!currentColor.equals(wm.background)) {
                    break; // Hit an external object
                }
            }
            // If still inside robot, or hit background, continue
        }
        return addColorNoise(currentColor);
    }

    // Adds noise to a Color by randomly adjusting its RGB components
    private Color addColorNoise(Color color) {
        int r = clamp(color.getRed() + (int)(random.nextGaussian() * 2), 0, 255);
        int g = clamp(color.getGreen() + (int)(random.nextGaussian() * 2), 0, 255);
        int b = clamp(color.getBlue() + (int)(random.nextGaussian() * 2), 0, 255);
        return new Color(r, g, b);
    }

    // Helper to ensure color components stay within valid bounds
    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    // Maps a Color to a label (e.g., "red", "yellow"); extend as needed
    public String mapColorToLabel(Color color) {
        int r = color.getRed();
        int g = color.getGreen();
        int b = color.getBlue();
    
        // Red: High red, low green/blue
        if (r > 200 && g < 50 && b < 50) return "red";
        // Yellow: High red/green, low blue
        else if (r > 200 && g > 200 && b < 50) return "yellow";
        // Green: Low red/blue, high green
        else if (g > 200 && r < 50 && b < 50) return "green";
        // Black: All channels low
        else if (r < 30 && g < 30 && b < 30) return "black";
        // Gray: Mid-range and balanced
        else if (Math.abs(r - g) < 30 && Math.abs(g - b) < 30) return "gray";
        // Background (e.g., white)
        else if (r > 240 && g > 240 && b > 240) return "background";
        else return "unknown";
    }

    /**
     * Helper to create one-hot vector for camera input label.
     * Ensure this is public or accessible from Prometheus.
     */
    public double[] createOneHotColorVector(String colorLabel) {
        // Order: {"red", "yellow", "green", "black", "gray", "background/unknown"} -> Size 6
        double[] oneHot = new double[6]; // Adjust size to match number of distinct labels
        if (colorLabel == null) { // Handle null case
            oneHot[5] = 1.0; // Default to background/unknown
            return oneHot;
        }
        switch (colorLabel.toLowerCase()) {
            case "red":      oneHot[0] = 1.0; break;
            case "yellow":   oneHot[1] = 1.0; break;
            case "green":    oneHot[2] = 1.0; break;
            case "black":    oneHot[3] = 1.0; break;
            case "gray":     oneHot[4] = 1.0; break;
            default:         oneHot[5] = 1.0; break; // background or unknown
        }
        return oneHot;
    }

    // Following methods are for creating ground truth function to train the neural network for Lidar and Camera

    /**
     * Generates the ground truth output vector for the 360-degree Lidar NN (Free Space Prediction).
     * Output reflects free space in sectors corresponding to the beams (e.g., 8 sectors for 8 beams).
     * @param wm The world model.
     * @param self The robot's own WorldObject.
     * @param allObjects List of all WorldObjects in the simulation.
     * @return double[] ground truth vector [Sector1_Free, Sector2_Free, ... SectorN_Free] (1.0 for clear, 0.0 for blocked).
     */
    // public double[] generateLidarGroundTruth(WorldModel wm, WorldObject self, ArrayList<WorldObject> allObjects, int numBeams) {
    //     if (numBeams <= 0) return new double[0];

    //     double[] lidarGT = new double[numBeams]; // Size matches number of beams/sectors
    //     double angleIncrement = 360.0 / numBeams;
    //     double checkDistance = 50.0; // How far to check for "free space"

    //     double robotCenterX = getRobotCenterX(self);
    //     double robotCenterY = getRobotCenterY(self);

    //     // Check each sector corresponding to a Lidar beam
    //     for (int i = 0; i < numBeams; i++) {
    //         double sectorCenterAngle = i * angleIncrement; // Absolute angle of the sector's center
    //         double sectorStartAngle = sectorCenterAngle - (angleIncrement / 2.0);
    //         double sectorEndAngle = sectorCenterAngle + (angleIncrement / 2.0);

    //         // Check if this sector is blocked by any object
    //         boolean blocked = isSectorBlocked360(wm, self, allObjects, robotCenterX, robotCenterY, sectorStartAngle, sectorEndAngle, checkDistance);
    //         lidarGT[i] = blocked ? 0.0 : 1.0; // 1.0 if free, 0.0 if blocked
    //     }

    //     // System.out.println("DEBUG 360 Lidar GT: " + Arrays.toString(lidarGT));
    //     return lidarGT;
    // }

    public double[] generateLidarGroundTruth(WorldModel wm, WorldObject self, 
                                        ArrayList<WorldObject> allObjects, // Keep for potential future use or hybrid
                                        double[] rawLidarDistances) { // <<< ADD rawLidarDistances as input
        int numBeams = rawLidarDistances.length;
        if (numBeams <= 0) return new double[0];

        double[] lidarGT = new double[numBeams];
        
        // Define a threshold for what the Lidar considers "hitting something close"
        // This should be less than lidarSensor's maxDistance
        double obstructionThresholdDistance = 25.0; // If Lidar beam distance is < this, sector is "blocked"
                                                    // Adjust this based on your Lidar's maxDistance and environment scale

        for (int i = 0; i < numBeams; i++) {
            // If the Lidar beam for this sector reports a distance significantly less than maxDistance,
            // consider the sector blocked for ground truth purposes.
            if (rawLidarDistances[i] < obstructionThresholdDistance) {
                lidarGT[i] = 0.0; // Blocked
            } else {
                lidarGT[i] = 1.0; // Free (or at least not immediately obstructed according to this beam)
            }
        }
        // System.out.println("DEBUG Lidar GT (from raw distances): " + Arrays.toString(lidarGT));
        return lidarGT;
    }



    /**
     * Helper method to check if a given absolute angular sector is blocked.
     * Handles angle wrapping around 360 degrees.
     */
    private boolean isSectorBlocked360(WorldModel wm, WorldObject self, ArrayList<WorldObject> allObjects,
                                    double robotX, double robotY,
                                    double sectorStartAngle, double sectorEndAngle,
                                    double checkDistance)
    {
        for (WorldObject obj : allObjects) {
            if (obj == self) continue;

            // Check corners of the object's bounding box
            int objX1 = obj.xCoord; int objY1 = obj.yCoord;
            int objX2 = obj.xCoord + obj.xEnd; int objY2 = obj.yCoord + obj.yEnd;
            int[][] corners = {{objX1, objY1}, {objX2, objY1}, {objX1, objY2}, {objX2, objY2}};

            for (int[] corner : corners) {
                double dx = corner[0] - robotX;
                double dy = corner[1] - robotY; // Assuming Y increases downwards
                double dist = Math.sqrt(dx*dx + dy*dy);

                if (dist <= checkDistance) {
                    double angleRad = Math.atan2(dy, dx);
                    double angleDeg = Math.toDegrees(angleRad);
                    double objectAngle = normalizeAngle360(angleDeg); // Normalize object angle to 0-360

                    // Normalize sector angles as well for consistent comparison
                    double normStart = normalizeAngle360(sectorStartAngle);
                    double normEnd = normalizeAngle360(sectorEndAngle);

                    // Check if objectAngle falls within the sector [normStart, normEnd)
                    // Handle wrap-around case where start > end (e.g., sector from 350 to 10 degrees)
                    boolean inSector;
                    if (normStart <= normEnd) {
                        // Normal case
                        inSector = (objectAngle >= normStart && objectAngle < normEnd);
                    } else {
                        // Wrap-around case (e.g., start=350, end=10)
                        inSector = (objectAngle >= normStart || objectAngle < normEnd);
                    }

                    if (inSector) {
                        return true; // Found a blocking object corner in the sector
                    }
                }
            }
        }
        return false; // No blocking object found
    }
    //End of Lidar GT generation


    // In Robot.java

// --- START: REVISED OBJECT TYPE HELPERS ---
private boolean isActuallyWall(WorldObject obj) {
    if (obj == null) return false;
    // From config: walls are shape "rect"
    // We need to ensure these "rect" objects are not confused with other potential "rect" objects
    // if they exist. If walls are *only* defined by shape "rect" and are distinct from
    // other functional objects, this is okay.
    // Consider if walls have a specific naming pattern or are always painted Color.black in the grid.
    // For ground truth, relying on the defined object's properties is best.
    return "rect".equals(obj.shape) &&
           !( "chargeStation=".equals(obj.shape) || "nurseStation=".equals(obj.shape) || "robot=".equals(obj.shape) ); // Ensure it's not another specific rect-like shape
}

private boolean isActuallyObstacle(WorldObject obj) {
    if (obj == null) return false;
    // From config and debugger: obstacles are shape "circle"
    // (and often name "n/a" for generic ones, but shape is primary)
    return "circle".equals(obj.shape);
}

private boolean isActuallyNurse(WorldObject obj) {
    if (obj == null) return false;
    // From config: shape "nurseStation="
    return "nurseStation=".equals(obj.shape);
}

private boolean isActuallyChargeStation(WorldObject obj) {
    if (obj == null) return false;
    // From config: shape "chargeStation="
    return "chargeStation=".equals(obj.shape);
}


// [R_norm, G_norm, B_norm, isRed_label, isYellow_label, isGreen_label, isBlack_label, isGray_label, isBackgroundOrUnknown_label]
// [IsWall_true, IsObstacle_true, IsNurse_true, IsChargestation_true, IsBackgroundOrOther_true]

public double[] generateCameraGroundTruth(WorldModel wm, WorldObject self, ArrayList<WorldObject> allObjects) {
    double[] cameraGT = new double[5]; // Indices: 0:Wall, 1:Obstacle, 2:Nurse, 3:CS, 4:BG/Other
    int distanceLimit = 50; //The distanceLimit must be the same in generateCameraGT and camera_revamp
    double centerAngle = getDirectionAngle(self.direction);

    // This call is CRUCIAL and needs to correctly identify the first object hit
    WorldObject hitObject = castRayToObject(wm, self, centerAngle, distanceLimit, allObjects);

    if (hitObject == null) {
        // Ray hit boundary, or only background grid cells before hitting a listed WorldObject
        // We also need to check if the grid cell itself was a wall color if walls aren't WorldObjects
        Color gridHitColor = castColorRayWithPhysics(wm, self, centerAngle, distanceLimit); // Get color of what ray actually hit on grid
        String color = mapColorToLabel(gridHitColor);
        System.out.println("DEBUG Camera GT: Ray hit GRID (Color: " + color + ")");
        if (color.equals("black")) {
            cameraGT[0] = 1.0; // IsWall
            System.out.println("DEBUG Camera GT: Ray hit GRID WALL (Color.black)");
        } else if (color.equals("red")){
            cameraGT[1] = 1.0; // IsObstacle
            System.out.println("DEBUG Camera GT: Ray hit GRID WALL (Color.red)");
        } else if (color.equals("green")) {
            cameraGT[2] = 1.0; // IsCharge
            System.out.println("DEBUG Camera GT: Ray hit GRID OBSTACLE (Color.yellow)");
        } else if (color.equals("yellow")) {
            cameraGT[3] = 1.0; // IsNurse
            System.out.println("DEBUG Camera GT: Ray hit GRID NURSE (Color.green)");
        } else {
            cameraGT[4] = 1.0; // Background/Other
            System.out.println("DEBUG Camera GT: Ray hit GRID BACKGROUND (Color: " + color + ")");
        }
        // if (Color.black.equals(gridHitColor)) { // If grid shows black (wall) and no object was hit
        //     cameraGT[0] = 1.0; // IsWall
        //     System.out.println("DEBUG Camera GT: Ray hit GRID WALL (Color.black)");
        // } else {
        //     cameraGT[4] = 1.0; // Background/Other
        //     System.out.println("DEBUG Camera GT: Ray hit Background/Boundary (no listed object)");
        // }
    } else {
        // We hit a specific WorldObject from the 'allObjects' list
        if (isActuallyWall(hitObject)) {
            cameraGT[0] = 1.0; // IsWall
        } else if (isActuallyObstacle(hitObject)) {
            cameraGT[1] = 1.0; // IsObstacle
        } else if (isActuallyNurse(hitObject)) {
            cameraGT[2] = 1.0; // IsNurse
        } else if (isActuallyChargeStation(hitObject)) {
            cameraGT[3] = 1.0; // IsChargestation
        } else {
            // Hit a known WorldObject that doesn't fit the above categories
            cameraGT[4] = 1.0; // Classify as Background/Other
            System.out.println("DEBUG Camera GT: Ray hit OTHER WorldObject (Shape: " + hitObject.shape + ", Name: "+hitObject.name+")");
        }
    }
    System.out.println("DEBUG Camera GT Final Vector: " + Arrays.toString(cameraGT));
    return cameraGT;
}


// --- castRayToObject (from previous response - VERIFY xEnd/yEnd interpretation) ---
// This method is critical. Ensure it correctly checks object bounding boxes.
// The primary change needed here is how it handles hitting a grid color that isn't background
// but also isn't part of an object in allObjects (specifically for grid-only walls).

private WorldObject castRayToObject(WorldModel wm, WorldObject self, double angle, int distanceLimit, ArrayList<WorldObject> allObjects) {
    double rad = Math.toRadians(angle);
    double cosAngle = Math.cos(rad);
    double sinAngle = -Math.sin(rad); // Assuming Y increases DOWNWARDS
    double stepSize = 1;
    double currentX = getRobotCenterX(self);
    double currentY = getRobotCenterY(self);
    double distance = 0;

    // Initial step to move outside the robot's body
    double initialStep = Math.max(self.xEnd > 0 ? self.xEnd : 10, self.yEnd > 0 ? self.yEnd : 10) / 2.0 + stepSize; // Handle -1 in xEnd/yEnd
    currentX += initialStep * cosAngle;
    currentY += initialStep * sinAngle;
    

    while (distance < distanceLimit) {
        currentX += stepSize * cosAngle;
        currentY += stepSize * sinAngle;
        distance += stepSize;

        int gridX = (int) Math.round(currentX);
        int gridY = (int) Math.round(currentY);

        if (gridX < 0 || gridX >= wm.model.length || gridY < 0 || gridY >= wm.model[0].length) {
            return null; // Hit boundary
        }

        // Check collision with actual WorldObjects first
        for (WorldObject obj : allObjects) {
            if (obj == self) continue;

            double objX1 = obj.xCoord;
            double objY1 = obj.yCoord;
            double objActualWidth = (obj.xEnd > 0) ? obj.xEnd : ("chargeStation=".equals(obj.shape) || "nurseStation=".equals(obj.shape) ? 10.0 : 1.0);
            double objActualHeight = (obj.yEnd > 0) ? obj.yEnd : ("chargeStation=".equals(obj.shape) || "nurseStation=".equals(obj.shape) ? 10.0 : 1.0);
            double objX2 = obj.xCoord + objActualWidth;
            double objY2 = obj.yCoord + objActualHeight;

            if (currentX >= objX1 && currentX < objX2 && currentY >= objY1 && currentY < objY2) {
                return obj; // Hit a listed WorldObject
            }
        }

        // If no listed object was hit, check the grid color
        Color cellColor = wm.model[gridX][gridY];
        if (!cellColor.equals(wm.background)) {
            // Hit a non-background grid cell that wasn't part of a listed object.
            // This could be an implicit wall (e.g., painted black directly on grid).
            // For the purpose of generateCameraGroundTruth, we want to identify this.
            // We can return a temporary WorldObject to represent it.
            if (Color.black.equals(cellColor)) {
                try {
                    // System.out.println("DEBUG castRayToObject: Hit implicit GRID WALL (black color)");
                    // The xEnd/yEnd for these grid_walls are just 1x1 for simplicity
                    return new WorldObject("rect", "GRID_WALL", gridX, gridY, 1, 1, "", null, null, false);
                } catch (Exception ex) {
                }
            }
            // If it's another non-background color not tied to a WorldObject, it's ambiguous.
            // For camera ground truth, if it's not background and not a known object, it's effectively "other"
            // but `generateCameraGroundTruth` will handle this if `castRayToObject` returns null for these cases.
            return null; // Hit an unknown, non-background, non-listed-object color.
        }
        // If background, continue ray.
    }
    return null; // Reached max distance
}
    

    ////////////// Above added by Sebastian: Revamped touch sensor for more realistic behavior //////////////

    private int emitterProcedure(WorldModel wm, WorldObject wo, int distanceLimit, boolean charging_station) {
        /**
         * This method calculates the distance from a WorldObject to a target based on
         * the direction the WorldObject is facing. It uses a sensor beam to measure the distance until it hits
         * a specific target or reaches a distance limit.
         *
         * @param wm               The WorldModel containing the environment data.
         * @param wo               The WorldObject from which the distance is measured.
         * @param distanceLimit    The maximum distance the sensor beam can measure.
         * @param charging_station A boolean indicating if the method is being called to
         *                         find a charging station.
         * @return The distance to the target or -1 if a measurement error occurs.
         */
        int distance = -1; // negative numbers reflect measurement error
        Color background;

        sEndX = wo.xCoord;
        sEndY = wo.yCoord;
        offsetX = 0;
        offsetY = 0;

        // Determine offsets
        if (wo.direction.equals("north")) {
            offsetX = 0;
            offsetY = -1;
        } else if (wo.direction.equals("south")) {
            offsetX = 0;
            offsetY = 11; // 10 + 1
        } else if (wo.direction.equals("east")) {
            offsetX = 11; // 10 + 1
            offsetY = 0;
        } else if (wo.direction.equals("west")) {
            offsetX = -1;
            offsetY = 0;
        }

        // boolean charging_station returns true if this method is being called from
        // the methods that are looking for the charging station
        if (charging_station) {
            // Cast the sensor beam
            do {
                distance++;
                background = wm.model[sEndX + offsetX][sEndY + offsetY];

                if (wo.direction.equals("north"))
                    sEndY--;
                else if (wo.direction.equals("south"))
                    sEndY++;
                else if (wo.direction.equals("east"))
                    sEndX++;
                else if (wo.direction.equals("west"))
                    sEndX--;

            } while (!background.equals(Color.yellow) && distance < distanceLimit);

            return distance;
        } else {
            // Cast the sensor beam
            do {
                distance++;

                int x_coord = sEndX + offsetX;
                int y_coord = sEndY + offsetY;
                // Check for out-of-bounds
                if (x_coord < 0 || x_coord >= wm.model.length || y_coord < 0 || y_coord >= wm.model[0].length) {
                    break; // Out of bounds
                }
                background = wm.model[x_coord][y_coord];

                if (wo.direction.equals("north"))
                    sEndY--;
                else if (wo.direction.equals("south"))
                    sEndY++;
                else if (wo.direction.equals("east"))
                    sEndX++;
                else if (wo.direction.equals("west"))
                    sEndX--;

            } while (background.equals(wm.background) && distance < distanceLimit);

            return distance;
        }
    }

    public int infraredSensor(WorldModel wm, WorldObject wo) {
        int distance = -1; // negative numbers reflect measurement error
        int distanceLimit = 100;

        distance = emitterProcedure(wm, wo, distanceLimit, false);

        setSensorDisplay("infrared", wo.xCoord + offsetX, wo.yCoord + offsetY, sEndX, sEndY);

        return distance;
    }

    public int ultrasoundSensor(WorldModel wm, WorldObject wo) {
        int distance = -1; // negative numbers reflect measurement error
        int distanceLimit = 50;

        distance = emitterProcedure(wm, wo, distanceLimit, false);

        // TODO: Future - Incorrectly displaying sensor beam

        setSensorDisplay("ultrasound", wo.xCoord + offsetX, wo.yCoord + offsetY, sEndX, sEndY);

        return distance;
    }

    public int touchSensor(WorldModel wm, WorldObject wo) {
        int touched = 0; // 0 indicates FALSE (not touching)
        int distance = -1; // -1 indicates error
        int distanceLimit = 5;
        // TODO: Bug: "distanceLimit" needs to be 5 since the simulator does not permit
        // the robot to get closer to a wall.

        distance = emitterProcedure(wm, wo, distanceLimit, false);

        setSensorDisplay("touch", wo.xCoord + offsetX, wo.yCoord + offsetY, sEndX, sEndY);

        if (distance < distanceLimit)
            touched = 1; // TRUE (it touched something)

        return touched;
    }

    // Helper function for objectInRadius
    private int angleToQuadrant(int angle, WorldObject wo) {
        // Quadrants dictate the direction the object is, relative to the robot
        // If a robot is facing forward, then it's quadrants would look like this:

        // 2
        // 3 □ 1
        // 4
        // A quadrant of "0" means the robot is touching the object. This is implimented
        // in objectInRadius
        int quadrant = -2;

        // The map starts at 0,0 in the left corner, so the angles are a bit off
        // If the unit circle was put on the map it would look like this:
        // 270
        // 180 0
        // 90

        // Basic angles for northern looking robot
        if ((angle >= 315 && angle <= 360) || (angle >= 0 && angle < 45)) {
            quadrant = 0;
        }
        if ((angle >= 45 && angle < 135)) {
            quadrant = 1;
        }
        if ((angle >= 135 && angle < 225)) {
            quadrant = 2;
        }
        if ((angle >= 225 && angle < 315)) {
            quadrant = 3;
        }

        if (wo.direction.equals("west")) {
            quadrant = (quadrant + 1) % 4;

        } else if (wo.direction.equals("south")) {
            quadrant = (quadrant + 2) % 4;

        } else if (wo.direction.equals("east")) {
            quadrant = (quadrant + 3) % 4;
        }

        return quadrant + 1;
    }

    private int objectInRadius(WorldModel wm, WorldObject wo, int xRobot, int yRobot, int radius, Color targetColor) {

        int touchedDistance = 5; // replaced from 2 to 5 since simulator does not allow closer
        Color background;

        for (int r = 1; r <= radius; r++) {
            for (int angle = 0; angle < 360; angle += 5) {
                int x = (int) (xRobot + r * Math.cos(Math.toRadians(angle)));
                int y = (int) (yRobot + r * Math.sin(Math.toRadians(angle)));

                // Break if x or y are out of bounds
                if (x > 400 || y > 400 || x < 0 || y < 0)
                    continue;

                background = wm.model[x][y];

                // If the target object has been found
                if (background.equals(targetColor)) {
                    int distanceToObject = emitterProcedure(wm, wo, 10, true);
                    if (distanceToObject <= touchedDistance) {
                        return 5;
                    }

                    return angleToQuadrant(angle, wo);
                } else {
                    continue;
                }
            }
        }
        return 0; // indicates object NOT detected, either too far or blocked
    }

    // Charge Station Sensor
    public int chargeStationSensor(WorldModel wm, WorldObject wo) {
        int detected = 0; // 0 indicates not detected
        int radius = 50;// Radius around the robot that will be checked for chargeStation object

        detected = objectInRadius(wm, wo, wo.xCoord, wo.yCoord, radius, Color.yellow);

        // I pass radius here because chareStation's beam will be a circle
        // setSensorDisplay("chargeStation", wo.xCoord, wo.yCoord, radius, radius);
        setSensorDisplay("chargeStation", wo.xCoord, wo.yCoord, wo.xCoord + radius, wo.yCoord + radius);

        return detected;
    }

    // same as regular emitter procedure except it returns color instead of distance
    private Color ColoremitterProcedure(WorldModel wm, WorldObject wo, int distanceLimit) {
        int distance = -1; // negative numbers reflect measurement error
        Color background = null;

        sEndX = wo.xCoord;
        sEndY = wo.yCoord;
        offsetX = 0;
        offsetY = 0;

        // Determine offsets
        if (wo.direction.equals("north")) {
            offsetX = 0;
            offsetY = -1;
        } else if (wo.direction.equals("south")) {
            offsetX = 0;
            offsetY = 11; // 10 + 1
        } else if (wo.direction.equals("east")) {
            offsetX = 11; // 10 + 1
            offsetY = 0;
        } else if (wo.direction.equals("west")) {
            offsetX = -1;
            offsetY = 0;
        }

        // Cast the sensor beam
        do {
            distance++;

            
            int x_coord = sEndX + offsetX;
            int y_coord = sEndY + offsetY;

            // Check for out-of-bounds
            if (x_coord < 0 || x_coord >= wm.model.length || y_coord < 0 || y_coord >= wm.model[0].length) {
                break; // Out of bounds
            }

            background = wm.model[x_coord][y_coord];

            if (wo.direction.equals("north"))
                sEndY--;
            else if (wo.direction.equals("south"))
                sEndY++;
            else if (wo.direction.equals("east"))
                sEndX++;
            else if (wo.direction.equals("west"))
                sEndX--;

        } while (background.equals(wm.background) && distance < distanceLimit);

        return background;
    }

    public String camera(WorldModel wm, WorldObject wo) {
        
        Color color = null; // null reflect measurement error
        int distanceLimit = 100; // same as IR sensor. change depending on type of sensor used

        color = ColoremitterProcedure(wm, wo, distanceLimit);
        setSensorDisplay("camera", wo.xCoord + offsetX, wo.yCoord + offsetY, sEndX, sEndY);

        if (color.equals(Color.red)) {
            return "red";
        } else if (color.equals(Color.yellow)) {
            return "yellow";
        } else if (color.equals(Color.black)) {
            return "black";
        } else if (color.equals(Color.gray)) {
            return "gray";
        } else if (color.equals(Color.green)) {
            return "green";
        } else if (color.equals(Color.blue)) {
            return "blue";
         }
            return null;
    }

    // Battery related information (battery level)
    public int getbatteryLevel() {
        return this.battery;
    }

    public void setbatteryLevel(int batterylvl) {
        this.battery = batterylvl;
    }

    public boolean getpluggedState() {
        return this.plugged;
    }

    public void setpluggledState(boolean state) {
        this.plugged = state;
    }

    public boolean getOnorOff() {
        if (this.battery <= 0) {
            this.turned_on = false;
        }
        return this.turned_on;
    }

    public ArrayList<String> getDelivery_list() {
        return delivery_list;
    }

    public boolean isHoldingDelivery() {
        return holding_delivery;
    }

    public void setHoldingDelivery(boolean holding_delivery) {
        this.holding_delivery = holding_delivery;
    }

    public int getRoomToDeliver() {
        return room_to_deliver;
    }

    public void setRoomToDeliver(int roomToDeliver) {
        this.room_to_deliver = roomToDeliver;
    }

}