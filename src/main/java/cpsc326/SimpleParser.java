/**
 * CPSC 326, Spring 2025
 * The Simple Parser implementation.
 *
 * Vladislav Korneev
 */

package cpsc326;

import java.util.List;


/**
 * Simple recursive descent parser for checking program syntax.
 */ 
public class SimpleParser {

  private Lexer lexer;          // the lexer
  private Token currToken;      // the current token

  /**
   * Create a SimpleParser from the give lexer.
   * @param lexer The lexer for the program to parse.
   */ 
  public SimpleParser(Lexer lexer) {
    this.lexer = lexer;
  }

  /**
   * Run the parser.
   */
  public void parse() {
    advance();
    program();
    eat(TokenType.EOS, "expecting end of file");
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
   * @param targetTokenType The token type to check against.
   */
  private void eat(TokenType targetTokenType, String msg) {
    if (!match(targetTokenType))
      error(msg);
    advance();
  }
  
  /**
   * Helper to check that the current token is a binary operator.
   */
  private boolean isBinOp() {
    return matchAny(List.of(TokenType.PLUS, TokenType.MINUS, TokenType.TIMES,
                            TokenType.DIVIDE, TokenType.AND, TokenType.OR,
                            TokenType.EQUAL, TokenType.LESS, TokenType.GREATER,
                            TokenType.LESS_EQ, TokenType.GREATER_EQ,
                            TokenType.NOT_EQUAL));
  }

  /**
   * Helper to check that the current token is a literal value.
   */
  private boolean isLiteral() {
    return matchAny(List.of(TokenType.INT_VAL, TokenType.DOUBLE_VAL,
                            TokenType.STRING_VAL, TokenType.BOOL_VAL,
                            TokenType.NULL_VAL));
  }

  /**
   * Checks for a valid program.
   */ 
  private void program() {
    if (match(TokenType.STRUCT)) {
      structDef();
      program();
      return;
    }
    else if (match(TokenType.EOS))
      return;
    funDef();
    program();
  }

  /**
   * Checks for a valid struct definition.
   */ 
  private void structDef() {
    eat(TokenType.STRUCT, "struct");
    eat(TokenType.ID, "ID");
    eat(TokenType.LBRACE, "{");
    fields();
    eat(TokenType.RBRACE, "}");
  }

  // Recursive through fields
  private void fields() {
    if (match(TokenType.ID)) {
      field();
      if (match(TokenType.COMMA)) {
        eat(TokenType.COMMA, ",");
        fields();
      }
    }
  }

  // A single field
  private void field() {
    eat(TokenType.ID, "ID");
    eat(TokenType.COLON, ":");
    data_type();
  }

  // Data type aka, int, string. Or a ID base type
  private void data_type() {
    if(match(TokenType.ID))
      advance();
    else if(match(TokenType.LBRACKET))
    {
      advance();
      if (match(TokenType.ID))
        advance();
      else
        base_type();
      eat(TokenType.RBRACKET, "]");
    }
    else
      base_type();
  }

  //Basic types, int, double, etc
  private void base_type() {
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
  }

  /**
   * checks for a valid function definition.
   */ 
  private void funDef()
  {
    return_type();
    eat(TokenType.ID, "ID");
    eat(TokenType.LPAREN, "(");
    params();
    eat(TokenType.RPAREN, ")");
    block();
  }

  //Checks for return from functions
  private void return_type() {
    if (match(TokenType.VOID_TYPE))
      advance();
    else
      data_type();
  }

  //Parameters inside of parantacies on if/for/while/function statements. Recursive through param
  private void params() {
    if (match(TokenType.ID)) {
      param();
      while (match(TokenType.COMMA)) {
        eat(TokenType.COMMA, ",");
        param();
      }
    }
  }

  // Looks at each param
  private void param() {
    eat(TokenType.ID, "ID");
    eat(TokenType.COLON, ":");
    data_type();
  }

  // Block inside of braces {}, recursive through statements
  private void block() {
    eat(TokenType.LBRACE, "{");
    while (!match(TokenType.RBRACE))
      stmt();
    eat(TokenType.RBRACE, "}");
  }

  //a single statement, while, for, etc
  private void stmt() {
    if (match(TokenType.VAR))
      var_stmt();
    else if (match(TokenType.WHILE))
      while_stmt();
    else if (match(TokenType.IF))
      if_stmt();
    else if (match(TokenType.FOR))
      for_stmt();
    else if (match(TokenType.RETURN))
      return_stmt();
    else if (match(TokenType.ID)){
      eat(TokenType.ID, "ID");
      if (match(TokenType.LPAREN))
        fun_call();
      else {
        assign_stmt();
      }
    }
    else
    {
      eat(TokenType.ID, "ID");
    }
  }


  // assign, =, checks both sides
  private void assign_stmt() {
    lvalue();
    eat(TokenType.ASSIGN, "=");
    expr();
  }

  // looks at value in front of assign statement
  private void lvalue() {
    if (match(TokenType.LBRACKET))
    {
      advance();
      expr();
      eat(TokenType.RBRACKET, "]");
    }
    while(match(TokenType.DOT))
    {
      advance();
      eat(TokenType.ID, "ID");
      if (match(TokenType.LBRACKET))
      {
        advance();
        expr();
        eat(TokenType.RBRACKET, "}");
      }
    }
  }

  // return statemnt
  private void return_stmt() {
    eat(TokenType.RETURN, "Return");
    expr();
  }

  //for statemnt, calls a block
  private void for_stmt() {
    eat(TokenType.FOR, "For");
    eat(TokenType.ID, "ID");
    eat(TokenType.FROM, "From");
    expr();
    eat(TokenType.TO, "To");
    expr();
    block();
  }

  // while statement, calls a block
  private void while_stmt() {
    eat(TokenType.WHILE, "While");
    expr();
    block();
  }

  // variable decleration, sees the first part and goes to assign if needed
  private void var_stmt() {
    eat(TokenType.VAR, "Var");
    eat(TokenType.ID, "ID");
    if (match(TokenType.COLON))
    {
      var_type();
      if (match(TokenType.ASSIGN))
        var_init();
    }
    else if (match(TokenType.ASSIGN))
    {
      var_init();
    }
  }

  // the type in var decleration
  private void var_type() {
    eat(TokenType.COLON, ":");
    data_type();
  }

  // an assign checker just for var innit
  private void var_init() {
    eat(TokenType.ASSIGN, "=");
    expr();
  }

  //if statement, calls block for if and else if
  private void if_stmt() {
    eat(TokenType.IF, "If");
    expr();
    block();
    if (match(TokenType.ELSE))
    {
      advance();
      if (match(TokenType.IF))
        if_stmt();
      else
        block();
    }
  }

  // math expressions or just ids or literals
  private void expr() {
    if(match(TokenType.NOT))
    {
      advance();
      expr();
    }
    else if(match(TokenType.LPAREN))
    {
      advance();
      expr();
      eat(TokenType.RPAREN, ")");
    }
    else
      rvalue();
    if (isBinOp()) {
      bin_op();
      expr();
    }
  }

  // is it -, +, / etc
  private void bin_op() {
    advance();
  }

  // a value in an expression
  private void rvalue() {
    if (isLiteral())
      advance();
    else if (match(TokenType.NEW))
      new_rvalue();
    else if (match(TokenType.ID)){
      eat(TokenType.ID, "ID");
      if(match(TokenType.LPAREN))
        fun_call();
      else
        var_rvalue();
    }
    else
    {
      eat(TokenType.ID, "ID");
    }
  }

  // new object decleration
  private void new_rvalue(){
    eat(TokenType.NEW, "New");
    if (match(TokenType.ID))
    {
      advance();
      if (match(TokenType.LPAREN))
      {
        advance();
        args();
        eat(TokenType.RPAREN, ")");
      }
      else if(match(TokenType.LBRACKET))
      {
        advance();
        expr();
        eat(TokenType.RBRACKET, "]");
      }
    }
    else {
      base_type();
      eat(TokenType.LBRACKET, "[");
      expr();
      eat(TokenType.RBRACKET, "]");
    }
  }

  // variable value, for variables and objects
  private void var_rvalue() {
    if (match(TokenType.LBRACKET))
    {
      advance();
      expr();
      eat(TokenType.RBRACKET, "]");
    }
    while (match(TokenType.DOT)) {
      advance();
      eat(TokenType.ID, "ID");
      if (match(TokenType.LBRACKET)) {
        advance();
        expr();
        eat(TokenType.RBRACKET, "]");
      }
    }
  }

  //call to function, ID already checked for
  private void fun_call() {
    eat(TokenType.LPAREN, "(");
    args();
    eat(TokenType.RPAREN, ")");
  }

  // arguments in a function calls and new functions
  private void args() {
    if (match(TokenType.RPAREN))
    {
      return;
    }
    expr();
    while (match(TokenType.COMMA))
    {
      advance();
      expr();
    }
  }
}
