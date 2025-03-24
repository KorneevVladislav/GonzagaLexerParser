/**
 * CPSC 326, Spring 2025
 * Pretty print visitor.
 *
 * PUT YOUR NAME HERE IN PLACE OF THIS TEXT 
 */


package cpsc326;

import java.lang.reflect.Field;
import java.util.Optional;

public class PrintVisitor implements Visitor {

  private int indent = 0;

  /**
   * Prints message without ending newline
   */
  private void write(String s) {
    System.out.print(s);
  }

  /**
   * Increase the indent level by one
   */
  private void incIndent() {
    indent++;
  }

  /**
   * Decrease the indent level by one
   */
  private void decIndent() {
    indent--;
  }
  
  /**
   * Print an initial indent string
   */
  private String indent() {
    return "  ".repeat(indent);
  }

  /**
   * Prints a newline
   */
  private void newline() {
    System.out.println();
  }
  
  /**
   * Prints the program
   */
  public void visit(Program node) {
    // always one blank line at the "top"
    newline();
    for (StructDef s : node.structs)
      s.accept(this);
    for (FunDef f : node.functions)
      f.accept(this);
  }

  // Fun Def, returnType funName (List<VarDef> params) { List<Stmt> stmts }
  public void visit(FunDef node){
    System.out.print(indent());
    node.returnType.accept(this);
    System.out.print(" ");
    System.out.print(node.funName.lexeme);

    System.out.print("(");
    for (VarDef v : node.params) {
      if (v != node.params.get(0))
        System.out.print(", ");
      v.accept(this);
    }
    System.out.println("){");
    incIndent();
    for (Stmt v : node.stmts) {
      System.out.print(indent());
      v.accept(this);
      newline();
    }
    decIndent();
    newline();
    System.out.println(indent() + "}");
    newline();
  }

  // Struct Def, structName { List<VarDef> fields }
  public void visit(StructDef node){
    System.out.print(indent());
    System.out.print("struct ");
    System.out.print(node.structName.lexeme);
    System.out.print("{");
    newline();
    incIndent();
    for (VarDef v : node.fields) {
      System.out.print(indent());
      v.accept(this);
    }
    decIndent();
    System.out.print(indent() + "}");
    newline();

  }

  // DataType, type or [type]
  public void visit(DataType node){
    if(node.isArray)
      System.out.print("[");
    System.out.print(node.type.lexeme);
    if(node.isArray)
      System.out.print("]");
  }

  // VarDef, varName : dataType
  public void visit(VarDef node){
    System.out.print(node.varName.lexeme);
    System.out.print(" : ");
    node.dataType.accept(this);
  }

  // statements

  // ReturnStmt, return expr
  public void visit(ReturnStmt node){
    System.out.print("return ");
    node.expr.accept(this);
    newline();
  }

  // VarStmt, var varName (: dataType | null)( = expr | null)
  public void visit(VarStmt node){
    System.out.print("var ");
    System.out.print(node.varName.lexeme);
    System.out.print(" ");
    if (node.dataType.isPresent()) {
        System.out.print(" : ");
        node.dataType.get().accept(this);
    }
    if (node.expr.isPresent()) {
      System.out.print(" = ");
      node.expr.get().accept(this);
    }
    System.out.print(" ");
  }

  // AssignStmt, List<VarRef> lvalues ([arrayExpr] | null) = expr
  public void visit(AssignStmt node){
    for (VarRef r : node.lvalue){
      if (r != node.lvalue.get(0))
        System.out.print(".");
      System.out.print(r.varName.lexeme);
      if(r.arrayExpr.isPresent()){
        System.out.print("[");
        r.arrayExpr.get().accept(this);
        System.out.print("]");
      }
    }
    System.out.print(" = ");
    node.expr.accept(this);

  }

  // WhileStmt, while condition { List<Stmts> stmts }
  public void visit(WhileStmt node){
    System.out.print("while ");
    node.condition.accept(this);
    System.out.println("{");
    incIndent();
    for (Stmt v : node.stmts) {
      System.out.print(indent());
      v.accept(this);
      newline();
    }
    decIndent();
    newline();
    System.out.print(indent());
    System.out.println("}");
  }

  // ForStmt, for varName from fromExpr to toExpr { List<Stmts> stmts }
  public void visit(ForStmt node){
    System.out.print("for ");
    System.out.print(node.varName.lexeme);
    System.out.print(" from ");
    node.fromExpr.accept(this);
    System.out.print(" to ");
    node.toExpr.accept(this);
    System.out.println("{");
    incIndent();
    for (Stmt v : node.stmts) {
      System.out.print(indent());
      v.accept(this);
      newline();
    }
    decIndent();
    newline();
    System.out.print(indent());
    System.out.println("}");
  }

  // IfStmt, if condition { List<Stmts> stmts } (else (elseIf | null) { List<Stmts> stmts } | null)
  public void visit(IfStmt node){
    System.out.print("if ");
    node.condition.accept(this);
    System.out.println("{");
    incIndent();
    for(Stmt s : node.ifStmts){
      System.out.print(indent());
      s.accept(this);
      newline();
    }
    decIndent();
    System.out.print(indent() + "}");
    if (node.elseIf.isPresent()) {
      newline();
      System.out.print(indent());
      System.out.print("else ");
      node.elseIf.get().accept(this);
      newline();
    }
    if (node.elseStmts.isPresent()) {
      newline();
      System.out.print(indent());
      System.out.print("else {");
      newline();
      incIndent();
      for (Stmt s : node.elseStmts.get()){
        System.out.print(indent());
        s.accept(this);
        newline();
      }
      decIndent();
      System.out.print(indent() + "}");
    }
  }

  // expressions
  public void visit(BasicExpr node){
    node.rvalue.accept(this);
  }

  // UnaryExpr, (unaryOp expr)
  public void visit(UnaryExpr node){
    System.out.print("(");
    System.out.print(node.unaryOp.lexeme);
    System.out.print(" ");
    node.expr.accept(this);
    System.out.print(")");
  }

  // BinaryExpr, (lhs binaryOp rhs)
  public void visit(BinaryExpr node){
    System.out.print("(");
    node.lhs.accept(this);
    System.out.print(" ");
    System.out.print(node.binaryOp.lexeme);
    System.out.print(" ");
    node.rhs.accept(this);
    System.out.print(")");
  }

  // CallRValue, (funName(ist<Expr> args))
  public void visit(CallRValue node){
    System.out.print(node.funName.lexeme);
    System.out.print("(");
    for (Expr v : node.args){
      if (v != node.args.get(0))
        System.out.print(", ");
      v.accept(this);

    }
    System.out.print(")");
  }

  //SimpleRValue, literal
  public void visit(SimpleRValue node){
    System.out.print(node.literal.lexeme);
  }

  // NewStructRValue, new structName (List<Expr> args)
  public void visit(NewStructRValue node){
    System.out.print("new ");
    System.out.print(node.structName.lexeme);
    System.out.print("(");
    for (Expr s : node.args){
      if (s != node.args.get(0))
        System.out.print(", ");
      s.accept(this);
    }
    System.out.print(")");
  }

  //NewArrayRValue, type [arrayExpr]
  public void visit(NewArrayRValue node){
    System.out.print(node.type.lexeme);
    System.out.print("[");
    node.arrayExpr.accept(this);
    System.out.print("]");
  }

  //VarRValue, List<VarRef> path
  public void visit(VarRValue node){
    for (VarRef v : node.path){
      if (v != node.path.get(0))
        System.out.print(".");
      System.out.print(v.varName.lexeme);
    }
  }

  // Use the above helper functions to write, deal with indentation,
  // and print newlines as part of your visit functions.

  
}
