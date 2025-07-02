// ============================================================================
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

public class WorldObject {
    String shape;
    int xCoord, yCoord, xEnd, yEnd;
    String name, direction;

    Robot robot;

    public WorldObject(String shape, String ID, int x, int y) {
        this.shape     = shape;
        this.name      = ID;
        this.xCoord    = x;
        this.yCoord    = y;
        this.xEnd      = -1;
        this.yEnd      = -1;
        this.direction = "n/a";
        this.robot     = null;
    }

    //HERE ROBOT HAS A NAME, ASSOCIATE NAME TO TASKS, SPECIFIC DIRECTIONS, ETC.
    public WorldObject(String shape, String ID, int x, int y, int xEnd, int yEnd, String direction, String aiType, String knowledgeBaseFilename, boolean think2) throws Exception {
        this.shape     = shape;
        this.name      = ID;
        this.xCoord    = x;
        this.yCoord    = y;
        this.xEnd      = xEnd;
        this.yEnd      = yEnd;
        this.direction = direction;

        if (shape.equals("robot=")) this.robot = new Robot(aiType, knowledgeBaseFilename, ID, think2);
        else this.robot = null;
    }
}
