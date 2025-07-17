package ObjectsAI;

import java.io.*;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;

public class Map {
    int worldHeight;
    int worldWidth;
    int robot_width;
    int robot_height;
    public char[][] worldArray;
    char[][] staticmap;
    char[][] evaluation_map;
    public boolean exploration_mode;
    private boolean N_found;
    private boolean C_found;
    public boolean retracing_steps;
    char[][] explorationmap;

    private int xCoord;
    int yCoord;
    String direction;


    //map loaded from a file
    public Map(int height, int width, int model_height, int model_width, String map_filename) throws Exception {
        try {
            this.robot_height=height;
            this.robot_width=width;
            this.worldHeight = model_height;
            this.worldWidth = model_width;
            loadmap(map_filename); //MODIFIED:
            updateExplorationStatus();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    //placing the robot in the map
    public void setRobot(int x, int y, String dir) {

        //if exploration mode, replacing old coordinates by . to indicate they were explored already
        if (this.exploration_mode) {
            int i, j;
            for (j = this.yCoord; j < this.yCoord + this.robot_height; j++) {
                for (i = this.xCoord; i < this.xCoord + this.robot_width; i++) {
                        explorationmap[j][i] = '.';
                }
            }
        }

        int i, j;
        for (j = y; j < y + this.robot_height; j++) {
            for (i = x; i < x + this.robot_width; i++) {
                this.worldArray[j][i] = 'R';
            }
        }
            this.xCoord = x;
            this.yCoord = y;
            this.direction = dir;
    }


    //to print the 2D array for visualisation
    public void printmap(char[][] map) {
        for (int i = 0; i < map.length; i++) {
            for (int j = 0; j < map[i].length; j++) {
                System.out.print(map[i][j]);
            }
            System.out.println();
        }
    }

    //print info about robot
    public void printRobotStatus() {
        // Print the robot's coordinates and direction
        System.out.println("Robot Coordinates: (" + this.xCoord + ", " + this.yCoord + ")");
        System.out.println("Robot Direction: " + this.direction);

    }

    //updates robot positions, nurse and charging station positions
    public void updatemap(int robot_x, int robot_y, String direction, ArrayList<int[]> obstacles_coords, int room_num, int charge_x, int charge_y, int nurse_x, int nurse_y) {
       //adding new spotted nurse and charge stations coordinates
        if (charge_x!=-1 && charge_y!=-1) {
            this.staticmap[charge_x][charge_y] = 'C';
            this.C_found = true;
        }
        if (nurse_x!=-1 && nurse_y!=-1) {
            this.staticmap[nurse_x][nurse_y] = 'N';
            this.N_found = true;
        }

        if (this.C_found && this.N_found) this.exploration_mode=false;


        // emptying worldArray of non-static stuff, but keeping explored cells ('.') in exploration mode
        this.worldArray = new char[worldHeight][worldWidth];

        for (int i = 0; i < worldHeight; i++) {
            for (int j = 0; j < worldWidth; j++) {
                    this.worldArray[i][j] = staticmap[i][j];
                }
        }


        //adding the robot position
        setRobot(robot_x, robot_y, direction);

        if (obstacles_coords != null && !obstacles_coords.isEmpty()) {
            //Adding the obstacles that were detected
            for (int[] obstacle : obstacles_coords) {
                int x = obstacle[0];
                int y = obstacle[1];

                //walls are memorized in static map, and obstacles are marked by O
                if (x >= 0 && x < worldHeight && y >= 0 && y < worldWidth) {
                    if (worldArray[x][y] != 'X') worldArray[x][y] = 'O';
                }
            }
        }

        //filling the room to deliver to with D's
        if (room_num != -1) { fillRoom(room_num, 'D');
        }else {
            fillRoom(1, 'H');
            fillRoom(2, 'H');
        }

    }


    /**
     * Finds the coordinates of a 'D' character (delivery point)
     * This simple version finds the *first* 'D' it encounters.
     * Assumes 'D' characters have already been placed by fillRoom() for the *current target room*.
     *
     * @return int[] with {row, col} coordinates of 'D', or null if not found.
     *         Note: 'row' corresponds to the first index of worldArray, 'col' to the second.
     */
    public int[] getDeliveryTargetCoordinates() { // No roomNumber needed if map is always set for current target
        if (this.worldArray == null) {
            System.err.println("Map.getDeliveryTargetCoordinates: worldArray is null!");
            return null;
        }

        for (int r = 0; r < this.worldHeight; r++) {
            for (int c = 0; c < this.worldWidth; c++) {
                if (this.worldArray[r][c] == 'D') {
                    System.out.println("DEBUG Map: Found delivery target 'D' at (row=" + r + ", col=" + c + ")");
                    return new int[]{r, c}; // Returns {row_index, column_index}
                }
            }
        }
        System.err.println("Map.getDeliveryTargetCoordinates: No 'D' found on current map configuration.");
        return null; // No 'D' found
    }

    //given a direction (ex: north), finds the row of Rs of the robot
    //that are most to the north. if it was west for exemple, would find the westmost
    //column of R's
    public ArrayList<int[]> findPerpendicularRs(String direction) {
        //starting from different edges depending on the direction
        int startX = -1, startY = -1;
        ArrayList<int[]> perpendicularRs = new ArrayList<>();

        //the direction of the scan is based on the direction, it is perpendicular to the
        //direction given as input
        switch (direction) {
            case "east":
                //from the rightmost column (eastmost) and scan left
                for (int j = worldWidth - 1; j >= 0; j--) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;
                        }
                    }
                    if (startX != -1) break;
                }
                //after first R, scan vertically to find the entire column
                if (startX != -1) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][startX] == 'R') {
                            perpendicularRs.add(new int[]{i, startX});}}}
                break;

            case "west":
                //from leftmost (westmost) column and scan right
                for (int j = 0; j < worldWidth; j++) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;}}
                    if (startX != -1) break;}
                if (startX != -1) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][startX] == 'R') {
                            perpendicularRs.add(new int[]{i, startX});
                        }
                    }
                } break;

            case "north":
                //from north and downwards
                for (int i = 0; i < worldHeight; i++) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;
                        }
                    }
                    if (startY != -1) break;
                }
                if (startY != -1) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[startY][j] == 'R') {
                            perpendicularRs.add(new int[]{startY, j});
                        }
                    }
                }
                break;

            case "south":
                for (int i = worldHeight - 1; i >= 0; i--) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;
                        }
                    }
                    if (startY != -1) break;
                }
                if (startY != -1) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[startY][j] == 'R') {
                            perpendicularRs.add(new int[]{startY, j});
                        }
                    }
                }
                break;
            default:
                System.out.println("direction is not valid");
                return null;
        }
         //returning the arraylist of coordinates of the Rs chosen
        return perpendicularRs;
    }


    public int findClosestTargetCharacter(ArrayList<int[]> perpendicularRs, char targetChar) {
        int minDistance = Integer.MAX_VALUE;

        //Given a list of Rs, for each does BFS to get to a character and returns the minimal distance
        for (int[] perpendicularR : perpendicularRs) {
            int distance = bfsDistance(perpendicularR, targetChar);
            if (distance != -1 && distance < minDistance) {
                minDistance = distance;
            }
        }

        return minDistance;
    }


    //from a starting coordinate to a target character
    public int bfsDistance(int[] start, char targetChar) {
        //invaliad start
        if (evaluation_map[start[0]][start[1]] == 'X') {
            return -1;
        }

        Queue<int[]> queue = new LinkedList<>();
        boolean[][] visited = new boolean[worldHeight][worldWidth];
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

        //adding starting position ot queeu
        queue.add(new int[]{start[0], start[1], 0}); //{x, y, distance}
        visited[start[0]][start[1]] = true;

        while (!queue.isEmpty()) {
            int[] current = queue.poll();
            int row = current[0];
            int col = current[1];
            int distance = current[2];

            //looking for the target haracter
            if (evaluation_map[row][col] == targetChar) {
                return distance;
            }

            //neighboring positoins
            for (int[] dir : directions) {
                int newRow = row + dir[0];
                int newCol = col + dir[1];

                //not visited cell
                if (newRow >= 0 && newRow < worldHeight && newCol >= 0 && newCol < worldWidth &&
                        !visited[newRow][newCol]) {

                    //NOW LOOK AT THIS
                    if (evaluation_map[newRow][newCol] == ' ' || evaluation_map[newRow][newCol] == targetChar || evaluation_map[newRow][newCol] == 'D' ) {
                        //adding paths to the queue when they dont cross X since cant cross  a wall
                        visited[newRow][newCol] = true;
                        queue.add(new int[]{newRow, newCol, distance + 1});
                    }
                }
            }
        }

        return -1;
    }


    //move all Rs by a given x and y displacement
    public int moveAllRs(int xDisplacement, int yDisplacement, char validation_char) {
        if (validation_char=='X' || validation_char=='O'){
            validation_char = ' ';
        }
        int return_val = 1;
        //Finding coordinates of all the current R's
        ArrayList<int[]> rCoordinates = new ArrayList<>();

        for (int i = 0; i < worldHeight; i++) {
            for (int j = 0; j < worldWidth; j++) {
                if (this.evaluation_map[i][j] == 'R') {
                    rCoordinates.add(new int[]{i, j});}}}

        //Adding the displacement to every R and checking if it is valid
        ArrayList<int[]> newRCoordinates = new ArrayList<>();

        for (int[] coords : rCoordinates) {
            int oldX = coords[0];
            int oldY = coords[1];
            int newY = oldY + yDisplacement;
            int newX = oldX + xDisplacement ;

            //new coordinates are within bounds of the world array
            if (newX >= 0 && newX < worldHeight && newY >= 0 && newY < worldWidth) {
                //he target position in worldArray
                char target = this.evaluation_map[newX][newY];


                if (this. exploration_mode && this.explorationmap[newX][newY]=='.' && this.exploration_mode) {
                    this.retracing_steps = true;
                } else if (this. exploration_mode && this.evaluation_map[newX][newY]=='R' && this.exploration_mode){
                    this.retracing_steps = true;
                }

                //the validation character is used for moves that are double validated
                //further explained in anoother function, ignore for now
                //for most cases, the validation character will simply be ' '
                if (target == ' ' || target == 'R' || target == validation_char) {
                    newRCoordinates.add(new int[]{newX, newY});
                } else if (target == 'D') {
                    //if a position contains D, means entering a room a success,so allowed and special return for it
                    newRCoordinates.add(new int[]{newX, newY});
                    return_val = 2;
                } else {
                    return -1;}

            }else{
                return -1;
            }
        }

        //removing old robot from map
        for (int[] coords : rCoordinates) {
            int oldX = coords[0];
            int oldY = coords[1];
            this.evaluation_map[oldX][oldY] = ' ';
        }

        //adding robot after move to map
        for (int[] coords : newRCoordinates) {
            int newX = coords[0];
            int newY = coords[1];
            this.evaluation_map[newX][newY] = 'R';
        }

        return return_val;
    }


    //Finds a robots new direction after a move and returns it
    public String turn(String current_direction, int degrees) throws Exception {
        int absoluteDegree = 0; // measured from true North
        if (degrees % 90 != 0) throw new Exception("TURN: degrees not a multiple of 90 - " + degrees);
        // Compute the new position from absolute north
        if (current_direction.equals("north")) {
            absoluteDegree = degrees % 360;
        } else if (current_direction.equals("south")) {
            absoluteDegree = (180 + degrees) % 360;
        } else if (current_direction.equals("east")) {
            absoluteDegree = (90 + degrees) % 360;
        } else if (current_direction.equals("west")) {
            absoluteDegree = (270 + degrees) % 360;
        } else throw new Exception("TURN: direction wrong ");

        // Adjust the robot's relative position from absolute position
        switch (absoluteDegree) {
            case 0:
                return "north";

            case 90:
                return "east";

            case 180:
                return "south";
            case 270:
                return "west";
            default:
                throw new Exception("TURN: absoluteDegrees not a multiple of 90 - " + absoluteDegree);
        } }

    //checks when moving, what the value is
    public static int parse_move(String command) {
        command = command.trim();
        if (command.startsWith("#TURN") && command.contains("[")) {
            String value = command.substring(command.indexOf("[") + 1, command.indexOf("]"));
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return -1;
            }
        } else if (command.startsWith("#FORWARD") && command.contains("[")) {
            String value = command.substring(command.indexOf("[") + 1, command.indexOf("]"));
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return -1;
            }
        } else if (command.startsWith("#REVERSE") && command.contains("[")) {
            String value = command.substring(command.indexOf("[") + 1, command.indexOf("]"));
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return -1;
            }
        } else {
            return -1;}}

    //this is the reason why there is a validation character in moveAllRs
    //this function is used to prevent useless turns (ie, to prevent the robot for turning
    //and then finding itself facing a wall). so after a turn, it checks if it is possible
    //to move forward by 15, and only allows turns for which it is possible
    //however, it takes as input validation_char since for exemple turning
    //to touch a charging station is okay if the goal is to charge, so in this
    //case the validation character would be C
    public int validate_turn(String direction, char validation_char) {
    int new_y=0;
    int new_x=0;
        switch (direction) {
            case "north":
                new_y = 0;
                new_x = -15;
                break;
            case "south":
                new_y = 0;
                new_x = 15;
                break;
            case "east":
                new_y = 15;
                new_x = 0;
                break;
            case "west":
                new_y = -15;
                new_x = 0;
                break;
        }
        int result = moveAllRs(new_x, new_y, validation_char);
        return result;
    }

    public int execute_move(String command) throws Exception {
        //deep copy of worldarray into evaluation move
        //to not alter the actual local map
        this.evaluation_map = new char[worldHeight][worldWidth];
        for (int i = 0; i < worldHeight; i++) {
            for (int j = 0; j < worldWidth; j++) {
                if (worldArray[i][j] == '.') {this.evaluation_map[i][j] = ' ';
                } else {this.evaluation_map[i][j] = worldArray[i][j];}}
            }



        if (command.startsWith("#TURN")) {
            int turn_index = parse_move(command);
            String current_direction = this.direction;
            String new_direction = turn(current_direction, turn_index);
            return 1;
        } else if (command.startsWith("#FORWARD")) {
            int new_x = 0;
            int new_y = 0;
            int advance_index = parse_move(command);
            String current_direction = this.direction;
            switch (current_direction) {
                case "north":
                    new_y = 0;
                    new_x = -(advance_index + 5);
                    break;
                case "south":
                    new_y = 0;
                    new_x = advance_index + 5;
                    break;
                case "east":
                    new_y = advance_index + 5;
                    new_x = 0;
                    break;
                case "west":
                    new_y = -(advance_index + 5);
                    new_x = 0;
                    break;
            }
            int result = moveAllRs(new_x, new_y, ' ');
            return result;
        } else if (command.startsWith("#REVERSE")) {
            int new_x = 0;
            int new_y = 0;
            int reverse_index = parse_move(command);
            String current_direction = this.direction;
            switch (current_direction) {
                case "north":
                    new_y = 0;
                    new_x = reverse_index;
                    break;
                case "south":
                    new_y = 0;
                    new_x = -(reverse_index);
                    break;
                case "east":
                    new_y = -(reverse_index);
                    new_x = 0;
                    break;
                case "west":
                    new_y = reverse_index;
                    new_x = 0;
                    break;
            }
            int result = moveAllRs(new_x, new_y, ' ');
            return result;
        } return 1;}


    //returns the distance to a certain character after a move, used for scoring
    public int distance_to_char_after_move(String command, char obj) throws Exception {
        this.retracing_steps=false;
        int err_code = execute_move(command);
        String direction = this.direction;
        //this means the move is out of bounds or invalid
        if (err_code == -1) return -1;
        //this means that a room was successfully entered
        if (err_code == 2 && obj=='D') return 0;
        //when it is a turn command, need to validate that the turn is a useful turn
        //and not simply facing a wall
        if (command.startsWith("#TURN")) {
            int turn_index = parse_move(command);
            String current_direction = this.direction;
            direction = turn(current_direction, turn_index);
            //to prevent entering infinite loop of turning
            int result = validate_turn(direction, obj);
            if (result == -1) return -1;

        }
        ArrayList<int[]> R_for_distance = findPerpendicularRs(direction);
        int distance = findClosestTargetCharacter(R_for_distance, obj);
        return distance;
    }



    //Fills a room that is meant to be a destination. if no destination, fills both rooms with H
    public void fillRoom(int roomNumber, char room) {
        int currentRoom = -1;
        int starting_index_room=0;
        int ending_index_room=0;
        char previous_char = 'X';

        for (int i=0; i< worldHeight; i++) {
            if (this.worldArray[i][40] == 'X' && previous_char == 'X') {
                previous_char = 'X';
            } else if (this.worldArray[i][40]==' ' && previous_char == 'X') {
                currentRoom+=1;
                previous_char = ' ';
                if (currentRoom == roomNumber) {starting_index_room = i;}
            } else if (this.worldArray[i][40]==' ' && previous_char == ' '){
                previous_char = ' ';

            } else if (this.worldArray[i][40]=='X' && previous_char == ' '){
                previous_char = 'X';
                if (currentRoom == roomNumber) {ending_index_room = i-1; break;}

            }
        }

        int first_starting_width_room = -1;
        int first_ending_width_room = -1;

        for (int j = 0; j < worldWidth; j++) {
            if (this.worldArray[starting_index_room][j] == ' ' && first_starting_width_room == -1) {
                first_starting_width_room = j;
            }
            if (this.worldArray[starting_index_room][j] == 'X' && first_starting_width_room != -1) {
                first_ending_width_room = j - 1;
                break;
            }
        }
        int last_starting_width_room = -1;
        int last_ending_width_room = -1;

        for (int j = 0; j < worldWidth; j++) {
            if (this.worldArray[ending_index_room][j] == ' ' && last_starting_width_room == -1) {
                last_starting_width_room = j; //first non wall character
            }
            if (this.worldArray[ending_index_room][j] == 'X' && last_starting_width_room != -1) {
                last_ending_width_room = j - 1; //first wall after room starts
                break;
            }
        }

        //case where the room has door, and so every row doesnt have the same length
        int starting_width_room = Math.max(first_starting_width_room, last_starting_width_room);
        int ending_width_room = Math.min(first_ending_width_room, last_ending_width_room);

        for (int i = starting_index_room; i <= ending_index_room; i++) {
            for (int j = starting_width_room; j <= ending_width_room; j++) {
                if (this.worldArray[i][j] == ' ') {
                    this.worldArray[i][j] = room;
                }
            }
        }

    }

    public void savemap(String map_filename) {
        File file = new File("ObjectsAI/" + map_filename);

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            for (char[] row : staticmap) {
                writer.write(new String(row));
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error saving world to file '" + map_filename + "': " + e.getMessage());
        }
    }




    //MODIFIED:
    public void loadmap(String map_filename) {
        File mapFile = new File("ObjectsAI/" + map_filename);
        boolean useFallback = false;

        // Check if file is missing or empty
        if (!mapFile.exists() || mapFile.length() == 0) {
            if (!mapFile.exists()) {
                try {
                    if (mapFile.createNewFile()) {
                        System.out.println("File '" + mapFile.getPath() + "' not found. Created a new empty file.");
                    }
                } catch (IOException e) {
                    System.err.println("Could not create map file: " + e.getMessage());
                }
            } else {
                System.out.println("Map file '" + mapFile.getName() + "' exists but is empty.");
            }

            System.out.println("Loading fallback map from static_map.txt...");
            mapFile = new File("ObjectsAI/static_map.txt");
            useFallback = true;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(mapFile))) {
            char[][] loadedWorldArray = new char[worldHeight][worldWidth];

            for (int i = 0; i < worldHeight; i++) {
                String line = reader.readLine();
                if (line == null) {
                    throw new IOException("Map file is missing row " + i);
                }
                if (line.length() != worldWidth) {
                    throw new IOException("Row " + i + " length mismatch. Expected: " + worldWidth + ", Found: " + line.length());
                }
                loadedWorldArray[i] = line.toCharArray();
            }

            this.staticmap = loadedWorldArray;

            System.out.println("Loaded map from: " + (useFallback ? "static_map.txt" : map_filename));

        } catch (IOException e) {
            System.err.println("Error loading map from file '" + mapFile.getName() + "': " + e.getMessage());
        }
    }

    public void updateExplorationStatus() {
        boolean foundN = false;
        boolean foundC = false;

        if (this.staticmap != null) {
            for (int i = 0; i < staticmap.length; i++) {
                for (int j = 0; j < staticmap[i].length; j++) {
                    if (staticmap[i][j] == 'N') foundN = true;
                    if (staticmap[i][j] == 'C') foundC = true;
                    // Break early if both are found
                    if (foundN && foundC) break;
                }
                if (foundN && foundC) break;
            }
        }

        this.N_found = foundN;
        this.C_found = foundC;
        this.exploration_mode = !(foundN && foundC);

        if (this.exploration_mode) {
            this.explorationmap = new char[worldHeight][worldWidth];

            for (int i = 0; i < worldHeight; i++) {
                for (int j = 0; j < worldWidth; j++) {
                    this.explorationmap[i][j] = staticmap[i][j];
                }
            }
        }
    }



}




