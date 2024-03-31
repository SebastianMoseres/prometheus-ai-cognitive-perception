package KnowledgeNetworks;

import BasicAI.AIProcedure;
import BasicAI.AITuple;
import ExpertSystem.Rule;

import java.util.ArrayList;

public class KNN {
    ArrayList<KnowledgeNode> network;
    ArrayList<KnowledgeNode> fired;
    ArrayList<String> facts;

    KNN (ArrayList<KnowledgeNode> network) {
        this.network = network;
        this.fired   = new ArrayList<>();
        this.facts   = new ArrayList<>();
    }

    public ArrayList<Rule> think(int depth, ArrayList<AITuple> inputData) throws Exception {
        ArrayList<Rule> result = new ArrayList<>();
        if (!this.facts.isEmpty()) this.facts.clear();

        // Step 1: Extract facts from inputData
        for (AITuple aiT: inputData) {
            switch(aiT.type) {
                case 'x':
                    this.facts.add(aiT.tag);
                    break;
                case 's':
                    // TODO: - future: add the values
                case 'i':
                case 'f':
                default:
                    throw new Exception("KNN.think() Step 1 error AITuple type not implemented. Type="+aiT.type);
            }
        }

        // Step 2: Forward Spread of Activation
        this.fired = forwardActivation(this.facts);

        // Step 3: Extract and return rules
        for(KnowledgeNode node:this.fired) {
            if (node.rules != null) result.addAll(node.rules);
        }

        return result;
    }

    ArrayList<KnowledgeNode> forwardActivation(ArrayList<String> facts) {
        ArrayList<KnowledgeNode> results = new ArrayList<>();
        ArrayList<String> newFacts       = new ArrayList<>();
        ArrayList<String> oldFacts       = new ArrayList<>();
        Boolean quiescence;

        do {
            quiescence = true;

            for (KnowledgeNode node : this.network) {
                for (String fact : facts) {
                    if (node.activation < node.threshold && node.tag.equals(fact)) {
                        quiescence = false;
                        node.activation++;
                        if (node.activation >= node.threshold)
                            newFacts.addAll(node.tags);
                    }
                }
            }

            // Prepare for next iteration
            oldFacts.addAll(facts);
            if (!facts.isEmpty()) facts.clear();
            facts.addAll(newFacts);
            if (!newFacts.isEmpty()) newFacts.clear();

        } while(!quiescence);

        // Extract all the nodes that fired & reset activation since we are iterating
        for(KnowledgeNode node: this.network) {
            if (node.activation >= node.threshold)
                results.add(node);

            node.activation = 0;
        }

        return results;
    }

    public String toString() {
        return this.network.toString();
    }
}
