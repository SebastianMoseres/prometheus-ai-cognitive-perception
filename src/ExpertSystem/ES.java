package ExpertSystem;

import BasicAI.AITuple;
import BasicAI.AIProcedure;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

// Joseph Vybihal (c) 2022
//
// This class stores all the knowledge-base rules and implements both the think() method and the loadRules() method from the
// knowledge-base file.

public class ES implements AIProcedure {
    private String ruleBaseFilename;
    private boolean validRuleBase;
    private ArrayList<Rule> ruleBase;
    private ArrayList<Clause> facts;
    private ArrayList<Clause> newFacts;
    private ArrayList<Clause> markedFacts; // facts with hashtag


    public ES(String knowledgeBaseFilename) {
        this.ruleBase    = new ArrayList<Rule>();
        this.facts       = new ArrayList<Clause>();
        this.newFacts    = new ArrayList<Clause>();
        this.markedFacts = new ArrayList<Clause>();

        this.validRuleBase    = false;
        this.ruleBaseFilename = knowledgeBaseFilename;

        try {
            RuleParsing rp = new RuleParsing(this.ruleBaseFilename);
            this.ruleBase = rp.getAllRules();
        } catch(Exception e) {
            System.out.println("Unable to load ES rule base.\n"+e.getMessage());
        }
    }

    public ES(ArrayList<Rule> rules) {
        this.facts       = new ArrayList<Clause>();
        this.newFacts    = new ArrayList<Clause>();
        this.markedFacts = new ArrayList<Clause>();

        this.validRuleBase    = false;
        this.ruleBase         = rules;
    }
    public void addFact(Clause aFact) {
        this.facts.add(aFact);
    }

    public ArrayList<Clause> getFacts() {return this.facts;}

    public ArrayList<Clause> getMarkedFacts() {return this.markedFacts;}

    // ========================================================================
    // ======================= think() Methods ================================
    // ========================================================================

    public ArrayList<String> parseAITuple(ArrayList<AITuple> tuples) {
        ArrayList<String> result = new ArrayList<>();

        for(AITuple item : tuples) {
            switch(item.type) {
                case 'x':
                    result.add(item.tag);
                    break;
                case 's':
                    result.add(item.tag+"("+item.sValue+")");
                    break;
                case 'i':
                    result.add(item.tag+"("+item.iValue+")");
                    break;
                case 'f':
                    result.add(item.tag+"("+item.fValue+")");
                    break;
            }
        }

        return result;
    }

    // This think() method assumes a persistent rule base preloaded by constructor.
    // It only takes in new input facts as arguments and applies that to the
    // existing rule base. To determine the resultant action.
    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData) throws Exception {
        ArrayList<AITuple> tuples = new ArrayList<>();
        ArrayList<String> inputs = new ArrayList<>();
        ArrayList<String> results = new ArrayList<>();

        this.markedFacts.clear();
        this.facts.clear();
        this.newFacts.clear();

        inputs = this.parseAITuple(inputData);

        // ********* Debugging output **********
        //System.out.println("INPUTS:\n"+inputs.toString());
        //System.out.println("FACTS:\n"+this.facts);
        //System.out.println("RULES:\n"+this.ruleBase.toString());

        results = think(inputs, null); // rule base already loaded

        if (results != null ) {
            for(String s : results) {
                tuples.add(new AITuple("Command",s));
            }
        }

        return tuples;
    }

    // This think() method takes as arguments new facts and a new rule base. The new
    // rule base overwrites any existing rule base.
    public ArrayList<String> think(ArrayList<String> inputFacts, ArrayList<Rule> productions) throws Exception {
        this.facts.clear();
        this.newFacts.clear();

        for (String fact: inputFacts){
            Clause sensed = new Clause(fact);
            facts.add(sensed);
        }
        //System.out.println("DEBUG ES: Current facts for matching: " + this.facts); // Print all facts ES is working with

        // Debugging purposes
        //System.out.println("FACTS:\n"+facts.toString());

        if (productions != null) {
            this.ruleBase.clear();
            for (Rule rule : productions) {
                this.ruleBase.add(rule);
            }
           // System.out.println("DEBUG ES: Loaded " + this.ruleBase.size() + " rules from KNN.");

        } else {
            for (Rule rule : this.ruleBase) {
                rule.fired = false;
            }
        }

        this.validRuleBase = true;

        boolean quiescence = false;
        boolean fired = false;
        String temp;
        boolean tempFound = false;

        if (!this.validRuleBase || this.facts.isEmpty() || this.ruleBase.isEmpty()) return null;

        // cascading processing
        while (!quiescence) {
            fired = false;
            // Iterate through all the rules to see if they can be fired
           // System.out.println("DEBUG ES: --- Start of ES Reasoning Cycle ---");

            for(Rule R: this.ruleBase) {

                R.clearVars();
                // System.out.println("DEBUG ES: Evaluating Rule: " + R); // Assuming Rule has a getName() or use R.toString()
                // System.out.println(R);
                // Step 1: Test the rule's condition for a match
                //System.out.println(facts);
                if (R.match(facts)) {
                    //System.out.println("DEBUG ES: **** RULE FIRED: " + R + " ****");

                    //System.out.println(R);
                    // Step 2: If there is a match then fire the actions
                    // (since we have variables first apply the values)
                    // (and then fire)
                    for(Clause A: R.getProcessedActions()) {
                        //System.out.println("clause is:" + A);
                        if (A.getPredicate().charAt(0) == '$') {
                            // TODO: Future - Add functions for ACTION part of rule, like $ASSERT
                        } else {
                            this.newFacts.add(A);
                        }
                    }

                    // Step 3: record that at least one rule fired
                    fired = true;
                }
            }

            // Step 4: Check if we have quiescence
            if (!fired) {quiescence = true;}

            // Step 5: Append the new facts to facts
            this.facts.addAll(this.newFacts);
            //System.out.println(this.newFacts);
            //System.out.println(this.facts);
            newFacts.clear();
        }


        // Step 6: Extract marked (#) facts as our result
        this.markedFacts.clear();
        for (Clause fact : this.facts) {
            if (fact.getPredicate().charAt(0)=='#') {
                this.markedFacts.add(fact);
            }
        }
        //System.out.println("the marked facts are:" + this.markedFacts);

        ArrayList<String> commands = new ArrayList<>();
        for (Clause fact: this.markedFacts){
            commands.add(fact.toString());
        }

        // Ensure recommendations only contain unique elements
        Set<String> uniqueRecommendations = new HashSet<>(commands);
        commands.clear();
        commands.addAll(uniqueRecommendations);

        // resetting the rules
        for (Rule r: this.ruleBase) {
            r.fired = false;
        }
        // System.out.println("DEBUG ES: Final markedFacts (recommendations): " + this.markedFacts);
        return commands;
    }

    public ArrayList<Rule> getRuleBase(){
        return this.ruleBase;
    }
    public String toString() {
        return "\nRules:\n"+this.ruleBase.toString()+"\nFacts:\n"+this.facts.toString()+"\nMarked:\n"+this.markedFacts.toString();
    }
}
