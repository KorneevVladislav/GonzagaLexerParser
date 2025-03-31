/**
 * CPSC 326, Spring 2025
 * The Semantic Checker implementation.
 * 
 * PUT YOUR NAME HERE IN PLACE OF THIS TEXT
 */


package cpsc326;

import java.beans.Expression;
import java.util.*;


public class SemanticChecker implements Visitor {

  // for tracking function and struct definitions: 
  private Map<String,FunDef> functions = new HashMap<>();   
  private Map<String,StructDef> structs = new HashMap<>();  
  // for tracking variable types:
  private SymbolTable symbolTable = new SymbolTable();      
  // for holding the last inferred type:
  private DataType currType;

  //----------------------------------------------------------------------
  // Helper functions
  //----------------------------------------------------------------------
  
  /**
   */
  private boolean isBaseType(String type) {
    return List.of("int", "double", "bool", "string").contains(type); 
  }
  
  /**
   */
  private boolean isBuiltInFunction(String name) {
    return List.of("print", "println", "readln", "size", "get", "int_val",
                   "dbl_val", "str_val").contains(name);
  }
  
  /**
   * Create an error message
   */
  private void error(String msg) {
    MyPLException.staticError(msg);
  }
  
  /**
   * Creates an error 
   */
  private void error(String msg, Token token) {
    String s = "[%d,%d] %s";
    MyPLException.staticError(String.format(s, token.line, token.column, msg));
  }
  
  /**
   * Checks if the field name is a field in the struct
   * definition. This is a helper method for checking and inferring
   * assignment statement lvalues and var rvalue paths.
   * @param fieldName the field name to check for
   * @param structDef the struct definition to check
   * @returns true if a match and false otherwise
   */
  private boolean isStructField(String fieldName, StructDef structDef) {
    for (var field : structDef.fields) 
      if (field.varName.lexeme.equals(fieldName))
        return true;
    return false;
  }

  
  /**
   * Obtains the data type for the field name in the struct
   * definition. This is a helper method for checking and inferring
   * assignment statement lvalues and var rvalue paths.
   * @param fieldName the field name 
   * @param structDef the struct definition
   * @returns the corresponding data type or null if no such field exists
   */
  private DataType getStructFieldType(String fieldName, StructDef structDef) {
    for (var field : structDef.fields)
      if (field.varName.lexeme.equals(fieldName))
        return field.dataType;
    return null;
  }  
  
  //----------------------------------------------------------------------
  // Visit Functions
  //----------------------------------------------------------------------


  /**
   * Checks structs for duplicate fields and valid data types
   */
  public void visit(Program node) {
    // 1. record each struct definitions and check for duplicate names
    // 2. record each function definition and check for duplicate names
    // 3. check for a main function

    // 4. check each struct
    for (StructDef s : node.structs) {
      //if name in use error
      if (structs.containsKey(s.structName.lexeme))
        error (" name in use ", s.structName ) ;

      //add struct to struct dict
      String strName = s.structName.lexeme;
      structs.put(strName, s);
    }

    for (StructDef s : node.structs) {
      s.accept(this);
    }

    // check each function
    for (FunDef f : node.functions) {
      //if name in use error
      if (functions.containsKey(f.funName.lexeme) || isBuiltInFunction(f.funName.lexeme))
        error (" name in use ", f.funName );

      f.accept(this);
      functions.put(f.funName.lexeme, f);
    }
    if (!functions.containsKey("main"))
      error("no main function found");
  }


  /**
   * Checks a function definition signature and body ensuring valid
   * data types and no duplicate parameters
   */
  public void visit(FunDef node) {
    //Add function to function dict
    String funName = node.funName.lexeme;
    functions.put(funName, node);

    if (funName.equals("main")){
      if (!node.returnType.type.tokenType.equals(TokenType.VOID_TYPE) || node.returnType.isArray || node.params.size() > 0)
        error ("main argument type mismatch ", node.funName);
    }

    //push new environment
    symbolTable.pushEnvironment();

    //Save return type to stack
    node.returnType.accept(this);
    symbolTable.add("return", node.returnType);

    for (VarDef s : node.params){
      s.accept(this);
    }
    //Check statements
    for (Stmt s : node.stmts)
      s.accept(this);

    //close environment
    symbolTable.popEnvironment();
  }


  /**
   * Checks structs for duplicate fields and valid data types
   */
  public void visit(StructDef node) {
    //push new enviroment
    symbolTable.pushEnvironment();

    // check body statements
    for (VarDef f : node.fields) {
      f.accept(this);
    }

    // close environment
    symbolTable.popEnvironment();
  }

  //Check datatype of a datatype
  public void visit(DataType node) {
    DataType dataType = new DataType();
    //if name not in use, error
    if (!structs.containsKey(node.type.lexeme) && !isBaseType(node.type.lexeme) && !node.type.tokenType.equals(TokenType.VOID_TYPE))
      error (" no such datatype ", node.type );

    dataType.type = new Token(node.type);
    dataType.isArray = node.isArray;
    currType = dataType;
  }

  //Var def without expression
  public void visit(VarDef node) {
    DataType dataType = new DataType();
    // if var name in use error
    if (symbolTable.existsInCurrEnv(node.varName.lexeme))
      error("name in use ", node.varName ) ;

    //save to symbol table
    node.dataType.accept(this);

    dataType.type = new Token(currType.type);
    dataType.isArray = currType.isArray;

    symbolTable.add(node.varName.lexeme, dataType);
  }


  // statements
  //return statement
  public void visit(ReturnStmt node) {
    //checks returned type
    node.expr.accept( this );
    //checks type its suposed to return
    DataType returnType = symbolTable.get ("return") ;

    // ... ensure the two are compatible
    if (!returnType.type.tokenType.equals(currType.type.tokenType) && !currType.type.tokenType.equals(TokenType.VOID_TYPE))
      error (" unexpected return type ", currType.type );

  }
  //variable declaration with expression
  public void visit(VarStmt node) {
    DataType dataType = new DataType();
    //save currType as void and varName as varName
    String varName = node.varName.lexeme;

    //if name in use or expr and dataType not present, error (expr should always be present here)
//    if (symbolTable.exists(varName))
    if (symbolTable.existsInCurrEnv(varName))
      error("name in use ", node.varName );
    if (!node.expr.isPresent() && !node.dataType.isPresent()){
      error (" not enough information to assume type ", currType.type );
    }

    //sets return type to expr dataType (expr should always be present here)
    if (node.expr.isPresent()){
      node.expr.get().accept(this);
      dataType.type = new Token(currType.type);
      dataType.isArray = currType.isArray;
    }

    //checks if datatype given
    if (node.dataType.isPresent()){
      //get dataType
      node.dataType.get().accept(this);

      if (dataType.isArray && !dataType.type.equals(currType.type))
        error (" rvalue and lvalue are different types ", dataType.type);

      //if void datatype for both or a mismatch, error
      if ((node.expr.isPresent() && dataType.type.tokenType.equals(TokenType.VOID_TYPE)) && currType.type.tokenType.equals(TokenType.VOID_TYPE))
        error (" not enough information to assume type ", dataType.type );
      if (node.expr.isPresent() && !dataType.type.tokenType.equals(currType.type.tokenType) && !dataType.type.tokenType.equals(TokenType.VOID_TYPE))
        error (" mismatched data types ", dataType.type );
      if (node.expr.isPresent() && !(dataType.isArray == currType.isArray) && !dataType.type.tokenType.equals(TokenType.VOID_TYPE))
        error (" setting array to non-array ", dataType.type);

      dataType.type = new Token(currType.type);
      dataType.isArray = currType.isArray;
    }
    else{
      //expr dataType can not be null here, error if it is
      if (!node.expr.isPresent() || dataType.type.tokenType.equals(TokenType.VOID_TYPE))
        error (" not enough information to assume type ", dataType.type );
    }

    //save variable to symbolTable
    symbolTable.add(varName, dataType);
  }

  //Assign statement
  public void visit(AssignStmt node) {
    DataType dataType = new DataType();

    for (int i = 0; i < node.lvalue.size(); ++i) {
      Token var = node.lvalue.get(i).varName;

      //first in order
      if (i == 0) {
        if (!symbolTable.exists(var.lexeme))
          error(" not a defined variable ", var);

        dataType.type = new Token(symbolTable.get(var.lexeme).type);
        dataType.isArray = symbolTable.get(var.lexeme).isArray;

        if (node.lvalue.get(i).arrayExpr.isPresent()){
          if (!dataType.isArray)
            error(" not an array ", var);
          else
            dataType.isArray = false;
        }

      } else {
        // check struct keys
        if (!structs.containsKey(dataType.type.lexeme))
          error(" invalid path ", dataType.type);

        StructDef structDef = structs.get(dataType.type.lexeme);

        // check that the field is in the struct (" a1" in "T")
        if (!isStructField(var.lexeme, structDef))
          error(" called class does not contain field ", structDef.structName);

        dataType = getStructFieldType(var.lexeme, structDef);
        dataType.accept(this);

        if (node.lvalue.get(i).arrayExpr.isPresent()){
          if (!currType.isArray)
            error(" not an array ", var);
          else
            currType.isArray = false;
        }

        if (!node.lvalue.get(i).arrayExpr.isPresent() && currType.isArray) {
          error(" array used as non-array ", var);
        }
      }
    }

    node.expr.accept(this);
    if (!dataType.type.tokenType.equals(currType.type.tokenType) || !(dataType.isArray == currType.isArray)) {
      if (currType.type.tokenType.equals(TokenType.VOID_TYPE))
        dataType.type = new Token(currType.type);
      else
        error(" mismatched data types ", dataType.type);
    }
    currType = dataType;
  }

  public void visit(WhileStmt node) {
    DataType dataType = new DataType();
    node.condition.accept(this);
    dataType.type = new Token(currType.type);
    dataType.isArray = currType.isArray;

    if (!dataType.type.tokenType.equals(TokenType.BOOL_TYPE) || dataType.isArray)
      error(" illegal while condition ", currType.type);

    symbolTable.pushEnvironment();
    for (Stmt s : node.stmts) {
      s.accept(this);
    }
    symbolTable.popEnvironment();
  }

  public void visit(ForStmt node) {
    DataType dataType = new DataType();
    dataType.type = new Token(node.varName);
    dataType.type.tokenType = TokenType.INT_TYPE;
    dataType.isArray = false;

    node.fromExpr.accept(this);
    if(!currType.type.tokenType.equals(TokenType.INT_TYPE))
      error(" incorect data type, expecting int ", currType.type);

    node.toExpr.accept(this);
    if(!currType.type.tokenType.equals(TokenType.INT_TYPE))
      error(" incorect data type, expecting int ", currType.type);

    symbolTable.pushEnvironment();

    if (!symbolTable.exists(node.varName.lexeme)){
      symbolTable.add(node.varName.lexeme, dataType);
    }
    else{
      symbolTable.get(node.varName.lexeme).type.tokenType = TokenType.INT_TYPE;
      symbolTable.get(node.varName.lexeme).isArray = false;
    }

    for (Stmt s : node.stmts) {
      s.accept(this);
    }
    symbolTable.popEnvironment();
  }

  public void visit(IfStmt node) {
    node.condition.accept(this);
    if (!currType.type.tokenType.equals(TokenType.BOOL_TYPE) || currType.isArray)
      error(" incorect data type, expecting boolean ", currType.type);

    symbolTable.pushEnvironment();
    for (Stmt s : node.ifStmts) {
      s.accept(this);
    }
    symbolTable.popEnvironment();

    if (node.elseIf.isPresent()){
      node.elseIf.get().accept(this);
    }

    symbolTable.pushEnvironment();
    if (node.elseStmts.isPresent()) {
      for (Stmt s : node.elseStmts.get()) {
        s.accept(this);
      }
    }
    symbolTable.popEnvironment();
  }

  // expressions
  public void visit(BasicExpr node) {
    node.rvalue.accept( this );
  }

  public void visit(UnaryExpr node) {
    node.expr.accept(this) ;
    if ( node.unaryOp.tokenType.equals(TokenType.NOT) ) // not is the only choice
      if (!currType.type.tokenType.equals(TokenType.BOOL_TYPE) || currType.isArray )
        error (" expecting boolean expression ", currType.type);
  }

  public void visit(BinaryExpr node) {
//    DataType dataType = new DataType();

    DataType lhsType = new DataType();
    node.lhs.accept(this);
    lhsType.type = new Token(currType.type);
    lhsType.isArray = currType.isArray;

    DataType rhsType = new DataType();
    node.rhs.accept(this);
    rhsType.type = new Token(currType.type);
    rhsType.isArray = currType.isArray;

    String op = node.binaryOp.lexeme;

    if (op.equals("==") || op.equals("!=")){
      if (
              !lhsType.type.tokenType.equals(rhsType.type.tokenType) &&
                      !lhsType.type.tokenType.equals(TokenType.VOID_TYPE) &&
                      !rhsType.type.tokenType.equals(TokenType.VOID_TYPE))
        error(" incompatable types ", lhsType.type);

      DataType dataType = new DataType();
      dataType.type = new Token(lhsType.type);
      dataType.type.tokenType = TokenType.BOOL_TYPE;
      dataType.isArray = false;
      currType = dataType;
    }
    else if (op.equals("<") || op.equals("<=") || op.equals(">") || op.equals(">=")){
      if (lhsType.isArray || rhsType.isArray)
        error(" compaarables can not be lists ", lhsType.type);
      if(!lhsType.type.tokenType.equals(rhsType.type.tokenType))
        error(" Unmatched types ", lhsType.type);
      if (!(lhsType.type.tokenType.equals(TokenType.INT_TYPE)
              || lhsType.type.tokenType.equals(TokenType.DOUBLE_TYPE)
              || lhsType.type.tokenType.equals(TokenType.STRING_TYPE)))
        error(" expecting int, double or string expression ", lhsType.type);

      DataType dataType = new DataType();
      dataType.type = new Token(lhsType.type);
      dataType.type.tokenType = TokenType.BOOL_TYPE;
      dataType.isArray = false;
      currType = dataType;
    }
    else if (op.equals("+") || op.equals("-") || op.equals("/") || op.equals("*")){
      if (lhsType.isArray || rhsType.isArray)
        error(" compaarables can not be lists ", lhsType.type);
      if (lhsType.type.tokenType.equals(TokenType.STRING_TYPE)
              && rhsType.type.tokenType.equals(TokenType.STRING_TYPE)){
        if (!op.equals("+"))
          error(" unexpected opperator ", lhsType.type);
        currType = lhsType;
      }
      else {
        if (!lhsType.type.tokenType.equals(rhsType.type.tokenType))
          error(" Unmatched types ", lhsType.type);
        if (!lhsType.type.tokenType.equals(TokenType.INT_TYPE)
                && !lhsType.type.tokenType.equals(TokenType.DOUBLE_TYPE))
          error(" expecting int or double expression ", lhsType.type);
        currType = lhsType;
      }
    }
    else if (op.equals("and") || op.equals("or")){
      if (lhsType.isArray || rhsType.isArray)
        error(" compaarables can not be lists ", lhsType.type);
      if (!lhsType.type.tokenType.equals(TokenType.BOOL_TYPE) || !rhsType.type.tokenType.equals(TokenType.BOOL_TYPE))
        error(" expecting bool ", currType.type);
      currType = lhsType;
    }

  }

  public void visit(CallRValue node) {
    String funName = node.funName.lexeme;
    DataType dataType = new DataType();
    dataType.type = new Token(node.funName);

    // 1. check if function is built in or user defined
    if (!isBuiltInFunction(funName) && !functions.containsKey(funName))
      error(" undefined function ", node.funName);

    // 2. check for built ins
    switch (funName) {
      case "print", "println" -> {
        // ... check the call ( number of args and types ), set return type
        if (!(node.args.size() == 1))
          error(" invalid argument count ", node.funName);

        node.args.get(0).accept(this);
        if (currType.isArray)
          error(" unexpected array expression ", currType.type);
        if (!(currType.type.tokenType.equals(TokenType.BOOL_TYPE)
                || currType.type.tokenType.equals(TokenType.INT_TYPE)
                || currType.type.tokenType.equals(TokenType.DOUBLE_TYPE)
                || currType.type.tokenType.equals(TokenType.STRING_TYPE)
                || currType.type.tokenType.equals(TokenType.VOID_TYPE)))
          error(" unexpected type ", currType.type);

        dataType.type = new Token(currType.type);
        dataType.type.tokenType = TokenType.VOID_TYPE;
        dataType.isArray = false;
      }
      case "readln" -> {
        if (!(node.args.size() == 0))
          error(" invalid argument count ", node.funName);
        dataType.type.tokenType = TokenType.STRING_TYPE;
        dataType.isArray = false;
      }
      case "size" -> {
        if (!(node.args.size() == 1))
          error(" invalid argument count ", node.funName);

        node.args.get(0).accept(this);
//        if (!currType.type.tokenType.equals(TokenType.STRING_TYPE) && currType.type.tokenType.equals(TokenType.STRING_TYPE))
        if (!currType.type.tokenType.equals(TokenType.STRING_TYPE) && !currType.isArray)
          error(" expecting string expression ", currType.type);

        dataType.type.tokenType = TokenType.INT_TYPE;
        dataType.isArray = false;
      }
      case "get" -> {
        if (!(node.args.size() == 2))
          error(" invalid argument count ", node.funName);

        node.args.get(0).accept(this);
        if (!currType.type.tokenType.equals(TokenType.INT_TYPE))
          error(" expecting int expression ", currType.type);

        node.args.get(1).accept(this);
        if (!currType.type.tokenType.equals(TokenType.STRING_TYPE) && !currType.isArray)
          error(" expecting string or list expression ", currType.type);

        dataType.type = new Token(currType.type);
        dataType.isArray = false;
      }
      case "int_val" -> {
        if (!(node.args.size() == 1))
          error(" invalid argument count ", node.funName);

        node.args.get(0).accept(this);
        if (!currType.type.tokenType.equals(TokenType.STRING_TYPE) && !currType.type.tokenType.equals(TokenType.DOUBLE_TYPE))
          error(" invalid expression type ", currType.type);

        dataType.type.tokenType = TokenType.INT_TYPE;
        dataType.isArray = false;
      }
      case "dbl_val" -> {
        if (!(node.args.size() == 1))
          error(" invalid argument count ", node.funName);

        node.args.get(0).accept(this);
        if (!currType.type.tokenType.equals(TokenType.STRING_TYPE) && !currType.type.tokenType.equals(TokenType.INT_TYPE))
          error(" invalid expression type ", currType.type);

        dataType.type.tokenType = TokenType.DOUBLE_TYPE;
        dataType.isArray = false;
      }
      case "str_val" -> {
        if (!(node.args.size() == 1))
          error(" invalid argument count ", node.funName);

        node.args.get(0).accept(this);
        if (!currType.type.tokenType.equals(TokenType.DOUBLE_TYPE) && !currType.type.tokenType.equals(TokenType.INT_TYPE))
          error(" invalid expression type ", currType.type);

        dataType.type.tokenType = TokenType.STRING_TYPE;
        dataType.isArray = false;
      }
      // 3. check signature vs call
      default -> {
        FunDef funDef = functions.get(funName);
        // make sure same number of args as params
        if (funDef.params.size() != node.args.size())
          error(" incorrect number of arguments ", node.funName);

        // check each arg type
        for (int i = 0; i < node.args.size(); ++i) {
          node.args.get(i).accept(this);
          DataType paramType = new DataType();
          paramType.type = new Token(funDef.params.get(i).dataType.type);
          paramType.isArray = funDef.params.get(i).dataType.isArray;

          if ((!paramType.type.tokenType.equals(currType.type.tokenType) || !(paramType.isArray == currType.isArray)) && !currType.type.tokenType.equals(TokenType.VOID_TYPE) ) {
            error(" incorrect argument type ", currType.type);

          }
        }

        // set up return type
        dataType.type = new Token(funDef.returnType.type);
        dataType.isArray = funDef.returnType.isArray;
      }
    }

    currType = dataType;
  }

  //simple values
  public void visit(SimpleRValue node) {
    DataType dataType = new DataType();

    dataType.type = new Token(node.literal);
    dataType.isArray = false;

    if(node.literal.tokenType.equals(TokenType.STRING_VAL))
      dataType.type.tokenType = TokenType.STRING_TYPE;
    else if(node.literal.tokenType.equals(TokenType.INT_VAL))
      dataType.type.tokenType = TokenType.INT_TYPE;
    else if(node.literal.tokenType.equals(TokenType.DOUBLE_VAL))
      dataType.type.tokenType = TokenType.DOUBLE_TYPE;
    else if(node.literal.tokenType.equals(TokenType.BOOL_VAL))
      dataType.type.tokenType = TokenType.BOOL_TYPE;
    else if(node.literal.tokenType.equals(TokenType.NULL_VAL))
      dataType.type.tokenType = TokenType.VOID_TYPE;

    currType = dataType;
  }

  public void visit(NewStructRValue node) {
    DataType dataType = new DataType();
    String strName = node.structName.lexeme;
    // 1. check if function is built in or user defined
    if (!structs.containsKey(strName))
      error(" undefined struct ", node.structName);
      // 2. check for built ins
      // 3. check signature vs call
    else {
      StructDef strDef = structs.get(strName);
      // make sure same number of args as params
      if (node.args.size() != strDef.fields.size())
        error(" too many arguments for this struct ", strDef.structName);
      for (int i = 0; i < node.args.size(); ++i) {
        node.args.get(i).accept(this);
        DataType fieldType = strDef.fields.get(i).dataType;
        if (!currType.type.tokenType.equals(fieldType.type.tokenType) && !currType.type.tokenType.equals(TokenType.VOID_TYPE)) {
          error(" invalid type ", currType.type);
        }
      }
      dataType.type = new Token(strDef.structName);
      dataType.isArray = false;
    }
    currType = dataType;
  }

  public void visit(NewArrayRValue node) {
    DataType dataType = new DataType();
    node.arrayExpr.accept( this );
    if (!currType.type.tokenType.equals(TokenType.INT_TYPE)) {
      error(" invalid type, expecting int ", currType.type);
    }

    if (node.type.tokenType.equals(TokenType.VOID_TYPE))
      error(" invalid type ", node.type);

    dataType.type = new Token(node.type);
    dataType.isArray = true;

    currType = dataType;
  }

  public void visit(VarRValue node) {
    DataType dataType = new DataType();
    for (int i = 0; i < node.path.size(); ++i) {
      Token var = node.path.get(i).varName;

      //first in order
      if (i == 0) {
        if (!symbolTable.exists(var.lexeme))
          error(" not a defined variable ", var);

        dataType.type = new Token(symbolTable.get(var.lexeme).type);
        dataType.isArray = symbolTable.get(var.lexeme).isArray;

        if (node.path.get(i).arrayExpr.isPresent()){
          node.path.get(i).arrayExpr.get().accept(this);
          if (!currType.type.tokenType.equals(TokenType.INT_TYPE) || currType.isArray)
            error(" not valid index ", currType.type);
          if (!dataType.isArray)
            error(" not an array ", var);
          dataType.isArray = false;
        }


      } else {
        // check struct keys
        if (!structs.containsKey(dataType.type.lexeme))
          error(" invalid path ", dataType.type);

        StructDef structDef = structs.get(dataType.type.lexeme);

        // check that the field is in the struct (" a1" in "T")
        if (!isStructField(var.lexeme, structDef))
          error(" called class does not contain field ", structDef.structName);

        dataType.type = new Token(getStructFieldType(var.lexeme, structDef).type);
        dataType.isArray = getStructFieldType(var.lexeme, structDef).isArray;

        if (dataType.isArray && !node.path.get(i).arrayExpr.isPresent())
          error(" a struct array, not a struct ", var);

        if (node.path.get(i).arrayExpr.isPresent()){
          if (!dataType.isArray)
            error(" not an array ", var);
          else
            dataType.isArray = false;
        }
      }

      currType = dataType;
    }
  }
}