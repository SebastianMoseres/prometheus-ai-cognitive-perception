import BasicAI.AITuple;
import ExpertSystem.ES;
import ExpertSystem.Rule;
import MetaModeller.META;
import NeuralNetworks.NN;
import KnowledgeNetworks.KNN;

import java.util.ArrayList;

public class Prometheus {
    // AI Layers
    private NN nn;
    private KNN knn;
    private ES es;
    private META meta;

    // Sensors and motors
    WorldModel wm;
    WorldObject o;

    // The think() method - the main prometheus pipeline
    public ArrayList<AITuple> think(int depth, WorldModel worldModel, WorldObject worldObject) throws Exception {
        ArrayList<AITuple> tuples = new ArrayList<>();
        ArrayList<Rule> rules;
        ArrayList<String> facts;
        ArrayList<String> recommendations;
        int result;

        this.wm = worldModel;
        this.o  = worldObject;

        // TODO: Future - The following pipeine calls to think might need to change
        //  this is only stub code to help direct future development

        // Step 1: Invoke sensors
        result = this.wm.ultrasound(this.o);
        tuples.add(new AITuple("sensor","ULTRASOUND",result));

        result = this.wm.infrared(this.o);
        tuples.add(new AITuple("sensor","infrared",result));

        result = this.wm.touch(this.o);
        tuples.add(new AITuple("sensor","touch",result));

        // Step 2: Call the neural networks to classify the sensor data
        // (the initial interpretation)
        tuples = this.nn.think(depth, tuples);

        // Step 3: Call the knowledge nodes to activate related information
        // (given the initial interpretation, select appropriate learned behaviors)
        rules = this.knn.think(depth, tuples);

        // Step 4: Call the expert system to produce a recommendation list of moves
        facts = this.es.parseAITuple(tuples);
        recommendations = this.es.think(facts, rules);

        // Step 5: Call the meta modeller for the final move
        // (models the recommendations and selects the best move)
        tuples = this.meta.think(depth, tuples, facts, recommendations);

        // Step 6: Return the result to be executed by the motors
        return tuples;
    }
}
