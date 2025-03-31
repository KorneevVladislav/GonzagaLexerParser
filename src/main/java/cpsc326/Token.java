/**
 * CPSC 326, Spring 2025
 * Basic class for representing tokens.
 */

package cpsc326;

/**
 * A Token represents a basic meaningful unit of a program, and
 * consists of a type, a lexeme, a line, and a column.
 */
public class Token {

  public TokenType tokenType;  // the token's type
  public String lexeme;        // the token's string representation
  public int line;             // the line the token appears on
  public int column;           // the column the token appears on

  /**
   * Creates a new token object.
   */
  public Token(TokenType tokenType, String lexeme, int line, int column) {
    this.tokenType = tokenType;
    this.lexeme = lexeme;
    this.line = line;
    this.column = column;
  }

  public Token(Token other) {
    this.tokenType = other.tokenType;
    this.lexeme = other.lexeme;
    this.line = other.line;
    this.column = other.column;
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) return true;
    if (obj == null || getClass() != obj.getClass()) return false;
    Token other = (Token) obj;
    return tokenType == other.tokenType &&
            lexeme.equals(other.lexeme);
  }

  /**
   * Pretty prints a token object.
   */
  @Override
  public String toString() {
    return tokenType + " \"" + lexeme + "\" line " + line + " column " + column;
  }
    
}
