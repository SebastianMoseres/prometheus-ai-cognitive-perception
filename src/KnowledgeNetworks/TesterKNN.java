package KnowledgeNetworks;

import java.util.ArrayList;

public class TesterKNN {
    public static void main(String[] args) {
        try {
            KNParser knParser = new KNParser("src/KnowledgeNetworks/knn_new.txt");
            ArrayList<KnowledgeNode> nodes = new ArrayList<>();
            KNN knn;

            nodes = knParser.getAllKnowledgeNodes();
            knn = new KNN(nodes);

            System.out.println(knn);

        } catch(Exception e) {
            System.out.println("KNN Tester error: "+e.getMessage());
        }
    }
}
