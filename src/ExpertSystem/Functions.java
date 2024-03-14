package ExpertSystem;

import java.util.ArrayList;

// Joseph Vybihal (c) 2022
//
// A library of all the functions as static methods
public class Functions {
    //
    // Internal private process methods ------------------------------------------------------------------------------
    //
    private static boolean found = false;

    // This returns the token within $function(token0,token1,...) if it is not a variable.
    private static String getVar(Clause X, ArrayList<Variable> vars, int position) {
        found = true; // assume we will find it

        if (vars.isEmpty() || vars.size()<position) {found = false; return null;}

        if (X.getTerms().get(position).charAt(0) != '<') return "variable";
        else return X.getTerms().get(position);
    }

    // Returns the token or value from $function(token0, token1, ...)
    private static String getVal(Clause X, ArrayList<Variable> vars, int position, String var) {
        if (vars.isEmpty() || vars.size()<position) {found = false; return null;}

        if (X.getTerms().get(position).charAt(0) != '<') {found = true; return X.getTerms().get(position);}
        else {
            found = false;
            for(Variable V: vars) {
                if (V.getIdentifier().equals(var)) {found=true; return V.getValue();}
            }

            if (!found) return null;
        }

        found = false;
        return null;
    }

    //
    // Public CONDITION function methods ----------------------------------------------------------------------------
    //
    public static boolean isEqual(Clause X, ArrayList<Variable> vars) {
        String var1="", val1="";
        String var2="", val2="";
        int position, result;

        // Instruction syntax Correct?

        if (X.getTerms().size() != 2) return false;

        // Get parameters

        position = 0;
        var1 = Functions.getVar(X, vars, position);
        if (!found) return false;
        val1 = Functions.getVal(X, vars, position, var1);
        if (!found) return false;

        position = 1;
        var2 = Functions.getVar(X, vars, position);
        if (!found) return false;
        val2 = Functions.getVal(X, vars, position, var2);
        if (!found) return false;

        // Do operation

        try {
            result = val1.compareTo(val2);
            if (result != 0) return false;
        } catch(NullPointerException e) {
            return false;
        }

        return true;
    }

    public static boolean lessthan(Clause X, ArrayList<Variable> vars) {
        String var1="", val1="";
        String var2="", val2="";
        int position;
        double a, b;

        // Instruction syntax Correct?

        if (X.getTerms().size() != 2) return false;

        // Get parameters

        position = 0;
        var1 = Functions.getVar(X, vars, position);
        if (!found) return false;
        val1 = Functions.getVal(X, vars, position, var1);
        if (!found) return false;

        position = 1;
        var2 = Functions.getVar(X, vars, position);
        if (!found) return false;
        val2 = Functions.getVal(X, vars, position, var2);
        if (!found) return false;

        // Do operation

        try {
            a = Double.parseDouble(val1);
            b = Double.parseDouble(val2);

            if (a<b) return true;

        } catch(NullPointerException e) {
            return false;
        }

        return false;
    }

    public static boolean greaterthan(Clause X, ArrayList<Variable> vars) {
        int position;
        String var1="", val1="";
        String var2="", val2="";
        double a, b;

        // Instruction syntax correct?

        if (X.getTerms().size() != 2) return false;

        // Get parameters

        position = 0;
        var1 = Functions.getVar(X, vars, position);
        if (!found) return false;
        val1 = Functions.getVal(X, vars, position, var1);
        if (!found) return false;

        position = 1;
        var2 = Functions.getVar(X, vars, position);
        if (!found) return false;
        val2 = Functions.getVal(X, vars, position, var2);
        if (!found) return false;

        // Do operation

        try {
            a = Double.parseDouble(val1);
            b = Double.parseDouble(val2);

            if (a>b) return true;

        } catch(NullPointerException e) {
            return false;
        }

        return false;
    }

    // Is $NOT(x) in facts?
    // Assumption: x is a single term.
    public static boolean not(Clause X, ArrayList<Variable> vars, ArrayList<Clause> ruleBaseFacts) {
        int position, result;
        String var1="";
        boolean found = false;

        // Instruction syntax correct?

        if (X.getTerms().size() != 1) return false;
        else var1 = X.getTerms().get(0);

        // ASSUME: no variables for now.
        // TODO: Future - add variables
        // Get parameters
        //
        //position = 0;
        //var1 = Functions.getVar(X, vars, position);
        //if (!found) return false;

        // Do operation

        for (Clause c : ruleBaseFacts) {
            if (c.getPredicate().equals(var1)) {
                found = true; break;
            }
        }

        return !found;
    }

    //
    // Public ACTION function methods -------------------------------------------------------------------------------
    //

}
