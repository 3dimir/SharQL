import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Table {
    private final String name;
    private final Schema schema = new Schema();
    private final List<InterpreterDataType[]> rows = new ArrayList<>();

    public Table(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public Schema getSchema() {
        return schema;
    }

    public List<InterpreterDataType[]> getRows() {
        return rows;
    }

    public InterpreterDataType[] addRow() {
        InterpreterDataType[] row = schema.newRow();
        rows.add(row);
        return row;
    }

    public void addRow(InterpreterDataType[] row) {
        if(row.length != schema.size()) throw new RuntimeException("Row has " + row.length + " values but " + name + " has " + schema.size() + " fields");
        rows.add(row);
    }

    public void removeRow(InterpreterDataType[] row) {
        rows.remove(row);
    }

    public InterpreterDataType get(InterpreterDataType[] row, String column) {
        return row[schema.positionOf(column)];
    }

    public int indexOfRow(InterpreterDataType[] row) {
        return rows.indexOf(row);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Table ").append(name).append("(").append(rows.size()).append(" rows)\n");
        sb.append(schema);
        for(InterpreterDataType[] row : rows) {
            sb.append("  ").append(Arrays.toString(row)).append("\n");
        }
        return sb.toString();
    }
}
