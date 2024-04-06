package MetaModeller;

import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.util.ArrayList;

public class META {
    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData, ArrayList<String> facts, ArrayList<String> recommendations) throws Exception {
        ArrayList<AITuple> result = new ArrayList<>();

        // TODO: Placeholder code for META.think()

        for (String rec: recommendations) {
            result.add(new AITuple("x", rec));
        }

        return result;
    }
}
