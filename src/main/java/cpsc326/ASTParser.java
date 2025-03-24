/**
 * CPSC 326, Spring 2025
 * The AST Parser implementation.
 *
 * PUT YOUR NAME HERE IN PLACE OF THIS TEXT
 */

package cpsc326;

import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
  

/**
 * Simple recursive descent parser for checking program syntax.
 */ 
public class ASTParser {

  private Lexer lexer;          // the lexer
  private Token currToken;      // the current token

  /**
   * Create a SimpleParser from the give lexer.
   * @param lexer The lexer for the program to parse.
   */ 
  public ASTParser(Lexer lexer) {
    this.lexer = lexer;
  }

  /**
   * Run the parser.
   */
  public Program parse() {
    advance();
    Program p = program();
    PrintVisitor visitor = new PrintVisitor();
    p.accept(visitor);
    eat(TokenType.EOS, "expecting end of file");
    return p;
  }

  /**
   * Generate and throw a mypl parser exception.
   * @param msg The error message.
   */
  private void error(String msg) {
    String lexeme = currToken.lexeme;
    int line = currToken.line;
    int column = currToken.column;
    String s = "[%d,%d] %s found '%s'";
    MyPLException.parseError(String.format(s, line, column, msg, lexeme));
  }

  /**
   * Move to the next lexer token, skipping comments.
   */
  private void advance() {
    currToken = lexer.nextToken();
    while (match(TokenType.COMMENT))
      currToken = lexer.nextToken();
  }

  /**
   * Checks that the current token has the given token type.
   * @param targetTokenType The token type to check against.
   * @return True if the types match, false otherwise.
   */
  private boolean match(TokenType targetTokenType) {
    return currToken.tokenType == targetTokenType; 
  }

  /**
   * Checks that the current token is contained in the given list of
   * token types.
   * @param targetTokenTypes The token types ot check against.
   * @return True if the current type is in the given list, false
   * otherwise.
   */
  private boolean matchAny(List<TokenType> targetTokenTypes) {
    return targetTokenTypes.contains(currToken.tokenType);
  }

  /**
   * Advance to next token if current token matches the given token type.
   * @param targetType The token type to check against.
   */
  private void eat(TokenType targetTokenType, String msg) {
    if (!match(targetTokenType))
      error(msg);
    advance();
  }

  /**
   * Check if the current token is an allowed binary operator
   */
  private boolean isBinOp() {
    return matchAny(List.of(TokenType.PLUS, TokenType.MINUS, TokenType.TIMES,
                            TokenType.DIVIDE, TokenType.AND, TokenType.OR,
                            TokenType.EQUAL, TokenType.LESS, TokenType.GREATER,
                            TokenType.LESS_EQ, TokenType.GREATER_EQ,
                            TokenType.NOT_EQUAL));
  }

  /**
   * Check if the current token is a literal value
   */
  private boolean isLiteral() {
    return matchAny(List.of(TokenType.INT_VAL, TokenType.DOUBLE_VAL,
                            TokenType.STRING_VAL, TokenType.BOOL_VAL,
                            TokenType.NULL_VAL));
  }

  /**
   * Parse the program
   * @return the corresponding Program AST object
   */
  private Program program() {
    Program program = new Program();
    while (!match(TokenType.EOS))
    {
      if (match(TokenType.STRUCT)) {
        program.structs.add(structDef());
        continue;
      }

      program.functions.add(funDef());
    }
    return program;
  }

  /**
   * Checks for a valid struct definition.
   */
  private StructDef structDef() {
    StructDef structDef = new StructDef();
    eat(TokenType.STRUCT, "struct");
    structDef.structName = currToken;
    eat(TokenType.ID, "ID");
    eat(TokenType.LBRACE, "{");
    structDef.fields = fields();
    eat(TokenType.RBRACE, "}");
    return structDef;
  }

  // Recursive through fields
  private List<VarDef> fields() {
    List<VarDef> varDefs = new ArrayList<>();
    if (match(TokenType.ID)) {
      varDefs.add(field());
      if (match(TokenType.COMMA)) {
        eat(TokenType.COMMA, ",");
        if (match(TokenType.ID))
          varDefs.addAll(fields());
        else
          eat(TokenType.ID, "ID");
      }
      else if (match(TokenType.RBRACE)) {
        return varDefs;
      }
      else{
        eat(TokenType.ID, "ID");
      }
    }
    return varDefs;
  }

  // A single field
  private VarDef field() {
    VarDef varDef = new VarDef();
    varDef.varName = currToken;
    eat(TokenType.ID, "ID");
    eat(TokenType.COLON, ":");
    varDef.dataType = data_type();
    return varDef;
  }

  // Data type aka, int, string. Or a ID base type
  private DataType data_type() {
    DataType dataType = new DataType();
    dataType.isArray = false;
    if(match(TokenType.ID)) {
      dataType.type = currToken;
      advance();
    }
    else if(match(TokenType.LBRACKET))
    {
      dataType.isArray = true;
      advance();
      if (match(TokenType.ID)) {
        dataType.type = currToken;
        advance();
      }
      else
        dataType.type = base_type();
      eat(TokenType.RBRACKET, "]");
    }
    else {
      dataType.type = base_type();
    }
    return dataType;
  }

  //Basic types, int, double, etc
  private Token base_type() {
    Token baseType = currToken;
    if (match(TokenType.INT_TYPE))
      advance();
    else if (match(TokenType.DOUBLE_TYPE))
      advance();
    else if (match(TokenType.STRING_TYPE))
      advance();
    else if (match(TokenType.BOOL_TYPE))
      advance();
    else
      eat(TokenType.INT_VAL, "Base Type");
    return baseType;
  }

  /**
   * checks for a valid function definition.
   */
  private FunDef funDef()
  {
    FunDef funDef = new FunDef();

    funDef.returnType = return_type();
    funDef.funName = currToken;
    eat(TokenType.ID, "ID");
    eat(TokenType.LPAREN, "(");
    funDef.params = params();
    eat(TokenType.RPAREN, ")");
    funDef.stmts = block();
    return funDef;
  }

  //Checks for return from functions
  private DataType return_type() {
    if (match(TokenType.VOID_TYPE)) {
      DataType dataType = new DataType();
      dataType.isArray = false;
      dataType.type = currToken;
      advance();
      return dataType;
    }
    else
      return data_type();
  }

  //Parameters inside of parantacies on if/for/while/function statements. Recursive through param
  private List<VarDef> params() {
    List<VarDef> params = new ArrayList<>();
    if (match(TokenType.ID)) {
      params.add(param());
      while (match(TokenType.COMMA)) {
        eat(TokenType.COMMA, ",");
        params.add(param());
      }
    }
    return params;
  }

  // Looks at each param
  private VarDef param() {
    VarDef varDef = new VarDef();
    varDef.varName = currToken;
    eat(TokenType.ID, "ID");
    eat(TokenType.COLON, ":");
    varDef.dataType = data_type();
    return varDef;
  }

  // Block inside of braces {}, recursive through statements
  private List<Stmt> block() {
    List<Stmt> stmts = new ArrayList<>();
    eat(TokenType.LBRACE, "{");
    while (!match(TokenType.RBRACE))
      stmts.add(stmt());
    eat(TokenType.RBRACE, "}");
    return stmts;
  }

  //a single statement, while, for, etc
  private Stmt stmt() {
    if (match(TokenType.VAR))
      return var_stmt();
    else if (match(TokenType.WHILE))
      return while_stmt();
    else if (match(TokenType.IF))
      return if_stmt();
    else if (match(TokenType.FOR))
      return for_stmt();
    else if (match(TokenType.RETURN))
      return return_stmt();
    else if (match(TokenType.ID)){
      Token id = currToken;
      eat(TokenType.ID, "ID");
      if (match(TokenType.LPAREN)) {
        CallRValue callRValue = new CallRValue();
        callRValue.funName = id;
        callRValue.args = fun_call();
        return callRValue;
      }
      else {
        AssignStmt assignStmt = assign_stmt();
        assignStmt.lvalue.get(0).varName = id;
        return assignStmt;
      }
    }
    else
    {
      eat(TokenType.ID, "ID");
    }
    return null;
  }


  // assign, =, checks both sides
  private AssignStmt assign_stmt() {
    AssignStmt assignStmt = new AssignStmt();
    assignStmt.lvalue = lvalue();
    eat(TokenType.ASSIGN, "=");
    assignStmt.expr = expr();
    return assignStmt;
  }

  // looks at value in front of assign statement
  private List<VarRef> lvalue() {
    List<VarRef> lvalue = new ArrayList<>();
    VarRef varRef = new VarRef();
    if (match(TokenType.LBRACKET))
    {
      advance();
      varRef.arrayExpr = Optional.of(expr());
      eat(TokenType.RBRACKET, "]");
    }
    lvalue.add(varRef);
    while(match(TokenType.DOT))
    {
      varRef = new VarRef();
      advance();
      varRef.varName = currToken;
      eat(TokenType.ID, "ID");
      if (match(TokenType.LBRACKET))
      {
        advance();
        varRef.arrayExpr = Optional.of(expr());
        eat(TokenType.RBRACKET, "}");
      }
      lvalue.add(varRef);
    }
    return lvalue;
  }

  // return statemnt
  private ReturnStmt return_stmt() {
    ReturnStmt returnStmt = new ReturnStmt();
    eat(TokenType.RETURN, "Return");
    returnStmt.expr = expr();
    return returnStmt;
  }

  //for statemnt, calls a block
  private ForStmt for_stmt() {
    ForStmt forStmt = new ForStmt();
    eat(TokenType.FOR, "For");
    forStmt.varName = currToken;
    eat(TokenType.ID, "ID");
    eat(TokenType.FROM, "From");
    forStmt.fromExpr = expr();
    eat(TokenType.TO, "To");
    forStmt.toExpr = expr();
    forStmt.stmts = block();
    return forStmt;
  }

  // while statement, calls a block
  private WhileStmt while_stmt() {
    WhileStmt whileStmt = new WhileStmt();
    eat(TokenType.WHILE, "While");
    whileStmt.condition = expr();
    whileStmt.stmts = block();
    return whileStmt;
  }

  // variable decleration, sees the first part and goes to assign if needed
  private VarStmt var_stmt() {
    VarStmt varStmt = new VarStmt();
    eat(TokenType.VAR, "Var");
    varStmt.varName = currToken;
    eat(TokenType.ID, "ID");
    if (match(TokenType.COLON))
    {
      varStmt.dataType = Optional.of(var_type());
      if (match(TokenType.ASSIGN))
        varStmt.expr = Optional.of(var_init());
    }
    else if (match(TokenType.ASSIGN))
    {
      varStmt.expr = Optional.of(var_init());
    }
    return varStmt;
  }

  // the type in var decleration
  private DataType var_type() {
    eat(TokenType.COLON, ":");
    return data_type();
  }

  // an assign checker just for var innit
  private Expr var_init() {
    eat(TokenType.ASSIGN, "=");
    return expr();
  }

  //if statement, calls block for if and else if
  private IfStmt if_stmt() {
    IfStmt ifStmt = new IfStmt();
    eat(TokenType.IF, "If");
    ifStmt.condition = expr();
    ifStmt.ifStmts = block();
    if (match(TokenType.ELSE))
    {
      advance();
      if (match(TokenType.IF)) {
          ifStmt.elseIf = Optional.of(if_stmt());
      } else
        ifStmt.elseStmts = Optional.of(block());
    }
    return ifStmt;
  }

  // math expressions or just ids or literals
  private Expr expr() {
    Expr expr;
    if (match(TokenType.NOT))
    {
      UnaryExpr unaryExpr = new UnaryExpr();
      unaryExpr.unaryOp = currToken;
      advance();
      unaryExpr.expr = expr();
      expr = unaryExpr;
    }
    else if(match(TokenType.LPAREN))
    {
      advance();
      expr = expr();
      eat(TokenType.RPAREN, ")");
    }
    else {
      BasicExpr basicExpr = new BasicExpr();
      basicExpr.rvalue = rvalue();
      expr = basicExpr;
    }
    if (isBinOp()) {
      BinaryExpr binaryExpr = new BinaryExpr();
      binaryExpr.lhs = expr;
      binaryExpr.binaryOp = bin_op();
      binaryExpr.rhs = expr();
      expr = binaryExpr;
    }
    return expr;
  }

  // is it -, +, / etc
  private Token bin_op() {
    Token token = currToken;
    advance();
    return token;
  }

  // a value in an expression
  private RValue rvalue() {
    RValue rvalue;
    if (isLiteral()) {
      SimpleRValue simpleRValue = new SimpleRValue();
      simpleRValue.literal = currToken;
      advance();
      rvalue = simpleRValue;
      return rvalue;
    }
    else if (match(TokenType.NEW)) {
      NewRValue newRValue = new_rvalue();
      rvalue = newRValue;
      return rvalue;
    }
    else if (match(TokenType.ID)){
      Token id = currToken;
      eat(TokenType.ID, "ID");
      if(match(TokenType.LPAREN)) {
        CallRValue callRValue = new CallRValue();
        callRValue.funName = id;
        callRValue.args = fun_call();
        rvalue = callRValue;
      }
      else {
        VarRValue varRValue = new VarRValue();
        varRValue.path = var_rvalue();
        varRValue.path.get(0).varName = id;
        rvalue = varRValue;
      }
      return rvalue;
    }
    else
    {
      eat(TokenType.ID, "ID");
    }
    return null;
  }

  // new object decleration
  private NewRValue new_rvalue(){
    eat(TokenType.NEW, "New");
    if (match(TokenType.ID))
    {
      Token newValID = currToken;
      advance();
      if (match(TokenType.LPAREN))
      {
        NewStructRValue newStructRValue = new NewStructRValue();
        newStructRValue.structName = newValID;
        advance();
        newStructRValue.args = args();
        eat(TokenType.RPAREN, ")");
        return newStructRValue;
      }
      else if(match(TokenType.LBRACKET))
      {
        NewArrayRValue newArrayRValue = new NewArrayRValue();
        newArrayRValue.type = newValID;
        advance();
        newArrayRValue.arrayExpr = expr();
        eat(TokenType.RBRACKET, "]");
        return newArrayRValue;
      }
      return null;
    }
    else {
      NewArrayRValue newArrayRValue = new NewArrayRValue();
      newArrayRValue.type = base_type();
      eat(TokenType.LBRACKET, "[");
      newArrayRValue.arrayExpr = expr();
      eat(TokenType.RBRACKET, "]");
      return newArrayRValue;
    }
  }

  // variable value, for variables and objects
  private List<VarRef> var_rvalue() {
    List<VarRef> vars = new ArrayList<>();
    VarRef varRef = new VarRef();
    if (match(TokenType.LBRACKET))
    {
      advance();
      varRef.arrayExpr = Optional.of(expr());
      eat(TokenType.RBRACKET, "]");
    }
    vars.add(varRef);
    while (match(TokenType.DOT)) {
      varRef = new VarRef();
      advance();
      varRef.varName = currToken;
      eat(TokenType.ID, "ID");
      if (match(TokenType.LBRACKET)) {
        advance();
        varRef.arrayExpr = Optional.of(expr());
        eat(TokenType.RBRACKET, "]");
      }
      vars.add(varRef);
    }
    return vars;
  }

  //call to function, ID already checked for
  private List<Expr> fun_call() {
    List<Expr> exprs;
    eat(TokenType.LPAREN, "(");
    exprs = args();
    eat(TokenType.RPAREN, ")");
    return exprs;
  }

  // arguments in a function calls and new functions
  private List<Expr> args() {
    List<Expr> args = new ArrayList<>();
    if (match(TokenType.RPAREN))
    {
      return args;
    }
    Expr arg = expr();
    args.add(arg);
    while (match(TokenType.COMMA))
    {
      advance();
      arg = expr();
      args.add(arg);
    }
    return args;
  }
}
