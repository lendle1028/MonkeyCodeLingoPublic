package rocks.imsofa.ai.CodeLingo.generators.async;

import rocks.imsofa.ai.CodeLingo.generators.QuestionGeneratorContext;

public class DefaultQuestionGenerator extends GAIQuestionGenerator{

    // English prompt (the original Chinese prompt is kept below, commented out).
    private static final String GENERATE_QUESTION_PROMPT_BASE="Create a ${language} code fill-in-the-blank question that covers the relevant concepts and helps students understand the attached reference questions. Generate the questions in Traditional Chinese (繁體中文) and target beginners. Each question must include a short description (in Chinese) of the program goal, followed by a code snippet with a blank to fill in. " +
            "Return the result in JSON. Put the question content as plain text in the 'text' field. Format it with markdown so it is easier to read and clearly marks the blank, then put it in the 'formattedText' field. All content in the 'text' field must also appear in 'formattedText'. " +
            "Each question has exactly one blank; everything else must be complete code. In the returned format, " +
            "fill 'topic' with the topic and 'level' with the level, put the answers for the blanks in order in 'answers', always set 'score' to 10, and for 'options' " +
            "provide 3 possible options for each blank with exactly one correct option, stored as a 2-dimensional array. Refer to the attached questions and data, and avoid ambiguous questions"+"\r\nand you must follow the schema: {'questions':['text':'', 'formattedText':'', 'topic':'', 'level':-1, 'score':10, 'answers':[], 'options':[[]]]}";
    private static final String GENERATE_MULTI_QUESTION_PROMPT="Generate at least 17 of the following questions: "+GENERATE_QUESTION_PROMPT_BASE+", and the questions must be sufficiently different from one another.";
    // Original Chinese prompt (kept for reference):
    /*
    private static final String GENERATE_QUESTION_PROMPT_BASE="包含相關觀念，且能幫助學生瞭解所附參考題目的 ${language} 的程式填空題, 以繁體中文用語產生，主要針對初學者，題目中一定要包含一段簡單的中文說明程式目標，然後給一段要填空的程式碼，" +
            "以 json 格式回傳，將問題內容以純文字格式填入 text 欄位，以 markdown 格式美化使其較容易閱讀且清楚的標示出空格位置後，填入 formattedText 欄位，text 欄位裏面的內容，都要包含在 formattedText" +
            "欄位中，題目裏面只有一個空格，其他地方都要是完整的程式，回傳格式中" +
            "topic 填入 topic 欄位，level 填入 level 欄位, 答案按照空格順序填入 answers 欄位，score 一律填入10分, options 欄位" +
            "則是針對每個空格，都給予3個可能的選項，其中只有一個是正確的，因此以二維陣列的方式儲存，問題內容請參考底下附加的題目跟資料，請注意題目不要有模棱兩可的情況"+"\r\nand you must follow the schema: {'questions':['text':'', 'formattedText':'', 'topic':'', 'level':-1, 'score':10, 'answers':[], 'options':[[]]]}";
    private static final String GENERATE_MULTI_QUESTION_PROMPT="產生至少17個"+GENERATE_QUESTION_PROMPT_BASE+"，題目之間要有一定的差異";
    */

    public DefaultQuestionGenerator(String language, QuestionGeneratorContext context) {
        super(language, context);
    }

    protected DefaultQuestionGenerator() {
    }

    @Override
    protected String getPrompt(String topic, int level) {
        return GENERATE_MULTI_QUESTION_PROMPT;
    }
}
