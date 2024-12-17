package ObjectsAI;// ============================================================================
// Programmer   : Joseph Vybihal
// Creation Date: January 2024
// Purpose      : The cell of the ArrayList of objects
//
// Input  : Parameters that define an object
// Uses   : N/A
// Outputs: Object of type WorldObject
//
// Other Developer Modifications (name - change)
// ---------------------------------------------
// TBD

import java.util.ArrayList;

public class MemorizedObject {
    String shape;
    int xCoord, yCoord, xEnd, yEnd;
    String name, direction;

    boolean turned_on = true;

    //State parameters
    int battery = 100;
    boolean plugged = false;

    ArrayList<String> delivery_list = null;
    boolean robot;

    public MemorizedObject(String shape, String ID, int x, int y) {
        this.shape     = shape;
        this.name      = ID;
        this.xCoord    = x;
        this.yCoord    = y;
        this.xEnd      = -1;
        this.yEnd      = -1;
        this.direction = "n/a";
        this.robot     = false;
    }

    public MemorizedObject(String shape, String ID, int x, int y, int xEnd, int yEnd, String direction, String aiType, String knowledgeBaseFilename) throws Exception {
        this.shape     = shape;
        this.name      = ID;
        this.xCoord    = x;
        this.yCoord    = y;
        this.xEnd      = xEnd;
        this.yEnd      = yEnd;
        this.direction = direction;

        if (shape.equals("robot=")) {
            this.robot = false;
        } else {
            this.robot = true;
        }
    }
}
