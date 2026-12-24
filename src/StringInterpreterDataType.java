public class StringInterpreterDataType extends InterpreterDataType {
    public String value = "";

    public StringInterpreterDataType() {}
    public StringInterpreterDataType(String value) {
        this.value = value;
    }

    @Override
    public void assign(InterpreterDataType incoming) {
        if (incoming instanceof StringInterpreterDataType s) {
            value = s.value;
        }
        else {
            throw new RuntimeException("Trying to assign a " + incoming.typeName() + " to a string");
        }
    }

    @Override
    public InterpreterDataType copy() {
        return new StringInterpreterDataType(value);
    }

    @Override
    public String typeName() {
        return "string";
    }

    @Override
    public String toString() {
        return "\"" + value + "\"";
    }
}
