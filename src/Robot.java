import BasicAI.AIProcedure;
import BasicAI.AISometimesRandom;
import ExpertSystem.ES;

import java.awt.*;

// Class Robot is a member of Class WorldObject
// Therefore, Robot contains those special parameters specific to Robot
// Parameters that Robots have in common to "regular" objects are stored in WorldObject
public class Robot {
    // Parameters for ModelView
    String displayType;
    int startX, startY, endX, endY;
    private boolean painted;

    // Parameters for sensor emitter
    int sEndX, sEndY, offsetX=0, offsetY=0;

    // Parameters for BasicAI.AI
    Prometheus prometheus;
    AIProcedure ai;
    private String knowledgeBaseFilename;
    public String aiType;

    // Methods

    Robot(String aiType, String knowledgeBaseFilename) throws Exception {
        this.displayType = "n/a";
        this.startX = 0;
        this.startY = 0;
        this.endX   = 0;
        this.endY   = 0;
        this.painted= false;
        this.aiType = aiType;

        if (aiType.equals("sometimesRandom")) {
            this.ai = new AISometimesRandom(4,"#FORWARD", 10);
        } else if (aiType.equals("es")) {
            this.knowledgeBaseFilename = knowledgeBaseFilename;
            this.ai = new ES(this.knowledgeBaseFilename);
        } else if (aiType.equals("prometheus")) {
            this.prometheus = new Prometheus();
        }
        else throw new Exception("Robot BasicAI.AI not defined, says: "+aiType);
    }

    private void setSensorDisplay(String type, int x1, int y1, int x2, int y2) {
        this.displayType = type;
        this.startX      = x1;
        this.startY      = y1;
        this.endX        = x2;
        this.endY        = y2;
        this.painted     = false;
    }

    public boolean testAndSetSensorDisplayFlag() {
        boolean result = this.painted;
        this.painted = !this.painted;
        return result;
    }

    private int emitterProcedure(WorldModel wm, WorldObject wo, int distanceLimit) {
        int distance = -1; // negative numbers reflect measurement error
        Color background;

        sEndX = wo.xCoord;
        sEndY = wo.yCoord;
        offsetX=0;
        offsetY=0;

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
            distance ++;

            background = wm.model[sEndX+offsetX][sEndY+offsetY];

            if (wo.direction.equals("north")) sEndY--;
            else if (wo.direction.equals("south")) sEndY++;
            else if (wo.direction.equals("east")) sEndX++;
            else if (wo.direction.equals("west")) sEndX--;

        } while (background.equals(wm.background) && distance<distanceLimit);

        return distance;
    }

    public int infraredSensor(WorldModel wm, WorldObject wo) {
        int distance = -1; // negative numbers reflect measurement error
        int distanceLimit = 100;

        distance = emitterProcedure(wm, wo, distanceLimit);

        setSensorDisplay("infrared", wo.xCoord+offsetX, wo.yCoord+offsetY, sEndX, sEndY);

        return distance;
    }

    public int ultrasoundSensor(WorldModel wm, WorldObject wo) {
        int distance = -1; // negative numbers reflect measurement error
        int distanceLimit = 50;

        distance = emitterProcedure(wm, wo, distanceLimit);

        // TODO: Future - Incorrectly displaying sensor beam

        setSensorDisplay("ultrasound", wo.xCoord+offsetX, wo.yCoord+offsetY, sEndX, sEndY);

        return distance;
    }


    public int touchSensor(WorldModel wm, WorldObject wo) {
        int touched = 0; // 0 indicates FALSE (not touching)
        int distance = -1; // -1 indicates error
        int distanceLimit = 5;
        //TODO: Bug: "distacceLimit" needs to be 5 since the simulator does not permit the robot to get closer to a wall.

        distance = emitterProcedure(wm, wo, distanceLimit);

        setSensorDisplay("touch", wo.xCoord+offsetX, wo.yCoord+offsetY, sEndX, sEndY);

        if (distance < distanceLimit) touched = 1; // TRUE (it touched something)

        return touched;
    }

    // TODO: Future - battery-level method
    // TODO: Future - picture method
    // TODO: Future - depth-array method
}