package KnowledgeNetworks;

import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Scanner;
import java.util.stream.Collectors;

import BasicAI.AITuple;
import ExpertSystem.Clause;
import ExpertSystem.Rule;
import ObjectsAI.Goal;
import ObjectsAI.Map;
import ObjectsAI.Score;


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
        load_network_scores_goals();
    }

    void load_network_scores_goals() throws Exception {
        KnowledgeNode node;
        String goal_name = "";
        String goal_correspondingScore = "";
        String goal_ruleFormula = "";
        String score_name = "";
        String score_correspondingFormula = "";
        String goal_tag;
        String score_tag;
        try {
            //parsing all the nodes and adding them to the network
            KNParser kp = new KNParser(this.knn_Filename);
            node = kp.getNode();
            //special case of nodes that are goals and scores, recognizing them as such
            while (node != null) {
                if (node.getTag().startsWith("#GOAL")) {
                    goal_name = node.getTag();
                    goal_tag= (node.getTags()).get(0);
                    Clause goal_clause= new Clause(goal_tag);
                    Goal current_goal = new Goal(goal_name,goal_clause.getPredicate(),(goal_clause.getTerms()).get(0));
                    this.goal_nodes.add(current_goal);
                }
                if (node.getTag().startsWith("#SCORE")) {
                    score_name = node.getTag();
                    score_tag=(node.getTags()).get(0);
                    Score current_score = new Score(score_name,score_tag);
                    this.score_nodes.add(current_score);
                }
                this.network.add(node);
                node = kp.getNode();
            }
            for (Goal goal: this.goal_nodes){
                goal.set_allScores(this.score_nodes);
            }
            for (Score score: this.score_nodes){
                score.allScores=this.score_nodes;
                score.allGoals=this.goal_nodes;
            }
        } catch (FileNotFoundException e) {
            System.out.println("Can't open "+ this.knn_Filename);
        }
    }


    //first call to think, returns goals and their score functions
    public ArrayList<Goal> think(String starting){
        if (!starting.equals("$NIL")) return null;
        else { return this.goal_nodes;}
    }

    //fires tags based on thresholds, activation, depth, and sensor input
    public ArrayList<Rule> think(int depth, ArrayList<AITuple> inputFacts) throws Exception {
        


        if (this.starting == 0) {
            this.starting = 1;
        }
        ArrayList<Rule> result = new ArrayList<>();
        if (!this.facts.isEmpty()) this.facts.clear();

        //Step 1: Extract facts from inputData
        for (AITuple aiT: inputFacts) {
            this.facts.add(aiT.tag);
        }

        //Step 2: Forward Spread of Activation
        this.fired = forwardActivation(this.facts);
        //System.out.println("DEBUG KNN: Fired Knowledge Nodes: " + this.fired.stream().map(kn -> kn.tag).collect(Collectors.toList())); // See which KNs fired
        //Step 3: Extract and return rules
        for(KnowledgeNode node:this.fired) {
            //System.out.println("DEBUG KNN: Node " + node.tag + " contributed rules: " + node.rules); // See which rules are loaded
            for (Rule r: node.rules) {
                if (r != null) result.add(r);
            }
        }

        return result;
    }

    ArrayList<KnowledgeNode> forwardActivation(ArrayList<String> facts) {
        ArrayList<KnowledgeNode> results = new ArrayList<>();
        ArrayList<String> newFacts       = new ArrayList<>();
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
            facts.addAll(newFacts);

        } while(!quiescence);

        //Extract all the nodes that fired & reset activation since we are iterating
        for(KnowledgeNode node: this.network) {
            if (node.activation >= node.threshold)
                results.add(node);
            node.activation = 0;
        }

        return results;
    }


    public ArrayList<Score> getScore_nodes() {
        return score_nodes;
    }

    public String toString() {
        return this.network.toString();
    }
}
