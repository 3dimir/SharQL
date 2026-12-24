public class WholeNumberInterpreterDataType extends InterpreterDataType {
    public long value;

    public WholeNumberInterpreterDataType() {}
    public WholeNumberInterpreterDataType(long value) {
        this.value = value;
    }

    @Override
    public void assign(InterpreterDataType incoming) {
        if(incoming instanceof WholeNumberInterpreterDataType w) {
            value = w.value;
        }
        else {
            throw new RuntimeException("Trying to assign a " + incoming.typeName() + " to a whole number");
        }
    }

    @Override
    public InterpreterDataType copy() {
        return new WholeNumberInterpreterDataType(value);
    }

    @Override
    public String typeName() {
        return "whole";
    }

    @Override
    public String toString() {
        return Long.toString(value);
    }
}
