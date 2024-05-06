package ObjectsAI;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;

public class MARKERS {
    private ArrayList<Integer> charging_station;
    private ArrayList<Integer> nursing_station;
    private ArrayList<Integer> rooms_row;
    private ArrayList<Integer> rooms_col;

    public MARKERS(String filemarkers) throws IOException {
        charging_station = new ArrayList<>();
        nursing_station = new ArrayList<>();
        rooms_row = new ArrayList<>(); // index = marker number
        rooms_col = new ArrayList<>(); // eg. index 0 is charging station
        loadFromFile(filemarkers);
    }

    public void loadFromFile(String filemarkers) throws IOException {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(filemarkers));
            String line;
            while ((line = reader.readLine()) != null) {
                String[] coordinates = line.substring(2).split("-");
                // Marker '0' : charging Station
                if (line.startsWith("0:")) {
                    if (coordinates.length == 2) {
                        int row = Integer.parseInt(coordinates[0]); //before - is the row
                        int col = Integer.parseInt(coordinates[1]); //after - is the column
                        charging_station.add(row);
                        charging_station.add(col);
                        rooms_row.add(0,row);
                        rooms_col.add(0,col);
                    }
                // Marker '1' : nursing statin
                } else if (line.startsWith("1:")) {
                    if (coordinates.length == 2) {
                        int row = Integer.parseInt(coordinates[0]);
                        int col = Integer.parseInt(coordinates[1]);
                        nursing_station.add(row);
                        nursing_station.add(col);
                        rooms_row.add(1, row);
                        rooms_col.add(1, col);
                    }
                }
                // Marker '2' - '9' : rooms
                else{
                    if (coordinates.length == 2) {
                        int roomNumber = Character.getNumericValue(line.charAt(0));
                        int row = Integer.parseInt(coordinates[0]);
                        int col = Integer.parseInt(coordinates[1]);
                        rooms_row.add(roomNumber, row);
                        rooms_col.add(roomNumber, col);
                    }
                }
            }
        } finally {
            if (reader != null) {
                reader.close();
            }
        }
    }

    /*
     * Getters
     */
    public ArrayList<Integer> getNursing(){return nursing_station;}
    public ArrayList<Integer> getCharging() {return charging_station;}

    public ArrayList<Integer> getRooms_row() {return rooms_row;}
    public ArrayList<Integer> getRooms_col() {return rooms_col;}

}
