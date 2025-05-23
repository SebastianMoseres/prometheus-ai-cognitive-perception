import java.awt.Color;
import static java.lang.Math.cos;
import static java.lang.Math.sin;
import java.util.ArrayList;

// ============================================================================
// Programmer   : Joseph Vybihal
// Creation Date: January 2024
// Purpose      : Manages the objects and the terrain model
//
// Input  : Configuration object
// Uses   : ConfigFileReader
// Outputs: API for Sensors & Actuators
//
// Other Developer Modifications (name - change)
// ---------------------------------------------
// TBD


public class WorldModel {
    // World objects
    ArrayList<WorldObject> objects;

    // World pixels
    Color[][] model;
    Color background;
    int modelWidth, modelHeight;

    // View window parameters
    static int titleBarWidth = 30;

    //
    // Initialize the models ***********************************************
    //
    public WorldModel(ConfigFileReader config, Color aColor) {
        // Model of the objects in the world
        objects = new ArrayList<>();
        objects = config.objects;

        // Model of the pixels in the canvas
        model      = new Color[config.maxWidth][config.maxHeight];
        this.modelWidth = config.maxWidth;
        this.modelHeight= config.maxHeight;
        setModelBackground(aColor);
    }

    //
    // Pixel model update methods *****************************************
    //
    public void displayModel() {
        int i, j;
        char out=0;
        for(j=0; j<this.modelHeight; j++) {
            for(i=0; i<this.modelWidth; i++) {
                if (this.model[i][j].equals(Color.gray)) out = '.';
                //changed Color.red to Color.blue since the robot is blue
                else if (this.model[i][j].equals(Color.blue)) out = 'R';
                //red for obstacle, representing it by X
                else if (this.model[i][j].equals(Color.red)) out = 'X';
                //B for boundary?
                else out = 'B';
                System.out.print(out);
            }
            System.out.println();
        }
        System.out.println("\n");
    }

    public void setModelBackground(Color aColor) {
        int i,j;

        this.background = aColor;

        for(i=0; i<modelWidth; i++) {
            for(j=0; j<modelHeight; j++) {
                model[i][j] = this.background;
            }
        }
    }

    private boolean isColorEqual(Color aColor, Color bColor) {
        if (aColor.getRed()  == bColor.getRed() &&
            aColor.getBlue() == bColor.getBlue() &&
            aColor.getGreen()== bColor.getGreen()) return true;

        return false;
    }


    public void fillOval(Color aColor, int x, int y, int width, int height) {
        double PI = 3.1415926535;
        double angle, r = (double) width; // this is a circle implementation!!
        int x1 = 0, y1 = 0;

        // circle
        for (angle = 0; angle < 360; angle += 0.1) {
            x1 = (int) (r * cos(angle * PI / 180));
            y1 = (int) (r * sin(angle * PI / 180));

            // Ensure we don't go out of bounds
            if (x + x1 >= 0 && x + x1 < model.length && y + y1 >= 0 && y + y1 < model[0].length) {
                model[x + x1][y + y1] = aColor;
            }
        }

        // fill (downward)
        for (y1 = y; y1 < y + height && y1 < model[0].length; y1++) {
            for (x1 = x; x1 < model.length && !isColorEqual(model[x1][y1], aColor); x1++) {
                model[x1][y1] = aColor;
            }
            for (x1 = x - 1; x1 >= 0 && !isColorEqual(model[x1][y1], aColor); x1--) {
                model[x1][y1] = aColor;
            }
        }

        // fill (upward)
        for (y1 = y - 1; y1 > y - height && y1 >= 0; y1--) {
            for (x1 = x; x1 < model.length && !isColorEqual(model[x1][y1], aColor); x1++) {
                model[x1][y1] = aColor;
            }
            for (x1 = x - 1; x1 >= 0 && !isColorEqual(model[x1][y1], aColor); x1--) {
                model[x1][y1] = aColor;
            }
        }
    }


    public void fillRect(Color aColor, int xCoord, int yCoord, int width, int height) {
        int i, j;
        for(j=yCoord; j<yCoord+height; j++) {
            for(i=xCoord; i<xCoord+width; i++) {
                this.model[i][j] = aColor;
            }
        }
    }

    // TODO: charge Station can be generalized to be a sensor for any type of radio tagged device.
    public void fillChargeStation(Color aColor, int xCoord, int yCoord,int width, int height) {
        // Draw the bottom rectangle
        fillRect(aColor, xCoord, yCoord, width, height);
    }

    //
    // Actuator methods ****************************************************
    //
// TODO: Future - Add noise to actuators and sensors (especially sensors)

    public void forward(WorldObject o, int distance) throws Exception {
        int i;
        int xDiff=0, yDiff=0;
        int xNext, yNext;
        int xBoundBox, yBoundBox;

        if (o.direction.equals("north")) {
            xDiff = 0;
            yDiff = -1;
            xBoundBox = 0;
            yBoundBox = -1;
        } else if (o.direction.equals("south")) {
            xDiff = 0;
            yDiff = 1;
            xBoundBox = 0;
            yBoundBox = o.yEnd+1;
        } else if (o.direction.equals("east")) {
            xDiff = 1;
            yDiff = 0;
            xBoundBox = o.xEnd+1;
            yBoundBox = 0;
        } else if (o.direction.equals("west")) {
            xDiff = -1;
            yDiff = 0;
            xBoundBox = -1;
            yBoundBox = 0;
        } else throw new Exception("FORWARD: direction wrong - "+o.direction);

        for(i=0; i<distance; i++) {
            xNext = o.xCoord + xDiff;
            yNext = o.yCoord + yDiff;

            if (xNext<0 || xNext>this.modelWidth)  break;
            if (yNext<WorldModel.titleBarWidth || yNext>this.modelHeight) break;

            if (isColorEqual(this.model[xNext+xBoundBox][yNext+yBoundBox],this.background)) {
                o.xCoord = xNext;
                o.yCoord = yNext;
            }
        }
        int current_battery = batteryLevel(o);
        setrobotbattery(o, current_battery-1);
    }

    public void reverse(WorldObject o, int distance) throws Exception {
        int i;
        int xDiff=0, yDiff=0;
        int xNext, yNext;
        int xBoundBox, yBoundBox;

        if (o.direction.equals("north")) {
            xDiff = 0;
            yDiff = 1;
            xBoundBox = 0;
            yBoundBox = o.yEnd+1;
        } else if (o.direction.equals("south")) {
            xDiff = 0;
            yDiff = -1;
            xBoundBox = 0;
            yBoundBox = -1;
        } else if (o.direction.equals("east")) {
            xDiff = -1;
            yDiff = 0;
            xBoundBox = -1;
            yBoundBox = 0;
        } else if (o.direction.equals("west")) {
            xDiff = 1;
            yDiff = 0;
            xBoundBox = o.xEnd+1;
            yBoundBox = 0;
        } else throw new Exception("REVERSE: direction wrong - "+o.direction);

        for(i=0; i<distance; i++) {
            xNext = o.xCoord + xDiff;
            yNext = o.yCoord + yDiff;

            if (xNext<0 || xNext>this.modelWidth)  break;
            if (yNext<WorldModel.titleBarWidth || yNext>this.modelHeight) break;

            if (isColorEqual(this.model[xNext+xBoundBox][yNext+yBoundBox],this.background)) {
                o.xCoord = xNext;
                o.yCoord = yNext;
            }
        }
        int current_battery = batteryLevel(o);
        setrobotbattery(o, current_battery-1);


    }

    // Turn()
    // Assumes degrees is measured clockwise from the direction of motion.
    // In other words, degree 0 is not turning, degree 90 is turning right, degree 270
    // is turning left, degree 180 is facing backwards.
    //
    // For this version of the program, turns of 90 degrees are only supported. In
    // other words: 0, 90, 180, 270, and 360 (which is the same as 0).
    public void turn(WorldObject o, int degrees) throws Exception {
        int absoluteDegree = 0; // measured from true North
        int current_battery = batteryLevel(o);
        setrobotbattery(o, current_battery-1);

        if (degrees % 90 != 0) throw new Exception("TURN: degrees not a multiple of 90 - "+degrees);

        // Compute the new position from absolute north

        if (o.direction.equals("north")) {
            absoluteDegree = degrees % 360;
        } else if (o.direction.equals("south")) {
            absoluteDegree = (180 + degrees) % 360;
        } else if (o.direction.equals("east")) {
            absoluteDegree = (90 + degrees) % 360;
        } else if (o.direction.equals("west")) {
            absoluteDegree = (270 + degrees) % 360;
        } else throw new Exception("TURN: direction wrong - "+o.direction);

        // Adjust the robot's relative position from absolute position

        switch(absoluteDegree) {
            case 0:
                o.direction = "north";
                break;
            case 90:
                o.direction = "east";
                break;
            case 180:
                o.direction = "south";
                break;
            case 270:
                o.direction = "west";
                break;
            default:
                throw new Exception("TURN: absoluteDegrees not a multiple of 90 - "+absoluteDegree);
        }
    }

    public void charge(WorldObject o){
        int current_battery = batteryLevel(o);
        setrobotbattery(o, current_battery + 10);

    }

    public void plug_or_unplug(WorldObject o){
        boolean plugged = pluggedState(o);
        if (plugged == true) {
            setrobotplugged(o,false);
        } else {
            setrobotplugged(o,true);
        }

    }

    


    //
    // Sensor Methods *****************************************************
    //

    // Note: infrared and ultrasound are similar except for parameters & noise coefficients

    ///// sebs sensors
    
    public double[] lidar(WorldObject o) {
        return o.robot.lidarSensor(this, o);
    }

    public double[] GPS(WorldObject o) {
        return o.robot.gpsSensor(o);
    }
    
    public String camera_revamp( WorldObject o) {
        return o.robot.camera_revamp(this, o);
    }

    /////


    public int infrared(WorldObject o) {

        return o.robot.infraredSensor(this, o);
    }

    public String camera(WorldObject o) {

        return o.robot.camera(this, o);
    }


    public int ultrasound(WorldObject o) {
        return o.robot.ultrasoundSensor(this, o);
    }

    public int touch(WorldObject o) {
        return o.robot.touchSensor(this, o);
    }

    public double[] lidarSensor(WorldObject o) {
        return o.robot.lidarSensor(this, o);
    }

    public int chargeStation(WorldObject o){
        return o.robot.chargeStationSensor(this,o);
    }

    public int batteryLevel(WorldObject o) { return o.robot.getbatteryLevel(); }

    public boolean pluggedState(WorldObject o) { return o.robot.getpluggedState(); }

    public boolean OnorOff(WorldObject o){return o.robot.getOnorOff(); }

    public int XCoord(WorldObject o) {return o.xCoord;}
    public int YCoord(WorldObject o) {return o.yCoord;}

    public ArrayList<String> Delivery_list(WorldObject o) {return o.robot.getDelivery_list(); }
    public String Orientation(WorldObject o) {return o.direction;}
    public void setrobotplugged(WorldObject o, boolean plugged_state) {o.robot.setpluggledState(plugged_state);}
    public void setrobotbattery(WorldObject o, int battery) {o.robot.setbatteryLevel(battery);}


    public void setdelivery(WorldObject o, boolean holding_del) {o.robot.setHoldingDelivery(holding_del);}
    public boolean isdeliveryheld(WorldObject o) {return o.robot.isHoldingDelivery();}
    public int getroomtodeliver(WorldObject o) {return o.robot.getRoomToDeliver();}

    public void setroomtodeliver(WorldObject o, int num) {o.robot.setRoomToDeliver(num);}


    // --- NEW SENSOR METHODS to add to WorldModel.java ---

    

    /**
     * Invokes the robot's revamped camera to get the dominant color.
     * Returns the Color object.
     */
    public Color cameraRevampDominantColor(WorldObject o) {
        if (o != null && o.robot != null) {
            // Assuming sampleCameraPatch is public in Robot or you have a new public getter
            return o.robot.sampleCameraPatch(this, o, 50); // 100 is the distanceLimit
        }
        return this.background; // Default to background color on error
    }

    /**
     * Invokes the robot's revamped camera to get the color label.
     */
    public String cameraRevampLabel(WorldObject o, Color dominantColor) {
        if (o != null && o.robot != null) {
            return o.robot.mapColorToLabel(dominantColor);
        }
        return "unknown";
    }


    /**
     * Gets the Lidar ground truth vector for the given robot.
     * Delegates to the Robot instance.
     * @param robotObject The robot WorldObject (which contains the Robot instance).
     * @param numLidarBeams The number of beams/sectors for the Lidar GT.
     * @return The Lidar ground truth vector.
     */
    public double[] getLidarGroundTruth(WorldObject robotObject, int numLidarBeams) {
        if (robotObject != null && robotObject.robot != null) {
            if (this.objects == null) { // Check if the object list is initialized
                System.err.println("ERROR in WorldModel.getLidarGroundTruth: wm.objects is null!");
                return new double[numLidarBeams]; // Return array of zeros
            }
            double[] lidarData = new double[numLidarBeams];
            return robotObject.robot.generateLidarGroundTruth(this, robotObject, this.objects, lidarData);
        }
        System.err.println("ERROR in WorldModel.getLidarGroundTruth: robotObject or robotObject.robot is null");
        return new double[numLidarBeams]; // Return array of zeros on error
    }

    /**
     * Gets the Camera ground truth vector for the given robot.
     * Delegates to the Robot instance.
     * @param robotObject The robot WorldObject.
     * @return The Camera ground truth vector.
     */
    public double[] getCameraGroundTruth(WorldObject robotObject) {
        if (robotObject != null && robotObject.robot != null) {
            if (this.objects == null) { // Check if the object list is initialized
                System.err.println("ERROR in WorldModel.getCameraGroundTruth: wm.objects is null!");
                return new double[5]; // Return array of zeros (assuming 5 output classes)
            }
            return robotObject.robot.generateCameraGroundTruth(this, robotObject, this.objects);
        }
        System.err.println("ERROR in WorldModel.getCameraGroundTruth: robotObject or robotObject.robot is null");
        return new double[5]; // Return array of zeros (e.g., 5 for camera GT size) on error
    }

    /**
     * Helper to get all world objects (ensure this is how you access them).
     * If wm.objects is public and always initialized, you might call it directly.
     * This getter provides a safer access point.
     */
    public ArrayList<WorldObject> getAllWorldObjects() {
        if (this.objects == null) {
            System.err.println("WARNING in WorldModel.getAllWorldObjects: wm.objects is null! Returning empty list.");
            return new ArrayList<>();
        }
        return this.objects;
    }

}
