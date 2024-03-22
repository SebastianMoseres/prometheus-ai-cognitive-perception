package KnowledgeNetworks;

// This will process the text file knn.txt creating the ArrayList of knowledge nodes.

import ExpertSystem.Rule;
import ExpertSystem.RuleParsing;

import java.io.FileNotFoundException;
import java.io.FileReader;
import java.lang.reflect.Array;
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
        ArrayList<String> tags = new ArrayList<String>();
        ArrayList<Rule> rules = new ArrayList<>();

        try {

            while (!word.equals("KN:")) {

                if (word.equals("START")) {
                    word = ptr.next().toUpperCase();
                    continue;

                } else if (word.equals("NOTE:")) {
                    do {
                        word = ptr.next().toUpperCase();
                    } while(!word.equals(":ENDNOTE"));
                    word = ptr.next().toUpperCase();
                    continue;
                }
            }

            while(!word.equals(":ENDKN")) {
                if (word.equals("TAG:")) {
                    tag = ptr.next().toUpperCase();
                } else if (word.equals("ACT:")) {
                    activation = ptr.nextInt();
                } else if (word.equals("THR:")) {
                    threshold = ptr.nextInt();
                } else if (word.equals("TAGS:")) {
                    temp = ptr.next().toUpperCase();
                    while(!temp.equals(":END")) {
                        tags.add(temp);
                        temp = ptr.next().toUpperCase();
                    }
                } else if (word.equals("RULE:")) {
                    temp = word+" "+ptr.nextLine(); // temp contains an entire rule (as string)
                    RuleParsing rp = new RuleParsing("string-source", temp);
                    arule = rp.getRule();
                    rules.add(arule);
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

