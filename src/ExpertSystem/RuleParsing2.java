package ExpertSystem;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.NoSuchElementException; // Import for specific exception handling
import java.util.Scanner;

public class RuleParsing2 {
    String filename;
    Scanner ptr;
    private int ruleCounterForFile = 0; // To track rules within a single file for logging

    public RuleParsing2(String filename) throws FileNotFoundException {
        this.filename = filename;
        System.out.println("DEBUG RuleParsing: Constructor called for file: '" + filename + "'");
        try {
            this.ptr = new Scanner(new FileReader(filename));
        } catch (FileNotFoundException e) {
            System.err.println("ERROR RuleParsing: File not found in constructor: '" + filename + "'");
            throw e; // Re-throw to be caught by KNParser
        }
    }

    // Constructor for string-based parsing (not used for RULE_FILE)
    public RuleParsing2(String sourceDescription, String line) throws FileNotFoundException {
        this.filename = sourceDescription; // Use a description
        this.ptr = new Scanner(line);
        System.out.println("DEBUG RuleParsing: Constructor called for string source: '" + sourceDescription + "'");
    }

    public ArrayList<Rule> getAllRules() {
        System.out.println("DEBUG RuleParsing: getAllRules() called for file: '" + this.filename + "'");
        ArrayList<Rule> rules = new ArrayList<>();
        this.ruleCounterForFile = 0; // Reset for each file
        Rule rule = getRule();
        while (rule != null) {
            rules.add(rule);
            rule = getRule(); // Attempt to get the next rule
        }
        System.out.println("DEBUG RuleParsing: Finished getAllRules() for file: '" + this.filename + "'. Found " + rules.size() + " rules.");
        return rules;
    }

    public Rule getRule() {
        String tokenStreamWord = "";
        int rulePart = -1; // -1: seeking RULE:, 0: seeking group, 1: seeking conditions, 2: seeking actions, 3: done

        String groupName = "NOGROUP_DEFAULT"; // Default if not found
        ArrayList<String> conditions = new ArrayList<String>();
        ArrayList<String> actions = new ArrayList<String>();
        ruleCounterForFile++;
        System.out.println("DEBUG RuleParsing: Attempting to get rule #" + ruleCounterForFile + " from file: '" + this.filename + "'");

        try {
            // Phase 1: Find "RULE:"
            boolean ruleDirectiveFound = false;
            while (ptr.hasNext()) {
                tokenStreamWord = ptr.next().toUpperCase();
                System.out.println("DEBUG RuleParsing: Read token (seeking RULE:): '" + tokenStreamWord + "' from '" + this.filename + "'");
                if (tokenStreamWord.equals("NOTE:")) {
                    System.out.println("DEBUG RuleParsing: Entering NOTE block in '" + this.filename + "'");
                    do {
                        if (!ptr.hasNext()) {
                            System.err.println("ERROR RuleParsing: Incomplete NOTE block (missing :ENDNOTE) in '" + this.filename + "'");
                            return null; // Malformed NOTE block
                        }
                        tokenStreamWord = ptr.next().toUpperCase();
                        System.out.println("DEBUG RuleParsing: Read token inside NOTE: '" + tokenStreamWord + "' from '" + this.filename + "'");
                    } while (!tokenStreamWord.equals(":ENDNOTE"));
                    System.out.println("DEBUG RuleParsing: Exiting NOTE block in '" + this.filename + "'");
                    continue; // Continue to look for RULE:
                }
                if (tokenStreamWord.equals("RULE:")) {
                    ruleDirectiveFound = true;
                    System.out.println("DEBUG RuleParsing: Found 'RULE:' directive in '" + this.filename + "'");
                    break;
                }
                // If it's not RULE: or NOTE:, and we are at the start of looking for a rule,
                // it's an unexpected token for the start of a rule definition.
                // However, this loop might also consume tokens between rules if there's extra stuff.
                // For now, this simple structure expects RULE: or NOTE: or EOF.
                 System.out.println("DEBUG RuleParsing: Token '" + tokenStreamWord + "' is not RULE: or NOTE:. Skipping. From '" + this.filename + "'");
            }

            if (!ruleDirectiveFound) {
                System.out.println("DEBUG RuleParsing: No more 'RULE:' directives found or EOF reached in '" + this.filename + "'.");
                return null; // Reached end of file without finding another "RULE:"
            }

            // Phase 2: Parse the Rule (tokenStreamWord is currently "RULE:")
            rulePart = 0; // Expecting group name next
            System.out.println("DEBUG RuleParsing: Parsing rule content from '" + this.filename + "'...");

            while (ptr.hasNext()) {
                tokenStreamWord = ptr.next().toUpperCase();
                System.out.println("DEBUG RuleParsing: Rule Part " + rulePart + ", Read token: '" + tokenStreamWord + "' from '" + this.filename + "'");

                if (rulePart == 0) { // Expecting group name
                    groupName = tokenStreamWord;
                    System.out.println("DEBUG RuleParsing: Parsed GroupName: '" + groupName + "' from '" + this.filename + "'");
                    rulePart = 1; // Now expecting conditions or "=>"
                } else if (rulePart == 1) { // Expecting conditions or "=>"
                    if (tokenStreamWord.equals("=>")) {
                        System.out.println("DEBUG RuleParsing: Found '=>', switching to actions. Conditions: " + conditions + " from '" + this.filename + "'");
                        rulePart = 2; // Now expecting actions or ":END"
                    } else {
                        conditions.add(tokenStreamWord);
                    }
                } else if (rulePart == 2) { // Expecting actions or ":END"
                    if (tokenStreamWord.equals(":END")) {
                        System.out.println("DEBUG RuleParsing: Found ':END'. Actions: " + actions + " from '" + this.filename + "'");
                        rulePart = 3; // Rule successfully parsed
                        break;        // Exit this inner while loop for the current rule
                    } else {
                        actions.add(tokenStreamWord);
                    }
                }
            } // End of inner while loop (parsing parts of a single rule)

            if (rulePart == 3) { // Successfully parsed a complete rule
                System.out.println("DEBUG RuleParsing: Successfully parsed rule '" + groupName + "' with " + conditions.size() + " conditions and " + actions.size() + " actions from file: '" + this.filename + "'.");
                return new Rule(groupName, conditions, actions);
            } else {
                // If loop finished due to !ptr.hasNext() but rule was not complete
                if (ruleDirectiveFound) { // We found "RULE:" but not a proper ":END"
                    System.err.println("ERROR RuleParsing: Incomplete rule definition for group: '" + groupName + "' in file '" + this.filename + "'. Missing '=>' or ':END' before EOF.");
                }
                return null; // No complete rule found or end of file reached prematurely
            }

        } catch (NoSuchElementException e) {
            // This means ptr.next() was called when there were no more tokens.
            // If ruleDirectiveFound is true but rulePart is not 3, it's an incomplete rule at EOF.
            if (rulePart != -1 && rulePart != 3 && rulePart !=0) { // rulePart was 0, 1 or 2 (0 means RULE: was found, but no groupname yet)
                 System.err.println("ERROR RuleParsing: Incomplete rule definition at end of file '" + this.filename + "' for potential group: '" + groupName + "'. Current rulePart: " + rulePart);
            } else if (rulePart == -1) {
                 System.out.println("DEBUG RuleParsing: Reached end of file '" + this.filename + "' while seeking 'RULE:'.");
            }
            return null; // End of input
        } catch (Exception e) { // Catch other general exceptions during parsing
            System.err.println("ERROR RuleParsing: General exception during parsing of file '" + this.filename + "'. Rule group: '" + groupName + "'. Message: " + e.getMessage());
            e.printStackTrace(); // Print stack trace for detailed error
            return null;
        }
    }
}