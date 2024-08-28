package KnowledgeNetworks;

import BasicAI.AITuple;
import ExpertSystem.Rule;
import ExpertSystem.Clause;
import ObjectsAI.Goal;
import ObjectsAI.Map;
import ObjectsAI.Score;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;


public class KNN {
    ArrayList<KnowledgeNode> network;
    ArrayList<KnowledgeNode> fired;
    ArrayList<String> facts;

    ArrayList<Goal> goal_nodes;
    ArrayList<Score> score_nodes;
    Scanner ptr2; Scanner ptr3;
    KnowledgeNode no_name; //used to indicate the absence of a KN (kind of the KN equivalent of null)
    String knn_Filename;
    public Map knn_map;
    public String knn_String_Map;
    int starting;

    public KNN (String filename) throws Exception{
        this.knn_Filename = filename;
        this.network = new ArrayList<>();
        this.fired   = new ArrayList<>();
        this.facts   = new ArrayList<>();
        this.starting = 0;
        no_name = new KnowledgeNode("NONAME", 0, new ArrayList<>(), new ArrayList<>());
        goal_nodes = new ArrayList<>();
        score_nodes = new ArrayList<>();
        load_KNN();
        setMapField();
    }

    int get_goals_scores() throws Exception {
        String word = "START";
        String tag = "";
        int activation = 0;
        int threshold = 0;
        ArrayList<String> tags = new ArrayList<>();
        String goal_name = "";
        String goal_correspondingScore = "";
        String goal_ruleFormula = "";
        String score_name = "";
        String score_correspondingFormula = "";
        boolean isGoal = false;
        boolean isScore = false;

        try {
            while (!word.equals("KN:")) {
                word = ptr3.next().toUpperCase();
            }

            while (!word.equals(":ENDKN")) {
                word = ptr3.next().toUpperCase();
                switch (word) {
                    case "TAG:":
                        tag = ptr3.next().toUpperCase();
                        if (tag.startsWith("#GOAL")) {
                            goal_name = tag;
                            isGoal = true;
                        } else if (tag.startsWith("#SCORE")) {
                            score_name = tag;
                            isScore = true;
                        }
                        break;
                    case "ACT:":
                        activation = ptr3.nextInt();
                        break;
                    case "THR:":
                        threshold = ptr3.nextInt();
                        break;
                    case "TAGS:":
                        String tempTag = ptr3.next().toUpperCase();
                        while (!tempTag.equals(":END")) {
                            tags.add(tempTag);
                            tempTag = ptr3.next().toUpperCase();
                        }
                        break;
                }
            }

            if (isGoal) {
                // Create the Clause for goal and extract necessary information
                Clause goalClause = new Clause(goal_name);
                goal_ruleFormula = goalClause.getPredicate();
                goal_correspondingScore = String.join(",", goalClause.getTerms());
                Goal current_goal = new Goal(goal_name, goal_ruleFormula, goal_correspondingScore);
                this.goal_nodes.add(current_goal);
                return 1;
            } else if (isScore) {
                // Create the Clause for score and extract necessary information
                Clause scoreClause = new Clause(score_name);
                score_correspondingFormula = scoreClause.getPredicate() + "(" + String.join(",", scoreClause.getTerms()) + ")";
                Score current_score = new Score(score_name, score_correspondingFormula);
                this.score_nodes.add(current_score);
                return 1;
            } else {
                return 0;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }


    void load_KNN() throws Exception {
        int returned_integer;
        KnowledgeNode node;
        try {
            ptr3 = new Scanner(new FileReader(this.knn_Filename));
            returned_integer=get_goals_scores();
            while (returned_integer!=0){
                returned_integer=get_goals_scores();
            }
            ptr3.close();

            for (Goal goal: this.goal_nodes){
                goal.set_allScores(this.score_nodes);
            }
            for (Score score: this.score_nodes){
                score.allScores=this.score_nodes;
                score.allGoals=this.goal_nodes;
            }
            KNParser kp = new KNParser(this.knn_Filename);
            node = kp.getNode();
            while (node != null) {
                this.network.add(node); // changed this.nodes from the original file to be this.network
                node = kp.getNode();
            }

        } catch (FileNotFoundException e) {
            System.out.println("Can't open knn.txt");

        }
    }
    public void setMapField(){
        try {
            ptr3 = new Scanner(new FileReader("src/KnowledgeNetworks/initialMap.txt"));
            char[][] matrixMap = new char[400][400];
            for (int i = 0; i < matrixMap.length; i++){
                for (int j = 0; j < matrixMap[0].length; j++){
                    matrixMap[i][j] = '-';
                }
            }
            while (ptr3.hasNextLine()){
                String line = ptr3.nextLine().trim();
                if (line.isEmpty() || line.startsWith("#")){
                    continue;
                }
                if (line.equalsIgnoreCase("#EndMap")) {
                    break;
                } else {
                    String[] parts = line.split(" ");
                    String shape = parts[1];
                    int x = Integer.parseInt(parts[2]);
                    int y = Integer.parseInt(parts[3]);
                    int xWidth = Integer.parseInt(parts[4]);
                    int yWidth = Integer.parseInt(parts[5]);

                    switch(shape){
                        case "rect":
                            for (int i = x; i < x + xWidth; i++){
                                for (int j = y; j < y + yWidth; j++){
                                    matrixMap[i][j] = 'X'; //set to wall
                                }
                            }
                            break;
                        case "nursing_station":
                            for (int i = x; i < x + xWidth; i++){
                                for (int j = y; j < y + yWidth; j++){
                                    matrixMap[i][j] = 'N';
                                }
                            }
                            break;
                        case "charging_station":
                            for (int i = x; i < x + xWidth; i++){
                                for (int j = y; j < y + yWidth; j++){
                                    matrixMap[i][j] = 'C';
                                }
                            }
                            break;
                    }
                    if (shape.startsWith("room")){
                        for (int i = x; i < x + xWidth; i++){
                            for (int j = y; j < y + yWidth; j++){
                                matrixMap[i][j] = shape.charAt(4);
                            }
                        }
                    }
                }
            }
            StringBuilder stringMap = new StringBuilder();
            for (char[] chars : matrixMap) {
                for (char aChar : chars) {
                    stringMap.append(aChar);
                }
            }
            String knn_map = stringMap.toString();

            this.knn_String_Map = knn_map;
            this.knn_map = new Map(knn_String_Map);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void setMap(ArrayList<AITuple> inputFacts) {
        for (AITuple ait: inputFacts){
            if (ait.category.equalsIgnoreCase("map")){
                inputFacts.remove(ait);
                inputFacts.add(new AITuple("map", this.knn_String_Map));
                break;
            }
        }
    }

    // For first call to think, returns goals and their score functions
    public ArrayList<Goal> think(String starting){
        if (!starting.equals("$NIL")) return null;
        else { return this.goal_nodes;}
    }

    // Fires tags based on thresholds, activation, depth, and sensor input
    public ArrayList<Rule> think(int depth, ArrayList<AITuple> inputFacts) throws Exception {
        if (this.starting == 0) {
            this.starting = 1;
            setMap(inputFacts);
        }
        ArrayList<Rule> result = new ArrayList<>();
        if (!this.facts.isEmpty()) this.facts.clear();

        // Step 1: Extract facts from inputData
        for (AITuple aiT: inputFacts) {
            switch(aiT.type) {
                case 'x':
                    this.facts.add(aiT.tag);
                    break;
                case 's':
                    // TODO: - future: add the values
                case 'i':
                case 'f':
                default:
                    throw new Exception("KNN.think() Step 1 error AITuple type not implemented. Type="+aiT.type);
            }
        }


        // Step 2: Forward Spread of Activation
        this.fired = forwardActivation(this.facts);
        // Step 3: Extract and return rules
        for(KnowledgeNode node:this.fired) {
            for (Rule r: node.rules) {
                if (r != null) result.add(r);
            }
        }

        return result;
    }

    ArrayList<KnowledgeNode> forwardActivation(ArrayList<String> facts) {
        ArrayList<KnowledgeNode> results = new ArrayList<>();
        ArrayList<String> newFacts       = new ArrayList<>();
        ArrayList<String> oldFacts       = new ArrayList<>();
        Boolean quiescence;

        do {
            quiescence = true;
            for (KnowledgeNode node : this.network) {
                for (String fact : facts) {
                    if (node.activation < node.threshold && node.tag.equals(fact)) {
                        quiescence = false;
                        node.activation++;
                        if (node.activation >= node.threshold)
                            newFacts.addAll(node.tags);
                    }
                }
            }

            // Prepare for next iteration
            oldFacts.addAll(facts);
            if (!facts.isEmpty()) facts.clear();
            facts.addAll(newFacts);
            if (!newFacts.isEmpty()) newFacts.clear();

        } while(!quiescence);

        // Extract all the nodes that fired & reset activation since we are iterating
        for(KnowledgeNode node: this.network) {
            if (node.activation >= node.threshold)
                results.add(node);

            node.activation = 0;
        }

        return results;
    }
    public Map getKnn_map() {
        return this.knn_map;
    }
    public String getKnn_String_Map() {return this.knn_String_Map;}

    public ArrayList<Score> getScore_nodes() {
        return score_nodes;
    }

    public String toString() {
        return this.network.toString();
    }
}
