package ExpertSystem;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Scanner;

// Joseph Vybihal (c) 2022
//
// This is the class that parses the knowledge-base file converting the database syntax into the Rules of the
// production system (defined in the Productions class).

public class RuleParsing {
    String filename;
    Scanner ptr;


    public RuleParsing(String filename) throws FileNotFoundException {
        this.filename = filename;
        this.ptr = new Scanner(new FileReader(filename));
    }

    public RuleParsing(String filename, String line) throws FileNotFoundException {
        this.filename = filename;
        this.ptr      = new Scanner(line);
    }

    public ArrayList<Rule> getAllRules() {
        ArrayList<Rule> rules = new ArrayList<>();
        Rule rule = getRule();
        while (rule != null) {
            rules.add(rule);
            rule = getRule();
        }
        return rules;
    }
    public Rule getRule() {
        String word = "START";
        int rulePart = -1; // -1 indicates not a rule

        String groupName = "NOGROUP";
        ArrayList<String> conditions = new ArrayList<String>();
        ArrayList<String> actions    = new ArrayList<String>();

        try {
            while (!word.equals("RULE:")) {

                if (word.equals("START")) {
                    word = ptr.next().toUpperCase();
                    continue;

                } else if (word.equals("NOTE:")) {
                    do {
                        word = ptr.next().toUpperCase();
                    } while(!word.equals(":ENDNOTE"));
                    word = ptr.next().toUpperCase();
                    continue;
                } else {
                    throw new Exception("Unexpected rule base token: "+word);
                }
            }

            rulePart = 0;
            // word = ptr.next().toUpperCase();

            while(!word.equals(":END")) {
                switch(rulePart) {
                    case 0: // expecting group name
                        groupName = ptr.next().toUpperCase();
                        rulePart = 1;
                        break;
                    case 1: // expecting conditions until =>
                        word = ptr.next().toUpperCase();
                        while(!word.equals("=>")) {
                            conditions.add(word);
                            word = ptr.next().toUpperCase();
                        }
                        rulePart = 2;
                        break;
                    case 2: // expecting actions until :END
                        word = ptr.next().toUpperCase();
                        while(!word.equals(":END")) {
                            actions.add(word);
                            word = ptr.next().toUpperCase();
                        }
                        rulePart = -1;
                        break;
                }
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }

        return new Rule(groupName, conditions, actions);
    }
}
