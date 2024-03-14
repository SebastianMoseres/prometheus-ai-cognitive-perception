package BasicAI;

import java.util.ArrayList;
import java.util.Date;
import java.util.Random;

public class AISometimesRandom implements AIProcedure {
    private int modulo;
    private int counter;
    private String baseCommand;
    private int baseValue;
    Random random;

    public AISometimesRandom(int modulo, String baseCommand, int baseValue) {
        Date date = new Date();
        long seed = date.getTime();

        this.modulo      = modulo;
        this.baseCommand = baseCommand;
        this.baseValue   = baseValue;
        this.counter     = 0;
        this.random      = new Random(seed);
    }
    public ArrayList<AITuple> think(int depth, ArrayList<AITuple> inputData) throws Exception {
        ArrayList<AITuple> result = new ArrayList<>();
        String randCommand;

        if (this.counter < this.modulo) {
            this.counter++;
            result.add(new AITuple("actuator", this.baseCommand, this.baseValue));
        } else {
            this.counter = 0;
            switch(random.nextInt(4)) {
                case 0: // forward
                    result.add(new AITuple("actuator", "#FORWARD", 10));
                    break;
                case 1: // reverse
                    result.add(new AITuple("actuator", "#REVERSE", 10));
                    break;
                case 2: // turn
                    result.add(new AITuple("actuator", "#TURN", 90*random.nextInt(3)));
                    break;
                case 3: // infrared
                    result.add(new AITuple("sensor","#INFRARED",0));
            }
        }

        return result;
    }
}
