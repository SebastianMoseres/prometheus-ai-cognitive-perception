import BasicAI.AITuple;
import ExpertSystem.ES;
import ExpertSystem.Rule;
import MetaModeller.META;
import NeuralNetworks.NN;
import KnowledgeNetworks.KNN;
import ObjectsAI.Classification;
import ObjectsAI.Goal;

import java.util.ArrayList;
import java.util.List;

import static java.lang.System.exit;

public class Prometheus {
    // AI Layers
    private NN nn;
    KNN knn;
    private ES es;
    META meta;
    Classification classification;
    private int starting;

    int count = 1;
    int turnCount = 0;

    // Sensors and motors
    WorldModel wm;
    WorldObject o;
    logCreatorSensors sensor_logging;


    public Prometheus() throws Exception {
        this.wm = null;
        this.o = null;

        this.knn = new KNN("KnowledgeNetworks/knn.txt"); //This is like a starting point for the memory - what it has remembered?
        this.es = new ES(new ArrayList<>());

        this.starting = 0;
        ArrayList<Goal> goals = new ArrayList<>();
        goals = knn.think("$NIL");
        if (goals==null) {
            System.out.println("Error Message: KNN goal is null.");
            exit(3);
        }
        this.meta = null; //new META(goals, this.knn.getKnn_map());
    }

    public Prometheus(String knn_source_file) throws Exception {
        this.wm = null;
        this.o = null;

        this.knn = new KNN(knn_source_file);
        this.es = new ES(new ArrayList<>());

        this.starting = 0;
        ArrayList<Goal> goals = new ArrayList<>();
        goals = knn.think("$NIL");
        if (goals==null) {
            System.out.println("Error Message: KNN goal is null.");
            exit(3);
        }
        this.meta = null; //new META(goals, this.knn.getKnn_map());
    }


    // The think() method - the main prometheus pipeline
    public AITuple think(int depth, WorldModel worldModel, WorldObject worldObject) throws Exception {
        System.out.println("================================= Iteration" + count + " ===============================================");
        count++;
        ArrayList<AITuple> tuples = new ArrayList<>();
        ArrayList<AITuple> ai_tuples = new ArrayList<>();
        ArrayList<Rule> rules;
        ArrayList<String> facts;
        ArrayList<String> recommendations;
        int result;
        double[] result_double;


        this.wm = worldModel;
        this.o  = worldObject;

        //result = this.wm.ultrasound(this.o);
        //tuples.add(new AITuple("sensor","ULTRASOUND",result));

        

        // result_double = this.wm.lidarSensor(worldObject);

        // // Convert the lidar data to AITuple objects
        // ArrayList<AITuple> LidarTuples = new ArrayList<>();

        // for (int i = 0; i < result_double.length; i++) {
        //     double distance = result_double[i];
                
        //     // Create a new AITuple for each lidar distance value
        //     // Assume category is "LIDAR" and tag is the index or identifier for each ray
        //     String tag = "Ray" + i;

        //     // Create a float AITuple because lidar distance is a floating-point value
        //     AITuple tuple = new AITuple("LIDAR", tag, (float) distance);
        //     tuples.add(tuple);
        //     LidarTuples.add(tuple);
        // }

        // Step 1: Invoke sensors

        //Just added
        if (this.sensor_logging == null) {
            this.sensor_logging = new logCreatorSensors(wm, o);
        }
        else {
            this.sensor_logging.refresh();
        }
        // logCreatorSensors new_sensor_logging = new logCreatorSensors(wm, o);

        result = this.wm.infrared(this.o);
        tuples.add(new AITuple("sensor","INFRARED",result));

        String color_seen;
        color_seen = this.wm.camera(this.o);
        tuples.add(new AITuple("sensor","CAMERA",color_seen));

        result = this.wm.touch(this.o);
        tuples.add(new AITuple("sensor","TOUCH",result));

        result = wm.chargeStation(this.o);
        tuples.add(new AITuple("sensor", "CHARGESTATION", result));

        result=wm.batteryLevel(this.o);
        tuples.add(new AITuple("robotinfo", "BATTERY", result));

        

        //for dir, let 0=east, 1=north, 2=west,3=south
        String dir= wm.Orientation(this.o);
        if (dir.equals("north")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 1));
        } else if (dir.equals("south")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 3));
        } else if (dir.equals("east")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 0));
        } else if (dir.equals("west")) {
            tuples.add(new AITuple("robotinfo", "ORIENTATION", 2));
        }

        boolean state_info = wm.pluggedState(this.o);
        if (state_info==true) {
            tuples.add(new AITuple("robotinfo", "PLUGGED", "true"));
        } else {
            tuples.add(new AITuple("robotinfo", "PLUGGED", "false"));
        }
        state_info = wm.OnorOff(this.o);
        if (state_info==true) {
            tuples.add(new AITuple("robotinfo", "TURNEDON", "true"));
        } else {
            tuples.add(new AITuple("robotinfo", "TURNEDON", "false"));
        }

        int XCoord = wm.XCoord(this.o);
        tuples.add(new AITuple("robotinfo","XCOORD", XCoord));
        int YCoord = wm.YCoord(this.o);
        tuples.add(new AITuple("robotinfo","YCOORD", YCoord));


        boolean holding_delivery = wm.isdeliveryheld(this.o);
        if (holding_delivery==true) {
            tuples.add(new AITuple("taskinfo", "HOLDING_DELIVERY", "true"));
        } else {
            tuples.add(new AITuple("taskinfo", "HOLDING_DELIVERY", "false"));
        }

        int room_delivery = wm.getroomtodeliver(this.o);
        tuples.add(new AITuple("taskinfo", "ROOM", room_delivery));



        if (this.starting == 0){
            this.classification = new Classification(tuples, true);
            ArrayList<Goal> goals = this.knn.think("$NIL");
            this.meta = new META(goals);
            this.starting =1;
        }

        // Step 2: classify the sensor data
        // (the initial interpretation)
        //tuples = this.nn.think(depth, tuples);
        boolean log = true;
        ai_tuples = this.classification.functions(tuples);    //This is point I really care about!!!!!
        //temporary, just to check if tuples printing correctly
        System.out.println(ai_tuples);


        // Step 3: Call the knowledge nodes to activate related information
        // (given the initial interpretation, select appropriate learned behaviors)
        rules = this.knn.think(depth, ai_tuples);
        //System.out.println("should print goals");
        //System.out.println(this.knn.think("$NIL"));
        //System.out.println("these are KNN RULES");
        //System.out.println(rules);

        // Step 4: Call the expert system to produce a recommendation list of moves
        facts = this.es.parseAITuple(ai_tuples);
        recommendations = this.es.think(facts, rules);
        System.out.println("here are the recommendations:" + recommendations);


        // Step 5: Call the meta for the final move
        AITuple final_cmd = this.meta.think(ai_tuples,recommendations);

        return final_cmd;
    }

    public void closeLoggers() {
    }
}