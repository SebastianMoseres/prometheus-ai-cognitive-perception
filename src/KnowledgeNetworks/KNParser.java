package KnowledgeNetworks;

// This will process the text file knn.txt creating the ArrayList of knowledge nodes.

import ExpertSystem.Rule;
import ExpertSystem.RuleParsing;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;

public class KNParser {
    String filename;
    Scanner ptr;

    public KNParser(String filename) throws FileNotFoundException {
        this.filename = filename;
        ptr = new Scanner(new FileReader(filename));
    }

    public ArrayList<KnowledgeNode> getAllKnowledgeNodes() {
        ArrayList<KnowledgeNode> nodes = new ArrayList<>();
        KnowledgeNode node;

        node = getNode();
        while (node != null) {
            nodes.add(node);
            node.toString();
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
                        if (arule != null) rules.add(arule);
                    }
                    case "RULE_FILE:" -> {
                        String fileName = ptr.next();

                        try {
                            RuleParsing rp = new RuleParsing(fileName);
                            rules = rp.getAllRules();
                            /*
                            Scanner fileScanner = new Scanner(new File(fileName));

                            //case for initial map
                            if (fileScanner.toString().startsWith("#InitialMap")){
                                char[][] map = new char[400][400];
                                for (int i = 0; i < map.length; i++){
                                    Arrays.fill(map[i], '-');
                                }
                                while (fileScanner.hasNextLine()){
                                    String line = fileScanner.nextLine().trim();
                                    if (line.startsWith("# ")){
                                        continue;
                                    }
                                    else if (line.startsWith("object=")){
                                        String objectInfo = line.substring("object=".length()).trim();
                                        String[] parts = objectInfo.split(" ");
                                        String shape = parts[0];
                                        int x = Integer.parseInt(parts[1]);
                                        int y = Integer.parseInt(parts[2]);
                                        int width = Integer.parseInt(parts[3]);
                                        int height = Integer.parseInt(parts[4]);
                                        for (int i = x; i < x + width; i++){
                                            for (int j = y; j < y + height; j++){
                                                map[i][j] = 'X';
                                            }
                                        }
                                    }
                                    else if (line.startsWith("room=")) {
                                        String objectInfo = line.substring("room=".length()).trim();
                                        String[] parts = objectInfo.split(" ");
                                        String shape = parts[0];
                                        int x = Integer.parseInt(parts[1]);
                                        int y = Integer.parseInt(parts[2]);
                                        int xEnd = Integer.parseInt(parts[3]);
                                        int yEnd = Integer.parseInt(parts[4]);
                                        if (shape.equals("nursing_station")){
                                            for (int i = x; i < xEnd + x; i++){
                                                for (int j = y; j < yEnd + y; j++){
                                                    map[i][j] = 'N';
                                                }
                                            }
                                        }
                                        else if (shape.equals("charging_station")){
                                            for (int i = x; i < xEnd + x; i++){
                                                for (int j = y; j < yEnd + y; j++){
                                                    map[i][j] = 'C';
                                                }
                                            }
                                        } else if (shape.startsWith("room")){
                                            for (int i = x; i < xEnd + x; i++){
                                                for (int j = y; j < yEnd + y; j++){
                                                    map[i][j] = shape.charAt(4);
                                                }
                                            }
                                        }
                                    }
                                }
                                //turn the matrix into comma-separated string
                                StringBuilder stringMap = new StringBuilder();
                                for (int i = 0; i < map.length; i++){
                                    for (int j = 0; j < map[i].length; j++){
                                        stringMap.append(map[i][j]);
                                    }
                                }
                                String knn_map = stringMap.toString();
                                ArrayList<String> cond = new ArrayList<>();
                                ArrayList<String> act = new ArrayList<>();
                                cond.add("NULL");
                                act.add(knn_map);
                                Rule rule = new Rule("Map", cond, act);
                                rules.add(rule);
                            } else {
                                fileScanner.close();
                                RuleParsing rp = new RuleParsing(fileName);
                                rules = rp.getAllRules();
                            }

                            //case for other rule file
                            while (fileScanner.hasNextLine()) {
                                String line = fileScanner.nextLine().trim();
                                if (!line.isEmpty() && !line.startsWith("//")) { // Skip empty lines and comments
                                    RuleParsing rp = new RuleParsing("string-source", "RULE: " + line);
                                    Rule rule = rp.getRule();
                                    if (rule != null) rules.add(rule);
                                }
                            }

                             */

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

