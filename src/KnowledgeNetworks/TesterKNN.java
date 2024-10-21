package KnowledgeNetworks;

import BasicAI.AITuple;
import ExpertSystem.Rule;
import ObjectsAI.Goal;

import java.util.ArrayList;

public class TesterKNN {
    public static void main(String[] args) {
        try {
            ArrayList<AITuple> inputs      = new ArrayList<>();
            ArrayList<KnowledgeNode> nodes;
            ArrayList<Rule> results;
            KNN knn = new KNN("src/KnowledgeNetworks/knn_new.txt");

            //testing that it is capable of returning goals
            ArrayList<Goal> goals= knn.think("$NIL");
            System.out.println(goals.get(0).toString());

            //testing that it is capable of firing nodes based on Think method
            inputs.add(new AITuple("Fact","A"));
            results = knn.think(0, inputs);

            System.out.println("==============Results:\n");
            System.out.println(results);

        } catch(Exception e) {
            System.out.println("KNN Tester error: "+e.getMessage());
            e.printStackTrace();
        }
    }
}
