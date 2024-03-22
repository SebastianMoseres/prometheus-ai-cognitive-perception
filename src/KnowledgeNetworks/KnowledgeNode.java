package KnowledgeNetworks;

import ExpertSystem.Rule;

import java.util.ArrayList;

public class KnowledgeNode {
    String tag;
    int activation;
    int threshold;
    ArrayList<String> tags;
    ArrayList<Rule> rules;

    KnowledgeNode(String tag, int threshold, ArrayList<String> tags, ArrayList<Rule> rules) {
        createNode(tag, 0, threshold, tags, rules);
    }

    KnowledgeNode(String tag, int activation, int threshold, ArrayList<String> tags, ArrayList<Rule> rules) {
        createNode(tag, activation, threshold, tags, rules);
    }

    void createNode(String tag, int activation, int threshold, ArrayList<String> tags, ArrayList<Rule> rules) {
        this.tag        = tag;
        this.activation = activation;
        this.threshold  = threshold;
        this.tags       = tags;
        this.rules      = rules;
    }
}
