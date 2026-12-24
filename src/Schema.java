import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class Schema {
    public static class SchemaItem {
        public final String name;
        public final int position;
        private final InterpreterDataType prototype;

        private SchemaItem(String name, int position, InterpreterDataType prototype) {
            this.name = name;
            this.position = position;
            this.prototype = prototype;
        }

        public InterpreterDataType newValue() {
            return prototype.copy();
        }

        public String typeName() {
            return prototype.typeName();
        }

        @Override
        public String toString() {
            return name + ":" + typeName();
        }
    }

    private final List<SchemaItem> items = new ArrayList<>();
    private final HashMap<String, Integer> positions = new HashMap<>();

    public void add(String name, InterpreterDataType prototype) {
        //duplicates
        if(has(name)) throw new RuntimeException("Duplicate column");
        positions.put(name, items.size());
        items.add(new SchemaItem(name, items.size(), prototype));
    }

    public int size() {
        return items.size();
    }

    public boolean has(String name) {
        return positions.containsKey(name);
    }

    public int positionOf(String name) {
        return positions.get(name);
    }

    public SchemaItem get(int position) {
        return items.get(position);
    }

    public SchemaItem get(String name) {
        return items.get(positionOf(name));
    }

    public InterpreterDataType[] newRow() {
        InterpreterDataType[] row = new InterpreterDataType[items.size()];
        for(int i = 0; i < row.length; i++) {
            row[i] = items.get(i).newValue();
        }
        return row;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for(SchemaItem item : items) {
            sb.append("  [").append(item.position).append("]").append(item).append("\n");
        }
        return sb.toString();
    }
}
