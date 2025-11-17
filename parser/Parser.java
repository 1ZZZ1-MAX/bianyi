// Parser.java
package parser;

import java.util.*;
import lexer.*;
import grammar.*;

public class Parser {
    private Lexer lexer;
    private LRTable lrTable;
    private Stack<Integer> stateStack;
    private Stack<Object> valueStack;
    private Token currentToken;
    private StringBuilder output;
    private CFGBlock grammar;
    
    public Parser() {
        this.lexer = Lexer.getInstance();
        this.lrTable = new LRTable();
        this.stateStack = new Stack<>();
        this.valueStack = new Stack<>();
        this.output = new StringBuilder();
        this.grammar = new CFGBlock();
        this.grammar.init();
    }
    
    public void init(String sourceCode) {
        lexer.init(sourceCode);
        stateStack.clear();
        valueStack.clear();
        stateStack.push(0);
        currentToken = lexer.nextToken();
        output.setLength(0);
    }
    
public String parse() {
    buildCompleteLRTable();
    
    int step = 0;
    while (true) {
        step++;
        if (step > 1000) { // 防止死循环
            return "Parse timeout - possible infinite loop\nCurrent state: " + stateStack.peek();
        }
        
        int currentState = stateStack.peek();
        SymbolType currentSymbol = currentToken == null ? SymbolType.EOF : currentToken.getType();
        
        System.out.println("Step " + step + ": state=" + currentState + ", symbol=" + currentSymbol);
        
        LRTableEntry entry = lrTable.get(currentState, currentSymbol);
        
        if (entry == null) {
            return "Syntax error at line " + (currentToken != null ? currentToken.getLine() : "unknown") + 
                   ", unexpected token: " + (currentToken != null ? currentToken.getLexeme() : "EOF") +
                   "\nCurrent state: " + currentState;
        }
        
        if (entry.getAction() == 's') {
            // Shift操作
            stateStack.push(entry.getState());
            valueStack.push(currentToken);
            
            // 输出终结符
            output.append(currentToken.getType().toString())
                  .append(" ")
                  .append(currentToken.getLexeme())
                  .append("\n");
            System.out.println("Shift: " + currentToken.getType() + " -> state " + entry.getState());
            
            currentToken = lexer.nextToken();
        } 
        else if (entry.getAction() == 'r') {
            // Reduce操作
            int productionIndex = entry.getState();
            Production production = getProduction(productionIndex);
            
            System.out.println("Reduce: production " + productionIndex + " -> " + production.getLeft() + 
                             ", right size: " + production.getRight().size());
            
            // 弹出右部符号 - 添加栈空检查
            int popCount = 0;
            for (int i = 0; i < production.getRight().size(); i++) {
                if (!production.getRight().get(i).isEpsilon()) {
                    if (stateStack.isEmpty()) {
                        return "Stack underflow during reduce operation. Trying to pop " + 
                               (production.getRight().size() - i) + " more but stack is empty";
                    }
                    stateStack.pop();
                    valueStack.pop();
                    popCount++;
                }
            }
            System.out.println("Popped " + popCount + " elements from stack");
            
            // 检查规约后栈是否为空
            if (stateStack.isEmpty()) {
                return "Stack empty after reduce operation for production: " + production.getLeft();
            }
            
            // 输出非终结符
            if (production.getLeft().isNonTerminal()) {
                // 根据产生式索引决定是否输出非终结符
                switch (productionIndex) {
                    case 0: // CompUnit -> Block
                    case 1: // Block -> LBRACE BlockItemList RBRACE
                    case 4: // BlockItem -> VarDecl
                    case 5: // BlockItem -> Stmt
                        output.append(production.getLeft().toString()).append("\n");
                        break;
                    case 2: // BlockItemList -> BlockItem
                    case 3: // BlockItemList -> BlockItemList BlockItem
                        // 不输出BlockItemList
                        break;
                    default:
                        // 对于表达式类的产生式和其他非终结符，输出左部非终结符
                        SymbolType left = production.getLeft();
                        if (left == SymbolType.Exp || 
                            left == SymbolType.Cond ||
                            left == SymbolType.PrimaryExp ||
                            left == SymbolType.UnaryExp ||
                            left == SymbolType.MulExp ||
                            left == SymbolType.AddExp ||
                            left == SymbolType.RelExp ||
                            left == SymbolType.EqExp ||
                            left == SymbolType.LAndExp ||
                            left == SymbolType.LOrExp ||
                            left == SymbolType.ExpList) {
                            output.append(production.getLeft().toString()).append("\n");
                        }
                        break;
                }
            }
            
            // 将左部符号入栈
            valueStack.push(production.getLeft());
            
            // Goto操作
            int topState = stateStack.peek();
            LRTableEntry gotoEntry = lrTable.get(topState, production.getLeft());
            if (gotoEntry != null && gotoEntry.getAction() == 'g') {
                stateStack.push(gotoEntry.getState());
                System.out.println("Goto: state " + topState + " -> " + gotoEntry.getState());
            } else {
                return "Goto error in state " + topState + " for symbol " + production.getLeft() +
                       "\nAvailable entries in state " + topState + ": " + getAvailableEntries(topState);
            }
        } 
        else if (entry.getAction() == 'a') {
            // Accept
            output.append("<CompUnit>\n");
            System.out.println("Accept!");
            break;
        }
        
        System.out.println("Stack size: " + stateStack.size() + ", top: " + stateStack.peek());
    }
    
    return output.toString();
}

// 添加辅助方法查看可用条目
private String getAvailableEntries(int state) {
    StringBuilder sb = new StringBuilder();
    sb.append("State ").append(state).append(" available transitions: ");
    
    boolean hasEntries = false;
    // 遍历该状态下的所有条目
    for (SymbolType symbol : SymbolType.values()) {
        LRTableEntry entry = lrTable.get(state, symbol);
        if (entry != null) {
            if (hasEntries) {
                sb.append(", ");
            } else {
                hasEntries = true;
            }
            sb.append(symbol.toString())
              .append("->")
              .append(entry.getAction())
              .append(entry.getState());
        }
    }
    
    if (!hasEntries) {
        sb.append("no valid transitions");
    }
    
    return sb.toString();
}
    
    private Production getProduction(int index) {
        if (grammar == null) {
            throw new IllegalStateException("Grammar not initialized");
        }
        Production production = grammar.getProduction(index);
        if (production == null) {
            throw new IllegalArgumentException("No production found for index: " + index);
        }
        return production;
    }
    
private void buildCompleteLRTable() {
    // 构建完整的LR(1)分析表
    
    // State 0
    addItem(0, SymbolType.LBRACE, 's', 1);
    addItem(0, SymbolType.Block, 'g', 2);
    addItem(0, SymbolType.CompUnit, 'g', 3);
    
    // State 1
    addItem(1, SymbolType.RBRACE, 'r', 3); // BlockItemList -> EPSILON
    addItem(1, SymbolType.IDENFR, 's', 4);
    addItem(1, SymbolType.PRINTFTK, 's', 5);
    addItem(1, SymbolType.IFTK, 's', 6);
    addItem(1, SymbolType.BlockItem, 'g', 7);
    addItem(1, SymbolType.BlockItemList, 'g', 8);
    addItem(1, SymbolType.Stmt, 'g', 9);
    
    // State 2
    addItem(2, SymbolType.EOF, 'a', 0);
    
    // State 3
    addItem(3, SymbolType.EOF, 'a', 0);
    
    // State 4
    addItem(4, SymbolType.ASSIGN, 's', 11);
    addItem(4, SymbolType.LPARENT, 's', 12); // 可能是函数调用
    addItem(4, SymbolType.SEMICN, 'r', 9); // VarDef -> IDENFR
    
    // State 5
    addItem(5, SymbolType.LPARENT, 's', 13);
    addItem(5, SymbolType.PRINTFTK, 's', 5); // 添加对PRINTFTK的处理
    
    // State 6
    addItem(6, SymbolType.LPARENT, 's', 14);
    
    // State 7
    addItem(7, SymbolType.RBRACE, 'r', 2); // BlockItemList -> BlockItem
    addItem(7, SymbolType.PRINTFTK, 's', 5);
    addItem(7, SymbolType.IFTK, 's', 6);
    addItem(7, SymbolType.IDENFR, 's', 4); // 修复：应该shift而不是reduce
    addItem(7, SymbolType.Stmt, 'g', 9); // 添加对Stmt的goto处理
    
    // State 8
    addItem(8, SymbolType.RBRACE, 's', 15);
    addItem(8, SymbolType.IDENFR, 's', 4);
    addItem(8, SymbolType.PRINTFTK, 's', 5);
    addItem(8, SymbolType.IFTK, 's', 6);
    addItem(8, SymbolType.BlockItem, 'g', 16);
    addItem(8, SymbolType.Stmt, 'g', 9);
    
    // State 9
    addItem(9, SymbolType.RBRACE, 'r', 5); // BlockItem -> Stmt
    addItem(9, SymbolType.IDENFR, 'r', 5);
    addItem(9, SymbolType.PRINTFTK, 'r', 5);
    addItem(9, SymbolType.IFTK, 'r', 5);
    
    // State 11
    addItem(11, SymbolType.INTCON, 's', 17);
    addItem(11, SymbolType.IDENFR, 's', 18);
    addItem(11, SymbolType.LPARENT, 's', 19);
    addItem(11, SymbolType.GETINTTK, 's', 20);
    addItem(11, SymbolType.PrimaryExp, 'g', 21);
    addItem(11, SymbolType.UnaryExp, 'g', 22);
    addItem(11, SymbolType.MulExp, 'g', 23);
    addItem(11, SymbolType.AddExp, 'g', 24);
    addItem(11, SymbolType.RelExp, 'g', 25);
    addItem(11, SymbolType.EqExp, 'g', 26);
    addItem(11, SymbolType.LAndExp, 'g', 27);
    addItem(11, SymbolType.LOrExp, 'g', 28);
    addItem(11, SymbolType.Exp, 'g', 29);
    
    // State 12
    addItem(12, SymbolType.RPARENT, 's', 30);
    
    // State 13
    addItem(13, SymbolType.STRCON, 's', 31);
    addItem(13, SymbolType.IDENFR, 's', 32);
    addItem(13, SymbolType.INTCON, 's', 33);
    addItem(13, SymbolType.LPARENT, 's', 34);
    addItem(13, SymbolType.PrimaryExp, 'g', 21);
    addItem(13, SymbolType.UnaryExp, 'g', 22);
    addItem(13, SymbolType.MulExp, 'g', 23);
    addItem(13, SymbolType.AddExp, 'g', 24);
    addItem(13, SymbolType.RelExp, 'g', 25);
    addItem(13, SymbolType.EqExp, 'g', 26);
    addItem(13, SymbolType.LAndExp, 'g', 27);
    addItem(13, SymbolType.LOrExp, 'g', 28);
    addItem(13, SymbolType.Exp, 'g', 35);
    addItem(13, SymbolType.ExpList, 'g', 36);
    
    // State 14
    addItem(14, SymbolType.IDENFR, 's', 37);
    addItem(14, SymbolType.INTCON, 's', 33);
    addItem(14, SymbolType.LPARENT, 's', 34);
    addItem(14, SymbolType.PrimaryExp, 'g', 21);
    addItem(14, SymbolType.UnaryExp, 'g', 22);
    addItem(14, SymbolType.MulExp, 'g', 23);
    addItem(14, SymbolType.AddExp, 'g', 24);
    addItem(14, SymbolType.RelExp, 'g', 38);
    addItem(14, SymbolType.EqExp, 'g', 39);
    addItem(14, SymbolType.LAndExp, 'g', 40);
    addItem(14, SymbolType.LOrExp, 'g', 41);
    addItem(14, SymbolType.Cond, 'g', 42);
    
    // State 15
    addItem(15, SymbolType.EOF, 'r', 1); // Block -> LBRACE BlockItemList RBRACE
    
    // State 16
    addItem(16, SymbolType.RBRACE, 'r', 3); // BlockItemList -> BlockItemList BlockItem
    addItem(16, SymbolType.PRINTFTK, 's', 5); // 修复：应该shift而不是reduce
    addItem(16, SymbolType.IFTK, 'r', 3);
    addItem(16, SymbolType.IDENFR, 's', 4); // 修复：应该shift而不是reduce
    
    // State 17
    addItem(17, SymbolType.SEMICN, 's', 43);
    
    // State 18
    addItem(18, SymbolType.SEMICN, 'r', 25); // PrimaryExp -> IDENFR
    
    // State 19
    addItem(19, SymbolType.INTCON, 's', 33);
    addItem(19, SymbolType.IDENFR, 's', 37);
    addItem(19, SymbolType.LPARENT, 's', 34);
    addItem(19, SymbolType.PrimaryExp, 'g', 21);
    addItem(19, SymbolType.UnaryExp, 'g', 22);
    addItem(19, SymbolType.MulExp, 'g', 23);
    addItem(19, SymbolType.AddExp, 'g', 24);
    addItem(19, SymbolType.Exp, 'g', 59);
    
    // State 20
    addItem(20, SymbolType.LPARENT, 's', 60);
    
    // State 21
    addItem(21, SymbolType.SEMICN, 'r', 27); // UnaryExp -> PrimaryExp
    
    // State 22
    addItem(22, SymbolType.SEMICN, 'r', 28); // MulExp -> UnaryExp
    
    // State 23
    addItem(23, SymbolType.SEMICN, 'r', 32); // AddExp -> MulExp
    
    // State 24
    addItem(24, SymbolType.SEMICN, 'r', 22); // Exp -> AddExp
    
    // State 30
    addItem(30, SymbolType.SEMICN, 's', 75);
    
    // State 31
    addItem(31, SymbolType.RPARENT, 'r', 21); // ExpList -> EPSILON
    addItem(31, SymbolType.IDENFR, 's', 32);
    addItem(31, SymbolType.INTCON, 's', 33);
    addItem(31, SymbolType.LPARENT, 's', 34);
    addItem(31, SymbolType.PrimaryExp, 'g', 21);
    addItem(31, SymbolType.UnaryExp, 'g', 22);
    addItem(31, SymbolType.MulExp, 'g', 23);
    addItem(31, SymbolType.AddExp, 'g', 24);
    addItem(31, SymbolType.Exp, 'g', 35);
    addItem(31, SymbolType.ExpList, 'g', 76);
    
    // State 32
    addItem(32, SymbolType.SEMICN, 'r', 25); // PrimaryExp -> IDENFR
    
    // State 33
    addItem(33, SymbolType.SEMICN, 'r', 26); // PrimaryExp -> IntConst
    
    // State 34
    addItem(34, SymbolType.INTCON, 's', 33);
    addItem(34, SymbolType.IDENFR, 's', 37);
    addItem(34, SymbolType.LPARENT, 's', 34);
    addItem(34, SymbolType.PrimaryExp, 'g', 21);
    addItem(34, SymbolType.UnaryExp, 'g', 22);
    addItem(34, SymbolType.MulExp, 'g', 23);
    addItem(34, SymbolType.AddExp, 'g', 24);
    addItem(34, SymbolType.Exp, 'g', 59);
    
    // State 35
    addItem(35, SymbolType.RPARENT, 's', 77);
    addItem(35, SymbolType.COMMA, 's', 78);
    
    // State 36
    addItem(36, SymbolType.RPARENT, 's', 79);
    
    // State 37
    addItem(37, SymbolType.SEMICN, 'r', 25); // PrimaryExp -> IDENFR
    
    // State 38
    addItem(38, SymbolType.RPARENT, 'r', 35); // RelExp -> AddExp
    
    // State 39
    addItem(39, SymbolType.RPARENT, 'r', 40); // EqExp -> RelExp
    
    // State 40
    addItem(40, SymbolType.RPARENT, 'r', 43); // LAndExp -> EqExp
    
    // State 41
    addItem(41, SymbolType.RPARENT, 'r', 45); // LOrExp -> LAndExp
    
    // State 42
    addItem(42, SymbolType.RPARENT, 's', 80);
    
    // State 43
    addItem(43, SymbolType.RBRACE, 'r', 11); // Stmt -> IDENFR ASSIGN Exp SEMICN
    addItem(43, SymbolType.IDENFR, 'r', 11);
    addItem(43, SymbolType.PRINTFTK, 'r', 11);
    addItem(43, SymbolType.IFTK, 'r', 11);
    
    // State 59
    addItem(59, SymbolType.RPARENT, 's', 95);
    
    // State 60
    addItem(60, SymbolType.RPARENT, 's', 96);
    
    // State 75
    addItem(75, SymbolType.RBRACE, 'r', 18); // Stmt -> IDENFR ASSIGN GETINTTK LPARENT RPARENT SEMICN
    addItem(75, SymbolType.IDENFR, 'r', 18);
    addItem(75, SymbolType.PRINTFTK, 'r', 18);
    addItem(75, SymbolType.IFTK, 'r', 18);
    
    // State 76
    addItem(76, SymbolType.RPARENT, 's', 105);
    
    // State 77
    addItem(77, SymbolType.SEMICN, 'r', 12); // Stmt -> Exp SEMICN
    addItem(77, SymbolType.IDENFR, 'r', 12);
    addItem(77, SymbolType.PRINTFTK, 'r', 12);
    addItem(77, SymbolType.IFTK, 'r', 12);
    
    // State 78
    addItem(78, SymbolType.INTCON, 's', 33);
    addItem(78, SymbolType.IDENFR, 's', 37);
    addItem(78, SymbolType.LPARENT, 's', 34);
    addItem(78, SymbolType.PrimaryExp, 'g', 21);
    addItem(78, SymbolType.UnaryExp, 'g', 22);
    addItem(78, SymbolType.MulExp, 'g', 23);
    addItem(78, SymbolType.AddExp, 'g', 24);
    addItem(78, SymbolType.Exp, 'g', 106);
    
    // State 79
    addItem(79, SymbolType.SEMICN, 's', 107);
    
    // State 80
    addItem(80, SymbolType.LBRACE, 's', 108);
    addItem(80, SymbolType.Block, 'g', 109);
    
    // State 95
    addItem(95, SymbolType.SEMICN, 'r', 27); // UnaryExp -> PrimaryExp
    
    // State 96
    addItem(96, SymbolType.SEMICN, 'r', 18); // Stmt -> IDENFR ASSIGN GETINTTK LPARENT RPARENT SEMICN
    
    // State 105
    addItem(105, SymbolType.SEMICN, 's', 110);
    
    // State 106
    addItem(106, SymbolType.RPARENT, 'r', 20); // ExpList -> ExpList COMMA Exp
    addItem(106, SymbolType.COMMA, 'r', 20);
    
    // State 107
    addItem(107, SymbolType.RBRACE, 'r', 19); // Stmt -> PRINTFTK LPARENT STRCON ExpList RPARENT SEMICN
    addItem(107, SymbolType.IDENFR, 'r', 19);
    addItem(107, SymbolType.PRINTFTK, 'r', 19);
    addItem(107, SymbolType.IFTK, 'r', 19);
    
    // State 108
    addItem(108, SymbolType.RBRACE, 'r', 3); // BlockItemList -> EPSILON
    addItem(108, SymbolType.IDENFR, 's', 4);
    addItem(108, SymbolType.PRINTFTK, 's', 5);
    addItem(108, SymbolType.IFTK, 's', 6);
    addItem(108, SymbolType.BlockItem, 'g', 7);
    addItem(108, SymbolType.BlockItemList, 'g', 8);
    addItem(108, SymbolType.Stmt, 'g', 9);
    
    // State 109
    addItem(109, SymbolType.ELSETK, 's', 111);
    addItem(109, SymbolType.RBRACE, 'r', 15); // Stmt -> IFTK LPARENT Cond RPARENT Block
    addItem(109, SymbolType.IDENFR, 'r', 15);
    addItem(109, SymbolType.PRINTFTK, 'r', 15);
    addItem(109, SymbolType.IFTK, 'r', 15);
    
    // State 110
    addItem(110, SymbolType.RBRACE, 'r', 19); // Stmt -> PRINTFTK LPARENT STRCON ExpList RPARENT SEMICN
    addItem(110, SymbolType.IDENFR, 'r', 19);
    addItem(110, SymbolType.PRINTFTK, 'r', 19);
    addItem(110, SymbolType.IFTK, 'r', 19);
    
    // State 111
    addItem(111, SymbolType.LBRACE, 's', 112);
    
    // State 112
    addItem(112, SymbolType.RBRACE, 'r', 3); // BlockItemList -> EPSILON
    addItem(112, SymbolType.IDENFR, 's', 4);
    addItem(112, SymbolType.PRINTFTK, 's', 5);
    addItem(112, SymbolType.IFTK, 's', 6);
    addItem(112, SymbolType.BlockItem, 'g', 7);
    addItem(112, SymbolType.BlockItemList, 'g', 8);
    addItem(112, SymbolType.Stmt, 'g', 9);
}
    
    private void addItem(int row, SymbolType column, char action, int state) {
        lrTable.addItem(row, column, new LRTableEntry(action, state));
    }
}