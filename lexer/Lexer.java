package lexer;
import grammar.SymbolType;

public class Lexer {
	private static Lexer instance;			//单实例
    private String string = null;			//要分析的字符串
    private int curPos;						//当前位置
    private int line;						//行	
    private StringBuffer lexeme = null;		//符号暂存处
    
    public static Lexer getInstance() {
        if(instance == null) {
            instance = new Lexer();
        }
        return instance;
    }
    
    public void init(String s) {
        instance.string = s;
        instance.curPos = 0;
        instance.line = 1;
        instance.lexeme = new StringBuffer();
    }
    
    //取得词法记号，并重置状态变量
    private Token getToken(SymbolType type) {
        String t = lexeme.toString();
        lexeme.setLength(0);
        return new Token(type, t, line);
    }
    
    
    //获取下一个token
    public Token nextToken() {
    	//已经到达结尾
    	if(curPos >= string.length()) 
    		return null;
    	//去掉空白字符，换行，回车，制表符
    	char ch = string.charAt(curPos++);
    	while (ch==' ' || ch=='\n' || ch=='\r' || ch=='\t') {
    		if(ch == '\n' || ch == '\r') line++;
    		if(curPos >= string.length()) 
    			return null;
    		ch = string.charAt(curPos++);
        }
    	//整型常量
    	if(Character.isDigit(ch)) {
    		this.lexeme.append(ch);
    		while(curPos < string.length()) {
    			ch = string.charAt(curPos++);
    			if(Character.isDigit(ch))
    				this.lexeme.append(ch);
    			else {
    				curPos--;
    				break;
    			}
    		}
    		return this.getToken(SymbolType.INTCON);
    	}
/*****************************begin*******************************/
// 处理注释：先判断是否为单行或多行注释，优先于其他符号处理
if (ch == '/') {
    if (curPos < string.length()) {
        char nextCh = string.charAt(curPos);
        // 单行注释 //
        if (nextCh == '/') {
            curPos++; // 跳过第二个 /
            // 跳过注释内容直到换行或文件结束
            while (curPos < string.length()) {
                char c = string.charAt(curPos++);
                if (c == '\n' || c == '\r') {
                    line++; // 注释内换行需更新行号
                    break;
                }
            }
            return nextToken(); // 注释不生成Token，继续解析下一个
        }
        // 多行注释 /* ... */
        else if (nextCh == '*') {
            curPos++; // 跳过 *
            boolean endComment = false;
            while (curPos < string.length()) {
                char c = string.charAt(curPos++);
                if (c == '\n' || c == '\r') {
                    line++; // 多行注释内换行更新行号
                }
                // 检查是否到达注释结尾 */
                if (c == '*' && curPos < string.length() && string.charAt(curPos) == '/') {
                    curPos++; // 跳过 /
                    endComment = true;
                    break;
                }
            }
            if (!endComment) {
                error(); // 多行注释未闭合（预留错误处理）
            }
            return nextToken(); // 注释不生成Token，继续解析下一个
        }
    }
    // 若不是注释，说明是除法运算符 /
    lexeme.append(ch);
    return getToken(SymbolType.DIV);
}

// 识别格式化字符串（以 " 开头）
if (ch == '"') {
    lexeme.append(ch); // 加入开头的 "
    boolean endString = false;
    while (curPos < string.length()) {
        char c = string.charAt(curPos++);
        lexeme.append(c);
        // 遇到结尾的 " 时结束
        if (c == '"') {
            endString = true;
            break;
        }
        // 允许包含 \n 和 %d（题目规定的特殊字符）
    }
    if (!endString) {
        error(); // 字符串未闭合（预留错误处理）
    }
    return getToken(SymbolType.STRCON);
}

// 识别标识符或关键字（字母或下划线开头）
if (Character.isLetter(ch) || ch == '_') {
    lexeme.append(ch);
    // 继续读取后续字符（字母、数字、下划线）
    while (curPos < string.length()) {
        char nextCh = string.charAt(curPos);
        if (Character.isLetterOrDigit(nextCh) || nextCh == '_') {
            lexeme.append(nextCh);
            curPos++;
        } else {
            break; // 遇到非标识符字符则停止
        }
    }
    // 判断是否为关键字
    String word = lexeme.toString();
    switch (word) {
        case "main": return getToken(SymbolType.MAINTK);
        case "const": return getToken(SymbolType.CONSTTK);
        case "int": return getToken(SymbolType.INTTK);
        case "break": return getToken(SymbolType.BREAKTK);
        case "continue": return getToken(SymbolType.CONTINUETK);
        case "if": return getToken(SymbolType.IFTK);
        case "else": return getToken(SymbolType.ELSETK);
        case "while": return getToken(SymbolType.WHILETK);
        case "getint": return getToken(SymbolType.GETINTTK);
        case "printf": return getToken(SymbolType.PRINTFTK);
        case "return": return getToken(SymbolType.RETURNTK);
        case "void": return getToken(SymbolType.VOIDTK);
        default: return getToken(SymbolType.IDENFR); // 非关键字则为标识符
    }
}

// 识别双字符运算符（&&、||、<=、>=、==、!=）和单字符运算符
if (ch == '!' || ch == '&' || ch == '|' || ch == '<' || ch == '>' || ch == '=') {
    lexeme.append(ch);
    if (curPos < string.length()) {
        char nextCh = string.charAt(curPos);
        // 判断双字符组合
        if ((ch == '!' && nextCh == '=') || 
            (ch == '&' && nextCh == '&') || 
            (ch == '|' && nextCh == '|') || 
            (ch == '<' && nextCh == '=') || 
            (ch == '>' && nextCh == '=') || 
            (ch == '=' && nextCh == '=')) {
            lexeme.append(nextCh);
            curPos++; // 跳过第二个字符
        }
    }
    // 根据拼接结果返回对应类型
    String op = lexeme.toString();
    switch (op) {
        case "!": return getToken(SymbolType.NOT);
        case "&&": return getToken(SymbolType.AND);
        case "||": return getToken(SymbolType.OR);
        case "<": return getToken(SymbolType.LSS);
        case "<=": return getToken(SymbolType.LEQ);
        case ">": return getToken(SymbolType.GRE);
        case ">=": return getToken(SymbolType.GEQ);
        case "=": return getToken(SymbolType.ASSIGN);
        case "==": return getToken(SymbolType.EQL);
        case "!=": return getToken(SymbolType.NEQ);
        default: break;
    }
}

// 识别单字符运算符：+、-、*、%
if (ch == '+' || ch == '-' || ch == '*' || ch == '%') {
    lexeme.append(ch);
    switch (ch) {
        case '+': return getToken(SymbolType.PLUS);
        case '-': return getToken(SymbolType.MINU);
        case '*': return getToken(SymbolType.MULT);
        case '%': return getToken(SymbolType.MOD);
    }
}

// 识别分隔符：; , ( ) [ ] { }
if (ch == ';' || ch == ',' || ch == '(' || ch == ')' || ch == '[' || ch == ']' || ch == '{' || ch == '}') {
    lexeme.append(ch);
    switch (ch) {
        case ';': return getToken(SymbolType.SEMICN);
        case ',': return getToken(SymbolType.COMMA);
        case '(': return getToken(SymbolType.LPARENT);
        case ')': return getToken(SymbolType.RPARENT);
        case '[': return getToken(SymbolType.LBRACK);
        case ']': return getToken(SymbolType.RBRACK);
        case '{': return getToken(SymbolType.LBRACE);
        case '}': return getToken(SymbolType.RBRACE);
    }
}

/*****************************end*******************************/
        this.getToken(SymbolType.UNKNOWN);
        return this.nextToken();
    }
    
    private void error() {
        //输出错误信息
        System.out.println("Error in line " + line);
        while(true);
    }
}
