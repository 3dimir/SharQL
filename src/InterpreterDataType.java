public abstract class InterpreterDataType {
    public abstract void assign(InterpreterDataType incoming);
    public abstract InterpreterDataType copy();
    public abstract String typeName();
}
