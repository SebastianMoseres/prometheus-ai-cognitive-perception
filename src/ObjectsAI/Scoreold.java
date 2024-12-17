package ObjectsAI;

import ExpertSystem.Clause;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import KnowledgeNetworks.KNParser;
import KnowledgeNetworks.KnowledgeNode;

public class Scoreold {
    public String name;
    public String correspondingFormula;
    public ArrayList<Goal> allGoals; //all goals in the knn
    public ArrayList<Score> allScores; //all scores in the knn
    public String main_operation;
    public ArrayList<String> add_terms;
    private oldMap localmap;

    public Scoreold(String name, String correspondingFormula) throws Exception {
        this.allGoals = new ArrayList<>();
        this.allScores = new ArrayList<>();
        this.correspondingFormula = correspondingFormula;
        this.name = name;
        Clause formula = new Clause(this.correspondingFormula);
        this.main_operation = formula.getPredicate();
        this.add_terms = null;
        if (this.main_operation.equals("ADD")) {
            this.add_terms = add_parser(this.correspondingFormula);
        }

    }


    //computes the score of a string command given as input, given a certain room_number char and location char.
    public double compute(ArrayList<String> all_commands, String command, int xCoord, int yCoord, char location) throws IOException {
        //can't perform any scoring if no local map
        if (this.localmap==null) return -1;
        //case where need to check the distance to a given room_number
        if (this.main_operation.equals("DIST") && xCoord != -1 && yCoord != -1 && this.correspondingFormula.equals("DIST(<ROOM>)")) {
            this.localmap.setDestination(xCoord, yCoord);
            return localmap.distance(command, 'D');
            //case where need to check the distance to an object (find the minimal since this is the worst case safety wise)
        } else if (this.main_operation.equals("DIST")  && this.correspondingFormula.equals("DIST(<OBJECT>")){
            double distance_1 = localmap.distance(command, 'O');
            double distance_2 = localmap.distance(command, 'H');
            double min = Math.min(distance_1, distance_2);
            return min;
            //case where need to check the distance to a location (either C or N)
        } else if (this.correspondingFormula.equals("DIST(<LOCATION>)")) {
            return localmap.distance(command, location);
        } else if (this.correspondingFormula.equals("DIST(C)")) {
            return localmap.distance(command, 'C');
        } else if (this.correspondingFormula.equals("DIST(N)")) {
            return localmap.distance(command, 'N');
        }
        return -1;

    }

    //helpers and setters-----------------------------------------------------------------------------

    //currently unused since the cases where score formula starts with add are not in use. exclusively using the ones
    //that simply compute distances
    public static ArrayList<String> add_parser(String entire_formula) {
        ArrayList<String> result = new ArrayList<>();
        int i = 0;

        while (i < entire_formula.length()) {
            int start = entire_formula.indexOf("#", i);
            int end = entire_formula.indexOf(")", start);

            if (start != -1 && end != -1) {
                result.add(entire_formula.substring(start, end + 1));
                i = end + 1;
            } else {
                break;
            }
        }

        return result;
    }
    public void set_map(oldMap map){
        this.localmap=map;
    }

    @Override
    public String toString() {
        return "Score{name='" + name + "', formula='" + correspondingFormula + "', operation='" + main_operation + "'}";
    }

    public boolean check(String correspondingScoreName) throws FileNotFoundException {
        KNParser kp = new KNParser("src/KnowledgeNetworks/knn_new.txt");
        ArrayList<KnowledgeNode> allNodes = kp.getAllKnowledgeNodes();

        for (KnowledgeNode node: allNodes){
            if (node.getTag().contains(correspondingScoreName)){
                //check if node.tags contain the score
                for (String tag: node.getTags()){
                    if (this.name.equals(extractScoreObject(tag))){
                        return true;
                    }
                }
            }
        }

        return false;
    }

    public static String extractScoreObject(String input) {
        String startDelimiter = "#SCORE(";
        String endDelimiter = ")";

        int startIndex = input.indexOf(startDelimiter);
        int endIndex = input.indexOf(endDelimiter, startIndex) + endDelimiter.length();

        if (startIndex != -1 && endIndex != -1) {
            return input.substring(startIndex, endIndex);
        }
        return null;
    }

}



