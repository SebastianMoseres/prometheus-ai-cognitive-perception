package ExpertSystem;

import BasicAI.AITuple;

import java.util.ArrayList;
import java.util.Scanner;

public class TesterExpertSystem {
    public static void processTuple(AITuple tuple) {
        ArrayList<AITuple> tuples;
        ArrayList<AITuple> inputFacts = new ArrayList<AITuple>();
        String token, argument;
        Scanner in;
        int result;

        if (tuple.type == 'x') {
            in = new Scanner(tuple.tag);
            token = in.next();
            if (in.hasNext()) {
                argument = in.next();
                tuple.iValue = Integer.parseInt(argument.substring(1,argument.length()-1));
            }
            else tuple.iValue = 10;
            tuple.tag = token;
        }

        if (tuple.tag.equals("#FORWARD"))         System.out.println(tuple.iValue);
        else if (tuple.tag.equals("#REVERSE"))    System.out.println(tuple.iValue);
        else if (tuple.tag.equals("#TURN"))       System.out.println( tuple.iValue);
        else if (tuple.tag.equals("#INFRARED"))   System.out.println("works");
        else if (tuple.tag.equals("#ULTRASOUND")) System.out.println("works");
        else if (tuple.tag.equals("#TOUCH"))      System.out.println("works");
        else System.out.println("No such cmd define!");
    }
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
            for (AITuple tuple : result){
                processTuple(tuple);
            }

        } catch(Exception e) {
            System.out.println("Tester: "+e.getMessage());
            return;
        }

        //
        // Testing completed
    }
}
