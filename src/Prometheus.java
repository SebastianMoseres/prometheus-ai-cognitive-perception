import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.util.ArrayList;

public class Prometheus implements AIProcedure {
    WorldModel wm;
    WorldObject o;
    public ArrayList<AITuple> think(WorldModel wm, WorldObject worldObject) throws Exception {
        ArrayList<AITuple> tuples;

        this.wm = wm;
        this.o  = worldObject;

        tuples = think(0, null);

        return tuples;
    }
    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData) throws Exception {
        ArrayList<AITuple> tuples = new ArrayList<>();
        int result;

        // Step 1: Invoke sensors
        // TODO: This code needs to be removed from WorldView.update() and put into
        //  this function and then we need to replace the ES call from update() to
        //  use instead Prometheus.think()
        result = this.wm.ultrasound(this.o);
        tuples.add(new AITuple("sensor","ULTRASOUND",result));

        result = this.wm.infrared(this.o);
        tuples.add(new AITuple("sensor","infrared",result));

        result = this.wm.touch(this.o);
        tuples.add(new AITuple("sensor","touch",result));

        // Step 2: Call the neural networks

        // Step 3: Call the knowledge nodes

        // Step 4: Call the expert system

        // Step 5: Call the meta modeller

        // Step 6: Return the result to be executed by the motors

        return tuples;
    }
}
