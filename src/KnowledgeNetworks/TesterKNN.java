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
            System.out.println("Current working directory: " + System.getProperty("user.dir"));

            KNN knn = new KNN("knn_seb.txt");

            //testing that it is capable of returning goals
            ArrayList<Goal> goals= knn.think("$NIL");

            //testing that it is capable of firing nodes based on Think method
            inputs.add(new AITuple("Fact","NURSE"));
            results = knn.think(3, inputs);

            System.out.println("==============Results:\n");
            System.out.println(results);

        } catch(Exception e) {
            System.out.println("KNN Tester error: "+e.getMessage());
            e.printStackTrace();
        }
    }
}
