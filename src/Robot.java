import BasicAI.AIProcedure;
import BasicAI.AISometimesRandom;
import ExpertSystem.ES;

import java.awt.*;
import java.util.ArrayList;

// Class Robot is a member of Class WorldObject
// Therefore, Robot contains those special parameters specific to Robot
// Parameters that Robots have in common to "regular" objects are stored in WorldObject
public class Robot {
    // Parameters for ModelView
    String displayType;
    int startX, startY, endX, endY;
    private boolean painted;
    private boolean turned_on = true;

    //State parameters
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

    // Methods

    Robot(String aiType, String knowledgeBaseFilename) throws Exception {
        this.displayType = "n/a";
        this.startX = 0;
        this.startY = 0;
        this.endX = 0;
        this.endY = 0;
        this.painted = false;
        this.aiType = aiType;
        this.room_to_deliver=-1;


        if (aiType.equals("sometimesRandom")) {
            //System.out.println("in Robot constructor: sometimesRandom");
            this.ai = new AISometimesRandom(4, "#FORWARD", 10);
        } else if (aiType.equals("es")) {
            //System.out.println("in Robot constructor: ES");
            this.knowledgeBaseFilename = knowledgeBaseFilename;
            this.ai = new ES(this.knowledgeBaseFilename);
        } else if (aiType.equals("prometheus")) {
            //System.out.println("in Robot constructor:prometheus");
            this.prometheus = new Prometheus();
        } else throw new Exception("Robot BasicAI.AI not defined, says: " + aiType);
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

    private int emitterProcedure(WorldModel wm, WorldObject wo, int distanceLimit, boolean charging_station) {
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

        //boolean charging_station returns true if this method is being called from
        //the methods that are looking for the charging station
        if (charging_station) {
            // Cast the sensor beam
            do {
                distance++;
                background = wm.model[sEndX + offsetX][sEndY + offsetY];

                if (wo.direction.equals("north")) sEndY--;
                else if (wo.direction.equals("south")) sEndY++;
                else if (wo.direction.equals("east")) sEndX++;
                else if (wo.direction.equals("west")) sEndX--;

            } while (!background.equals(Color.yellow) && distance < distanceLimit);

            return distance;
        } else {
            // Cast the sensor beam
            do {
                distance++;

                background = wm.model[sEndX + offsetX][sEndY + offsetY];

                if (wo.direction.equals("north")) sEndY--;
                else if (wo.direction.equals("south")) sEndY++;
                else if (wo.direction.equals("east")) sEndX++;
                else if (wo.direction.equals("west")) sEndX--;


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
        //TODO: Bug: "distacceLimit" needs to be 5 since the simulator does not permit the robot to get closer to a wall.

        distance = emitterProcedure(wm, wo, distanceLimit, false);

        setSensorDisplay("touch", wo.xCoord + offsetX, wo.yCoord + offsetY, sEndX, sEndY);

        if (distance < distanceLimit) touched = 1; // TRUE (it touched something)

        return touched;
    }

    // Helper function for objectInRadius
    private int angleToQuadrant(int angle, WorldObject wo) {
        // Quadrants dictate the direction the object is, relative to the robot
        // If a robot is facing forward, then it's quadrants would look like this:

        //    2
        // 3  □  1
        //    4
        // A quadrant of "0" means the robot is touching the object. This is implimented in objectInRadius
        int quadrant = -2;

        // The map starts at 0,0 in the left corner, so the angles are a bit off
        // If the unit circle was put on the map it would look like this:
        //    270
        //180       0
        //     90


        //Basic angles for northern looking robot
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

        int touchedDistance = 5; //replaced from 2 to 5 since simulator does not allow closer
        Color background;

        for (int r = 1; r <= radius; r++) {
            for (int angle = 0; angle < 360; angle += 5) {
                int x = (int) (xRobot + r * Math.cos(Math.toRadians(angle)));
                int y = (int) (yRobot + r * Math.sin(Math.toRadians(angle)));

                // Break if x or y are out of bounds
                if (x > 400 || y > 400 || x < 0 || y < 0) continue;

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
        return 0; //indicates object NOT detected, either too far or blocked
    }

    // Charge Station Sensor
    public int chargeStationSensor(WorldModel wm, WorldObject wo) {
        int detected = 0; // 0 indicates not detected
        int radius = 50;// Radius around the robot that will be checked for chargeStation object


        detected = objectInRadius(wm, wo, wo.xCoord, wo.yCoord, radius, Color.yellow);

        // I pass radius here because chareStation's beam will be a circle
        //setSensorDisplay("chargeStation", wo.xCoord, wo.yCoord, radius, radius);
        setSensorDisplay("chargeStation", wo.xCoord, wo.yCoord, wo.xCoord + radius, wo.yCoord + radius);

        return detected;
    }

    //same as regular emitter procedure except it returns color instead of distance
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

            if (wo.direction.equals("north")) sEndY--;
            else if (wo.direction.equals("south")) sEndY++;
            else if (wo.direction.equals("east")) sEndX++;
            else if (wo.direction.equals("west")) sEndX--;


        } while (background.equals(wm.background) && distance < distanceLimit);

        return background;
    }


    public String camera(WorldModel wm, WorldObject wo) {
        Color color = null; // null reflect measurement error
        int distanceLimit = 100; //same as IR sensor. change depending on type of sensor used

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
        }else if (color.equals(Color.green)) {
            return "green";
        }
        return null;
    }







    //Battery related information (battery level)
    public  int getbatteryLevel() {
        return this.battery;
    }

    public void setbatteryLevel(int batterylvl) {
        this.battery=batterylvl;
    }

    public boolean getpluggedState() {
        return this.plugged;
    }

    public void setpluggledState(boolean state) {
        this.plugged=state;
    }

    public boolean getOnorOff(){
        if (this.battery<=0) {this.turned_on=false;}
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