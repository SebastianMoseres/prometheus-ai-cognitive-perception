package ObjectsAI;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import BasicAI.AITuple;

public class Classification {

    private int iteration_num = 0;
    private double battery;
    private int robot_row; // int
    private int robot_col; // int
    private int chargestn_detec_val;
    public int direction;
    private String sensed_object_color; // stores the color of the detected object by sensor
    private int sensed_object_dist; //stores the distance of the detected object by sensor
    private boolean object_being_touched;
    private boolean plugged;
    private String delivery; //"O" or "-"
    private boolean turned_on; //unless turned false by user or battery at 0, is true

    /*fields taken from deliveries getters and concerning the state of the tasks queues and current deliveries*/
    //private Tasks deliveries;
    /*
    private LinkedList<Character> emergency_queue; //queue of tasks that the robot has to accomplish that are urgent
    private LinkedList<Character> priority_regular_queue; //queue of tasks that the robot has to accomplish; not urgent
    private boolean current_emergency; //true if the current task to accomplish is an emergency
    */
    private String destination; // position of the destination if currently delivering or "-" otherwise

    public Classification(ArrayList<AITuple> simulator_output) {
        this.direction = -1;
        this.robot_col = -1;
        this.robot_row = -1;
        //this.deliveries = deliveries; // old implementation of tasks : load a list of tasks from file
        this.destination = "-";
        this.delivery = "-";
        this.turned_on = true;
        this.plugged = false;
    }


    private void getInfo(ArrayList<AITuple> simulator_output) {
        for (AITuple t : simulator_output) {
            if ("robotinfo".equals(t.category)) {
                switch (t.tag){
                    case "BATTERY": // Robot Battery
                        if (t.type == 'i') {
                            this.battery = t.iValue;
                        } break;
                    case "XCOORD": // Robot X-Position
                        if (t.type == 'i') {
                            this.robot_row = t.iValue;
                        } break;
                    case "YCOORD": // Robot Y-Position
                        if (t.type == 'i') {
                            this.robot_col = t.iValue;
                        } break;

                    case "ORIENTATION": // Robot Orientation
                        if (t.type == 'i') {
                            this.direction = t.iValue;
                        } break;
                    case "TURNEDON":
                        if (t.type == 's' && t.sValue != null) {
                            switch (t.sValue) {
                                case "true":
                                    this.turned_on = true;
                                    break;
                                case "false":
                                    this.turned_on = false;
                                    break;
                                default:
                                    System.out.println("Classification Error - Invalid Turn On.");
                                    break;
                            }
                        } break;

                    case "PLUGGED": // plugged
                        if (t.type == 's' && t.sValue != null){
                            switch (t.sValue){
                                case "true":
                                    this.plugged = true;
                                    break;
                                case "false":
                                    this.plugged = false;
                                    break;
                                default:
                                    System.out.println("Classification Error - Invalid plugged.");
                                    break;
                            }
                        } break;
                    default:
                        System.out.println("Classification Error - Unknown tag: " + t.tag);
                        break;
                }

            } else if ("sensor".equals(t.category)) {
                switch (t.tag){

                                        /*

                    case "ULTRASOUND": // Detected Object Distance to robot
                        if (t.type == 'i' && t.iValue != 0) {
                            this.north_distances.add(t.iValue);
                        } break;
                     */
                    case "INFRARED": // Detected Object Distance to robot
                        if (t.type == 'i') {
                            this.sensed_object_dist = t.iValue;
                        } break;

                    case "TOUCH": // Detected if Object is Touching
                        if (t.type == 'i') {
                            if (t.iValue == 1) {
                                this.object_being_touched = true;
                            } else {
                                this.object_being_touched = false;
                            }
                        } break;
                    case "CHARGESTATION": //0 = not detected, 5= touching charge station, 1-4 is its quadrant
                        if (t.type == 'i') {
                            this.chargestn_detec_val = t.iValue;
                        } break;
                    case "CAMERA":
                        if (t.type == 's') {
                            this.sensed_object_color = (t.sValue).toUpperCase();
                        } break;

                    default:
                        System.out.println("Unknown tag: " + t.tag);
                        break;
                }
            } //TODO: LATER IMPLEMENT DELIVERY STUFF AND CORRECT
             /* else if ("task".equals(t.category)){
                switch (t.tag) {
                    case "DESTINATION":
                        if (t.type == 's' && t.sValue != null) { // this string has syntax: "x,y" where x and y are integers representing position
                            this.destination = t.sValue;
                        }
                        break;

                    case "DELIVERY": // delivery being carried
                        if (t.type == 's' && t.sValue != null) {
                            if ("O".equals(t.sValue) || "-".equals(t.sValue)) {
                                this.delivery = t.sValue;
                            } else {
                                System.out.println("Classification Error - Invalid delivery.");
                            }
                        }
                        break;

                    default:
                        System.out.println("Unknown tag: " + t.tag);
                        break;
                }

            }
             */
        }
    }

    public ArrayList<String> mvmt_fn() {
        ArrayList<String> mvmt_classifications = new ArrayList<String>();
        //Adding classifications related to the charging station sensor
        if (this.chargestn_detec_val == 5) {
            mvmt_classifications.add("$AT(C)");
        } else {
            mvmt_classifications.add("$!AT(C)");
        }
        if (this.chargestn_detec_val == 0) {
            mvmt_classifications.add("$!DETECT(C)");
        }
        if (this.chargestn_detec_val == 4) {
            mvmt_classifications.add("$DIR(C)");
        }
        if (this.chargestn_detec_val == 3) {
            mvmt_classifications.add("$TO_LEFT(C)");
        }
        if (this.chargestn_detec_val == 1) {
            mvmt_classifications.add("$TO_RIGHT(C)"); //means chargin station is to the right
        }
        if (this.chargestn_detec_val == 2) {
            mvmt_classifications.add("$BEHIND(C)");
        }
        //consider touching first, then IR, since they use the same emitter procedure
        //so if touching something, same thing returned by IR
        if (this.object_being_touched == true) {
            switch (this.sensed_object_color) {
                case "GREY": //this is the background
                    break;
                case "YELLOW":
                    mvmt_classifications.add("$AT(C)");
                    break;
                case "BLACK", "RED": //Wall color
                    mvmt_classifications.add("$TOUCHING(OBSTACLE)");
                    mvmt_classifications.add("OBSTACLE");
                    break;
                default:
                    break;
            }
        }

        if (!mvmt_classifications.contains("$TOUCHING(OBSTACLE)")) {
            mvmt_classifications.add("$!TOUCHING(OBSTACLE)");
        }

        if (this.sensed_object_dist < 100) {
            switch (this.sensed_object_color) {
                case "GREY": //this is the background, nothing was sensed
                    mvmt_classifications.add("$!DETECT(OBSTACLE)");
                    mvmt_classifications.add("$!DETECT(C)");
                    break;
                case "YELLOW":
                    mvmt_classifications.add("$CHARGESTATION(" + String.valueOf(this.sensed_object_dist) + ")");
                    mvmt_classifications.add("$!DETECT(OBSTACLE)");
                    break;
                case "BLACK", "RED": //Wall color, MAYBE LATER DISTINGUISH BETWEEN THE TWO
                    mvmt_classifications.add("$OBSTACLE(" + String.valueOf(this.sensed_object_dist) + ")");
                    mvmt_classifications.add("$!DETECT(C)");
                    break;
                default:
                    break;
            }
        }

        switch (this.direction) {
            case 0:
                mvmt_classifications.add("DIR(EAST)");
                break;
            case 1:
                mvmt_classifications.add("DIR(NORTH)");
                break;
            case 2:
                mvmt_classifications.add("DIR(WEST)");
                break;
            case 3:
                mvmt_classifications.add("DIR(SOUTH)");
                break;
        }
        //TODO: NURSING STATION AND ROOM DELVERY AND SUCH LATER
        return mvmt_classifications;
    }

    private ArrayList<String> state_fn() {
        ArrayList<String> state_classifications = new ArrayList<String>();
        //classifying battery into full, half, empty
        if (this.battery <= 20) {
            state_classifications.add("$BATTERY(EMPTY)");
            state_classifications.add("BATTERY");
        } else {
            state_classifications.add("$!BATTERY(EMPTY)");
        }
        if (this.battery >= 100) {
            state_classifications.add("$BATTERY(FULL)");
        } else {
            state_classifications.add("$!BATTERY(FULL)");
            state_classifications.add("BATTERY");
        }
        state_classifications.add("BATTERY(" + String.valueOf((int) this.battery) + ")");

        if (this.plugged == true) {
            state_classifications.add("$PLUGGED");
            state_classifications.add("BATTERY");
        } else {
            state_classifications.add("$!PLUGGED");
            state_classifications.add("BATTERY");

        }
        //TODO: if manually turned off, to send turn off state
        if (this.turned_on == false) {
            state_classifications.add("$TURNING_OFF");
            state_classifications.add("SAVE_STATE");

        }
        return state_classifications;
    }

    public ArrayList<String> distance_fn() {
        ArrayList<String> distance_classifications = new ArrayList<String>();
        int obj_x_coord = -1;
        int obj_y_coord = -1;
        int offSet = 0;
        while (offSet <= this.sensed_object_dist) {
            offSet++;
        }
        switch (this.direction) {
            case 0: //facing east
                obj_y_coord = this.robot_col;
                offSet = offSet + 10;
                obj_x_coord = this.robot_row + offSet;
                break;
            case 1: //facing north
                obj_x_coord = this.robot_row;
                obj_y_coord = this.robot_col - offSet;
                break;
            case 2: //facing west
                obj_y_coord = this.robot_col;
                obj_x_coord = this.robot_row - offSet;
                break;
            case 3: //facing south
                obj_x_coord = this.robot_row;
                offSet = offSet + 10;
                obj_y_coord = this.robot_col + offSet;
                break;
        }
        switch (this.sensed_object_color) {
            case "GREY": //this is the background, nothing was sensed
                break;
            case "YELLOW":
                distance_classifications.add("CHARGESTATIONCOORD(" + String.valueOf(obj_x_coord) + "," + String.valueOf(obj_y_coord) + ")");
                break;
            case "BLACK": //Wall color
                break;
            case "RED": //objects color
                distance_classifications.add("OBSTACLECOORD(" + String.valueOf(obj_x_coord) + "," + String.valueOf(obj_y_coord) + ")");
                break;
            default:
                break;
        }
        distance_classifications.add("ROBOTCOORD(" + String.valueOf(this.robot_row) + "," + String.valueOf(this.robot_col) + ")");
        return distance_classifications;
    }

    public ArrayList<AITuple> functions(ArrayList<AITuple> simulator_output) throws IOException {
        ArrayList<String> classifications = new ArrayList<>();
        ArrayList<AITuple> results = new ArrayList<>();
        getInfo(simulator_output);
        ArrayList<String> state_classifications = state_fn();
        for (String sclass : state_classifications) {
            classifications.add(sclass);
        }
        ArrayList<String> mouvement_classifications = mvmt_fn();
        for (String mclass : mouvement_classifications) {
            classifications.add(mclass);
        }
        ArrayList<String> distance_classifications = distance_fn();
        for (String dclass : distance_classifications) {
            classifications.add(dclass);
        }

        if (this.iteration_num==0) {
            results.add(new AITuple("Fact", "$WAITING")); //to activate initial KNNs and let robot process current states
        }
        for (String s : classifications) {
            results.add(new AITuple("Fact", s));
        }

        this.iteration_num++;
        return results;
    }
}