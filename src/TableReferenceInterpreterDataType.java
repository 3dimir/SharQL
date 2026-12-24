public class TableReferenceInterpreterDataType extends InterpreterDataType {
    public final Table table;
    public InterpreterDataType[] row;

    public TableReferenceInterpreterDataType(Table table) {
        this.table = table;
    }

    @Override
    public void assign(InterpreterDataType incoming) {
        if (incoming instanceof TableReferenceInterpreterDataType t && t.table == table) {
            row = t.row;
        }
        else {
            throw new RuntimeException("Trying to assign a " + incoming.typeName() + " to a reference to " + table.getName());
        }
    }

    @Override
    public InterpreterDataType copy() {
        TableReferenceInterpreterDataType retVal = new TableReferenceInterpreterDataType(table);
        retVal.row = row;
        return retVal;
    }

    @Override
    public String typeName() {
        return "ref(" + table.getName() + ")";
    }

    @Override
    public String toString() {
        return row == null ? "null" : table.getName() + "#" + table.indexOfRow(row);
    }
}
