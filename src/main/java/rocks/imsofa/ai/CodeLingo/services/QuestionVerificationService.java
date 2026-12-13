package rocks.imsofa.ai.CodeLingo.services;

import com.google.gson.Gson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import rocks.imsofa.ai.CodeLingo.entities.Config;
import rocks.imsofa.ai.CodeLingo.entities.QuestionList;
import rocks.imsofa.ai.CodeLingo.entities.QuestionVerificationResult;
import rocks.imsofa.ai.puppychatter.BarkException;
import rocks.imsofa.ai.puppychatter.Response;
import rocks.imsofa.ai.puppychatter.openai.OpenAICompatiblePromptParameters;
import rocks.imsofa.ai.puppychatter.openrouter.OpenrouterPuppyChatter;
import rocks.imsofa.ai.puppychatter.opper.OpperRagPuppyChatter;

/**
 * to verify the quality of generated questions
 */
@Service
public class QuestionVerificationService {
    //private static final String MODEL="google/gemini-2.5-flash";//"google/gemini-2.5-pro";
//    private static final String MODEL="google/gemini-2.5-pro";
//    private static final String MODEL="qwen/qwen3-coder";
    private static final String MODEL="deepseek-v4.1-flash";
    @Autowired
    private Config config;
    public QuestionVerificationResult verify(String language,QuestionList questionList) throws BarkException {
        OpperRagPuppyChatter puppyChatter=new OpperRagPuppyChatter(config.getOpperKey(), "deepseek-v4.1-flash", null);
//        OpenrouterPuppyChatter puppyChatter=new OpenrouterPuppyChatter(config.getOpenrouterKey(), MODEL, null);
        OpenAICompatiblePromptParameters parameters=new OpenAICompatiblePromptParameters("user");
        parameters.setJsonSchema(QuestionVerificationResult.class);
        Gson gson=new Gson();
        // English prompt (the original Chinese prompt is kept below, commented out).
        String prompt= """
        The following JSON array contains multiple JSON objects, and every JSON object is a practice question about ${language} syntax. In each question, formattedText is what the student sees.
        A question may contain one or more sub-questions; options is a 2-dimensional array where each dimension holds the possible options for one sub-question, and answers holds the answer for each sub-question. Please check whether the questions and answers are reasonable.
        In the returned format, set the 'passed' field to whether each question is reasonable. If a question's answer is wrong, or it has more than one answer, or it is ambiguous, set it to false; otherwise set it to true.
        Fill the 'comments' field with your reasoning. Leave it blank if the question is reasonable, otherwise fill in the reason. If you are not familiar with this programming language, judge whether the questions and answers are logically correct.
        
        """+gson.toJson(questionList.getQuestions());
        // Original Chinese prompt (kept for reference):
        /*
        String prompt= """
        以下提供的json陣列包含多個json物件，每一個 json物件都是一題 ${language} 語法的練習題，其中，formattedText 是學生看到的題目，
        每個題目裏面可能有一個以上的問題，options 是二維陣列，其中每一個維度代表一個問題的可能選項，answers 是每一個問題的答案，請幫我檢查題目跟答案是否合理，
        回傳的格式，passed 欄位填入每個題目是否合理，若一個題目的 answer 是錯誤的，或有一個以上的答案，或模棱兩可，就設定爲false，否則設定爲true，
        comments 欄位填入你的判斷理由，若題目合理，則留空白，若不合理則填入理由，如果這個程式語言是你不熟悉的，就判斷題目跟答案是否在邏輯上正確
        
        """+gson.toJson(questionList.getQuestions());
        */

        prompt=prompt.replace("${language}", language);

        String sessionId=puppyChatter.createSession();
        Response response=puppyChatter.bark(sessionId, prompt, parameters);
        puppyChatter.closeSession(sessionId);
        if(response!=null){
            try {
                QuestionVerificationResult result = gson.fromJson(response.getMessage("application/json"), QuestionVerificationResult.class);
                return result;
            }catch(Throwable e){
                return null;
            }
        }else{
            return null;
        }
    }
}
