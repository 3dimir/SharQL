import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class EnumInterpreterDataType extends InterpreterDataType {
    //enum wasnt listed in project description but i checked all other
    //interpreter assignments and couldnt find where it was included.
    private final List<String> allowed;
    private final Set<String> allowedSet;
    public String value;

    public EnumInterpreterDataType(List<String> allowed) {
        this.allowed = allowed;
        this.allowedSet = new HashSet<>(allowed);
    }

    public void set(String name) {
        if (!allowedSet.contains(name))
            throw new RuntimeException(name + " is not one of " + typeName());
        value = name;
    }

    @Override
    public void assign(InterpreterDataType incoming) {
        if (incoming instanceof EnumInterpreterDataType e && e.value != null)
            set(e.value);
        else
            throw new RuntimeException("Trying to assign a " + incoming.typeName() + " to " + typeName());
    }

    @Override
    public InterpreterDataType copy() {
        EnumInterpreterDataType retVal = new EnumInterpreterDataType(allowed);
        retVal.value = value;
        return retVal;
    }

    @Override
    public String typeName() {
        return "enum(" + String.join(", ", allowed) + ")";
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }
}
