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
    
    // public Rule getRule() {
    //     String word = "START";
    //     int rulePart = -1; // -1 indicates not a rule

    //     String groupName = "NOGROUP";
    //     ArrayList<String> conditions = new ArrayList<String>();
    //     ArrayList<String> actions    = new ArrayList<String>();

    //     try {
    //         while (!word.equals("RULE:")) {

    //             if (word.equals("START")) {
    //                 word = ptr.next().toUpperCase();
    //                 continue;

    //             } else if (word.equals("NOTE:")) {
    //                 do {
    //                     word = ptr.next().toUpperCase();
    //                 } while(!word.equals(":ENDNOTE"));
    //                 word = ptr.next().toUpperCase();
    //                 continue;
    //             } else {
    //                 throw new Exception("Unexpected rule base token: "+word);
    //             }
    //         }

    //         rulePart = 0;
    //         // word = ptr.next().toUpperCase();

    //         while(!word.equals(":END")) {
    //             switch(rulePart) {
    //                 case 0: // expecting group name
    //                     groupName = ptr.next().toUpperCase();
    //                     rulePart = 1;
    //                     break;
    //                 case 1: // expecting conditions until =>
    //                     word = ptr.next().toUpperCase();
    //                     while(!word.equals("=>")) {
    //                         conditions.add(word);
    //                         word = ptr.next().toUpperCase();
    //                     }
    //                     rulePart = 2;
    //                     break;
    //                 case 2: // expecting actions until :END
    //                     word = ptr.next().toUpperCase();
    //                     while(!word.equals(":END")) {
    //                         actions.add(word);
    //                         word = ptr.next().toUpperCase();
    //                     }
    //                     rulePart = -1;
    //                     break;
    //             }
    //         }
    //     } catch (Exception e) {
    //         System.out.println(e.getMessage());
    //         return null;
    //     }

    //     return new Rule(groupName, conditions, actions);
    // }

    public Rule getRule() {
        String word = "START";
        int rulePart = -1; // -1 indicates not a rule
    
        String groupName = "NOGROUP";
        ArrayList<String> conditions = new ArrayList<String>();
        ArrayList<String> actions    = new ArrayList<String>();
    
        try {
            // Loop to find "RULE:"
            while (!word.equals("RULE:")) { // (A)
                if (word.equals("START")) {
                    word = ptr.next().toUpperCase(); // Reads the first token from the file/line
                    continue;
                } else if (word.equals("NOTE:")) { // Handles NOTE blocks
                    do {
                        word = ptr.next().toUpperCase();
                    } while(!word.equals(":ENDNOTE"));
                    word = ptr.next().toUpperCase(); // Consumes token after :ENDNOTE
                    continue;
                } else {
                    // If 'word' is not "START", "NOTE:", or "RULE:", it throws an exception
                    throw new Exception("Unexpected rule base token: "+word); // (B)
                }
            }
            // At this point, 'word' IS "RULE:"
    
            rulePart = 0;
            // word = ptr.next().toUpperCase(); // This line was commented out, which is important
    
            // Loop until ":END"
            while(!word.equals(":END")) { // (C)
                switch(rulePart) {
                    case 0: // expecting group name
                        groupName = ptr.next().toUpperCase(); // (D) Reads the token AFTER "RULE:" as groupName
                        rulePart = 1;
                        break;
                    case 1: // expecting conditions until =>
                        word = ptr.next().toUpperCase(); // (E) Reads the first condition token
                        while(!word.equals("=>")) {    // (F) Loop for conditions
                            conditions.add(word);
                            word = ptr.next().toUpperCase(); // Reads next condition or "=>"
                        }
                        // At this point, 'word' IS "=>"
                        rulePart = 2;
                        break;
                    case 2: // expecting actions until :END
                        word = ptr.next().toUpperCase(); // (G) Reads the first action token
                        while(!word.equals(":END")) {   // (H) Loop for actions
                            actions.add(word);
                            word = ptr.next().toUpperCase(); // Reads next action or ":END"
                        }
                        // At this point, 'word' IS ":END"
                        rulePart = -1; // Signal completion for this rule
                        break;
                }
                // This 'if' is crucial for breaking the outer while loop once :END is processed
                if (rulePart == -1 && word.equals(":END")) { // If actions are done and we just read :END
                    break; 
                }
            }
        } catch (Exception e) {
            System.out.println(e.getMessage()); // This prints "Unexpected rule base token: //"
            return null; // If any error, rule is null
        }
    
        // If we never found "RULE:", groupName might still be "NOGROUP" or rulePart might not be -1 properly.
        // However, if an exception occurred (like for "//"), it returns null.
        // If it successfully parses a rule and reaches :END, it returns a new Rule.
        // If ptr.hasNext() is false inside the loops, it will throw a NoSuchElementException, caught by catch(Exception e).
    
        // Add a check: if groupName is still "NOGROUP" after trying to parse, it means "RULE:" was found but nothing else, or loop structure issue.
        // But more likely, if "RULE:" is not found, the first while loop (A) never exits gracefully and
        // if ptr runs out of tokens, it will throw NoSuchElementException.
        // If ptr.hasNext() is false at the start:
        if (word.equals("START") && !ptr.hasNext()) return null; // No tokens at all
    
        // If "RULE:" was found and parsing completed (rulePart became -1 and word became ":END")
        if (rulePart == -1) { // Check if a rule was actually processed
            return new Rule(groupName, conditions, actions);
        } else {
            // This case might happen if the file ends prematurely or rule syntax is incomplete
            // Or if the initial "RULE:" was never found and the loop exited some other way (e.g. end of file)
            // System.out.println("Rule parsing did not complete successfully for a potential rule block.");
            return null;
        }
    }

}
