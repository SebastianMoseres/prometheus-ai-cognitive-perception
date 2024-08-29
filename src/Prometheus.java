import BasicAI.AITuple;
import ExpertSystem.ES;
import ExpertSystem.Rule;
import MetaModeller.META;
import NeuralNetworks.NN;
import KnowledgeNetworks.KNN;
import ObjectsAI.Classification;
import ObjectsAI.Goal;

import java.util.ArrayList;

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

    // TODO: Next steps for Prometheus
    //    1. Need to make AI config file
    //    2. Need to create code to process AI config file
    //    3. Build avatar and attach AI from config
    //    4. Test that it works by having avatar move around
    //    5. Next step: avatar configuration file
    //    6. Directory structure for testing config files & experiments

    public Prometheus() throws Exception {
        this.wm = null;
        this.o = null;

        this.knn = new KNN("src/KnowledgeNetworks/knn.txt");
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
    public ArrayList<AITuple> think(int depth, WorldModel worldModel, WorldObject worldObject) throws Exception {

        System.out.println("================================= Iteration" + count + " ===============================================");
        count++;

        ArrayList<AITuple> tuples = new ArrayList<>();
        ArrayList<AITuple> ai_tuples = new ArrayList<>();
        ArrayList<Rule> rules;
        ArrayList<String> facts;
        ArrayList<String> recommendations;
        int result;

        this.wm = worldModel;
        this.o  = worldObject;

        // Step 1: Invoke sensors
        result = this.wm.ultrasound(this.o);
        tuples.add(new AITuple("sensor","ULTRASOUND",result));

        result = this.wm.infrared(this.o);
        tuples.add(new AITuple("sensor","infrared",result));

        result = this.wm.touch(this.o);
        tuples.add(new AITuple("sensor","touch",result));

        if (this.starting == 0){
            this.starting = 1;
            this.classification = new Classification(tuples);
            this.classification.addInitialInfo(tuples, "src/ObjectsAI/AIconfig.txt");
        }

        // Step 2: Call the neural networks to classify the sensor data
        // (the initial interpretation)
        //tuples = this.nn.think(depth, tuples);
        ai_tuples = this.classification.functions(tuples);

        //System.out.println(ai_tuples);
        // Step 3: Call the knowledge nodes to activate related information
        // (given the initial interpretation, select appropriate learned behaviors)
        rules = this.knn.think(depth, ai_tuples);
        //System.out.println("here are the rules: " + rules);

        // Step 4: Call the expert system to produce a recommendation list of moves
        facts = this.es.parseAITuple(ai_tuples);
        recommendations = this.es.think(facts, rules);
        //System.out.println("here are the recommendations:" + recommendations);

        // Step 5: Call the meta modeller for the final move
        // (models the recommendations and selects the best move)
        ArrayList<AITuple> best_cmd = new ArrayList<>();
        best_cmd.add(this.meta.think(depth, tuples, facts, recommendations));
        //System.out.println(this.meta.getActive_goal());
        //System.out.println("best cmd is:" + best_cmd);
        // Step 6: Return the result to be executed by the motors


        return best_cmd;
    }
}