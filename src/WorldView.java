import BasicAI.AITuple;

import java.awt.*;
import java.util.ArrayList;
import java.util.Scanner;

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

    // ==========================================================================
    // ======================== CONSTRUCTOR =====================================
    // ==========================================================================
    public WorldView(ConfigFileReader config) {
        this.worldHeight = config.maxHeight;
        this.worldWidth  = config.maxWidth;;
        this.displayModel= config.displayModel;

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

    // This function handles the simulation loop. It iterates through the model and
    // updates the screen. The model handles the physics.
    //
    // It updates the view by invoking all the objects.
    public void update(int index) throws Exception {
        ArrayList<AITuple> tuples;
        ArrayList<AITuple> inputFacts = new ArrayList<AITuple>();
        String token, argument;
        Scanner in;
        int result;

        // For all the autonimous objects in the world, make them move.

        for(WorldObject o : wm.objects) {

            //
            // Handling Robot objects
            //

            if (o.shape.equals("robot=")) {

                // Step 1: Get avatars to think

                // *** Step 1.1: Get sensor data for specific entities
                // sometimesRandom  does not need sensor input (skip this step)
                // prometheus       gets sensor input on its own (skip this step)
                // es               needs sensor input

                if (o.robot.aiType.equals("es")) {
                    result = wm.ultrasound(o);
                    inputFacts.add(new AITuple("sensor", "ULTRASOUND", result));

                    result = wm.infrared(o);
                    inputFacts.add(new AITuple("sensor", "INFRARED", result));

                    result = wm.touch(o);
                    inputFacts.add(new AITuple("sensor", "TOUCH", result));

                    result = wm.chargeStation(o);
                    inputFacts.add(new AITuple("sensor", "CHARGESTATION", result));

                }

                // *** Step 1.2: Consider next step based on sensor data
                if (o.robot.aiType.equals("prometheus")) {
                    tuples = o.robot.prometheus.think(0, wm, o);
                }
                else {
                    tuples = o.robot.ai.think(0, inputFacts);
                }

                // Step 2: Change robot state in the world based on their thinking

                for (AITuple tuple : tuples) {

                    if (tuple.type == 'x') {
                        in = new Scanner(tuple.tag);
                        token = in.next();
                        if (in.hasNext()) {
                            argument = in.next();
                            tuple.iValue = Integer.parseInt(argument.substring(1,argument.length()-1));
                        }
                        else tuple.iValue = 10;
                        tuple.tag = token;
                    }

                    if (tuple.tag.equals("#FORWARD"))         wm.forward(o, tuple.iValue);
                    else if (tuple.tag.equals("#REVERSE"))    wm.reverse(o, tuple.iValue);
                    else if (tuple.tag.equals("#TURN"))       wm.turn(o, tuple.iValue);
                    else if (tuple.tag.equals("#INFRARED"))   wm.infrared(o);
                    else if (tuple.tag.equals("#ULTRASOUND")) wm.ultrasound(o);
                    else if (tuple.tag.equals("#TOUCH"))      wm.touch(o);
                    else System.out.println("No such cmd define!");
                }
            }

            //
            // Handle non robot autonomous objects here
            //

            // TODO: Future - Possible future code will be placed here for autonomous objects.
        }

        //
        // Update the screen for the user
        //

        wm.setModelBackground(Color.gray);
        c.repaint();
        if (this.displayModel) wm.displayModel();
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


                } else if (wo.shape.equals("chargeStation")) {
                    g.setColor(Color.yellow);

                    // Colour in top of charging Station
                    // This is almost identical to WorldModel's function "fillChargeStation"
                    // Top Rect
                    int bottomHeight = (int)(wo.yEnd * 0.7); // 70% of the total height
                    g.fillRect(wo.xCoord, wo.yCoord, wo.xEnd, bottomHeight);

                    //Bottom Rect
                    int topHeight = wo.yEnd - bottomHeight; // Remaining 30% of the total height
                    int topWidth = (int)(wo.xEnd * 0.6); // 60% of the width of the bottom rectangle
                    int topXCoord = wo.xCoord + (wo.xEnd - topWidth) / 2; // Center the top rectangle
                    int topYCoord = wo.yCoord + bottomHeight; // Place on top of the bottom rectangle
                    g.fillRect(topXCoord, topYCoord, topWidth, topHeight);

                    wm.fillChargeStation(Color.yellow, wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);



                } else if (wo.shape.equals("robot=")) {
                    // Body shape & color
                    g.setColor(Color.blue);
                    g.drawRect(wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);
                    wm.fillRect(Color.blue, wo.xCoord, wo.yCoord, wo.xEnd, wo.yEnd);

                    // Front indicator
                    if (wo.direction.equals("north")) {
                        g.fillOval(wo.xCoord+4, wo.yCoord, 3, 3);
                    } else if (wo.direction.equals("south")) {
                        g.fillOval(wo.xCoord+4, wo.yCoord+10, 3, 3);
                    } else if (wo.direction.equals("east")) {
                        g.fillOval(wo.xCoord+8, wo.yCoord+4, 3, 3);
                    } else if (wo.direction.equals("west")) {
                        g.fillOval(wo.xCoord, wo.yCoord+4, 3, 3);
                    }

                    // Sensing emitter pulse
                    if (wo.robot != null) {

//                        if (wo.robot.displayType.equals("infrared") && !wo.robot.testAndSetSensorDisplayFlag()) {
//                            g.setColor(Color.pink);
//                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
//                        }
                        if (wo.robot.displayType.equals("infrared") && !wo.robot.testAndSetSensorDisplayFlag()) {
                            g.setColor(Color.pink);
                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
                        }

                        if (wo.robot.displayType.equals("ultrasound") && !wo.robot.testAndSetSensorDisplayFlag()) {
                        //if (!wo.robot.testAndSetSensorDisplayFlag()){
                            g.setColor(Color.green);
                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
                        }

                        if (wo.robot.displayType.equals("touch") && !wo.robot.testAndSetSensorDisplayFlag()) {
                            g.setColor(Color.black);
                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
                        }

                        if (wo.robot.displayType.equals("chargeSensor") && !wo.robot.testAndSetSensorDisplayFlag()) {
                            g.setColor(Color.yellow);
                            g.drawLine(wo.robot.startX, wo.robot.startY, wo.robot.endX, wo.robot.endY);
                        }

                    }

                } else {
                    System.out.println("Error: "+wo.shape);
                }
            }
        }
    }

}

