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
    char[][] map;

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
    public void update(int index) throws Exception {
        ArrayList<AITuple> tuples = new ArrayList<AITuple>();
        ArrayList<AITuple> inputFacts = new ArrayList<AITuple>();
        String token, argument;
        AITuple recommendation = null;
        Scanner in;
        int result;

        // For all the autonimous objects in the world, make them move.

        for (WorldObject o : wm.objects) {

            //
            // Handling Robot objects
            //

            if (o.shape.equals("robot=")) {

                // Step 1: Get sensor data for specific entities
                // sometimesRandom  does not need sensor input (skip this step)
                // prometheus       gets sensor input on its own (skip this step)
                // es               needs sensor input
                // Step 2: Think
                // Consider next step based on sensor data
                if (o.robot.aiType.equals("es")) {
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
                if (o.robot.aiType.equals("prometheus")) {
                    // System.out.println("in World view: prometheus case");
                    recommendation = o.robot.prometheus.think(0, wm, o);
                }
                //else if (o.robot.aiType.equals("knn")) {}


                // Step 3: Move
                // Change robot state in the model based on their thinking

                System.out.println(recommendation.toString());
                //TODO: IMPLEMENT SAVE STATE AND TURNING OFF
                if (recommendation.type == 'x') {
                    if (recommendation.tag.startsWith("#PLUG") || recommendation.tag.startsWith("#UNPLUG")) {
                        wm.plug_or_unplug(o);
                    } else if (recommendation.tag.startsWith("#CHARGE")) {
                        wm.charge(o);
                    } else if (recommendation.tag.startsWith("#DELIVER")) {
                        wm.setroomtodeliver(o,-1);
                        wm.setdelivery(o, false);
                    } else if (recommendation.tag.startsWith("#PICK_DELIVERY")) {
                        wm.setdelivery(o,true);
                    } else if (recommendation.tag.startsWith("$WAIT")) {continue;
                    } else System.out.println("No such cmd defined!");

                } else {
                    int value = recommendation.iValue;
                    if (recommendation.tag.startsWith("#FORWARD")) wm.forward(o, value);
                    else if (recommendation.tag.startsWith("#REVERSE")) wm.reverse(o, value);
                    else if (recommendation.tag.startsWith("#TURN")) wm.turn(o, value);
                    else System.out.println("No such cmd defined!");

                }

                    /*
                    else if (rec.equals("#INFRARED"))  {System.out.println("sensoring"); wm.infrared(o);}
                    else if (rec.equals("#ULTRASOUND")) {System.out.println("sensoring"); wm.ultrasound(o);}
                    else if (rec.equals("#TOUCH"))    {System.out.println("sensoring"); wm.touch(o);}

                     */

            }

        }

        // Step 4: Update the screen for the user
        // Modify the view based on the new model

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



