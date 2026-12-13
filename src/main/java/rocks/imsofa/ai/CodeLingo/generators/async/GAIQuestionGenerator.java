package rocks.imsofa.ai.CodeLingo.generators.async;

import com.google.gson.Gson;
import org.apache.commons.logging.LogFactory;
import rocks.imsofa.ai.CodeLingo.entities.Question;
import rocks.imsofa.ai.CodeLingo.entities.QuestionList;
import rocks.imsofa.ai.CodeLingo.entities.QuestionVerificationResult;
import rocks.imsofa.ai.CodeLingo.generators.QuestionGeneratorContext;
import rocks.imsofa.ai.puppychatter.BarkException;
import rocks.imsofa.ai.puppychatter.Response;
import rocks.imsofa.ai.puppychatter.anthropic.AnthropicCompatiblePromptParameters;
import rocks.imsofa.ai.puppychatter.anthropic.AnthropicRagPuppyChatter;
import rocks.imsofa.ai.puppychatter.openai.OpenAICompatiblePromptParameters;
import rocks.imsofa.ai.puppychatter.openai.OpenAIRagPuppyChatter;
import rocks.imsofa.ai.puppychatter.opencode.GoModel;
import rocks.imsofa.ai.puppychatter.opencode.OpencodeGoPromptParameters;
import rocks.imsofa.ai.puppychatter.opencode.OpencodeGoRagPuppyChatter;
import rocks.imsofa.ai.puppychatter.openrouter.OpenrouterRagPuppyChatter;
import rocks.imsofa.ai.puppychatter.opper.OpperRagPuppyChatter;
import rocks.imsofa.ai.puppychatter.rag.Chunk;
import rocks.imsofa.ai.puppychatter.rag.RagPuppyChatter;
import rocks.imsofa.ai.puppychatter.rag.SimpleRagHandler;
import rocks.imsofa.ai.puppychatter.rag.TextChunk;

import java.util.List;

/**
 * an implementation of AsyncQuestionGenerator that generates questions using GAI
 */
public abstract class GAIQuestionGenerator extends AsyncQuestionGenerator{
    public GAIQuestionGenerator(String language, QuestionGeneratorContext context) {
        super(language, context);
    }

    protected GAIQuestionGenerator() {
    }

    /**
     * get the prompt for generating multiple questions
     * the topic and level arguments are added to make prompt generation more specific,
     * but implementations are free to ignore them
     * @return
     */
    protected abstract String getPrompt(String topic, int level);

    protected String getModel(){
        return context.getConfig().getDefaultModel();
    }

    @Override
    protected QuestionList generateQuestionListSync(String topic, int level) throws Exception {
        List<Chunk> chunks=null;
        try{
            chunks=context.getMaterialDataService().getMaterialData(language, topic, level);
        }catch(Exception e){
            LogFactory.getLog(getClass()).error("cannot load local material data: "+e.getMessage(), e);
            throw e;
        }
//        System.out.println(context.getConfig().getOpencodeGoKey());

//        AnthropicRagPuppyChatter puppyChatter = new AnthropicRagPuppyChatter(
//                "https://opencode.ai/zen/go/v1/messages",
//                context.getConfig().getOpencodeGoKey(),
//                "qwen3.7-plus",
//                null);
//        OpenrouterRagPuppyChatter puppyChatter = new OpenrouterRagPuppyChatter(
//                context.getConfig().getOpenrouterKey(), getModel(), null);

//        OpencodeGoRagPuppyChatter puppyChatter=new OpencodeGoRagPuppyChatter(context.getConfig().getOpencodeGoKey(),
//                GoModel.DEEPSEEK_V4_FLASH,
//                null);

//        System.out.println(context.getConfig().getOpperKey());
        OpperRagPuppyChatter puppyChatter=new OpperRagPuppyChatter(context.getConfig().getOpperKey(),
                "deepseek-v4.1-flash", null);
        puppyChatter.setRagHandler(new SimpleRagHandler(chunks));
//        System.out.println("chunks loaded: "+chunks.size());
//        for(Chunk chunk : chunks){
//            System.out.println(((TextChunk)chunk).getTextContent());
//        }

        String sessionId=puppyChatter.createSession();
        OpenAICompatiblePromptParameters promptParameters=new OpenAICompatiblePromptParameters("user");
//        OpencodeGoPromptParameters promptParameters=new OpencodeGoPromptParameters("user");
//        AnthropicCompatiblePromptParameters promptParameters=new AnthropicCompatiblePromptParameters("user");
//        promptParameters.setMaxTokens(AnthropicCompatiblePromptParameters.TOKENS_32K);
        promptParameters.setJsonSchema(QuestionList.class);
        Response response= null;
        int count=0;
        Exception lastException=null;
        while(response==null) {
            try {
                String prompt=getPrompt(topic, level).replace("${language}", language);
                LogFactory.getLog(getClass()).info("trying to generate questions for topic: "+topic+" level: "+level+" with the prompt: "+prompt);
                response = puppyChatter.bark(sessionId, prompt, promptParameters);
            } catch (BarkException e) {
                LogFactory.getLog(getClass()).error("possibly a problem, retrying: "+e.getMessage());
                lastException=e;
                LogFactory.getLog(getClass()).error(e.getMessage(), e);
                count++;
                if(count>5){
                    //give up
                    puppyChatter.closeSession(sessionId);
                    LogFactory.getLog(getClass()).error("server no response, give up after 5 retries");
                    return null;
                }

                response = null;
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ex) {
                    throw new RuntimeException(ex);
                }
            }
        }
        puppyChatter.closeSession(sessionId);
        if(response!=null){
//            System.out.println(response.getRawMessage());
            String json=response.getMessage("application/json");
            if(json==null){
                System.err.println("json is null, possibly a problem: "+response.getRawMessage());
            }
//            System.out.println("json="+json);
            LogFactory.getLog(getClass()).info(json);
            Gson gson=new Gson();
            QuestionList questionList=gson.fromJson(json, QuestionList.class);
//            System.out.println("verifying: "+gson.toJson(questionList));
            QuestionVerificationResult questionVerificationResult=context.getQuestionVerificationService().verify(language, questionList);
//            System.out.println(gson.toJson(questionVerificationResult));
            QuestionList ret=new QuestionList();
            for(int i=0;i<questionList.getQuestions().size();i++){
                Question question=questionList.getQuestions().get(i);
                if(questionVerificationResult!=null && questionVerificationResult.getPassed().get(i)){
                    //sometimes, AI may imagine a question with a different topic and level
                    //we need to fix this
                    question.setTopic(topic);
                    question.setLevel(level);
                    if(onQuestionGenerated(question)) {
                        ret.getQuestions().add(question);
                    }
                }else{
                    try {
                        LogFactory.getLog(this.getClass().getName()).warn("the question did not pass verification ");
                        LogFactory.getLog(this.getClass().getName()).warn(questionVerificationResult.getComments().get(i));
                    }catch(Throwable e){}
                }
            }
            return ret;
        }else{
            if(lastException!=null){
                throw lastException;
            }else{
                throw new Exception("Failed to generate questions for topic: " + topic + " level: " + level+"; the response is null");
            }
        }
    }

    /**
     * return true if the question will be accepted
     * @param question
     * @return
     */
    protected boolean onQuestionGenerated(Question question){
        return true;
    }
}
