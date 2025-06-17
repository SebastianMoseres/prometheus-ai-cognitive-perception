package KnowledgeNetworks;

import ExpertSystem.Rule;
import ExpertSystem.RuleParsing2; // Assuming this is in the ExpertSystem package

import java.io.File;
import java.io.FileNotFoundException;
// import java.io.FileReader; // Not directly used here if RuleParsing handles it
import java.util.ArrayList;
// import java.util.Arrays; // Not used in this snippet
import java.util.NoSuchElementException;
import java.util.Scanner;

public class KNParser2 {
    String filename; // This is the path to knn.txt
    Scanner ptr; // Scanner for knn.txt
    private int knCounterForFile = 0; // To track KNs within knn.txt

    public KNParser2(String filename) throws FileNotFoundException {
        this.filename = filename;
        System.out.println("DEBUG KNParser: Constructor called for KN file: '" + filename + "'");
        try {
            ptr = new Scanner(new File(filename)); // Use File object for Scanner for robustness
        } catch (FileNotFoundException e) {
            System.err.println("ERROR KNParser: KN file not found in constructor: '" + filename + "'");
            throw e;
        }
    }

    // getAllKnowledgeNodes is not strictly needed if KNN.java calls getNode() in a loop
    public ArrayList<KnowledgeNode> getAllKnowledgeNodes() throws Exception { // Added throws Exception
        System.out.println("DEBUG KNParser: getAllKnowledgeNodes() called for KN file: '" + this.filename + "'");
        ArrayList<KnowledgeNode> nodes = new ArrayList<>();
        this.knCounterForFile = 0; // Reset for each call to getAll
        KnowledgeNode node = getNode();
        while (node != null) {
            nodes.add(node);
            // node.toString(); // This doesn't do anything useful here
            node = getNode();
        }
        System.out.println("DEBUG KNParser: Finished getAllKnowledgeNodes() for KN file: '" + this.filename + "'. Found " + nodes.size() + " KNs.");
        return nodes;
    }

    KnowledgeNode getNode() throws Exception { // Added throws Exception
        String tokenStreamWord = "";
        boolean knDirectiveFound = false;
        knCounterForFile++;
        System.out.println("\nDEBUG KNParser: Attempting to get KN #" + knCounterForFile + " from KN file: '" + this.filename + "'");

        String tag = "NOGROUP_DEFAULT_KN_TAG";
        int activation = 0, threshold = 0;
        ArrayList<String> knTagsList = new ArrayList<>(); // Renamed from 'tags' to avoid confusion
        ArrayList<Rule> rules = new ArrayList<>(); // Initialize for each node

        try {
            // Phase 1: Find "KN:"
            while (ptr.hasNext()) {
                tokenStreamWord = ptr.next().toUpperCase();
                System.out.println("DEBUG KNParser: Read token (seeking KN:): '" + tokenStreamWord + "'");
                if (tokenStreamWord.equals("NOTE:")) {
                    System.out.println("DEBUG KNParser: Entering NOTE block.");
                    do {
                        if (!ptr.hasNext()) throw new Exception("Incomplete NOTE block in " + this.filename + ": missing :ENDNOTE");
                        tokenStreamWord = ptr.next().toUpperCase();
                         System.out.println("DEBUG KNParser: Read token inside NOTE: '" + tokenStreamWord + "'");
                    } while (!tokenStreamWord.equals(":ENDNOTE"));
                    System.out.println("DEBUG KNParser: Exiting NOTE block.");
                    continue;
                }
                if (tokenStreamWord.equals("KN:")) {
                    knDirectiveFound = true;
                    System.out.println("DEBUG KNParser: Found 'KN:' directive.");
                    break;
                }
                System.out.println("DEBUG KNParser: Token '" + tokenStreamWord + "' is not KN: or NOTE:. Skipping.");
            }

            if (!knDirectiveFound) {
                System.out.println("DEBUG KNParser: No more 'KN:' directives found or EOF reached in '" + this.filename + "'.");
                return null;
            }

            // Phase 2: Parse the KN content until ":ENDKN"
            System.out.println("DEBUG KNParser: Parsing content for KN #" + knCounterForFile);
            while (ptr.hasNext()) {
                tokenStreamWord = ptr.next().toUpperCase(); // Get the directive like TAG:, RULE_FILE:, etc.
                System.out.println("DEBUG KNParser: Processing KN directive or content: '" + tokenStreamWord + "'");

                if (tokenStreamWord.equals(":ENDKN")) {
                    System.out.println("DEBUG KNParser: Found ':ENDKN' for KN with tag: '" + tag + "'.");
                    break; // Finished parsing this KN
                }

                switch (tokenStreamWord) {
                    case "TAG:" -> {
                        tag = ptr.next().toUpperCase();
                        System.out.println("DEBUG KNParser: Parsed KN TAG: '" + tag + "'");
                    }
                    case "ACT:" -> {
                        activation = ptr.nextInt();
                        System.out.println("DEBUG KNParser: Parsed KN ACT: " + activation);
                    }
                    case "THR:" -> {
                        threshold = ptr.nextInt();
                        System.out.println("DEBUG KNParser: Parsed KN THR: " + threshold);
                    }
                    case "TAGS:" -> {
                        System.out.println("DEBUG KNParser: Processing KN TAGS:");
                        String tempTag = ptr.next().toUpperCase();
                        while (!tempTag.equals(":END")) {
                            knTagsList.add(tempTag);
                            System.out.println("DEBUG KNParser: Added to KN's TAGS list: '" + tempTag + "'");
                            if (!ptr.hasNext()) throw new Exception("Incomplete TAGS block for KN " + tag + ", missing :END");
                            tempTag = ptr.next().toUpperCase();
                        }
                        System.out.println("DEBUG KNParser: Finished KN TAGS. List: " + knTagsList);
                    }
                    case "RULE:" -> { // In-line rule definition
                        // This requires careful handling to consume the whole rule line.
                        // Assuming ptr.nextLine() after "RULE:" gets the "RuleName Cond => Action" part
                        // and RuleParsing(String, String) handles it.
                        String ruleNameAndContent = ptr.nextLine().trim(); // Read rest of the line
                        System.out.println("DEBUG KNParser: Processing in-line RULE: '" + ruleNameAndContent + "'");
                        if (!ruleNameAndContent.toUpperCase().endsWith(":END")) {
                            throw new Exception("In-line RULE definition for KN " + tag + " is missing :END on the same line. Content: " + ruleNameAndContent);
                        }
                        // Remove the ":END" for the RuleParsing constructor that takes a line
                        String ruleContentForParser = ruleNameAndContent.substring(0, ruleNameAndContent.toUpperCase().lastIndexOf(":END")).trim();
                        
                        // Reconstruct the full "RULE: ..." string for the parser
                        String fullRuleString = "RULE: " + ruleContentForParser + " :END"; // RuleParsing expects "RULE:" at start
                        System.out.println("DEBUG KNParser: Reconstructed fullRuleString for in-line rule: '" + fullRuleString + "'");

                        RuleParsing2 rpInline = new RuleParsing2("inline-rule-for-" + tag, fullRuleString);
                        Rule arule = rpInline.getRule();
                        if (arule != null) {
                            rules.add(arule);
                            System.out.println("DEBUG KNParser: Added in-line rule: '" + arule + "'");
                        } else {
                             System.err.println("ERROR KNParser: Failed to parse in-line rule for KN " + tag + ": " + ruleNameAndContent);
                        }
                    }
                    case "RULE_FILE:" -> {
                        String ruleFileName = ptr.next(); // e.g., "KnowledgeNetworks/some_rules.txt"
                        System.out.println("DEBUG KNParser: Attempting to load rules from RULE_FILE: '" + ruleFileName + "' for KN TAG: '" + tag + "'");
                        try {
                            File ruleFileObj = new File(this.filename); // File object for knn.txt
                            String baseDir = ruleFileObj.getParent(); // Directory of knn.txt, e.g., "KnowledgeNetworks"
                            
                            String actualRuleFilePath;
                            if (baseDir != null && !ruleFileName.startsWith(baseDir) && !new File(ruleFileName).isAbsolute()) {
                                // If ruleFileName is relative and doesn't already include baseDir (e.g. just "rules.txt")
                                // actualRuleFilePath = baseDir + File.separator + ruleFileName; // This was my previous assumption
                                // Based on your KNParser, it takes 'ruleFileName' as is, relative to CWD
                                actualRuleFilePath = ruleFileName; // Use the path as given in knn.txt
                                System.out.println("DEBUG KNParser: Using RULE_FILE path as is (relative to CWD if not absolute): '" + actualRuleFilePath + "'");
                            } else {
                                // If ruleFileName is absolute or already seems to include the path from src
                                actualRuleFilePath = ruleFileName;
                                System.out.println("DEBUG KNParser: Using RULE_FILE path (likely absolute or pre-formatted): '" + actualRuleFilePath + "'");
                            }
                            
                            System.out.println("DEBUG KNParser: Effective path to rule file: '" + new File(actualRuleFilePath).getAbsolutePath() + "'");


                            RuleParsing2 rpFile = new RuleParsing2(actualRuleFilePath);
                            ArrayList<Rule> rulesFromFile = rpFile.getAllRules();
                            if (rulesFromFile != null) {
                                rules.addAll(rulesFromFile); // Add all rules from the file
                                System.out.println("DEBUG KNParser: Loaded " + rulesFromFile.size() + " rules from file: '" + ruleFileName + "' for KN TAG: '" + tag + "'. Total rules for this KN now: " + rules.size());
                            } else {
                                System.err.println("ERROR KNParser: rpFile.getAllRules() returned NULL for file: " + ruleFileName + " for KN TAG: '" + tag + "'");
                            }
                        } catch (FileNotFoundException e) {
                            System.err.println("ERROR KNParser: RULE_FILE '" + ruleFileName + "' not found for KN TAG: '" + tag + "'. " + e.getMessage());
                        } catch (Exception e) {
                            System.err.println("ERROR KNParser: Exception processing RULE_FILE '" + ruleFileName + "' for KN TAG: '" + tag + "'. " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                    default -> // This might be a token that is part of a multi-token TAG name if TAG: was not followed by a single token
                        // Or an unexpected directive.
                        System.err.println("WARNING KNParser: Unexpected token '" + tokenStreamWord + "' while parsing KN content for tag '" + tag + "'. Skipping.");
                } // End switch
            } // End while(ptr.hasNext()) for KN content

            // Check if loop exited because of EOF before :ENDKN
            if (!tokenStreamWord.equals(":ENDKN")) {
                System.err.println("ERROR KNParser: KN definition for tag '" + tag + "' did not end with :ENDKN. Last token: '" + tokenStreamWord + "'");
                return null; // Malformed KN
            }

        } catch (NoSuchElementException e) {
            if (knDirectiveFound) { // Found "KN:" but ran out of tokens before ":ENDKN"
                 System.err.println("ERROR KNParser: Incomplete KN definition (EOF reached) for current KN (last known tag attempt: '" + tag + "').");
            } else {
                 System.out.println("DEBUG KNParser: Reached end of KN file '" + this.filename + "' while seeking 'KN:'.");
            }
            return null; // End of input
        } catch (Exception e) {
            System.err.println("ERROR KNParser: General exception during parsing of KN file '" + this.filename + "'. Potential KN tag: '" + tag + "'. Message: " + e.getMessage());
            e.printStackTrace();
            return null;
        }

        System.out.println("DEBUG KNParser: Successfully created KN: TAG='" + tag + "', ACT=" + activation + ", THR=" + threshold + ", TAGS=" + knTagsList.size() + ", Rules=" + rules.size());
        return new KnowledgeNode(tag, activation, threshold, knTagsList, rules);
    }
}