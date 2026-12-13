package rocks.imsofa.ai.CodeLingo.generators;

import rocks.imsofa.ai.CodeLingo.entities.Config;
import rocks.imsofa.ai.CodeLingo.services.LocalMaterialDataService;
import rocks.imsofa.ai.CodeLingo.services.QuestionVerificationService;
import rocks.imsofa.ai.CodeLingo.utils.ThreadPool;

public class QuestionGeneratorContext {
    private Config config;
    private ThreadPool threadPool;
    private LocalMaterialDataService materialDataService;
    private QuestionVerificationService questionVerificationService;

    public Config getConfig() {
        return config;
    }

    public void setConfig(Config config) {
        this.config = config;
    }

    public ThreadPool getThreadPool() {
        return threadPool;
    }

    public void setThreadPool(ThreadPool threadPool) {
        this.threadPool = threadPool;
    }

    public LocalMaterialDataService getMaterialDataService() {
        return materialDataService;
    }

    public void setMaterialDataService(LocalMaterialDataService materialDataService) {
        this.materialDataService = materialDataService;
    }

    public QuestionVerificationService getQuestionVerificationService() {
        return questionVerificationService;
    }

    public void setQuestionVerificationService(QuestionVerificationService questionVerificationService) {
        this.questionVerificationService = questionVerificationService;
    }
}
