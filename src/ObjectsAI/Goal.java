package ObjectsAI;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;

public class Goal {
    private String name;
    private String correspondingScoreName;
    private String ruleFormula; //min or max
    private ArrayList<Score> allScores; //all the scores loaded from knn
    private Score correspondingScore;


    public Goal(String name, String ruleFormula, String correspondingScorename) {
        this.name = name;
        this.ruleFormula = ruleFormula;
        this.correspondingScoreName=correspondingScorename;
    }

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






    //getters---------------------------------------------------------------------------------------------------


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


    //setters---------------------------------------------------------------------------------------------------
    public void set_allScores(ArrayList<Score> allscores) throws FileNotFoundException {
        this.allScores=allscores;
        find_corresponding_score();
    }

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
        return sb.toString();
    }


}

