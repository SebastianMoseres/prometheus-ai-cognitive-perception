package ObjectsAI;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.Objects;

import BasicAI.AITuple;

public class Classification {

    private double battery;
    private double robot_row; // int
    private double robot_col; // int
    public int direction;
    private ArrayList<Float> north_rows;
    private ArrayList<Float> north_cols;
    private ArrayList<String> north_classified;
    private ArrayList<Float> north_distances; // Newly added, store the distances to the detected objects
    private boolean plugged;
    private String delivery; //"O" or "-"
    private ArrayList<String> classifications; //current classifications
    private boolean turned_on; //unless turned false by user or battery at 0, is true
    private int starting; //after the first functions() call, becomes 1.

    /*fields taken from deliveries getters and concerning the state of the tasks queues and current deliveries*/
    //private Tasks deliveries;
    /*
    private LinkedList<Character> emergency_queue; //queue of tasks that the robot has to accomplish that are urgent
    private LinkedList<Character> priority_regular_queue; //queue of tasks that the robot has to accomplish; not urgent
    private boolean current_emergency; //true if the current task to accomplish is an emergency
    */
    private String destination; // position of the destination if currently delivering or "-" otherwise

    private int charge_x; // x-coordinate of the charging station
    private int charge_y; // y-coordinate of the charging station
    private int nurse_x; // x-coordinate of the nursing station
    private int nurse_y; // y-coordinate of the nursing station

    public Classification(ArrayList<AITuple> simulator_output){
        this.north_cols = new ArrayList<>();
        this.north_rows = new ArrayList<>();
        this.north_classified = new ArrayList<>();
        this.north_distances = new ArrayList<>();
        this.direction = -1; // or 0?
        this.robot_col = -1;
        this.robot_row = -1;
        //this.deliveries = deliveries; // old implementation of tasks : load a list of tasks from file
        this.destination = "-";
        this.delivery = "-";
        this.turned_on = true;
        this.starting = 0;
        this.plugged = false;
        setLocations(simulator_output);
    }

    public void addInitialInfo(ArrayList<AITuple> simulator_output, String configFile) throws IOException{
        BufferedReader reader = null;
        try{
            reader = new BufferedReader(new FileReader(configFile));
            String line;
            line = reader.readLine();
            while ((!line.equalsIgnoreCase("#EndFile"))){
                if (line.startsWith("#") || line.isEmpty()){
                    line = reader.readLine();
                }
                else if (line.equalsIgnoreCase("RobotInfo=")){
                    line = reader.readLine();
                    while (!line.contains("=")){
                        if (line.startsWith("#") || line.isEmpty()){
                            line = reader.readLine();
                        }
                        String[] parts = line.split(":");
                        if (parts.length != 2) continue;
                        String tag = parts[0].trim();
                        AITuple initialInfo;
                        initialInfo = null;
                        if (tag.equals("Battery") || tag.equals("XPos") || tag.equals("YPos")){
                            float fValue = Float.parseFloat(parts[1].trim());
                            initialInfo = new AITuple("RobotInfo", tag, fValue);
                        } else if (tag.equals("Orientation")){
                            int iValue = Integer.parseInt(parts[1].trim());
                            initialInfo = new AITuple("RobotInfo", tag, iValue);
                        }
                        else if (tag.equals("plugged") || tag.equals("delivery")) {
                            String sValue = parts[1].trim();
                            initialInfo = new AITuple("RobotInfo", tag, sValue);
                        }
                        simulator_output.add(initialInfo);
                        line = reader.readLine();
                    }
                }
                else if (line.equalsIgnoreCase("SensorDetect=")){
                    line = reader.readLine();
                    while (!line.contains("=")){
                        if (line.startsWith("#") || line.isEmpty()){
                            line = reader.readLine();
                        }
                        String[] parts = line.split(":");
                        if (parts.length != 2) continue;
                        String tag = parts[0].trim();
                        AITuple initialInfo = null;
                        if (tag.equals("DetectedObjXPos") || tag.equals("DetectedObjYPos")
                                || tag.equals("Distance")){
                            float fValue = Float.parseFloat(parts[1].trim());
                            initialInfo = new AITuple("SensorDetect", tag, fValue);
                        } else if (tag.equals("DetectedObjType")){
                            String sValue = parts[1].trim();
                            initialInfo = new AITuple("SensorDetect", tag, sValue);
                        }
                        simulator_output.add(initialInfo);
                        line = reader.readLine();
                    }
                } else if (line.equalsIgnoreCase("TaskDetect=")){
                    line = reader.readLine();
                    String[] parts = line.split(":");
                    if (parts.length != 2) continue;
                    String tag = parts[0].trim();
                    String sValue = parts[1].trim();
                    if (tag.equalsIgnoreCase("Destination")){
                        AITuple initialInfo = new AITuple("TaskDetect", tag, sValue);
                        simulator_output.add(initialInfo);
                    }
                    line = reader.readLine();
                }
            }
        }
        finally {
            if (reader != null) {
                reader.close();
            }
        }
    }
    //TODO: set locations to middle of area
    public void setLocations(ArrayList<AITuple> simulator_output){
        for (AITuple ait: simulator_output){
            if (ait.category.equalsIgnoreCase("map")){
                int row = 0;
                int col = 0;
                for (int i = 0; i < ait.tag.length(); i++){
                    if (ait.tag.charAt(i) == ','){
                        row++;
                        col = 0;
                    } else if (ait.tag.charAt(i) == 'C'){
                        this.charge_x = row;
                        this.charge_y = col;
                    } else if (ait.tag.charAt(i) == 'N'){
                        this.nurse_x = row;
                        this.nurse_y = col;
                    }
                }
            }
        }
    }
    public ArrayList<AITuple> functions(ArrayList<AITuple> simulator_output) throws IOException {
        ArrayList<String> classifications=new ArrayList<>();
        ArrayList<AITuple> results = new ArrayList<>();
        getInfo(simulator_output);

        ArrayList<String> touch_classifications=touching();
        for (String classi3: touch_classifications){
            classifications.add(classi3);
        }
        ArrayList<String> IR_classifications = IR_class_FN();
        for (String classi: IR_classifications){
            classifications.add(classi);
        }
        ArrayList<String> state_classifications = state_fn();
        for (String classi2: state_classifications){
            classifications.add(classi2);
        }

        ArrayList<String> distance_classifications=distances();
        for (String classi4: distance_classifications){
            classifications.add(classi4);
        }

        //If starting==0, indicating function first time being called
        //add WAITING to activate the initial KNNs and let the robot process current states
//        if (this.starting==0){
//            this.starting=1;
//            classifications.add("$WAITING");
//        }

        for (String s: classifications){
            results.add(new AITuple("Fact", s));
        }
        return results;
    }



    private void getInfo(ArrayList<AITuple> simulator_output) {
        for (AITuple t : simulator_output) {
            if ("RobotInfo".equals(t.category)) {
                switch (t.tag) {
                    case "Battery": // Robot Battery
                        if (t.type == 'f' && t.fValue != 0.0f) {
                            this.battery = t.fValue;
                        }
                        break;
                    case "XPos": // Robot X-Position
                        if (t.type == 'f' && t.fValue != 0.0f) {
                            this.robot_row = t.fValue;
                        }
                        break;
                    case "YPos": // Robot Y-Position
                        if (t.type == 'f' && t.fValue != 0.0f) {
                            this.robot_col = t.fValue;
                        }
                        break;
                    case "Orientation": // Robot Orientation
                        if (t.type == 'i') {
                            this.direction = t.iValue;
                        }
                        break;
                    case "plugged": // plugged
                        if (t.type == 's' && t.sValue != null) {
                            switch (t.sValue) {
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
                        }
                        break;
                    case "delivery": // delivery
                        if (t.type == 's' && t.sValue != null) {
                            if ("O".equals(t.sValue) || "-".equals(t.sValue)) {
                                this.delivery = t.sValue;
                            } else {
                                System.out.println("Classification Error - Invalid delivery.");
                            }
                        }
                        break;
                    default:
                        System.out.println("Classification Error - Unknown tag: " + t.tag);
                        break;
                }
            } else if ("SensorDetect".equals(t.category)) {
                switch (t.tag) {
                    case "DetectedObjType": // Detected Object Type
                        if (t.type == 's' && t.sValue != null && t.sValue.length() == 1) {
                            this.north_classified.add(t.sValue);
                        } else {
                            System.out.println("The TupleNode tag is null or does not contain exactly one character");
                        }
                        break;
                    case "DetectedObjXPos": // Detected Object X-Position
                        if (t.type == 'f' && t.fValue != 0.0f) {
                            this.north_rows.add(t.fValue);
                        }
                        break;
                    case "DetectedObjYPos": // Detected Object Y-Position
                        if (t.type == 'f' && t.fValue != 0.0f) {
                            this.north_cols.add(t.fValue);
                        }
                        break;
                    case "Distance": // Detected Object Distance to robot
                        if (t.type == 'f' && t.fValue != 0.0f) {
                            this.north_distances.add(t.fValue);
                        }
                        break;
                    default:
                        System.out.println("Unknown tag: " + t.tag);
                        break;
                }
            } else if ("TaskDetect".equals(t.category)){
                switch (t.tag) {
                    case "Destination":
                        if (t.type == 's' && t.sValue != null) { // this string has syntax: "x,y" where x and y are integers representing position
                            this.destination = t.sValue;
                        }
                        break;
                    default:
                        System.out.println("Unknown tag: " + t.tag);
                        break;
                }
            }
        }
    }

    /*
     * Returns information related to proximity to touching also added some location information
     */
    private ArrayList<String> touching(){
        ArrayList<String> IR_classifications = new ArrayList<>();

        for (int i = 0; i < this.north_distances.size(); i++){
            if (this.north_distances.get(i) == 0) { // distance = 0 means touching
                String classified = this.north_classified.get(i).toString();
                if (classified.equals("C")) {
                    IR_classifications.add("$AT(C)"); // Charging Station
                } else if (classified.equals("N")) {
                    IR_classifications.add("$AT(N)"); // Nursing Station
                } else if (classified.equals("X")) {
                    IR_classifications.add("$TOUCHING(X)"); // Wall
                } else if (classified.equals("H")) {
                    IR_classifications.add("$TOUCHING(H)"); // Human
                } else if (classified.equals("O")) {
                    IR_classifications.add("$TOUCHING(O)"); // Object
                } else {
                    System.out.println("Classification Error - Unknown classification: " + classified);
                }
            }
        }

        // based on given charging & nursing station info
        if (this.robot_row == this.charge_x && this.robot_col == this.charge_y)IR_classifications.add("$AT(C)");
        if (this.robot_row == this.nurse_x && this.robot_col == this.nurse_y)IR_classifications.add("$AT(N)");

        // Not Touching
        if (!IR_classifications.contains("$AT(C)")){ IR_classifications.add("$!AT(C)"); }
        if (!IR_classifications.contains("$AT(N)")){ IR_classifications.add("$!AT(N)"); }
        if (!IR_classifications.contains("$TOUCHING(X)")){ IR_classifications.add("$!TOUCHING(X)"); }
        if (!IR_classifications.contains("$TOUCHING(H)")){ IR_classifications.add("$!TOUCHING(H)"); }
        if (!IR_classifications.contains("$TOUCHING(O)")){ IR_classifications.add("$!TOUCHING(O)"); }

        // At Destination
        if (this.destination != "-"){
            if (this.robot_row == this.destination.charAt(0) && this.robot_col == this.destination.charAt(2)){
                IR_classifications.add("$AT(D)");
            }
        }
        if (!IR_classifications.contains("$AT(D)")) {IR_classifications.add("$!AT(D)");}

        // At rooms (may need to delete this part after not using markers)
        /*
        ArrayList<Integer> room_rows = this.markers.getRooms_row();
        ArrayList<Integer> room_cols = this.markers.getRooms_col();

        for (int cur_room_num = 2; cur_room_num < room_rows.size(); cur_room_num++) { // index 0 & 1 stores charging & nursing
            if (this.robot_row == room_rows.get(cur_room_num) && this.robot_col == room_cols.get(cur_room_num)) {
                IR_classifications.add("$AT(" + cur_room_num + ")");
                if ((""+cur_room_num) == this.delivery_room && this.delivery == "-") {
                    this.deliveries.taskAccomplished();
                }
                break;
            }
        }

        for (int i = 2; i < room_rows.size(); i++) {
            if (!IR_classifications.contains("$AT(" + i + ")")) {
                IR_classifications.add("$!AT(" + i + ")");
            }
        }
        */
        return IR_classifications;
    }

    private ArrayList<String> IR_class_FN() {
        ArrayList<String> IR_classifications = new ArrayList<>();
        ArrayList<String> room_numbers = new ArrayList<>();
        ArrayList<String> other_locations = new ArrayList<>();

        for (int i = 0; i < this.north_classified.size(); i++) {
            String classified = this.north_classified.get(i);
            if ("O".equals(classified) || "X".equals(classified) || "H".equals(classified)) {
                if (this.direction == 0) {
                    if (this.robot_row + 1 == this.north_rows.get(i) && this.robot_col + 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHEAST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHEAST(" + classified + ")");
                    }
                    if (this.robot_row - 1 == this.north_rows.get(i) && this.robot_col + 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHWEST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHWEST(" + classified + ")");
                    }
                } else if (this.direction == 1) {
                    if (this.robot_row - 1 == this.north_rows.get(i) && this.robot_col + 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHEAST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHEAST(" + classified + ")");
                    }
                    if (this.robot_row - 1 == this.north_rows.get(i) && this.robot_col - 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHWEST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHWEST(" + classified + ")");
                    }
                } else if (this.direction == 2) {
                    if (this.robot_row - 1 == this.north_rows.get(i) && this.robot_col - 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHEAST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHEAST(" + classified + ")");
                    }
                    if (this.robot_row + 1 == this.north_rows.get(i) && this.robot_col - 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHWEST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHWEST(" + classified + ")");
                    }
                } else if (this.direction == 3) {
                    if (this.robot_row + 1 == this.north_rows.get(i) && this.robot_col - 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHEAST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHEAST(" + classified + ")");
                    }
                    if (this.robot_row + 1 == this.north_rows.get(i) && this.robot_col + 1 == this.north_cols.get(i)) {
                        IR_classifications.add("$IMM_NORTHWEST(" + classified + ")");
                    } else {
                        IR_classifications.add("$!IMM_NORTHWEST(" + classified + ")");
                    }
                }
            } else if (Character.isDigit(classified.charAt(0))) {
                room_numbers.add(classified);
            } else {
                if (other_locations.contains(classified) || IR_classifications.contains("$DIR(" + classified + ")")){
                    continue;
                }
                other_locations.add(classified);
                IR_classifications.add("$DIR(" + classified + ")");
            }
        }

//        for (String room_number : room_numbers) {
//            IR_classifications.add("$DIR(" + room_number + ")");
//        }
//
//        ArrayList<Integer> markers_row = this.markers.getRooms_row();
//        ArrayList<Integer> markers_col = this.markers.getRooms_col();
//        for (int i = 2; i <= markers_row.size(); i++) {
//            if (!IR_classifications.contains("$DIR(" + i + ")")) {
//                IR_classifications.add("$!DIR(" + i + ")");
//            }
//        }
        if (!other_locations.contains("C")) {
            IR_classifications.add("$!TO(C)");
        } else {
            IR_classifications.add("$TO(C)");
        }
        if (!other_locations.contains("N")) {
            IR_classifications.add("$!TO(N)");
        } else {
            IR_classifications.add("$TO(N)");
        }

        return IR_classifications;
    }

    /*
     * Returns the classifications related to the state
     */
    private ArrayList<String> state_fn() throws IOException {
        /*
        this.emergency_queue=this.deliveries.getEmergencyQueue();
        this.priority_regular_queue=this.deliveries.getPriorityRegularQueue();
        this.current_emergency=this.deliveries.isCurrentEmergency();
        */
        //this.delivery_room=""+this.deliveries.getDeliveryRoom();

        ArrayList<String> state_classifications = new ArrayList<>();
        state_classifications.add("$!DELIVERING(C)");
        state_classifications.add("$!DELIVERING(N)");

        state_classifications.add("DIR:" + this.direction + " ROW:" + this.robot_row + " COL:" + this.robot_col);

        if (this.battery<=20){
            state_classifications.add("$EMPTY_BATTERY");
        } else {
            state_classifications.add("$!EMPTY_BATTERY");
        }

        if (this.battery>=50 && this.battery<100){
            state_classifications.add("$HALF_BATTERY");
        }
        if (this.battery>=100) {
            state_classifications.add("$FULL_BATTERY");
        } else {
            state_classifications.add("$!FULL_BATTERY");
        }
        if (this.plugged==true){
            state_classifications.add("$PLUGGED");
        } else {
            state_classifications.add("$!PLUGGED");
        }
        if (Objects.equals(this.delivery, "O")){
            state_classifications.add("$DELIVERY");
        } else {
            state_classifications.add("$!DELIVERY");
        }
        if (this.destination != "-"){
            state_classifications.add("$DELIVERING("+this.destination+")");
        } else {
            state_classifications.add("$!DELIVERING");
        }
        state_classifications.add("$WAITING");
//        if (this.destination=="-" && this.battery>21 && this.delivery=="-"){
//            state_classifications.add("$WAITING");
//        } else {
//            state_classifications.add("$!WAITING");
//        }
        if (this.destination!="-" && this.delivery!="O") {
            state_classifications.add("$PICKING(N)");
        } else {
            state_classifications.add("$!PICKING(N)");
        }
        if (turned_on!=true || this.battery==0){
            state_classifications.add("$TURNING_OFF");
        }
        /*
        if (!this.emergency_queue.isEmpty()) {
            state_classifications.add("$QUEUE(EMERGENCY)");
        } else {
            state_classifications.add("$!QUEUE(EMERGENCY)");
        }
        if (this.current_emergency==true){
            state_classifications.add("$EMERGENCY");
        } else {
            state_classifications.add("$!EMERGENCY");
        }
        if (!this.priority_regular_queue.isEmpty()){
            state_classifications.add("$QUEUE(TASK)");
        } else {
            state_classifications.add("$!QUEUE(TASK)");
        }
        */
        return state_classifications;
    }

    /*
     *returns the coordinates of objects that the IR sensors can detect and that the classifier can classify
     */
    private ArrayList<String> distances(){
        ArrayList<String> distance_objects=new ArrayList<>();
        for (int i=0;i<this.north_classified.size();i++){
            if (this.north_classified.get(i)=="H"||this.north_classified.get(i)=="O"){
                distance_objects.add("IR:" + this.north_classified.get(i) + " ROW:" + this.north_rows.get(i) + " COL:" + this.north_cols.get(i));
            }
        }
        return distance_objects;
    }

}
