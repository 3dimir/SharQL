import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import AST.*;

public class Interpreter {
    private final sharQL ast;

    private final Map<String, Table> tables = new LinkedHashMap<>();

    public Interpreter(sharQL ast) {
        this.ast = ast;
    }

    public void run() {
        for(statement s : ast.statement) {
            if(s.create.isPresent()) createTable(s.create.get());
            else if (s.insert.isPresent()) insertRows(s.insert.get());
            else if (s.delete.isPresent()) deleteRows(s.delete.get());
            else if (s.from.isPresent()) fromTable(s.from.get());
        }
    }

    //  --- create

    private void createTable(create c) {
        if(tables.containsKey(c.name)) throw new RuntimeException("Table already exists: " + c.name);
        Table table = new Table(c.name);
        tables.put(c.name, table);
        for (field f : c.field) {
            table.getSchema().add(f.name, makeDataType(f.type));
        }
    }

    private InterpreterDataType makeDataType(type t) {
        //enum
        if(t.enum_) return new EnumInterpreterDataType(t.enumValue);

        //string | wholeNumber | decimlaNumber
        if(t.thestring_ORwholeNumberORdecimalNumber.isPresent()) {
            switch(t.thestring_ORwholeNumberORdecimalNumber.get()) {
                case string_:       return new StringInterpreterDataType();
                case wholeNumber:   return new WholeNumberInterpreterDataType();
                case decimalNumber: return new DecimalNumberInterpreterDataType();
            }
        }

        //list<tableName> | tableName
        if(t.tableName.isEmpty()) throw new RuntimeException("Field has no type");
        Table target = getTable(t.tableName.getFirst());
        return t.list
                ? new TableReferencesInterpreterDataType(target)
                : new TableReferenceInterpreterDataType(target);
    }

    //  ---- insert

    private void insertRows(insert ins) {
        Table table = getTable(ins.name);
        for(values v : ins.values) {
            table.addRow(makeRow(table, v));
        }
    }

    private InterpreterDataType[] makeRow(Table table, values v) {
        Schema schema = table.getSchema();
        if(v.value.size() != schema.size()) {
            throw new RuntimeException(table.getName() + " needs " + schema.size() + " values");
        }

        InterpreterDataType[] row = new InterpreterDataType[schema.size()];
        for(int i = 0; i < row.length; i++) {
            row[i] = makeValue(schema.get(i), v.value.get(i));
        }
        return row;
    }

    private InterpreterDataType makeValue(Schema.SchemaItem item, value v) {
        InterpreterDataType target = item.newValue();

        //wholeNumber | decimalNumber | string | enum | tableName | list<tableName>
        if(target instanceof WholeNumberInterpreterDataType w && v.NUMBER.isPresent()) w.value = Long.parseLong(v.NUMBER.get());
        else if(target instanceof DecimalNumberInterpreterDataType d && v.NUMBER.isPresent()) d.value = Double.parseDouble(v.NUMBER.get());
        else if(target instanceof StringInterpreterDataType s && v.STRINGLITERAL.isPresent()) s.value = v.STRINGLITERAL.get();
        else if(target instanceof EnumInterpreterDataType e && v.name.isPresent()) e.set(v.name.get());
        else if(target instanceof TableReferenceInterpreterDataType r && v.findOne.isPresent()) r.row = findOne(r.table, v.findOne.get()).orElseThrow();
        else if(target instanceof TableReferencesInterpreterDataType rs && v.valueList.isPresent()) {
            for(findOne f : v.valueList.get().findOne) {
                TableReferenceInterpreterDataType r = new TableReferenceInterpreterDataType(rs.table);
                r.row = findOne(rs.table, f).orElseThrow();
                rs.value.add(r);
            }
        }
        else throw new RuntimeException("Incorrect value for " + item);
        return target;
    }

    //  ---- delete

    private void deleteRows(delete del) {
        Table table = getTable(del.name);

        for(values v : del.values) {
            InterpreterDataType[] wanted = makeRow(table, v);
            for(InterpreterDataType[] row : table.getRows()) {
                if(rowsEqual(row, wanted)) {
                    table.removeRow(row);
                    break;
                }
            }
        }

        //remove row
        for(findOne f : del.findOne) {
            Optional<InterpreterDataType[]> found = findOne(table, f);
            if(found.isPresent()) table.removeRow(found.get());
        }
    }

    private boolean rowsEqual(InterpreterDataType[] a, InterpreterDataType[] b) {
        for(int i = 0; i < a.length ; i++) {
            if(!compareTwoDataItems(a[i], compareOp.equal, b[i])) return false;
        }
        return true;
    }

    //  ---- from

    private void fromTable(from f) {
        Table table = getTable(f.name);

        List<InterpreterDataType[]> rows = f.where.isPresent()
                ? findAll(table, f.where.get().compare)
                : table.getRows();

        for(InterpreterDataType[] row : rows) {
            StringBuilder line = new StringBuilder();
            if(f.return_.isPresent()) {
                //named columns
                for(returnName r : f.return_.get().returnName) {
                    List<String> path = new ArrayList<>();
                    path.add(r.name);
                    path.addAll(r.field);
                    line.append(display(getValue(table, row, path))).append(" | ");
                }
            }
            else {
                //every column
                for(InterpreterDataType item : row) {
                    line.append(display(item)).append(" | ");
                }
            }
            System.out.println(line.toString().trim());
        }
    }

    private InterpreterDataType getValue(Table table, InterpreterDataType[] row, List<String> path) {
        InterpreterDataType head = row[table.getSchema().positionOf(path.getFirst())];
        if (path.size() == 1) return head;
        //recursive call for dotted names
        if(head instanceof TableReferenceInterpreterDataType ref && ref.row != null) return getValue(ref.table, ref.row, path.subList(1, path.size()));

        throw new RuntimeException(path.getFirst() + " is not a reference to a row, so ." + path.get(1) + " cant follow it");
    }

    private String display(InterpreterDataType item) {
        if(item instanceof StringInterpreterDataType s) return s.value;
        return item.toString();
    }

    private Optional<InterpreterDataType[]> findOne(Table table, findOne f) {
        for(InterpreterDataType[] row : table.getRows()) {
            if(checkRow(table, row, f.compare)) return Optional.of(row);
        }
        return Optional.empty();
    }

    private List<InterpreterDataType[]> findAll(Table table, List<compare> compares) {
        List<InterpreterDataType[]> found = new ArrayList<>();
        for(InterpreterDataType[] row : table.getRows()) {
            if (checkRow(table, row, compares)) found.add(row);
        }
        return found;
    }

    private boolean checkRow(Table table, InterpreterDataType[] row, List<compare> compares) {
        for(compare c : compares) {
            Schema.SchemaItem item = table.getSchema().get(c.left);

            value right = new value();
            right.NUMBER = c.NUMBER;
            right.STRINGLITERAL = c.STRINGLITERAL;
            right.name = c.IDENTIFIER;
            right.findOne = c.findOne;

            if(!compareTwoDataItems(row[item.position], c.thecompareOp, makeValue(item, right))) return false;
        }
        return true;
    }

    private boolean compareTwoDataItems(InterpreterDataType left, compareOp op, InterpreterDataType right) {
        if(left instanceof StringInterpreterDataType l && right instanceof StringInterpreterDataType r) return ordered(l.value.compareTo(r.value), op);
        if(left instanceof WholeNumberInterpreterDataType l && right instanceof WholeNumberInterpreterDataType r) return ordered(Long.compare(l.value, r.value), op);
        if(left instanceof DecimalNumberInterpreterDataType l && right instanceof DecimalNumberInterpreterDataType r) return ordered(Double.compare(l.value, r.value), op);

        if(left instanceof EnumInterpreterDataType l && right instanceof EnumInterpreterDataType r) return sameOrNot(Objects.equals(l.value, r.value), op);
        if(left instanceof TableReferenceInterpreterDataType l && right instanceof TableReferenceInterpreterDataType r) return sameOrNot(l.row == r.row, op);
        if(left instanceof TableReferencesInterpreterDataType l && right instanceof TableReferencesInterpreterDataType r) {
            boolean same = l.value.size() == r.value.size();
            for(int i = 0; same && i < l.value.size(); i++) {
                same = l.value.get(i).row == r.value.get(i).row;
            }
            return sameOrNot(same, op);
        }

        throw new RuntimeException("Cannot compare " + left.typeName() + " with " + right.typeName());
    }

    private boolean ordered(int comparison, compareOp op) {
        switch(op) {
            case equal:             return comparison == 0;
            case notequal:          return comparison != 0;
            case lessthan:          return comparison < 0;
            case lessthanequal:     return comparison <= 0;
            case greaterthan:       return comparison > 0;
            case greaterthanequal:  return comparison >= 0;
            default:                return false;  //should not happen
        }
    }

    private boolean sameOrNot(boolean same, compareOp op) {
        if(op == compareOp.equal) return same;
        if(op == compareOp.notequal) return !same;
        throw new RuntimeException("Only = and <> work on this type");
    }

    public Table getTable(String name) {
        Table table = tables.get(name);
        if(table == null) throw new RuntimeException("Unknown table: " + name);
        return table;
    }

    public void printTables() {
        for(Table table : tables.values()) {
            System.out.println(table);
        }
    }
}
