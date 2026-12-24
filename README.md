# SharQL Interpreter
 
A **Java interpreter for SharQL**, a small, indentation-based database query language.
SharQL programs can **create tables**, **insert and delete rows**, and **query data with `from`**, including following references from one table into another (`course.instructor.firstName`).
 
---
 
## Features
 
- Full pipeline: lexer → recursive-descent parser → AST → tree-walking interpreter
- Four statements: `create table`, `insert`, `delete` and `from`
- Column types: `wholeNumber`, `decimalNumber`, `string`, `enum(...)`, a reference to another table, and `list<table>`
- `findOne(...)` lookups to link rows together on insert and to pick rows to delete
- `where` filtering with `=`, `<>`, `<`, `<=`, `>`, `>=`, with several conditions combined
- `return` with dotted names that follow references across tables, including through lists
- O(1) table lookup by name and O(1) column lookup by name or position
- Type checking on every value, with clear runtime errors for wrong types and unknown tables or columns
- Pipe-delimited (`|`) output
 
---
 
## Examples
 
### Creating Tables
 
Fields are listed one per line, indented 4 spaces. A field's type can be another table, so rows can point at each other.
 
```
create table students
    wholeNumber id
    string firstName
    string lastName
    decimalNumber gpa
    enum(freshman, sophomore, junior, senior) year
 
create table courses
    wholeNumber number
    string title
    professors instructor
    students ta
    list<students> roster
```
 
### Inserting Rows
 
Each indented line is one row. `findOne(...)` finds the row a reference should point at, and `[...]` builds a list of references.
 
```
insert students
    1, "Vlad", "Lamakin", 3.9, junior
    2, "Carter", "Mosher", 3.7, junior
    3, "Justyn", "Abbott", 4.0, senior
 
insert courses
    311, "Principles of Programming Languages", findOne(lastName = "Phipps"), findOne(firstName = "Vlad"), [findOne(id = 2), findOne(id = 3)]
```
 
### Deleting Rows
 
Rows can be deleted with a `findOne`, including a nested one, or with a full line of values.
 
```
delete students
    findOne(gpa < 2.5, year = freshman)
    6, "Pat", "Kim", 2.9, sophomore
 
delete courses
    findOne(instructor = findOne(firstName = "Temp"))
```
 
### Filtering With `where`
 
```
from students
    where gpa >= 3.5
    return firstName, lastName, gpa
```
 
```
Vlad | Lamakin | 3.9 |
Carter | Mosher | 3.7 |
Justyn | Abbott | 4.0 |
```
 
### Following References
 
Dotted names follow a reference into another table, as many levels deep as needed.
 
```
from sections
    where term = fall
    return year, course.title, course.instructor.firstName, course.instructor.rank, course.ta.lastName
```
 
```
2026 | Principles of Programming Languages | Michael | associate | Lamakin |
2027 | Compilers | Alan | assistant | Lamakin |
```
 
### Following a List of References
 
```
from courses
    where number = 311
    return title, roster.firstName
```
 
```
Principles of Programming Languages | [Carter, Justyn, Dana] |
```
 
### Returning Every Column
 
Without a `return` clause, every column of each matching row is printed.
 
```
from students
    where lastName > "L"
```
 
```
1 | Vlad | Lamakin | 3.9 | junior |
2 | Carter | Mosher | 3.7 | junior |
5 | Dana | Lee | 3.2 | sophomore |
```
 
---
 
## Technical Implementation
 
### Pipeline
 
- **`Lexer`**: turns source text into tokens, including `INDENT`, `DEDENT` and `NEWLINE` tokens for the indentation-based syntax
- **`SharQLParser`**: a recursive-descent parser that builds the AST (the classes in the `AST` package)
- **`Interpreter`**: walks the AST statement by statement; it never modifies the AST and keeps all run-time data in separate structures
- **`SharQL`**: the entry point that connects the three
 
### Data Model
 
- **Database**: a `HashMap<String, Table>`, so a table is found by name in O(1)
- **`Table`**: a `Schema` plus a list of rows
- **`Schema`**: an `ArrayList` of columns for lookup by position, plus a `HashMap` from column name to position for lookup by name, both O(1)
- **Row**: an `InterpreterDataType[]`, one value per column
 
### Interpreter Data Types
 
Every value at run time is an `InterpreterDataType` (IDT), kept separate from the AST node classes.
 
| Class                                | SharQL Type     | Holds                          | Comparisons             |
|--------------------------------------|-----------------|--------------------------------|-------------------------|
| `WholeNumberInterpreterDataType`     | `wholeNumber`   | `long`                         | `= <> < <= > >=`        |
| `DecimalNumberInterpreterDataType`   | `decimalNumber` | `double`                       | `= <> < <= > >=`        |
| `StringInterpreterDataType`          | `string`        | `String`                       | `= <> < <= > >=`        |
| `EnumInterpreterDataType`            | `enum(...)`     | One of its declared names      | `= <>`                  |
| `TableReferenceInterpreterDataType`  | `tableName`     | One row of another table       | `= <>` (same row)       |
| `TableReferencesInterpreterDataType` | `list<table>`   | A list of rows of another table | `= <>` (same rows)     |
 
### Key Design Patterns
 
- **Abstract base class**: `InterpreterDataType` declares `assign()`, `copy()` and `typeName()`, and each subclass checks that incoming values have a compatible type
- **Prototype values**: each schema column stores an empty IDT of its type and copies it to make new values, so a row never shares storage with another row
- **Helper-method chain**: insert is built on `makeValue` (schema column + value AST → IDT); delete is built on `findOne` → `checkRow` → `compareTwoDataItems`; `from` uses `findAll`, the same row check applied to every row
- **Recursion for dotted names**: `getValue` splits a name like `course.instructor.firstName` into a head and a remainder; with no remainder it returns the column's value, otherwise the head must be a reference, so it moves to that table and row and recurses
 
---
 
## Running the Program
 
1. Put the source files in one folder (for example `src`), with the AST classes in a subfolder named `AST`
2. Compile from that folder:
   ```
   javac -d ../out *.java AST/*.java
   ```
3. Run a SharQL program by passing its file name:
   ```
   java -cp ../out SharQL test.sharql
   ```
 
In IntelliJ, open `SharQL.java`, add the program's file name under **Run → Edit Configurations → Program arguments**, and run `main`.
 
> If no file name is given, the program prints a usage message and exits.
 
---
 
## SharQL Syntax
 
Every statement starts at the left margin, and its body is indented by exactly 4 spaces.
 
```
Statements:
  create table <name>        one field per line:  <type> <fieldName>
  insert <table>             one row per line:    value, value, ...
  delete <table>             one per line:        findOne(...)  or  value, value, ...
  from <table>               optional lines:      where <compare>, <compare>, ...
                                                  return <name>, <name.field>, ...
 
Types:
  wholeNumber   decimalNumber   string   enum(a, b, c)   <tableName>   list<tableName>
 
Values:
  42   3.5   "text"   enumName   findOne(<compare>, ...)   [findOne(...), findOne(...)]
 
Compares:
  <field> (= | <> | < | <= | > | >=) (number | "string" | enumName | findOne(...))
```
 
---
 
## Assumptions
 
- Several conditions in a `where` or `findOne` must all be true (they are joined by AND)
- A `findOne` used as a value in `insert` must match a row; otherwise the program stops with an error
- A top-level `findOne` in `delete` that matches nothing deletes nothing
- Deleting with a full line of values removes only the first row that matches every column
- Deleting a row does not delete or update the rows that reference it
- A table must be created before another table can use it as a column type
- Column names are case-sensitive
- Enums and references can only be compared with `=` and `<>`
- A `from` needs at least a `where` or a `return` line
 
---
 
### Author
 
Vladislav Lamakin  
<lamakinvladislav@gmail.com>
