import java.io.*;
import lexer.Lexer;
import java.nio.file.Files;
import java.nio.file.Paths;
import parser.Parser;  // 改为使用Parser

public class Compiler {
    public static void main(String[] args) {
        try {
            // 步骤1：读取testfile.txt内容为字符串
            String sourceCode = readFileToString("1.txt");

            // 步骤2：初始化Parser并执行分析
            Parser parser = new Parser();
            parser.init(sourceCode);
            String result = parser.parse();

            // 步骤3：写入输出文件output.txt
            writeFile("output.txt", result);

            System.out.println("分析完成！output.txt已生成");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String readFileToString(String filename) throws IOException {
        StringBuilder sb = new StringBuilder();
        BufferedReader br = new BufferedReader(new FileReader(filename));
        String line;
        while ((line = br.readLine()) != null) {
            sb.append(line).append("\n");
        }
        br.close();
        return sb.toString();
    }
    
    private static void writeFile(String filename, String content) throws IOException {
        Files.write(Paths.get(filename), content.getBytes());
    }
}