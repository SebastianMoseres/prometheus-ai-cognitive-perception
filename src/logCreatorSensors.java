import java.util.ArrayList;
import java.util.Arrays;
import BasicAI.AITuple;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;

public class logCreatorSensors {

    WorldModel wm;
    WorldObject worldObject;
    ArrayList<AITuple> sensors_input;
    ArrayList<AITuple> sensors_output;

    public logCreatorSensors(WorldModel wm, WorldObject worldObject) {
        this.wm = wm;
        this.worldObject = worldObject;
        this.sensors_input = new ArrayList<>();
        this.sensors_output = new ArrayList<>();
        refresh(); // Initialize sensor data on creation
    }

    public void refresh() {
        // Clear previous data
        
        sensors_input.clear();
        sensors_output.clear();

        // Collect new sensor data
        String camera_seb = wm.camera_revamp(worldObject);
        sensors_input.add(new AITuple("sensor", "CAMERA_REVAMP", camera_seb));

        double[] gps = wm.GPS(worldObject);
        sensors_input.add(new AITuple("sensor", "GPS", gps));

        double[] lidar = wm.lidar(worldObject);
        System.out.println("DEBUG: LiDAR Readings: " + Arrays.toString(lidar));
        sensors_input.add(new AITuple("sensor", "LIDAR", lidar));

        // Get robot position
        sensors_output.add(new AITuple("sensor", "ROBOT_POSITION", new double[]{worldObject.xCoord, worldObject.yCoord}));

        // Get positions of nearby robots and objects in a certain radius
        double radius = 50.0;
        for (WorldObject o : wm.objects) {
            System.out.println("DEBUG: Object: " + o.name + " at (" + o.xCoord + ", " + o.yCoord + ")");
            double distance = Math.sqrt(Math.pow(o.xCoord - worldObject.xCoord, 2) + Math.pow(o.yCoord - worldObject.yCoord, 2));
            if (distance <= radius) {
                sensors_output.add(new AITuple(o.shape, "OBJECT_POSITION", new double[]{o.xCoord, o.yCoord}));
                
            }
        }

        System.out.println("Sensors being Logged.");
        logToFile(); // Log after refreshing data
    }

    private void logToFile() {
        
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("sensor_log.txt", true))) {
            writer.write("Start of new move data: \n");
            writer.write("Input: \n");
            for (AITuple tuple : sensors_input) {
                if (tuple.dArrayValue instanceof double[]) {
                    writer.write(tuple.category + " : " + tuple.tag + " : " + Arrays.toString(tuple.dArrayValue));
                } else {
                    writer.write(tuple.toString());
                }
                writer.newLine();
            }

            // Log outputs after inputs
            writer.write("Output: \n");
            for (AITuple tuple : sensors_output) {
                
                if (tuple.dArrayValue instanceof double[]) {
                    writer.write(tuple.category + " : " + tuple.tag + " : " + Arrays.toString((double[]) tuple.dArrayValue));
                } else {
                    writer.write(tuple.toString());
                }
                writer.newLine();
            }
            writer.newLine(); // Add an empty line

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}