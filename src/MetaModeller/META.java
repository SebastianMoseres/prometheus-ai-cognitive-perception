package MetaModeller;

import BasicAI.AITuple;
import ObjectsAI.Goal;
import ObjectsAI.Map;

import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;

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

    public META(ArrayList<Goal> goals) throws Exception {
        //Initial bootup. Loads goals
        this.all_goals=goals;
        //Loading AImemory from file
        loadRobotFromFile("src/ObjectsAI/AImemory.txt");
        //Map method loads map from file AImap
        this.map = new Map(this.robot_height,this.robot_width);
        this.current_closest_obstacle = 999; //will be set to a value if obstacle visible
        //initalizing with a goal
        this.active_goal = initial_goal();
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
        //Print initial status
        System.out.println("Starting modeler...");
        System.out.println("Initial battery: " + this.battery);
        System.out.println("Initial plugged status: " + this.plugged);
        System.out.println("Initial active goal: " + this.active_goal.getname());

        //iterate over the classifications
        for (AITuple cur_tuple : classifications) {
            String fact = cur_tuple.tag;
            System.out.println("Processing fact: " + fact);

            // Case 1: DIR(NORTH), DIR(SOUTH), etc.
            if (fact.startsWith("DIR(") && fact.endsWith(")")) {
                direction = fact.substring(4, fact.length() - 1).toLowerCase();  // Get content inside DIR and make it lowercase
                System.out.println("Robot direction updated to: " + direction);
            }

            // Case 2: BATTERY(some integer)
            else if (fact.startsWith("BATTERY(") && fact.endsWith(")")) {
                String batteryValue = fact.substring(8, fact.length() - 1);  // Get the content inside BATTERY and strip the parentheses
                this.battery = Integer.parseInt(batteryValue);  // Convert to an integer
                System.out.println("Battery updated to: " + this.battery);
            }
            else if (fact.startsWith("ROOM(") && fact.endsWith(")")) {
                String roomValue = fact.substring(5, fact.length() - 1);  // Get the content inside BATTERY and strip the parentheses
                this.room = Integer.parseInt(roomValue);  // Convert to an integer
                System.out.println("Delivering to room updated to: " + this.room);
            }

            // Case 3: $PLUGGED or $!PLUGGED
            else if (fact.equals("$PLUGGED")) {
                this.plugged = true;  // Set plugged to true
                System.out.println("Plugged status updated to: " + this.plugged);
            }
            else if (fact.equals("$!PLUGGED")) {
                this.plugged = false;  // Set plugged to false
                System.out.println("Plugged status updated to: " + this.plugged);
            }
            else if (fact.equals("$HOLDING_DELIVERY")) {
                this.holding_delivery = true;
                System.out.println("Holding delivery status updated to: " + this.plugged);
            }
            else if (fact.equals("$!HOLDING_DELIVERY")) {
                this.holding_delivery = false;  // Set plugged to false
                System.out.println("Holding delivery status updated to: " + this.plugged);
            }

            // Case 4: ROBOTCOORD(X,Y)
            else if (fact.startsWith("ROBOTCOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(11, fact.length() - 1);  // Get content inside ROBOTCOORD
                String[] coords = coordinates.split(",");  // Split by comma
                this.robot_x = Integer.parseInt(coords[0].trim());  // Convert X to int
                this.robot_y = Integer.parseInt(coords[1].trim());  // Convert Y to int
                System.out.println("Robot coordinates updated to: (" + robot_x + ", " + robot_y + ")");
            } else if (fact.startsWith("CHARGESTATIONCOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(19, fact.length() - 1);  // Get content inside ROBOTCOORD
                String[] coords = coordinates.split(",");  // Split by comma
                charge_x = Integer.parseInt(coords[0].trim());  // Convert X to int
                charge_y = Integer.parseInt(coords[1].trim());  // Convert Y to int
                System.out.println("Charge station spotted at: (" + charge_x + ", " + charge_y + ")");
            } else if (fact.startsWith("NURSECOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(11, fact.length() - 1);  // Get content inside ROBOTCOORD
                String[] coords = coordinates.split(",");  // Split by comma
                nurse_x = Integer.parseInt(coords[0].trim());  // Convert X to int
                nurse_y = Integer.parseInt(coords[1].trim());  // Convert Y to int
                System.out.println("Nurse coordinates updated to: (" + nurse_x + ", " + nurse_y + ")");
            } else if (fact.startsWith("OBSTACLECOORD(") && fact.endsWith(")")) {
                String coordinates = fact.substring(14, fact.length() - 1);  // Get content inside OBSTACLECOORD
                String[] coords = coordinates.split(",");  // Split by comma
                int x = Integer.parseInt(coords[0].trim());  // Convert X to int
                int y = Integer.parseInt(coords[1].trim());  // Convert Y to int
                int[] obstacleCoord = new int[]{x, y};
                all_obstacles.add(obstacleCoord);
                System.out.println("Obstacle coordinates added: (" + x + ", " + y + ")");
            }

            // Case 6: OBSTACLE(some integer)
            else if (fact.startsWith("$OBSTACLE(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(10, fact.length() - 1);  // Get content inside OBSTACLE
                this.current_closest_obstacle = Integer.parseInt(distanceValue);  // Convert to an integer
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('O', Integer.parseInt(distanceValue));
            } else if (fact.startsWith("$CHARGESTATION(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(15, fact.length() - 1);  // Get content inside OBSTACLE
                this.current_closest_obstacle = Integer.parseInt(distanceValue);  // Convert to an integer
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('C', Integer.parseInt(distanceValue));
            } else if (fact.startsWith("$WALL(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(6, fact.length() - 1);  // Get content inside OBSTACLE
                this.current_closest_obstacle = Integer.parseInt(distanceValue);  // Convert to an integer
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('X', Integer.parseInt(distanceValue));
            } else if (fact.startsWith("$NURSE(") && fact.endsWith(")")) {
                String distanceValue = fact.substring(7, fact.length() - 1);  // Get content inside OBSTACLE
                this.current_closest_obstacle = Integer.parseInt(distanceValue);  // Convert to an integer
                System.out.println("Current closest obstacle distance updated to: " + this.current_closest_obstacle);
                goal_interrupter_for_obstacle('N', Integer.parseInt(distanceValue));
            }
        }
        for (int[] obstacle : all_obstacles) {
            System.out.println("Obstacle at: (" + obstacle[0] + ", " + obstacle[1] + ")");
        }

        //update the map with robot's position and obstacles and fills room to deliver to with Ds
        this.map.updatemap(robot_x, robot_y, direction, all_obstacles, this.room, charge_x, charge_y, nurse_x,nurse_y);
        // this.map.printmap(this.map.worldArray);

        //System.out.println("Robot status from map:");
        //this.map.printRobotStatus();
    }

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



    public ArrayList<String[]> evaluator(ArrayList<String> commands) throws Exception {
        //lists to store the results of the evaluation.
        ArrayList<String> state_based_commands = new ArrayList<>();  //state-based
        ArrayList<String[]> distance_based_tuples = new ArrayList<>();  //distance-based scores

        if (this.deliver_next==true) {
            ArrayList<String[]> absolute_command = new ArrayList<>();
            absolute_command.add(new String[]{"#DELIVER"});
            this.deliver_next=false;
            return absolute_command;
        }

        System.out.println("Reached evaluator");

        for (String command: commands) {
            //System.out.println("Evaluating command: " + command);

            //case of mvmt based commands
            if (command.startsWith("#FORWARD") || command.startsWith("#TURN") || command.startsWith("#REVERSE")) {
                //System.out.println("Movement command detected: " + command);

                //distance based score for the command
                int distance_based_score = distance_based_scoring(command);
                System.out.println("Distance-based score for command '" + command + "': " + distance_based_score);

                //if valid (score != -1), store the command with its score
                //-1 means the move is invalid
                if (distance_based_score != -1) {
                    String[] tuple = new String[2];
                    tuple[0] = command;  //command string
                    tuple[1] = Integer.toString(distance_based_score);  //ddistance score (converted to string)
                    distance_based_tuples.add(tuple);
                } else {
                    System.out.println("Invalid score for command '" + command + "', not storing it.");
                }
            } else {
                //State-based command that is not one of the movement commands (forward, turn, reverse)
                //System.out.println("Sate command detected: " + command);

                // Check if the command aligns with a goal (command_goal_concordance returns true or false)
                boolean appropriate_command = command_goal_concordance(command);
                // If the command is appropriate (goal aligns), add it to the state-based list
                if (appropriate_command) {
                    System.out.println("Command '" + command + "' aligns with the current goal, getting stored");
                    state_based_commands.add(command);
                } else {
                    System.out.println("Command '" + command + "' does not align with the goal, not storing it.");
                }
            }
        }

        // Case 3: After processing all commands, decide what to return
        if (!state_based_commands.isEmpty()) {
            System.out.println("State-based commands found, given priority");

            // If there are state-based commands, create and return a list of these commands
            ArrayList<String[]> result = new ArrayList<>();
            for (String command : state_based_commands) {
                result.add(new String[]{command});  // Wrap each command in a string array and add to the result list
            }
            return result;  // Return the state-based commands
        } else {
            //no state-based commands, sort and return the distance-based tuples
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
        } else if (this.active_goal.getname().equals("#GOAL(NURSE)")) {
            if (command.startsWith("#PICK_DELIVERY")){
                return true;
            }else {
                return false;
            }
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
            // distance to 'X' and 'O' after the move
            int dist_to_x = this.map.distance_to_char_after_move(command, 'X');
            int dist_to_o = this.map.distance_to_char_after_move(command, 'O');
            int dist_to_h = this.map.distance_to_char_after_move(command, 'H');
            int dist_to_c = this.map.distance_to_char_after_move(command, 'C');
            int dist_to_n = this.map.distance_to_char_after_move(command, 'N');
            distances.add(dist_to_x);
            distances.add(dist_to_h);
            distances.add(dist_to_o);
            //distance is -1, return -1 (invalid move)
            if (dist_to_x == -1 || dist_to_o == -1 || dist_to_h == -1 ||dist_to_c==-1 || dist_to_n==-1) {
                return -1;
            }
            //not the "#GOAL(CHARGE)" goal, check distance to 'C'
            if (!(this.interrupted_goal.getname().equals("#GOAL(CHARGE)"))) {
                distances.add(dist_to_c);
            }
            if (!(this.interrupted_goal.getname().equals("#GOAL(NURSE)"))) {
                distances.add(dist_to_n);
            }

            int minDist = Collections.min(distances);
            return minDist;

        } else if (object_to_score.equals("C")) {
            int dist_to_c = this.map.distance_to_char_after_move(command, 'C');
            return dist_to_c;

        } else if (object_to_score.equals("ROOM")) {
            int dist_to_D = this.map.distance_to_char_after_move(command, 'D');
            if (dist_to_D==0) this.deliver_next= true;
            return dist_to_D;


        } else if (object_to_score.equals("N")) {
            int dist_to_n = this.map.distance_to_char_after_move(command, 'N');
            return dist_to_n;

        }

        //no smatches, return -1
        //System.out.println("Object to score does not match any known types. Returning -1.");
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

        //Part 2: adjusting goal
        //case where was previously interrupted
        if (this.interrupted_goal!=null) {
            this.active_goal=this.interrupted_goal;
            this.interrupted_goal=null;
        }
        //DELIVERING SET AS A STANDARD GOAL AS THIS IS THE ROBOTS MAIN GOAL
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


        //Part 3: converting final_command to return to AITuple and returning
        AITuple command = string_to_tuple(final_command);
        return command;
    }


    public AITuple think(ArrayList<AITuple>   classifications, ArrayList<String> commands) throws Exception {
        System.out.println(commands);
        //If there is a save state command, it takes priority, immediately turn off
        for (String cmd: commands) {
            if (cmd.startsWith("#SAVE_STATE")){
                //saving AI info into AImemory file
                saveRobotToFile();
                //saving map into AImap file
                this.map.savemap();
                return string_to_tuple("#SAVE_STATE");
            }
        }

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

        // Find the start and end indices
        int startIndex = input.indexOf(startDelimiter);
        int endIndex = input.indexOf(endDelimiter, startIndex);

        // If both delimiters are found, return the content between them
        if (startIndex != -1 && endIndex != -1) {
            // Return the substring between the start and end indices, excluding the delimiters
            return input.substring(startIndex + startDelimiter.length(), endIndex);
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

    public ArrayList<String[]> removeTurnCommands(ArrayList<String[]> evaluatedCommands) {
        Iterator<String[]> iterator = evaluatedCommands.iterator();

        while (iterator.hasNext()) {
            String[] command = iterator.next();
            if (command.length > 0 && command[0].startsWith("#TURN")) {
                iterator.remove();
            }
        }

        return evaluatedCommands;
    }

    public void saveRobotToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("src/objectsAI/AImemory.txt"))) {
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
            writer.write("Height: " + this.robot_height);
            writer.newLine();
            writer.write("Width: " + this.robot_width);
            writer.newLine();
            writer.write("Room to Deliver: " + this.room);
            writer.newLine();
            writer.write("Direction: " + this.direction);
            writer.newLine();
            writer.write("Deliver next: " + this.deliver_next);

        } catch (IOException e) {
            System.err.println("Error saving robot state to file: " + e.getMessage());
        }
    }

    public void loadRobotFromFile(String filename) {
        try (BufferedReader reader = new BufferedReader(new FileReader("src/objectsAI/AImemory.txt"))) {
            // Skip the header line
            reader.readLine();

            // Parse each line
            boolean plugged = Boolean.parseBoolean(reader.readLine().split(": ")[1]);
            boolean holding_delivery = Boolean.parseBoolean(reader.readLine().split(": ")[1]);
            int battery = Integer.parseInt(reader.readLine().split(": ")[1]);
            int x_coord = Integer.parseInt(reader.readLine().split(": ")[1]);
            int y_coord = Integer.parseInt(reader.readLine().split(": ")[1]);
            int height = Integer.parseInt(reader.readLine().split(": ")[1]);
            int width = Integer.parseInt(reader.readLine().split(": ")[1]);
            int room_to_deliver = Integer.parseInt(reader.readLine().split(": ")[1]);
            String dir = reader.readLine().split(": ")[1];
            boolean deliver_next_cmd = Boolean.parseBoolean(reader.readLine().split(": ")[1]);


            // Reconstruct the robot object
            this.plugged = plugged;
            this.holding_delivery = holding_delivery;
            this.battery = battery;
            this.robot_x = x_coord;
            this.robot_y = y_coord;
            this.robot_height= height;
            this.robot_width = width;
            this.room= room_to_deliver;
            this.direction =dir;
            this.deliver_next=deliver_next_cmd;

        } catch (IOException e) {
            System.err.println("Error loading robot state from file: " + e.getMessage());
        }
    }





}
