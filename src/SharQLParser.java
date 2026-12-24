import java.util.*;
import AST.*;

public class SharQLParser {
    private TokenManager tokenManager;
    private HashMap<Token.TokenTypes, compareOp> operators;

    public SharQLParser(List<Token> tokens) {
        tokenManager = new TokenManager(tokens);
        operators = new HashMap<>();
        operators.put(Token.TokenTypes.EQUAL, compareOp.equal);
        operators.put(Token.TokenTypes.LESSTHAN, compareOp.lessthan);
        operators.put(Token.TokenTypes.GREATERTHAN, compareOp.greaterthan);
        operators.put(Token.TokenTypes.NOTEQUAL, compareOp.notequal);
        operators.put(Token.TokenTypes.LESSTHANEQUAL, compareOp.lessthanequal);
        operators.put(Token.TokenTypes.GREATERTHANEQUAL, compareOp.greaterthanequal);
    }

    private Token require(Token.TokenTypes type, String message) throws SyntaxErrorException{
        Optional<Token> t = tokenManager.matchAndRemove(type);
        if(t.isEmpty())
            throw new SyntaxErrorException(message, tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        return t.get();
    }

    private compareOp operator() throws SyntaxErrorException{
        Optional<Token> t = tokenManager.peek(0);
        if(t.isEmpty() || !operators.containsKey(t.get().Type))
            throw new SyntaxErrorException("Expected operator", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        tokenManager.matchAndRemove(t.get().Type);
        return operators.get(t.get().Type);
    }

    private void rightSide(compare result) throws SyntaxErrorException {
        Optional<Token> t = tokenManager.peek(0);
        if(t.isEmpty())
            throw new SyntaxErrorException("Expected value", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());

        switch(t.get().Type){
            case NUMBER:
                result.NUMBER = tokenManager.matchAndRemove(Token.TokenTypes.NUMBER).get().Value;
                break;
            case STRINGLITERAL:
                result.STRINGLITERAL = tokenManager.matchAndRemove(Token.TokenTypes.STRINGLITERAL).get().Value;
                break;
            case IDENTIFIER:
                result.IDENTIFIER = tokenManager.matchAndRemove(Token.TokenTypes.IDENTIFIER).get().Value;
                break;
            case FINDONE:
                result.findOne = findOne();
                break;
            default:
                throw new SyntaxErrorException("Expected value", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        }
    }

    private void requireNewLine() throws SyntaxErrorException {
        require(Token.TokenTypes.NEWLINE, "Expected newline");
        //continues removing newlines
        while(tokenManager.matchAndRemove(Token.TokenTypes.NEWLINE).isPresent());
    }

    //findOne = "findOne" "(" compare ("," compare)* ")"
    private Optional<findOne> findOne() throws SyntaxErrorException{
        //"findOne"
        if(tokenManager.matchAndRemove(Token.TokenTypes.FINDONE).isEmpty()) return Optional.empty();
        findOne result = new findOne();
        //"("
        require(Token.TokenTypes.OPENPAREN, "Expected '('");
        //compare
        Optional<compare> first = compare();
        if(first.isEmpty()) throw new SyntaxErrorException("Expected comparison", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        result.compare.add(first.get());
        //("," compare)*
        while(tokenManager.matchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<compare> second = compare();
            if(second.isEmpty()) throw new SyntaxErrorException("Expected comparison", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
            result.compare.add(second.get());
        }
        //")"
        require(Token.TokenTypes.CLOSEPAREN, "Expected ')'");

        return Optional.of(result);
    }

    //compare = IDENTIFIER ("=" | "<" | ">" | "<>" | "<=" | “>=")
    //          (NUMBER | STRINGLITERAL | IDENTIFIER | findOne)
    private Optional<compare> compare() throws SyntaxErrorException{
        //IDENTIFIER
        Optional<Token> id = tokenManager.matchAndRemove(Token.TokenTypes.IDENTIFIER);
        if(id.isEmpty()) return Optional.empty();
        compare result = new compare();
        result.left = id.get().Value.get();
        //("=" | "<" | ">" | "<>" | "<=" | “>=")
        result.thecompareOp = operator();
        //(NUMBER | STRINGLITERAL | IDENTIFIER | findOne)
        rightSide(result);

        return Optional.of(result);
    }

    //valueList = "[" findOne? ("," findOne)* "]"
    private Optional<valueList> valueList() throws SyntaxErrorException {
        //"["
        if(tokenManager.matchAndRemove(Token.TokenTypes.LEFTBRACE).isEmpty()) return Optional.empty();
        valueList result = new valueList();
        //findOne?
        Optional<findOne> first = findOne();
        if(first.isPresent()) result.findOne.add(first.get());
        //("," findOne)*
        while(tokenManager.matchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<findOne> second = findOne();
            if(second.isEmpty()) throw new SyntaxErrorException("Expected findOne", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
            result.findOne.add(second.get());
        }
        //"]"
        require(Token.TokenTypes.RIGHTBRACE, "Expected ']'");

        return Optional.of(result);
    }

    //value = NUMBER | STRINGLITERAL | IDENTIFIER | findOne | valueList
    private Optional<value> value() throws SyntaxErrorException {
        Optional<Token> t = tokenManager.peek(0);
        if(t.isEmpty()) return Optional.empty();
        value result = new value();
        switch(t.get().Type){
            case NUMBER:
                result.NUMBER = tokenManager.matchAndRemove(Token.TokenTypes.NUMBER).get().Value;
                break;
            case STRINGLITERAL:
                result.STRINGLITERAL = tokenManager.matchAndRemove(Token.TokenTypes.STRINGLITERAL).get().Value;
                break;
            case IDENTIFIER:
                result.name = tokenManager.matchAndRemove(Token.TokenTypes.IDENTIFIER).get().Value;
                break;
            case FINDONE:
                result.findOne = findOne();
                break;
            case LEFTBRACE:
                result.valueList = valueList();
                break;
            default:
                return Optional.empty();
        }
        return Optional.of(result);
    }

    //values = value ("," value)*
    private Optional<values> values() throws SyntaxErrorException {
        //value
        Optional<value> first = value();
        if(first.isEmpty()) return Optional.empty();
        values result = new values();
        result.value.add(first.get());
        //("," value)*
        while(tokenManager.matchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<value> second = value();
            if (second.isEmpty())
                throw new SyntaxErrorException("Expected value", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
            result.value.add(second.get());
        }
        return Optional.of(result);
    }

    //insert = "insert" IDENTIFIER NEWLINE
    //          INDENT (values NEWLINE)+ NEWLINE* DEDENT
    private Optional<insert> insert() throws SyntaxErrorException {
        //"insert"
        if(tokenManager.matchAndRemove(Token.TokenTypes.INSERT).isEmpty()) return Optional.empty();
        insert result = new insert();
        //IDENTIFIER
        result.name = require(Token.TokenTypes.IDENTIFIER, "Expected identifier").Value.get();
        //NEWLINE
        requireNewLine();
        //INDENT
        require(Token.TokenTypes.INDENT, "Expected indent");
        //(values NEWLINE)+
        Optional<values> first = values();
        if(first.isEmpty())
            throw new SyntaxErrorException("Expected values", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        while(first.isPresent()) {
            result.values.add(first.get());
            requireNewLine();
            first = values();
        }
        //NEWLINE*
        while(tokenManager.matchAndRemove(Token.TokenTypes.NEWLINE).isPresent());
        //DEDENT
        require(Token.TokenTypes.DEDENT, "Expected dedent");

        return Optional.of(result);
    }

    //delete = "delete" IDENTIFIER NEWLINE INDENT
    //          ((values | findOne) NEWLINE)+ NEWLINE* DEDENT
    private Optional<delete> delete() throws SyntaxErrorException {
        //"delete"
        if(tokenManager.matchAndRemove(Token.TokenTypes.DELETE).isEmpty()) return Optional.empty();
        delete result = new delete();
        //IDENTIFIER
        result.name = require(Token.TokenTypes.IDENTIFIER, "Expected identifier").Value.get();
        //NEWLINE
        requireNewLine();
        //INDENT
        require(Token.TokenTypes.INDENT, "Expected indent");
        //((values | findOne) NEWLINE)+
        Optional<values> first = values();
        if(first.isEmpty())
            throw new SyntaxErrorException("Expected values", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        while(first.isPresent()) {
            values fs = first.get();
            if(fs.value.size() == 1 && fs.value.get(0).findOne.isPresent()) result.findOne.add(fs.value.get(0).findOne.get());
            else result.values.add(fs);

            requireNewLine();
            first = values();
        }
        //NEWLINE*
        while(tokenManager.matchAndRemove(Token.TokenTypes.NEWLINE).isPresent());
        //DEDENT
        require(Token.TokenTypes.DEDENT, "Expected dedent");

        return Optional.of(result);
    }

    //returnName = IDENTIFIER ("." IDENTIFIER)*
    private Optional<returnName> returnName() throws SyntaxErrorException {
        //IDENTIFIER
        Optional<Token> id = tokenManager.matchAndRemove(Token.TokenTypes.IDENTIFIER);
        if(id.isEmpty()) return Optional.empty();
        returnName result = new returnName();
        result.name = id.get().Value.get();
        //("." IDENTIFIER)*
        while(tokenManager.matchAndRemove(Token.TokenTypes.DOT).isPresent()) {
            result.field.add(require(Token.TokenTypes.IDENTIFIER, "Expected identifier after '.'").Value.get());
        }
        return Optional.of(result);
    }

    //return = "return" returnName ("," returnName)*
    private Optional<return_> return_() throws SyntaxErrorException {
        //"return"
        if(tokenManager.matchAndRemove(Token.TokenTypes.RETURN).isEmpty()) return Optional.empty();
        return_ result = new return_();
        //returnName
        Optional<returnName> first = returnName();
        if(first.isEmpty()) throw new SyntaxErrorException("Expected return name", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        result.returnName.add(first.get());
        //("," returnName)*
        while(tokenManager.matchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<returnName> next = returnName();
            if(next.isEmpty()) throw new SyntaxErrorException("Expected return name", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
            result.returnName.add(next.get());
        }
        return Optional.of(result);
    }

    //where = "where" compare ("," compare)*
    private Optional<where> where() throws SyntaxErrorException {
        //"where"
        if(tokenManager.matchAndRemove(Token.TokenTypes.WHERE).isEmpty()) return Optional.empty();
        where result = new where();
        //compare
        Optional<compare> first = compare();
        if(first.isEmpty()) throw new SyntaxErrorException("Expected comparison", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        result.compare.add(first.get());
        //("," compare)*
        while(tokenManager.matchAndRemove(Token.TokenTypes.COMMA).isPresent()) {
            Optional<compare> next = compare();
            if(next.isEmpty()) throw new SyntaxErrorException("Expected comparison", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
            result.compare.add(next.get());
        }
        return Optional.of(result);
    }

    //from = "from" IDENTIFIER NEWLINE INDENT
    //          where? NEWLINE? return? NEWLINE* DEDENT
    private Optional<from> from() throws SyntaxErrorException {
        //"from"
        if (tokenManager.matchAndRemove(Token.TokenTypes.FROM).isEmpty()) return Optional.empty();
        from result = new from();
        //IDENTIFIER
        result.name = require(Token.TokenTypes.IDENTIFIER, "Expected table name").Value.get();
        //NEWLINE
        requireNewLine();
        //INDENT
        require(Token.TokenTypes.INDENT, "Expected indent");
        //where?
        result.where = where();
        //NEWLINE?
        while(tokenManager.matchAndRemove(Token.TokenTypes.NEWLINE).isPresent());
        //return?
        result.return_ = return_();
        //NEWLINE*
        while(tokenManager.matchAndRemove(Token.TokenTypes.NEWLINE).isPresent());
        //DEDENT
        require(Token.TokenTypes.DEDENT, "Expected dedent");

        return Optional.of(result);
    }

    //type = "enum" "(" IDENTIFIER ("," IDENTIFIER)* ")" |
    //      "string" | "wholeNumber" | "decimalNumber" |
    //      "list" "<" IDENTIFIER ">" | IDENTIFIER
    private Optional<type> type() throws SyntaxErrorException {
        Optional<Token> t = tokenManager.peek(0);
        if(t.isEmpty()) return Optional.empty();
        type result = new type();
        switch(t.get().Type) {
            //"enum"
            case ENUM:
                tokenManager.matchAndRemove(Token.TokenTypes.ENUM);
                result.enum_ = true;
                //"("
                require(Token.TokenTypes.OPENPAREN, "Expected '('");
                //IDENTIFIER
                result.enumValue.add(require(Token.TokenTypes.IDENTIFIER, "Expected enum value").Value.get());
                //("," IDENTIFIER)*
                while(tokenManager.matchAndRemove(Token.TokenTypes.COMMA).isPresent())
                    result.enumValue.add(require(Token.TokenTypes.IDENTIFIER, "Expected enum value").Value.get());
                //")"
                require(Token.TokenTypes.CLOSEPAREN, "Expected ')'");
                break;
            //"string"
            case STRING:
                tokenManager.matchAndRemove(Token.TokenTypes.STRING);
                result.thestring_ORwholeNumberORdecimalNumber = Optional.of(string_ORwholeNumberORdecimalNumber.string_);
                break;
            //"wholeNumber"
            case WHOLENUMBER:
                tokenManager.matchAndRemove(Token.TokenTypes.WHOLENUMBER);
                result.thestring_ORwholeNumberORdecimalNumber = Optional.of(string_ORwholeNumberORdecimalNumber.wholeNumber);
                break;
            //"decimalNumber"
            case DECIMALNUMBER:
                tokenManager.matchAndRemove(Token.TokenTypes.DECIMALNUMBER);
                result.thestring_ORwholeNumberORdecimalNumber = Optional.of(string_ORwholeNumberORdecimalNumber.decimalNumber);
                break;
            //"list"
            case LIST:
                tokenManager.matchAndRemove(Token.TokenTypes.LIST);
                result.list = true;
                //"<"
                require(Token.TokenTypes.LESSTHAN, "Expected '<'");
                //IDENTIFIER
                result.tableName.add(require(Token.TokenTypes.IDENTIFIER, "Expected table name").Value.get());
                //">"
                require(Token.TokenTypes.GREATERTHAN, "Expected '>'");
                break;
            //IDENTIFIER
            case IDENTIFIER:
                result.tableName.add(tokenManager.matchAndRemove(Token.TokenTypes.IDENTIFIER).get().Value.get());
                break;
            default:
                return Optional.empty();
        }
        return Optional.of(result);
    }

    //field = type IDENTIFIER
    private Optional<field> field() throws SyntaxErrorException {
        //type
        Optional<type> t = type();
        if(t.isEmpty()) return Optional.empty();
        field result = new field();
        result.type = t.get();
        //IDENTIFIER
        result.name = require(Token.TokenTypes.IDENTIFIER, "Expected field name").Value.get();
        return Optional.of(result);
    }

    //create = "create" "table" IDENTIFIER NEWLINE INDENT
    //          (field NEWLINE)+ NEWLINE* DEDENT
    private Optional<create> create() throws SyntaxErrorException {
        //"create"
        if(tokenManager.matchAndRemove(Token.TokenTypes.CREATE).isEmpty()) return Optional.empty();
        create result = new create();
        //"table"
        require(Token.TokenTypes.TABLE, "Expected a table");
        //IDENTIFIER
        result.name = require(Token.TokenTypes.IDENTIFIER, "Expected table name").Value.get();
        //NEWLINE
        requireNewLine();
        //INDENT
        require(Token.TokenTypes.INDENT, "Expected indent");
        //(field NEWLINE)+
        Optional<field> first = field();
        if(first.isEmpty()) throw new SyntaxErrorException("Expected field", tokenManager.getCurrentLine(), tokenManager.getCurrentColumnNumber());
        while(first.isPresent()) {
            result.field.add(first.get());
            requireNewLine();
            first = field();
        }
        //NEWLINE*
        while(tokenManager.matchAndRemove(Token.TokenTypes.NEWLINE).isPresent());
        //DEDENT
        require(Token.TokenTypes.DEDENT, "Expected dedent");

        return Optional.of(result);
    }

    //statement = create | insert | delete | from
    private Optional<statement> statement() throws SyntaxErrorException {
        statement result = new statement();
        //create
        Optional<create> c = create();
        if(c.isPresent()) {
            result.create = c;
            return Optional.of(result);
        }
        //insert
        Optional<insert> i = insert();
        if(i.isPresent()) {
            result.insert = i;
            return Optional.of(result);
        }
        //delete
        Optional<delete> d = delete();
        if(d.isPresent()) {
            result.delete = d;
            return Optional.of(result);
        }
        //from
        Optional<from> f = from();
        if(f.isPresent()) {
            result.from = f;
            return Optional.of(result);
        }

        return Optional.empty();
    }

    //sharQL = statement+
    public Optional<sharQL> sharQL() throws SyntaxErrorException {
        sharQL result = new sharQL();
        while(true) {
            while(tokenManager.matchAndRemove(Token.TokenTypes.NEWLINE).isPresent());
            Optional<statement> s = statement();
            if(s.isEmpty()) break;
            result.statement.add(s.get());
        }
        if(result.statement.isEmpty()) return Optional.empty();
        return Optional.of(result);
    }
}
