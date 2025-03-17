import BasicAI.AIProcedure;
import BasicAI.AISometimesRandom;
import BasicAI.AITuple;
import ExpertSystem.ES;

import java.awt.*;
import java.util.ArrayList;
import java.util.Random;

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

    private Random random;

    // Methods

    Robot(String aiType, String knowledgeBaseFilename) throws Exception {
        this.displayType = "n/a";
        this.startX = 0;
        this.startY = 0;
        this.endX = 0;
        this.endY = 0;
        this.painted = false;
        this.aiType = aiType;
        this.room_to_deliver = -1;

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
            this.prometheus = new Prometheus();
        } else
            throw new Exception("Robot BasicAI.AI not defined, says: " + aiType);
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

    private double addNoise(double measurement, double noiseStdDev) {
        return measurement + random.nextGaussian() * noiseStdDev;
    }

    // Newly added by Sebastian: LIDAR sensor simulation

    public double[] lidarSensor(WorldModel wm, WorldObject wo) {
        int numBeams = 10; // To be changed
        int maxDistance = 100; // To be changed
        double[] distances = new double[numBeams];
        // For a small field of view, e.g., 30 degrees
        double fov = 30.0;
        double baseAngle = getDirectionAngle(wo.direction); // convert direction to degrees (0-360)
        double startAngle = baseAngle - fov / 2;
        double angleIncrement = fov / (numBeams - 1);

        for (int i = 0; i < numBeams; i++) {
            double currentAngle = startAngle + i * angleIncrement;
            // Cast a ray at currentAngle with realistic noise and beam divergence
            distances[i] = castRayWithPhysics(wm, wo, currentAngle, maxDistance);
        }
        return distances;
    }

    private double castRayWithPhysics(WorldModel wm, WorldObject wo, double angle, int maxDistance) {
        double distance = 0;
        double rad = Math.toRadians(angle);
        double stepSize = 1.0; // Step in units per iteration
    
        // Starting position of the ray (center of the robot)
        double x = wo.xCoord;
        double y = wo.yCoord;
    
        // Current position of the ray
        if (angle >= 0 && angle < 90) {
            x = wo.xCoord + wo.xEnd;
            y = wo.yCoord;
        } else if (angle >= 90 && angle < 180) {
            x = wo.xCoord + wo.xEnd;
            y = wo.yCoord + wo.yEnd;
        } else if (angle >= 180 && angle < 270) {
            x = wo.xCoord;
            y = wo.yCoord + wo.yEnd;
        } else if (angle >= 270 && angle < 360) {
            x = wo.xCoord;
            y = wo.yCoord;
        }
    
        while (distance < maxDistance) {
            // Move the ray a small step
            
            x += stepSize * Math.cos(rad);
            y += stepSize * Math.sin(rad); 
    
            // Check for bounds
            if (x < 0 || x >= wm.model.length || y < 0 || y >= wm.model[0].length)
                break;
    
            // Check if the ray hits an obstacle
            if (!wm.model[(int)x][(int)y].equals(wm.background)) {
                if (!isWithinRobot(wo, x, y)) {
                    break;
                }
            }
    
            distance += stepSize;
        }

        // Apply noise that grows with distance (simulate attenuation effects)
        double noiseStdDev = 0.05 * distance; // 5% noise level
        return addNoise(distance, noiseStdDev);
    }

    private boolean isWithinRobot(WorldObject wo, double x, double y) {
        return x >= wo.xCoord && x <= wo.xEnd && y >= wo.yCoord && y <= wo.yEnd;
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
    public String camera_revamp(WorldModel wm, WorldObject wo) {
        int distanceLimit = 100; // Maximum distance the sensor can "see"
        // Sample a patch by casting multiple rays within a narrow field of view (FOV)
        Color dominantColor = sampleCameraPatch(wm, wo, distanceLimit);
        // Optionally update the sensor display for visualization
        //setSensorDisplay("camera", wo.xCoord + offsetX, wo.yCoord + offsetY, sEndX, sEndY);
        // Map the measured color to a string label
        return mapColorToLabel(dominantColor);
    }

    // Samples multiple rays (a "patch") and returns the dominant color
    private Color sampleCameraPatch(WorldModel wm, WorldObject wo, int distanceLimit) {
        int samples = 3; // e.g., 3 samples across a small field-of-view
        // Use a narrow field-of-view (e.g., 10 degrees) for the camera patch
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
            if (entry.getValue() > maxCount) {
                dominantColor = entry.getKey();
                maxCount = entry.getValue();
            }
        }
        return dominantColor;
    }

    // Casts a ray at a given angle and returns the color encountered, with noise
    // added
    private Color castColorRayWithPhysics(WorldModel wm, WorldObject wo, double angle, int distanceLimit) {
        int x = wo.xCoord;
        int y = wo.yCoord;
        double rad = Math.toRadians(angle);
        double stepSize = 1.0;
        int steps = 0;
        Color currentColor = wm.background;

        // Similar to your original ColoremitterProcedure, but for a single ray sample
        while (steps < distanceLimit) {
            x += (int) (stepSize * Math.cos(rad));
            y -= (int) (stepSize * Math.sin(rad)); // assuming y increases downward

            if (x < 0 || x >= wm.model.length || y < 0 || y >= wm.model[0].length)
                break;

            currentColor = wm.model[x][y];
            if (!currentColor.equals(wm.background))
                break;

            steps++;
        }

        // Add realistic noise by slightly perturbing the RGB values
        return addColorNoise(currentColor);
    }

    // Adds noise to a Color by randomly adjusting its RGB components
    private Color addColorNoise(Color color) {
        int r = clamp(color.getRed() + (int) (random.nextGaussian() * 5), 0, 255);
        int g = clamp(color.getGreen() + (int) (random.nextGaussian() * 5), 0, 255);
        int b = clamp(color.getBlue() + (int) (random.nextGaussian() * 5), 0, 255);
        return new Color(r, g, b);
    }

    // Helper to ensure color components stay within valid bounds
    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    // Maps a Color to a label (e.g., "red", "yellow"); extend as needed
    private String mapColorToLabel(Color color) {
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
        }
        return "unknown";
    }


    ////////////// Added by Sebastian: Revamped touch sensor for more realistic behavior //////////////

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