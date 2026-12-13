package rocks.imsofa.ai.CodeLingo.generators.async;

import com.google.gson.Gson;
import org.apache.commons.logging.LogFactory;
import rocks.imsofa.ai.CodeLingo.entities.Config;
import rocks.imsofa.ai.CodeLingo.entities.QuestionList;
import rocks.imsofa.ai.CodeLingo.generators.AbstractCachedQuestionGenerator;
import rocks.imsofa.ai.CodeLingo.generators.QuestionGeneratorContext;
import rocks.imsofa.ai.CodeLingo.utils.ThreadPool;

import java.io.File;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * this class is responsible for generating questions for a specific language
 * note the instances are not intended to be reuse between different languages
 *
 * this class works in a async manner and will cache generated questions in the .questions directory
 */

public abstract class AsyncQuestionGenerator extends AbstractCachedQuestionGenerator {
    protected QuestionGeneratorContext context;
//    private GenericCodingQuestionGenerationTool questionGenerationTool;
    protected String language;

    public AsyncQuestionGenerator(String language, QuestionGeneratorContext context) {
        super(new File(".questions", language));
        this.language=language;
        this.context = context;
//        this.questionGenerationTool = questionGenerationTool;
        LogFactory.getLog(getClass()).info("GenericCodeQuestionGenerator created for language: "+language+", threadpool="+context.getThreadPool());
    }

    /**
     * record the current working topic+levels and their starting time
     * to prevent the same topic+level from entering the generation queue
     * again in a short time
     */
    private Map<String, Long> currentWorkingTopicLevel=new HashMap<>();
    /**
     * the minimum time interval between two consecutive question generation
     * for the same topic+level
     */
    private static final long MIN_PREEMPTION_TIME=3*60*1000;

    protected AsyncQuestionGenerator() {
    }

    @Override
    public File getTopicCacheDir(String topic, int level) {
        String key = language+"_" + topic + "_" + level;
        key = Base64.getUrlEncoder().encodeToString(key.getBytes());
        File topicCacheDir = new File(rootCacheDir, key);
        if (!topicCacheDir.exists()) {
            topicCacheDir.mkdirs();
        }
        return topicCacheDir;
    }

    @Override
    protected void generateQuestionList(String topic, int level, Callback callback) {
        LogFactory.getLog(getClass()).info("currentWorkingTopicLevel: "+currentWorkingTopicLevel);
        final String key = language+"_" + topic + "_" + level;
        final long currentTime = System.currentTimeMillis();
        synchronized (this) {
            Long lastExeuctionStartTime=currentWorkingTopicLevel.get(key);
            LogFactory.getLog(getClass()).info("lastExeuctionStartTime: "+lastExeuctionStartTime);
            if(lastExeuctionStartTime==null){
                //no previous execution
                currentWorkingTopicLevel.put(key, currentTime);
            }else{
                LogFactory.getLog(getClass()).info("(currentTime-lastExeuctionStartTime)<MIN_PREEMPTION_TIME: "+((currentTime-lastExeuctionStartTime)<MIN_PREEMPTION_TIME));
                if((currentTime-lastExeuctionStartTime)<MIN_PREEMPTION_TIME){
                    //the same topic+level is being executed, wait for a while
                    LogFactory.getLog(getClass()).info("The same topic+level is being executed, wait for a while");
                    return;
                }else{
                    //preempt the previous execution
                    currentWorkingTopicLevel.put(key, currentTime);
                }
            }
        }
        context.getThreadPool().execute(() -> {
                    Gson gson = new Gson();
                    QuestionList questionList = null;
                    try {
                        //questionList = questionGenerationTool.generateQuestions(context.getConfig(), language, context.getConfig().getDefaultModel(), questionGenerationTool.getGenerateMultiQuestionPrompt(language), topic, level);
                        questionList=generateQuestionListSync(topic, level);
                        callback.onQuestionListGenerated(questionList, topic, level);
                    } catch (Exception e) {
                        LogFactory.getLog(getClass()).error("Error generating questions for topic "+topic+" level "+level, e);
//                        throw new RuntimeException(e);
                    }finally {

                        synchronized (AsyncQuestionGenerator.this) {
                            if (Long.valueOf(currentTime).equals(currentWorkingTopicLevel.get(key))) {
                                currentWorkingTopicLevel.remove(key);
                            }
                        }
                    }
                }
        );
    }

    /**
     * implementation provide the question generation process in a synchronous manner
     * @param topic
     * @param level
     * @return
     */
    protected abstract QuestionList generateQuestionListSync(String topic, int level) throws Exception;

    protected boolean shouldRefillCache(File [] availableCacheFiles){
        return availableCacheFiles==null || (availableCacheFiles.length<50 && !context.getThreadPool().isBusy());
    }

}
