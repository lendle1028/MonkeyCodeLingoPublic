package rocks.imsofa.ai.CodeLingo.generators;

import jakarta.annotation.PostConstruct;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import rocks.imsofa.ai.CodeLingo.entities.Config;
import rocks.imsofa.ai.CodeLingo.generators.async.DefaultQuestionGenerator;
import rocks.imsofa.ai.CodeLingo.generators.monkey.MonkeyQuestionGenerator;
import rocks.imsofa.ai.CodeLingo.services.LocalMaterialDataService;
import rocks.imsofa.ai.CodeLingo.services.QuestionVerificationService;
import rocks.imsofa.ai.CodeLingo.utils.ThreadPool;

import java.util.HashMap;
import java.util.Map;

@Component
public class QuestionGenerators {

    @Autowired
    private Config config;
    @Autowired
    private ThreadPool threadPool;
    @Autowired
    private LocalMaterialDataService materialDataService;
    @Autowired
    private QuestionVerificationService questionVerificationService;
    private QuestionGeneratorContext context=null;

    private Map<String, QuestionGenerator> generators = new HashMap<>();//language=>questionGenerator

    @PostConstruct
    public void init(){
        context=new QuestionGeneratorContext();
        context.setConfig(config);
        context.setMaterialDataService(materialDataService);
        context.setQuestionVerificationService(questionVerificationService);
        context.setThreadPool(threadPool);
        // generators.put("python", pythonQuestionGenerator);
        MonkeyQuestionGenerator monkeyQuestionGenerator=new MonkeyQuestionGenerator("monkey", context);
        generators.put("monkey", monkeyQuestionGenerator);
    }

    /**
     * get a question generator for a specific language
     * if the generator is not found, create one for the language
     * @param language
     * @return
     */
    public synchronized QuestionGenerator getQuestionGenerator(String language){
        QuestionGenerator generator=generators.get(language);
        if(generator==null){
            generator=new DefaultQuestionGenerator(language, context);
            generators.put(language, generator);
        }
        LogFactory.getLog(getClass()).info("generator="+generator);
        return generator;
    }
}
