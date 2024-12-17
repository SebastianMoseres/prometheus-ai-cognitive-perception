package MetaModeller;

import BasicAI.AITuple;
import ObjectsAI.Goal;
import ObjectsAI.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class META {
    Map map;
    ArrayList<Goal> all_goals;
    Goal active_goal;
    boolean plugged;
    int battery;
    int current_closest_obstacle;
    Goal interrupted_goal;

    public META(ArrayList<Goal> goals) throws Exception {
        this.all_goals=goals;
        this.map = new Map();
        this.current_closest_obstacle = -1; //will be set to a value if obstacle visible
        this.interrupted_goal=null;
        //TODO: INITIALIZE WITH A GOAL
        this.active_goal = goal_finder("#GOAL(DELIVER)");
    }

    public void modeler(ArrayList<AITuple> classifications) {
        String robot_direction = null;
        int robot_x=-1;
        int robot_y=-1;
        this.current_closest_obstacle=-1;
        ArrayList<int[]> all_obstacles = new ArrayList<>();

        // Iterate over the classifications
        for (AITuple cur_tuple : classifications) {
            String fact = cur_tuple.tag;

            // Case 1: DIR(NORTH), DIR(SOUTH), etc.
            if (fact.startsWith("DIR(") && fact.endsWith(")")) {
                robot_direction = fact.substring(4, fact.length() - 1).toLowerCase();  // Get content inside DIR and make it lowercase
            }

            // Case 2: BATTERY(some integer)
            else if (fact.startsWith("BATTERY(") && fact.endsWith(")")) {
                String batteryValue = fact.substring(8, fact.length() - 1);  // Get the content inside BATTERY and strip the parentheses
                this.battery = Integer.parseInt(batteryValue);  // Convert to an integer
            }

            // Case 3: $PLUGGED or $!PLUGGED
            else if (fact.equals("$PLUGGED")) {
                this.plugged = true;  // Set plugged to true
            }
            else if (fact.equals("$!PLUGGED")) {
                this.plugged = false;  // Set plugged to false

            }

            // Case 4: ROBOTCOORD(X,Y)
            else if (fact.startsWith("ROBOTCOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(11, fact.length() - 1);  // Get content inside ROBOTCOORD
                String[] coords = coordinates.split(",");  // Split by comma
                robot_x = Integer.parseInt(coords[0].trim());  // Convert X to int
                robot_y = Integer.parseInt(coords[1].trim());  // Convert Y to int

            }

            // Case 5: OBSTACLECOORD(X,Y)
            else if (fact.startsWith("OBSTACLECOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(14, fact.length() - 1);  // Get content inside OBSTACLECOORD
                String[] coords = coordinates.split(",");  // Split by comma
                int x = Integer.parseInt(coords[0].trim());  // Convert X to int
                int y = Integer.parseInt(coords[1].trim());  // Convert Y to int
                int[] obstacleCoord = new int[]{x, y};
                all_obstacles.add(obstacleCoord);
            }

            // Case 6: OBSTACLE(some integer)
            else if (fact.startsWith("OBSTACLE(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(10, fact.length() - 1);  // Get content inside OBSTACLE
                this.current_closest_obstacle = Integer.parseInt(distanceValue);  // Convert to an integer

                if (this.current_closest_obstacle<10 && this.battery > 30) {
                    Goal obstacle_prevention = goal_finder("#GOAL(AVOID_OBSTACLE)");
                    this.interrupted_goal=this.active_goal;
                    this.active_goal = obstacle_prevention;

                }
            }
        }

        //updating the map
        this.map.updatemap(robot_x,robot_y,robot_direction,all_obstacles);
    }

    public ArrayList<String[]> evaluator(ArrayList<String> commands) throws Exception {
        ArrayList<String> state_based_commands = new ArrayList<>();
        ArrayList<String[]> distance_based_tuples = new ArrayList<>();

        for (String command: commands) {
            //case where a command is state based
            if (command.startsWith("#FORWARD") || command.startsWith("#TURN") || command.startsWith("#REVERSE")) {
                int distance_based_score = distance_based_scoring(command);
                if (distance_based_score != -1) {
                    // Store the command with its score as a tuple of String and Integer
                    String[] tuple = new String[2];
                    tuple[0] = command;  // The command
                    tuple[1] = Integer.toString(distance_based_score);  // The score as string
                    distance_based_tuples.add(tuple);
                }
            } else {
                boolean appropriate_command = command_goal_concordance(command);
                if (appropriate_command) state_based_commands.add(command);
            }
        }
        // Return state_based_commands if it's not empty, otherwise return distance_based_tuples
        if (!state_based_commands.isEmpty()) {
            // If there are state-based commands, return them
            ArrayList<String[]> result = new ArrayList<>();
            for (String command : state_based_commands) {
                result.add(new String[]{command});
            }
            return result;
        } else {
            // Otherwise, return distance-based tuples
            ArrayList<String[]> ordered_distance_based_tuples = sortDistanceBasedTuples(distance_based_tuples);
            return ordered_distance_based_tuples;
        }

    }

    public boolean command_goal_concordance(String command) {
        if (this.active_goal.getname().equals("#GOAL(CHARGE)")){
            if (command.startsWith("#PLUG") || command.startsWith("#CHARGE") || command.startsWith("#UNPLUG")){
                return true;
            }else {
                return false;
            }
        }
        //else if (this.active_goal.getname().equals("#GOAL(DELIVER)")){}
        return false;
    }

    //a return of -1 indicates the move is invalid
    public int distance_based_scoring(String command) throws Exception {
        String scorename = this.active_goal.getCorrespondingScoreName();
        String object_to_score = extractScoreObject(scorename);

        if (object_to_score.equals("OBSTACLE")){
            int dist_to_x = this.map.distance_to_char_after_move(command, 'X');
            int dist_to_o =this.map.distance_to_char_after_move(command, 'O');
            if (dist_to_x == -1 || dist_to_o ==-1) return -1;

            //later do the same for distance to n and distance to d if not going into room
            if (!(this.active_goal.getname().equals("#GOAL(CHARGE)"))){
                int dist_to_c = this.map.distance_to_char_after_move(command, 'C');
                if (dist_to_c==-1) return -1;
                return Math.min(dist_to_x, Math.min(dist_to_o, dist_to_c));
            }
            return Math.min(dist_to_x, dist_to_o);

        }
        //else if (object_to_score.equals("NURSE"))
        // else if (object_to_score.equals("ROOM")){}
        else if (object_to_score.equals("C")){
            return this.map.distance_to_char_after_move(command, 'C');
        }

    return -1;

    }

    public AITuple planner(ArrayList<String> commands, ArrayList<String[]> evaluated_commands) {
        String final_command = "#WAIT";
        //Part 1:  determining one command only
        if (evaluated_commands.isEmpty()) {
            if (commands.isEmpty()) final_command="#WAIT";
            //deal with case where commands is not empty later
        } else if (evaluated_commands.size() == 1) {
            final_command = (evaluated_commands.get(0))[0];
        } else {
            // Determine type based on the length of the first tuple
            String[] firstTuple = evaluated_commands.get(0);
            //state based command case
            if (firstTuple.length == 1) {
                //TODO: DELIVERY CASES LATER
                if (this.battery >= 80 && this.plugged==true) {
                    if (containsCommand(evaluated_commands, "#UNPLUG")) {final_command="#UNPLUG";}
                    else {final_command = "#CHARGE";}
                } else if (this.battery < 80 && this.plugged==true){
                    if (containsCommand(evaluated_commands, "#CHARGE")) {final_command="#CHARGE";}
                    else {final_command = "#UNPLUG";}
                } else {
                    final_command = "#PLUG";
                }

            } else { //distance based command case
                String ruleformula = this.active_goal.getRuleFormula();
                if (ruleformula.equals("MAX")) {
                    String[] lastTuple = evaluated_commands.get(evaluated_commands.size() - 1);
                    final_command = lastTuple[0];
                } else{
                    firstTuple = evaluated_commands.get(0);
                    final_command=firstTuple[0];
                }
            }
        }
        //Part 2: adjusting goal
        //TODO: later do the whole dlivery thing
        //case where was previously interrupted
        if (this.interrupted_goal!=null) {
            this.active_goal=this.interrupted_goal;
            this.interrupted_goal=null;
        }
        //DELIVERING SET AS A STANDARD GOAL AS THIS IS THE ROBOTS MAIN GOAL
        if (this.active_goal.getname().equals("#GOAL(CHARGE)") && final_command.startsWith("#UNPLUG")) {
            this.active_goal = goal_finder("#GOAL(DELIVER)");
        } else if (this.battery < 30) { //predicting that will need to charge later
            this.active_goal = goal_finder("#GOAL(CHARGE)");
        } //todo: the whole delivery thing later

        //Part 3: converting final_command to return to AITuple and returning
        AITuple command = string_to_tuple(final_command);
        return command;
    }

    //TO DO: find out return type to return a command
    //so that it is compatible with the worldmodel
    public AITuple think(ArrayList<AITuple>   classifications, ArrayList<String> commands) throws Exception {
        modeler(classifications);
        ArrayList<String[]> evaluated_commands = evaluator(commands);
        AITuple final_cmd = planner(commands,evaluated_commands);
        return final_cmd;
    }

// ----------------------------these are helpers ----------------------------------------------
//Helper to find a specific goal based on name
    public Goal goal_finder(String name) {
        for (Goal cur_goal: this.all_goals) {
            if (cur_goal.getname().equals(name)){
                return cur_goal;
            }
        }
        return null;
    }

    public AITuple string_to_tuple(String command) {
        if (command.startsWith("#FORWARD") || command.startsWith("#TURN") || command.startsWith("#REVERSE")) {
            //extracting the value
            String value = command.substring(command.indexOf("[") + 1, command.indexOf("]"));
            int number = Integer.parseInt(value);
            //extracting the actual string command
            int indexOfBracket = command.indexOf("[");
            String command_name = command.substring(0, indexOfBracket);

            AITuple ai_command = new AITuple("Command", command_name, number);
            return ai_command;
        } else {
            AITuple ai_command = new AITuple("Command", command);
            return ai_command;
        }
    }

    public static String extractScoreObject(String input) {
        String startDelimiter = "#SCORE(";
        String endDelimiter = ")";

        int startIndex = input.indexOf(startDelimiter);
        int endIndex = input.indexOf(endDelimiter, startIndex) + endDelimiter.length();

        if (startIndex != -1 && endIndex != -1) {
            return input.substring(startIndex, endIndex);
        }
        return null;
    }

    public ArrayList<String[]> sortDistanceBasedTuples(ArrayList<String[]> distance_based_tuples) {
        //sorting distance_based_tuples based on the score (second element of the tuple)
        Collections.sort(distance_based_tuples, new Comparator<String[]>() {
            public int compare(String[] tuple1, String[] tuple2) {
                //comapring by second elements
                int score1 = Integer.parseInt(tuple1[1]);
                int score2 = Integer.parseInt(tuple2[1]);
                return Integer.compare(score1, score2);
            }
        });

        return distance_based_tuples;  //return the sorted list
    }

    public boolean containsCommand(ArrayList<String[]> evaluated_commands, String command) {
        for (String[] tuple : evaluated_commands) {
            if (tuple.length > 0 && tuple[0].startsWith(command)) {
                return true; // Command found
            }
        }
        return false; // Command not found
    }


}
