package ObjectsAI;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;

public class Goalold {
    private String name;
    private String correspondingScoreName;
    private String ruleFormula; //min or max
    private ArrayList<Score> allScores; //all the scores loaded from knn
    private Scoreold correspondingScore;
    private int State; //0 for open, 1 for interrupted
    private ArrayList<String> cmds; //list of commands that work at a given iteration to score
    private ArrayList<String> best_cmds; //list of the best commands that work at a given iteration
    private int treshhold;

    public Goalold(String name, String ruleFormula, String correspondingScorename) {
        this.name = name;
        this.ruleFormula = ruleFormula;
        this.correspondingScoreName=correspondingScorename;
        this.State=-1;
    }
/*
    //finds the scoring function associated to the goal by checking that their string names are equal
    public Score find_corresponding_score() throws FileNotFoundException {
        for (Score score: this.allScores){
            if (score.check(this.correspondingScoreName)){
                this.correspondingScore = score;
                break;
            }
        }
        return this.correspondingScore;
    }


    //given a list of commands, a room number and a location, it scores the commands. some will be added to best_cmds
    //field if they absolutely need to get executed, or to cmds if they dont cause an error and would be okay to execute
    //it then returns the corresponding scores in the same index order as the cmds so that the cmds and score lists can
    //directly get mapped by using the same index
    public ArrayList<Double> goal_scoring(ArrayList<String> commands, int xCoord, int yCoord, char location) throws IOException {
        this.cmds= new ArrayList<>();
        this.best_cmds= new ArrayList<>();
        ArrayList<Double> scores= new ArrayList<>();
        ArrayList<Double> best_scores= new ArrayList<>();

        if (this.correspondingScore != null) {
            for (String command:commands){
                Double current_score = this.correspondingScore.compute(commands,command,xCoord, yCoord,location);
                if (current_score!=9999){ //9999 is when it causes an error, so reject it.
                    //0.001: means it needs to get executed right now (ex: charging, plugging,unplugging,delivering)
                    if (current_score==0.0001){
                        best_scores.add(current_score);
                        this.best_cmds.add(command);
                    } else {
                        scores.add(current_score);
                        cmds.add(command);

                    }
                }
            }
        }

        //if best_scores is empty, (and therefore best commands to) there is nothing we absolutely need to execute
        //so return the normal list. else, return the best list since these goals and scores need to happen, regardless
        //of whats in the scores and cmds list.
        if (best_scores.isEmpty()){
            return scores;
        } else {
            return best_scores;
        }
    }


    //getters---------------------------------------------------------------------------------------------------

    //if best_scores is empty, (and therefore best commands to) there is nothing we absolutely need to execute
    //so return the normal list. else, return the best list since these goals and scores need to happen, regardless
    //of whats in the scores and cmds list.
    public ArrayList<String> commands_scored(){
        if (this.best_cmds.isEmpty()){
            return this.cmds;
        } else {
            return this.best_cmds;
        }
    }
    public Score getcorrespondingScore(){
        return this.correspondingScore;
    }
    public String getCorrespondingScoreName(){
        return this.correspondingScoreName;
    }
    public String getRuleFormula(){
        return this.ruleFormula;
    }
    public String getname(){
        return this.name;
    }

    public int get_state(){
        return this.State;
    }

    //setters---------------------------------------------------------------------------------------------------
    public void set_allScores(ArrayList<Score> allscores) throws FileNotFoundException {
        this.allScores=allscores;
        find_corresponding_score();
    }

    /*
    public void set_map(oldMap map){
        for (Score score: this.allScores){
            score.set_map(map);
        }
    }
    



    public void set_state(int state){
        this.State=state;
    }

     */
    public void print() {
        System.out.println("Goal Name: " + this.name);
        System.out.println("Rule Formula: " + this.ruleFormula);
        System.out.println("Corresponding Score Name: " + this.correspondingScoreName);

    }
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Goal Name: ").append(name).append("\n");
        sb.append("Rule Formula: ").append(ruleFormula).append("\n");
        sb.append("Corresponding Score Name: ").append(correspondingScoreName).append("\n");
        sb.append("Threshold: ").append(treshhold).append("\n");
        return sb.toString();
    }


}

