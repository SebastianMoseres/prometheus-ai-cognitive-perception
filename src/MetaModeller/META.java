package MetaModeller;

import BasicAI.AITuple;
import ObjectsAI.Goal;
import ObjectsAI.Map;
import java.util.*;
import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.Locale;

public class META {
    Map map;
    ArrayList<Goal> all_goals;
    Goal active_goal;
    boolean plugged;
    int battery;
    int current_closest_obstacle;
    Goal interrupted_goal;
    int room;
    boolean holding_delivery;
    boolean deliver_next;
    int robot_x;
    int robot_y;
    int robot_height;
    int robot_width;
    String direction;
    String ID;

    public META(ArrayList<Goal> goals, String ID, int robot_height, int robot_width, int model_height, int model_width) throws Exception {
        //Initial bootup. Loads goals
        this.all_goals=goals;
        this.ID = ID;
        this.robot_height=robot_height;
        this.robot_width = robot_width;
        //Loading AImemory from file corresponding to the robot's ID
        String memory_filename = getfilename("memory");
        loadRobotFromFile(memory_filename);
        //Map method loads map from file AImap
        String map_filename = getfilename("map");
        this.map = new Map(this.robot_height,this.robot_width, model_height, model_width, map_filename);
        this.current_closest_obstacle = 999; //will be set to a value if obstacle visible
        //initalizing with a goal
        this.active_goal = initial_goal();
        System.out.println("the current goal is");
        System.out.println(this.active_goal);


    }

  public Goal initial_goal() {
        Goal init_goal;
        if (this.battery<20 || this.plugged==true) {
            init_goal = goal_finder("#GOAL(CHARGE)");
            return init_goal;
        }
        if (this.holding_delivery==true && this.room != -1) {
            init_goal = goal_finder("#GOAL(DELIVER)");
            return init_goal;
        }
        if (this.room!=-1 && this.holding_delivery==false) {
            init_goal = goal_finder("#GOAL(NURSE)");
            return init_goal;
        }
        //standard would be to wait at nurse if charged and nothing to do
        init_goal = goal_finder("#GOAL(NURSE)");
        return init_goal;
  }


    public void modeler(ArrayList<AITuple> classifications) {
        this.room=-1;
        this.current_closest_obstacle = -1;
        int charge_x=-1;
        int charge_y=-1;
        int nurse_x=-1;
        int nurse_y=-1;
        ArrayList<int[]> all_obstacles = new ArrayList<>();


        //iterate over the classifications and using them to update state info and maps
        for (AITuple cur_tuple : classifications) {
            String fact; // The string representation META will parse

            // Reconstruct the string fact based on AITuple type, similar to ES.parseAITuple
            switch (cur_tuple.type) {
                case 'x':
                    fact = cur_tuple.tag;
                    break;
                case 's':
                    fact = cur_tuple.tag + "(" + cur_tuple.sValue + ")";
                    break;
                case 'i':
                    fact = cur_tuple.tag + "(" + cur_tuple.iValue + ")";
                    break;
                case 'f':
                    // Decide how META should handle float values if needed, e.g., format them
                    fact = cur_tuple.tag + "(" + String.format(Locale.US, "%.2f", cur_tuple.fValue) + ")";
                    break;
                default:
                    fact = cur_tuple.tag; // Fallback
                    break;
            }

            if (fact.startsWith("DIR(") && fact.endsWith(")")) {
                direction = fact.substring(4, fact.length() - 1).toLowerCase();
                System.out.println("Robot direction updated to: " + direction);}
            else if (fact.startsWith("BATTERY(") && fact.endsWith(")")) {
                String batteryValue = fact.substring(8, fact.length() - 1);
                this.battery = Integer.parseInt(batteryValue);
                System.out.println("Battery updated to: " + this.battery);}
            else if (fact.startsWith("ROOM(") && fact.endsWith(")")) {
                String roomValue = fact.substring(5, fact.length() - 1);
                this.room = Integer.parseInt(roomValue);
                System.out.println("Delivering to room updated to: " + this.room);}
            else if (fact.equals("$PLUGGED")) {
                this.plugged = true;
                System.out.println("Plugged status updated to: " + this.plugged);}
            else if (fact.equals("$!PLUGGED")) {
                this.plugged = false;
                System.out.println("Plugged status updated to: " + this.plugged);}
            else if (fact.equals("$HOLDING_DELIVERY")) {
                this.holding_delivery = true;
                System.out.println("Holding delivery status updated to: " + this.plugged);
            }
            else if (fact.equals("$!HOLDING_DELIVERY")) {
                this.holding_delivery = false;
                System.out.println("Holding delivery status updated to: " + this.plugged);}
            else if (fact.startsWith("ROBOTCOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(11, fact.length() - 1);
                String[] coords = coordinates.split(",");
                this.robot_x = Integer.parseInt(coords[0].trim());
                this.robot_y = Integer.parseInt(coords[1].trim());
                System.out.println("Robot coordinates updated to: (" + robot_x + ", " + robot_y + ")");
            } else if (fact.startsWith("CHARGESTATIONCOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(19, fact.length() - 1);
                String[] coords = coordinates.split(",");
                charge_x = Integer.parseInt(coords[0].trim());
                charge_y = Integer.parseInt(coords[1].trim());
                System.out.println("Charge station spotted at: (" + charge_x + ", " + charge_y + ")");
            } else if (fact.startsWith("NURSECOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(11, fact.length() - 1);
                String[] coords = coordinates.split(",");
                nurse_x = Integer.parseInt(coords[0].trim());
                nurse_y = Integer.parseInt(coords[1].trim());
                System.out.println("Nurse coordinates updated to: (" + nurse_x + ", " + nurse_y + ")");
            } else if (fact.startsWith("OBSTACLECOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(14, fact.length() - 1);
                String[] coords = coordinates.split(",");
                int x = Integer.parseInt(coords[0].trim());
                int y = Integer.parseInt(coords[1].trim());
                int[] obstacleCoord = new int[]{x, y};
                all_obstacles.add(obstacleCoord);
                System.out.println("Obstacle coordinates added: (" + x + ", " + y + ")");}

            else if (fact.startsWith("$OBSTACLE(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(10, fact.length() - 1);
                this.current_closest_obstacle = Integer.parseInt(distanceValue);
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('O', Integer.parseInt(distanceValue));
            } else if (fact.startsWith("$CHARGESTATION(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(15, fact.length() - 1);
                this.current_closest_obstacle = Integer.parseInt(distanceValue);
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('C', Integer.parseInt(distanceValue));
            } else if (fact.startsWith("$WALL(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(6, fact.length() - 1);
                this.current_closest_obstacle = Integer.parseInt(distanceValue);
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('X', Integer.parseInt(distanceValue));
            } else if (fact.startsWith("$NURSE(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(7, fact.length() - 1);
                this.current_closest_obstacle = Integer.parseInt(distanceValue);
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('N', Integer.parseInt(distanceValue));}}
        for (int[] obstacle : all_obstacles) {
            System.out.println("Obstacle at: (" + obstacle[0] + ", " + obstacle[1] + ")");
        }

        //update the map with robot's position and obstacles and fills room to deliver to with Ds
        this.map.updatemap(robot_x, robot_y, direction, all_obstacles, this.room, charge_x, charge_y, nurse_x,nurse_y);}

    public void goal_interrupter_for_obstacle(char detected, int distance) {
        if (distance < 6) {
            String currentGoal = this.active_goal.getname();
            if ((detected == 'N' && !currentGoal.equals("#GOAL(NURSE)")) ||
                    (detected == 'C' && !currentGoal.equals("#GOAL(CHARGE)")) ||
                    detected == 'O' || detected == 'X') {
                Goal obstacle_prevention = goal_finder("#GOAL(AVOID_OBSTACLE)");
                this.interrupted_goal = this.active_goal;
                this.active_goal = obstacle_prevention;
                System.out.println("Obstacle too close, changing active goal to AVOID_OBSTACLE.");
                System.out.println("Interrupted goal: " + this.interrupted_goal.getname());
            }
        }
    }



    //two types of commands to evaluate: state based and movmenet based
    public ArrayList<String[]> evaluator(ArrayList<String> commands) throws Exception {
        //map.printmap(map.worldArray);
        //lists to store the results of the evaluation.
        ArrayList<String> state_based_commands = new ArrayList<>();  //state-based
        ArrayList<String[]> distance_based_tuples = new ArrayList<>();  //distance-based scores

        //if currently at room, simply deliver
        if (this.deliver_next==true) {
            ArrayList<String[]> absolute_command = new ArrayList<>();
            absolute_command.add(new String[]{"#DELIVER"});
            this.deliver_next=false;
            return absolute_command;
        }

        for (String command: commands) {
            //System.out.println("Evaluating command: " + command);
            //case of mvmt based commands
            if (command.startsWith("#FORWARD") || command.startsWith("#TURN") || command.startsWith("#REVERSE")) {
                //distance based score for the command
                int distance_based_score = distance_based_scoring(command);
                System.out.println("Distance-based score for command '" + command + "': " + distance_based_score);
                //-1 means the move is invalid
                if (distance_based_score != -1) {
                    String[] tuple = new String[2];
                    tuple[0] = command;  //command string
                    tuple[1] = Integer.toString(distance_based_score);  //ddistance score
                    distance_based_tuples.add(tuple);
                } else {System.out.println("Invalid score for command '" + command + "', not storing it.");}
            }
            else {
                //State-based command
                //verifying if the command aligns with the goal
                boolean appropriate_command = command_goal_concordance(command);
                //if the command is appropriate (goal aligns), add it to the state-based list
                if (appropriate_command) {
                    System.out.println("Command '" + command + "' aligns with the current goal, getting stored");
                    state_based_commands.add(command);
                } else { System.out.println("Command '" + command + "' does not align with the goal, not storing it.");}
            }
        }

        //priority to state based commandsdecide what to return
        if (!state_based_commands.isEmpty()) {
            //System.out.println("State-based commands found, given priority");
            // If there are state-based commands, create and return a list of these commands
            ArrayList<String[]> result = new ArrayList<>();
            for (String command : state_based_commands) {
                result.add(new String[]{command});
            }
            return result;
        } else {
            //no state-based commands, sort and return the distance-based tuples
            ArrayList<String[]> ordered_distance_based_tuples = sortDistanceBasedTuples(distance_based_tuples);
            return ordered_distance_based_tuples;
        }
    }



    //determines wether a command aligns with a goal
    public boolean command_goal_concordance(String command) {
        if (this.active_goal.getname().equals("#GOAL(CHARGE)")){
            if (command.startsWith("#PLUG") || command.startsWith("#CHARGE") || command.startsWith("#UNPLUG")){
                return true;
            }else {return false;}
        } else if (this.active_goal.getname().equals("#GOAL(NURSE)")) {
            if (command.startsWith("#PICK_DELIVERY")){
                return true;
            }else {return false;}
        }
        return false;
    }

    //a return of -1 indicates the move is invalid
    public int distance_based_scoring(String command) throws Exception {
        //e score name corresponding to the active goal
        String scorename = this.active_goal.getCorrespondingScoreName();
        //object to score based on the score name
        String object_to_score = extractScoreObject(scorename);

        if (object_to_score.equals("OBSTACLE")) {
            ArrayList<Integer> distances = new ArrayList<>();
            //distance to 'X' and 'O' after the move
            int dist_to_x = this.map.distance_to_char_after_move(command, 'X');
            if (map.retracing_steps==true && dist_to_x != -1) {dist_to_x = 0;}
            int dist_to_o = this.map.distance_to_char_after_move(command, 'O');
            if (map.retracing_steps==true && dist_to_o != -1) {dist_to_o = 0;}
            int dist_to_h = this.map.distance_to_char_after_move(command, 'H');
            if (map.retracing_steps==true && dist_to_h != -1) {dist_to_h = 0;}
            int dist_to_c = this.map.distance_to_char_after_move(command, 'C');
            if (map.retracing_steps==true && dist_to_c != -1) {dist_to_c = 0;}
            int dist_to_n = this.map.distance_to_char_after_move(command, 'N');
            if (map.retracing_steps==true && dist_to_n != -1) {dist_to_n = 0;}
            distances.add(dist_to_x);
            distances.add(dist_to_h);
            distances.add(dist_to_o);

            if (dist_to_x <= -1 || dist_to_o <= -1 || dist_to_h <= -1 ||dist_to_c<=-1 || dist_to_n<=-1) {
                return -1;
            }
            //not the "#GOAL(CHARGE)" goal, check distance to 'C'
            if (!(this.interrupted_goal.getname().equals("#GOAL(CHARGE)"))) {
                distances.add(dist_to_c);
            }
            //if getting to nurse isnt the goal, check distance to N since N is obstacle
            if (!(this.interrupted_goal.getname().equals("#GOAL(NURSE)"))) {
                distances.add(dist_to_n);
            }

            int minDist = Collections.min(distances);
            return minDist;

        } else if (object_to_score.equals("C")) {
            int dist_to_c = this.map.distance_to_char_after_move(command, 'C');
            if (dist_to_c <= -1) return -1;
            if (map.retracing_steps==false && map.exploration_mode==true && dist_to_c != -1) {dist_to_c -= 20;}
            return dist_to_c;

        } else if (object_to_score.equals("ROOM")) {
            int dist_to_D = this.map.distance_to_char_after_move(command, 'D');
            if (dist_to_D==0) this.deliver_next= true;
            return dist_to_D;


        } else if (object_to_score.equals("N")) {
            int dist_to_n = this.map.distance_to_char_after_move(command, 'N');
            if (map.retracing_steps==false && map.exploration_mode==true && dist_to_n != -1) {dist_to_n -= 20; System.out.println("this is true");}
            if (dist_to_n <= -1) return -1;
            return dist_to_n;

        }

        //no smatches, return -1
        //System.out.println("Object to score does not match any known types. Returning -1.");
        return -1;
    }


    public AITuple planner(ArrayList<String> commands, ArrayList<String[]> evaluated_commands) {
        String final_command = "#WAIT";
        //determining one command only
        if (evaluated_commands.isEmpty()) {
            if (commands.isEmpty()) final_command="#WAIT";
        } else if (evaluated_commands.size() == 1) {
            final_command = (evaluated_commands.get(0))[0];
        } else {
            //determine type based on the length of the first tuple
            String[] firstTuple = evaluated_commands.get(0);
            //state based command case
            if (firstTuple.length == 1) {
                if (this.battery >= 90 && this.plugged==true) {
                    if (containsCommand(evaluated_commands, "#UNPLUG")) {final_command="#UNPLUG";}
                    else {final_command = "#CHARGE";}
                } else if (this.battery < 90 && this.plugged==true){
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

        //chosing new goal
        //case where was previously interrupted
        if (this.interrupted_goal!=null) {
            this.active_goal=this.interrupted_goal;
            this.interrupted_goal=null;
        }

        if (this.active_goal.getname().equals("#GOAL(CHARGE)") && final_command.startsWith("#UNPLUG")) {
            if (this.holding_delivery==true) this.active_goal = goal_finder("#GOAL(DELIVER)");
            if (this.holding_delivery==false && this.room != -1) this.active_goal = goal_finder("#GOAL(NURSE)");
            if (this.holding_delivery==false && this.room == -1)this.active_goal = goal_finder("#GOAL(AVOID_OBSTACLE)");
        } else if (this.battery < 20 || this.plugged==true) { //predicting that will need to charge later
            this.active_goal = goal_finder("#GOAL(CHARGE)");
            //returning here since charging is therefore a priority now
            AITuple command = string_to_tuple(final_command);
            return command;
        } else if (this.holding_delivery==true && this.room != -1) {
            this.active_goal = goal_finder("#GOAL(DELIVER)");
        } else if (this.holding_delivery==false && this.room != -1){
            this.active_goal = goal_finder("#GOAL(NURSE)");
        } else if (this.active_goal.getname().equals("#GOAL(DELIVER)") && this.room==-1 && this.holding_delivery==false) {
            this.active_goal=goal_finder("#GOAL(AVOID_OBSTACLE");
        }


        //converting final_command to return to AITuple and returning
        AITuple command = string_to_tuple(final_command);
        return command;
    }


    public AITuple think(ArrayList<AITuple>   classifications, ArrayList<String> commands) throws Exception {
        System.out.println(commands);
        modeler(classifications);
        //if there is a save state command, it takes priority, immediately turn off
        for (String cmd: commands) {
            if (cmd.startsWith("#SAVE_STATE")){
                //saving state map info
                state_saver();
                return string_to_tuple("#SAVE_STATE");
            }
        }
        ArrayList<String[]> evaluated_commands = evaluator(commands);
        AITuple final_cmd = planner(commands,evaluated_commands);
        return final_cmd;
    }

    public void state_saver() {
        //saving AI info into AImemory file
        String filename_of_memory = getfilename("memory");
        saveRobotToFile(filename_of_memory);
        //saving map into AImap file
        String filename_of_map = getfilename("map");
        this.map.savemap(filename_of_map);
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

    //to find what the scoring function is based on
    public static String extractScoreObject(String input) {
        String startDelimiter = "#SCORE(";
        String endDelimiter = ")";

        int startIndex = input.indexOf(startDelimiter);
        int endIndex = input.indexOf(endDelimiter, startIndex);

        if (startIndex != -1 && endIndex != -1) {
            return input.substring(startIndex + startDelimiter.length(), endIndex);
        }
        return null;
    }

    public ArrayList<String[]> sortDistanceBasedTuples(ArrayList<String[]> distance_based_tuples) {
        // Sort only by score (second element of the tuple)
        Collections.sort(distance_based_tuples, new Comparator<String[]>() {
            public int compare(String[] tuple1, String[] tuple2) {
                int score1 = Integer.parseInt(tuple1[1]);
                int score2 = Integer.parseInt(tuple2[1]);
                return Integer.compare(score1, score2);
            }
        });

        ArrayList<String[]> shuffled_order = shuffleTiedScores(distance_based_tuples);
        return shuffled_order; // return sorted list
    }

    public ArrayList<String[]> shuffleTiedScores(ArrayList<String[]> sortedTuples) {
        ArrayList<String[]> result = new ArrayList<>();
        List<String[]> currentGroup = new ArrayList<>();
        String currentScore = null;

        for (String[] tuple : sortedTuples) {
            if (currentScore == null || tuple[1].equals(currentScore)) {
                currentGroup.add(tuple);
                currentScore = tuple[1];
            } else {
                // Shuffle the previous group with equal scores
                Collections.shuffle(currentGroup);
                result.addAll(currentGroup);

                // Start new group
                currentGroup = new ArrayList<>();
                currentGroup.add(tuple);
                currentScore = tuple[1];
            }
        }

        // Add the final group
        if (!currentGroup.isEmpty()) {
            Collections.shuffle(currentGroup);
            result.addAll(currentGroup);
        }

        return result;
    }



    public boolean containsCommand(ArrayList<String[]> evaluated_commands, String command) {
        for (String[] tuple : evaluated_commands) {
            if (tuple.length > 0 && tuple[0].startsWith(command)) {
                return true;
            }
        }
        return false;
    }

    //MODIFIED
    public void saveRobotToFile(String filename_of_memory) {
        File file = new File("ObjectsAI/" + filename_of_memory);
        System.out.println("Saving robot state to: " + file.getAbsolutePath());

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("Robot State:");
            writer.newLine();
            writer.write("Plugged: " + this.plugged);
            writer.newLine();
            writer.write("Holding Delivery: " + this.holding_delivery);
            writer.newLine();
            writer.write("Battery: " + this.battery);
            writer.newLine();
            writer.write("X Coord: " + this.robot_x);
            writer.newLine();
            writer.write("Y Coord: " + this.robot_y);
            writer.newLine();
            writer.write("Room to Deliver: " + this.room);
            writer.newLine();
            writer.write("Direction: " + this.direction);
            writer.newLine();
            writer.write("Deliver next: " + this.deliver_next);

            System.out.println("Successfully saved state: battery=" + battery + ", plugged=" + plugged +
                    ", room=" + room + ", direction=" + direction + ", delivery=" + holding_delivery +
                    ", deliverNext=" + deliver_next);

        } catch (IOException e) {
            System.err.println("Error saving robot state to file '" + filename_of_memory + "': " + e.getMessage());
        }
    }



    //MODIFIED
    public void loadRobotFromFile(String filename) {
        File file = new File("ObjectsAI/" + filename);
        System.out.println("Attempting to load from: " + file.getAbsolutePath());

        // If file doesn't exist or is empty, initialize default state
        if (!file.exists() || file.length() == 0) {
            try {
                if (!file.exists() && file.createNewFile()) {
                    System.out.println("File not found. Created new empty file: " + file.getName());
                } else if (file.exists() && file.length() == 0) {
                    System.out.println("File exists but is empty. Using default robot state.");
                }
            } catch (IOException createEx) {
                System.err.println("Could not create file: " + createEx.getMessage());
            }

            // Default initialization
            this.battery = 80;
            this.room = -1;
            this.plugged = false;
            this.holding_delivery = false;
            return;
        }

        // File exists and is non-empty: proceed with loading
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            reader.readLine(); // skip "Robot State:"
            this.plugged = Boolean.parseBoolean(reader.readLine().split(": ")[1]);
            this.holding_delivery = Boolean.parseBoolean(reader.readLine().split(": ")[1]);
            this.battery = Integer.parseInt(reader.readLine().split(": ")[1]);
            this.robot_x = Integer.parseInt(reader.readLine().split(": ")[1]);
            this.robot_y = Integer.parseInt(reader.readLine().split(": ")[1]);
            this.room = Integer.parseInt(reader.readLine().split(": ")[1]);
            this.direction = reader.readLine().split(": ")[1];
            this.deliver_next = Boolean.parseBoolean(reader.readLine().split(": ")[1]);

            System.out.println("Robot state successfully loaded.");
        } catch (IOException | NullPointerException | ArrayIndexOutOfBoundsException e) {
            System.err.println("Error reading robot state. Falling back to default values. Reason: " + e.getMessage());
            this.battery = 80;
            this.room = -1;
            this.plugged = false;
            this.holding_delivery = false;
        }
    }
    public String getfilename(String map_or_memory) {
        if (map_or_memory == null || this.ID == null) {
            throw new IllegalArgumentException("Input or ID cannot be null.");
        }

        switch (map_or_memory.toLowerCase()) {
            case "map":
                return "AImap_" + this.ID + ".txt";
            case "memory":
                return "AImemory_" + this.ID + ".txt";
            default:
                throw new IllegalArgumentException("Argument must be 'map' or 'memory'.");
        }
    }


    // --- ADD PUBLIC GETTERS ---
    public Goal getActive_goal() {
        return active_goal;
    }

    public int getRoom() {
        return room;
    }

    public Map getMap() { // Allows Prometheus to call methods on the Map object
        return map;
    }





}
