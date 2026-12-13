package rocks.imsofa.ai.CodeLingo.generators;

import com.google.gson.Gson;
import org.apache.commons.io.FileUtils;
import org.apache.commons.logging.LogFactory;
import rocks.imsofa.ai.CodeLingo.entities.Question;
import rocks.imsofa.ai.CodeLingo.entities.QuestionList;
import rocks.imsofa.ai.CodeLingo.utils.ThreadPool;

import java.io.File;
import java.io.IOException;

public abstract class AbstractCachedQuestionGenerator implements QuestionGenerator {
    protected File rootCacheDir;
//    private static final String DEFAULT_MODEL="google/gemini-2.5-flash";//"openai/gpt-oss-120b";//"google/gemini-2.5-flash";//"deepseek/deepseek-chat-v3-0324";//""qwen/qwen3-coder";

    public AbstractCachedQuestionGenerator(File rootCacheDir) {
        this.rootCacheDir = rootCacheDir;
        if(!rootCacheDir.exists() ||!rootCacheDir.isDirectory()){
            rootCacheDir.mkdirs();
        }
    }

    protected AbstractCachedQuestionGenerator() {
    }

    public abstract File getTopicCacheDir(String topic, int level) throws Exception;

    protected void saveToCache(QuestionList questionList, String topic, int level) throws Exception {
        Gson gson = new Gson();
        File topicCacheDir = getTopicCacheDir(topic, level);
        LogFactory.getLog(getClass()).info(""+questionList.getQuestions().size()+" questions generated for topic: " + topic + " level: " + level);
        int index=0;
        for (Question question : questionList.getQuestions()) {
            String questionJson = gson.toJson(question);

            File cacheFile = new File(topicCacheDir, ""+System.currentTimeMillis()+(index++) + ".json");
            // System.out.println(cacheFile);
            try {
                FileUtils.write(cacheFile, questionJson, "UTF-8");
            } catch (IOException e) {
                LogFactory.getLog(getClass()).error(e.getMessage(), e);
            }
        }
    }

    @Override
    public Question generateQuestion(/*String model, */String topic, int level) throws Exception{
        File [] cacheFiles=getTopicCacheDir(topic, level).listFiles();
        Question ret=null;
        if(cacheFiles!=null && cacheFiles.length>0) {
            ret = loadCachedQuestion(cacheFiles, topic, level);
        }
        if(this.shouldRefillCache(cacheFiles)){
            this.refillCache(topic, level);
        }


        return ret;
    }

    protected abstract boolean shouldRefillCache(File [] availableCacheFiles);

    private void refillCache(/*String model, */String topic, int level) throws Exception{
        this.generateQuestionList(topic, level, new Callback() {
            @Override
            public void onQuestionListGenerated(QuestionList questionList, String topic, int level) throws Exception {
                saveToCache(questionList, topic, level);
            }
        });
    }

    protected abstract void generateQuestionList(String topic, int level, Callback callback);
    /*protected void generateAndCacheQuestion(String topic, int level) throws Exception {

    }*/

//    protected abstract Question

    protected Question loadCachedQuestion(File [] cacheFiles, String topic, int level) throws Exception {
        try {
            File[] files = cacheFiles;
            int index = (int) Math.floor(Math.random() * files.length);
            String json = FileUtils.readFileToString(files[index], "UTF-8");
            Gson gson = new Gson();
            Question question = gson.fromJson(json, Question.class);
            return question;
        }catch(Throwable e){
            LogFactory.getLog(getClass()).error(e.getMessage(), e);
            return null;
        }
    }

    public static interface Callback{
        public void onQuestionListGenerated(QuestionList questionList, String topic, int level) throws Exception;
    }
}
