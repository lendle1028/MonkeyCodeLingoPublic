package rocks.imsofa.ai.CodeLingo.generators.monkey;

import com.google.gson.Gson;
import org.apache.commons.logging.LogFactory;
import rocks.imsofa.ai.CodeLingo.entities.Question;
import rocks.imsofa.ai.CodeLingo.entities.monkey.Board;
import rocks.imsofa.ai.CodeLingo.generators.QuestionGeneratorContext;
import rocks.imsofa.ai.CodeLingo.generators.async.DefaultQuestionGenerator;
import rocks.imsofa.ai.puppychatter.BarkException;
import rocks.imsofa.ai.puppychatter.Response;
import rocks.imsofa.ai.puppychatter.anthropic.AnthropicCompatiblePromptParameters;
import rocks.imsofa.ai.puppychatter.cache.CacheService;
import rocks.imsofa.ai.puppychatter.cache.FileSystemCacheService;
import rocks.imsofa.ai.puppychatter.openai.OpenAICompatiblePromptParameters;
import rocks.imsofa.ai.puppychatter.openai.OpenAIPuppyChatter;
import rocks.imsofa.ai.puppychatter.opencode.GoModel;
import rocks.imsofa.ai.puppychatter.opencode.OpencodeGoPromptParameters;
import rocks.imsofa.ai.puppychatter.opencode.OpencodeGoPuppyChatter;
import rocks.imsofa.ai.puppychatter.openrouter.OpenrouterRagPuppyChatter;
import rocks.imsofa.ai.puppychatter.opper.OpperRagPuppyChatter;

import java.io.File;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A special QuestionGenerator for the board game "Monkey God".
 */
public class MonkeyQuestionGenerator extends DefaultQuestionGenerator {
    public MonkeyQuestionGenerator(String language, QuestionGeneratorContext context) {
        super(language, context);
    }

    @Override
    protected String getModel() {
        return "google/gemini-3.6-flash";
    }

    private MonkeyQuestionGenerator() {
    }

    // English prompt (the original Chinese prompt is kept below, commented out).
    // Note: the generated question text is still requested in Traditional Chinese, and the Chinese
    // vocabulary quoted below is required by the downstream keyword parser.
    private static final String GENERATE_QUESTION_PROMPT_BASE="Create a ${language} code fill-in-the-blank question that covers relevant concepts and helps students understand the attached reference questions. Use the scenario of using code instructions to control a monkey walking on a map. Generate the questions in Traditional Chinese (繁體中文) and target beginners. Each question must include a short description (in Chinese) of the program goal, and the goal must clearly specify the coordinates of the monkey's destination, " +
            "then provide a code snippet with a blank to fill in. For example: " +
            "The monkey starts at (0,0) and must use a repeat-3 magic to move down 3 cells in a row to reach (0,3). Fill in the correct loop-start instruction. Code sequence: ___, DOWN, LOOP_END\r\nThe ___ is where the student must fill in the answer.\r\n"+
            "Return the result in JSON. Put the question content as plain text in the 'text' field. Format it with markdown so it is easier to read and clearly marks the blank, then put it in the 'formattedText' field. All content in the 'text' field must also appear in 'formattedText', and there must be no semantic or coordinate differences between them. " +
            "Each question has exactly one blank. This is very important: every question has only one blank, and everything else must be complete code. In the returned format, " +
            "fill 'topic' with the topic and 'level' with the level. Note that level represents difficulty: 1 is the easiest and 3 is the hardest. Put the answers for the blanks in order in 'answers', always set 'score' to 10, and for 'options' " +
            "provide 3 possible options for each blank with exactly one correct option, stored as a 2-dimensional array. Refer to the attached questions and data, and avoid ambiguous questions. "+
            "For example, 'UP then RIGHT' and 'RIGHT then UP' are usually equivalent, so do not put both in the options at the same time. The generated options must always consist of these instructions: UP, DOWN, LEFT, RIGHT, FUNCTION, IF_ELSE, LOOP_START_2, LOOP_START_3, LOOP_START_4, LOOP_END, FUNCTION_END, CALL_FUNCTION. "+
            "[Strict definition of directions and the coordinate system (extremely important)]:\r\n"+
            "The coordinate axes are (X, Y), and every coordinate must be a non-negative integer:\r\n"+
            "- RIGHT: X coordinate +1\r\n"+
            "- LEFT: X coordinate -1\r\n"+
            "- DOWN: Y coordinate +1 (down means increasing)\r\n"+
            "- UP: Y coordinate -1 (up means decreasing)\r\n"+
            "[IF_ELSE state machine and absolute mathematical rules (derive step by step strictly)]:\r\n"+
            "IF_ELSE keeps the previous direction and checks the cell directly in front of the current position. Set the obstacle strictly based on the current coordinate (X, Y) at the moment IF_ELSE is executed:\r\n"+
            "1. If the direction is DOWN and the current position is (X, Y): the obstacle MUST be exactly at (X, Y+1), and after IF_ELSE jumps it arrives at (X, Y+2).\r\n"+
            "2. If the direction is UP and the current position is (X, Y): the obstacle MUST be exactly at (X, Y-1), and after IF_ELSE jumps it arrives at (X, Y-2).\r\n"+
            "3. If the direction is RIGHT and the current position is (X, Y): the obstacle MUST be exactly at (X+1, Y), and after IF_ELSE jumps it arrives at (X+2, Y).\r\n"+
            "4. If the direction is LEFT and the current position is (X, Y): the obstacle MUST be exactly at (X-1, Y), and after IF_ELSE jumps it arrives at (X-2, Y).\r\n"+
            "[Mandatory safeguards for question authoring]:\r\n"+
            "1. Leave room for the first step: the start cell must not be adjacent to an obstacle, and the monkey must not step on an obstacle. If the first step is DOWN and the start is (0,2), after the first step it is at (0,3), so the obstacle must not be at (0,3).\r\n"+
            "2. The number of steps must match exactly: the Chinese description (`text`) describes a certain number of actions, and the code sequence must contain exactly that many instructions. If the description says 'first step DOWN, second step IF_ELSE jump', the code array must contain exactly these two instructions (one of them is the blank). Never add a third useless instruction.\r\n"+
            "3. Worked example: start at (0, 2). The instruction sequence is [DOWN, IF_ELSE].\r\n"+
            "   - First step DOWN: move from (0, 2) to (0, 3). The current position becomes (0, 3).\r\n"+
            "   - Second step IF_ELSE: continue DOWN. The current position is (0, 3) and the next cell is (0, 4). Therefore the obstacle must be at (0, 4)! After jumping over (0, 4) it arrives at (0, 5). This is the only correct mathematical logic.\r\n"+
            "The options actually available depend on the topic: "+
            "topic=\"循序邏輯\" (sequential logic): options are combinations of UP, DOWN, LEFT, RIGHT\r\nExample:\r\n"+
            "The obstacle is at (2, 2). The monkey is at (2, 3) and the altar is at (2, 1). Go around the obstacle: first step left to (1, 3), second step up to (1, 2), third step up to (1, 1), fourth step right to (2, 1). LEFT, UP, ___, RIGHT\r\n"+
            "topic=\"聰明魔法篇：認識「如果就卡」與多步尋寶！\" (smart magic: learn the 'if-then card' and multi-step treasure hunting): options are combinations of UP, DOWN, LEFT, RIGHT, IF_ELSE\r\nExample:\r\n"+
            "The obstacle is at (2,0). The monkey starts at (0,0): first step right to (1,0), second step meets the obstacle ahead and uses IF_ELSE to jump to (3,0), third step right reaches the treasure chest at (4,0). Code: RIGHT, IF_ELSE, ___\r\n"+
            "topic=\"終極迴圈篇：學習「重複魔法」，破解超長途迷宮！\" (ultimate loops: learn 'repeat magic' and solve long mazes): options are combinations of UP, DOWN, LEFT, RIGHT, IF_ELSE, LOOP_START_2, LOOP_START_3, LOOP_START_4, LOOP_END\r\nExample:\r\n"+
            "Obstacles are at (3,0) and (1,0). The monkey is at (5,0) and the treasure chest is at (0,0). The monkey first moves left one cell to (4,0), then repeats 2 times to jump over the obstacles and reach (0,0). Fill in the correct instructions to complete the loop. LEFT, LOOP_START_2, IF_ELSE, ____\r\n"+
            "topic=\"大師函式篇：打包你的魔法箱，加入「如果就」飛躍挑戰！\" (master functions: package your magic box and join the 'if-then' jump challenge): options are combinations of UP, DOWN, LEFT, RIGHT, IF_ELSE, LOOP_START_2, LOOP_START_3, LOOP_START_4, LOOP_END, FUNCTION_START, FUNCTION_END, CALL_FUNCTION\r\nExample: "+
            "Task description: the obstacle is at (2,0). The monkey starts at (0,0) and defines a function: move right and jump when meeting an obstacle. After defining it, call the function to reach (3,0). Fill in the code: FUNCTION_START, RIGHT, IF_ELSE, FUNCTION_END, ___\r\n"+
            "This generation must be limited to topic=${topic} and level=${level}. The question must be related to walking on a map, and the last line must explicitly use wording such as \"reach\" (到達) to state the coordinates of the destination. Note: an obstacle is not required, but if you generate obstacles, the first line must add a statement such as \"障礙物在 (x1,y1), (x2,y2)\" (obstacles at (x1,y1), (x2,y2)).";
    private static final String GENERATE_MULTI_QUESTION_PROMPT="Generate at least 17 of the following questions: "+GENERATE_QUESTION_PROMPT_BASE+", and the questions must be sufficiently different from one another.";
    // Original Chinese prompt (kept for reference):
    /*
    private static final String GENERATE_QUESTION_PROMPT_BASE="包含相關觀念，且能幫助學生瞭解所附參考題目的 ${language} 的程式填空題, 以用程式指令控制猴子走地圖為情境，以繁體中文用語產生，主要針對初學者，題目中一定要包含一段簡單的中文說明程式目標，目標裡清楚的指定猴子的目的地的座標，" +
            "然後給一段要填空的程式碼，例如：" +
            "猴子從 (0,0) 出發，要使用重複3次的魔法，連續向下移動3格到達 (0,3)。請填入正確的重複開始指令。程式碼序列：___, DOWN, LOOP_END\r\n其中， ___ 的地方是讓學生填入的\r\n"+
            "以 json 格式回傳，將問題內容以純文字格式填入 text 欄位，以 markdown 格式美化使其較容易閱讀且清楚的標示出空格位置後，填入 formattedText 欄位，text 欄位裏面的內容，都要包含在 formattedText，而且不可以出現語義或座標上的不同，" +
            "欄位中，題目裏面只有一個空格，這非常重要，每個題目只有一個空格，其他地方都要是完整的程式，回傳格式中" +
            "topic 填入 topic 欄位，level 填入 level 欄位, 注意 level 代表難度，1 最簡單，3最難，答案按照空格順序填入 answers 欄位，score 一律填入10分, options 欄位" +
            "則是針對每個空格，都給予3個可能的選項，其中只有一個是正確的，因此以二維陣列的方式儲存，問題內容請參考底下附加的題目跟資料，請注意題目不要有模棱兩可的情況,"+
            "例如，先 UP 再 RIGHT，跟先 RIGHT 再 UP，大部分時候是一樣的，要避免這兩個同時列入選項，而且產生的選項一定由UP、DOWN、LEFT、RIGHT、FUNCTION、IF_ELSE、LOOP_START_2、LOOP_START_3、LOOP_START_4、LOOP_END、FUNCTION_END、CALL_FUNCTION 這些指令組成，"+
            "【方向與座標系嚴格定義（極度重要）】：\r\n"+
            "座標軸為 (X, Y)，且所有座標都必須是大於等於 0 的整數：\r\n"+
            "- RIGHT (向右)：X 座標 +1\r\n"+
            "- LEFT (向左)：X 座標 -1\r\n"+
            "- DOWN (向下)：Y 座標 +1（向下是增加）\r\n"+
            "- UP (向上)：Y 座標 -1（向上是減少）\r\n"+
            "【IF_ELSE 狀態機與絕對數學規則（請一步步嚴格推算）】：\r\n"+
            "IF_ELSE 會延續前一個方向，並且檢查『當下位置的正前方下一格』。請嚴格根據『執行 IF_ELSE 時的當下座標 (X, Y)』來設定障礙物：\r\n"+
            "1. 若方向是 DOWN，目前停在 (X, Y)：障礙物『必須』剛好設在 (X, Y+1)，IF_ELSE 執行後跳躍抵達 (X, Y+2)。\r\n"+
            "2. 若方向是 UP，目前停在 (X, Y)：障礙物『必須』剛好設在 (X, Y-1)，IF_ELSE 執行後跳躍抵達 (X, Y-2)。\r\n"+
            "3. 若方向是 RIGHT，目前停在 (X, Y)：障礙物『必須』剛好設在 (X+1, Y)，IF_ELSE 執行後跳躍抵達 (X+2, Y)。\r\n"+
            "4. 若方向是 LEFT，目前停在 (X, Y)：障礙物『必須』剛好設在 (X-1, Y)，IF_ELSE 執行後跳躍抵達 (X-2, Y)。\r\n"+
            "【出題強制防呆要求】：\r\n"+
            "1. 預留第一步空間：起點不可直接貼著障礙物，猴子也不能踩到障礙物。若第一步是 DOWN，起點若是 (0,2)，第一步走完到 (0,3)，障礙物絕對不能在 (0,3)。\r\n"+
            "2. 步驟數絕對吻合：中文說明(`text`)裡描述了幾個動作，程式碼序列就只能有幾個指令！若說明寫「第一步 DOWN，第二步 IF_ELSE 跳躍」，程式碼陣列就只能是這兩個指令 (其中一個挖空)，絕對不可以多出第三個無用的指令。\r\n"+
            "3. 驗算範例：起點 (0, 2)。指令序列為 [DOWN, IF_ELSE]。\r\n"+
            "   - 第一步 DOWN：從 (0, 2) 移動到 (0, 3)。目前位置變成 (0, 3)。\r\n"+
            "   - 第二步 IF_ELSE：延續 DOWN。目前在 (0, 3)，下一格是 (0, 4)。因此障礙物必須設在 (0, 4)！跳躍過 (0, 4) 後抵達 (0, 5)。這才是唯一正確的數學邏輯。\r\n"+
            "實際能使用的選項，依照 topic 而定："+
            "topic=\"循序邏輯\"，選項：UP、DOWN、LEFT、RIGHT 的組合\r\n例如：\r\n"+
            "障礙物在 (2, 2)。猴子位於 (2, 3)，祭壇位於 (2, 1)。請繞過障礙物：第一步向左到 (1, 3)，第二步向上到 (1, 2)，第三步向上到 (1, 1)，第四步向右到 (2, 1)。LEFT, UP, ___, RIGHT\r\n"+
            "topic=\"聰明魔法篇：認識「如果就卡」與多步尋寶！\"，選項：UP、DOWN、LEFT、RIGHT、IF_ELSE 的組合\r\n例如：\r\n"+
            "障礙物在 (2,0)。猴子從 (0,0) 出發：第一步向右走到 (1,0)，第二步遇到前方的障礙物，使用 IF_ELSE 跳躍至 (3,0)，第三步向右到達 (4,0) 寶箱，程式碼：RIGHT, IF_ELSE, ___\r\n"+
            "topic=\"終極迴圈篇：學習「重複魔法」，破解超長途迷宮！\"，選項：UP、DOWN、LEFT、RIGHT、IF_ELSE、LOOP_START_2、LOOP_START_3、LOOP_START_4、LOOP_END 的組合\r\n例如\r\n"+
            "障礙物在 (3,0), (1,0)。猴子在 (5,0)，寶箱在 (0,0)。猴子先向左移動一格到 (4,0)，再連續重複 2 次跳躍過障礙物到達 (0,0)。請填入正確指令完成迴圈。LEFT, LOOP_START_2, IF_ELSE, ____\r\n"+
            "topic=\"大師函式篇：打包你的魔法箱，加入「如果就」飛躍挑戰！\"，選項：UP、DOWN、LEFT、RIGHT、IF_ELSE、LOOP_START_2、LOOP_START_3、LOOP_START_4、LOOP_END、FUNCTION_START、FUNCTION_END、CALL_FUNCTION 的組合\r\n例如："+
            "任務說明：障礙物在 (2,0)。猴子從 (0,0) 出發，定義函式：向右走再遇到障礙物跳躍。定義完成後需要呼叫函式到達 (3,0)。請填補程式碼：FUNCTION_START, RIGHT, IF_ELSE, FUNCTION_END, ___\r\n"+
            "這次的產生務必侷限在 topic=${topic}，level=${level}，題目一定跟走地圖有關，而且在最後一行要明確的用到達這樣的字眼來說明目的地的座標。注意，不一定要有障礙物，但若有產生障礙物，務必在第一行加入 障礙物在 (x1,y1), (x2,y2) 的敘述。";
    private static final String GENERATE_MULTI_QUESTION_PROMPT="產生至少17個"+GENERATE_QUESTION_PROMPT_BASE+"，題目之間要有一定的差異";
    */

    @Override
    protected String getPrompt(String topic, int level) {
        return GENERATE_MULTI_QUESTION_PROMPT
                .replace("${language}", language)
                .replace("${topic}", topic)
                .replace("${level}", ""+level);
    }

    @Override
    protected boolean onQuestionGenerated(Question question) {
        LogFactory.getLog(getClass()).info("Generating board layout for question: "+question.getText().substring(0, question.getText().length()>50?50:question.getText().length()));
        File puppyChatterDir = new File(".puppychatter");
        File puppyChatterCacheDir = new File(puppyChatterDir, ".cache");
        if(!puppyChatterCacheDir.exists() || !puppyChatterCacheDir.isDirectory()){
            puppyChatterCacheDir.mkdirs();
        }
        CacheService cacheService = new FileSystemCacheService(puppyChatterCacheDir);

//        OpenAIPuppyChatter puppyChatter = new OpenAIPuppyChatter(
//                "https://opencode.ai/zen/go/v1/chat/completions", context.getConfig().getOpencodeGoKey(), "mimo-v2.5");
        OpperRagPuppyChatter puppyChatter=new OpperRagPuppyChatter(context.getConfig().getOpperKey(),
                "deepseek-v4.1-flash", null);

//        OpencodeGoPuppyChatter puppyChatter=new OpencodeGoPuppyChatter(
//                context.getConfig().getOpencodeGoKey(),
//                GoModel.DEEPSEEK_V4_FLASH,
//                cacheService);
//        OpenrouterRagPuppyChatter puppyChatter = new OpenrouterRagPuppyChatter(
//                context.getConfig().getOpenrouterKey(), "qwen/qwen3-coder", null/*cacheService*/);
        String sessionId=puppyChatter.createSession();
        OpenAICompatiblePromptParameters promptParameters=new OpenAICompatiblePromptParameters("user");
//        OpencodeGoPromptParameters promptParameters=new OpencodeGoPromptParameters("user");
//        AnthropicCompatiblePromptParameters promptParameters=new AnthropicCompatiblePromptParameters("user");
        promptParameters.setJsonSchema(Board.class);
//        promptParameters.setMaxTokens(AnthropicCompatiblePromptParameters.TOKENS_32K);
        List<String> possibleAnswer=this.postProcessPossibleAnswer(question.getText(), question.getAnswers().get(0));
        if(possibleAnswer==null || possibleAnswer.isEmpty()){
            //no possible answer, this is not a valid question
            return false;
        }
//        System.out.println(Arrays.deepToString(possibleAnswer.toArray()));
        Gson gson=new Gson();
        Map additional=new HashMap(Map.of(
                "items", new HashMap<>(Map.of(
                        "collectibles", new HashMap(),
                        "destination", new HashMap(Map.of("x", 0, "y", 0)),
                        "entities", new HashMap(),
                        "players", Map.of(
                                "monkey", new HashMap(Map.of("x",0, "y", 0))
                        ))
                ),
                "layout", new HashMap(Map.of(
                        "x", 5, "y", 5
                )),
                "possible_answer",possibleAnswer
        ));
        additional=gson.fromJson(gson.toJson(additional), Map.class);
        Response response= null;
        // English prompt (the original Chinese prompt is kept below, commented out).
        String prompt= """
                You are now an "AR game level converter". Read the [question description] below, extract the game environment state from it, and output strictly according to the [JSON output format] below. Do not add any extra explanation text.
                
                ### Extraction rules:
                 1. layout: the custom board bounds. If the question does not specify otherwise, output {"rows": 5, "cols": 5} by default.
                 2. possible_answer: an array that combines the moves already given in the question with the correct option to form a complete reference answer. For example, if the question already mentions UP, LEFT and the correct option is RIGHT, fill this property with [\"UP\", \"LEFT\", \"RIGHT\"]. Note that the answer must be a combination of UP, DOWN, LEFT, RIGHT, IF_ELSE, LOOP_START_2, LOOP_START_3, LOOP_START_4, LOOP_END, FUNCTION_START, FUNCTION_END, CALL_FUNCTION, and the current correct answer is ${correct_answer}.
                 3. items.players: the starting coordinates of the character.
                    - If the question mentions "猴子" (monkey) or "猴子之神" (Monkey God), or does not clearly name the character, always use "monkey" as the key.
                     - This property must never be empty! The question will mention the start point; use its coordinates here. If the question does not provide coordinates, fill in {"x": 0, "y": 0} by default.
                 4. items.destination: the coordinates of the destination (altar). If the question does not mention it, set it to {"x": -1, "y": -1}.
                 5. items.collectibles: collectible items. If not mentioned, output an empty object {}.
                 6. items.entities: obstacles. If the first line of the question description describes obstacles, use "obstacle_shadow" as the key and record the coordinates as {"obstacle_shadow": [{"x":x1,"y":y1}, {"x":x2,"y":y2}]}. If not mentioned, output an empty object {}. The question description is as follows:\r\n
                """+question.getText();
        // Original Chinese prompt (kept for reference):
        /*
        String prompt= """
                你現在是一個「AR 遊戲關卡轉換器」。請閱讀下方的【題目敘述】，從中萃取出遊戲環境狀態，並「嚴格」按照下方的【JSON 輸出格式】輸出，不要加上任何多餘的解釋文字。
                
                ### 萃取規則：
                 1. layout：自訂棋盤邊界，若題目無特別說明，預設輸出 {"rows": 5, "cols": 5}。
                 2. possible_answer: 一個陣列，將題目中已經給定的移動，與正確的選項結合，成為一個完整的參考答案，舉例來說，如果題目裡面已經提到 UP, LEFT，然後正確選項是 RIGHT，則這個屬性填入 [\"UP\", \"LEFT\", \"RIGHT\"]，注意，答案一定是UP、DOWN、LEFT、RIGHT、IF_ELSE、LOOP_START_2、LOOP_START_3、LOOP_START_4、LOOP_END、FUNCTION_START、FUNCTION_END、CALL_FUNCTION 的組合，且目前的正確答案是 ${correct_answer}。 
                 3. items.players：角色起始座標。
                    - 若題目提到「猴子」或「猴子之神」，或未明確指出角色名稱，請一律使用 "monkey" 作為鍵值。
                     - 此欄位絕對不能為空！題目中會提到起點，將其座標作爲此座標，若題目未提供座標，請預設填入 {"x": 0, "y": 0}。
                 4. items.destination：目的地（祭壇）座標。若題目無提及，請設定為 {"x": -1, "y": -1}。
                 5. items.collectibles：可收集物品。若無提及，請輸出空物件 {}。
                 6. items.entities：障礙物。題目敘述中，第一行若有障礙物的敘述，請使用 "obstacle_shadow" 作為鍵值，並將座標以 {"obstacle_shadow": [{"x":x1,"y":y1}, {"x":x2,"y":y2}]} 的方式記錄下來。若無提及，請輸出空物件 {}。題目敘述如下：\r\n
                """+question.getText();
        */

        prompt=prompt.replace("${correct_answer}", question.getAnswers().get(0));
        Exception lastException=null;
        int count=0;
        try {
            /*response=null;
            while(response==null) {
                try {
                    response = puppyChatter.bark(sessionId, prompt, promptParameters);
                } catch (BarkException e) {
                    lastException=e;
                    LogFactory.getLog(getClass()).error(e.getMessage(), e);
                    count++;
                    if(count>5){
                        //give up
                        puppyChatter.closeSession(sessionId);
                        LogFactory.getLog(getClass()).error("server no response, give up after 5 retries");
                        return false;
                    }

                    response = null;
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException ex) {
                        throw new RuntimeException(ex);
                    }
                }
            }*/

            /**
             * verify the generated map
             */
//            Map map=gson.fromJson(response.getMessage("application/json"), Map.class);
            Map map=additional;
            Map<String, Double> layout= (Map<String, Double>) map.get("layout");
            if(layout==null || layout.containsKey("x")==false || layout.containsKey("y")==false){
                layout=new HashMap<>(Map.of("x", 5.0, "y", 5.0));
                map.put("layout", layout);
            }
            Map items= (Map) map.get("items");

            if(!postProcessEntities(items, question.getText())){
                return false;
            }

            Map<String, Object> players= (Map) items.get("players");
            if(players==null || players.isEmpty()){
                LogFactory.getLog(getClass()).error("no player found, skip this question");
//                System.out.println(question.getText());
                return false;
            }
            int numPlayers=0;
            for(String key:players.keySet()){
                if(!(players.get(key) instanceof Map)){
                    continue;
                }
                Map start= (Map) players.get(key);
                if(start==null || start.isEmpty()) {
                    LogFactory.getLog(getClass()).error("no start found, skip this question");
//                    System.out.println(question.getText());
                    return false;
                }

                double x=Double.valueOf(""+start.get("x"));
                double y=Double.valueOf(""+start.get("y"));
                if(x==-1 || y==-1) {
                    LogFactory.getLog(getClass()).error("wrong coord, skip this question");
                    return false;
                }

                if(x>=layout.get("x").doubleValue() || y>=layout.get("y").doubleValue()){
                    LogFactory.getLog(getClass()).error("wrong coord, skip this question");
                    return false;
                }
                numPlayers++;
            }
            if(numPlayers<1){
                LogFactory.getLog(getClass()).error("no player found, skip this question");
                return false;
            }
            Map destination= (Map) items.get("destination");
            double x=Double.valueOf(""+destination.get("x"));
            double y=Double.valueOf(""+destination.get("y"));
            if(x==-1 || y==-1){
                LogFactory.getLog(getClass()).error("no destination found, skip this question");
//                System.out.println(question.getText());
                return false;
            }

//            if(x>=layout.get("x").doubleValue() || y>=layout.get("y").doubleValue()){
//                LogFactory.getLog(getClass()).error("wrong coord, skip this question");
//                return false;
//            }

            //check layout bounds
            postProcessLayout(map);

            question.setAdditional(gson.toJson(map));
        } catch (Exception e) {
            LogFactory.getLog(getClass()).error("Failed to generate board layout", e);
            return false;
        }finally{
            puppyChatter.closeSession(sessionId);
        }
        return true;
    }

    private void postProcessLayout(Map map){
        double [] maxX=new double[]{0};
        double [] maxY=new double[]{0};
        _postProcessLayout(map, maxX, maxY);
        Map<String, Double> layout= (Map<String, Double>) map.get("layout");
        double x=layout.get("x").doubleValue();
        double y=layout.get("y").doubleValue();
        if(maxX[0]>=x){
            layout.put("x", maxX[0]+1);
        }
        if(maxY[0]>=x){
            layout.put("y", maxY[0]+1);
        }
    }

    private void _postProcessLayout(Map current, double [] maxX, double [] maxY){
        for(Object key : current.keySet()){
            Object value=current.get(key);
            if("layout".equals(key)){
                continue;
            }else if(value instanceof Map){
                _postProcessLayout((Map) value, maxX, maxY);
            }else if("x".equals(key)){
                double x= ((Double) value).doubleValue();
                if(x>maxX[0]){
                    maxX[0]=x;
                }
            }else if("y".equals(key)){
                double y= ((Double) value).doubleValue();
                if(y>maxY[0]){
                    maxY[0]=y;
                }
            }
        }
    }
    private boolean postProcessEntities(Map items, String question) {
        //extract coords
        Pattern p = Pattern.compile("\\((\\s)*(\\d)+(\\s)*,(\\s)*(\\d)+(\\s)*\\)(((\\s)*,(\\s)*)\\((\\s)*(\\d)+(\\s)*,(\\s)*(\\d)+(\\s)*\\))*");
        Matcher m = p.matcher(question);
        List<LabeledCoord> coords=new ArrayList<>();
        while (m.find()) {
            int start = m.start();
            int before = Math.max(0, start - 10);
            String coordsKey = question.substring(before, start);
            if (coordsKey.contains(")")) {
                coordsKey = coordsKey.substring(coordsKey.lastIndexOf(")") + 1);
            }
            String coordstr = m.group();
            Pattern p2 = Pattern.compile("\\((\\s)*(\\d)+(\\s)*,(\\s)*(\\d)+(\\s)*\\)");
            Matcher m2=p2.matcher(coordstr);

            LabeledCoord coord=new LabeledCoord();
            coord.setLabel(coordsKey);

            while(m2.find()){
                String coordstr2 = m2.group();
                int left = coordstr2.indexOf("(");
                int right = coordstr2.indexOf(")");
                String[] numbers = coordstr2.substring(left + 1, right).split(",");
                int x = Integer.valueOf(numbers[0].trim()).intValue();
                int y = Integer.valueOf(numbers[1].trim()).intValue();
                coord.getPoints().add(new LabeledCoord.Point(x, y));
            }
            if(coord.getPoints().isEmpty()==false) {
                coords.add(coord);
            }
        }
        Gson gson=new Gson();
        Map<String, Object> entities = (Map<String, Object>) items.get("entities");
        if (entities != null) {
            entities=new HashMap<>();
            items.put("entities", entities);
        }
        //post process destinations
        postProcessDestination(items, coords);
        Map<String, Double> destination= (Map<String, Double>) items.get("destination");
        if(destination==null){
            return false;
        }
        //post process obstacles
        postProcessObstacles(items, entities, coords);
        //post process players
        postProcessPlayers(items, coords);
        return true;
    }

    private void postProcessObstacles(Map items, Map<String, Object> entities, List<LabeledCoord> coords) {
        List<Map<String, Double>> obstacles = (List<Map<String, Double>>) entities.get("obstacle_shadow");
        Map<String, Double> destination= (Map<String, Double>) items.get("destination");
        if (obstacles == null || obstacles.isEmpty()) {
            //verify obstacles manually
            for(LabeledCoord coord : coords){
                String key=coord.getLabel();
                if (key.contains("障礙") || key.contains("黑影") || key.contains("沼澤")) {
                    if(key.contains("到達")){
                        continue;
                    }
                    if (obstacles == null) {
                        obstacles = new ArrayList<>();
                        entities.put("obstacle_shadow", obstacles);
                    }
                    List<LabeledCoord.Point> candidates=coord.getPoints();

                    for(LabeledCoord.Point candidate : candidates){
                        if(candidate.getX().intValue()!=destination.get("x").intValue() || candidate.getY().intValue()!=destination.get("y").intValue()){
                            obstacles.add(candidate.toMap());
                        }
                    }
                }
            }

        }
    }

    private void postProcessPlayers(Map items, List<LabeledCoord> coords) {
        Map <String, Map<String, Double>> players= (Map<String, Map<String, Double>>) items.get("players");
        //if(players==null){
            players=new HashMap<>();
            items.put("players", players);
//        }
        if(players.isEmpty()){
            for(LabeledCoord coord : coords){
                String key=coord.getLabel();
                if (key.contains("猴子")) {
                    players.put("monkey", coord.getPoints().get(0).toMap());
                    break;
                }
            }
        }else{
            System.out.println("players="+players);
        }

    }

    private void postProcessDestination(Map items, List<LabeledCoord> coords) {
        Map<String, Double> destination= (Map<String, Double>) items.get("destination");
        if(destination==null){
            destination=new HashMap<>();
            items.put("destination", destination);
        }else{
            destination.clear();
        }
        Gson gson=new Gson();
        //run in the reverse order (the last is the most possible)
        if(destination.isEmpty() || destination.get("x").intValue()<0 || destination.get("y").intValue()<0){
            for(int i=coords.size()-1; i>=0; i--){
                LabeledCoord coord=coords.get(i);
                String key=coord.getLabel();
                if (key.contains("目標") || key.contains("祭壇") || key.contains("目的") || key.contains("到達") || key.contains("抵達") || key.contains("移動到")) {
                    items.put("destination", coord.getPoints().get(0).toMap());
                    break;
                }
            }
        }

    }

    private List<String> postProcessPossibleAnswer(String question, String answer){
        List<String> ret=new ArrayList<>();
        List<CodeComponentPosition> positions=new ArrayList<>();
        Pattern p=Pattern.compile("UP|DOWN|LEFT|RIGHT|IF_ELSE|LOOP_START_2|LOOP_START_3|LOOP_START_4|LOOP_END|FUNCTION_START|FUNCTION_END|CALL_FUNCTION|MAGIC");
        Matcher m=p.matcher(question);
        while(m.find()){
            positions.add(new CodeComponentPosition(m.start(), m.group()));
        }
        //find grouped sequences
        List<List<CodeComponentPosition>> sequences=new ArrayList<>();
        int start=0;
        while(start<positions.size()){
            List<CodeComponentPosition> current=new ArrayList<>();
            CodeComponentPosition leadingComponent=positions.get(start);
            current.add(leadingComponent);
            int prevBound=leadingComponent.getIndex()+leadingComponent.getComponent().length();
            int next=start+1;
            for(; next<positions.size(); next++){
                start=next;
                CodeComponentPosition nextPos=positions.get(next);
                int nextStart=nextPos.getIndex();
                String between=question.substring(prevBound, nextStart);
                boolean hasNoCjkOrLatin = !between.matches(".*[\\u4E00-\\u9FFF\\u3400-\\u4DBF\\uF900-\\uFAFFa-zA-Z].*");
//                System.out.println("between="+between+","+hasNoCjkOrLatin);
                if(hasNoCjkOrLatin){
                    //check blank to fill
                    if(between.contains("_") || between.contains("?") || between.contains("[")){
                        current.add(new CodeComponentPosition(prevBound+1, "_"));
                    }
                    //extend the current sequence
                    current.add(nextPos);
                    prevBound=nextStart+nextPos.getComponent().length();
                }else{
                    break;
                }
            }
            if(start<next){
                start++;
            }
            sequences.add(current);
        }
        int maxLength=-1;
        List<CodeComponentPosition> longestSequence=null;
        for(List<CodeComponentPosition> sequence : sequences){
            if(sequence.size()>maxLength){
                maxLength=sequence.size();
                longestSequence=sequence;
            }
        }
        if(longestSequence==null){
            return null;
        }
        boolean blankFound=false;
        for(CodeComponentPosition codeComponentPosition : longestSequence){
            if(codeComponentPosition.getComponent().equals("_")==false){
                ret.add(codeComponentPosition.getComponent());
            }else{
                blankFound=true;
                ret.add(answer);
            }
        }
        if(!blankFound){
            ret.add(answer);
        }
        return ret;
    }

    static class CodeComponentPosition{
        private int index;
        private String component;

        public CodeComponentPosition(int index, String component) {
            this.index = index;
            this.component = component;
        }

        public int getIndex() {
            return index;
        }

        public void setIndex(int index) {
            this.index = index;
        }

        public String getComponent() {
            return component;
        }

        public void setComponent(String component) {
            this.component = component;
        }

        @Override
        public String toString() {
            return "CodeComponentPosition{" +
                    "index=" + index +
                    ", component='" + component + '\'' +
                    '}';
        }
    }

    public static void main(String[] args) throws Exception{
        String question="The monkey is at (4,0). Package 'left, left' into a function and call it once. Code: FUNCTION_START, LEFT, ___, FUNCTION_END, CALL_FUNCTION reaches (2,0). Note: only FUNCTION_START and similar instructions may be used, not MAGIC or LOOP_START_4";
        MonkeyQuestionGenerator mq=new MonkeyQuestionGenerator();
        mq.postProcessPossibleAnswer(question, "MAGIC");
        /*
         * Disabled example (kept only as a reference marker).
         * Previously this block sent a sample question and a board-layout prompt to an
         * OpenRouter chatter and then post-processed the extracted entities. It is disabled now.
         */
    }
}
