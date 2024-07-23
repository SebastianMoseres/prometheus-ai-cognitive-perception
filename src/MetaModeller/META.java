package MetaModeller;

import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.io.IOException;
import java.util.ArrayList;
import ObjectsAI.*;

public class META {
    private ArrayList<String> facts;
    private ArrayList<String> recommendations;
    private ArrayList<Goal> goals;
    private ArrayList<Double> h_rows;
    private ArrayList<Double> h_cols;
    private ArrayList<Double> o_rows;
    private ArrayList<Double> o_cols;
    private Map localMap;
    private double dir;
    private double robot_row;
    private double robot_col;
    private double battery;
    private boolean plugged; //true if robot plugged, false otherwise
    private char delivery; //object to deliver (either 'O' or '-' if no object to deliver)
    private int destination_x; //place to deliver to
    private int destination_y;
    private boolean turned_on; //false if robot turning off
    private boolean task_to_do; // true if the robot is currently engaged in a task
    private Goal active_goal; //goal the robot is currently pursuing
    private ArrayList<Double> current_scores; //scores for current cmnds based on the active goal.(same index mapping as command)
    private char current_room; //room where the robot is

    //private boolean current_emergency; //true if the current delivery is an emergency
    //private boolean emergency_queue_empty; //true if the emergency queue is empty
    //private boolean regular_queue_empty; //true if the regular queue and priority queue are empty

    META(ArrayList<Goal> goals, Map initMap) {
        this.facts = new ArrayList<String>();
        this.recommendations = new ArrayList<String>();
        this.goals = goals;
        this.localMap = initMap;
        this.active_goal = null;
    }
    public AITuple think(int depth, ArrayList<AITuple> inputData, ArrayList<String> facts, ArrayList<String> recommendations) throws Exception {
        this.facts.clear();
        this.recommendations.clear();
        this.facts                  = facts;
        this.recommendations        = recommendations;
        modeler(facts);

        //updating the local Map in every goal for accurate scoring
        for (Goal goal:this.goals){
            goal.set_map(this.localMap);
        }
        //if no active goal because robot just started, need to get a goal
        if (this.active_goal==null) {
            for (Goal goal : this.goals) {
                if (goal.getname().equals("#GOAL(GET_TO_NURSE)") && this.delivery == '-' && this.battery > 21)
                    this.active_goal = goal;
                if (goal.getname().equals("#GOAL(GET_TO_CHARGER)") && this.battery <= 21) this.active_goal = goal;
                if (goal.getname().equals("#GOAL(DELIVER)") && this.battery > 21 && this.delivery == 'O')
                    this.active_goal = goal;
            }
        }
        //no need to call evaluator if the robot is getting turned off, the only command to execute is to save everything
        if (this.turned_on) {
            evaluator();
        }
        AITuple result = new AITuple("command", planner());


        return result;
    }
    //updates states and local map with new facts
    public void modeler(ArrayList<String> facts) throws IOException {
        // Detection Distances
        ArrayList<String> distances = new ArrayList<>();
        distances= detectDistanceObjects_andsetcoordinates(facts);

        // Reset the coordinates for H-detection and O-detection
        h_rows = new ArrayList<>();
        h_cols = new ArrayList<>();
        o_rows = new ArrayList<>();
        o_cols = new ArrayList<>();

        // Update distance information extracted from facts
        for (String triple: distances){
            String[] parts = triple.split(" ");
            String ir = parts[0].substring(3);
            String row = parts[1].substring(4);
            String col = parts[2].substring(4);
            if (ir.equals("H")){
                h_rows.add(Double.parseDouble(row));
                h_cols.add(Double.parseDouble(col));
            } else {
                o_rows.add(Double.parseDouble(row));
                o_cols.add(Double.parseDouble(col));
            }
        }

        //updating the local map based on facts
        this.localMap.clearMap();
        this.localMap.updateMap(o_rows,o_cols,h_rows,h_cols);
        this.localMap.setRobot(this.robot_row, this.robot_col, this.dir);

        //updating the state related fields based on the classification
        if (facts.contains("$EMPTY_BATTERY")) {this.battery=20;} ///////////
        if (facts.contains("$HALF_BATTERY")) {this.battery=51;}
        if (facts.contains("$FULL_BATTERY")) {this.battery=100;}

        if (facts.contains("$PLUGGED")) {this.plugged=true;}
        if (facts.contains("$!PLUGGED")) {this.plugged=false;}

        if (facts.contains("$DELIVERY")) {this.delivery='O';}
        if (facts.contains("$!DELIVERY")) {this.delivery='-';}

        this.destination_x=-1;
        this.destination_y=-1;
        this.current_room='-';   ///////// could be N, C, or D which stands for destination

        for (String classification : facts) {
            if (classification.startsWith("$DELIVERING(")) {
                try {
                    int index = classification.indexOf('(')+1;
                    this.destination_x = classification.charAt(index);
                    this.destination_y = classification.charAt(index+2);
                } catch (IndexOutOfBoundsException e) {
                    System.out.println("META error: Index out of bound when extracting destination.");
                }
            }
            if (classification.startsWith("$AT(")){
                try {
                    int index = classification.indexOf('(')+1;
                    this.current_room = classification.charAt(index);
                } catch (IndexOutOfBoundsException e) {
                    System.out.println("META error: Index out of bound when extracting current room.");
                }
            }
        }

        //this.emergency_queue_empty= !facts.contains("$QUEUE(EMERGENCY)");
        //this.current_emergency= facts.contains("$EMERGENCY");
        //this.regular_queue_empty= !facts.contains("$QUEUE(TASK)");

        this.turned_on= !facts.contains("$TURNING_OFF");
        this.task_to_do= !facts.contains("$WAITING");
    }
    public ArrayList<String> detectDistanceObjects_andsetcoordinates(ArrayList<String> inputList) {
        ArrayList<String> detectedDistances = new ArrayList<>();

        for (String classification : inputList) {
            //case where markers info
            if (classification.startsWith("IR:") && classification.contains("ROW:") && classification.contains("COL:")) {
                detectedDistances.add(classification);
            }
            //case where robot's info
            if (classification.startsWith("DIR:") && classification.contains("ROW:") && classification.contains("COL:")) {
                String[] parts = classification.split(" ");
                double direction = extract_value(parts[0], "DIR:");
                double Row = extract_value(parts[1], "ROW:");
                double Col = extract_value(parts[2], "COL:");
                //setting the appropriate fields related to the robot's coordinates and direction
                this.dir=direction;
                this.robot_row=Row;
                this.robot_col=Col;
            }

        }
        return detectedDistances;
    }
    //helper method for the helper method that detect distance objects and sets coordinates
    public static double extract_value(String part, String fieldName) {
        int startIndex = fieldName.length();
        String valueString = part.substring(startIndex);
        return Double.parseDouble(valueString);
    }
    public void evaluator() throws IOException {
        //these are the locations to maintain in case robot has to stay put
        //ie waiting for order at nurse or charging at charging station
        char location = '-';
        if (this.active_goal.getname().equals("#GOAL(STAY_PUT)")) {
            if (this.facts.contains("$AT(N)")) {
                location = 'N';
            }
            if (this.facts.contains("$AT(C)")) {
                location = 'C';
            }
            if (this.facts.contains("$AT(D)")) {
                location = 'D';
            }
        }

        if (this.recommendations != null) {
            //a command in the recommendations field and a score in the current_scores field belong to the same command
            //if they have the same index
            this.current_scores = this.active_goal.goal_scoring(this.recommendations, this.destination_x, this.destination_y, location);///////////
            this.recommendations = this.active_goal.commands_scored();
        }
    }
    public String planner() throws IOException {
        //If needs to turn off, no other case matters.
        if (!this.turned_on){
            return "#SAVE_STATE []";

        }
        //if no command, A*
        if (this.recommendations==null) {
            this.recommendations = new ArrayList<>();
            this.recommendations.add("#STEP_RIGHT []");
            this.recommendations.add("#STEP_LEFT []");
            this.recommendations.add("#TURN(90)"); //turn right
            this.recommendations.add("#TURN(270)"); //turn left
            this.recommendations.add("#TURN(180)"); //turn back
            this.recommendations.add("#WAIT []");
            this.recommendations.add("#STEP []");

            if (this.facts.contains("$AT(C)")) {
                this.recommendations.add("#PLUG []");
                this.recommendations.add("#UNPLUG []");
                this.recommendations.add("#CHARGE []");
            }
            if (this.facts.contains("$AT(N)")) {
                this.recommendations.add("#TAKE_DELIVERY []");
            }
            if (this.facts.contains("$AT(D)")) {
                this.recommendations.add("#DELIVER []");
            }
            String cmd = get_best_command();
            return cmd;
        }

        //so no more need to be safe, going back to the command that was interrupted to prevent a collision
        if (this.active_goal.getname().equals("#GOAL(BE_SAFE)")){
            //case 1: interrupted getting to charger (ie interrupted an interrupt, so 2 interrupted goals in list)
            for (Goal goal : this.goals) {
                if (goal.getname().equals("#GOAL(GET_TO_CHARGER)") && goal.get_state() == 1) {
                    this.active_goal = goal;
                    this.active_goal.set_state(0);
                }
            }

            //case 2: interrupted a goal that isnt an interrupt in itself
            //if the active goal isnt get to charger, find the active goal by the one that had state of 1, reset to 0 and continue
            if (!this.active_goal.getname().equals("#GOAL(GET_TO_CHARGER)")){
                for (Goal goal : this.goals) {
                    if (goal.get_state() == 1) {
                        this.active_goal = goal;
                        this.active_goal.set_state(0);
                    }
                }
            }

            //case where be safe never interrupted anything in the first place?
            if (this.active_goal.getname().equals("#GOAL(BE_SAFE)")) {
                this.active_goal = null;
                for (Goal goal : this.goals) {
                    if (goal.getname().equals("#GOAL(GET_TO_NURSE)") && this.delivery == '-') {
                        this.active_goal = goal;
                    }
                    if (goal.getname().equals("#GOAL(DELIVER)") && this.delivery == 'O') {
                        this.active_goal = goal;
                    }
                }

            }

            //calling evaluator to evaluate the new goal following the end of the interrupt
            evaluator();
        }

        //interruption due to having to charge or object collision risk
        //stay put can never be interrupted since not waisting battery and not moving (ie no collision risk)
        if (!this.active_goal.getname().equals("#GOAL(STAY_PUT)")) {

            //due to object collision risk
            if (this.facts.contains("$TOUCHING(O)") ||this.facts.contains("$TOUCHING(H)")) {
                //choosing between stepping right and stepping left by seeing what is closer to achieving the
                //interrupted goal
                if (this.recommendations.contains("#STEP_RIGHT []") && this.recommendations.contains("#STEP_LEFT []")) {
                    double score_right = this.current_scores.get(this.recommendations.indexOf("#STEP_RIGHT []"));
                    double score_left = this.current_scores.get(this.recommendations.indexOf("#STEP_LEFT []"));
                    if (this.active_goal.getRuleFormula().equals("MIN")) {
                        if (!this.active_goal.getname().equals("#GOAL(BE_SAFE)")) {
                            this.active_goal.set_state(1);
                            for (Goal goal: this.goals){
                                if (goal.getname().equals("#GOAL(BE_SAFE)")){
                                    this.active_goal=goal;
                                }
                            }
                        }
                        if (score_left < score_right) {
                            return "#STEP_LEFT []";
                        } else {
                            return "#STEP_RIGHT []";
                        }
                    } else {
                        if (!this.active_goal.getname().equals("#GOAL(BE_SAFE)")) {
                            this.active_goal.set_state(1);
                            for (Goal goal: this.goals){
                                if (goal.getname().equals("#GOAL(BE_SAFE)")){
                                    this.active_goal=goal;
                                }
                            }
                        }

                        if (score_left > score_right) {
                            return "#STEP_LEFT []";
                        } else {
                            return "#STEP_RIGHT []";
                        }
                    }
                } else if  (this.recommendations.contains("#TURN(90)") && this.recommendations.contains("#TURN(270)")) {
                    double score_right = this.current_scores.get(this.recommendations.indexOf("#TURN(90)"));
                    double  score_left = this.current_scores.get(this.recommendations.indexOf("#TURN(270)"));
                    if (this.active_goal.getRuleFormula().equals("MIN")) {
                        if (!this.active_goal.getname().equals("#GOAL(BE_SAFE)")) {
                            this.active_goal.set_state(1);
                            for (Goal goal: this.goals){
                                if (goal.getname().equals("#GOAL(BE_SAFE)")){
                                    this.active_goal=goal;
                                }
                            }
                        }
                        if (score_left < score_right) {
                            return "#TURN(270)";
                        } else {
                            return "#TURN(90)";
                        }
                    } else {
                        if (!this.active_goal.getname().equals("#GOAL(BE_SAFE)")) {
                            this.active_goal.set_state(1);
                            for (Goal goal: this.goals){
                                if (goal.getname().equals("#GOAL(BE_SAFE)")){
                                    this.active_goal=goal;
                                }
                            }
                        }
                        if (score_left > score_right) {
                            return "#TURN(270)";
                        } else {
                            return "#TURN(90)";
                        }
                    }
                }

                if (!this.active_goal.getname().equals("#GOAL(BE_SAFE)")) {
                    this.active_goal.set_state(1);
                    for (Goal goal: this.goals){
                        if (goal.getname().equals("#GOAL(BE_SAFE)")){
                            this.active_goal=goal;
                        }
                    }
                }

                if (this.recommendations.contains("#STEP_RIGHT []")) {
                    return "#STEP_RIGHT []";
                }
                if (this.recommendations.contains("#STEP_LEFT []")) {
                    return "#STEP_LEFT []";
                }
                if (this.recommendations.contains("#TURN(270)")) {
                    return "#TURN(270)";
                }
                if (this.recommendations.contains("#TURN(90)")) {
                    return "#TURN(90)";
                }
            }

            //interruption due to having to charge
            if (this.battery<21){
                if (!this.active_goal.getname().equals("#GOAL(GET_TO_CHARGER)")) {
                    this.active_goal.set_state(1);
                    for (Goal goal: this.goals){
                        if (goal.getname().equals("#GOAL(GET_TO_CHARGER)")){
                            this.active_goal=goal;
                        }
                    }
                    //return the best command that allows to get to charger
                    return get_best_command();
                }
            }
        }

        if (this.active_goal.getname().equals("#GOAL(DELIVER)")){
            //if already got to delivery room, deliver and then change goal to getting to nurse
            if (this.current_room == 'D' && this.delivery=='O'){
                if (this.recommendations.contains("#DELIVER []")) {
                    for (Goal goal: this.goals){
                        if (goal.getname().equals("#GOAL(GET_TO_NURSE)")){
                            this.active_goal=goal;
                        }
                    }
                    return "#DELIVER []";
                }
            }
            //if already got to delivery room and done delivering, then change goal to getting to nurse
            if (this.current_room== 'D' && this.delivery=='-'){
                //should get to nurse. (either to wait or to get a new delivery object)
                for (Goal goal: this.goals){
                    if (goal.getname().equals("#GOAL(GET_TO_NURSE)")){
                        this.active_goal=goal;
                    }
                }

                return get_best_command();
            }
        }

        if (this.active_goal.getname().equals("#GOAL(GET_TO_NURSE)")){
            //if getting to nurse to pick a delivery, pick it
            if (this.facts.contains("$AT(N)") && this.delivery=='-' && this.destination_x != -1 && this.destination_y != -1){
                if (this.recommendations.contains("#TAKE_DELIVERY []")) {
                    for (Goal goal: this.goals){
                        if (goal.getname().equals("#GOAL(DELIVER)")) {this.active_goal=goal;}
                    }
                    return "#TAKE_DELIVERY []";
                }
            }
            //if already picked the delivery up, then start delivering
            if (this.facts.contains("$AT(N)") && this.delivery=='O' && this.destination_x != -1 && this.destination_y != -1){
                this.active_goal=null; //should now get to deliver
                for (Goal goal: this.goals){
                    if (goal.getname().equals("#GOAL(DELIVER)")) {this.active_goal=goal;}
                }
                return get_best_command();
            }

            //no delivery to conduct, only have to wait at nurse for one.
            if (this.facts.contains("$AT(N)") && this.delivery=='-' && this.destination_x == -1 && this.destination_y == -1 && this.battery>21){
                //should start waiting
                this.active_goal=null;
                for (Goal goal: this.goals){
                    if (goal.getname().equals("#GOAL(STAY_PUT)")) {this.active_goal=goal;}
                }
                if (this.recommendations.contains("#WAIT []")) {return "#WAIT []";}
            }

        }

        if (this.active_goal.getname().equals("#GOAL(STAY_PUT)")) {
            //case 1: charging
            //plugging
            if (this.facts.contains("$AT(C)") && this.battery < 21 && this.plugged == false) {
                if (this.recommendations.contains("#PLUG []")) return "#PLUG []";
            }

            /*
            //charging (interrupted only if emergency queue not empty or current emergency and is at least 50 battery)
            if (this.facts.contains("$AT(C)") && this.battery < 100 && this.plugged == true && this.emergency_queue_empty == true && this.current_emergency == false) {
                if (this.recommendations.contains("#CHARGE []")) return "#CHARGE []";
            }
            //charging (interrupted only if emergency queue not empty or current emergency and is at least 50 battery)
            if (this.facts.contains("$AT(C)") && this.battery < 50 && this.plugged == true && this.emergency_queue_empty == false && this.current_emergency == false) {
                if (this.recommendations.contains("#CHARGE []")) return "#CHARGE []";
            }

            if (this.facts.contains("$AT(C)") && this.battery < 50 && this.plugged == true && this.current_emergency == true) {
                if (this.recommendations.contains("#CHARGE []")) return "#CHARGE []";
            }
            */

            if (this.facts.contains("$AT(C)") && this.battery < 100 && this.plugged == true) {
                if (this.recommendations.contains("#CHARGE []")) return "#CHARGE []";
            }

            //unplugging
            /*
            if (this.facts.contains("$AT(C)") && this.battery > 49 && this.plugged == true && this.emergency_queue_empty == false && this.current_emergency == false) {
                if (this.recommendations.contains("#UNPLUG []")) return "#UNPLUG []";
            }
            if (this.facts.contains("$AT(C)") && this.battery > 49 && this.plugged == true && this.current_emergency == true) {
                if (this.recommendations.contains("#UNPLUG []")) return "#UNPLUG []";
            }
            */
            if (this.facts.contains("$AT(C)") && this.battery == 100 && this.plugged == true) {
                if (this.recommendations.contains("#UNPLUG []")) return "#UNPLUG []";
            }

            //done charging (either bc of emergency[in queue or an interrupted one] or bc at 100 battery)

            /*
            //case 1: an emergency was interrupted to charge. in this case, if a goal was interrupted get back to it.
            //if no goal was interrupted, then go to nurse to pick delivery or deliver if already in possession of delivery
            if (this.facts.contains("$AT(C)") && this.battery > 49 && this.plugged == false && this.current_emergency == true) {
                this.active_goal = null;
                //case 1: getting back to interrupted delivery
                for (Goal goal : this.goals) {
                    if (goal.get_state() == 1) {
                        this.active_goal = goal;
                        this.active_goal.set_state(0);
                    }
                }
                //case 2: no goal was interrupted
                if (this.active_goal == null) {
                    for (Goal goal : this.goals) {
                        if (goal.getname().equals("#GOAL(GET_TO_NURSE)") && this.delivery == '-') {
                            this.active_goal = goal;
                        }
                        if (goal.getname().equals("#GOAL(DELIVER)") && this.delivery == 'O') {
                            this.active_goal = goal;
                        }
                    }
                }
                return get_best_command();

            }

            // case 2: there is an emergency in queue. check if something was interrupted and set it back to 0, then get to nurse to pick the delivery
            //(the emergency being in queue implies it has not been picked yet)
            if (this.facts.contains("$AT(C)") && this.battery > 49 && this.plugged == false && this.emergency_queue_empty == false && this.current_emergency == false) {
                for (Goal goal : this.goals) {
                    if (goal.get_state() == 1) {
                        goal.set_state(0);
                    }
                }
                for (Goal goal : this.goals) {
                    if (goal.getname().equals("#GOAL(GET_TO_NURSE)")) {
                        this.active_goal = goal;
                    }

                }
                return get_best_command();
            }
            */

            //case 3: no emergency in queue, check if something was interrupted to get back to it.
            // else, get to nurse (either to wait or to pick a delivery up that isnt an emergency)
            if (this.facts.contains("$AT(C)") && this.battery>=99 && this.plugged == false) {
                this.active_goal = null;
                for (Goal goal : this.goals) {
                    if (goal.get_state() == 1) {
                        goal.set_state(0);
                        this.active_goal = goal;
                    }
                }
                if (this.active_goal == null) {
                    for (Goal goal : this.goals) {
                        if (goal.getname().equals("#GOAL(GET_TO_NURSE)") && this.delivery == '-') {
                            this.active_goal = goal;
                        }
                        if (goal.getname().equals("#GOAL(DELIVER)") && this.delivery == 'O') {
                            this.active_goal = goal;
                        }
                    }
                }
                return get_best_command();

            }

            if (this.facts.contains("$AT(N)") && this.battery < 2) {
                for (Goal goal : this.goals) {
                    if (goal.getname().equals("#GOAL(GET_TO_CHARGER)")) {
                        this.active_goal = goal;
                    }
                }
                return get_best_command();
            }



            //Case 2: waiting for delivery
            if (this.facts.contains("$AT(N)") && this.battery > 20) {
                if (this.delivery == '-' && this.destination_x == -1 && this.destination_y == -1) {
                    if (this.recommendations.contains("#WAIT []")) {
                        return "#WAIT []";
                    }
                } else {
                    for (Goal goal : this.goals) {
                        if (goal.getname().equals("#GOAL(GET_TO_NURSE)") && this.delivery == '-') {
                            this.active_goal = goal;
                        } else if (goal.getname().equals("#GOAL(DELIVER)") && this.delivery == 'O') {
                            this.active_goal = goal;
                        }
                    }
                    return get_best_command();

                }
            }
        }

        if (this.active_goal.getname().equals("#GOAL(GET_TO_CHARGER)")) {
            if (this.facts.contains("$AT(C)") && this.battery<21) {
                this.active_goal=null;
                for (Goal goal : this.goals) {
                    if (goal.getname().equals("#GOAL(STAY_PUT)")) { //once gets to charger, needs to start charging
                        this.active_goal = goal;
                    }
                }
                if (this.recommendations.contains("#PLUG []")) {return "#PLUG []";}
                else {return get_best_command();}

            }
        }

        //if have no active goal, make it to get to nurse by default.
        if (this.active_goal.getname()==null){
            for (Goal goal: this.goals){
                if (goal.getname().equals("#GOAL(GET_TO_NURSE)") && this.delivery == '-') {
                    this.active_goal = goal;
                }
            }
            return get_best_command();
        }


        //if only have 1 command, have to return it
        if (this.recommendations.size() ==1) {return this.recommendations.get(0);}


        //else, return the best command according to the current goal
        return get_best_command();

    }

    //helper.returns the max or min scoring command based on a specific goal after scoring with the
    //evaluator()
    public String get_best_command() throws IOException {
        evaluator();

        int max_index = 0;
        int min_index = 0;

        if (this.current_scores !=null) {
            for (int i = 0; i < this.current_scores.size(); i++) {
                if (this.current_scores.get(i) > this.current_scores.get(max_index)) {
                    max_index = i;
                }
                if (this.current_scores.get(i) < this.current_scores.get(min_index)) {
                    min_index = i;
                }
            }

            if (this.recommendations.isEmpty()) {
                return "#WAIT []";
            }
            if (this.active_goal.getRuleFormula().equals("MIN")) {
                return this.recommendations.get(min_index);
            } else {
                return this.recommendations.get(max_index);
            }
        }
        return null;
    }


}