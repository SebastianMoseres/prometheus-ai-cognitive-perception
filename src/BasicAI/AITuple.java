package BasicAI;

public class AITuple {
    // A tuple is "Category : tag : value"
    public String category;
    public String tag;
    public char type;
    public String sValue;
    public int iValue;
    public float fValue;
    public double[] dArrayValue;


    public AITuple(String category, String tag) {
        this.category = category;
        this.tag      = tag;
        this.type     = 'x'; // no value
        this.sValue   = null;
        this.iValue   = 0;
        this.fValue   = 0.0f;
    }
    public AITuple(String category, String tag, String value) {
        this.category = category;
        this.tag      = tag;
        this.type     = 's'; // string value
        this.sValue   = value;
        this.iValue   = 0;
        this.fValue   = 0.0f;
    }

    public AITuple(String category, String tag, int value) {
        this.category = category;
        this.tag      = tag;
        this.type     = 'i'; // integer value
        this.iValue   = value;
        this.sValue   = null;
        this.fValue   = 0.0f;
    }

    public AITuple(String category, String tag, float value) {
        this.category = category;
        this.tag      = tag;
        this.type     = 'f'; // float value
        this.fValue   = value;
        this.sValue   = null;
        this.iValue   = 0;
    }

    public AITuple(String category, String tag, double[] value) {
        this.category = category;
        this.tag      = tag;
        this.type     = 'd'; // double array value
        this.dArrayValue = value;
        this.sValue   = null;
        this.iValue   = 0;
        this.fValue   = 0.0f;
    }

    public String getValue() {
        return switch (type) {
            case 's' -> sValue;
            case 'i' -> String.valueOf(iValue);
            case 'f' -> String.valueOf(fValue);
            case 'x' -> null; // No value
            default -> throw new IllegalStateException("Unexpected value type: " + type);
        };
    }

    @Override
    public String toString() {
        return switch (type) {
            case 's' -> category + " : " + tag + " : " + sValue;
            case 'i' -> category + " : " + tag + " : " + iValue;
            case 'f' -> category + " : " + tag + " : " + fValue;
            case 'x' -> category + " : " + tag;
            case 'd' -> category + " : " + tag + " : " + dArrayValue;
            default -> throw new IllegalStateException("Unexpected value: " + type);
        };
    }
}
