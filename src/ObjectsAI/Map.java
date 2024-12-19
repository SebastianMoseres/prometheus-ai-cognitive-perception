package ObjectsAI;

import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Scanner;
import java.util.*;

public class Map {
    int worldHeight;
    int worldWidth;
    int robot_width;
    int robot_height;
    public char[][] worldArray;
    char[][] staticmap;
    char[][] evaluation_map;
    ArrayList<MemorizedObject> objects;
    char occupied_room;

    // Constructor to initialize the map
    public Map() throws Exception {
        try {
            AImemoryParser mem = new AImemoryParser("src/ObjectsAI/AImemory.txt");
            this.worldHeight = mem.maxHeight;
            this.worldWidth = mem.maxWidth;
            this.objects = mem.objects;
            char[][] filled_array = fillWorldArray(this.worldWidth, this.worldHeight);
            this.worldArray = filled_array;
            char[][] stat_array = clear(filled_array);
            this.staticmap = stat_array;

        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }


    // Function to fill a 2D array representing the world with object shapes
    public char[][] fillWorldArray(int maxWidth, int maxHeight) {
        // Initialize a 2D array with empty spaces
        char[][] worldArray = new char[maxHeight][maxWidth];
        for (int i = 0; i < maxHeight; i++) {
            for (int j = 0; j < maxWidth; j++) {
                worldArray[i][j] = ' ';  // Empty space
            }
        }
        // Iterate over all objects in the world model and update the array
        for (MemorizedObject wo : this.objects) {
            if (wo.shape.equals("rect")) {
                // Rectangular objects become 'X'
                for (int i = wo.yCoord; i < wo.yCoord + wo.yEnd; i++) {
                    for (int j = wo.xCoord; j < wo.xCoord + wo.xEnd; j++) {
                        if (i < maxHeight && j < maxWidth) {
                            worldArray[i][j] = 'X';  // Rectangular object
                        }
                    }
                }
            } else if (wo.shape.equals("circle")) {
                // Circular objects become 'O'
                for (int i = wo.yCoord; i < wo.yCoord + wo.yEnd; i++) {
                    for (int j = wo.xCoord; j < wo.xCoord + wo.xEnd; j++) {
                        if (i < maxHeight && j < maxWidth) {
                            worldArray[i][j] = 'O';  // Circular object
                        }
                    }
                }
            } else if (wo.shape.equals("chargeStation=") || wo.shape.equals("chargeStation")) {
                // Charge stations become 'C'
                if (wo.xCoord < maxWidth && wo.yCoord < maxHeight) {
                    worldArray[wo.yCoord][wo.xCoord] = 'C';  // Charge station
                }
            } else if (wo.shape.equals("nurseStation=") || wo.shape.equals("nurseStation")) {
                // Charge stations become 'C'
                if (wo.xCoord < maxWidth && wo.yCoord < maxHeight) {
                    worldArray[wo.yCoord][wo.xCoord] = 'N';  // Nharge station
                }
            } else if (wo.shape.equals("robot=")) {
                // Robots become 'R'
                this.robot_width = wo.xEnd;
                this.robot_height = wo.yEnd;
                for (int i = wo.yCoord; i < wo.yCoord + wo.yEnd; i++) {
                    for (int j = wo.xCoord; j < wo.xCoord + wo.xEnd; j++) {
                        if (i < maxHeight && j < maxWidth) {
                            worldArray[i][j] = 'R';  // Robot
                        }
                    }
                }
            }
        }

        // Return the populated 2D array
        return worldArray;
    }

    public void setRobot(int x, int y, String dir) {
        int i, j;
        for (j = y; j < y + this.robot_height; j++) {
            for (i = x; i < x + this.robot_width; i++) {
                this.worldArray[j][i] = 'R';
            }
        }
        //updating the robot object itself with new info
        MemorizedObject robot = null;
        for (MemorizedObject obj : objects) {
            if (obj.robot) {  // Robot has robot=true
                robot = obj;
                break;
            }
        }

        if (robot != null) {
            robot.xCoord = x;
            robot.yCoord = y;
            robot.direction = dir;
        }
    }


    //modify so that it works according to tuple classifications, should
    //also take them as input
    public void updatemap(int robot_x, int robot_y, String direction, ArrayList<int[]> obstacles_coords, int room_num, int charge_x, int charge_y, int nurse_x, int nurse_y) {

        //First removing objects from list except for robot since not visible anymore
        Iterator<MemorizedObject> iterator = this.objects.iterator();
        while (iterator.hasNext()) {
            MemorizedObject obj = iterator.next();
            if (!obj.robot) {
                iterator.remove(); // Remove the object unless robot
            }
        }

        //adding new spotted nurse and charge stations coordinates
        if (charge_x!=-1 && charge_y!=-1) this.staticmap[charge_x][charge_y] = 'C';
        if (nurse_x!=-1 && nurse_y!=-1) this.staticmap[nurse_x][nurse_y] = 'N';


        //Second, making worldarray into static empty to fill it out later
        this.worldArray = new char[worldHeight][worldWidth];
        for (int i = 0; i < worldHeight; i++) {
            for (int j = 0; j < worldWidth; j++) {
                this.worldArray[i][j] = staticmap[i][j];  // Copy the state of worldArray to evaluation_map
            }
        }

        //Adding the robot position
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

        if (room_num != -1) { fillRoom(room_num, 'D');
        }else {
            fillRoom(1, 'H');
            fillRoom(2, 'H');
        }

    }

    public char[][] clear(char[][] map) {
        // Create a new array of the same size as the original map
        char[][] newMap = new char[map.length][map[0].length];

        // Copy the content of the original map to the new map, clearing it as needed
        for (int i = 0; i < map.length; i++) {
            for (int j = 0; j < map[i].length; j++) {
                // If the map element is not 'X', set it to a space (' ')
                if (map[i][j] != 'X' && map[i][j] != 'C' && map[i][j] != 'N') {
                    newMap[i][j] = ' ';
                } else {
                    newMap[i][j] = map[i][j]; // Preserve 'X' values
                }
            }
        }
        // Return the new map (cleared)
        return newMap;
    }


    public ArrayList<int[]> findPerpendicularRs(String direction) {
        // Depending on the direction, we will start from different edges
        int startX = -1, startY = -1;
        ArrayList<int[]> perpendicularRs = new ArrayList<>();

        // Scan based on direction
        switch (direction) {
            case "east":
                // Start from the rightmost column (eastmost) and scan left
                for (int j = worldWidth - 1; j >= 0; j--) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;
                        }
                    }
                    if (startX != -1) break; // Break outer loop when first R is found
                }
                // After finding the first 'R', scan vertically (north-south) in the same column
                if (startX != -1) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][startX] == 'R') {
                            perpendicularRs.add(new int[]{i, startX});
                        }
                    }
                }
                break;

            case "west":
                // Start from the leftmost column and scan right
                for (int j = 0; j < worldWidth; j++) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;
                        }
                    }
                    if (startX != -1) break; // Break outer loop when first R is found
                }
                // After finding the first 'R', scan vertically (north-south) in the same column
                if (startX != -1) {
                    for (int i = 0; i < worldHeight; i++) {
                        if (this.evaluation_map[i][startX] == 'R') {
                            perpendicularRs.add(new int[]{i, startX});
                        }
                    }
                }
                break;

            case "north":
                // Start from the topmost row and scan downward (south)
                for (int i = 0; i < worldHeight; i++) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;
                        }
                    }
                    if (startY != -1) break; // Break outer loop when first R is found
                }
                // After finding the first 'R', scan horizontally (east-west) in the same row
                if (startY != -1) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[startY][j] == 'R') {
                            perpendicularRs.add(new int[]{startY, j});
                        }
                    }
                }
                break;

            case "south":
                // Start from the bottommost row and scan upward (north)
                for (int i = worldHeight - 1; i >= 0; i--) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[i][j] == 'R') {
                            startX = j;
                            startY = i;
                            break;
                        }
                    }
                    if (startY != -1) break; // Break outer loop when first R is found
                }
                // After finding the first 'R', scan horizontally (east-west) in the same row
                if (startY != -1) {
                    for (int j = 0; j < worldWidth; j++) {
                        if (this.evaluation_map[startY][j] == 'R') {
                            perpendicularRs.add(new int[]{startY, j});
                        }
                    }
                }
                break;

            default:
                System.out.println("Invalid direction. Use 'east', 'west', 'north', or 'south'.");
                return null;
        }

        return perpendicularRs; // Return the ArrayList of coordinates
    }

    // Helper function to calculate Manhattan distance between two points
    public int calculateDistance(int[] point1, int[] point2) {
        return Math.abs(point1[0] - point2[0]) + Math.abs(point1[1] - point2[1]);
    }
/*
    // Function to find the closest targetChar to a list of perpendicular Rs
    public int findClosestTargetCharacter(ArrayList<int[]> perpendicularRs, char targetChar) {
        int[] closestCoords = null;
        int minDistance = 9999999;

        // Iterate through the list of perpendicular Rs
        for (int[] perpendicularR : perpendicularRs) {
            // For each perpendicular R, search for the closest targetChar in the worldArray
            for (int i = 0; i < worldHeight; i++) {
                for (int j = 0; j < worldWidth; j++) {
                    if (this.evaluation_map[i][j] == targetChar) {
                        // Calculate the distance between the perpendicular R and the target character
                        int distance = calculateDistance(perpendicularR, new int[]{i, j});
                        // If the distance is smaller than the current minDistance, update
                        if (distance < minDistance) {
                            minDistance = distance;
                            closestCoords = new int[]{i, j};
                        }
                    }
                }
            }
        }


        return minDistance;
    }

 */
public int findClosestTargetCharacter(ArrayList<int[]> perpendicularRs, char targetChar) {
    int minDistance = Integer.MAX_VALUE;

    //check for every perpendicular R bc rerpesents direction it is heading
    for (int[] perpendicularR : perpendicularRs) {
        int distance = bfsDistance(perpendicularR, targetChar);
        if (distance != -1 && distance < minDistance) {
            minDistance = distance;
        }
    }

    return minDistance;
}


    private int bfsDistance(int[] start, char targetChar) {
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
        // Step 1: Collect coordinates of all 'R' positions
        ArrayList<int[]> rCoordinates = new ArrayList<>();

        for (int i = 0; i < worldHeight; i++) {
            for (int j = 0; j < worldWidth; j++) {
                if (this.evaluation_map[i][j] == 'R') {
                    rCoordinates.add(new int[]{i, j});
                }
            }
        }


        // Step 2: Add displacement to each coordinate and check target positions
        ArrayList<int[]> newRCoordinates = new ArrayList<>();

        for (int[] coords : rCoordinates) {
            int oldX = coords[0];
            int oldY = coords[1];
            int newY = oldY + yDisplacement ;
            int newX = oldX + xDisplacement ;


            //new coordinates are within bounds of the world array
            if (newX >= 0 && newX < worldHeight && newY >= 0 && newY < worldWidth) {
                //he target position in worldArray
                char target = this.evaluation_map[newX][newY];


                if (target == ' ' || target == 'R' || target == validation_char) {
                    //Empty space or another 'R', move 'R' here
                    newRCoordinates.add(new int[]{newX, newY});
                } else if (target == 'D') {
                    // Position contains 'D', move 'R' here
                    newRCoordinates.add(new int[]{newX, newY});
                    return_val = 2;  //2 for successfully entering room
                } else {
                    System.out.println("thouching stuff");
                    //invalid position
                    return -1;  // 0 if invalid position
                }
            } else {
                //out of bounds, return 0
                return -1;
            }
        }

        //Step 3: removing old robot from map
        for (int[] coords : rCoordinates) {
            int oldX = coords[0];
            int oldY = coords[1];
            this.evaluation_map[oldX][oldY] = ' ';
        }

        //Step 4: adding robot after move to map
        for (int[] coords : newRCoordinates) {
            int newX = coords[0];
            int newY = coords[1];
            this.evaluation_map[newX][newY] = 'R';
        }

        return return_val;
    }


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
        }
    }

    public static int parse_move(String command) {
        // Trim any leading or trailing whitespace
        command = command.trim();
        // Check if the command matches #TURN, #FORWARD, or #REVERSE with value in square brackets
        if (command.startsWith("#TURN") && command.contains("[")) {
            // Extract the value inside the square brackets
            String value = command.substring(command.indexOf("[") + 1, command.indexOf("]"));
            try {
                // Return the parsed integer value
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return -1; // Return -1 for invalid number format
            }
        } else if (command.startsWith("#FORWARD") && command.contains("[")) {
            // Extract the value inside the square brackets
            String value = command.substring(command.indexOf("[") + 1, command.indexOf("]"));
            try {
                // Return the parsed integer value
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return -1; // Return -1 for invalid number format
            }
        } else if (command.startsWith("#REVERSE") && command.contains("[")) {
            // Extract the value inside the square brackets
            String value = command.substring(command.indexOf("[") + 1, command.indexOf("]"));
            try {
                // Return the parsed integer value
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return -1; // Return -1 for invalid number format
            }
        } else {
            return -1; // Return -1 for unknown command
        }
    }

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

        // Initialize evaluation_map as a copy of worldArray
        this.evaluation_map = new char[worldHeight][worldWidth];
        for (int i = 0; i < worldHeight; i++) {
            for (int j = 0; j < worldWidth; j++) {
                this.evaluation_map[i][j] = worldArray[i][j];  // Copy the state of worldArray to evaluation_map
            }
        }

        if (command.startsWith("#TURN")) {
            int turn_index = parse_move(command);
            String current_direction = find_robot_direction();
            String new_direction = turn(current_direction, turn_index);
            return 1;

        } else if (command.startsWith("#FORWARD")) {
            int new_x = 0;
            int new_y = 0;
            int advance_index = parse_move(command);
            String current_direction = find_robot_direction();
            switch (current_direction) {
                case "north":
                    new_y = 0;
                    new_x = -(advance_index+5);
                    break;
                case "south":
                    new_y = 0;
                    new_x = advance_index+5;
                    break;
                case "east":
                    new_y = advance_index+5;
                    new_x = 0;
                    break;
                case "west":
                    new_y = -(advance_index+5);
                    new_x = 0;
                    break;
            }
            int result = moveAllRs(new_x, new_y, ' ');
            return result;
        } else if (command.startsWith("#REVERSE")) {
            int new_x = 0;
            int new_y = 0;
            int reverse_index = parse_move(command);
            String current_direction = find_robot_direction();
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

        }
        return 1;
    }

    public int distance_to_char_after_move(String command, char obj) throws Exception {
        int err_code = execute_move(command);
        String direction = find_robot_direction();
        //this means the move is out of bounds or something
        if (err_code == -1) return -1; //negative value means error
        //err_code 2 means entering room, use when implementing tasks
        if (err_code == 2 && obj=='D') return 0;
        if (command.startsWith("#TURN")) {
            int turn_index = parse_move(command);
            String current_direction = find_robot_direction();
            direction = turn(current_direction, turn_index);
            //to prevent entering infinite loop of turning
            int result = validate_turn(direction, obj);
            if (result == -1) return -1;

        }
        ArrayList<int[]> R_for_distance = findPerpendicularRs(direction);
        int distance = findClosestTargetCharacter(R_for_distance, obj);
        //distance of 9999999 means object not found
        return distance;
    }

    public String find_robot_direction() {
        MemorizedObject robot = null;
        for (MemorizedObject obj : objects) {
            if (obj.robot) {  // Robot has robot=true
                robot = obj;
                break;
            }
        }

        if (robot == null) {
            System.out.println("No robot found in the world.");
            return null;
        }

        // Determine the direction of the robot
        String direction = robot.direction;  // 'east', 'west', 'north', 'south'
        return direction;
    }


    // Function to print the 2D array for visualization
    public void printmap(char[][] map) {
        for (int i = 0; i < map.length; i++) {
            for (int j = 0; j < map[i].length; j++) {
                System.out.print(map[i][j]);
            }
            System.out.println();
        }
    }

    public void printRobotStatus() {
        // Find the robot object in the objects list
        MemorizedObject robot = null;
        for (MemorizedObject obj : objects) {
            if (obj.robot) {  // Robot has robot=true
                robot = obj;
                break;
            }
        }
        if (robot != null) {
            // Print the robot's coordinates and direction
            System.out.println("Robot Coordinates: (" + robot.xCoord + ", " + robot.yCoord + ")");
            System.out.println("Robot Direction: " + robot.direction);
        } else {
            System.out.println("No robot found in the world.");
        }
    }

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

        // Scan the first row of the room (starting_index_room) to find the width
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
                last_starting_width_room = j; // First non-wall character
            }
            if (this.worldArray[ending_index_room][j] == 'X' && last_starting_width_room != -1) {
                last_ending_width_room = j - 1; // First wall after the room starts
                break;
            }
        }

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
}




