package ObjectsAI;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.PrintWriter;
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
    private boolean turned_on; //unless turned false by user or battery at 0, is true
    private boolean holding_delivery;
    private int room;
    private boolean log;


    private String destination; // position of the destination if currently delivering or "-" otherwise

    private PrintWriter logWriter;

    public Classification(ArrayList<AITuple> simulator_output, boolean log) {
        this.direction = -1;
        this.robot_col = -1;
        this.robot_row = -1;
        //this.deliveries = deliveries; // old implementation of tasks : load a list of tasks from file
        this.destination = "-";
        this.turned_on = true;
        this.plugged = false;
        this.room=-1;
        this.holding_delivery=false;
        this.sensed_object_dist=-1; //resetting everytime
        this.object_being_touched=false;
        this.log = log;

        try {
            logWriter = new PrintWriter(new BufferedWriter(new FileWriter("classification_log2.txt", true)));
        } catch (IOException e) {
            e.printStackTrace();
        }
        
    }

    private void log(String message) {
        if (logWriter != null) {
            System.out.println("Message to be added to classification_log2.txt: "+ message);
            logWriter.println(message);
            logWriter.flush();
        }
    }


    private void getInfo(ArrayList<AITuple> simulator_output) {
        this.sensed_object_dist=-1; //resetting everytime
        this.object_being_touched=false;
        if (this.log) {
            log("Input: " + simulator_output.toString());
            }
        for (AITuple t : simulator_output) {
            if ("robotinfo".equals(t.category)) {
                switch (t.tag){
                    case "BATTERY": //Robot Battery
                        if (t.type == 'i') {
                            this.battery = t.iValue;
                        } break;
                    case "XCOORD": //Robot X-Position
                        if (t.type == 'i') {
                            this.robot_row = t.iValue;
                        } break;
                    case "YCOORD": //Robot Y-Position
                        if (t.type == 'i') {
                            this.robot_col = t.iValue;
                        } break;

                    case "ORIENTATION": //Robot Orientation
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

                    case "PLUGGED": //plugged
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

                    case "ULTRASOUND":
                        if (t.type == 'i' && t.iValue != 0) {
                            this.sensed_object_dist = t.iValue;
                        } break;

                    case "INFRARED":
                        if (t.type == 'i') {
                            this.sensed_object_dist = t.iValue;
                        } break;

                    case "TOUCH":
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
                        if (t.type == 's' && t.sValue!=null) {
                            this.sensed_object_color = (t.sValue).toUpperCase();
                        } break;

                    default:
                        System.out.println("Unknown tag: " + t.tag);
                        break;
                }
            }else if ("taskinfo".equals(t.category)){
                switch (t.tag) {
                    case "ROOM":
                        if (t.type == 'i') {
                            this.room= t.iValue;
                        } break;

                    case "HOLDING_DELIVERY": // delivery being carried
                        if (t.type == 's' && t.sValue != null) {
                            switch (t.sValue) {
                                case "true":
                                    this.holding_delivery = true;
                                    break;
                                case "false":
                                    this.holding_delivery = false;
                                    break;
                                default:
                                    System.out.println("Classification Error - Invalid holding delivery.");
                                    break;
                            }
                        } break;

                    default:
                        System.out.println("Unknown tag: " + t.tag);
                        break;
                }

            }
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
            mvmt_classifications.add("$!DIR(C)");
        }
        if (this.chargestn_detec_val == 4) {
            mvmt_classifications.add("$DIR(C)");
        }
        if (this.chargestn_detec_val == 3) {
            mvmt_classifications.add("$TO_LEFT(C)");
            mvmt_classifications.add("$!DIR(C)");
        }
        if (this.chargestn_detec_val == 1) {
            mvmt_classifications.add("$TO_RIGHT(C)"); //means chargin station is to the right
            mvmt_classifications.add("$!DIR(C)");
        }
        if (this.chargestn_detec_val == 2) {
            mvmt_classifications.add("$BEHIND(C)");
            mvmt_classifications.add("$!DIR(C)");
        }
        //consider touching first, then IR, since they use the same emitter procedure
        //so if touching something, same thing returned by IR
        if (this.object_being_touched == true) {
            switch (this.sensed_object_color) {
                case "GREY": //this is the background
                    break;
                case "YELLOW":
                    mvmt_classifications.add("$AT(C)");
                    mvmt_classifications.add("$!AT(N)");
                    mvmt_classifications.add("$!TOUCHING(OBSTACLE)");
                    mvmt_classifications.add("$!TOUCHING(WALL)");
                    break;
                case "RED":
                    mvmt_classifications.add("$TOUCHING(OBSTACLE)");
                    mvmt_classifications.add("OBSTACLE");
                    mvmt_classifications.add("$!AT(N)");
                    mvmt_classifications.add("$!TOUCHING(WALL)");
                    mvmt_classifications.add("$!AT(C)");

                    break;

                case "BLUE":
                    mvmt_classifications.add("$TOUCHING(OBSTACLE)");
                    mvmt_classifications.add("OBSTACLE");
                    mvmt_classifications.add("$!AT(N)");
                    mvmt_classifications.add("$!TOUCHING(WALL)");
                    mvmt_classifications.add("$!AT(C)");

                    break;
                case "BLACK":
                    mvmt_classifications.add("$TOUCHING(WALL)");
                    mvmt_classifications.add("OBSTACLE");
                    mvmt_classifications.add("$!TOUCHING(OBSTACLE)");
                    mvmt_classifications.add("$!AT(N)");
                    mvmt_classifications.add("$!AT(C)");
                    break;
                case "GREEN":
                    mvmt_classifications.add("$AT(N)");
                    mvmt_classifications.add("NURSE");
                    mvmt_classifications.add("$!TOUCHING(OBSTACLE)");
                    mvmt_classifications.add("$!TOUCHING(WALL)");
                    mvmt_classifications.add("$!AT(C)");
                    break;
                default:
                    mvmt_classifications.add("$!TOUCHING(OBSTACLE)");
                    mvmt_classifications.add("$!TOUCHING(WALL)");
                    break;
            }
        }

        if (!mvmt_classifications.contains("$TOUCHING(OBSTACLE)")) {
            mvmt_classifications.add("$!TOUCHING(OBSTACLE)");
        }

        if (!mvmt_classifications.contains("$TOUCHING(WALL)")) {
            mvmt_classifications.add("$!TOUCHING(WALL)");
        }

        if (!mvmt_classifications.contains("$AT(N)")) {
            mvmt_classifications.add("$!AT(N)");
        }

        if (this.sensed_object_dist <= 100 && this.sensed_object_dist!=-1) {
            switch (this.sensed_object_color) {
                case "GREY": //this is the background, nothing was sensed
                    mvmt_classifications.add("$!DETECT(OBSTACLE)");
                    mvmt_classifications.add("$!DETECT(C)");
                    mvmt_classifications.add("$!DETECT(N)");
                    mvmt_classifications.add("$!DETECT(WALL)");

                    break;
                case "YELLOW":
                    mvmt_classifications.add("$CHARGESTATION(" + String.valueOf(this.sensed_object_dist) + ")");
                    mvmt_classifications.add("$DETECT(C)");
                    mvmt_classifications.add("$!DETECT(N)");
                    mvmt_classifications.add("$!DETECT(WALL)");
                    mvmt_classifications.add("$!DETECT(OBSTACLE)");
                    break;
                case "RED": //SHOULD ALSO ADD A CASE BLUE IN CASE ROBOT DETECTING ANOTHER BTW 2 ROBOTS CANT MOVE AT
                    //THE SAME TIME, BUT ALREADY NOT HAPPENING
                    mvmt_classifications.add("$OBSTACLE(" + String.valueOf(this.sensed_object_dist) + ")");
                    mvmt_classifications.add("$!DETECT(C)");
                    mvmt_classifications.add("$!DETECT(N)");
                    mvmt_classifications.add("$DETECT(OBSTACLE)");
                    mvmt_classifications.add("$!DETECT(WALL)");
                    break;
                case "BLUE": //Case where a robot is detecting another robot, IDed as obstacle to prevent collision
                    mvmt_classifications.add("$OBSTACLE(" + String.valueOf(this.sensed_object_dist) + ")");
                    mvmt_classifications.add("$!DETECT(C)");
                    mvmt_classifications.add("$!DETECT(N)");
                    mvmt_classifications.add("$DETECT(OBSTACLE)");
                    mvmt_classifications.add("$!DETECT(WALL)");
                    break;
                case "BLACK":
                    mvmt_classifications.add("$WALL(" + String.valueOf(this.sensed_object_dist) + ")");
                    mvmt_classifications.add("$!DETECT(C)");
                    mvmt_classifications.add("$!DETECT(N)");
                    mvmt_classifications.add("$!DETECT(OBSTACLE)");
                    mvmt_classifications.add("$DETECT(WALL)");
                    break;
                case "GREEN": //Nurse color
                    mvmt_classifications.add("$NURSE(" + String.valueOf(this.sensed_object_dist) + ")");
                    mvmt_classifications.add("$!DETECT(C)");
                    mvmt_classifications.add("$DIR(N)");
                    mvmt_classifications.add("NURSE");
                    mvmt_classifications.add("$!DETECT(OBSTACLE)");
                    mvmt_classifications.add("$!DETECT(WALL)");
                    break;
                default:
                    mvmt_classifications.add("$!DETECT(OBSTACLE)");
                    mvmt_classifications.add("$!DETECT(WALL)");
                    mvmt_classifications.add("$!DETECT(N)");
                    break;
            }
        }
        if (!mvmt_classifications.contains("$DETECT(OBSTACLE)")) {
            mvmt_classifications.add("$!DETECT(OBSTACLE)");
        }

        if (!mvmt_classifications.contains("$DETECT(WALL)")) {
            mvmt_classifications.add("$!DETECT(WALL)");
        }

        if (!mvmt_classifications.contains("$DETECT(N)")) {
            mvmt_classifications.add("$!DETECT(N)");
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
        return mvmt_classifications;
    }

    private ArrayList<String> state_fn() {
        ArrayList<String> state_classifications = new ArrayList<String>();
        //classifying battery into full, half, empty
        if (this.battery <2) {
            this.turned_on=false;
        }
        if (this.battery < 20) {
            state_classifications.add("$BATTERY(EMPTY)");
            state_classifications.add("BATTERY");
        } else {
            state_classifications.add("$!BATTERY(EMPTY)");
        }
        if (this.battery >= 90) {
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
        if (this.turned_on == false) {
            state_classifications.add("$TURNING_OFF");
            state_classifications.add("SAVE_STATE");

        }

        if (this.holding_delivery==true) {
            state_classifications.add("$HOLDING_DELIVERY");
            state_classifications.add("DELIVERY");
        } else {
            state_classifications.add("$!HOLDING_DELIVERY");
        }


        state_classifications.add("ROOM("+ String.valueOf(this.room)+")");
        state_classifications.add("NURSE");



        return state_classifications;
    }

    public ArrayList<String> distance_fn() {
        ArrayList<String> distance_classifications = new ArrayList<String>();
        int obj_x_coord = 0;
        int obj_y_coord = 0;
        int offSet = 0;
        while (offSet <= this.sensed_object_dist) {
            offSet++;
        }
        switch (this.direction) {
            case 0: //facing east
                obj_y_coord = this.robot_row+ offSet + 11;
                obj_x_coord = this.robot_col;
                break;
            case 1: //facing north
                obj_x_coord = this.robot_col - offSet-1;
                obj_y_coord = this.robot_row;
                break;
            case 2: //facing west
                obj_y_coord = this.robot_row- offSet-1;
                obj_x_coord = this.robot_col ;
                break;
            case 3: //facing south
                obj_x_coord = this.robot_col+ offSet+11;
                obj_y_coord = this.robot_row ;
                break;
        }
        if (this.sensed_object_dist !=-1) {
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
                case "BLUE": //objects color
                    distance_classifications.add("OBSTACLECOORD(" + String.valueOf(obj_x_coord) + "," + String.valueOf(obj_y_coord) + ")");
                    break;
                case "GREEN":
                    distance_classifications.add("NURSECOORD(" + String.valueOf(obj_x_coord) + "," + String.valueOf(obj_y_coord) + ")");
                    break;
                default:
                    break;
            }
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

        if (this.log) {
            log("Output: " + results.toString());
        }

        this.iteration_num++;
        return results;
    }
}