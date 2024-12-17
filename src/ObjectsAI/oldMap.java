package ObjectsAI;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.TreeMap;

public class oldMap {
    private String initMap;
    public char[][] map; // Robot Local Map
    private int numRow, numCol; // Local Map Dimension
    private int robot_row, robot_col; // Robot Coordinates
    private double robot_dir;

    private int prev_robot_row, prev_robot_col; //used for scoring (to do/undo moves when computing distances)
    private double prev_robot_dir; //used for scoring (to do/undo moves when computing distances)
    private char room_number; //room number of the room the robot R is currently in
    private ArrayList<Integer> charging_station;
    private ArrayList<Integer> nursing_station;



    public oldMap(String Map) throws IOException {
        sortInitMap(Map);
        this.initMap = Map;
        this.prev_robot_dir=-1;
        this.prev_robot_col=-1;
        this.prev_robot_row=-1;
        this.room_number = '-'; /////
        this.charging_station = new ArrayList<>();
        this.nursing_station = new ArrayList<>();

        //TODO: change input type to char[][] and re-write sortInitMap to take char[][] argument
    }
    public void convertToStringMap(char[][] matrixMap){
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < matrixMap.length; i++) {
            sb.append(matrixMap[i]);
            if (i < matrixMap.length - 1) {
                sb.append(",");
            }
        }
        this.initMap = sb.toString();
    }
    /*
     * To load the map from memory into a matrix
     */
    public char[][] sortInitMap(String Map) {
        int row = 400;
        int col = 400;
        String newMap = Map.replace(",", "");

        this.map = new char[row][col];

        int rowIndex = 0;
        int colIndex = 0;
        int mapIndex = 0;

        while (rowIndex < row) {
            colIndex = 0;
            while (colIndex < col) {
                this.map[rowIndex][colIndex] = newMap.charAt(mapIndex);
                mapIndex++;
                colIndex++;
            }
            rowIndex++;
        }

        this.numRow = row;
        this.numCol = col;


        return this.map;
    }

    /*
     * To load the map from a txt file into the array.
     */
    public char[][] loadFromFile(String MapFile) throws IOException {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(MapFile));
            String line;
            int row = 0;
            int col = 0;
            while ((line = reader.readLine()) != null) {
                row++;
                if (line.length() > col) {
                    col = line.length();
                }
            }
            this.map = new char[row][col];
            //Filling up the array
            reader.close();
            reader = new BufferedReader(new FileReader(MapFile));
            int rowIndex = 0;
            while ((line = reader.readLine()) != null) {
                for (int colIndex = 0; colIndex < line.length(); colIndex++) {
                    this.map[rowIndex][colIndex] = line.charAt(colIndex);
                }
                rowIndex++;
            }
            this.numRow = this.map.length;
            this.numCol = this.map[0].length;
            return this.map;
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    /*
     * To display the 2D Map.
     */
    public void printMap( char[][] map) {
        for (int i = 0; i < map.length; i++) {
            for (int j = 0; j < map[i].length; j++) {
                System.out.print(map[i][j] + " ");
            }
            System.out.println();
        }
    }

    /*
     * Clears the map of everything to bring it back to what a static map would look like.
     */
    public void clearMap() throws IOException {
        sortInitMap(this.initMap);
    }

    /*
     * Updates the map with new object detections.
     */
    public void updateMap(ArrayList<Double> o_rows, ArrayList<Double> o_cols, ArrayList<Double> h_rows, ArrayList<Double> h_cols){
        for (int i=0; i<h_cols.size(); i++){
            this.map[h_rows.get(i).intValue()][h_cols.get(i).intValue()]='H';
        }
        for (int i=0; i<o_cols.size(); i++){
            this.map[o_rows.get(i).intValue()][o_cols.get(i).intValue()]='O';
        }
    }

    /*
     * Places the robot at a specific position.
     */
    public void setRobot(double robot_row, double robot_col, double dir){
        if (robot_row <= 0 || robot_row >= this.numRow|| robot_col <= 0 || robot_col >= this.numCol){
            //invalid coordinates
            System.out.println("Local Map Update Error.");
            System.out.println("Invalid Robot coordinates: robot row = " + robot_row + ", robot col = " + robot_col);
        } else {
            //case where the robot was previously inside the nursing, charging or destination room
            if (this.room_number != '-' && this.map[(int)robot_row][(int)robot_col] != 'C'
                    && this.map[(int)robot_row][(int)robot_col] != 'N' && this.map[(int)robot_row][(int)robot_col] != 'D') {
                //this.map[this.robot_row][this.robot_col] = room_number; //assign room number on the map
                this.room_number = '-';
            }
            //case where the robot is set to be in the destination room
            if (this.map[(int)robot_row][(int)robot_col] == 'D') {
                this.room_number = this.map[(int)robot_row][(int)robot_col];
            }
            //case where the robot is at the nursing station
            if (this.map[(int)robot_row][(int)robot_col] == 'N') {
                this.room_number = 'N';
                if (this.nursing_station.isEmpty()) {
                    this.nursing_station.add((int)robot_row);
                    this.nursing_station.add((int)robot_col);
                }
            }
            //case where the robot is at the charging station
            if (this.map[(int)robot_row][(int)robot_col] == 'C') {
                this.room_number = 'C';
                if (this.charging_station.isEmpty()) {
                    this.charging_station.add((int)robot_row);
                    this.charging_station.add((int)robot_col);
                }
            }
            this.robot_row = (int)robot_row;
            this.robot_col = (int)robot_col;
            this.map[this.robot_row][this.robot_col] = 'R';
            this.robot_dir = dir;

        }
    }
    public void setDestination(int xCoord, int yCoord){
        //make sure no other destination
        for (int i = 0; i < this.map.length; i++){
            for (int j = 0; j < this.map[i].length; j++){
                if (this.map[i][j] == 'D') {
                    this.map[i][j] = '-';

                }
            }
        }
        //set destination on map
        this.map[xCoord][yCoord] = 'D';
    }
    public double distance(String command, char object) throws IOException {
        int error_num = execute_command(command);
        ///0.001: means it needs to get executed
        if (error_num==0) {
            //undoLastMove();
            return 0.0001;
        }
        //9999: means the command is invalid, as seen by a return of 1 in execute command
        if (error_num==1){
            //undoLastMove();
            return 9999;
        }

        double dist = -1;
        //case 1: checking distance to N or C or room
        if (object == 'C' || object == 'N' || object == 'D') {
            if (object == 'D' && this.room_number!='-'){
                if (this.room_number!=object){ //case where trying to enter the wrong room
                    if (command.equals("#TURN(180)")){
                    } else{
                        undoLastMove();
                        return 9999;
                    }
                } else {
                    undoLastMove();
                    return 0.0001;
                }
            }

            ArrayList<Integer> coordinates = finding_object_coordinates(object);
            int objectRow = coordinates.get(0);
            int objectCol = coordinates.get(1);

            if (objectRow == -1 || objectCol == -1) {
                undoLastMove();
                return 9999;
            }
            dist = Math.pow(Math.abs(robot_row - objectRow),2) + Math.pow(Math.abs(robot_col - objectCol),2);
        }
        //case 2: distance to a marker H or O
        if (object == 'H' || object == 'O') {
            if (error_num==1) {return 9999;}
            int min_distance = 1000;
            int current_distance = -1;

            for (int i = 0; i < this.numRow; i++) {
                for (int j = 0; j < this.numCol; j++){
                    if (this.map[i][j] == 'H' || this.map[i][j] == 'O') {
                        current_distance = Math.abs(robot_row - i) + Math.abs(robot_col - j);
                        //return the minimal distance as to consider the worst case of proximity
                        if (current_distance <= min_distance) {
                            min_distance = current_distance;
                        }
                    }
                }
            }
            if (min_distance != 1000) {
                dist = min_distance;
            } else {
                dist = 9999;
            }

        }
        undoLastMove(); //undoing the last move since it is not an actual move performed by robot but a scoring attempt
        return dist;
    }


    // A Scoring Attempt - executes a given string command and then updates the markers
    public int execute_command(String cmd) throws IOException {
        // Removed updateMarkers()
        /*
        if (cmd.equals("#SAVE_STATE []")){
            //this.turn_off(); ///// Unsure to should keep this or not
            //exit(2);
        }

        if (cmd.equals("#CHARGE []")) {
            this.battery+=10;
            if (this.battery>100){this.battery=100;}
            return 0;
        }
        if (cmd.equals("#PLUG []")) {this.plugged=true;updateMarkers(); return 0;}
        if (cmd.equals("#UNPLUG []")) {this.plugged=false; updateMarkers();return 0;}
        if (cmd.equals("#DELIVER []")) {this.delivery='-'; updateMarkers();return 0;}
        if (cmd.equals("#TAKE_DELIVERY []")) {this.delivery='O';updateMarkers(); return 0;}
         */

        System.out.println("Scoring received command: " + cmd);

        if (cmd.equals("#STEP []")) {
            //this.battery-=1;
            if (this.robot_dir == 0) {int err_code = move(0,this.robot_row,this.robot_col+1); return err_code;}
            if (this.robot_dir == 1) {int err_code = move(1,this.robot_row-1,this.robot_col); return err_code;}
            if (this.robot_dir == 2) {int err_code = move(2,this.robot_row,this.robot_col-1); return err_code;}
            if (this.robot_dir == 3) {int err_code = move(3,this.robot_row+1,this.robot_col); return err_code;}
        } if (cmd.equals("#STEP_RIGHT []")) { //north east step.
            //this.battery-=1;
            if (this.robot_dir == 0) {int err_code = move(0,this.robot_row+1,this.robot_col+1); return err_code;}
            if (this.robot_dir == 1) {int err_code = move(1,this.robot_row-1,this.robot_col+1); return err_code;}
            if (this.robot_dir == 2) {int err_code = move(2,this.robot_row-1,this.robot_col-1); return err_code;}
            if (this.robot_dir == 3) {int err_code = move(3,this.robot_row+1,this.robot_col-1); return err_code;}
        } if (cmd.equals("#STEP_LEFT []")) { //north west step.
            //this.battery-=1;
            if (this.robot_dir == 0) {int err_code = move(0,this.robot_row-1,this.robot_col+1); return err_code;}
            if (this.robot_dir == 1) {int err_code = move(1,this.robot_row-1,this.robot_col-1); return err_code;}
            if (this.robot_dir == 2) {int err_code = move(2,this.robot_row+1,this.robot_col-1); return err_code;}
            if (this.robot_dir == 3) {int err_code = move(3,this.robot_row+1,this.robot_col+1); return err_code;}
            //This turn_90 turns left
        } if (cmd.equals("#TURN(270)")) {
            //this.battery-=1;
            if (this.robot_dir==0) {
                int err_code = move(1,this.robot_row-1,this.robot_col);
                //updateMarkers();
                return err_code;

            }if (this.robot_dir==1){
                int err_code = move(2,this.robot_row,this.robot_col-1);
                //updateMarkers();
                return err_code;

            } if (this.robot_dir==2){
                int err_code = move(3,this.robot_row+1,this.robot_col);
                //updateMarkers();
                return err_code;

            } if (this.robot_dir==3){
                int err_code = move(0,this.robot_row,this.robot_col+1);
                //updateMarkers();
                return err_code;
            }

        } if (cmd.equals("#TURN(90)")){
            if (this.robot_dir == 0) {
                int err_code = move(3, this.robot_row + 1, this.robot_col);
                //updateMarkers();
                return err_code;
            } else if (this.robot_dir == 1) {
                int err_code = move(0, this.robot_row, this.robot_col + 1);
                //updateMarkers();
                return err_code;
            } else if (this.robot_dir == 2) {
                int err_code = move(1, this.robot_row - 1, this.robot_col);
                //updateMarkers();
                return err_code;
            } else if (this.robot_dir == 3) {
                int err_code = move(2, this.robot_row, this.robot_col - 1);
                //updateMarkers();
                return err_code;
            }
        }
        if (cmd.equals("#TURN(180)")) {
            //this.battery-=1;

            if (this.robot_dir==0){
                int err_code = move(2,this.robot_row,this.robot_col);
                //updateMarkers();
                return err_code;

            } if (this.robot_dir==1){
                int err_code = move(3,this.robot_row,this.robot_col);
                //updateMarkers();
                return err_code;
            } if (this.robot_dir==2){
                int err_code = move(0,this.robot_row,this.robot_col);
                //updateMarkers();
                return err_code;
            }if (this.robot_dir==3){
                int err_code = move(1,this.robot_row,this.robot_col);
                //updateMarkers();
                return err_code;
            }
        }
        //updateMarkers();
        return 0;
    }


    //moves robot at new rows and columns and direction
    public int move(int newDir, int newRow, int newCol) {
        //invalid cases
        if (newRow<=0 || newRow>=numRow || newCol<=0 || newCol>=numCol) return 1;
        if (this.map[newRow][newCol]=='X' ||this.map[newRow][newCol]=='O' || this.map[newRow][newCol]=='H'){
            return 1;
        }

        if (newDir!=this.robot_dir) {this.prev_robot_dir=this.robot_dir; this.robot_dir=newDir;}
        //case where robot moving to a free place
        if (this.map[newRow][newCol] == ' ' && room_number == '-' && !Character.isDigit(this.map[newRow][newCol]) ) {
            prev_robot_row = robot_row;
            prev_robot_col = robot_col;

            robot_row = newRow;
            robot_col = newCol;
            this.map[newRow][newCol] = 'R';
            this.map[prev_robot_row][prev_robot_col] = ' ';
            //case where robot moving into  a room
        } else if (Character.isDigit(this.map[newRow][newCol])) {
            room_number = map[newRow][newCol];
            this.map[newRow][newCol] = 'R';
            prev_robot_row = robot_row;
            prev_robot_col = robot_col;

            robot_row = newRow;
            robot_col = newCol;
            this.map[prev_robot_row][prev_robot_col] = ' ';
            //case where robot moving outside of a room
        } else if (this.map[newRow][newCol] == ' ' && room_number != '-') {
            prev_robot_row = robot_row;
            prev_robot_col = robot_col;

            robot_row = newRow;
            robot_col = newCol;
            this.map[newRow][newCol] = 'R';
            this.map[prev_robot_row][prev_robot_col] = room_number;
            room_number = '-';
        }
        return 2;
    }


    //cancels out the last move the robot made by bringing it back to its previous direction and position in the 2d map
    public void undoLastMove() {
        if (this.prev_robot_dir!=-1){ this.robot_dir=this.prev_robot_dir; this.prev_robot_dir=-1;}
        //case where the robot had previously moved into a free space
        if (prev_robot_row != -1 && prev_robot_col != -1 && room_number == '-' && !Character.isDigit(this.map[prev_robot_row][prev_robot_col])) {
            this.map[robot_row][robot_col] = ' ';
            this.map[prev_robot_row][prev_robot_col] = 'R';
            robot_row = prev_robot_row;
            robot_col = prev_robot_col;
            prev_robot_row = -1;
            prev_robot_col = -1;

            //case where the robot had previously moved into a room
        } else if (prev_robot_row != -1 && prev_robot_col != -1 && room_number != '-') {
            this.map[robot_row][robot_col] = room_number;
            this.map[prev_robot_row][prev_robot_col] = 'R';
            room_number = '-';
            robot_row = prev_robot_row;
            robot_col = prev_robot_col;
            prev_robot_row = -1;
            prev_robot_col = -1;
            //case where the robot had previously moved out of a room
        } else if (prev_robot_row != -1 && prev_robot_col != -1 && Character.isDigit(this.map[prev_robot_row][prev_robot_col])) {
            room_number = this.map[prev_robot_row][prev_robot_col];
            this.map[prev_robot_row][prev_robot_col] = 'R';
            this.map[robot_row][robot_col] = ' ';
            robot_row = prev_robot_row;
            robot_col = prev_robot_col;
            prev_robot_row = -1;
            prev_robot_col = -1;
        }
    }

    public void setMarkers(MARKERS markers){
        // Set the makers on local map represented as integers
        int charging_x = markers.getCharging().get(0);
        int charging_y = markers.getCharging().get(1);
        this.map[charging_x][charging_y] = 'C';

        int nursing_x = markers.getNursing().get(0);
        int nursing_y = markers.getNursing().get(1);
        this.map[nursing_x][nursing_y] = 'N';

        ArrayList<Integer> rooms_x = markers.getRooms_row();
        ArrayList<Integer> rooms_y = markers.getRooms_col();

        for (int i = 2; i < markers.getRooms_col().size(); i++){
            this.map[rooms_x.get(i)][rooms_y.get(i)] = (char) i;
        }

    }

    //finds the coordinates of a specific object in map and returns them in an arraylist with row first and column second
    public ArrayList<Integer> finding_object_coordinates(char object){
        int objectRow = -1;
        int objectCol = -1;

        for (int row = 0; row < map.length; row++) {
            for (int col = 0; col < map[row].length; col++) {
                if (map[row][col] == object) {
                    objectRow = row;
                    objectCol = col;
                    break;
                }
            }
        }

        ArrayList<Integer> coordinates= new ArrayList<>();
        coordinates.add(objectRow);
        coordinates.add(objectCol);
        return coordinates;
    }


}