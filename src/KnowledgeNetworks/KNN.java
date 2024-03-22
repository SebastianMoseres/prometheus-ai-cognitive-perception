package KnowledgeNetworks;

import BasicAI.AIProcedure;
import BasicAI.AITuple;

import java.util.ArrayList;

public class KNN implements AIProcedure {
    ArrayList<KnowledgeNode> network;

    KNN (ArrayList<KnowledgeNode> network) {
        this.network = network;
    }

    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData) throws Exception {
        ArrayList<AITuple> result = new ArrayList<>();

        return result;
    }

    public String toString() {
        return this.network.toString();
    }
}
