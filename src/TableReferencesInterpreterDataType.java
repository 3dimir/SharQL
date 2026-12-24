import java.util.ArrayList;
import java.util.List;

public class TableReferencesInterpreterDataType extends InterpreterDataType {
    public final Table table;
    public List<TableReferenceInterpreterDataType> value = new ArrayList<>();

    public TableReferencesInterpreterDataType(Table table) {
        this.table = table;
    }

    @Override
    public void assign(InterpreterDataType incoming) {
        if (incoming instanceof TableReferencesInterpreterDataType t && t.table == table) {
            value = new ArrayList<>(t.value);
        }
        else {
            throw new RuntimeException("Trying to assign a " + incoming.typeName() + " to a list of references to " + table.getName());
        }
    }

    @Override
    public InterpreterDataType copy() {
        TableReferencesInterpreterDataType retVal = new TableReferencesInterpreterDataType(table);
        retVal.value = new ArrayList<>(value);
        return retVal;
    }

    @Override
    public String typeName() {
        return "refs(" + table.getName() + ")";
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
