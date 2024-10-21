package ExpertSystem;

import java.util.ArrayList;

// Joseph Vybihal (c) 2022
//
// Each rule is made out of a set of clauses both in the condition and actions parts.

public class Clause {
    private String predicate;
    private ArrayList<String> terms;

    public Clause(String token) throws Exception {
        this.predicate = "";
        this.terms     = new ArrayList<String>();

        parse(token);
    }

    Clause(String predicate, ArrayList<String> terms) {
        this.predicate = predicate;
        this.terms     = new ArrayList<String>();

        this.terms.addAll(terms);
    }

    private void parse(String token) throws Exception {
        String term="", value="";
        char c;
        int state = 0; //0=pred, 1=term, 2=done

        for(int i=0; i<token.length() && state!=2; i++) {
            c = token.charAt(i);
            if (state==0 && c != '(') this.predicate += c;
            if (state==0 && c == '(') {state = 1; continue; }
            if (state==1 && c != ',' && c != ')') term += c;
            if (state==1 && c ==')' && i<(token.length()-1)) term +=c; //to allow later parsing of nested clauses
            if (state==1 && (c == ',' || c == ')') ) {
                if (c==',') state = 1; else state = 2;

                if (term.isEmpty()) throw new Exception("Rule Clause Term has no value for token: "+token);

                this.terms.add(term);

                term="";
            }
        }
    }

    public void setPredicate(String s) {this.predicate = s;}
    public String getPredicate() { return this.predicate; }
    public ArrayList<String> getTerms() { return this.terms; }
    public boolean isVariable(int index) {
        if (this.terms.get(index).charAt(0) == '<') return true;
        return false;
    }

    // Returns: 0=false, 1=matched w/o vars, 2=matched w/ vars
    public int match(Clause fact) {
        boolean hasVar = false;
        String term1="", term2="";
        ArrayList<String> factTerms = fact.getTerms();

        // Step 1: Check if the predicate matches
        if (this.predicate.equals((fact.getPredicate()))) {

            // Step 2: If predicate matches, then check if this there are arguments
            if (this.terms.isEmpty() && factTerms.isEmpty()) return 1;
            if (this.terms.size() != factTerms.size()) return 0;

            // Step 3: We have arguments, check the arguments
            // (the arguments should be in the same order and type)
            for(int i=0; i<this.terms.size(); i++) {
                term1 = this.terms.get(i);
                term2 = factTerms.get(i);

                // If there is a variable, it will match with the other argument
                // otherwise test the matching terms
                if (term1.charAt(0)=='<') {
                    hasVar = true;
                    continue;
                } else {
                    if (!term1.equals(term2)) return 0;
                }
            }

            // Step 4: return the match type

            if (hasVar) return 2;

            return 1;
        }

        return 0;
    }

    public String toString() {
        return this.predicate + " " + this.terms.toString();
    }
}

