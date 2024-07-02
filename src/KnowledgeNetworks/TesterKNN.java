package KnowledgeNetworks;

import BasicAI.AITuple;
import ExpertSystem.Rule;

import java.util.ArrayList;

public class TesterKNN {
    public static void main(String[] args) {
        try {
            KNParser knParser              = new KNParser("src/KnowledgeNetworks/knn_new.txt");
            ArrayList<AITuple> inputs      = new ArrayList<>();
            ArrayList<KnowledgeNode> nodes;
            ArrayList<Rule> results;
            KNN knn;

            nodes = knParser.getAllKnowledgeNodes();
            //knn = new KNN(nodes);

            //System.out.println(knn);

            inputs.add(new AITuple("test","A"));
            //results = knn.think(0, inputs);

            System.out.println("==============Results:\n");
            //System.out.println(results);

        } catch(Exception e) {
            System.out.println("KNN Tester error: "+e.getMessage());
            e.printStackTrace();
        }
    }
}
