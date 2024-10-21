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
        load_network_scores_goals();
        setMapField();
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
          KNParser kp = new KNParser(this.knn_Filename);
          node = kp.getNode();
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
              this.network.add(node); // changed this.nodes from the original file to be this.network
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

                    switch(shape){
                        case "rect":
                            int x = Integer.parseInt(parts[2]);
                            int y = Integer.parseInt(parts[3]);
                            int xWidth = Integer.parseInt(parts[4]);
                            int yWidth = Integer.parseInt(parts[5]);

                            for (int i = x; i < x + xWidth; i++){
                                for (int j = y; j < y + yWidth; j++){
                                    matrixMap[i][j] = 'X'; //set to wall
                                }
                            }
                            break;
                        case "nursing_station":
                            x = Integer.parseInt(parts[2]);
                            y = Integer.parseInt(parts[3]);
                                    matrixMap[x][y] = 'N';


                            break;
                        case "charging_station":
                            x = Integer.parseInt(parts[2]);
                            y = Integer.parseInt(parts[3]);
                                    matrixMap[x][y] = 'C';

                            break;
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
