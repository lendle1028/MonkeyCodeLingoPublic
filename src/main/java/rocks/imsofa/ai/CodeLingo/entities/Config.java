package rocks.imsofa.ai.CodeLingo.entities;

import org.springframework.stereotype.Component;

@Component
public class Config {
    private String materialDir=".learning_material";
    private String openrouterKey=null;
    private String googleClientId=null;
    private String opencodeGoKey=null;
    private String opperKey=null;
    private String defaultModel="google/gemini-2.5-flash";//"openai/gpt-oss-120b";//"google/gemini-2.5-flash";//"deepseek/deepseek-chat-v3-0324";//""qwen/qwen3-coder";
    private static final int DEFAULT_TOPIC_COUNT=10;

    public String getMaterialDir() {
        return materialDir;
    }

    public void setMaterialDir(String materialDir) {
        this.materialDir = materialDir;
    }

    public String getOpenrouterKey() {
        return openrouterKey;
    }

    public void setOpenrouterKey(String openrouterKey) {
        this.openrouterKey = openrouterKey;
    }

    public String getGoogleClientId() {
        return googleClientId;
    }

    public void setGoogleClientId(String googleClientId) {
        this.googleClientId = googleClientId;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }

    public static int getDefaultTopicCount() {
        return DEFAULT_TOPIC_COUNT;
    }

    public String getOpencodeGoKey() {
        return opencodeGoKey;
    }

    public void setOpencodeGoKey(String opencodeGoKey) {
        this.opencodeGoKey = opencodeGoKey;
    }

    public String getOpperKey() {
        return opperKey;
    }

    public void setOpperKey(String opperKey) {
        this.opperKey = opperKey;
    }
}
