public class DecimalNumberInterpreterDataType extends InterpreterDataType {
    public double value;

    public DecimalNumberInterpreterDataType() {}
    public DecimalNumberInterpreterDataType(double value) {
        this.value = value;
    }

    @Override
    public void assign(InterpreterDataType incoming) {
        if (incoming instanceof DecimalNumberInterpreterDataType d) {
            value = d.value;
        }
        else if (incoming instanceof WholeNumberInterpreterDataType w) {
            value = w.value; //widening
        }
        else {
            throw new RuntimeException("Trying to assign a " + incoming.typeName() + " to a decimal number");
        }
    }

    @Override
    public InterpreterDataType copy() {
        return new DecimalNumberInterpreterDataType(value);
    }

    @Override
    public String typeName() {
        return "decimal";
    }

    @Override
    public String toString() {
        return Double.toString(value);
    }
}
