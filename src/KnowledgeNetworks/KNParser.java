package KnowledgeNetworks;

// This will process the text file knn.txt creating the ArrayList of knowledge nodes.

import ExpertSystem.Rule;
import ExpertSystem.RuleParsing;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Scanner;

public class KNParser {
    String filename;
    Scanner ptr;

    KNParser(String filename) throws FileNotFoundException {
        this.filename = filename;
        ptr = new Scanner(new FileReader(filename));
    }

    ArrayList<KnowledgeNode> getAllKnowledgeNodes() {
        ArrayList<KnowledgeNode> nodes = new ArrayList<>();
        KnowledgeNode node;

        node = getNode();
        while (node != null) {
            nodes.add(node);
            node = getNode();
        }

        return nodes;
    }

    KnowledgeNode getNode() {
        String word = "START";

        String tag="Not Assigned", temp;
        int activation=0, threshold=0;
        Rule arule;
        ArrayList<String> tags = new ArrayList<>();
        ArrayList<Rule> rules = new ArrayList<>();

        try {

            if (!ptr.hasNext()) {
                return null;
            }

            while (!word.equals("KN:")) {

                if (word.equals("START")) {
                    word = ptr.next().toUpperCase();

                } else if (word.equals("NOTE:")) {
                    do {
                        word = ptr.next().toUpperCase();
                    } while(!word.equals(":ENDNOTE"));
                    word = ptr.next().toUpperCase();
                }
            }

            while(!word.equals(":ENDKN")) {
                switch (word) {
                    case "TAG:" -> tag = ptr.next().toUpperCase();
                    case "ACT:" -> activation = ptr.nextInt();
                    case "THR:" -> threshold = ptr.nextInt();
                    case "TAGS:" -> {
                        temp = ptr.next().toUpperCase();
                        while (!temp.equals(":END")) {
                            tags.add(temp);
                            temp = ptr.next().toUpperCase();
                        }
                    }
                    case "RULE:" -> {
                        temp = word + " " + ptr.nextLine(); // temp contains an entire rule (as string)

                        RuleParsing rp = new RuleParsing("string-source", temp);
                        arule = rp.getRule();
                        rules.add(arule);
                    }
                    case "RULE_FILE:" -> {
                        String fileName = ptr.next();
                        try {
                            Scanner fileScanner = new Scanner(new File(fileName));
                            while (fileScanner.hasNextLine()) {
                                String line = fileScanner.nextLine().trim();
                                if (!line.isEmpty() && !line.startsWith("//")) { // Skip empty lines and comments
                                    RuleParsing rp = new RuleParsing("string-source", "RULE: " + line);
                                    Rule rule = rp.getRule();
                                    rules.add(rule);
                                }
                            }
                            fileScanner.close();
                        } catch (FileNotFoundException e) {
                            System.out.println("File not found: " + fileName);
                        }
                    }
                }

                word = ptr.next().toUpperCase();
            }
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return null;
        }

        return new KnowledgeNode(tag, activation, threshold, tags, rules);
    }
}

