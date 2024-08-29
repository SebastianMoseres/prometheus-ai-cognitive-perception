package ExpertSystem;

import BasicAI.AITuple;

import java.util.ArrayList;

public class TesterExpertSystem {
    public static void main(String[] args) {

        //
        // Testing the Expert System
        //

        ES es = new ES("src/ExpertSystem/rulebase2.txt");

        //ArrayList<String> inputFacts = new ArrayList<>();
        ArrayList<AITuple> inputFacts = new ArrayList<>();
        ArrayList<AITuple> result = new ArrayList<>();

        inputFacts.add(new AITuple("Test","AA(10)"));
        //inputFacts.add(new AITuple("Test","ABC"));
        inputFacts.add(new AITuple("Test","ULTRASOUND(3)"));

        try {
            result = es.think(0, inputFacts);
            System.out.println("\n=======\nES:\n"+es.toString());
            System.out.println("\n=======\nResult:\n"+result.toString());
        } catch(Exception e) {
            System.out.println("Tester: "+e.getMessage());
            return;
        }

        //
        // Testing completed
    }
}
